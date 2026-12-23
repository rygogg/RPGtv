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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ChannelEntity
import com.example.data.local.EventCardStyle
import com.example.data.local.HomeTeamOrder
import com.example.data.local.TeamColoursMode
import com.example.data.sports.CompetitorInfo
import com.example.data.sports.EventPhase
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.SportEvent
import com.example.data.sports.SportsCatalog
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvRemoteFocusable
import com.example.ui.tvguide.QualityPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun parseTeamColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return runCatching {
        val rgb = clean.toLong(16)
        Color((0xFF000000L or rgb).toInt())
    }.getOrDefault(fallback)
}

fun formatKickoffCountdown(startTimeMs: Long): String {
    val now = System.currentTimeMillis()
    val diffMs = startTimeMs - now
    val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
    if (diffMs <= 0L) return timeFmt.format(Date(startTimeMs))
    val totalMinutes = diffMs / 60_000L
    return when {
        totalMinutes < 15 -> "Starting soon"
        totalMinutes < 60 -> "In ${totalMinutes}m"
        totalMinutes < 24 * 60 -> {
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            if (m > 0) "In ${h}h ${m}m" else "In ${h}h"
        }
        else -> SimpleDateFormat("EEE h:mm a", Locale.US).format(Date(startTimeMs))
    }
}

/**
 * Resolves the first and second competitor according to IPTV Deck's Home team setting:
 * - AUTO: Home team second in North American leagues (Away @ Home), first everywhere else (Home vs Away).
 * - FIRST: Home team always first.
 * - SECOND: Home team always second.
 */
fun orderedCompetitors(
    event: SportEvent,
    homeTeamOrder: HomeTeamOrder = HomeTeamOrder.AUTO
): Pair<CompetitorInfo, CompetitorInfo> {
    val homeFirst = when (homeTeamOrder) {
        HomeTeamOrder.FIRST -> true
        HomeTeamOrder.SECOND -> false
        HomeTeamOrder.AUTO -> !SportsCatalog.isNorthAmericanLeague(event.leagueId)
    }
    return if (homeFirst) event.home to event.away else event.away to event.home
}

fun formatEventStatusLabel(
    event: SportEvent,
    scoreHidden: Boolean,
    hideEventClock: Boolean
): String {
    val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
    if (scoreHidden && hideEventClock) {
        return when (event.phase) {
            EventPhase.LIVE -> "Live"
            EventPhase.UPCOMING, EventPhase.FINAL -> timeFmt.format(Date(event.startTimeMs))
        }
    }
    return when (event.phase) {
        EventPhase.LIVE -> event.statusDetail.ifBlank { "LIVE" }
        EventPhase.UPCOMING -> formatKickoffCountdown(event.startTimeMs)
        EventPhase.FINAL -> event.statusDetail.ifBlank { "FINAL" }
    }
}

