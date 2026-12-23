package com.example.data.sports

import com.example.data.local.ChannelEntity

enum class SportsHubTab(val id: String, val label: String) {
    FOR_YOU("for_you", "For you"),
    EVENTS("events", "Events"),
    LIVE("live", "Live Now"),
    COLLEGE("college", "College"),
    CHANNELS("channels", "Sports Channels"),
    STANDINGS("standings", "Standings"),
    FOLLOWING("following", "Following")
}

enum class LiveAlertKind {
    GOAL_OR_SCORE,
    FINAL_RESULT,
    START_REMINDER
}

enum class EventPhase {
    LIVE,
    UPCOMING,
    FINAL
}

data class CompetitorInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val abbreviation: String,
    val logoUrl: String,
    val score: String,
    val record: String,
    val rank: Int? = null,
    val isHome: Boolean = false,
    val isWinner: Boolean = false,
    val colorHex: String = ""
)

data class MatchedStreamOption(
    val channel: ChannelEntity,
    val matchReason: String,
    val confidenceScore: Int
)

data class SportEvent(
    val id: String,
    val leagueId: String,
    val leagueName: String,
    val leagueShortName: String,
    val espnSport: String,
    val espnLeague: String,
    val category: SportCategory,
    val name: String,
    val shortName: String,
    val startTimeMs: Long,
    val phase: EventPhase,
    val statusDetail: String, // e.g., "Q3 08:14", "67'", "Top 7th", "Final", "7:30 PM ET"
    val away: CompetitorInfo,
    val home: CompetitorInfo,
    val broadcasts: List<String>,
    val venue: String,
    val isUsaNationalMatch: Boolean = false,
    val matchedStreams: List<MatchedStreamOption> = emptyList(),
    val isFollowed: Boolean = false
)

data class TeamStatRow(
    val label: String,
    val awayValue: String,
    val homeValue: String
)

data class KeyMatchPlay(
    val id: String,
    val clock: String,
    val period: String,
    val text: String,
    val isScoringPlay: Boolean,
    val teamAbbr: String = ""
)

data class LineScoreEntry(
    val periodLabel: String,
    val awayScore: String,
    val homeScore: String
)

data class TeamLineupEntry(
    val name: String,
    val jersey: String,
    val position: String,
    val isStarter: Boolean,
    val statsLine: String = ""
)

data class StandingRow(
    val rank: Int,
    val teamId: String,
    val teamName: String,
    val teamShortName: String,
    val teamAbbr: String,
    val logoUrl: String,
    val played: String,
    val wins: String,
    val losses: String,
    val drawsOrTies: String,
    val pointsOrPct: String,
    val diffOrGb: String,
    val streak: String
)

data class StandingGroup(
    val groupName: String,
    val rows: List<StandingRow>
)

data class LeagueStandings(
    val leagueId: String,
    val leagueName: String,
    val isSoccerStyle: Boolean,
    val groups: List<StandingGroup>
)

data class MatchCentreDetail(
    val event: SportEvent,
    val venueFull: String,
    val attendance: String,
    val headlineNote: String,
    val weather: String = "",
    val oddsSummary: String = "",
    val lineScores: List<LineScoreEntry>,
    val teamStats: List<TeamStatRow>,
    val keyPlays: List<KeyMatchPlay>,
    val awayLeaders: List<String>,
    val homeLeaders: List<String>,
    val awayLineup: List<TeamLineupEntry> = emptyList(),
    val homeLineup: List<TeamLineupEntry> = emptyList(),
    val standings: LeagueStandings? = null
)

data class LiveScoreAlert(
    val eventId: String,
    val leagueShortName: String,
    val summaryText: String,
    val statusDetail: String,
    val kind: LiveAlertKind = LiveAlertKind.GOAL_OR_SCORE,
    val timestampMs: Long = System.currentTimeMillis()
)

data class CollegeTeamInfo(
    val id: String,
    val leagueId: String,
    val conferenceId: String,
    val conferenceName: String,
    val name: String,
    val shortName: String,
    val abbreviation: String,
    val logoUrl: String,
    val colorHex: String = "",
    val overallRecord: String = "",
    val conferenceRecord: String = "",
    val rank: Int? = null
)

data class CollegeConference(
    val id: String,
    val leagueId: String,
    val name: String,
    val shortName: String,
    val abbreviation: String,
    val divisionName: String = "",
    val logoUrl: String = "",
    val teams: List<CollegeTeamInfo> = emptyList()
)

data class CollegeSportDirectory(
    val leagueId: String,
    val leagueName: String,
    val conferences: List<CollegeConference>
)

data class TeamScheduleDetail(
    val team: CollegeTeamInfo,
    val league: LeagueDefinition,
    val seasonRecord: String = "",
    val standingSummary: String = "",
    val events: List<SportEvent> = emptyList()
)
