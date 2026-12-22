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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.sports.EventPhase
import com.example.data.sports.MatchCentreDetail
import com.example.data.sports.SportEvent
import com.example.data.sports.TeamLineupEntry
import com.example.data.sports.TeamStatRow
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvRemoteFocusable
import com.example.ui.tvguide.ChannelLogoBadge
import com.example.ui.tvguide.QualityPill
import java.util.Locale

private enum class MatchCentreTab(val label: String) {
    STREAMS("Watch & Info"),
    STATS("Stats"),
    TIMELINE("Timeline"),
    LINEUPS("Lineups"),
    STANDINGS("Table")
}

/**
 * IPTV Deck-style Match Centre: dynamic dual-team-colored scoreboard header + 5 focused tabs
 * (Watch & Info with manual playlist channel finder, Stats with proportional team-color bars,
 * Timeline, Starting Lineups/Rosters, and Live League Table).
 */
@Composable
fun MatchCentreContent(
    detail: MatchCentreDetail,
    isLoading: Boolean,
    hideScores: Boolean,
    isOverlayMode: Boolean = false,
    followedIds: Set<String> = emptySet(),
    manualChannelResults: List<ChannelEntity> = emptyList(),
    isSearchingChannels: Boolean = false,
    onSearchManualChannels: (String) -> Unit = {},
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit = { _, _, _, _, _ -> },
    onClose: () -> Unit,
    onWatchChannel: (ChannelEntity, SportEvent) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onScheduleSingleMatch: (SportEvent) -> Unit,
    onScheduleAllTeamMatches: (SportEvent, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ev = detail.event
    var activeTab by remember(ev.id) { mutableStateOf(MatchCentreTab.STREAMS) }
    var channelSearchText by remember(ev.id) { mutableStateOf("") }

    val awayColor = remember(ev.away.colorHex) { parseTeamColor(ev.away.colorHex, Color(0xFF2563EB)) }
    val homeColor = remember(ev.home.colorHex) { parseTeamColor(ev.home.colorHex, Color(0xFF059669)) }
    val isAwayFollowed = followedIds.contains("team:${ev.leagueId}:${ev.away.id}")
    val isHomeFollowed = followedIds.contains("team:${ev.leagueId}:${ev.home.id}")

    BackHandler(onBack = onClose)

    Surface(
        color = if (isOverlayMode) BroadcastObsidian.copy(alpha = 0.95f) else BroadcastObsidian,
        shape = if (isOverlayMode) RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp) else RoundedCornerShape(0.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("match_centre_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isOverlayMode) Modifier.statusBarsPadding() else Modifier)
        ) {
            // Team-Colored Broadcast Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                awayColor.copy(alpha = 0.34f),
                                BroadcastNavy.copy(alpha = 0.96f),
                                homeColor.copy(alpha = 0.34f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MATCH CENTRE • ${ev.leagueName.uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (detail.headlineNote.isNotBlank()) {
                                Text(
                                    text = detail.headlineNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TrophyAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_match_centre_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }

                    // Main Scoreboard
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Away Team
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            TeamCrestAvatar(ev.away.logoUrl, ev.away.abbreviation, Modifier.size(54.dp), ev.away.colorHex)
                            Text(
                                text = ev.away.shortName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ev.away.record.isNotBlank()) {
                                Text(
                                    text = ev.away.record,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isAwayFollowed) TrophyAmber.copy(alpha = 0.2f) else BroadcastSurface.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(8.dp),
                                        selected = isAwayFollowed,
                                        onClick = {
                                            onToggleFollowTeam(ev.leagueId, ev.away.id, ev.away.name, ev.away.shortName, ev.away.logoUrl)
                                        }
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAwayFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Follow ${ev.away.shortName}",
                                        tint = if (isAwayFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isAwayFollowed) "Following" else "Follow",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAwayFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Center Score & Clock
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            val scoreDisplay = when {
                                ev.phase == EventPhase.UPCOMING -> "VS"
                                hideScores -> "•• - ••"
                                else -> "${ev.away.score} - ${ev.home.score}"
                            }
                            Text(
                                text = scoreDisplay,
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = if (ev.phase == EventPhase.LIVE) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (ev.phase == EventPhase.LIVE) LiveCrimson.copy(alpha = 0.28f) else BroadcastSurface
                            ) {
                                Text(
                                    text = if (ev.phase == EventPhase.UPCOMING) {
                                        formatKickoffCountdown(ev.startTimeMs)
                                    } else {
                                        ev.statusDetail
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ev.phase == EventPhase.LIVE) LiveCrimson else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (detail.oddsSummary.isNotBlank()) {
                                Text(
                                    text = detail.oddsSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Home Team
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            TeamCrestAvatar(ev.home.logoUrl, ev.home.abbreviation, Modifier.size(54.dp), ev.home.colorHex)
                            Text(
                                text = ev.home.shortName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ev.home.record.isNotBlank()) {
                                Text(
                                    text = ev.home.record,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isHomeFollowed) TrophyAmber.copy(alpha = 0.2f) else BroadcastSurface.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(8.dp),
                                        selected = isHomeFollowed,
                                        onClick = {
                                            onToggleFollowTeam(ev.leagueId, ev.home.id, ev.home.name, ev.home.shortName, ev.home.logoUrl)
                                        }
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isHomeFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Follow ${ev.home.shortName}",
                                        tint = if (isHomeFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isHomeFollowed) "Following" else "Follow",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHomeFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Venue / Weather Strip
                    val venueMeta = listOf(
                        detail.venueFull,
                        detail.attendance.takeIf { it.isNotBlank() }?.let { "Att: $it" },
                        detail.weather.takeIf { it.isNotBlank() }
                    ).filterNotNull().filter { it.isNotBlank() }.joinToString(" • ")

                    if (venueMeta.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = venueMeta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 5 Match Centre Section Tabs
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MatchCentreTab.entries, key = { it.name }) { tab ->
                            val selected = activeTab == tab
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else BroadcastSurface.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(10.dp),
                                        selected = selected,
                                        onClick = { activeTab = tab }
                                    )
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tab Body
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isLoading && activeTab != MatchCentreTab.STREAMS) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                }

                when (activeTab) {
                    MatchCentreTab.STREAMS -> {
                        item {
                            Text(
                                text = "MATCHED STREAMS IN YOUR PLAYLISTS (${ev.matchedStreams.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = StadiumEmerald
                            )
                        }

                        if (ev.matchedStreams.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = BroadcastSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Official Broadcast: ${ev.broadcasts.joinToString(", ").ifBlank { "Check local listings" }}.\nNo auto-matched channel found — search your entire playlist below to tune any feed directly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(ev.matchedStreams, key = { it.channel.id }) { option ->
                                MatchStreamOptionRow(
                                    channel = option.channel,
                                    subtitle = "${option.matchReason} • ${option.channel.playlistName}",
                                    onWatch = { onWatchChannel(option.channel, ev) },
                                    onAddToMultiview = { onAddToMultiview(option.channel) }
                                )
                            }
                        }

                        // Recording Rules
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onScheduleSingleMatch(ev) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.FiberManualRecord,
                                        contentDescription = null,
                                        tint = LiveCrimson,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Record Match", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onScheduleAllTeamMatches(ev, ev.home.shortName) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("All ${ev.home.abbreviation} Games", maxLines = 1)
                                }
                            }
                        }

                        // Manual Playlist Channel Finder ("Search Any Channel in My Playlists")
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "FIND ANY CHANNEL IN YOUR PLAYLISTS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = channelSearchText,
                                    onValueChange = {
                                        channelSearchText = it
                                        onSearchManualChannels(it)
                                    },
                                    placeholder = { Text("Type channel name (e.g. ESPN, Sky, PPV, ${ev.home.shortName})...") },
                                    singleLine = true,
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (channelSearchText.isNotEmpty()) {
                                            IconButton(onClick = {
                                                channelSearchText = ""
                                                onSearchManualChannels("")
                                            }) {
                                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                                            }
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = BroadcastSurface,
                                        unfocusedContainerColor = BroadcastSurface
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (isSearchingChannels) {
                            item {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                }
                            }
                        } else if (manualChannelResults.isNotEmpty()) {
                            items(manualChannelResults, key = { "manual_${it.id}" }) { ch ->
                                MatchStreamOptionRow(
                                    channel = ch,
                                    subtitle = "${ch.groupTitle} • ${ch.playlistName}",
                                    onWatch = { onWatchChannel(ch, ev) },
                                    onAddToMultiview = { onAddToMultiview(ch) }
                                )
                            }
                        }
                    }

                    MatchCentreTab.STATS -> {
                        if (hideScores) {
                            item {
                                SportsEmptyCard(
                                    title = "Spoiler Shield is active",
                                    subtitle = "Turn off Hide Scores in the Sports Hub header to inspect period scores and team stats."
                                )
                            }
                        } else {
                            if (detail.lineScores.isNotEmpty()) {
                                item {
                                    LinescoreTableCard(detail = detail)
                                }
                            }
                            if (detail.teamStats.isNotEmpty()) {
                                item {
                                    TeamStatsBarCard(
                                        awayAbbr = ev.away.abbreviation,
                                        homeAbbr = ev.home.abbreviation,
                                        awayColor = awayColor,
                                        homeColor = homeColor,
                                        stats = detail.teamStats
                                    )
                                }
                            }
                            if (detail.awayLeaders.isNotEmpty() || detail.homeLeaders.isNotEmpty()) {
                                item {
                                    TopPerformersCard(detail = detail)
                                }
                            }
                            if (detail.lineScores.isEmpty() && detail.teamStats.isEmpty() && !isLoading) {
                                item {
                                    SportsEmptyCard(
                                        title = "Stats will appear at kickoff",
                                        subtitle = "Live boxscore and period scoring populate automatically once the match begins."
                                    )
                                }
                            }
                        }
                    }

                    MatchCentreTab.TIMELINE -> {
                        if (hideScores) {
                            item {
                                SportsEmptyCard(
                                    title = "Timeline hidden by Spoiler Shield",
                                    subtitle = "Disable Hide Scores to view play-by-play goals and scoring plays."
                                )
                            }
                        } else if (detail.keyPlays.isEmpty()) {
                            item {
                                SportsEmptyCard(
                                    title = "No key plays logged yet",
                                    subtitle = "Goals, touchdowns, cards, and scoring runs will appear here in real time."
                                )
                            }
                        } else {
                            items(detail.keyPlays, key = { it.id }) { play ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (play.isScoringPlay) BroadcastSurface else BroadcastSurfaceElevated.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (play.isScoringPlay) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(
                                            modifier = Modifier.width(68.dp),
                                            horizontalAlignment = Alignment.Start
                                        ) {
                                            Text(
                                                text = listOf(play.period, play.clock).filter { it.isNotBlank() }.joinToString(" "),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (play.teamAbbr.isNotBlank()) {
                                                Text(
                                                    text = play.teamAbbr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TrophyAmber
                                                )
                                            }
                                        }
                                        Text(
                                            text = play.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    MatchCentreTab.LINEUPS -> {
                        if (detail.awayLineup.isEmpty() && detail.homeLineup.isEmpty()) {
                            item {
                                SportsEmptyCard(
                                    title = "Lineups not announced yet",
                                    subtitle = "Starting lineups and active boxscore rosters appear shortly before kickoff or tip-off."
                                )
                            }
                        } else {
                            if (detail.awayLineup.isNotEmpty()) {
                                item {
                                    TeamLineupCard(
                                        teamName = ev.away.name,
                                        accentColor = awayColor,
                                        entries = detail.awayLineup
                                    )
                                }
                            }
                            if (detail.homeLineup.isNotEmpty()) {
                                item {
                                    TeamLineupCard(
                                        teamName = ev.home.name,
                                        accentColor = homeColor,
                                        entries = detail.homeLineup
                                    )
                                }
                            }
                        }
                    }

                    MatchCentreTab.STANDINGS -> {
                        val standings = detail.standings
                        if (standings == null || standings.groups.isEmpty()) {
                            item {
                                SportsEmptyCard(
                                    title = "League table unavailable",
                                    subtitle = "Standings are not published for this event or competition format."
                                )
                            }
                        } else {
                            val highlight = setOf(ev.away.id, ev.home.id)
                            items(standings.groups, key = { "mc_table_${it.groupName}" }) { group ->
                                StandingGroupTableCard(
                                    leagueId = standings.leagueId,
                                    group = group,
                                    isSoccerStyle = standings.isSoccerStyle,
                                    highlightTeamIds = highlight,
                                    followedIds = followedIds,
                                    onToggleFollowTeam = onToggleFollowTeam
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun MatchStreamOptionRow(
    channel: ChannelEntity,
    subtitle: String,
    onWatch: () -> Unit,
    onAddToMultiview: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StadiumEmerald.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChannelLogoBadge(channel = channel, modifier = Modifier.size(36.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    QualityPill(tag = channel.qualityTag)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = StadiumEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onAddToMultiview) {
                Icon(
                    Icons.Filled.GridView,
                    contentDescription = stringResource(R.string.cd_add_multiview),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Button(
                onClick = onWatch,
                colors = ButtonDefaults.buttonColors(containerColor = StadiumEmerald),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tune")
            }
        }
    }
}

@Composable
private fun LinescoreTableCard(detail: MatchCentreDetail) {
    val ev = detail.event
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "SCORING BY PERIOD",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("TEAM", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(60.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                detail.lineScores.forEach { ls ->
                    Text(ls.periodLabel, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("T", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp), color = TrophyAmber)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(ev.away.abbreviation, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(60.dp))
                detail.lineScores.forEach { ls ->
                    Text(ls.awayScore, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
                Text(ev.away.score, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp), fontWeight = FontWeight.Black)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(ev.home.abbreviation, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(60.dp))
                detail.lineScores.forEach { ls ->
                    Text(ls.homeScore, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
                Text(ev.home.score, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp), fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun TeamStatsBarCard(
    awayAbbr: String,
    homeAbbr: String,
    awayColor: Color,
    homeColor: Color,
    stats: List<TeamStatRow>
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(awayAbbr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = awayColor)
                Text("TEAM STATISTICS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(homeAbbr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = homeColor)
            }

            stats.forEach { row ->
                val aNum = extractLeadingFloat(row.awayValue)
                val hNum = extractLeadingFloat(row.homeValue)
                val total = (aNum + hNum).takeIf { it > 0f } ?: 1f
                val awayFraction = (aNum / total).coerceIn(0.08f, 0.92f)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(row.awayValue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Text(row.homeValue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(BroadcastSurfaceElevated),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(awayFraction)
                                .fillMaxHeight()
                                .background(awayColor)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f - awayFraction)
                                .fillMaxHeight()
                                .background(homeColor)
                        )
                    }
                }
            }
        }
    }
}

private fun extractLeadingFloat(raw: String): Float {
    val match = Regex("""\d+(\.\d+)?""").find(raw)
    return match?.value?.toFloatOrNull() ?: 1f
}

@Composable
private fun TopPerformersCard(detail: MatchCentreDetail) {
    val ev = detail.event
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "TOP PERFORMERS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            detail.awayLeaders.forEach { line ->
                Text("${ev.away.abbreviation} • $line", style = MaterialTheme.typography.bodySmall)
            }
            detail.homeLeaders.forEach { line ->
                Text("${ev.home.abbreviation} • $line", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun TeamLineupCard(
    teamName: String,
    accentColor: Color,
    entries: List<TeamLineupEntry>
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = teamName.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            entries.forEach { player ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (player.isStarter) accentColor.copy(alpha = 0.25f) else BroadcastSurfaceElevated,
                        modifier = Modifier.width(38.dp)
                    ) {
                        Text(
                            text = player.jersey.ifBlank { player.position.ifBlank { "•" } },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (player.isStarter) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (player.statsLine.isNotBlank()) {
                            Text(
                                text = player.statsLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (player.position.isNotBlank()) {
                        Text(
                            text = player.position,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