@Composable
fun TeamCrestAvatar(
    logoUrl: String,
    abbreviation: String,
    modifier: Modifier = Modifier,
    accentHex: String = ""
) {
    val fallbackTint = parseTeamColor(accentHex, BroadcastSurfaceElevated)
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(BroadcastSurfaceElevated)
            .border(1.dp, fallbackTint.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (logoUrl.isNotBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = abbreviation,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        } else {
            Text(
                text = abbreviation.take(3).uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * IPTV Deck signature pinned Live Score Ticker bar at the top of the Sports Hub.
 */
@Composable
fun LiveScoreTickerBar(
    events: List<SportEvent>,
    hideScores: Boolean,
    onSelectEvent: (SportEvent) -> Unit,
    modifier: Modifier = Modifier,
    hideEventClock: Boolean = false,
    homeTeamOrder: HomeTeamOrder = HomeTeamOrder.AUTO,
    revealedScoreIds: Set<String> = emptySet()
) {
    val tickerItems = remember(events) {
        val live = events.filter { it.phase == EventPhase.LIVE }
        if (live.isNotEmpty()) live.take(18) else events.take(14)
    }
    if (tickerItems.isEmpty()) return

    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }

    Surface(
        color = BroadcastNavy,
        modifier = modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            .testTag("sports_live_ticker")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(tickerItems, key = { "ticker_${it.leagueId}_${it.id}" }) { ev ->
                val isLive = ev.phase == EventPhase.LIVE
                val effectiveHide = hideScores && ev.id !in revealedScoreIds
                val (firstTeam, secondTeam) = orderedCompetitors(ev, homeTeamOrder)
                val sep = if (firstTeam.isHome) "vs" else "@"

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isLive) LiveCrimson.copy(alpha = 0.14f) else BroadcastSurface,
                    modifier = Modifier
                        .height(48.dp)
                        .border(
                            width = 1.dp,
                            color = if (isLive) LiveCrimson.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(10.dp),
                            onClick = { onSelectEvent(ev) }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isLive) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(LiveCrimson)
                            )
                        }
                        Text(
                            text = ev.leagueShortName.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val matchupText = when {
                            ev.phase == EventPhase.UPCOMING ->
                                "${firstTeam.abbreviation} $sep ${secondTeam.abbreviation}"
                            effectiveHide ->
                                "${firstTeam.abbreviation} •• - •• ${secondTeam.abbreviation}"
                            else ->
                                "${firstTeam.abbreviation} ${firstTeam.score} - ${secondTeam.score} ${secondTeam.abbreviation}"
                        }
                        Text(
                            text = matchupText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val statusStr = when {
                            ev.phase == EventPhase.UPCOMING -> timeFmt.format(Date(ev.startTimeMs))
                            effectiveHide && hideEventClock -> if (isLive) "Live" else timeFmt.format(Date(ev.startTimeMs))
                            else -> ev.statusDetail
                        }
                        Text(
                            text = statusStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLive) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        if (ev.matchedStreams.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.LiveTv,
                                contentDescription = "In playlists",
                                tint = StadiumEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * IPTV Deck dynamic Team-Colored Spotlight Match Hero Card.
 */
@Composable
fun SportsSpotlightHeroCard(
    event: SportEvent,
    hideScores: Boolean,
    onWatchNow: (ChannelEntity) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onOpenMatchCentre: () -> Unit,
    modifier: Modifier = Modifier,
    hideEventClock: Boolean = false,
    teamColoursMode: TeamColoursMode = TeamColoursMode.FULL,
    homeTeamOrder: HomeTeamOrder = HomeTeamOrder.AUTO,
    scoreRevealed: Boolean = false,
    onRevealScore: (() -> Unit)? = null,
    onWatchEventRequest: ((SportEvent) -> Unit)? = null
) {
    val (leftTeam, rightTeam) = remember(event, homeTeamOrder) {
        orderedCompetitors(event, homeTeamOrder)
    }
    val leftColor = remember(leftTeam.colorHex) { parseTeamColor(leftTeam.colorHex, Color(0xFF1D4ED8)) }
    val rightColor = remember(rightTeam.colorHex) { parseTeamColor(rightTeam.colorHex, Color(0xFF0F766E)) }
    val primaryMatch = event.matchedStreams.firstOrNull()
    val isLive = event.phase == EventPhase.LIVE
    val effectiveHide = hideScores && !scoreRevealed

    val gradientColors = when (teamColoursMode) {
        TeamColoursMode.OFF -> listOf(BroadcastNavy, BroadcastSurface, BroadcastNavy)
        TeamColoursMode.SUBTLE -> listOf(
            leftColor.copy(alpha = 0.16f),
            BroadcastNavy.copy(alpha = 0.96f),
            rightColor.copy(alpha = 0.16f)
        )
        TeamColoursMode.FULL -> listOf(
            leftColor.copy(alpha = 0.42f),
            BroadcastNavy.copy(alpha = 0.88f),
            rightColor.copy(alpha = 0.42f)
        )
    }
    val borderBrush = if (teamColoursMode == TeamColoursMode.OFF) {
        Brush.horizontalGradient(
            listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant)
        )
    } else {
        Brush.horizontalGradient(
            listOf(leftColor.copy(alpha = 0.8f), rightColor.copy(alpha = 0.8f))
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = BroadcastSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.5.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("sports_spotlight_hero")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(colors = gradientColors))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Spotlight Status Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isLive) LiveCrimson else MaterialTheme.colorScheme.primary
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                if (isLive) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                                Text(
                                    text = if (isLive) "FEATURED LIVE" else "FEATURED MATCH",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        Text(
                            text = event.leagueName.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                        )
                    }

                    if (event.venue.isNotBlank()) {
                        Text(
                            text = event.venue,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Matchup Scoreboard Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Side
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TeamCrestAvatar(
                            logoUrl = leftTeam.logoUrl,
                            abbreviation = leftTeam.abbreviation,
                            accentHex = if (teamColoursMode == TeamColoursMode.OFF) "" else leftTeam.colorHex,
                            modifier = Modifier.size(56.dp)
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                leftTeam.rank?.let { r ->
                                    Text(
                                        text = "#$r",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TrophyAmber
                                    )
                                }
                                Text(
                                    text = leftTeam.shortName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (leftTeam.record.isNotBlank()) {
                                Text(
                                    text = leftTeam.record,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Center Score / Countdown
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        val centerScore = when {
                            event.phase == EventPhase.UPCOMING -> "VS"
                            effectiveHide -> "••  -  ••"
                            else -> "${leftTeam.score}  -  ${rightTeam.score}"
                        }
                        Text(
                            text = centerScore,
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Black,
                            color = if (isLive) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isLive) LiveCrimson.copy(alpha = 0.25f) else BroadcastSurface.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = formatEventStatusLabel(event, effectiveHide, hideEventClock),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLive) LiveCrimson else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Right Side
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rightTeam.rank?.let { r ->
                                    Text(
                                        text = "#$r",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TrophyAmber
                                    )
                                }
                                Text(
                                    text = rightTeam.shortName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (rightTeam.record.isNotBlank()) {
                                Text(
                                    text = rightTeam.record,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        TeamCrestAvatar(
                            logoUrl = rightTeam.logoUrl,
                            abbreviation = rightTeam.abbreviation,
                            accentHex = if (teamColoursMode == TeamColoursMode.OFF) "" else rightTeam.colorHex,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }

                // Bottom Broadcast & Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (primaryMatch != null) {
                        Button(
                            onClick = {
                                if (onWatchEventRequest != null) {
                                    onWatchEventRequest(event)
                                } else {
                                    onWatchNow(primaryMatch.channel)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StadiumEmerald),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("spotlight_watch_btn")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            val btnLabel = if (event.matchedStreams.size > 1) {
                                "Watch (${event.matchedStreams.size} ch)"
                            } else {
                                "Watch on ${primaryMatch.channel.name}"
                            }
                            Text(
                                text = btnLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { onAddToMultiview(primaryMatch.channel) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Multiview")
                        }
                    } else if (event.broadcasts.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BroadcastObsidian.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "TV: ${event.broadcasts.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }

                    if (effectiveHide && event.phase != EventPhase.UPCOMING && onRevealScore != null) {
                        OutlinedButton(
                            onClick = onRevealScore,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("spotlight_show_score_btn")
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Show score")
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    OutlinedButton(
                        onClick = onOpenMatchCentre,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("spotlight_match_centre_btn")
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Match Centre")
                    }
                }
            }
        }
    }
}

/**
 * Clean League Group Section Header with Follow League toggle, Standings, Conferences, and Hide League.
 */
@Composable
fun LeagueSectionHeader(
    leagueName: String,
    leagueShortName: String,
    leagueDef: LeagueDefinition?,
    matchCount: Int,
    liveCount: Int,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
    onOpenStandings: () -> Unit,
    onOpenConferences: (() -> Unit)? = null,
    onHideLeague: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (liveCount > 0) LiveCrimson else MaterialTheme.colorScheme.primary)
            )
            Text(
                text = leagueName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = BroadcastSurfaceElevated
            ) {
                Text(
                    text = if (liveCount > 0) "$liveCount LIVE • $matchCount" else "$matchCount games",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (liveCount > 0) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leagueDef != null) {
                if (leagueDef.isCollege && onOpenConferences != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(8.dp),
                                onClick = onOpenConferences
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = "Browse $leagueShortName conferences",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Conferences",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .height(48.dp)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(8.dp),
                            onClick = onOpenStandings
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Leaderboard,
                            contentDescription = "View $leagueShortName table",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Table",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isFollowed) TrophyAmber.copy(alpha = 0.16f) else BroadcastSurface,
                    modifier = Modifier
                        .height(48.dp)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(8.dp),
                            selected = isFollowed,
                            onClick = onToggleFollow
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Follow $leagueName",
                            tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isFollowed) "Following" else "Follow",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (onHideLeague != null && !isFollowed) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(8.dp),
                                onClick = onHideLeague
                            )
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = "Hide $leagueName from Events",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * IPTV Deck Broadcast Match Card:
 * Supports both Classic (compact two-row scoreboard) and Big (dual-team colored crests card) styles,
 * Team colours (Off / Subtle / Full), Home team order (Auto / First / Second),
 * Hide scores + Hide event clock + per-event Show score reveal!
 */
@Composable
fun BroadcastMatchCard(
    event: SportEvent,
    hideScores: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hideEventClock: Boolean = false,
    teamColoursMode: TeamColoursMode = TeamColoursMode.FULL,
    homeTeamOrder: HomeTeamOrder = HomeTeamOrder.AUTO,
    cardStyle: EventCardStyle = EventCardStyle.CLASSIC,
    scoreRevealed: Boolean = false,
    onRevealScore: (() -> Unit)? = null
) {
    val (firstTeam, secondTeam) = remember(event, homeTeamOrder) {
        orderedCompetitors(event, homeTeamOrder)
    }
    val firstColor = remember(firstTeam.colorHex) { parseTeamColor(firstTeam.colorHex, Color(0xFF3B82F6)) }
    val secondColor = remember(secondTeam.colorHex) { parseTeamColor(secondTeam.colorHex, Color(0xFF10B981)) }
    val primaryMatch = event.matchedStreams.firstOrNull()
    val isLive = event.phase == EventPhase.LIVE
    val effectiveHide = hideScores && !scoreRevealed
    val statusText = remember(event, effectiveHide, hideEventClock) {
        formatEventStatusLabel(event, effectiveHide, hideEventClock)
    }

    val cardBgModifier = when (teamColoursMode) {
        TeamColoursMode.OFF -> Modifier.background(BroadcastSurface)
        TeamColoursMode.SUBTLE -> Modifier.background(
            Brush.horizontalGradient(
                listOf(
                    firstColor.copy(alpha = 0.09f),
                    BroadcastSurface,
                    secondColor.copy(alpha = 0.09f)
                )
            )
        )
        TeamColoursMode.FULL -> Modifier.background(
            Brush.horizontalGradient(
                listOf(
                    firstColor.copy(alpha = if (cardStyle == EventCardStyle.BIG) 0.42f else 0.24f),
                    BroadcastNavy.copy(alpha = 0.90f),
                    secondColor.copy(alpha = if (cardStyle == EventCardStyle.BIG) 0.42f else 0.24f)
                )
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BroadcastSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isLive) 1.5.dp else 1.dp,
                color = when {
                    isLive -> LiveCrimson.copy(alpha = 0.65f)
                    event.isFollowed -> TrophyAmber.copy(alpha = 0.55f)
                    teamColoursMode == TeamColoursMode.FULL -> firstColor.copy(alpha = 0.4f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .tvRemoteFocusable(
                shape = RoundedCornerShape(16.dp),
                onClick = onClick
            )
            .testTag("sport_event_card_${event.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(cardBgModifier)
        ) {
            if (teamColoursMode != TeamColoursMode.OFF) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (cardStyle == EventCardStyle.BIG) 4.dp else 3.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(firstColor, secondColor)
                            )
                        )
                )
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Row: League + Status / Countdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.leagueShortName.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (event.isUsaNationalMatch) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = LiveCrimson.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "USA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LiveCrimson,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (event.isFollowed) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Followed",
                                tint = TrophyAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    when (event.phase) {
                        EventPhase.LIVE -> {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = LiveCrimson.copy(alpha = 0.2f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(LiveCrimson)
                                    )
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LiveCrimson,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        EventPhase.UPCOMING -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                        EventPhase.FINAL -> {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Body: Classic Two-Row OR IPTV Deck Big Dual-Crest Layout
                if (cardStyle == EventCardStyle.BIG) {
                    BigDualTeamScoreboard(
                        left = firstTeam,
                        right = secondTeam,
                        phase = event.phase,
                        hideScores = effectiveHide,
                        showTeamColorTint = teamColoursMode != TeamColoursMode.OFF
                    )
                } else {
                    CompactTeamScoreRow(
                        competitor = firstTeam,
                        phase = event.phase,
                        hideScores = effectiveHide,
                        showTeamColorTint = teamColoursMode != TeamColoursMode.OFF
                    )
                    CompactTeamScoreRow(
                        competitor = secondTeam,
                        phase = event.phase,
                        hideScores = effectiveHide,
                        showTeamColorTint = teamColoursMode != TeamColoursMode.OFF
                    )
                }

                // Footer: Playlist Channel Match Pill or Official TV Networks + Hidden Score Hint
                if (primaryMatch != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StadiumEmerald.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StadiumEmerald.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = StadiumEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = primaryMatch.channel.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            QualityPill(tag = primaryMatch.channel.qualityTag)
                            if (event.matchedStreams.size > 1) {
                                Text(
                                    text = "+${event.matchedStreams.size - 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StadiumEmerald
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BroadcastSurfaceElevated.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (event.broadcasts.isNotEmpty()) {
                                    "TV: ${event.broadcasts.take(3).joinToString(" • ")}"
                                } else {
                                    "Tap for Match Centre & Streams"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (effectiveHide && event.phase != EventPhase.UPCOMING && onRevealScore != null) {
                                    "Show score ›"
                                } else {
                                    "Centre ›"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (effectiveHide && event.phase != EventPhase.UPCOMING) TrophyAmber else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigDualTeamScoreboard(
    left: CompetitorInfo,
    right: CompetitorInfo,
    phase: EventPhase,
    hideScores: Boolean,
    showTeamColorTint: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Team Column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            TeamCrestAvatar(
                logoUrl = left.logoUrl,
                abbreviation = left.abbreviation,
                accentHex = if (showTeamColorTint) left.colorHex else "",
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = left.shortName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (left.record.isNotBlank()) {
                Text(
                    text = left.record,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        // Center Score / VS
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            val scoreDisplay = when {
                phase == EventPhase.UPCOMING -> "VS"
                hideScores -> "•• - ••"
                else -> "${left.score} - ${right.score}"
            }
            Text(
                text = scoreDisplay,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = when {
                    hideScores && phase != EventPhase.UPCOMING -> TrophyAmber
                    phase == EventPhase.LIVE -> Color.White
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }

        // Right Team Column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            TeamCrestAvatar(
                logoUrl = right.logoUrl,
                abbreviation = right.abbreviation,
                accentHex = if (showTeamColorTint) right.colorHex else "",
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = right.shortName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (right.record.isNotBlank()) {
                Text(
                    text = right.record,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CompactTeamScoreRow(
    competitor: CompetitorInfo,
    phase: EventPhase,
    hideScores: Boolean,
    showTeamColorTint: Boolean = true
) {
    val isLoser = phase == EventPhase.FINAL && !competitor.isWinner && competitor.score.isNotBlank()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TeamCrestAvatar(
            logoUrl = competitor.logoUrl,
            abbreviation = competitor.abbreviation,
            accentHex = if (showTeamColorTint) competitor.colorHex else "",
            modifier = Modifier.size(30.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                competitor.rank?.let { r ->
                    Text(
                        text = "#$r",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TrophyAmber
                    )
                }
                Text(
                    text = competitor.shortName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (competitor.isWinner || phase == EventPhase.LIVE) FontWeight.Bold else FontWeight.Medium,
                    color = if (isLoser) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (competitor.record.isNotBlank()) {
                Text(
                    text = competitor.record,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        val scoreText = when {
            phase == EventPhase.UPCOMING -> ""
            hideScores -> "••"
            else -> competitor.score
        }
        if (scoreText.isNotBlank()) {
            Text(
                text = scoreText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.End,
                color = when {
                    hideScores -> TrophyAmber
                    competitor.isWinner -> MaterialTheme.colorScheme.primary
                    isLoser -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
