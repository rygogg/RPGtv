package com.example.data.sports

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import java.util.Locale

/**
 * High-performance IPTV Deck-style "Which Channel Has It?" automatic matcher.
 * Matches fixtures against direct team/event PPV channels, live EPG program titles,
 * regional & national broadcast networks, and dedicated league passes.
 */
object ChannelMatcher {

    private val bracketRegex = Regex("""\[[^\]]*]""")
    private val nonAlnumRegex = Regex("""[^a-z0-9+]+""")

    private val networkAliases: Map<String, List<String>> = mapOf(
        "espn" to listOf("espn", "espn hd", "espn fhd", "espn 4k", "espn usa"),
        "espn2" to listOf("espn2", "espn 2"),
        "espnu" to listOf("espnu", "espn u"),
        "espn+" to listOf("espn+", "espn plus"),
        "espn deportes" to listOf("espn deportes", "espn dep"),
        "abc" to listOf("abc", "wabc", "kabc"),
        "cbs" to listOf("cbs", "wcbs", "kcbs"),
        "cbssn" to listOf("cbssn", "cbs sports", "cbs sn"),
        "cbs sports network" to listOf("cbssn", "cbs sports", "cbs sn"),
        "fox" to listOf("fox", "wnyw", "kttv"),
        "fs1" to listOf("fs1", "fox sports 1"),
        "fs2" to listOf("fs2", "fox sports 2"),
        "fox deportes" to listOf("fox deportes", "fox dep"),
        "nbc" to listOf("nbc", "wnbc", "knbc"),
        "nbcsn" to listOf("nbcsn", "nbc sports"),
        "usa" to listOf("usa network", "usa sports", "usa"),
        "usa net" to listOf("usa network", "usa sports", "usa"),
        "peacock" to listOf("peacock", "nbc", "epl", "premier league"),
        "tnt" to listOf("tnt", "tnt sports"),
        "tbs" to listOf("tbs"),
        "trutv" to listOf("trutv", "tru tv"),
        "max" to listOf("max", "tnt", "tbs", "trutv"),
        "nfl net" to listOf("nfl network", "nfl net", "redzone", "nfl"),
        "nfl network" to listOf("nfl network", "nfl net", "redzone", "nfl"),
        "prime video" to listOf("prime video", "amazon prime", "tnf", "nfl"),
        "nba tv" to listOf("nba tv", "nbatv", "nba"),
        "mlb net" to listOf("mlb network", "mlbn", "mlb"),
        "mlb network" to listOf("mlb network", "mlbn", "mlb"),
        "nhl net" to listOf("nhl network", "nhln", "nhl"),
        "nhl network" to listOf("nhl network", "nhln", "nhl"),
        "btn" to listOf("btn", "big ten", "b1g"),
        "big ten network" to listOf("btn", "big ten", "b1g"),
        "secn" to listOf("sec network", "secn", "sec net"),
        "sec network" to listOf("sec network", "secn", "sec net"),
        "accn" to listOf("acc network", "accn", "acc net"),
        "acc network" to listOf("acc network", "accn", "acc net"),
        "paramount+" to listOf("paramount", "cbs", "ucl", "champions league"),
        "apple tv" to listOf("apple tv", "mls", "mls season pass"),
        "apple tv+" to listOf("apple tv", "mls", "mls season pass"),
        "bein sports" to listOf("bein", "bein sports"),
        "tudn" to listOf("tudn", "univision"),
        "telemundo" to listOf("telemundo", "universo"),
        "sky sports" to listOf("sky sports", "sky sport", "sky sp"),
        "tnt sports" to listOf("tnt sports", "bt sport"),
        "dazn" to listOf("dazn"),
        "tsn" to listOf("tsn", "tsn1", "tsn2", "tsn3", "tsn4", "tsn5"),
        "sportsnet" to listOf("sportsnet", "sn1", "sn360"),
        "fanduel" to listOf("fanduel", "bally sports", "bally"),
        "bally sports" to listOf("bally sports", "fanduel", "bally"),
        "yes" to listOf("yes network", "yes"),
        "nesn" to listOf("nesn"),
        "msg" to listOf("msg", "msg sportsnet"),
        "sny" to listOf("sny"),
        "masn" to listOf("masn"),
        "marquee" to listOf("marquee"),
        "altitude" to listOf("altitude"),
        "spectrum" to listOf("spectrum sportsnet", "spectrum"),
        "ion" to listOf("ion", "wnba"),
        "golf" to listOf("golf channel", "golf"),
        "golf channel" to listOf("golf channel", "golf"),
        "tennis" to listOf("tennis channel", "tennis"),
        "tennis channel" to listOf("tennis channel", "tennis"),
        "ufc" to listOf("ufc", "ppv", "fight pass", "espn+"),
        "f1" to listOf("f1", "formula 1", "sky sports f1", "espn")
    )

