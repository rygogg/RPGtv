package com.example.ui.sports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.sports.CollegeConference
import com.example.data.sports.CollegeTeamInfo
import com.example.data.sports.EventPhase
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.SportEvent
import com.example.data.sports.SportsCatalog
import com.example.data.sports.TeamScheduleDetail
import com.example.ui.SportsUiState
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import java.util.Locale

private fun collegePillLabel(league: LeagueDefinition): String = when (league.id) {
    "cfb" -> "Football"
    "ncaam" -> "Men's Basketball"
    "ncaaw" -> "Women's Basketball"
    "ncaa_soccer_m" -> "Men's Soccer"
    "ncaa_soccer_w" -> "Women's Soccer"
    "college_baseball" -> "Baseball"
    "college_softball" -> "Softball"
    "ncaa_volleyball_w" -> "Women's Volleyball"
    "ncaa_volleyball_m" -> "Men's Volleyball"
    else -> league.shortName
}

/**
 * IPTV Deck-inspired College Sports Hub:
 * - Covers all 6 NCAA sports (Football, M/W Basketball, M/W Soccer, Baseball, Softball, W/M Volleyball)
 * - Displays all conferences as division-grouped IPTV Deck Conference Tiles with crest previews & Follow stars
 * - Drills cleanly into any Conference (today's conference games + all teams grid) and any Team (full season schedule)
 */
@Composable
fun CollegeSportsTabContent(
    uiState: SportsUiState,
    followedIds: Set<String>,
    hideScores: Boolean,
    gridColumns: Int,
    onSelectCollegeLeague: (String) -> Unit,
    onOpenConference: (CollegeConference) -> Unit,
    onCloseConference: () -> Unit,
    onOpenTeamSchedule: (CollegeTeamInfo) -> Unit,
    onCloseTeamSchedule: () -> Unit,
    onToggleFollowConference: (leagueId: String, conference: CollegeConference) -> Unit,
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit,
    onOpenLeagueStandings: (String) -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onRefresh: () -> Unit
) {
    val activeTeamSchedule = uiState.activeTeamSchedule
    val activeConference = uiState.selectedCollegeConference

    BackHandler(enabled = activeTeamSchedule != null) {
        onCloseTeamSchedule()
    }
    BackHandler(enabled = activeTeamSchedule == null && activeConference != null) {
        onCloseConference()
    }

    when {
        activeTeamSchedule != null -> {
            CollegeTeamScheduleView(
                detail = activeTeamSchedule,
                isLoading = uiState.isLoadingTeamSchedule,
                followedIds = followedIds,
                hideScores = hideScores,
                gridColumns = gridColumns,
                onBack = onCloseTeamSchedule,
                onToggleFollowTeam = onToggleFollowTeam,
                onOpenMatchCentre = onOpenMatchCentre
            )
        }

        activeConference != null -> {
            CollegeConferenceDetailView(
                conference = activeConference,
                teams = uiState.collegeConferenceTeams,
                isLoadingTeams = uiState.isLoadingCollegeTeams,
                events = uiState.collegeConferenceEvents,
                isLoadingEvents = uiState.isLoadingCollegeConfEvents,
                searchQuery = uiState.searchQuery,
                followedIds = followedIds,
                hideScores = hideScores,
                gridColumns = gridColumns,
                onBack = onCloseConference,
                onToggleFollowConference = { onToggleFollowConference(activeConference.leagueId, activeConference) },
                onToggleFollowTeam = onToggleFollowTeam,
                onOpenTeam = onOpenTeamSchedule,
                onOpenStandings = { onOpenLeagueStandings(activeConference.leagueId) },
                onOpenMatchCentre = onOpenMatchCentre
            )
        }

        else -> {
            CollegeConferencesDirectoryView(
                selectedLeagueId = uiState.selectedCollegeLeagueId,
                conferences = uiState.collegeDirectory?.conferences.orEmpty(),
                isLoading = uiState.isLoadingCollegeDirectory,
                searchQuery = uiState.searchQuery,
                followedIds = followedIds,
                gridColumns = gridColumns,
                onSelectLeague = onSelectCollegeLeague,
                onOpenConference = onOpenConference,
                onOpenTeam = onOpenTeamSchedule,
                onToggleFollowConference = onToggleFollowConference,
                onToggleFollowTeam = onToggleFollowTeam,
                onOpenStandings = onOpenLeagueStandings,
                onRefresh = onRefresh
            )
        }
    }
}

