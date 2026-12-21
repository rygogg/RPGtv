package com.example.data.sports

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import java.util.Locale

/**
 * IPTV Deck-style "Which Channel Has It?" automatic matcher.
 * Cross-references live sports events & broadcast networks strictly against the channels and EPG
 * programs inside the user's loaded playlists. Never injects phantom channels.
 */
object ChannelMatcher {

    private val networkAliases: Map<String, List<String>> = mapOf(
        "espn" to listOf("espn", "espn hd", "espn fhd", "espn 4k"),
        "espn2" to listOf("espn2", "espn 2"),
        "espnu" to listOf("espnu", "espn u"),
        "espn+" to listOf("espn+", "espn plus", "espn plus"),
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

    fun matchEventToChannels(
        event: SportEvent,
        channels: List<ChannelEntity>,
        epgPrograms: List<EpgProgramEntity>
    ): List<MatchedStreamOption> {
        if (channels.isEmpty()) return emptyList()

        val awayNorm = normalize(event.away.shortName)
        val homeNorm = normalize(event.home.shortName)
        val awayFullNorm = normalize(event.away.name)
        val homeFullNorm = normalize(event.home.name)
        val leagueNorm = normalize(event.leagueShortName)

        // Build EPG lookup around event start time (-1h .. +4h)
        val windowStart = event.startTimeMs - 3_600_000L
        val windowEnd = event.startTimeMs + 14_400_000L
        val relevantEpgByTvg = epgPrograms
            .filter { it.endTimeMs >= windowStart && it.startTimeMs <= windowEnd }
            .groupBy { it.tvgId.lowercase(Locale.US) }

        val broadcastsToMatch = event.broadcasts.ifEmpty {
            SportsCatalog.findById(event.leagueId)?.fallbackBroadcastHints.orEmpty()
        }

        val matches = mutableListOf<MatchedStreamOption>()

        for (channel in channels) {
            val chNorm = normalize("${channel.name} ${channel.tvgName}")
            val groupNorm = normalize(channel.groupTitle)
            var bestScore = 0
            var bestReason = ""

            // 1. Direct team/match name match in channel title (common for PPV/ESPN+/MLS Season Pass feeds)
            if (awayNorm.length >= 3 && homeNorm.length >= 3 &&
                (chNorm.contains(awayNorm) && chNorm.contains(homeNorm))
            ) {
                bestScore = 100
                bestReason = "Direct Event Feed"
            }

            // 2. EPG program title match around kickoff
            if (bestScore < 95 && channel.tvgId.isNotBlank()) {
                val progs = relevantEpgByTvg[channel.tvgId.lowercase(Locale.US)].orEmpty()
                for (prog in progs) {
                    val pNorm = normalize(prog.title)
                    val hitsAway = awayNorm.length >= 3 && (pNorm.contains(awayNorm) || pNorm.contains(awayFullNorm))
                    val hitsHome = homeNorm.length >= 3 && (pNorm.contains(homeNorm) || pNorm.contains(homeFullNorm))
                    if (hitsAway && hitsHome) {
                        bestScore = 95
                        bestReason = "EPG Match: ${prog.title}"
                        break
                    } else if ((hitsAway || hitsHome) && pNorm.contains(leagueNorm)) {
                        if (bestScore < 82) {
                            bestScore = 82
                            bestReason = "EPG: ${prog.title}"
                        }
                    }
                }
            }

            // 3. Official Broadcast Network matching against channel name
            if (bestScore < 85 && broadcastsToMatch.isNotEmpty()) {
                for (rawNet in broadcastsToMatch) {
                    val netKey = rawNet.lowercase(Locale.US).trim()
                    val aliases = networkAliases[netKey] ?: listOf(netKey)
                    val matchedAlias = aliases.firstOrNull { alias ->
                        tokenMatch(chNorm, normalize(alias))
                    }
                    if (matchedAlias != null) {
                        val isExplicit = event.broadcasts.contains(rawNet)
                        val score = if (isExplicit) 84 else 62
                        if (score > bestScore) {
                            bestScore = score
                            bestReason = if (isExplicit) {
                                "Broadcast: $rawNet"
                            } else {
                                "Network ($rawNet)"
                            }
                        }
                    }
                }
            }

            // 4. Dedicated league channel fallback (e.g., "NFL Network", "MLS", "Soccer Live")
            if (bestScore == 0 && leagueNorm.length >= 3) {
                val isSportsChannel = groupNorm.contains("sport") || groupNorm.contains("soccer") ||
                    groupNorm.contains("football") || groupNorm.contains("basketball") ||
                    groupNorm.contains("baseball") || groupNorm.contains("college")
                if (isSportsChannel && tokenMatch(chNorm, leagueNorm)) {
                    bestScore = 55
                    bestReason = "${event.leagueShortName} Channel"
                }
            }

            if (bestScore > 0) {
                val qualityBoost = when (channel.qualityTag) {
                    "4K" -> 6
                    "FHD" -> 4
                    "HD" -> 2
                    else -> 0
                }
                matches.add(
                    MatchedStreamOption(
                        channel = channel,
                        matchReason = bestReason,
                        confidenceScore = bestScore + qualityBoost
                    )
                )
            }
        }

        return matches
            .distinctBy { it.channel.id }
            .sortedByDescending { it.confidenceScore }
            .take(8)
    }

    private fun normalize(text: String): String {
        return text
            .lowercase(Locale.US)
            .replace(Regex("""\[[^\]]*]"""), " ")
            .replace(Regex("""[^a-z0-9+]+"""), " ")
            .trim()
    }

    private fun tokenMatch(haystack: String, needle: String): Boolean {
        if (needle.isBlank()) return false
        if (needle.length <= 3) {
            return Regex("""(?:^|\s)${Regex.escape(needle)}(?:$|\s)""").containsMatchIn(haystack)
        }
        return haystack.contains(needle)
    }
}