    data class SportsMatchOptions(
        val countryPriorityCodes: List<String> = listOf("US"),
        val sportsChannelGroup: String = "",
        val preferredVersion: com.example.data.local.StreamVersionPreference =
            com.example.data.local.StreamVersionPreference.BEST_PICTURE,
        val includeHiddenCategories: Boolean = false
    )

    class ChannelMatchIndex(
        val indexedChannels: List<IndexedChannel>,
        val epgByTvg: Map<String, List<IndexedEpg>>,
        val options: SportsMatchOptions = SportsMatchOptions()
    )

    class IndexedChannel(
        val channel: ChannelEntity,
        val chNorm: String,
        val groupNorm: String,
        val lowerTvgId: String,
        val isSportsGroup: Boolean,
        val versionScore: Int,
        val countryCode: String,
        val countryBoost: Int
    )

    class IndexedEpg(
        val title: String,
        val titleNorm: String,
        val startTimeMs: Long,
        val endTimeMs: Long
    )

    private fun detectCountryCode(channel: ChannelEntity, chNorm: String, groupNorm: String): String {
        val hay = " ${channel.name} ${channel.groupTitle} ".uppercase(Locale.US)
        return when {
            hay.contains(" US ") || hay.contains("US:") || hay.contains("US|") || hay.contains("USA") ||
                hay.contains("ESPN") || hay.contains("FS1") || hay.contains("CBS") || hay.contains("NBC") ||
                hay.contains("ABC") || hay.contains("BTN") || hay.contains("SEC NETWORK") || hay.contains("ACC NETWORK") -> "US"
            hay.contains(" UK ") || hay.contains("UK:") || hay.contains("UK|") || hay.contains("SKY SPORTS") ||
                hay.contains("TNT SPORTS") || hay.contains("BT SPORT") || hay.contains("BBC") || hay.contains("ITV") -> "GB"
            hay.contains(" CA ") || hay.contains("CA:") || hay.contains("CA|") || hay.contains("CANADA") ||
                hay.contains("TSN") || hay.contains("SPORTSNET") -> "CA"
            hay.contains(" ES ") || hay.contains("ES:") || hay.contains("SPAIN") || hay.contains("MOVISTAR") ||
                hay.contains("DAZN LALIGA") -> "ES"
            hay.contains(" DE ") || hay.contains("DE:") || hay.contains("GERMANY") || hay.contains("SKY SPORT DE") -> "DE"
            hay.contains(" FR ") || hay.contains("FR:") || hay.contains("FRANCE") || hay.contains("CANAL+") ||
                hay.contains("RMC SPORT") -> "FR"
            hay.contains(" IT ") || hay.contains("IT:") || hay.contains("ITALY") || hay.contains("SKY SPORT UNO") -> "IT"
            hay.contains(" MX ") || hay.contains("MX:") || hay.contains("MEXICO") || hay.contains("TUDN") ||
                hay.contains("TV AZTECA") -> "MX"
            hay.contains(" AU ") || hay.contains("AU:") || hay.contains("AUSTRALIA") || hay.contains("FOX FOOTY") ||
                hay.contains("OPTUS") || hay.contains("STAN SPORT") -> "AU"
            chNorm.contains("bein") || groupNorm.contains("arabic") -> "QA"
            else -> ""
        }
    }

