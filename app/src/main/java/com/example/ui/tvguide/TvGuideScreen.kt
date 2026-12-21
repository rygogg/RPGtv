package com.example.ui.tvguide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlaylistEntity
import com.example.ui.ChannelGroupFilter
import com.example.ui.ChannelGroupFilterType
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvRemoteFocusable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * TiviMate-inspired TV Guide & Electronic Program Guide (EPG) screen:
 * - Program info header preview panel (selected channel + current/selected program progress & catch-up action)
 * - Smart channel grouping chips (All, Favorites, Recent, Sports, Catch-up, Playlists, M3U Groups)
 * - Synchronized horizontal time ruler + EPG grid with past Catch-up TV slots, live progress indicators,
 *   favorites toggle, Multiview send button, and full D-pad remote focus rings.
 */
@Composable
fun TvGuideScreen(
    channels: List<ChannelEntity>,
    allChannels: List<ChannelEntity>,
    playlists: List<PlaylistEntity>,
    epgPrograms: List<EpgProgramEntity>,
    settings: AppSettings,
    selectedFilter: ChannelGroupFilter,
    searchQuery: String,
    onSelectFilter: (ChannelGroupFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayLive: (ChannelEntity, String) -> Unit,
    onPlayCatchup: (ChannelEntity, EpgProgramEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onNavigateToPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = remember { System.currentTimeMillis() }
    val offsetMs = settings.epgTimeOffsetHours * 3_600_000L
    val timelineScroll = rememberScrollState()
    var showSearchBar by remember { mutableStateOf(false) }

    // Highlighted preview channel & program (classic TiviMate top preview banner!)
    var previewChannel by remember(channels) { mutableStateOf(channels.firstOrNull()) }
    var previewProgram by remember { mutableStateOf<EpgProgramEntity?>(null) }

    // Group EPG by normalized tvgId for O(1) lookup
    val epgByTvgId = remember(epgPrograms) {
        epgPrograms.groupBy { it.tvgId.lowercase(Locale.US) }
    }

    // Build dynamic group filter chips: Core TiviMate groups + Playlists + M3U Categories
    val groupFilters = remember(playlists, allChannels) {
        buildList {
            add(ChannelGroupFilter(ChannelGroupFilterType.ALL, "All Channels"))
            add(ChannelGroupFilter(ChannelGroupFilterType.FAVORITES, "Favorites"))
            add(ChannelGroupFilter(ChannelGroupFilterType.RECENT, "Recent"))
            add(ChannelGroupFilter(ChannelGroupFilterType.SPORTS_ONLY, "Sports"))
            add(ChannelGroupFilter(ChannelGroupFilterType.CATCHUP_ONLY, "Catch-Up"))
            playlists.forEach { pl ->
                add(ChannelGroupFilter(ChannelGroupFilterType.PLAYLIST, pl.name, pl.id.toString()))
            }
            allChannels.map { it.groupTitle }.distinct().sorted().forEach { cat ->
                add(ChannelGroupFilter(ChannelGroupFilterType.CATEGORY, cat, cat))
            }
        }
    }

    // Time slots: -2h (Catch-Up) through +8h in 30-min increments
    val hourMs = 3_600_000L
    val halfHourMs = 1_800_000L
    val timelineOriginMs = remember(nowMs) { ((nowMs / hourMs) * hourMs) - (2 * hourMs) }
    val slotWidthDp = 132.dp
    val totalSlots = 20 // 10 hours total (2h past catch-up + 8h live/upcoming)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
    ) {
        // Top Broadcast Header + TiviMate Program Info Preview Card
        TiviMateGuideHeader(
            previewChannel = previewChannel ?: channels.firstOrNull(),
            previewProgram = previewProgram ?: (previewChannel ?: channels.firstOrNull())?.let { ch ->
                epgByTvgId[ch.tvgId.lowercase(Locale.US)]?.firstOrNull {
                    it.startTimeMs + offsetMs <= nowMs && it.endTimeMs + offsetMs >= nowMs
                }
            },
            nowMs = nowMs,
            offsetMs = offsetMs,
            totalChannelCount = channels.size,
            showSearch = showSearchBar,
            onToggleSearch = { showSearchBar = !showSearchBar },
            onPlayLive = onPlayLive,
            onPlayCatchup = onPlayCatchup,
            onAddToMultiview = onAddToMultiview,
            onNavigateToPlaylists = onNavigateToPlaylists
        )

        AnimatedVisibility(visible = showSearchBar) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("tv_guide_search_input"),
                placeholder = { Text("Search channels, networks, or groups...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BroadcastSurface,
                    unfocusedContainerColor = BroadcastSurface
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Channel Group Selector Strip (Favorites, Recent, Sports, Catch-up, Playlists, Categories)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("channel_group_strip")
        ) {
            items(groupFilters, key = { "${it.type}_${it.value}_${it.label}" }) { filter ->
                val isSelected = selectedFilter == filter
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                    modifier = Modifier
                        .height(48.dp)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(10.dp),
                            selected = isSelected,
                            onClick = { onSelectFilter(filter) }
                        )
                        .testTag("group_chip_${filter.label.lowercase(Locale.US).replace(" ", "_")}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        when (filter.type) {
                            ChannelGroupFilterType.FAVORITES -> Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = TrophyAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            ChannelGroupFilterType.RECENT -> Icon(
                                Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            ChannelGroupFilterType.SPORTS_ONLY -> Icon(
                                Icons.Filled.SportsScore,
                                contentDescription = null,
                                tint = StadiumEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            ChannelGroupFilterType.CATCHUP_ONLY -> Icon(
                                Icons.Outlined.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            ChannelGroupFilterType.PLAYLIST -> Icon(
                                Icons.Filled.PlaylistPlay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            else -> Unit
                        }
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (channels.isEmpty()) {
            EmptyGuideState(
                hasAnyPlaylists = playlists.isNotEmpty(),
                onNavigateToPlaylists = onNavigateToPlaylists
            )
            return
        }

        // Synchronized EPG Time Ruler
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(164.dp)
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = "CHANNELS (${channels.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(timelineScroll)
            ) {
                val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }
                for (slot in 0 until totalSlots) {
                    val slotStart = timelineOriginMs + slot * halfHourMs
                    val isPast = slotStart + halfHourMs <= nowMs
                    val isNowSlot = slotStart <= nowMs && slotStart + halfHourMs > nowMs
                    Row(
                        modifier = Modifier
                            .width(slotWidthDp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isNowSlot) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(LiveCrimson)
                            )
                        }
                        Text(
                            text = timeFmt.format(Date(slotStart)),
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isNowSlot -> LiveCrimson
                                isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // EPG Channel + Timeline Grid Rows
        val rowHeight = settings.epgDensity.rowHeightDp.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("epg_channel_list"),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(channels, key = { it.id }) { channel ->
                val chPrograms = epgByTvgId[channel.tvgId.lowercase(Locale.US)].orEmpty()
                val hasCatchup = channel.catchupDays > 0 || channel.catchupType.isNotBlank()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Channel Cell (TiviMate signature column)
                    Row(
                        modifier = Modifier
                            .width(164.dp)
                            .fillMaxHeight()
                            .background(
                                if (previewChannel?.id == channel.id) BroadcastSurfaceElevated else MaterialTheme.colorScheme.surface
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(0.dp),
                                selected = previewChannel?.id == channel.id,
                                onClick = {
                                    previewChannel = channel
                                    val liveProg = chPrograms.firstOrNull {
                                        it.startTimeMs + offsetMs <= nowMs && it.endTimeMs + offsetMs >= nowMs
                                    }
                                    previewProgram = liveProg
                                    onPlayLive(channel, liveProg?.title.orEmpty())
                                }
                            )
                            .padding(horizontal = 8.dp)
                            .testTag("epg_channel_row_${channel.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.showChannelNumbers) {
                            Text(
                                text = channel.channelNumber.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(26.dp)
                            )
                        }
                        if (settings.showChannelLogos) {
                            ChannelLogoBadge(channel = channel, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                QualityPill(tag = channel.qualityTag)
                                if (hasCatchup && settings.showCatchupBadge) {
                                    Icon(
                                        imageVector = Icons.Filled.History,
                                        contentDescription = "Catch-up available",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { onToggleFavorite(channel) },
                            modifier = Modifier.testTag("fav_btn_${channel.id}")
                        ) {
                            Icon(
                                imageVector = if (channel.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = stringResource(R.string.cd_favorite_toggle),
                                tint = if (channel.isFavorite) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Right Horizontal EPG Program Cells
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(timelineScroll)
                            .background(BroadcastObsidian)
                    ) {
                        if (chPrograms.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .width(slotWidthDp * 6)
                                    .fillMaxHeight()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BroadcastSurface.copy(alpha = 0.65f))
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(8.dp),
                                        onClick = { onPlayLive(channel, channel.name) }
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "Live Broadcast • Tap to tune ${channel.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            chPrograms.forEach { prog ->
                                val adjStart = prog.startTimeMs + offsetMs
                                val adjEnd = prog.endTimeMs + offsetMs
                                val durationMin = ((adjEnd - adjStart) / 60_000L).coerceIn(20L, 240L)
                                val cellWidth = (slotWidthDp * (durationMin / 30f)).coerceAtLeast(110.dp)
                                val isLive = adjStart <= nowMs && adjEnd > nowMs
                                val isPastCatchup = adjEnd <= nowMs && hasCatchup
                                val isSelectedProg = previewProgram?.id == prog.id && previewChannel?.id == channel.id

                                Box(
                                    modifier = Modifier
                                        .width(cellWidth)
                                        .fillMaxHeight()
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isLive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                isPastCatchup -> BroadcastSurface.copy(alpha = 0.55f)
                                                else -> BroadcastSurface
                                            }
                                        )
                                        .tvRemoteFocusable(
                                            shape = RoundedCornerShape(8.dp),
                                            selected = isSelectedProg,
                                            onClick = {
                                                previewChannel = channel
                                                previewProgram = prog
                                                when {
                                                    isPastCatchup -> onPlayCatchup(channel, prog)
                                                    isLive -> onPlayLive(channel, prog.title)
                                                    else -> onPlayLive(channel, prog.title)
                                                }
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isPastCatchup) {
                                                Icon(
                                                    imageVector = Icons.Filled.History,
                                                    contentDescription = "Catch-up replay",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = prog.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (isLive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                            )
                                        }

                                        val fmt = remember { SimpleDateFormat("h:mm a", Locale.US) }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${fmt.format(Date(adjStart))} - ${fmt.format(Date(adjEnd))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isPastCatchup) {
                                                Text(
                                                    text = "CATCH-UP",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            } else if (isLive) {
                                                Text(
                                                    text = "LIVE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StadiumEmerald
                                                )
                                            }
                                        }

                                        if (isLive) {
                                            val progress = ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).coerceAtLeast(1L).toFloat())
                                                .coerceIn(0f, 1f)
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .clip(RoundedCornerShape(2.dp)),
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = BroadcastObsidian
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TiviMateGuideHeader(
    previewChannel: ChannelEntity?,
    previewProgram: EpgProgramEntity?,
    nowMs: Long,
    offsetMs: Long,
    totalChannelCount: Int,
    showSearch: Boolean,
    onToggleSearch: () -> Unit,
    onPlayLive: (ChannelEntity, String) -> Unit,
    onPlayCatchup: (ChannelEntity, EpgProgramEntity) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onNavigateToPlaylists: () -> Unit
) {
    val headerBrush = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.surface,
            BroadcastObsidian
        )
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBrush)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LiveTv,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "TV GUIDE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$totalChannelCount channels • Remote & Catch-Up Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateToPlaylists,
                    modifier = Modifier.testTag("tv_guide_playlists_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlaylistPlay,
                        contentDescription = stringResource(R.string.nav_playlists),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier.testTag("tv_guide_search_toggle")
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (previewChannel != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BroadcastSurface.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChannelLogoBadge(channel = previewChannel, modifier = Modifier.size(46.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = previewProgram?.title ?: previewChannel.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            QualityPill(tag = previewChannel.qualityTag)
                        }
                        Text(
                            text = previewProgram?.description?.takeIf { it.isNotBlank() }
                                ?: "${previewChannel.name} • ${previewChannel.groupTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onAddToMultiview(previewChannel) },
                            modifier = Modifier.testTag("header_add_multiview_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = stringResource(R.string.cd_add_multiview),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val isPast = previewProgram != null &&
                            (previewProgram.endTimeMs + offsetMs <= nowMs) &&
                            (previewChannel.catchupDays > 0 || previewChannel.catchupType.isNotBlank())
                        Button(
                            onClick = {
                                if (isPast && previewProgram != null) {
                                    onPlayCatchup(previewChannel, previewProgram)
                                } else {
                                    onPlayLive(previewChannel, previewProgram?.title.orEmpty())
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("header_watch_channel_btn")
                        ) {
                            Icon(
                                imageVector = if (isPast) Icons.Filled.History else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPast) "Replay" else "Watch")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelLogoBadge(channel: ChannelEntity, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = BroadcastSurfaceElevated
    ) {
        if (channel.logoUrl.startsWith("http", ignoreCase = true)) {
            AsyncImage(
                model = channel.logoUrl,
                contentDescription = stringResource(R.string.cd_channel_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        } else {
            val initials = remember(channel.name) {
                channel.name
                    .replace(Regex("""^(US|UK|INTL|OPEN)\s*\|\s*"""), "")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { "TV" }
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun QualityPill(tag: String) {
    val bg = when (tag) {
        "4K" -> TrophyAmber.copy(alpha = 0.22f)
        "FHD" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val fg = when (tag) {
        "4K" -> TrophyAmber
        "FHD" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}

@Composable
private fun EmptyGuideState(
    hasAnyPlaylists: Boolean,
    onNavigateToPlaylists: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Tv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = if (hasAnyPlaylists) "No channels in this group" else "No playlists loaded yet",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = if (hasAnyPlaylists) {
                    "Switch to All Channels or clear your search filter to see your lineup."
                } else {
                    "Add an M3U playlist, Xtream Codes login, or load the Open HLS Demo Pack to start watching."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onNavigateToPlaylists,
                modifier = Modifier.testTag("empty_guide_add_playlist_btn")
            ) {
                Text("Manage Playlists")
            }
        }
    }
}
