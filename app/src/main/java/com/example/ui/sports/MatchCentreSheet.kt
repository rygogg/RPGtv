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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.tvguide.QualityPill

/**
 * IPTV Deck-style Match Centre: displays live scores, period linescores, team statistics,
 * play-by-play scoring timeline, stat leaders, venue, recording rules, and all matched streams
 * from the user's loaded playlists. Works both full-screen and as an in-player overlay!
 */
@Composable
fun MatchCentreContent(
    detail: MatchCentreDetail,
    isLoading: Boolean,
    hideScores: Boolean,
    isOverlayMode: Boolean = false,
    onClose: () -> Unit,
    onWatchChannel: (ChannelEntity, SportEvent) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onScheduleSingleMatch: (SportEvent) -> Unit,
    onScheduleAllTeamMatches: (SportEvent, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ev = detail.event

    Surface(
        color = if (isOverlayMode) BroadcastObsidian.copy(alpha = 0.92f) else BroadcastNavy,
        shape = if (isOverlayMode) RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("match_centre_panel")
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MATCH CENTRE • ${ev.leagueName.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (detail.headlineNote.isNotBlank()) {
                            Text(
                                text = detail.headlineNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = TrophyAmber
                            )
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_match_centre_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }
            }

            // Scoreboard Hero
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                TeamCrestAvatar(ev.away.logoUrl, ev.away.abbreviation, Modifier.size(48.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = ev.away.shortName,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                if (ev.away.record.isNotBlank()) {
                                    Text(
                                        text = ev.away.record,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                val scoreDisplay = when {
                                    ev.phase == EventPhase.UPCOMING -> "VS"
                                    hideScores -> "•• - ••"
                                    else -> "${ev.away.score} - ${ev.home.score}"
                                }
                                Text(
                                    text = scoreDisplay,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = if (ev.phase == EventPhase.LIVE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = ev.statusDetail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ev.phase == EventPhase.LIVE) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                TeamCrestAvatar(ev.home.logoUrl, ev.home.abbreviation, Modifier.size(48.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = ev.home.shortName,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                                if (ev.home.record.isNotBlank()) {
                                    Text(
                                        text = ev.home.record,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (detail.venueFull.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(detail.venueFull)
                                        if (detail.attendance.isNotBlank()) append(" • Att: ${detail.attendance}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Matched Playlist Channels Section ("Which Channel Has It?")
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AVAILABLE STREAMS IN YOUR PLAYLISTS (${ev.matchedStreams.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = StadiumEmerald
                    )
                    if (ev.matchedStreams.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BroadcastSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Official Broadcast: ${ev.broadcasts.joinToString(", ").ifBlank { "Check local listings" }}.\nNo matching channel found in your loaded playlists.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        ev.matchedStreams.forEach { option ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BroadcastSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, StadiumEmerald.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = option.channel.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            QualityPill(tag = option.channel.qualityTag)
                                        }
                                        Text(
                                            text = "${option.matchReason} • ${option.channel.playlistName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StadiumEmerald
                                        )
                                    }
                                    IconButton(onClick = { onAddToMultiview(option.channel) }) {
                                        Icon(
                                            Icons.Filled.GridView,
                                            contentDescription = stringResource(R.string.cd_add_multiview),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Button(
                                        onClick = { onWatchChannel(option.channel, ev) },
                                        colors = ButtonDefaults.buttonColors(containerColor = StadiumEmerald),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Tune")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Targeted Recording / Reminder Rules
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onScheduleSingleMatch(ev) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.FiberManualRecord,
                            contentDescription = null,
                            tint = LiveCrimson,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Record Match", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onScheduleAllTeamMatches(ev, ev.home.shortName) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("All ${ev.home.abbreviation} Games", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (isLoading) {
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

            // Linescore Table
            if (detail.lineScores.isNotEmpty() && !hideScores) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BroadcastSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SCORING BY PERIOD",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("TEAM", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                detail.lineScores.forEach { ls ->
                                    Text(ls.periodLabel, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("T", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp), color = TrophyAmber)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(ev.away.abbreviation, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(64.dp))
                                detail.lineScores.forEach { ls ->
                                    Text(ls.awayScore, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                }
                                Text(ev.away.score, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp), fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(ev.home.abbreviation, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(64.dp))
                                detail.lineScores.forEach { ls ->
                                    Text(ls.homeScore, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                }
                                Text(ev.home.score, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Team Stats Comparison
            if (detail.teamStats.isNotEmpty() && !hideScores) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BroadcastSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "TEAM STATISTICS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            detail.teamStats.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(row.awayValue, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(72.dp))
                                    Text(
                                        text = row.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = row.homeValue,
                                        style = MaterialTheme.typography.labelLarge,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.width(72.dp)
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }

            // Team Stat Leaders
            if ((detail.awayLeaders.isNotEmpty() || detail.homeLeaders.isNotEmpty()) && !hideScores) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BroadcastSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "TOP PERFORMERS",
                                style = MaterialTheme.typography.labelMedium,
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
            }

            // Key Scoring Plays / Timeline
            if (detail.keyPlays.isNotEmpty() && !hideScores) {
                item {
                    Text(
                        text = "KEY EVENTS & SCORING TIMELINE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(detail.keyPlays, key = { it.id }) { play ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BroadcastSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = listOf(play.period, play.clock).filter { it.isNotBlank() }.joinToString(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(64.dp)
                            )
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

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
