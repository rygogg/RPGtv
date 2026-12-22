package com.example.data.sports

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

class EspnSportsService(private val httpClient: OkHttpClient) {
    private data class CacheEntry(val fetchedAtMs: Long, val events: List<SportEvent>)
    private data class StandingsCacheEntry(val fetchedAtMs: Long, val standings: LeagueStandings)

    private val scoreboardCache = ConcurrentHashMap<String, CacheEntry>()
    private val standingsCache = ConcurrentHashMap<String, StandingsCacheEntry>()
    private val cacheTtlMs = 45_000L
    private val standingsTtlMs = 300_000L

    private val isoFormats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    )

    suspend fun fetchLeaguesForDate(
        leagues: List<LeagueDefinition>,
        dateKeyYyyyMmDd: String,
        forceRefresh: Boolean = false
    ): List<SportEvent> = coroutineScope {
        leagues.map { league ->
            async(Dispatchers.IO) {
                fetchSingleLeague(league, dateKeyYyyyMmDd, forceRefresh)
            }
        }.awaitAll().flatten()
    }

    suspend fun fetchSingleLeague(
        league: LeagueDefinition,
        dateKeyYyyyMmDd: String,
        forceRefresh: Boolean = false
    ): List<SportEvent> = withContext(Dispatchers.IO) {
        val cacheKey = "${league.id}:$dateKeyYyyyMmDd"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            scoreboardCache[cacheKey]?.let { cached ->
                if (now - cached.fetchedAtMs < cacheTtlMs) {
                    return@withContext cached.events
                }
            }
        }

        val groupParam = league.defaultScoreboardGroup?.let { "&groups=$it" }.orEmpty()
        val limit = if (league.isCollege) 200 else 80
        val url =
            "https://site.api.espn.com/apis/site/v2/sports/${league.espnSport}/${league.espnLeague}/scoreboard?dates=$dateKeyYyyyMmDd$groupParam&limit=$limit"
        var body = executeGet(url)
        var parsed = body?.let { parseScoreboardJson(it, league) }.orEmpty()
        if (parsed.isEmpty() && groupParam.isNotEmpty()) {
            val fallbackUrl =
                "https://site.api.espn.com/apis/site/v2/sports/${league.espnSport}/${league.espnLeague}/scoreboard?dates=$dateKeyYyyyMmDd&limit=$limit"
            body = executeGet(fallbackUrl)
            parsed = body?.let { parseScoreboardJson(it, league) }.orEmpty()
        }
        if (body == null) return@withContext emptyList()
        scoreboardCache[cacheKey] = CacheEntry(now, parsed)
        parsed
    }

    suspend fun fetchStandings(
        league: LeagueDefinition,
        forceRefresh: Boolean = false
    ): LeagueStandings? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            standingsCache[league.id]?.let { cached ->
                if (now - cached.fetchedAtMs < standingsTtlMs) {
                    return@withContext cached.standings
                }
            }
        }
        val url =
            "https://site.api.espn.com/apis/v2/sports/${league.espnSport}/${league.espnLeague}/standings"
        val body = executeGet(url) ?: return@withContext null
        val parsed = parseStandingsJson(body, league) ?: return@withContext null
        standingsCache[league.id] = StandingsCacheEntry(now, parsed)
        parsed
    }

    suspend fun fetchMatchCentre(event: SportEvent): MatchCentreDetail = coroutineScope {
        val summaryDeferred = async(Dispatchers.IO) {
            val url =
                "https://site.api.espn.com/apis/site/v2/sports/${event.espnSport}/${event.espnLeague}/summary?event=${event.id}"
            executeGet(url)
        }
        val standingsDeferred = async(Dispatchers.IO) {
            SportsCatalog.findById(event.leagueId)?.let { league ->
                runCatching { fetchStandings(league, forceRefresh = false) }.getOrNull()
            }
        }

        val body = summaryDeferred.await()
        val standings = standingsDeferred.await()

        if (body.isNullOrBlank()) {
            return@coroutineScope MatchCentreDetail(
                event = event,
                venueFull = event.venue.ifBlank { "Broadcast Venue TBD" },
                attendance = "",
                headlineNote = "",
                lineScores = emptyList(),
                teamStats = emptyList(),
                keyPlays = emptyList(),
                awayLeaders = emptyList(),
                homeLeaders = emptyList(),
                standings = standings
            )
        }
        parseMatchCentreJson(body, event).copy(standings = standings)
    }

    private fun executeGet(url: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Mozilla/5.0 (Android; RPGtv)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseScoreboardJson(jsonStr: String, league: LeagueDefinition): List<SportEvent> {
        val results = mutableListOf<SportEvent>()
        try {
            val root = JSONObject(jsonStr)
            val eventsArr = root.optJSONArray("events") ?: return emptyList()

            for (i in 0 until eventsArr.length()) {
                val ev = eventsArr.optJSONObject(i) ?: continue
                val id = ev.optString("id")
                if (id.isBlank()) continue
                val name = ev.optString("name", "")
                val shortName = ev.optString("shortName", name)
                val dateStr = ev.optString("date", "")
                val startMs = parseIsoDate(dateStr)

                val competitions = ev.optJSONArray("competitions")
                val comp = competitions?.optJSONObject(0) ?: continue
                val competitorsArr = comp.optJSONArray("competitors")

                var home: CompetitorInfo? = null
                var away: CompetitorInfo? = null

                if (competitorsArr != null && competitorsArr.length() >= 2) {
                    for (c in 0 until competitorsArr.length()) {
                        val cObj = competitorsArr.optJSONObject(c) ?: continue
                        val parsed = parseCompetitor(cObj)
                        if (parsed.isHome) home = parsed else away = parsed
                    }
                    if (home == null || away == null) {
                        away = parseCompetitor(competitorsArr.getJSONObject(0))
                        home = parseCompetitor(competitorsArr.getJSONObject(1))
                    }
                } else {
                    val fallbackAway = CompetitorInfo(
                        id = "${id}_event",
                        name = shortName.ifBlank { name },
                        shortName = league.shortName,
                        abbreviation = league.shortName.take(4).uppercase(Locale.US),
                        logoUrl = "",
                        score = "",
                        record = "",
                        isHome = false
                    )
                    val fallbackHome = CompetitorInfo(
                        id = "${id}_field",
                        name = league.name,
                        shortName = "Field",
                        abbreviation = "LIVE",
                        logoUrl = "",
                        score = "",
                        record = "",
                        isHome = true
                    )
                    away = fallbackAway
                    home = fallbackHome
                }

                if (home == null || away == null) continue

                val isUsa = isUsaTeam(away) || isUsaTeam(home)
                if (league.filterUsaOnly && !isUsa) continue

                val statusObj = comp.optJSONObject("status") ?: ev.optJSONObject("status")
                val typeObj = statusObj?.optJSONObject("type")
                val stateStr = typeObj?.optString("state", "pre").orEmpty().lowercase(Locale.US)
                val phase = when (stateStr) {
                    "in" -> EventPhase.LIVE
                    "post" -> EventPhase.FINAL
                    else -> EventPhase.UPCOMING
                }
                val statusDetail = typeObj?.optString("shortDetail")
                    ?.takeIf { it.isNotBlank() }
                    ?: typeObj?.optString("description")
                    ?: "Scheduled"

                val broadcasts = extractBroadcasts(comp)
                val venueObj = comp.optJSONObject("venue")
                val venueName = venueObj?.optString("fullName").orEmpty()

                results.add(
                    SportEvent(
                        id = id,
                        leagueId = league.id,
                        leagueName = league.name,
                        leagueShortName = league.shortName,
                        espnSport = league.espnSport,
                        espnLeague = league.espnLeague,
                        category = league.category,
                        name = name,
                        shortName = shortName,
                        startTimeMs = startMs,
                        phase = phase,
                        statusDetail = statusDetail,
                        away = away,
                        home = home,
                        broadcasts = broadcasts,
                        venue = venueName,
                        isUsaNationalMatch = isUsa && league.category == SportCategory.WORLD_CUP_USA
                    )
                )
            }
        } catch (_: Exception) {
            // Gracefully ignore malformed individual league payloads
        }
        return results
    }

    private fun parseCompetitor(obj: JSONObject): CompetitorInfo {
        val teamObj = obj.optJSONObject("team")
        val athleteObj = obj.optJSONObject("athlete")
        val id = teamObj?.optString("id")
            ?: athleteObj?.optString("id")
            ?: obj.optString("id", "")
        val name = teamObj?.optString("displayName")
            ?: athleteObj?.optString("displayName")
            ?: obj.optString("displayName", "TBD")
        val shortName = teamObj?.optString("shortDisplayName")
            ?.takeIf { it.isNotBlank() }
            ?: athleteObj?.optString("shortName")
            ?: name
        val abbr = teamObj?.optString("abbreviation")
            ?.takeIf { it.isNotBlank() }
            ?: shortName.take(3).uppercase(Locale.US)
        val logo = teamObj?.optString("logo")
            ?.takeIf { it.isNotBlank() }
            ?: teamObj?.optJSONArray("logos")?.optJSONObject(0)?.optString("href")
            ?: athleteObj?.optJSONObject("flag")?.optString("href")
            ?: ""
        val score = obj.optString("score", "")
        val recordsArr = obj.optJSONArray("records")
        val record = recordsArr?.optJSONObject(0)?.optString("summary", "").orEmpty()
        val curatedRank = obj.optJSONObject("curatedRank")?.optInt("current", 99) ?: 99
        val rank = if (curatedRank in 1..25) curatedRank else null
        val isHome = obj.optString("homeAway", "").equals("home", ignoreCase = true)
        val isWinner = obj.optBoolean("winner", false)
        val colorHex = teamObj?.optString("color", "").orEmpty()

        return CompetitorInfo(
            id = id,
            name = name,
            shortName = shortName,
            abbreviation = abbr,
            logoUrl = logo,
            score = score,
            record = record,
            rank = rank,
            isHome = isHome,
            isWinner = isWinner,
            colorHex = colorHex
        )
    }

    private fun isUsaTeam(c: CompetitorInfo): Boolean {
        val n = c.name.lowercase(Locale.US)
        val a = c.abbreviation.uppercase(Locale.US)
        return a == "USA" || n.contains("united states") || n == "usa" || n.contains("usmnt") || n.contains("uswnt")
    }

    private fun extractBroadcasts(comp: JSONObject): List<String> {
        val names = LinkedHashSet<String>()
        val broadcastsArr = comp.optJSONArray("broadcasts")
        if (broadcastsArr != null) {
            for (i in 0 until broadcastsArr.length()) {
                val b = broadcastsArr.optJSONObject(i) ?: continue
                val nArr = b.optJSONArray("names")
                if (nArr != null) {
                    for (j in 0 until nArr.length()) {
                        val n = nArr.optString(j).trim()
                        if (n.isNotEmpty()) names.add(n)
                    }
                }
            }
        }
        val geoArr = comp.optJSONArray("geoBroadcasts")
        if (geoArr != null) {
            for (i in 0 until geoArr.length()) {
                val g = geoArr.optJSONObject(i) ?: continue
                val media = g.optJSONObject("media")?.optString("shortName").orEmpty().trim()
                if (media.isNotEmpty()) names.add(media)
            }
        }
        return names.toList()
    }

    private fun parseStandingsJson(jsonStr: String, league: LeagueDefinition): LeagueStandings? {
        return try {
            val root = JSONObject(jsonStr)
            val isSoccer = league.espnSport.equals("soccer", ignoreCase = true)
            val groups = mutableListOf<StandingGroup>()

            fun collectStandingsNodes(node: JSONObject, parentName: String) {
                val nodeName = node.optString("name").ifBlank { node.optString("abbreviation") }.ifBlank { parentName }
                val standingsObj = node.optJSONObject("standings")
                val entries = standingsObj?.optJSONArray("entries")
                if (entries != null && entries.length() > 0) {
                    val rows = parseStandingEntries(entries, isSoccer)
                    if (rows.isNotEmpty()) {
                        groups.add(StandingGroup(groupName = nodeName.ifBlank { league.name }, rows = rows))
                    }
                }
                val children = node.optJSONArray("children")
                if (children != null) {
                    for (i in 0 until children.length()) {
                        val child = children.optJSONObject(i) ?: continue
                        collectStandingsNodes(child, nodeName)
                    }
                }
            }

            collectStandingsNodes(root, league.name)
            if (groups.isEmpty()) null else LeagueStandings(
                leagueId = league.id,
                leagueName = league.name,
                isSoccerStyle = isSoccer,
                groups = groups
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseStandingEntries(entries: JSONArray, isSoccer: Boolean): List<StandingRow> {
        val rows = mutableListOf<StandingRow>()
        for (i in 0 until entries.length()) {
            val entry = entries.optJSONObject(i) ?: continue
            val team = entry.optJSONObject("team") ?: continue
            val teamId = team.optString("id")
            val teamName = team.optString("displayName").ifBlank { team.optString("name", "Team") }
            val shortName = team.optString("shortDisplayName").ifBlank { teamName }
            val abbr = team.optString("abbreviation").ifBlank { shortName.take(3).uppercase(Locale.US) }
            val logoUrl = team.optJSONArray("logos")?.optJSONObject(0)?.optString("href")
                ?: team.optString("logo")

            val statMap = mutableMapOf<String, String>()
            val statsArr = entry.optJSONArray("stats")
            if (statsArr != null) {
                for (s in 0 until statsArr.length()) {
                    val st = statsArr.optJSONObject(s) ?: continue
                    val nameKey = st.optString("name").lowercase(Locale.US)
                    val abbrKey = st.optString("abbreviation").lowercase(Locale.US)
                    val dv = st.optString("displayValue").ifBlank { st.optString("value") }
                    if (nameKey.isNotBlank() && dv.isNotBlank()) statMap[nameKey] = dv
                    if (abbrKey.isNotBlank() && dv.isNotBlank()) statMap.putIfAbsent(abbrKey, dv)
                }
            }

            val rank = statMap["rank"]?.toIntOrNull()
                ?: statMap["playoffseed"]?.toIntOrNull()
                ?: (i + 1)
            val played = statMap["gamesplayed"] ?: statMap["gp"] ?: "-"
            val wins = statMap["wins"] ?: statMap["w"] ?: "0"
            val losses = statMap["losses"] ?: statMap["l"] ?: "0"
            val draws = statMap["ties"] ?: statMap["d"] ?: statMap["otlosses"] ?: statMap["otl"] ?: "0"
            val pointsOrPct = if (isSoccer) {
                statMap["points"] ?: statMap["pts"] ?: "0"
            } else {
                statMap["points"] ?: statMap["winpercent"] ?: statMap["pct"] ?: "-"
            }
            val diffOrGb = if (isSoccer) {
                statMap["pointdifferential"] ?: statMap["gd"] ?: "0"
            } else {
                statMap["gamesbehind"] ?: statMap["gb"] ?: statMap["differential"] ?: statMap["diff"] ?: "-"
            }
            val streak = statMap["streak"] ?: statMap["strk"] ?: ""

            rows.add(
                StandingRow(
                    rank = rank,
                    teamId = teamId,
                    teamName = teamName,
                    teamShortName = shortName,
                    teamAbbr = abbr,
                    logoUrl = logoUrl,
                    played = played,
                    wins = wins,
                    losses = losses,
                    drawsOrTies = draws,
                    pointsOrPct = pointsOrPct,
                    diffOrGb = diffOrGb,
                    streak = streak
                )
            )
        }
        return rows.sortedBy { it.rank }
    }

    private fun parseMatchCentreJson(jsonStr: String, event: SportEvent): MatchCentreDetail {
        var venueFull = event.venue
        var attendance = ""
        var headlineNote = ""
        var weather = ""
        var oddsSummary = ""
        val lineScores = mutableListOf<LineScoreEntry>()
        val teamStats = mutableListOf<TeamStatRow>()
        val keyPlays = mutableListOf<KeyMatchPlay>()
        val awayLeaders = mutableListOf<String>()
        val homeLeaders = mutableListOf<String>()
        val awayLineup = mutableListOf<TeamLineupEntry>()
        val homeLineup = mutableListOf<TeamLineupEntry>()

        try {
            val root = JSONObject(jsonStr)
            val gameInfo = root.optJSONObject("gameInfo")
            val venueObj = gameInfo?.optJSONObject("venue")
            if (venueObj != null) {
                val vName = venueObj.optString("fullName")
                val city = venueObj.optJSONObject("address")?.optString("city").orEmpty()
                val state = venueObj.optJSONObject("address")?.optString("state").orEmpty()
                venueFull = listOf(vName, city, state).filter { it.isNotBlank() }.joinToString(", ")
            }
            val att = gameInfo?.optInt("attendance", 0) ?: 0
            if (att > 0) attendance = "%,d".format(Locale.US, att)

            val weatherObj = gameInfo?.optJSONObject("weather")
            if (weatherObj != null) {
                val display = weatherObj.optString("displayValue")
                val temp = weatherObj.optInt("temperature", -999)
                weather = listOfNotNull(
                    if (temp > -100) "${temp}°F" else null,
                    display.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
            }

            // Odds / Spread summary
            val pickcenter = root.optJSONArray("pickcenter")
            val odds0 = pickcenter?.optJSONObject(0)
            if (odds0 != null) {
                val details = odds0.optString("details")
                val ou = odds0.optDouble("overUnder", 0.0)
                oddsSummary = listOfNotNull(
                    details.takeIf { it.isNotBlank() },
                    if (ou > 0.0) "O/U $ou" else null
                ).joinToString(" • ")
            }

            // Header linescores & note
            val header = root.optJSONObject("header")
            val comp0 = header?.optJSONArray("competitions")?.optJSONObject(0)
            headlineNote = comp0?.optJSONArray("notes")?.optJSONObject(0)?.optString("headline").orEmpty()

            val periodPrefix = when (event.espnSport.lowercase(Locale.US)) {
                "football", "basketball" -> "Q"
                "baseball" -> ""
                "hockey" -> "P"
                "soccer" -> "H"
                else -> "P"
            }

            val hComps = comp0?.optJSONArray("competitors")
            if (hComps != null && hComps.length() >= 2) {
                var homeLS: JSONArray? = null
                var awayLS: JSONArray? = null
                for (i in 0 until hComps.length()) {
                    val c = hComps.optJSONObject(i) ?: continue
                    val ls = c.optJSONArray("linescores")
                    if (c.optString("homeAway") == "home") homeLS = ls else awayLS = ls
                }
                val count = maxOf(homeLS?.length() ?: 0, awayLS?.length() ?: 0)
                for (p in 0 until count) {
                    val aVal = awayLS?.optJSONObject(p)?.optString("displayValue", "-") ?: "-"
                    val hVal = homeLS?.optJSONObject(p)?.optString("displayValue", "-") ?: "-"
                    val pLabel = if (periodPrefix.isEmpty()) "${p + 1}" else "$periodPrefix${p + 1}"
                    lineScores.add(LineScoreEntry(pLabel, aVal, hVal))
                }
            }

            // Boxscore team statistics
            val boxscore = root.optJSONObject("boxscore")
            val teamsArr = boxscore?.optJSONArray("teams")
            if (teamsArr != null && teamsArr.length() >= 2) {
                var awayStatsArr: JSONArray? = null
                var homeStatsArr: JSONArray? = null
                for (i in 0 until teamsArr.length()) {
                    val tObj = teamsArr.optJSONObject(i) ?: continue
                    val tId = tObj.optJSONObject("team")?.optString("id").orEmpty()
                    val stats = tObj.optJSONArray("statistics")
                    if (tId == event.home.id || tObj.optString("homeAway") == "home") {
                        homeStatsArr = stats
                    } else {
                        awayStatsArr = stats
                    }
                }
                if (awayStatsArr == null && teamsArr.length() >= 2) {
                    awayStatsArr = teamsArr.optJSONObject(0)?.optJSONArray("statistics")
                    homeStatsArr = teamsArr.optJSONObject(1)?.optJSONArray("statistics")
                }
                val homeStatMap = mutableMapOf<String, String>()
                if (homeStatsArr != null) {
                    for (i in 0 until homeStatsArr.length()) {
                        val s = homeStatsArr.optJSONObject(i) ?: continue
                        val label = s.optString("label").ifBlank { s.optString("name") }
                        val valStr = s.optString("displayValue")
                        if (label.isNotBlank() && valStr.isNotBlank()) homeStatMap[label] = valStr
                    }
                }
                if (awayStatsArr != null) {
                    for (i in 0 until minOf(awayStatsArr.length(), 14)) {
                        val s = awayStatsArr.optJSONObject(i) ?: continue
                        val label = s.optString("label").ifBlank { s.optString("name") }
                        val awayVal = s.optString("displayValue")
                        val homeVal = homeStatMap[label] ?: "-"
                        if (label.isNotBlank() && awayVal.isNotBlank()) {
                            teamStats.add(TeamStatRow(label, awayVal, homeVal))
                        }
                    }
                }
            }

            // Lineups / Rosters (Soccer uses top-level "rosters"; US sports use "boxscore.players")
            val rostersArr = root.optJSONArray("rosters")
            if (rostersArr != null) {
                for (r in 0 until rostersArr.length()) {
                    val rObj = rostersArr.optJSONObject(r) ?: continue
                    val isHomeRoster = rObj.optString("homeAway").equals("home", ignoreCase = true) ||
                        rObj.optJSONObject("team")?.optString("id") == event.home.id
                    val rosterItems = rObj.optJSONArray("roster") ?: continue
                    val target = if (isHomeRoster) homeLineup else awayLineup
                    for (p in 0 until minOf(rosterItems.length(), 20)) {
                        val pObj = rosterItems.optJSONObject(p) ?: continue
                        val athlete = pObj.optJSONObject("athlete") ?: continue
                        val pName = athlete.optString("displayName").ifBlank { athlete.optString("shortName") }
                        if (pName.isBlank()) continue
                        val jersey = pObj.optString("jersey").ifBlank { athlete.optString("jersey") }
                        val pos = pObj.optJSONObject("position")?.optString("abbreviation").orEmpty()
                        val starter = pObj.optBoolean("starter", p < 11)
                        target.add(TeamLineupEntry(pName, jersey, pos, starter))
                    }
                }
            }

            if (awayLineup.isEmpty() && homeLineup.isEmpty()) {
                val playersArr = boxscore?.optJSONArray("players")
                if (playersArr != null) {
                    for (t in 0 until playersArr.length()) {
                        val teamPlayers = playersArr.optJSONObject(t) ?: continue
                        val teamId = teamPlayers.optJSONObject("team")?.optString("id").orEmpty()
                        val isHomeTeam = teamId == event.home.id || (t == 1 && teamId != event.away.id)
                        val target = if (isHomeTeam) homeLineup else awayLineup
                        val statsGroups = teamPlayers.optJSONArray("statistics") ?: continue
                        val seenNames = HashSet<String>()
                        for (g in 0 until minOf(statsGroups.length(), 2)) {
                            val grp = statsGroups.optJSONObject(g) ?: continue
                            val labels = grp.optJSONArray("labels")
                            val athletes = grp.optJSONArray("athletes") ?: continue
                            for (a in 0 until minOf(athletes.length(), 12)) {
                                val aObj = athletes.optJSONObject(a) ?: continue
                                val athlete = aObj.optJSONObject("athlete") ?: continue
                                val pName = athlete.optString("displayName").ifBlank { athlete.optString("shortName") }
                                if (pName.isBlank() || !seenNames.add(pName)) continue
                                val jersey = athlete.optString("jersey")
                                val pos = athlete.optJSONObject("position")?.optString("abbreviation").orEmpty()
                                val starter = aObj.optBoolean("starter", a < 5)
                                val statVals = aObj.optJSONArray("stats")
                                val statSummary = buildString {
                                    if (statVals != null && labels != null) {
                                        val maxCols = minOf(statVals.length(), labels.length(), 3)
                                        for (c in 0 until maxCols) {
                                            val lbl = labels.optString(c)
                                            val v = statVals.optString(c)
                                            if (lbl.isNotBlank() && v.isNotBlank()) {
                                                if (isNotEmpty()) append(" • ")
                                                append("$lbl $v")
                                            }
                                        }
                                    }
                                }
                                target.add(TeamLineupEntry(pName, jersey, pos, starter, statSummary))
                            }
                        }
                    }
                }
            }

            // Scoring plays / Key events
            val scoringPlays = root.optJSONArray("scoringPlays")
                ?: root.optJSONArray("keyEvents")
                ?: root.optJSONArray("plays")
            if (scoringPlays != null) {
                val startIdx = (scoringPlays.length() - 20).coerceAtLeast(0)
                for (i in scoringPlays.length() - 1 downTo startIdx) {
                    val p = scoringPlays.optJSONObject(i) ?: continue
                    val text = p.optString("text").ifBlank { p.optString("shortText") }
                    if (text.isBlank()) continue
                    val clock = p.optJSONObject("clock")?.optString("displayValue").orEmpty()
                    val periodNum = p.optJSONObject("period")?.optInt("number", 0) ?: 0
                    val period = if (periodNum > 0) "${periodPrefix.ifEmpty { "P" }}$periodNum" else ""
                    val isScoring = p.optBoolean("scoringPlay", true)
                    val tAbbr = p.optJSONObject("team")?.optString("abbreviation").orEmpty()
                    keyPlays.add(
                        KeyMatchPlay(
                            id = p.optString("id", "$i"),
                            clock = clock,
                            period = period,
                            text = text,
                            isScoringPlay = isScoring,
                            teamAbbr = tAbbr
                        )
                    )
                }
            }

            // Leaders
            val leadersArr = root.optJSONArray("leaders")
            if (leadersArr != null) {
                for (i in 0 until leadersArr.length()) {
                    val teamLeaders = leadersArr.optJSONObject(i) ?: continue
                    val teamId = teamLeaders.optJSONObject("team")?.optString("id").orEmpty()
                    val cats = teamLeaders.optJSONArray("leaders") ?: continue
                    for (c in 0 until minOf(cats.length(), 4)) {
                        val cat = cats.optJSONObject(c) ?: continue
                        val catName = cat.optString("shortDisplayName").ifBlank { cat.optString("displayName") }
                        val top = cat.optJSONArray("leaders")?.optJSONObject(0) ?: continue
                        val athlete = top.optJSONObject("athlete")?.optString("shortName").orEmpty()
                        val statVal = top.optString("displayValue").orEmpty()
                        if (athlete.isNotBlank() && statVal.isNotBlank()) {
                            val summary = "$catName: $athlete ($statVal)"
                            if (teamId == event.home.id) homeLeaders.add(summary) else awayLeaders.add(summary)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Keep partial parsed data
        }

        return MatchCentreDetail(
            event = event,
            venueFull = venueFull.ifBlank { "Venue TBD" },
            attendance = attendance,
            headlineNote = headlineNote,
            weather = weather,
            oddsSummary = oddsSummary,
            lineScores = lineScores,
            teamStats = teamStats,
            keyPlays = keyPlays,
            awayLeaders = awayLeaders,
            homeLeaders = homeLeaders,
            awayLineup = awayLineup,
            homeLineup = homeLineup
        )
    }

    private fun parseIsoDate(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        for (pattern in isoFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val parsed = sdf.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next
            }
        }
        return System.currentTimeMillis()
    }
}