    private fun computeVersionScore(
        ch: ChannelEntity,
        chNorm: String,
        pref: com.example.data.local.StreamVersionPreference
    ): Int {
        val rawUpper = "${ch.name} ${ch.qualityTag}".uppercase(Locale.US)
        val is4k = ch.qualityTag == "4K" || rawUpper.contains("4K") || rawUpper.contains("UHD") || rawUpper.contains("2160")
        val isFhd = ch.qualityTag == "FHD" || rawUpper.contains("FHD") || rawUpper.contains("1080")
        val isHd = ch.qualityTag == "HD" || rawUpper.contains(" HD") || rawUpper.contains("720")
        val isHighFps = rawUpper.contains("60FPS") || rawUpper.contains("50FPS") ||
            rawUpper.contains("60 FPS") || rawUpper.contains("50 FPS") ||
            rawUpper.contains("RAW") || rawUpper.contains("HEVC") || rawUpper.contains("VIP")
        val isLowBitrate = rawUpper.contains("SD") || rawUpper.contains("LQ") ||
            rawUpper.contains("LOW") || rawUpper.contains("MOBILE") || (!is4k && !isFhd && !isHd)

        return when (pref) {
            com.example.data.local.StreamVersionPreference.BEST_PICTURE -> when {
                is4k -> 14
                isFhd -> 10
                isHd -> 5
                else -> 0
            }
            com.example.data.local.StreamVersionPreference.SMOOTHEST_MOTION -> {
                var score = if (isHighFps) 14 else 0
                score += when {
                    isFhd -> 6
                    is4k -> 5
                    isHd -> 4
                    else -> 0
                }
                score
            }
            com.example.data.local.StreamVersionPreference.SLOW_CONNECTION -> when {
                isLowBitrate -> 14
                isHd -> 10
                isFhd -> 4
                else -> 0
            }
        }
    }

