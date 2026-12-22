package com.example.ui.multiview

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.tvRemoteFocusable
import com.example.ui.tvguide.ChannelLogoBadge
import com.example.ui.tvguide.QualityPill
import okhttp3.OkHttpClient

/**
 * TiviMate & IPTV Deck-style Multiview Wall:
 * Simultaneously plays up to 4 live streams in an adaptive grid with instant audio-focus switching,
 * one-tap expand to full-screen player, and quick channel picker.
 */
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiviewScreen(
    slots: List<ChannelEntity>,
    activeAudioIndex: Int,
    allChannels: List<ChannelEntity>,
    httpClient: OkHttpClient,
    userAgent: String,
    onSelectAudioIndex: (Int) -> Unit,
    onAddChannel: (ChannelEntity) -> Unit,
    onRemoveChannel: (Long) -> Unit,
    onClearAll: () -> Unit,
    onExpandChannel: (ChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showChannelPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("multiview_screen")
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("MULTIVIEW (${slots.size}/4)", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Tap any screen to focus audio • Up to 4 simultaneous live feeds",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (slots.isNotEmpty()) {
                    IconButton(onClick = onClearAll, modifier = Modifier.testTag("multiview_clear_btn")) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear all screens", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = { showChannelPicker = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("multiview_add_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Screen")
                }
            }
        }

        if (slots.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text("Build Your Live Multiview Wall", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Watch up to 4 sports games or live TV channels at once. Add channels here or tap 'Multi' on any matched fixture in the Sports Hub.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { showChannelPicker = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Channels")
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                val isLandscape = maxWidth > maxHeight
                when (slots.size) {
                    1 -> {
                        MultiviewTile(
                            channel = slots[0],
                            isAudioActive = activeAudioIndex == 0,
                            httpClient = httpClient,
                            userAgent = userAgent,
                            onFocusAudio = { onSelectAudioIndex(0) },
                            onExpand = { onExpandChannel(slots[0]) },
                            onRemove = { onRemoveChannel(slots[0].id) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    2 -> {
                        if (isLandscape) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                slots.forEachIndexed { idx, ch ->
                                    MultiviewTile(
                                        channel = ch,
                                        isAudioActive = activeAudioIndex == idx,
                                        httpClient = httpClient,
                                        userAgent = userAgent,
                                        onFocusAudio = { onSelectAudioIndex(idx) },
                                        onExpand = { onExpandChannel(ch) },
                                        onRemove = { onRemoveChannel(ch.id) },
                                        modifier = Modifier.weight(1f).fillMaxHeight()
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                slots.forEachIndexed { idx, ch ->
                                    MultiviewTile(
                                        channel = ch,
                                        isAudioActive = activeAudioIndex == idx,
                                        httpClient = httpClient,
                                        userAgent = userAgent,
                                        onFocusAudio = { onSelectAudioIndex(idx) },
                                        onExpand = { onExpandChannel(ch) },
                                        onRemove = { onRemoveChannel(ch.id) },
                                        modifier = Modifier.weight(1f).fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        // 2x2 Broadcast Grid (3 or 4 streams)
                        val rows = slots.chunked(2)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rows.forEachIndexed { rIdx, rowChannels ->
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowChannels.forEachIndexed { cIdx, ch ->
                                        val globalIdx = rIdx * 2 + cIdx
                                        MultiviewTile(
                                            channel = ch,
                                            isAudioActive = activeAudioIndex == globalIdx,
                                            httpClient = httpClient,
                                            userAgent = userAgent,
                                            onFocusAudio = { onSelectAudioIndex(globalIdx) },
                                            onExpand = { onExpandChannel(ch) },
                                            onRemove = { onRemoveChannel(ch.id) },
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    }
                                    if (rowChannels.size == 1) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = BroadcastSurface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                                .clickable { showChannelPicker = true }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    Text("Add 4th Screen", style = MaterialTheme.typography.labelMedium)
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
    }

    if (showChannelPicker) {
        ModalBottomSheet(
            onDismissRequest = { showChannelPicker = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Add Channel to Multiview", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    modifier = Modifier.height(380.dp)
                ) {
                    items(allChannels, key = { it.id }) { ch ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BroadcastSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddChannel(ch)
                                    showChannelPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChannelLogoBadge(channel = ch, modifier = Modifier.size(34.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(ch.groupTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                QualityPill(tag = ch.qualityTag)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MultiviewTile(
    channel: ChannelEntity,
    isAudioActive: Boolean,
    httpClient: OkHttpClient,
    userAgent: String,
    onFocusAudio: () -> Unit,
    onExpand: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(channel.id, channel.streamUrl) {
        val factory = OkHttpDataSource.Factory(httpClient).setUserAgent(userAgent)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(factory))
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(channel.streamUrl))
                prepare()
                playWhenReady = true
            }
    }

    LaunchedEffect(isAudioActive, player) {
        player.volume = if (isAudioActive) 1f else 0f
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .border(
                width = if (isAudioActive) 2.5.dp else 1.dp,
                color = if (isAudioActive) StadiumEmerald else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("multiview_tile_${channel.id}")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    this.player = player
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize()
        )

        // Overlay Channel Info & Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .tvRemoteFocusable(
                        shape = RoundedCornerShape(8.dp),
                        selected = isAudioActive,
                        onClick = onFocusAudio
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isAudioActive) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = stringResource(R.string.cd_audio_focus),
                    tint = if (isAudioActive) StadiumEmerald else Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row {
                IconButton(onClick = onExpand) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = "Full screen", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove screen", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