@Composable
private fun CollegeConferencesDirectoryView(
    selectedLeagueId: String,
    conferences: List<CollegeConference>,
    isLoading: Boolean,
    searchQuery: String,
    followedIds: Set<String>,
    gridColumns: Int,
    onSelectLeague: (String) -> Unit,
    onOpenConference: (CollegeConference) -> Unit,
    onOpenTeam: (CollegeTeamInfo) -> Unit,
    onToggleFollowConference: (leagueId: String, conference: CollegeConference) -> Unit,
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit,
    onOpenStandings: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val activeLeague = remember(selectedLeagueId) {
        SportsCatalog.findById(selectedLeagueId) ?: SportsCatalog.collegeLeagues.first()
    }
    val q = searchQuery.trim().lowercase(Locale.US)

    val filteredConferences = remember(conferences, q) {
        if (q.isEmpty()) {
            conferences
        } else {
            conferences.filter { conf ->
                conf.name.lowercase(Locale.US).contains(q) ||
                    conf.shortName.lowercase(Locale.US).contains(q) ||
                    conf.abbreviation.lowercase(Locale.US).contains(q) ||
                    conf.divisionName.lowercase(Locale.US).contains(q) ||
                    conf.teams.any {
                        it.name.lowercase(Locale.US).contains(q) ||
                            it.shortName.lowercase(Locale.US).contains(q) ||
                            it.abbreviation.lowercase(Locale.US).contains(q)
                    }
            }
        }
    }

    val directTeamMatches = remember(conferences, q) {
        if (q.length < 2) {
            emptyList()
        } else {
            conferences.flatMap { it.teams }.filter {
                it.name.lowercase(Locale.US).contains(q) ||
                    it.shortName.lowercase(Locale.US).contains(q) ||
                    it.abbreviation.lowercase(Locale.US).contains(q)
            }.distinctBy { it.id }.take(24)
        }
    }

    val divisionGroups = remember(filteredConferences) {
        filteredConferences.groupBy { it.divisionName.ifBlank { "Conferences" } }.entries.toList()
    }
    val totalTeams = remember(conferences) { conferences.sumOf { it.teams.size } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sports_college_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. All 9 NCAA College Sports Selector
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("college_sport_selector")
            ) {
                items(SportsCatalog.collegeLeagues, key = { it.id }) { league ->
                    val selected = league.id == activeLeague.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                RoundedCornerShape(10.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = selected,
                                onClick = { onSelectLeague(league.id) }
                            )
                            .testTag("college_league_${league.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = collegePillLabel(league),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 2. Active College Sport Banner & Standings Shortcut
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BroadcastNavy.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeLeague.name.uppercase(Locale.US),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (totalTeams > 0) {
                                "${conferences.size} conferences • $totalTeams teams • Select any conference to view teams & live games"
                            } else if (conferences.isNotEmpty()) {
                                "${conferences.size} conferences • Select any conference to load its teams & live games"
                            } else {
                                "Loading conferences and teams from ESPN..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                onClick = { onOpenStandings(activeLeague.id) }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Leaderboard,
                                contentDescription = "Standings for ${activeLeague.name}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Standings",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3. Direct Team Search Results (when searching)
        if (directTeamMatches.isNotEmpty()) {
            item {
                Text(
                    text = "MATCHING TEAMS (${directTeamMatches.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = StadiumEmerald
                )
            }
            val teamRows = directTeamMatches.chunked(gridColumns.coerceAtLeast(1))
            items(teamRows, key = { r -> "search_team_" + r.joinToString("_") { it.id } }) { rowTeams ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTeams.forEach { team ->
                        CollegeTeamGridCard(
                            team = team,
                            isFollowed = followedIds.contains("team:${team.leagueId}:${team.id}"),
                            showConferenceName = true,
                            onClick = { onOpenTeam(team) },
                            onToggleFollow = {
                                onToggleFollowTeam(team.leagueId, team.id, team.name, team.shortName, team.logoUrl)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat((gridColumns - rowTeams.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // 4. Loading / Empty / Division-Grouped Conference Tiles
        if (isLoading && conferences.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Fetching ${activeLeague.name} conferences & teams from ESPN...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (filteredConferences.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SportsEmptyCard(
                        title = if (q.isNotEmpty()) "No conferences or teams match \"$searchQuery\"" else "Conferences currently unavailable",
                        subtitle = if (q.isNotEmpty()) {
                            "Try another school, mascot, or conference name, or switch college sports above."
                        } else {
                            "ESPN may be refreshing this off-season directory. Tap Retry to fetch again."
                        }
                    )
                    if (q.isEmpty()) {
                        Button(onClick = onRefresh, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        } else {
            divisionGroups.forEach { (divisionTitle, divConfs) ->
                item(key = "div_header_$divisionTitle") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "${divisionTitle.uppercase(Locale.US)} (${divConfs.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                val rows = divConfs.chunked(gridColumns.coerceAtLeast(1))
                items(rows, key = { r -> "conf_row_${divisionTitle}_" + r.joinToString("_") { it.id } }) { rowConfs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowConfs.forEach { conf ->
                            val isFollowed = followedIds.contains("conf:${conf.leagueId}:${conf.id}")
                            CollegeConferenceTileCard(
                                conference = conf,
                                isFollowed = isFollowed,
                                onOpen = { onOpenConference(conf) },
                                onToggleFollow = { onToggleFollowConference(conf.leagueId, conf) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((gridColumns - rowConfs.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * IPTV Deck-style Conference Tile: non-focusable container holding a primary focusable tile surface
 * paired with a sibling Follow Star button (no nested D-pad focus traps!).
 */
@Composable
private fun CollegeConferenceTileCard(
    conference: CollegeConference,
    isFollowed: Boolean,
    onOpen: () -> Unit,
    onToggleFollow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewTeams = remember(conference.teams) { conference.teams.take(5) }
    val shape = RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = BroadcastSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isFollowed) TrophyAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                shape = shape
            )
            .testTag("college_conf_tile_${conference.leagueId}_${conference.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .tvRemoteFocusable(
                        shape = RoundedCornerShape(10.dp),
                        onClick = onOpen
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = conference.abbreviation.ifBlank { conference.shortName.take(5) }.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = conference.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (conference.teams.isNotEmpty()) {
                                    "${conference.teams.size} teams • Tap to browse"
                                } else {
                                    "Tap to load teams & games"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    if (previewTeams.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            previewTeams.forEach { t ->
                                TeamCrestAvatar(
                                    logoUrl = t.logoUrl,
                                    abbreviation = t.abbreviation,
                                    accentHex = t.colorHex,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            if (conference.teams.size > previewTeams.size) {
                                Surface(
                                    shape = CircleShape,
                                    color = BroadcastSurfaceElevated
                                ) {
                                    Text(
                                        text = "+${conference.teams.size - previewTeams.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleFollow,
                modifier = Modifier
                    .tvFocusRing(CircleShape)
                    .testTag("college_conf_follow_${conference.id}")
            ) {
                Icon(
                    imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFollowed) "Unfollow ${conference.name}" else "Follow ${conference.name}",
                    tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CollegeConferenceDetailView(
    conference: CollegeConference,
    teams: List<CollegeTeamInfo>,
    isLoadingTeams: Boolean,
    events: List<SportEvent>,
    isLoadingEvents: Boolean,
    searchQuery: String,
    followedIds: Set<String>,
    hideScores: Boolean,
    gridColumns: Int,
    onBack: () -> Unit,
    onToggleFollowConference: () -> Unit,
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit,
    onOpenTeam: (CollegeTeamInfo) -> Unit,
    onOpenStandings: () -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit
) {
    val league = remember(conference.leagueId) { SportsCatalog.findById(conference.leagueId) }
    val isFollowed = followedIds.contains("conf:${conference.leagueId}:${conference.id}")
    val q = searchQuery.trim().lowercase(Locale.US)
    val filteredTeams = remember(teams, q) {
        if (q.isEmpty()) teams else teams.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.shortName.lowercase(Locale.US).contains(q) ||
                it.abbreviation.lowercase(Locale.US).contains(q)
        }
    }
    val teamRows = remember(filteredTeams, gridColumns) { filteredTeams.chunked(gridColumns.coerceAtLeast(1)) }
    val eventRows = remember(events, gridColumns) { events.chunked(gridColumns.coerceAtLeast(1)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("college_conference_detail_${conference.id}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Conference Detail Header
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = BroadcastNavy.copy(alpha = 0.88f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .tvFocusRing(CircleShape)
                            .testTag("college_conf_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to conferences"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conference.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                league?.name,
                                conference.divisionName.takeIf { it.isNotBlank() },
                                if (teams.isNotEmpty()) "${teams.size} teams" else null
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                onClick = onOpenStandings
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text("Table", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFollowed) TrophyAmber.copy(alpha = 0.18f) else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .border(
                                1.dp,
                                if (isFollowed) TrophyAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = isFollowed,
                                onClick = onToggleFollowConference
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFollowed) "Unfollow conference" else "Follow conference",
                                tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (isFollowed) "Following" else "Follow",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Today's Conference Games (when live/scheduled)
        if (events.isNotEmpty() || isLoadingEvents) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CONFERENCE GAMES (${events.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (events.any { it.phase == EventPhase.LIVE }) LiveCrimson else MaterialTheme.colorScheme.primary
                    )
                    if (isLoadingEvents) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    }
                }
            }
            items(eventRows, key = { r -> "conf_ev_" + r.joinToString("_") { it.id } }) { rowEvents ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowEvents.forEach { ev ->
                        BroadcastMatchCard(
                            event = ev,
                            hideScores = hideScores,
                            onClick = { onOpenMatchCentre(ev) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat((gridColumns - rowEvents.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // All Teams in Conference
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "TEAMS IN ${conference.shortName.uppercase(Locale.US)} (${filteredTeams.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (isLoadingTeams && teams.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Loading ${conference.name} teams...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (filteredTeams.isEmpty()) {
            item {
                SportsEmptyCard(
                    title = "No teams listed for ${conference.name}",
                    subtitle = "Try clearing the search query or checking another conference."
                )
            }
        } else {
            items(teamRows, key = { r -> "conf_team_" + r.joinToString("_") { it.id } }) { rowTeams ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTeams.forEach { team ->
                        CollegeTeamGridCard(
                            team = team,
                            isFollowed = followedIds.contains("team:${team.leagueId}:${team.id}"),
                            showConferenceName = false,
                            onClick = { onOpenTeam(team) },
                            onToggleFollow = {
                                onToggleFollowTeam(team.leagueId, team.id, team.name, team.shortName, team.logoUrl)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat((gridColumns - rowTeams.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollegeTeamGridCard(
    team: CollegeTeamInfo,
    isFollowed: Boolean,
    showConferenceName: Boolean,
    onClick: () -> Unit,
    onToggleFollow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = remember(team.colorHex) { parseTeamColor(team.colorHex, Color(0xFF3B82F6)) }
    val shape = RoundedCornerShape(14.dp)

    Surface(
        shape = shape,
        color = BroadcastSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isFollowed) TrophyAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape
            )
            .testTag("college_team_card_${team.leagueId}_${team.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accent.copy(alpha = 0.85f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(10.dp),
                            onClick = onClick
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TeamCrestAvatar(
                            logoUrl = team.logoUrl,
                            abbreviation = team.abbreviation,
                            accentHex = team.colorHex,
                            modifier = Modifier.size(38.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                team.rank?.let { r ->
                                    Text(
                                        text = "#$r",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = TrophyAmber
                                    )
                                }
                                Text(
                                    text = team.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val subtitle = buildString {
                                append(team.abbreviation)
                                if (team.overallRecord.isNotBlank()) append(" • ${team.overallRecord}")
                                if (team.conferenceRecord.isNotBlank()) append(" (${team.conferenceRecord} Conf)")
                                if (showConferenceName && team.conferenceName.isNotBlank()) append(" • ${team.conferenceName}")
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleFollow,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("college_team_follow_${team.id}")
                ) {
                    Icon(
                        imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (isFollowed) "Unfollow ${team.name}" else "Follow ${team.name}",
                        tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CollegeTeamScheduleView(
    detail: TeamScheduleDetail,
    isLoading: Boolean,
    followedIds: Set<String>,
    hideScores: Boolean,
    gridColumns: Int,
    onBack: () -> Unit,
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit
) {
    val team = detail.team
    val isFollowed = followedIds.contains("team:${team.leagueId}:${team.id}")
    val teamColor = remember(team.colorHex) { parseTeamColor(team.colorHex, Color(0xFF1D4ED8)) }
    val liveAndUpcoming = remember(detail.events) {
        detail.events.filter { it.phase != EventPhase.FINAL }
    }
    val completed = remember(detail.events) {
        detail.events.filter { it.phase == EventPhase.FINAL }.reversed()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("college_team_schedule_${team.id}"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Team Banner Header
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = BroadcastSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, teamColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(teamColor.copy(alpha = 0.28f), BroadcastSurface)
                            )
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .tvFocusRing(CircleShape)
                            .testTag("college_team_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to ${team.conferenceName}"
                        )
                    }
                    TeamCrestAvatar(
                        logoUrl = team.logoUrl,
                        abbreviation = team.abbreviation,
                        accentHex = team.colorHex,
                        modifier = Modifier.size(52.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = team.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                detail.league.name,
                                team.conferenceName.takeIf { it.isNotBlank() },
                                detail.seasonRecord.takeIf { it.isNotBlank() },
                                detail.standingSummary.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFollowed) TrophyAmber.copy(alpha = 0.18f) else BroadcastSurfaceElevated,
                        modifier = Modifier
                            .height(48.dp)
                            .border(
                                1.dp,
                                if (isFollowed) TrophyAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = isFollowed,
                                onClick = {
                                    onToggleFollowTeam(team.leagueId, team.id, team.name, team.shortName, team.logoUrl)
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFollowed) "Unfollow ${team.name}" else "Follow ${team.name}",
                                tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isFollowed) "Following" else "Follow",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (isLoading && detail.events.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Loading ${team.shortName} schedule from ESPN...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (detail.events.isEmpty()) {
            item {
                SportsEmptyCard(
                    title = "No scheduled games posted yet",
                    subtitle = "${team.name} may currently be in the off-season. Star the team above to track them automatically."
                )
            }
        } else {
            if (liveAndUpcoming.isNotEmpty()) {
                item {
                    Text(
                        text = "LIVE & UPCOMING SCHEDULE (${liveAndUpcoming.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = StadiumEmerald
                    )
                }
                val rows = liveAndUpcoming.chunked(gridColumns.coerceAtLeast(1))
                items(rows, key = { r -> "team_up_" + r.joinToString("_") { it.id } }) { rowEvents ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowEvents.forEach { ev ->
                            BroadcastMatchCard(
                                event = ev,
                                hideScores = hideScores,
                                onClick = { onOpenMatchCentre(ev) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((gridColumns - rowEvents.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (completed.isNotEmpty()) {
                item {
                    Text(
                        text = "RECENT RESULTS (${completed.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                val rows = completed.chunked(gridColumns.coerceAtLeast(1))
                items(rows, key = { r -> "team_fin_" + r.joinToString("_") { it.id } }) { rowEvents ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowEvents.forEach { ev ->
                            BroadcastMatchCard(
                                event = ev,
                                hideScores = hideScores,
                                onClick = { onOpenMatchCentre(ev) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat((gridColumns - rowEvents.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
