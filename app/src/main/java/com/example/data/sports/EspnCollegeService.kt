package com.example.data.sports

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Fetches live NCAA / College conferences, teams, conference scoreboards, and team schedules
 * from ESPN's public site API with multi-endpoint merging so all 6 college sports
 * (Football, M/W Basketball, M/W Soccer, Baseball, Softball, W/M Volleyball) load cleanly.
 */
class EspnCollegeService(
    private val httpClient: OkHttpClient,
    private val sportsService: EspnSportsService
) {
    private data class DirectoryCacheEntry(val fetchedAtMs: Long, val directory: CollegeSportDirectory)
    private data class ConfTeamsCacheEntry(val fetchedAtMs: Long, val teams: List<CollegeTeamInfo>)
    private data class ScheduleCacheEntry(val fetchedAtMs: Long, val detail: TeamScheduleDetail)

    private val directoryCache = ConcurrentHashMap<String, DirectoryCacheEntry>()
    private val conferenceTeamsCache = ConcurrentHashMap<String, ConfTeamsCacheEntry>()
    private val scheduleCache = ConcurrentHashMap<String, ScheduleCacheEntry>()

    private val directoryTtlMs = 20 * 60_000L
    private val scheduleTtlMs = 2 * 60_000L

    private fun candidatePaths(league: LeagueDefinition): List<Pair<String, String>> {
        val base = mutableListOf(league.espnSport to league.espnLeague)
        when (league.id) {
            "college_softball" -> base.add("softball" to "college-softball")
            "ncaa_soccer_m" -> base.add("soccer" to "college-men")
            "ncaa_soccer_w" -> base.add("soccer" to "college-women")
            "ncaa_volleyball_w" -> base.add("volleyball" to "college-women")
            "ncaa_volleyball_m" -> base.add("volleyball" to "college-men")
        }
        return base.distinct()
    }

    suspend fun fetchCollegeDirectory(
        league: LeagueDefinition,
        forceRefresh: Boolean = false
    ): CollegeSportDirectory = coroutineScope {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            directoryCache[league.id]?.let { cached ->
                if (now - cached.fetchedAtMs < directoryTtlMs && cached.directory.conferences.isNotEmpty()) {
                    return@coroutineScope cached.directory
                }
            }
        }

        val groupsDeferred = async(Dispatchers.IO) {
            fetchFirstSuccessful(league) { sport, lg ->
                "https://site.api.espn.com/apis/site/v2/sports/$sport/$lg/groups"
            }
        }
        val standingsDeferred = async(Dispatchers.IO) {
            fetchFirstSuccessful(league) { sport, lg ->
                "https://site.api.espn.com/apis/v2/sports/$sport/$lg/standings"
            }
        }

        val groupsBody = groupsDeferred.await()
        val standingsBody = standingsDeferred.await()

        val fromGroups = groupsBody?.let { parseGroupsJson(it, league) }.orEmpty()
        val fromStandings = standingsBody?.let { parseStandingsConferencesJson(it, league) }.orEmpty()

        var merged = mergeConferences(fromGroups, fromStandings)

        // If conferences exist but have no teams attached, or no conferences came back at all,
        // fetch the full /teams?limit=1000 catalog to group or populate teams immediately.
        val allTeamsEmpty = merged.isEmpty() || merged.all { it.teams.isEmpty() }
        if (allTeamsEmpty) {
            val teamsBody = withContext(Dispatchers.IO) {
                fetchFirstSuccessful(league) { sport, lg ->
                    "https://site.api.espn.com/apis/site/v2/sports/$sport/$lg/teams?limit=1000"
                }
            }
            if (!teamsBody.isNullOrBlank()) {
                val parsedTeamsByConf = parseAllTeamsWithGroups(teamsBody, league)
                if (merged.isEmpty()) {
                    merged = parsedTeamsByConf
                } else {
                    val teamsByConfId = parsedTeamsByConf.associateBy { it.id }
                    val teamsByConfName = parsedTeamsByConf.associateBy { normalizeKey(it.name) }
                    merged = merged.map { conf ->
                        if (conf.teams.isNotEmpty()) {
                            conf
                        } else {
                            val match = teamsByConfId[conf.id]
                                ?: teamsByConfName[normalizeKey(conf.name)]
                                ?: teamsByConfName[normalizeKey(conf.shortName)]
                            if (match != null && match.teams.isNotEmpty()) {
                                conf.copy(
                                    teams = match.teams.map {
                                        it.copy(conferenceId = conf.id, conferenceName = conf.name)
                                    }
                                )
                            } else {
                                conf
                            }
                        }
                    }
                }
            }
        }

        // Order power/major conferences first inside each division, then alphabetically
        val sorted = merged.sortedWith(
            compareBy<CollegeConference>(
                { divisionSortRank(it.divisionName) },
                { powerConferenceRank(it.name, it.abbreviation) },
                { it.name.lowercase(Locale.US) }
            )
        )

        val directory = CollegeSportDirectory(
            leagueId = league.id,
            leagueName = league.name,
            conferences = sorted
        )
        if (sorted.isNotEmpty()) {
            directoryCache[league.id] = DirectoryCacheEntry(now, directory)
        }
        directory
    }

    suspend fun fetchConferenceTeams(
        league: LeagueDefinition,
        conference: CollegeConference,
        forceRefresh: Boolean = false
    ): List<CollegeTeamInfo> = withContext(Dispatchers.IO) {
        if (!forceRefresh && conference.teams.isNotEmpty()) {
            return@withContext conference.teams
        }
        val cacheKey = "${league.id}:${conference.id}"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            conferenceTeamsCache[cacheKey]?.let { cached ->
                if (now - cached.fetchedAtMs < directoryTtlMs) {
                    return@withContext cached.teams
                }
            }
        }
        val body = fetchFirstSuccessful(league) { sport, lg ->
            "https://site.api.espn.com/apis/site/v2/sports/$sport/$lg/teams?groups=${conference.id}&limit=120"
        } ?: return@withContext conference.teams

        val parsed = parseFlatTeamsList(body, league, conference.id, conference.name)
            .sortedBy { it.name.lowercase(Locale.US) }
        if (parsed.isNotEmpty()) {
            conferenceTeamsCache[cacheKey] = ConfTeamsCacheEntry(now, parsed)
        }
        parsed.ifEmpty { conference.teams }
    }

    suspend fun fetchConferenceScoreboard(
        league: LeagueDefinition,
        conferenceId: String,
        dateKeyYyyyMmDd: String
    ): List<SportEvent> = withContext(Dispatchers.IO) {
        val body = fetchFirstSuccessful(league) { sport, lg ->
            "https://site.api.espn.com/apis/site/v2/sports/$sport/$lg/scoreboard?groups=$conferenceId&dates=$dateKeyYyyyMmDd&limit=100"
        } ?: return@withContext emptyList()
        sportsService.parseScoreboardJson(body, league)
    }

    suspend fun fetchTeamSchedule(
        league: LeagueDefinition,
        team: CollegeTeamInfo,
        forceRefresh: Boolean = false
    ): TeamScheduleDetail = withContext(Dispatchers.IO) {
        val cacheKey = "${league.id}:${team.id}"
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            scheduleCache[cacheKey]?.let { cached ->
                if (now - cached.fetchedAtMs < scheduleTtlMs) {
                    return@withContext cached.detail
                }
            }
        }
        val body = fetchFirstSuccessful(league) { sport, lg ->
            "https://site.api.espn.com/apis/site/v2/sports/$sport/$lg/teams/${team.id}/schedule"
        }
        if (body.isNullOrBlank()) {
            return@withContext TeamScheduleDetail(
                team = team,
                league = league,
                seasonRecord = team.overallRecord
            )
        }
        val detail = parseTeamScheduleJson(body, league, team)
        scheduleCache[cacheKey] = ScheduleCacheEntry(now, detail)
        detail
    }

    private fun fetchFirstSuccessful(
        league: LeagueDefinition,
        urlBuilder: (sport: String, leagueSlug: String) -> String
    ): String? {
        for ((sport, lg) in candidatePaths(league)) {
            val body = executeGet(urlBuilder(sport, lg))
            if (!body.isNullOrBlank()) return body
        }
        return null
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

    private fun parseGroupsJson(jsonStr: String, league: LeagueDefinition): List<CollegeConference> {
        val results = mutableListOf<CollegeConference>()
        val seenIds = HashSet<String>()
        try {
            val root = JSONObject(jsonStr)
            val topGroups = root.optJSONArray("groups") ?: return emptyList()

            fun walk(node: JSONObject, divisionLabel: String) {
                val id = node.optString("id").trim()
                val name = node.optString("name").ifBlank { node.optString("shortName") }.trim()
                val shortName = node.optString("shortName").ifBlank { node.optString("abbreviation") }.ifBlank { name }.trim()
                val abbr = node.optString("abbreviation").ifBlank { shortName.take(6).uppercase(Locale.US) }.trim()
                val isConf = node.optBoolean("isConference", false)
                val logo = node.optString("logo")
                    .ifBlank { node.optJSONArray("logos")?.optJSONObject(0)?.optString("href").orEmpty() }
                val children = node.optJSONArray("children")
                val teamsArr = node.optJSONArray("teams")

                val hasChildren = children != null && children.length() > 0
                val isDivisionWrapper = !isConf && hasChildren && (teamsArr == null || teamsArr.length() == 0)

                if (isDivisionWrapper) {
                    val nextDiv = name.ifBlank { divisionLabel }
                    for (i in 0 until children!!.length()) {
                        val child = children.optJSONObject(i) ?: continue
                        walk(child, nextDiv)
                    }
                    return
                }

                // If this conference itself has sub-divisions (e.g., East/West divisions), collect teams from both
                val collectedTeams = mutableListOf<CollegeTeamInfo>()
                if (teamsArr != null) {
                    collectedTeams.addAll(parseTeamsJsonArray(teamsArr, league, id, name))
                }
                if (hasChildren) {
                    for (i in 0 until children!!.length()) {
                        val sub = children.optJSONObject(i) ?: continue
                        val subTeams = sub.optJSONArray("teams")
                        if (subTeams != null) {
                            collectedTeams.addAll(parseTeamsJsonArray(subTeams, league, id, name))
                        }
                    }
                }

                if (id.isNotBlank() && name.isNotBlank() && seenIds.add(id)) {
                    results.add(
                        CollegeConference(
                            id = id,
                            leagueId = league.id,
                            name = name,
                            shortName = shortName,
                            abbreviation = abbr,
                            divisionName = divisionLabel.ifBlank { defaultDivisionLabel(league) },
                            logoUrl = logo,
                            teams = collectedTeams.distinctBy { it.id }.sortedBy { it.name.lowercase(Locale.US) }
                        )
                    )
                }
            }

            for (i in 0 until topGroups.length()) {
                val g = topGroups.optJSONObject(i) ?: continue
                walk(g, "")
            }
        } catch (_: Exception) {
            // Return whatever parsed cleanly
        }
        return results
    }

    private fun parseStandingsConferencesJson(jsonStr: String, league: LeagueDefinition): List<CollegeConference> {
        val results = mutableListOf<CollegeConference>()
        val seenKeys = HashSet<String>()
        try {
            val root = JSONObject(jsonStr)

            fun extractEntries(entries: JSONArray, confId: String, confName: String): List<CollegeTeamInfo> {
                val teams = mutableListOf<CollegeTeamInfo>()
                for (i in 0 until entries.length()) {
                    val entry = entries.optJSONObject(i) ?: continue
                    val teamObj = entry.optJSONObject("team") ?: continue
                    val tId = teamObj.optString("id").trim()
                    if (tId.isBlank()) continue
                    val tName = teamObj.optString("displayName").ifBlank { teamObj.optString("name", "Team") }
                    val tShort = teamObj.optString("shortDisplayName").ifBlank { tName }
                    val tAbbr = teamObj.optString("abbreviation").ifBlank { tShort.take(4).uppercase(Locale.US) }
                    val tLogo = teamObj.optJSONArray("logos")?.optJSONObject(0)?.optString("href")
                        ?.takeIf { it.isNotBlank() }
                        ?: teamObj.optString("logo")
                    val tColor = teamObj.optString("color")

                    val statsMap = mutableMapOf<String, String>()
                    val statsArr = entry.optJSONArray("stats")
                    if (statsArr != null) {
                        for (s in 0 until statsArr.length()) {
                            val st = statsArr.optJSONObject(s) ?: continue
                            val k = st.optString("name").lowercase(Locale.US)
                            val abbrK = st.optString("abbreviation").lowercase(Locale.US)
                            val dv = st.optString("displayValue").ifBlank { st.optString("value") }
                            if (k.isNotBlank() && dv.isNotBlank()) statsMap[k] = dv
                            if (abbrK.isNotBlank() && dv.isNotBlank()) statsMap.putIfAbsent(abbrK, dv)
                        }
                    }

                    val overall = statsMap["overall"]
                        ?: run {
                            val w = statsMap["wins"] ?: statsMap["w"]
                            val l = statsMap["losses"] ?: statsMap["l"]
                            val t = statsMap["ties"] ?: statsMap["d"]
                            when {
                                w != null && l != null && !t.isNullOrBlank() && t != "0" -> "$w-$l-$t"
                                w != null && l != null -> "$w-$l"
                                else -> ""
                            }
                        }
                    val confRec = statsMap["vs. conf."] ?: statsMap["conf"] ?: statsMap["conference"] ?: ""
                    val rank = statsMap["rank"]?.toIntOrNull()?.takeIf { it in 1..25 }

                    teams.add(
                        CollegeTeamInfo(
                            id = tId,
                            leagueId = league.id,
                            conferenceId = confId,
                            conferenceName = confName,
                            name = tName,
                            shortName = tShort,
                            abbreviation = tAbbr,
                            logoUrl = tLogo,
                            colorHex = tColor,
                            overallRecord = overall,
                            conferenceRecord = confRec,
                            rank = rank
                        )
                    )
                }
                return teams
            }

            fun walk(node: JSONObject, divisionLabel: String) {
                val id = node.optString("id").trim()
                val name = node.optString("name").ifBlank { node.optString("shortName") }.trim()
                val shortName = node.optString("shortName").ifBlank { node.optString("abbreviation") }.ifBlank { name }.trim()
                val abbr = node.optString("abbreviation").ifBlank { shortName.take(6).uppercase(Locale.US) }.trim()
                val isConf = node.optBoolean("isConference", false)
                val entries = node.optJSONObject("standings")?.optJSONArray("entries")
                val children = node.optJSONArray("children")

                if (entries != null && entries.length() > 0 && name.isNotBlank()) {
                    val confId = id.ifBlank { normalizeKey(name) }
                    val key = "${confId}_${normalizeKey(name)}"
                    if (seenKeys.add(key)) {
                        val teams = extractEntries(entries, confId, name)
                        if (teams.isNotEmpty()) {
                            results.add(
                                CollegeConference(
                                    id = confId,
                                    leagueId = league.id,
                                    name = name,
                                    shortName = shortName,
                                    abbreviation = abbr,
                                    divisionName = divisionLabel.ifBlank { defaultDivisionLabel(league) },
                                    teams = teams
                                )
                            )
                        }
                    }
                    return
                }

                if (children != null && children.length() > 0) {
                    // Check if children are sub-divisions of this conference (e.g., East / West inside a conference)
                    if (isConf && name.isNotBlank()) {
                        val confId = id.ifBlank { normalizeKey(name) }
                        val combinedTeams = mutableListOf<CollegeTeamInfo>()
                        for (i in 0 until children.length()) {
                            val sub = children.optJSONObject(i) ?: continue
                            val subEntries = sub.optJSONObject("standings")?.optJSONArray("entries")
                            if (subEntries != null) {
                                combinedTeams.addAll(extractEntries(subEntries, confId, name))
                            }
                        }
                        if (combinedTeams.isNotEmpty() && seenKeys.add("${confId}_${normalizeKey(name)}")) {
                            results.add(
                                CollegeConference(
                                    id = confId,
                                    leagueId = league.id,
                                    name = name,
                                    shortName = shortName,
                                    abbreviation = abbr,
                                    divisionName = divisionLabel.ifBlank { defaultDivisionLabel(league) },
                                    teams = combinedTeams.distinctBy { it.id }
                                )
                            )
                            return
                        }
                    }

                    val nextDiv = if (name.isNotBlank() && !name.equals(league.name, ignoreCase = true)) {
                        name
                    } else {
                        divisionLabel
                    }
                    for (i in 0 until children.length()) {
                        val child = children.optJSONObject(i) ?: continue
                        walk(child, nextDiv)
                    }
                }
            }

            walk(root, "")
        } catch (_: Exception) {
            // Ignore malformed standings node
        }
        return results
    }

    private fun parseAllTeamsWithGroups(jsonStr: String, league: LeagueDefinition): List<CollegeConference> {
        val grouped = LinkedHashMap<String, MutableList<CollegeTeamInfo>>()
        val confNames = HashMap<String, Pair<String, String>>() // confId -> (name, shortName)
        try {
            val root = JSONObject(jsonStr)
            val teamWrappers = extractTeamObjectsArray(root) ?: return emptyList()
            for (i in 0 until teamWrappers.length()) {
                val raw = teamWrappers.optJSONObject(i) ?: continue
                val teamObj = raw.optJSONObject("team") ?: raw
                val tId = teamObj.optString("id").trim()
                if (tId.isBlank()) continue

                val grpObj = teamObj.optJSONObject("groups")
                val confId = grpObj?.optString("id")?.takeIf { it.isNotBlank() } ?: "all_${league.id}"
                val confName = grpObj?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: grpObj?.optString("shortName")?.takeIf { it.isNotBlank() }
                    ?: "All ${league.name} Teams"
                val confShort = grpObj?.optString("shortName")?.takeIf { it.isNotBlank() }
                    ?: grpObj?.optString("abbreviation")?.takeIf { it.isNotBlank() }
                    ?: confName

                confNames.putIfAbsent(confId, confName to confShort)
                val teamInfo = parseSingleTeamObject(teamObj, league, confId, confName) ?: continue
                grouped.getOrPut(confId) { mutableListOf() }.add(teamInfo)
            }
        } catch (_: Exception) {
            // Return partial
        }

        return grouped.entries.map { (confId, teams) ->
            val (cName, cShort) = confNames[confId] ?: (league.name to league.shortName)
            CollegeConference(
                id = confId,
                leagueId = league.id,
                name = cName,
                shortName = cShort,
                abbreviation = cShort.take(6).uppercase(Locale.US),
                divisionName = defaultDivisionLabel(league),
                teams = teams.distinctBy { it.id }.sortedBy { it.name.lowercase(Locale.US) }
            )
        }
    }

    private fun parseFlatTeamsList(
        jsonStr: String,
        league: LeagueDefinition,
        confId: String,
        confName: String
    ): List<CollegeTeamInfo> {
        return try {
            val root = JSONObject(jsonStr)
            val arr = extractTeamObjectsArray(root) ?: return emptyList()
            parseTeamsJsonArray(arr, league, confId, confName)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun extractTeamObjectsArray(root: JSONObject): JSONArray? {
        root.optJSONArray("teams")?.let { if (it.length() > 0) return it }
        val sports = root.optJSONArray("sports") ?: return null
        val sport0 = sports.optJSONObject(0) ?: return null
        val leagues = sport0.optJSONArray("leagues") ?: return null
        val league0 = leagues.optJSONObject(0) ?: return null
        return league0.optJSONArray("teams")
    }

    private fun parseTeamsJsonArray(
        arr: JSONArray,
        league: LeagueDefinition,
        confId: String,
        confName: String
    ): List<CollegeTeamInfo> {
        val out = mutableListOf<CollegeTeamInfo>()
        for (i in 0 until arr.length()) {
            val raw = arr.optJSONObject(i) ?: continue
            val teamObj = raw.optJSONObject("team") ?: raw
            parseSingleTeamObject(teamObj, league, confId, confName)?.let { out.add(it) }
        }
        return out
    }

    private fun parseSingleTeamObject(
        teamObj: JSONObject,
        league: LeagueDefinition,
        confId: String,
        confName: String
    ): CollegeTeamInfo? {
        val id = teamObj.optString("id").trim()
        if (id.isBlank()) return null
        val name = teamObj.optString("displayName").ifBlank { teamObj.optString("name") }.trim()
        if (name.isBlank()) return null
        val shortName = teamObj.optString("shortDisplayName").ifBlank { teamObj.optString("nickname") }.ifBlank { name }.trim()
        val abbr = teamObj.optString("abbreviation").ifBlank { shortName.take(4).uppercase(Locale.US) }.trim()
        val logo = teamObj.optJSONArray("logos")?.optJSONObject(0)?.optString("href")
            ?.takeIf { it.isNotBlank() }
            ?: teamObj.optString("logo")
        val color = teamObj.optString("color")
        val record = teamObj.optJSONObject("record")?.optJSONArray("items")
            ?.optJSONObject(0)?.optString("summary").orEmpty()
        return CollegeTeamInfo(
            id = id,
            leagueId = league.id,
            conferenceId = confId,
            conferenceName = confName,
            name = name,
            shortName = shortName,
            abbreviation = abbr,
            logoUrl = logo,
            colorHex = color,
            overallRecord = record
        )
    }

    private fun mergeConferences(
        fromGroups: List<CollegeConference>,
        fromStandings: List<CollegeConference>
    ): List<CollegeConference> {
        if (fromGroups.isEmpty()) return fromStandings
        if (fromStandings.isEmpty()) return fromGroups

        val standingsById = fromStandings.associateBy { it.id }
        val standingsByName = fromStandings.associateBy { normalizeKey(it.name) }
        val standingsByShort = fromStandings.associateBy { normalizeKey(it.shortName) }
        val usedStandingKeys = HashSet<String>()

        val merged = mutableListOf<CollegeConference>()
        fromGroups.forEach { grp ->
            val match = standingsById[grp.id]
                ?: standingsByName[normalizeKey(grp.name)]
                ?: standingsByShort[normalizeKey(grp.shortName)]
            if (match != null) {
                usedStandingKeys.add(match.id)
                usedStandingKeys.add(normalizeKey(match.name))
                val mergedTeams = mergeTeamLists(grp.teams, match.teams, grp.id, grp.name)
                merged.add(
                    grp.copy(
                        divisionName = grp.divisionName.ifBlank { match.divisionName },
                        teams = mergedTeams
                    )
                )
            } else {
                merged.add(grp)
            }
        }

        fromStandings.forEach { st ->
            if (!usedStandingKeys.contains(st.id) && !usedStandingKeys.contains(normalizeKey(st.name))) {
                merged.add(st)
            }
        }
        return merged
    }

    private fun mergeTeamLists(
        base: List<CollegeTeamInfo>,
        withRecords: List<CollegeTeamInfo>,
        confId: String,
        confName: String
    ): List<CollegeTeamInfo> {
        if (base.isEmpty()) return withRecords.map { it.copy(conferenceId = confId, conferenceName = confName) }
        if (withRecords.isEmpty()) return base
        val recById = withRecords.associateBy { it.id }
        val combined = LinkedHashMap<String, CollegeTeamInfo>()
        withRecords.forEach { t ->
            combined[t.id] = t.copy(conferenceId = confId, conferenceName = confName)
        }
        base.forEach { t ->
            val existing = recById[t.id]
            if (existing == null) {
                combined[t.id] = t.copy(conferenceId = confId, conferenceName = confName)
            } else if (existing.logoUrl.isBlank() && t.logoUrl.isNotBlank()) {
                combined[t.id] = existing.copy(logoUrl = t.logoUrl, colorHex = existing.colorHex.ifBlank { t.colorHex })
            }
        }
        return combined.values.toList()
    }

    private fun parseTeamScheduleJson(
        jsonStr: String,
        league: LeagueDefinition,
        team: CollegeTeamInfo
    ): TeamScheduleDetail {
        val events = sportsService.parseScoreboardJson(jsonStr, league)
            .sortedBy { it.startTimeMs }
        var seasonRec = team.overallRecord
        var standingSum = ""
        try {
            val root = JSONObject(jsonStr)
            val tObj = root.optJSONObject("team")
            if (tObj != null) {
                seasonRec = tObj.optString("recordSummary").ifBlank { seasonRec }
                standingSum = tObj.optString("standingSummary").orEmpty()
            }
        } catch (_: Exception) {
            // Keep defaults
        }
        return TeamScheduleDetail(
            team = team.copy(overallRecord = seasonRec.ifBlank { team.overallRecord }),
            league = league,
            seasonRecord = seasonRec,
            standingSummary = standingSum,
            events = events
        )
    }

    private fun normalizeKey(raw: String): String =
        raw.lowercase(Locale.US)
            .replace("conference", "")
            .replace("athletic", "")
            .replace(Regex("[^a-z0-9]"), "")

    private fun defaultDivisionLabel(league: LeagueDefinition): String = when (league.id) {
        "cfb" -> "NCAA Division I"
        "ncaa_volleyball_m" -> "NCAA Men's Volleyball"
        else -> "NCAA Division I"
    }

    private fun divisionSortRank(division: String): Int {
        val d = division.lowercase(Locale.US)
        return when {
            d.contains("fbs") -> 0
            d.contains("fcs") -> 1
            d.contains("division i") || d.contains("div i") -> 0
            d.contains("division ii") -> 2
            d.contains("division iii") -> 3
            else -> 1
        }
    }

    private fun powerConferenceRank(name: String, abbr: String): Int {
        val hay = "${name.lowercase(Locale.US)} ${abbr.lowercase(Locale.US)}"
        return when {
            hay.contains("southeastern") || abbr.equals("SEC", true) -> 0
            hay.contains("big ten") || abbr.equals("B1G", true) -> 1
            hay.contains("atlantic coast") || abbr.equals("ACC", true) -> 2
            hay.contains("big 12") -> 3
            hay.contains("big east") -> 4
            hay.contains("pac-12") || hay.contains("pac 12") -> 5
            hay.contains("american athletic") || abbr.equals("AAC", true) -> 6
            hay.contains("mountain west") || abbr.equals("MW", true) -> 7
            hay.contains("sun belt") -> 8
            hay.contains("atlantic 10") || abbr.equals("A10", true) -> 9
            hay.contains("west coast") || abbr.equals("WCC", true) -> 10
            hay.contains("missouri valley") -> 11
            hay.contains("ivy league") -> 12
            else -> 50
        }
    }
}
