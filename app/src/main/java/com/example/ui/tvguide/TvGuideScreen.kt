package com.example.ui.tvguide

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.example.data.local.GroupCount
import com.example.data.local.PlaylistEntity
import com.example.ui.ChannelGroupFilter
import com.example.ui.ChannelGroupFilterType
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * High-performance, Android TV-native TiviMate-inspired TV Guide & EPG screen:
 * - Zero nested focus traps & zero shared horizontalScroll inside LazyColumn rows
 * - D-pad focusing any channel or program immediately updates the top broadcast preview banner
 * - SQL-backed categories & channel queries keep scrolling silky at 60fps even with 30,000+ channels
 */
@Composable
fun TvGuideScreen(
    channels: List<ChannelEntity>,
    totalChannelCount: Int,
    groupCounts: List<GroupCount>,
    playlists: List<PlaylistEntity>,
    epgByTvgId: Map<String, List<EpgProgramEntity>>,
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
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }
    var showSearchBar by remember { mutableStateOf(false) }

    var previewChannel by remember(channels.firstOrNull()?.id) { mutableStateOf(channels.firstOrNull()) }
    var previewProgram by remember { mutableStateOf<EpgProgramEntity?>(null) }

    // Build dynamic group filter chips from pre-computed SQL group counts (never scans channels on UI thread!)
    val groupFilters = remember(playlists, groupCounts) {
        buildList {
            add(ChannelGroupFilter(ChannelGroupFilterType.ALL, "All ($totalChannelCount)"))
            add(ChannelGroupFilter(ChannelGroupFilterType.FAVORITES, "Favorites"))
            add(ChannelGroupFilter(ChannelGroupFilterType.RECENT, "Recent"))
            add(ChannelGroupFilter(ChannelGroupFilterType.SPORTS_ONLY, "Sports"))
            add(ChannelGroupFilter(ChannelGroupFilterType.CATCHUP_ONLY, "Catch-Up"))
            playlists.forEach { pl ->
                add(ChannelGroupFilter(ChannelGroupFilterType.PLAYLIST, pl.name, pl.id.toString()))
            }
            groupCounts.forEach { gc ->
                add(
                    ChannelGroupFilter(
                        type = ChannelGroupFilterType.CATEGORY,
                        label = "${gc.groupTitle} (${gc.channelCount})",
                        value = gc.groupTitle
                    )
                )
            }
        }
    }

    val activePreviewChannel = previewChannel ?: channels.firstOrNull()
    val activePreviewProgram = previewProgram ?: activePreviewChannel?.let { ch ->
        epgByTvgId[ch.tvgId.lowercase(Locale.US)]?.firstOrNull {
            it.startTimeMs + offsetMs <= nowMs && it.endTimeMs + offsetMs >= nowMs
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
    ) {
        TiviMateGuideHeader(
            previewChannel = activePreviewChannel,
            previewProgram = activePreviewProgram,
            nowMs = nowMs,
            offsetMs = offsetMs,
            shownChannelCount = channels.size,
            totalChannelCount = totalChannelCount,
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
                placeholder = { Text("Search all $totalChannelCount channels, networks, or groups...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.tvFocusRing(CircleShape)
                        ) {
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

        // Channel Group Selector Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("channel_group_strip")
        ) {
            items(groupFilters, key = { "${it.type}_${it.value}_${it.label}" }) { filter ->
                val isSelected = selectedFilter.type == filter.type && selectedFilter.value == filter.value
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                    modifier = Modifier
                        .height(44.dp)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(10.dp),
                            selected = isSelected,
                            onClick = { onSelectFilter(filter) }
                        )
                        .testTag("group_chip_${filter.type.name.lowercase(Locale.US)}_${filter.value.lowercase(Locale.US).replace(" ", "_")}")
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
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

        // Clean Column Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CHANNEL",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(210.dp)
            )
            Text(
                text = "ON NOW & UP NEXT (SELECT TO PLAY)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "FAV",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(48.dp)
            )
        }

        // Smooth, TV-Native EPG List (No shared horizontalScroll, no nested focusables!)
        val rowHeight = settings.epgDensity.rowHeightDp.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("epg_channel_list"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(channels, key = { it.id }) { channel ->
                val chPrograms = epgByTvgId[channel.tvgId.lowercase(Locale.US)].orEmpty()
                val hasCatchup = channel.catchupDays > 0 || channel.catchupType.isNotBlank()
                val liveProg = remember(chPrograms, nowMs, offsetMs) {
                    chPrograms.firstOrNull { it.startTimeMs + offsetMs <= nowMs && it.endTimeMs + offsetMs > nowMs }
                }
                val nextProg = remember(chPrograms, nowMs, offsetMs) {
                    chPrograms.firstOrNull { it.startTimeMs + offsetMs > nowMs }
                }
                val pastCatchupProg = remember(chPrograms, nowMs, offsetMs, hasCatchup) {
                    if (!hasCatchup) null else chPrograms.lastOrNull { it.endTimeMs + offsetMs <= nowMs }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Left Channel Tile (Single clean focus target — plays live on OK, previews on Focus)
                    Row(
                        modifier = Modifier
                            .width(210.dp)
                            .fillMaxHeight()
                            .background(
                                if (activePreviewChannel?.id == channel.id) BroadcastSurfaceElevated else BroadcastSurface,
                                RoundedCornerShape(10.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = activePreviewChannel?.id == channel.id,
                                onFocused = {
                                    previewChannel = channel
                                    previewProgram = liveProg
                                },
                                onClick = {
                                    previewChannel = channel
                                    previewProgram = liveProg
                                    onPlayLive(channel, liveProg?.title.orEmpty())
                                }
                            )
                            .padding(horizontal = 10.dp)
                            .testTag("epg_channel_row_${channel.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.showChannelNumbers) {
                            Text(
                                text = channel.channelNumber.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(30.dp),
                                maxLines = 1
                            )
                        }
                        if (settings.showChannelLogos) {
                            ChannelLogoBadge(channel = channel, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.width(8.dp))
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
                    }

                    // 2. Center Program Guide Cells (On Now + Up Next / Catch-Up, smoothly navigable via D-pad Right)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (liveProg == null && nextProg == null && pastCatchupProg == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(BroadcastSurface.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(10.dp),
                                        onFocused = {
                                            previewChannel = channel
                                            previewProgram = null
                                        },
                                        onClick = { onPlayLive(channel, channel.name) }
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "${channel.groupTitle} • Press OK to watch ${channel.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            if (liveProg != null) {
                                EpgProgramCell(
                                    prog = liveProg,
                                    isLive = true,
                                    isCatchup = false,
                                    nowMs = nowMs,
                                    offsetMs = offsetMs,
                                    timeFmt = timeFmt,
                                    selected = activePreviewProgram?.id == liveProg.id && activePreviewChannel?.id == channel.id,
                                    onFocused = {
                                        previewChannel = channel
                                        previewProgram = liveProg
                                    },
                                    onClick = {
                                        previewChannel = channel
                                        previewProgram = liveProg
                                        onPlayLive(channel, liveProg.title)
                                    },
                                    modifier = Modifier.weight(1.35f).fillMaxHeight()
                                )
                            }
                            if (nextProg != null) {
                                EpgProgramCell(
                                    prog = nextProg,
                                    isLive = false,
                                    isCatchup = false,
                                    nowMs = nowMs,
                                    offsetMs = offsetMs,
                                    timeFmt = timeFmt,
                                    selected = activePreviewProgram?.id == nextProg.id && activePreviewChannel?.id == channel.id,
                                    onFocused = {
                                        previewChannel = channel
                                        previewProgram = nextProg
                                    },
                                    onClick = {
                                        previewChannel = channel
                                        previewProgram = nextProg
                                        onPlayLive(channel, nextProg.title)
                                    },
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                            if (pastCatchupProg != null && nextProg == null) {
                                EpgProgramCell(
                                    prog = pastCatchupProg,
                                    isLive = false,
                                    isCatchup = true,
                                    nowMs = nowMs,
                                    offsetMs = offsetMs,
                                    timeFmt = timeFmt,
                                    selected = activePreviewProgram?.id == pastCatchupProg.id && activePreviewChannel?.id == channel.id,
                                    onFocused = {
                                        previewChannel = channel
                                        previewProgram = pastCatchupProg
                                    },
                                    onClick = {
                                        previewChannel = channel
                                        previewProgram = pastCatchupProg
                                        onPlayCatchup(channel, pastCatchupProg)
                                    },
                                    modifier = Modifier.weight(0.95f).fillMaxHeight()
                                )
                            }
                        }
                    }

                    // 3. Sibling Favorite Toggle (NOT nested inside channel tile — prevents TV focus traps!)
                    IconButton(
                        onClick = { onToggleFavorite(channel) },
                        modifier = Modifier
                            .tvFocusRing(CircleShape)
                            .testTag("fav_btn_${channel.id}")
                    ) {
                        Icon(
                            imageVector = if (channel.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = stringResource(R.string.cd_favorite_toggle),
                            tint = if (channel.isFavorite) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpgProgramCell(
    prog: EpgProgramEntity,
    isLive: Boolean,
    isCatchup: Boolean,
    nowMs: Long,
    offsetMs: Long,
    timeFmt: SimpleDateFormat,
    selected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adjStart = prog.startTimeMs + offsetMs
    val adjEnd = prog.endTimeMs + offsetMs

    Box(
        modifier = modifier
            .background(
                color = when {
                    isLive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    isCatchup -> BroadcastSurface.copy(alpha = 0.55f)
                    else -> BroadcastSurface
                },
                shape = RoundedCornerShape(10.dp)
            )
            .tvRemoteFocusable(
                shape = RoundedCornerShape(10.dp),
                selected = selected,
                onFocused = onFocused,
                onClick = onClick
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
                if (isCatchup) {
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
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${timeFmt.format(Date(adjStart))} - ${timeFmt.format(Date(adjEnd))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (isCatchup) {
                    Text("CATCH-UP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                } else if (isLive) {
                    Text("LIVE", style = MaterialTheme.typography.labelSmall, color = StadiumEmerald)
                } else {
                    Text("NEXT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun TiviMateGuideHeader(
    previewChannel: ChannelEntity?,
    previewProgram: EpgProgramEntity?,
    nowMs: Long,
    offsetMs: Long,
    shownChannelCount: Int,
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
            .padding(horizontal = 16.dp, vertical = 10.dp)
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
                        text = if (totalChannelCount > shownChannelCount) {
                            "Showing $shownChannelCount of $totalChannelCount channels • Pick a category or Search"
                        } else {
                            "$shownChannelCount channels • Remote & Catch-Up Ready"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onNavigateToPlaylists,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("tv_guide_playlists_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlaylistPlay,
                        contentDescription = stringResource(R.string.nav_playlists),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("tv_guide_search_toggle")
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
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BroadcastSurface.copy(alpha = 0.88f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChannelLogoBadge(channel = previewChannel, modifier = Modifier.size(44.dp))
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onAddToMultiview(previewChannel) },
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("header_add_multiview_btn")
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
                            modifier = Modifier
                                .tvFocusRing(RoundedCornerShape(24.dp))
                                .testTag("header_watch_channel_btn")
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
                modifier = Modifier
                    .tvFocusRing(RoundedCornerShape(24.dp))
                    .testTag("empty_guide_add_playlist_btn")
            ) {
                Text("Manage Playlists")
            }
        }
    }
}