    fun buildIndex(
        channels: List<ChannelEntity>,
        epgPrograms: List<EpgProgramEntity>,
        options: SportsMatchOptions = SportsMatchOptions()
    ): ChannelMatchIndex {
        // Respect "Group for Sports" setting, with automatic fallback to all channels if chosen group is empty
        val filteredChannels = if (options.sportsChannelGroup.isNotBlank()) {
            val inGroup = channels.filter { it.groupTitle.equals(options.sportsChannelGroup, ignoreCase = true) }
            inGroup.ifEmpty { channels }
        } else {
            channels
        }

        val normalizedCountries = options.countryPriorityCodes
            .map { if (it == "UK") "GB" else it.uppercase(Locale.US) }

        val indexedChannels = filteredChannels.map { ch ->
            val groupNorm = normalize(ch.groupTitle)
            val chNorm = normalize("${ch.name} ${ch.tvgName}")
            val isSportsGroup = groupNorm.contains("sport") || groupNorm.contains("soccer") ||
                groupNorm.contains("football") || groupNorm.contains("basketball") ||
                groupNorm.contains("baseball") || groupNorm.contains("hockey") ||
                groupNorm.contains("college") || groupNorm.contains("ppv") ||
                groupNorm.contains("nfl") || groupNorm.contains("nba") ||
                groupNorm.contains("mlb") || groupNorm.contains("nhl") ||
                groupNorm.contains("ufc") || groupNorm.contains("mls") ||
                groupNorm.contains("epl") || groupNorm.contains("f1")
            val versionScore = computeVersionScore(ch, chNorm, options.preferredVersion)
            val countryCode = detectCountryCode(ch, chNorm, groupNorm)
            val countryIdx = if (countryCode.isNotEmpty()) normalizedCountries.indexOf(countryCode) else -1
            val countryBoost = if (countryIdx >= 0) (24 - (countryIdx * 4)).coerceAtLeast(4) else 0
            IndexedChannel(
                channel = ch,
                chNorm = chNorm,
                groupNorm = groupNorm,
                lowerTvgId = ch.tvgId.lowercase(Locale.US),
                isSportsGroup = isSportsGroup,
                versionScore = versionScore,
                countryCode = countryCode,
                countryBoost = countryBoost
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

        return ChannelMatchIndex(indexedChannels, epgMap, options)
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
        val awayToken = awayNorm.split(' ').lastOrNull { it.length >= 4 } ?: awayNorm
        val homeToken = homeNorm.split(' ').lastOrNull { it.length >= 4 } ?: homeNorm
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

        val matches = ArrayList<MatchedStreamOption>(10)

        for (ic in index.indexedChannels) {
            var bestScore = 0
            var bestReason = ""

            // 1. Direct team/match name match in channel title (e.g., PPV / League Pass / Direct Event feed)
            val chHasAway = (awayNorm.length >= 3 && ic.chNorm.contains(awayNorm)) ||
                (awayToken.length >= 4 && ic.chNorm.contains(awayToken))
            val chHasHome = (homeNorm.length >= 3 && ic.chNorm.contains(homeNorm)) ||
                (homeToken.length >= 4 && ic.chNorm.contains(homeToken))
            if (chHasAway && chHasHome) {
                bestScore = 100
                bestReason = "Direct Match Feed"
            } else if ((chHasAway || chHasHome) && ic.isSportsGroup &&
                (ic.groupNorm.contains(leagueNorm) || ic.chNorm.contains(leagueNorm) || ic.chNorm.contains("ppv"))
            ) {
                bestScore = 92
                bestReason = "${event.leagueShortName} Team Feed"
            }

            // 2. EPG program title match around kickoff
            if (bestScore < 95 && ic.lowerTvgId.isNotEmpty()) {
                val progs = index.epgByTvg[ic.lowerTvgId]
                if (progs != null) {
                    for (prog in progs) {
                        if (prog.endTimeMs < windowStart || prog.startTimeMs > windowEnd) continue
                        val pNorm = prog.titleNorm
                        val hitsAway = awayNorm.length >= 3 && (pNorm.contains(awayNorm) || pNorm.contains(awayFullNorm) || (awayToken.length >= 4 && pNorm.contains(awayToken)))
                        val hitsHome = homeNorm.length >= 3 && (pNorm.contains(homeNorm) || pNorm.contains(homeFullNorm) || (homeToken.length >= 4 && pNorm.contains(homeToken)))
                        if (hitsAway && hitsHome) {
                            bestScore = 96
                            bestReason = "EPG: ${prog.title}"
                            break
                        } else if ((hitsAway || hitsHome) && leagueNorm.length >= 3 && pNorm.contains(leagueNorm)) {
                            if (bestScore < 84) {
                                bestScore = 84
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

            // 4. Dedicated league channel fallback (e.g., NFL Sunday Ticket, NBA Pass, EPL, MLS)
            if (bestScore == 0 && leagueNorm.length >= 3 && ic.isSportsGroup &&
                (tokenMatch(ic.chNorm, leagueNorm) || tokenMatch(ic.groupNorm, leagueNorm))
            ) {
                bestScore = 55
                bestReason = "${event.leagueShortName} Channel"
            }

            if (bestScore > 0) {
                matches.add(
                    MatchedStreamOption(
                        channel = ic.channel,
                        matchReason = bestReason,
                        confidenceScore = bestScore + ic.countryBoost + ic.versionScore
                    )
                )
            }
        }

        return matches
            .distinctBy { it.channel.id }
            .sortedByDescending { it.confidenceScore }
            .take(10)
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
