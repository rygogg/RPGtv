package com.example.data.sports

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import java.util.Locale

/**
 * High-performance IPTV Deck-style "Which Channel Has It?" automatic matcher.
 * Pre-indexes channels and EPG programs once without per-loop Regex compilation so matching
 * hundreds of sports events against large playlists runs in milliseconds on Dispatchers.Default.
 */
object ChannelMatcher {

    private val bracketRegex = Regex("""\[[^\]]*]""")
    private val nonAlnumRegex = Regex("""[^a-z0-9+]+""")

    private val networkAliases: Map<String, List<String>> = mapOf(
        "espn" to listOf("espn", "espn hd", "espn fhd", "espn 4k"),
        "espn2" to listOf("espn2", "espn 2"),
        "espnu" to listOf("espnu", "espn u"),
        "espn+" to listOf("espn+", "espn plus"),
        "abc" to listOf("abc", "wabc", "kabc"),
        "cbs" to listOf("cbs", "wcbs", "kcbs"),
        "cbssn" to listOf("cbssn", "cbs sports", "cbs sn"),
        "cbs sports network" to listOf("cbssn", "cbs sports", "cbs sn"),
        "fox" to listOf("fox", "wnyw", "kttv"),
        "fs1" to listOf("fs1", "fox sports 1"),
        "fs2" to listOf("fs2", "fox sports 2"),
        "nbc" to listOf("nbc", "wnbc", "knbc"),
        "usa" to listOf("usa network", "usa sports", "usa"),
        "usa net" to listOf("usa network", "usa sports", "usa"),
        "peacock" to listOf("peacock", "nbc", "epl", "soccer"),
        "tnt" to listOf("tnt", "tnt sports"),
        "tbs" to listOf("tbs"),
        "trutv" to listOf("trutv", "tru tv"),
        "nfl net" to listOf("nfl network", "nfl net", "redzone"),
        "nfl network" to listOf("nfl network", "nfl net", "redzone"),
        "nba tv" to listOf("nba tv", "nbatv"),
        "mlb net" to listOf("mlb network", "mlbn"),
        "mlb network" to listOf("mlb network", "mlbn"),
        "btn" to listOf("btn", "big ten", "b1g"),
        "big ten network" to listOf("btn", "big ten"),
        "secn" to listOf("sec network", "secn", "sec net"),
        "sec network" to listOf("sec network", "secn", "sec net"),
        "accn" to listOf("acc network", "accn", "acc net"),
        "acc network" to listOf("acc network", "accn", "acc net"),
        "paramount+" to listOf("paramount", "cbs", "ucl", "soccer"),
        "apple tv" to listOf("apple tv", "mls", "soccer"),
        "apple tv+" to listOf("apple tv", "mls", "soccer"),
        "bein sports" to listOf("bein", "bein sports"),
        "tudn" to listOf("tudn", "univision"),
        "telemundo" to listOf("telemundo", "universo"),
        "sky sports" to listOf("sky sports", "sky sport"),
        "tnt sports" to listOf("tnt sports", "bt sport"),
        "ion" to listOf("ion", "wnba"),
        "nhl net" to listOf("nhl network", "nhln"),
        "golf" to listOf("golf channel", "golf"),
        "tennis" to listOf("tennis channel", "tennis")
    )

    class ChannelMatchIndex(
        val indexedChannels: List<IndexedChannel>,
        val epgByTvg: Map<String, List<IndexedEpg>>
    )

    class IndexedChannel(
        val channel: ChannelEntity,
        val chNorm: String,
        val groupNorm: String,
        val lowerTvgId: String,
        val isSportsGroup: Boolean,
        val qualityBoost: Int
    )

    class IndexedEpg(
        val title: String,
        val titleNorm: String,
        val startTimeMs: Long,
        val endTimeMs: Long
    )

    fun buildIndex(
        channels: List<ChannelEntity>,
        epgPrograms: List<EpgProgramEntity>
    ): ChannelMatchIndex {
        val indexedChannels = channels.map { ch ->
            val groupNorm = normalize(ch.groupTitle)
            val isSportsGroup = groupNorm.contains("sport") || groupNorm.contains("soccer") ||
                groupNorm.contains("football") || groupNorm.contains("basketball") ||
                groupNorm.contains("baseball") || groupNorm.contains("college") ||
                groupNorm.contains("nfl") || groupNorm.contains("nba") || groupNorm.contains("mlb")
            val qualityBoost = when (ch.qualityTag) {
                "4K" -> 6
                "FHD" -> 4
                "HD" -> 2
                else -> 0
            }
            IndexedChannel(
                channel = ch,
                chNorm = normalize("${ch.name} ${ch.tvgName}"),
                groupNorm = groupNorm,
                lowerTvgId = ch.tvgId.lowercase(Locale.US),
                isSportsGroup = isSportsGroup,
                qualityBoost = qualityBoost
            )
        }

        val epgMap = HashMap<String, MutableList<IndexedEpg>>()
        for (prog in epgPrograms) {
            if (prog.tvgId.isBlank()) continue
            val key = prog.tvgId.lowercase(Locale.US)
            epgMap.getOrPut(key) { ArrayList() }.add(
                IndexedEpg(
                    title = prog.title,
                    titleNorm = normalize(prog.title),
                    startTimeMs = prog.startTimeMs,
                    endTimeMs = prog.endTimeMs
                )
            )
        }

        return ChannelMatchIndex(indexedChannels, epgMap)
    }

