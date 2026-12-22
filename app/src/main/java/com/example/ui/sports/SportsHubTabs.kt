package com.example.ui.sports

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.LeagueStandings
import com.example.data.sports.SportEvent
import com.example.data.sports.SportsCatalog
import com.example.data.sports.StandingGroup
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvRemoteFocusable
import com.example.ui.tvguide.ChannelLogoBadge
import com.example.ui.tvguide.QualityPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SportsChannelFilter(val label: String) {
    ALL("All Sports"),
    NETWORKS("ESPN & Networks"),
    US_PRO("NFL / NBA / MLB / NHL"),
    SOCCER("Soccer & World"),
    COMBAT_MOTOR("UFC / F1 / PPV")
}

/**
 * Dedicated IPTV Deck "Sports Channels" Tab: full catalog of sports networks from the user's
 * playlists with Now & Next EPG progress, group sub-filters, 1-click Watch, and +Multiview.
 */
@Composable
fun SportsChannelsTabContent(
    sportsChannels: List<ChannelEntity>,
    epgByTvgId: Map<String, List<EpgProgramEntity>>,
    searchQuery: String,
    gridColumns: Int,
    onWatchChannel: (ChannelEntity, String) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(SportsChannelFilter.ALL) }
    val nowMs = remember { System.currentTimeMillis() }

    val filtered = remember(sportsChannels, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        sportsChannels.filter { ch ->
            val hay = "${ch.name} ${ch.groupTitle} ${ch.tvgName}".lowercase(Locale.US)
            if (q.isNotEmpty() && !hay.contains(q)) return@filter false
            when (selectedFilter) {
                SportsChannelFilter.ALL -> true
                SportsChannelFilter.NETWORKS ->
                    hay.contains("espn") || hay.contains("fox") || hay.contains("fs1") ||
                        hay.contains("cbs") || hay.contains("nbc") || hay.contains("tnt") ||
                        hay.contains("tbs") || hay.contains("sky") || hay.contains("btn") ||
                        hay.contains("sec") || hay.contains("acc")
                SportsChannelFilter.US_PRO ->
                    hay.contains("nfl") || hay.contains("nba") || hay.contains("mlb") ||
                        hay.contains("nhl") || hay.contains("redzone") || hay.contains("college")
                SportsChannelFilter.SOCCER ->
                    hay.contains("soccer") || hay.contains("epl") || hay.contains("mls") ||
                        hay.contains("bein") || hay.contains("tudn") || hay.contains("peacock") ||
                        hay.contains("paramount") || hay.contains("champions")
                SportsChannelFilter.COMBAT_MOTOR ->
                    hay.contains("ufc") || hay.contains("ppv") || hay.contains("f1") ||
                        hay.contains("dazn") || hay.contains("boxing") || hay.contains("mma") ||
                        hay.contains("golf") || hay.contains("tennis")
            }
        }
    }

    val rows = remember(filtered, gridColumns) { filtered.chunked(gridColumns.coerceAtLeast(1)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sports_channels_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SportsChannelFilter.entries, key = { it.name }) { filter ->
                    val active = selectedFilter == filter
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = active,
                                onClick = { selectedFilter = filter }
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                SportsEmptyCard(
                    title = "No sports channels match this filter",
                    subtitle = "Switch channel categories above or add an M3U / Xtream playlist with sports feeds."
                )
            }
        } else {
            item {
                Text(
                    text = "${filtered.size} SPORTS CHANNELS AVAILABLE NOW",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(rows, key = { row -> row.joinToString("_") { it.id.toString() } }) { rowChannels ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowChannels.forEach { ch ->
                        val programs = epgByTvgId[ch.tvgId.lowercase(Locale.US)].orEmpty()
                        val nowProg = programs.firstOrNull { it.startTimeMs <= nowMs && it.endTimeMs >= nowMs }
                        val nextProg = programs.firstOrNull { it.startTimeMs > nowMs }
                        SportsChannelNetworkCard(
                            channel = ch,
                            nowProgram = nowProg,
                            nextProgram = nextProg,
                            nowMs = nowMs,
                            onWatch = { onWatchChannel(ch, nowProg?.title ?: ch.name) },
                            onAddToMultiview = { onAddToMultiview(ch) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat((gridColumns - rowChannels.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SportsChannelNetworkCard(
    channel: ChannelEntity,
    nowProgram: EpgProgramEntity?,
    nextProgram: EpgProgramEntity?,
    nowMs: Long,
    onWatch: () -> Unit,
    onAddToMultiview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember(nowProgram, nowMs) {
        if (nowProgram == null || nowProgram.endTimeMs <= nowProgram.startTimeMs) {
            0f
        } else {
            ((nowMs - nowProgram.startTimeMs).toFloat() / (nowProgram.endTimeMs - nowProgram.startTimeMs).toFloat())
                .coerceIn(0f, 1f)
        }
    }
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChannelLogoBadge(channel = channel, modifier = Modifier.size(40.dp))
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
                        text = "${channel.groupTitle} • ${channel.playlistName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (nowProgram != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "NOW: ${nowProgram.title}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = StadiumEmerald,
                        trackColor = BroadcastSurfaceElevated
                    )
                    if (nextProgram != null) {
                        Text(
                            text = "NEXT ${timeFmt.format(Date(nextProgram.startTimeMs))}: ${nextProgram.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Text(
                    text = "Live sports broadcast feed ready",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onWatch,
                    colors = ButtonDefaults.buttonColors(containerColor = StadiumEmerald),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Watch")
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BroadcastSurfaceElevated,
                    modifier = Modifier
                        .size(48.dp)
                        .tvRemoteFocusable(shape = RoundedCornerShape(10.dp), onClick = onAddToMultiview)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = "Add to Multiview",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private val standingsLeaguesOrder = listOf(
    "cfb", "ncaam", "ncaaw", "ncaa_soccer_m", "ncaa_soccer_w",
    "college_baseball", "college_softball", "ncaa_volleyball_w", "ncaa_volleyball_m",
    "nba", "nfl", "mlb", "nhl", "epl", "ucl", "laliga", "bundesliga", "seriea", "mls", "ligamx", "wnba"
)

/**
 * Dedicated IPTV Deck "Standings" Tab: real live league & college conference tables from ESPN.
 */
@Composable
fun SportsStandingsTabContent(
    selectedLeagueId: String,
    standings: LeagueStandings?,
    isLoading: Boolean,
    followedIds: Set<String>,
    onSelectLeague: (String) -> Unit,
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit
) {
    val leagues = remember {
        standingsLeaguesOrder.mapNotNull { SportsCatalog.findById(it) }
    }
    var selectedConferenceFilter by remember(selectedLeagueId) { mutableStateOf<String?>(null) }
    val visibleGroups = remember(standings, selectedConferenceFilter) {
        val all = standings?.groups.orEmpty()
        if (selectedConferenceFilter == null) all else all.filter { it.groupName == selectedConferenceFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sports_standings_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(leagues, key = { it.id }) { league ->
                    val selected = league.id == selectedLeagueId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = selected,
                                onClick = { onSelectLeague(league.id) }
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = league.shortName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Conference quick-filter strip when a league (like College Football or Basketball) has many conferences
        if (standings != null && standings.groups.size > 4) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "conf_all") {
                        val active = selectedConferenceFilter == null
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                            modifier = Modifier
                                .height(48.dp)
                                .tvRemoteFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = active,
                                    onClick = { selectedConferenceFilter = null }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = "All Conferences (${standings.groups.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    items(standings.groups, key = { "filter_${it.groupName}" }) { grp ->
                        val active = selectedConferenceFilter == grp.groupName
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                            modifier = Modifier
                                .height(48.dp)
                                .tvRemoteFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = active,
                                    onClick = {
                                        selectedConferenceFilter = if (active) null else grp.groupName
                                    }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = grp.groupName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading && standings == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Loading live standings table...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (standings == null || visibleGroups.isEmpty()) {
            item {
                SportsEmptyCard(
                    title = "Standings unavailable right now",
                    subtitle = "This league may be between seasons. Select another league tab above or browse College Conferences."
                )
            }
        } else {
            items(visibleGroups, key = { "${standings.leagueId}_${it.groupName}" }) { group ->
                StandingGroupTableCard(
                    leagueId = standings.leagueId,
                    group = group,
                    isSoccerStyle = standings.isSoccerStyle,
                    highlightTeamIds = emptySet(),
                    followedIds = followedIds,
                    onToggleFollowTeam = onToggleFollowTeam
                )
            }
        }
    }
}

@Composable
fun StandingGroupTableCard(
    leagueId: String,
    group: StandingGroup,
    isSoccerStyle: Boolean,
    highlightTeamIds: Set<String>,
    followedIds: Set<String>,
    onToggleFollowTeam: ((leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = group.groupName.uppercase(Locale.US),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Column Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(26.dp))
                Text("TEAM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (isSoccerStyle) {
                    Text("GP", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(32.dp))
                    Text("W", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                    Text("D", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                    Text("L", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                    Text("GD", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(36.dp))
                    Text("PTS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, color = TrophyAmber, modifier = Modifier.width(36.dp))
                } else {
                    Text("W", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(34.dp))
                    Text("L", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(34.dp))
                    Text("PCT/PT", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = TrophyAmber, modifier = Modifier.width(50.dp))
                    Text("GB/DF", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            group.rows.forEach { row ->
                val isMatchTeam = highlightTeamIds.contains(row.teamId)
                val isFollowed = followedIds.contains("team:$leagueId:${row.teamId}")
                val zoneColor = when {
                    row.rank <= 4 -> StadiumEmerald
                    group.rows.size >= 16 && row.rank > group.rows.size - 3 -> LiveCrimson
                    else -> Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isMatchTeam) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else Color.Transparent
                        )
                        .then(
                            if (onToggleFollowTeam != null) {
                                Modifier.tvRemoteFocusable(
                                    shape = RoundedCornerShape(8.dp),
                                    onClick = {
                                        onToggleFollowTeam(leagueId, row.teamId, row.teamName, row.teamShortName, row.logoUrl)
                                    }
                                )
                            } else Modifier
                        )
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.width(26.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(zoneColor)
                        )
                        Text(
                            text = "${row.rank}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TeamCrestAvatar(
                        logoUrl = row.logoUrl,
                        abbreviation = row.teamAbbr,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = row.teamShortName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isMatchTeam || isFollowed) FontWeight.Bold else FontWeight.Medium,
                            color = if (isMatchTeam) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isFollowed) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Followed",
                                tint = TrophyAmber,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    if (isSoccerStyle) {
                        Text(row.played, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.width(32.dp))
                        Text(row.wins, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
                        Text(row.drawsOrTies, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
                        Text(row.losses, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
                        Text(row.diffOrGb, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(36.dp))
                        Text(row.pointsOrPct, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(36.dp))
                    } else {
                        Text(row.wins, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
                        Text(row.losses, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
                        Text(row.pointsOrPct, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(50.dp))
                        Text(row.diffOrGb, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
                    }
                }
            }
        }
    }
}

/**
 * Dedicated IPTV Deck "Following" Tab: followed teams/leagues, prioritized matches,
 * Quick Follow Leagues directory, and scheduled match recordings.
 */
@Composable
fun SportsFollowingTabContent(
    followedItems: List<FollowedSportsItemEntity>,
    followedEvents: List<SportEvent>,
    recordings: List<ScheduledRecordingEntity>,
    hideScores: Boolean,
    gridColumns: Int,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onToggleFollowLeague: (LeagueDefinition) -> Unit,
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit,
    onOpenFollowedConference: (FollowedSportsItemEntity) -> Unit,
    onDeleteRecording: (Long) -> Unit
) {
    val followedIds = remember(followedItems) { followedItems.map { it.id }.toSet() }
    val eventRows = remember(followedEvents, gridColumns) { followedEvents.chunked(gridColumns.coerceAtLeast(1)) }
    val featuredLeagues = remember {
        SportsCatalog.leagues.filter {
            it.isFeaturedDefault || it.isCollege || it.id in setOf("f1", "ufc", "laliga", "bundesliga", "seriea", "wnba", "usmnt_intl", "uswnt_intl")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sports_following_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Your Followed Teams, Conferences & Leagues
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "YOUR FOLLOWED TEAMS, CONFERENCES & LEAGUES (${followedItems.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = TrophyAmber
                )
                if (followedItems.isEmpty()) {
                    SportsEmptyCard(
                        title = "Follow your favorite teams, conferences & leagues",
                        subtitle = "Star any college conference or team in the College tab, Standings, or Match Centre to pin them here."
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(followedItems, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TrophyAmber.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .border(1.dp, TrophyAmber.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = {
                                            when (item.itemType) {
                                                "LEAGUE" -> SportsCatalog.findById(item.leagueSlug)?.let(onToggleFollowLeague)
                                                "CONFERENCE" -> onOpenFollowedConference(item)
                                                else -> {
                                                    val teamId = item.id.substringAfterLast(':')
                                                    onToggleFollowTeam(item.leagueSlug, teamId, item.name, item.shortName, item.logoUrl)
                                                }
                                            }
                                        }
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    if (item.logoUrl.isNotBlank()) {
                                        TeamCrestAvatar(item.logoUrl, item.shortName, Modifier.size(24.dp))
                                    } else {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = TrophyAmber, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = item.shortName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Followed Matches Today
        if (followedEvents.isNotEmpty()) {
            item {
                Text(
                    text = "FOLLOWED MATCHES (${followedEvents.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(eventRows, key = { r -> r.joinToString("_") { it.id } }) { rowEvents ->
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

        // Quick Follow Leagues Directory
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "QUICK FOLLOW LEAGUES",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                val leagueRows = remember(featuredLeagues, gridColumns) {
                    featuredLeagues.chunked((gridColumns + 1).coerceAtLeast(2))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    leagueRows.forEach { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            chunk.forEach { league ->
                                val isFollowed = followedIds.contains("league:${league.id}")
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isFollowed) TrophyAmber.copy(alpha = 0.16f) else BroadcastSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .border(
                                            1.dp,
                                            if (isFollowed) TrophyAmber.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .tvRemoteFocusable(
                                            shape = RoundedCornerShape(12.dp),
                                            selected = isFollowed,
                                            onClick = { onToggleFollowLeague(league) }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = league.shortName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Follow ${league.name}",
                                            tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            repeat(((gridColumns + 1).coerceAtLeast(2) - chunk.size).coerceAtLeast(0)) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Scheduled Sports Recordings
        if (recordings.isNotEmpty()) {
            item {
                Text(
                    text = "SCHEDULED RECORDINGS & TEAM RULES (${recordings.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = LiveCrimson
                )
            }
            items(recordings, key = { it.id }) { rec ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BroadcastSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FiberManualRecord,
                            contentDescription = null,
                            tint = LiveCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${rec.leagueName} • ${rec.channelName} • +${rec.extraBufferMinutes}m buffer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteRecording(rec.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove recording", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SportsEmptyCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BroadcastSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LiveTv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