    fun matchEventWithIndex(
        event: SportEvent,
        index: ChannelMatchIndex
    ): List<MatchedStreamOption> {
        if (index.indexedChannels.isEmpty()) return emptyList()

        val awayNorm = normalize(event.away.shortName)
        val homeNorm = normalize(event.home.shortName)
        val awayFullNorm = normalize(event.away.name)
        val homeFullNorm = normalize(event.home.name)
        val leagueNorm = normalize(event.leagueShortName)

        val windowStart = event.startTimeMs - 3_600_000L
        val windowEnd = event.startTimeMs + 14_400_000L

        val broadcastsToMatch = event.broadcasts.ifEmpty {
            SportsCatalog.findById(event.leagueId)?.fallbackBroadcastHints.orEmpty()
        }
        val explicitBroadcastSet = event.broadcasts.toHashSet()
        val preparedBroadcasts = broadcastsToMatch.map { rawNet ->
            val netKey = rawNet.lowercase(Locale.US).trim()
            val aliases = networkAliases[netKey] ?: listOf(normalize(netKey))
            Triple(rawNet, explicitBroadcastSet.contains(rawNet), aliases)
        }

        val matches = ArrayList<MatchedStreamOption>(8)

        for (ic in index.indexedChannels) {
            var bestScore = 0
            var bestReason = ""

            // 1. Direct team/match name match in channel title
            if (awayNorm.length >= 3 && homeNorm.length >= 3 &&
                ic.chNorm.contains(awayNorm) && ic.chNorm.contains(homeNorm)
            ) {
                bestScore = 100
                bestReason = "Direct Event Feed"
            }

            // 2. EPG program title match around kickoff
            if (bestScore < 95 && ic.lowerTvgId.isNotEmpty()) {
                val progs = index.epgByTvg[ic.lowerTvgId]
                if (progs != null) {
                    for (prog in progs) {
                        if (prog.endTimeMs < windowStart || prog.startTimeMs > windowEnd) continue
                        val pNorm = prog.titleNorm
                        val hitsAway = awayNorm.length >= 3 && (pNorm.contains(awayNorm) || pNorm.contains(awayFullNorm))
                        val hitsHome = homeNorm.length >= 3 && (pNorm.contains(homeNorm) || pNorm.contains(homeFullNorm))
                        if (hitsAway && hitsHome) {
                            bestScore = 95
                            bestReason = "EPG Match: ${prog.title}"
                            break
                        } else if ((hitsAway || hitsHome) && leagueNorm.length >= 3 && pNorm.contains(leagueNorm)) {
                            if (bestScore < 82) {
                                bestScore = 82
                                bestReason = "EPG: ${prog.title}"
                            }
                        }
                    }
                }
            }

            // 3. Official Broadcast Network matching against channel name
            if (bestScore < 85 && preparedBroadcasts.isNotEmpty()) {
                for ((rawNet, isExplicit, aliases) in preparedBroadcasts) {
                    var matched = false
                    for (alias in aliases) {
                        if (tokenMatch(ic.chNorm, alias)) {
                            matched = true
                            break
                        }
                    }
                    if (matched) {
                        val score = if (isExplicit) 84 else 62
                        if (score > bestScore) {
                            bestScore = score
                            bestReason = if (isExplicit) "Broadcast: $rawNet" else "Network ($rawNet)"
                        }
                    }
                }
            }

            // 4. Dedicated league channel fallback
            if (bestScore == 0 && leagueNorm.length >= 3 && ic.isSportsGroup && tokenMatch(ic.chNorm, leagueNorm)) {
                bestScore = 55
                bestReason = "${event.leagueShortName} Channel"
            }

            if (bestScore > 0) {
                matches.add(
                    MatchedStreamOption(
                        channel = ic.channel,
                        matchReason = bestReason,
                        confidenceScore = bestScore + ic.qualityBoost
                    )
                )
            }
        }

        return matches
            .distinctBy { it.channel.id }
            .sortedByDescending { it.confidenceScore }
            .take(6)
    }

    private fun normalize(text: String): String {
        if (text.isBlank()) return ""
        val lower = text.lowercase(Locale.US)
        val noBrackets = if (lower.indexOf('[') >= 0) bracketRegex.replace(lower, " ") else lower
        return nonAlnumRegex.replace(noBrackets, " ").trim()
    }

    private fun tokenMatch(haystack: String, needle: String): Boolean {
        if (needle.isEmpty() || haystack.isEmpty()) return false
        if (needle.length > 3) return haystack.contains(needle)
        var startIdx = haystack.indexOf(needle)
        while (startIdx >= 0) {
            val beforeOk = startIdx == 0 || haystack[startIdx - 1] == ' '
            val afterPos = startIdx + needle.length
            val afterOk = afterPos == haystack.length || haystack[afterPos] == ' '
            if (beforeOk && afterOk) return true
            startIdx = haystack.indexOf(needle, startIdx + 1)
        }
        return false
    }
}
