package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.AspectRatioMode
import com.example.data.local.AudioOutputMode
import com.example.data.local.AutoFrameRateMode
import com.example.data.local.ChannelEntity
import com.example.data.local.RemoteButtonAction
import com.example.data.local.SubtitlePreferenceMode
import com.example.data.sports.EventPhase
import com.example.data.sports.LiveScoreAlert
import com.example.data.sports.MatchCentreDetail
import com.example.data.sports.SportEvent
import com.example.ui.PlaybackSession
import com.example.ui.sports.MatchCentreContent
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvFocusRing
import com.example.ui.tvguide.ChannelLogoBadge
import com.example.ui.tvguide.QualityPill
import com.example.ui.vod.formatVodDurationMs
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerOverlay(
    session: PlaybackSession,
    httpClient: OkHttpClient,
    settings: AppSettings,
    liveEvents: List<SportEvent>,
    liveScoreAlert: LiveScoreAlert?,
    activeMatchCentre: MatchCentreDetail?,
    isLoadingMatchCentre: Boolean,
    onClose: (Float, Long, Long) -> Unit,
    onChannelPrev: () -> Unit,
    onChannelNext: () -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onCycleAspectRatio: (AspectRatioMode) -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onCloseMatchCentre: () -> Unit,
    onWatchChannel: (ChannelEntity, SportEvent) -> Unit,
    onScheduleSingleMatch: (SportEvent) -> Unit,
    onScheduleAllTeamMatches: (SportEvent, String) -> Unit,
    onDismissScoreAlert: () -> Unit,
    onTraktScrobbleNow: (String, Float) -> Unit,
    onTraktPause: (Float) -> Unit,
    isTraktScrobbling: Boolean = false
) {
    val context = LocalContext.current
    var showControls by remember { mutableStateOf(true) }
    var showSportsTicker by remember { mutableStateOf(settings.sportsModePopups && !session.isVod) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    val isLiveStream = !session.isVod && !session.isCatchup
    val timeshiftActive = isLiveStream && settings.timeshiftEnabled
    val lowLatencyActive = isLiveStream && settings.lowLatencyLive && !settings.timeshiftEnabled
    var currentPosMs by remember { mutableLongStateOf(session.resumePositionMs) }
    var totalDurationMs by remember { mutableLongStateOf(0L) }
    var bufferedPosMs by remember { mutableLongStateOf(0L) }
    var liveOffsetMs by remember { mutableLongStateOf(0L) }
    var clockText by remember { mutableStateOf("") }
    var activeAudioIsForeign by remember(session.streamUrl) { mutableStateOf(false) }
    var subtitlesOnDemandEnabled by remember(session.streamUrl, settings.subtitlePreferenceMode) {
        mutableStateOf(
            settings.subtitlePreferenceMode == SubtitlePreferenceMode.AUTO ||
                settings.subtitlePreferenceMode == SubtitlePreferenceMode.FORCED_ONLY
        )
    }
    val clockFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }

    val exoPlayer = remember(
        context,
        settings.bufferSizeMode,
        settings.customUserAgent,
        settings.timeshiftEnabled,
        settings.timeshiftLengthMinutes,
        settings.lowLatencyLive,
        isLiveStream
    ) {
        val dataSourceFactory = OkHttpDataSource.Factory(httpClient)
            .setUserAgent(settings.customUserAgent)
        val buf = settings.bufferSizeMode
        val loadControlBuilder = DefaultLoadControl.Builder()
        if (lowLatencyActive) {
            loadControlBuilder.setBufferDurationsMs(
                1_500,
                6_000,
                600,
                1_200
            )
        } else {
            loadControlBuilder.setBufferDurationsMs(
                buf.minBufferMs,
                buf.maxBufferMs,
                buf.playbackBufferMs,
                buf.playbackBufferMs
            )
        }
        if (timeshiftActive) {
            val backBufferMs = (settings.timeshiftLengthMinutes.coerceIn(15, 180) * 60_000)
            loadControlBuilder
                .setBackBuffer(backBufferMs, true)
                .setPrioritizeTimeOverSizeThresholds(false)
        }
        ExoPlayer.Builder(context)
            .setLoadControl(loadControlBuilder.build())
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
    }

    // Apply Auto Frame Rate (AFR) strategy according to IPTV Deck setting
    LaunchedEffect(exoPlayer, settings.autoFrameRateMode, session.isVod) {
        val strategy = when (settings.autoFrameRateMode) {
            AutoFrameRateMode.OFF -> C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
            AutoFrameRateMode.FILMS_AND_SERIES -> {
                if (session.isVod) C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
                else C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
            }
            AutoFrameRateMode.FILMS_SERIES_LIVE -> C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
        }
        exoPlayer.videoChangeFrameRateStrategy = strategy
    }

    // Apply Stereo / Surround Audio & Subtitle Preference Mode dynamically
    LaunchedEffect(
        exoPlayer,
        settings.audioOutputMode,
        settings.subtitlePreferenceMode,
        subtitlesOnDemandEnabled,
        activeAudioIsForeign
    ) {
        val systemLang = Locale.getDefault().language.ifBlank { "en" }
        val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        when (settings.audioOutputMode) {
            AudioOutputMode.STEREO -> {
                paramsBuilder
                    .setMaxAudioChannelCount(2)
                    .setPreferredAudioMimeTypes(MimeTypes.AUDIO_AAC)
            }
            AudioOutputMode.SURROUND -> {
                paramsBuilder
                    .setMaxAudioChannelCount(8)
                    .setPreferredAudioMimeTypes(
                        MimeTypes.AUDIO_E_AC3_JOC,
                        MimeTypes.AUDIO_E_AC3,
                        MimeTypes.AUDIO_AC3,
                        MimeTypes.AUDIO_DTS_HD,
                        MimeTypes.AUDIO_DTS,
                        MimeTypes.AUDIO_TRUEHD
                    )
            }
            AudioOutputMode.AUTO -> {
                paramsBuilder
                    .setMaxAudioChannelCount(Int.MAX_VALUE)
                    .setPreferredAudioMimeTypes()
            }
        }

        when (settings.subtitlePreferenceMode) {
            SubtitlePreferenceMode.AUTO -> {
                paramsBuilder
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesOnDemandEnabled)
                    .setPreferredTextLanguage(systemLang)
                    .setPreferredTextRoleFlags(0)
                    .setSelectUndeterminedTextLanguage(true)
            }
            SubtitlePreferenceMode.FOREIGN_AUDIO -> {
                val enableForForeign = activeAudioIsForeign || subtitlesOnDemandEnabled
                paramsBuilder
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enableForForeign)
                    .setPreferredTextLanguage(systemLang)
                    .setPreferredTextRoleFlags(0)
            }
            SubtitlePreferenceMode.FORCED_ONLY -> {
                paramsBuilder
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesOnDemandEnabled)
                    .setPreferredTextLanguage(systemLang)
                    .setPreferredTextRoleFlags(0)
                    .setSelectUndeterminedTextLanguage(false)
                    .setIgnoredTextSelectionFlags(C.SELECTION_FLAG_DEFAULT or C.SELECTION_FLAG_AUTOSELECT)
            }
            SubtitlePreferenceMode.ON_DEMAND -> {
                paramsBuilder
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesOnDemandEnabled)
                    .setPreferredTextLanguage(systemLang)
                    .setPreferredTextRoleFlags(0)
            }
            SubtitlePreferenceMode.OFF -> {
                paramsBuilder
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesOnDemandEnabled)
            }
        }
        exoPlayer.trackSelectionParameters = paramsBuilder.build()
    }

    val seekStepMs = (settings.vodSeekStepSeconds.coerceIn(5, 120) * 1000L)

    fun performRemoteAction(action: RemoteButtonAction): Boolean {
        return when (action) {
            RemoteButtonAction.NEXT_CHANNEL -> {
                onChannelNext(); true
            }
            RemoteButtonAction.PREV_CHANNEL -> {
                onChannelPrev(); true
            }
            RemoteButtonAction.SHOW_CONTROLS -> {
                showControls = !showControls; true
            }
            RemoteButtonAction.PLAY_PAUSE -> {
                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                showControls = true
                true
            }
            RemoteButtonAction.SEEK_FORWARD -> {
                exoPlayer.seekTo(exoPlayer.currentPosition + seekStepMs)
                showControls = true
                true
            }
            RemoteButtonAction.SEEK_BACKWARD -> {
                exoPlayer.seekTo((exoPlayer.currentPosition - seekStepMs).coerceAtLeast(0L))
                showControls = true
                true
            }
            RemoteButtonAction.NONE -> false
        }
    }

    fun currentProgressPct(): Float {
        val dur = exoPlayer.duration
        if (dur <= 0L) return 50f
        return ((exoPlayer.currentPosition.toFloat() / dur.toFloat()) * 100f).coerceIn(0f, 100f)
    }

    fun closeWithProgress() {
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        onClose(currentProgressPct(), pos, dur)
    }

    BackHandler {
        if (activeMatchCentre != null) {
            onCloseMatchCentre()
        } else {
            closeWithProgress()
        }
    }

    LaunchedEffect(exoPlayer, session.streamUrl, session.resumePositionMs, lowLatencyActive) {
        playbackError = null
        isBuffering = true
        val mediaItemBuilder = MediaItem.Builder().setUri(session.streamUrl)
        if (lowLatencyActive) {
            mediaItemBuilder.setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(1_500L)
                    .setMinOffsetMs(500L)
                    .setMaxOffsetMs(4_000L)
                    .setMaxPlaybackSpeed(1.04f)
                    .build()
            )
        }
        exoPlayer.setMediaItem(mediaItemBuilder.build())
        exoPlayer.prepare()
        if (session.resumePositionMs > 5_000L) {
            exoPlayer.seekTo(session.resumePositionMs)
        }
        exoPlayer.playWhenReady = true
    }

    // Track elapsed position, duration, timeshift behind-live offset & live player clock
    LaunchedEffect(exoPlayer, session.streamUrl) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            totalDurationMs = exoPlayer.duration.coerceAtLeast(0L)
            bufferedPosMs = exoPlayer.bufferedPosition.coerceAtLeast(currentPosMs)
            liveOffsetMs = if (exoPlayer.isCurrentMediaItemLive) {
                (bufferedPosMs - currentPosMs).coerceAtLeast(0L)
            } else {
                0L
            }
            clockText = clockFmt.format(Date())
            delay(1000L)
        }
    }

    // Auto-reconnect on transient live stream errors if enabled in Playback settings
    LaunchedEffect(playbackError, settings.autoReconnectOnError) {
        if (playbackError != null && settings.autoReconnectOnError && !session.isVod) {
            delay(3500L)
            playbackError = null
            isBuffering = true
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    onTraktPause(currentProgressPct())
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val sysLang = Locale.getDefault().language.ifBlank { "en" }
                var detectedForeign = false
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_AUDIO && group.isSelected) {
                        for (i in 0 until group.length) {
                            if (group.isTrackSelected(i)) {
                                val lang = group.getTrackFormat(i).language
                                if (!lang.isNullOrBlank() &&
                                    !lang.equals("und", ignoreCase = true) &&
                                    !lang.startsWith(sysLang, ignoreCase = true)
                                ) {
                                    detectedForeign = true
                                }
                            }
                        }
                    }
                }
                activeAudioIsForeign = detectedForeign
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = error.localizedMessage ?: "Stream unavailable or offline"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Auto-hide controls after configured timeout while playing
    LaunchedEffect(showControls, isPlaying, activeMatchCentre, settings.osdTimeoutSeconds) {
        if (showControls && isPlaying && activeMatchCentre == null) {
            delay(settings.osdTimeoutSeconds.coerceIn(2, 30) * 1000L)
            showControls = false
        }
    }

    // Auto-dismiss live score popup after 7s
    LaunchedEffect(liveScoreAlert) {
        if (liveScoreAlert != null) {
            delay(7000L)
            onDismissScoreAlert()
        }
    }

    val resizeMode = when (settings.aspectRatioMode) {
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp) {
                    when (ev.key) {
                        Key.ChannelUp, Key.PageUp -> {
                            onChannelPrev(); true
                        }
                        Key.ChannelDown, Key.PageDown -> {
                            onChannelNext(); true
                        }
                        Key.MediaPlayPause, Key.Spacebar -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            showControls = true
                            true
                        }
                        Key.Info -> {
                            showControls = !showControls; true
                        }
                        Key.DirectionUp -> if (!showControls) performRemoteAction(settings.remoteUpAction) else false
                        Key.DirectionDown -> if (!showControls) performRemoteAction(settings.remoteDownAction) else false
                        Key.DirectionLeft -> if (!showControls) performRemoteAction(settings.remoteLeftAction) else false
                        Key.DirectionRight -> if (!showControls) performRemoteAction(settings.remoteRightAction) else false
                        Key.DirectionCenter, Key.Enter -> if (!showControls) performRemoteAction(settings.remoteOkAction) else false
                        else -> false
                    }
                } else false
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
            .testTag("full_video_player")
    ) {
        val isWide = maxWidth >= 700.dp

        // Media3 Surface View with IPTV Deck Subtitle Size & Clean Styling
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    this.resizeMode = resizeMode
                    subtitleView?.apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                        setFractionalTextSize(settings.subtitleSize.fraction)
                        setStyle(
                            CaptionStyleCompat(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.argb(175, 0, 0, 0),
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                android.graphics.Color.BLACK,
                                null
                            )
                        )
                    }
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = resizeMode
                view.subtitleView?.setFractionalTextSize(settings.subtitleSize.fraction)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering or Error indicator
        if (isBuffering) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (playbackError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BroadcastObsidian.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Stream Playback Issue", style = MaterialTheme.typography.titleMedium, color = LiveCrimson)
                    Text(
                        text = playbackError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Sports Mode Live Score Popup Banner (IPTV Deck signature!)
        AnimatedVisibility(
            visible = liveScoreAlert != null && !settings.hideScores,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = 64.dp, end = 16.dp)
        ) {
            liveScoreAlert?.let { alert ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BroadcastObsidian.copy(alpha = 0.92f),
                    modifier = Modifier
                        .border(1.5.dp, StadiumEmerald, RoundedCornerShape(12.dp))
                        .clickable { onDismissScoreAlert() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LiveCrimson)
                        )
                        Column {
                            Text(
                                text = "SCORE UPDATE • ${alert.leagueShortName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StadiumEmerald
                            )
                            Text(
                                text = "${alert.summaryText} (${alert.statusDetail})",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // TiviMate-Style Translucent OSD Controls
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            val osdTopAlpha = if (settings.transparentOsd) 0.78f else 0.96f
            val osdBottomAlpha = if (settings.transparentOsd) 0.86f else 0.98f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = osdTopAlpha),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = osdBottomAlpha)
                            )
                        )
                    )
                    .safeDrawingPadding()
            ) {
                // Top OSD Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { closeWithProgress() },
                        modifier = Modifier
                            .tvFocusRing(CircleShape)
                            .testTag("player_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                    ChannelLogoBadge(channel = session.channel, modifier = Modifier.size(38.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = when {
                                    session.isVod -> MaterialTheme.colorScheme.primary
                                    session.isCatchup -> MaterialTheme.colorScheme.primary
                                    else -> LiveCrimson
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    if (session.isCatchup) {
                                        Icon(Icons.Filled.History, contentDescription = null, tint = Color.Black, modifier = Modifier.size(11.dp))
                                    }
                                    Text(
                                        text = when {
                                            session.isVod -> "VOD"
                                            session.isCatchup -> "CATCH-UP"
                                            else -> "LIVE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (session.isCatchup || session.isVod) Color.Black else Color.White
                                    )
                                }
                            }
                            Text(
                                text = session.programTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            QualityPill(tag = session.channel.qualityTag)
                            if (lowLatencyActive) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = StadiumEmerald.copy(alpha = 0.22f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Filled.Speed, contentDescription = null, tint = StadiumEmerald, modifier = Modifier.size(11.dp))
                                        Text("LOW LATENCY", style = MaterialTheme.typography.labelSmall, color = StadiumEmerald)
                                    }
                                }
                            } else if (timeshiftActive) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "TIMESHIFT ${settings.timeshiftLengthMinutes}M",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = session.programSubtitle.ifBlank { session.channel.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!session.isVod) {
                        IconButton(
                            onClick = { showSportsTicker = !showSportsTicker },
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("player_sports_mode_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsScore,
                                contentDescription = stringResource(R.string.cd_sports_mode),
                                tint = if (showSportsTicker) StadiumEmerald else Color.White.copy(alpha = 0.7f)
                            )
                        }

                        val targetEvent = session.associatedEvent ?: liveEvents.firstOrNull { it.phase == EventPhase.LIVE } ?: liveEvents.firstOrNull()
                        if (targetEvent != null) {
                            IconButton(
                                onClick = {
                                    if (activeMatchCentre != null) onCloseMatchCentre() else onOpenMatchCentre(targetEvent)
                                },
                                modifier = Modifier
                                    .tvFocusRing(CircleShape)
                                    .testTag("player_match_centre_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Analytics,
                                    contentDescription = stringResource(R.string.cd_match_centre),
                                    tint = if (activeMatchCentre != null) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onTraktScrobbleNow(session.programTitle, currentProgressPct()) },
                        modifier = Modifier
                            .tvFocusRing(CircleShape)
                            .testTag("player_trakt_scrobble_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdded,
                            contentDescription = "Scrobble to Trakt",
                            tint = if (isTraktScrobbling) LiveCrimson else Color.White
                        )
                    }

                    if (settings.showPlayerClock && clockText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (!session.isVod) {
                        IconButton(
                            onClick = { onAddToMultiview(session.channel) },
                            modifier = Modifier
                                .tvFocusRing(CircleShape)
                                .testTag("player_add_multiview_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = stringResource(R.string.cd_add_multiview),
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Controls + Sports Mode Live Score Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Sports Mode Live Ticker inside Player
                    if (showSportsTicker && liveEvents.isNotEmpty() && !settings.hideScores) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("player_live_scores_ticker")
                        ) {
                            items(liveEvents.take(10), key = { it.id }) { ev ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BroadcastSurface.copy(alpha = 0.88f),
                                    modifier = Modifier
                                        .border(
                                            1.dp,
                                            if (ev.phase == EventPhase.LIVE) LiveCrimson.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.15f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onOpenMatchCentre(ev) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = ev.leagueShortName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${ev.away.abbreviation} ${ev.away.score} - ${ev.home.score} ${ev.home.abbreviation}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = ev.statusDetail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ev.phase == EventPhase.LIVE) LiveCrimson else Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Seek Bar for VOD Movies, Series Episodes & Catch-up
                    if ((session.isVod || session.isCatchup) && totalDurationMs > 0L) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Slider(
                                value = currentPosMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                                onValueChange = { target ->
                                    val targetLong = target.toLong()
                                    currentPosMs = targetLong
                                    exoPlayer.seekTo(targetLong)
                                },
                                valueRange = 0f..totalDurationMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("player_vod_seekbar")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatVodDurationMs(currentPosMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = formatVodDurationMs(totalDurationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }
                    } else if (timeshiftActive) {
                        val timeshiftEndMs = maxOf(bufferedPosMs, totalDurationMs, currentPosMs, 1_000L)
                        val maxWindowMs = settings.timeshiftLengthMinutes * 60_000L
                        val timeshiftStartMs = (timeshiftEndMs - maxWindowMs).coerceAtLeast(0L)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Slider(
                                value = currentPosMs.toFloat().coerceIn(timeshiftStartMs.toFloat(), timeshiftEndMs.toFloat()),
                                onValueChange = { target ->
                                    val targetLong = target.toLong()
                                    currentPosMs = targetLong
                                    exoPlayer.seekTo(targetLong)
                                },
                                valueRange = timeshiftStartMs.toFloat()..timeshiftEndMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("player_timeshift_seekbar")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (liveOffsetMs > 4_000L) {
                                        "TIMESHIFT • -${formatVodDurationMs(liveOffsetMs)} behind LIVE"
                                    } else {
                                        "TIMESHIFT ACTIVE • ${settings.timeshiftLengthMinutes}m window ready"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (liveOffsetMs > 4_000L) TrophyAmber else StadiumEmerald
                                )
                                if (liveOffsetMs > 4_000L) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = LiveCrimson,
                                        modifier = Modifier
                                            .tvFocusRing(RoundedCornerShape(8.dp))
                                            .clickable {
                                                exoPlayer.seekToDefaultPosition()
                                                exoPlayer.play()
                                            }
                                            .testTag("player_jump_live_btn")
                                    ) {
                                        Text(
                                            text = "JUMP TO LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Transport & Channel/Episode Zapping Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onChannelPrev,
                                modifier = Modifier
                                    .tvFocusRing(CircleShape)
                                    .testTag("player_ch_prev")
                            ) {
                                Icon(
                                    Icons.Filled.SkipPrevious,
                                    contentDescription = if (session.isVod) "Previous episode" else "Previous channel",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - seekStepMs).coerceAtLeast(0L)) },
                                modifier = Modifier.tvFocusRing(CircleShape)
                            ) {
                                Icon(Icons.Filled.Replay10, contentDescription = "Rewind ${settings.vodSeekStepSeconds} seconds", tint = Color.White)
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                IconButton(
                                    onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                                    modifier = Modifier
                                        .tvFocusRing(CircleShape)
                                        .testTag("player_play_pause_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_pause),
                                        tint = Color.Black
                                    )
                                }
                            }
                            IconButton(
                                onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + seekStepMs) },
                                modifier = Modifier.tvFocusRing(CircleShape)
                            ) {
                                Icon(Icons.Filled.Forward10, contentDescription = "Forward ${settings.vodSeekStepSeconds} seconds", tint = Color.White)
                            }
                            IconButton(
                                onClick = onChannelNext,
                                modifier = Modifier
                                    .tvFocusRing(CircleShape)
                                    .testTag("player_ch_next")
                            ) {
                                Icon(
                                    Icons.Filled.SkipNext,
                                    contentDescription = if (session.isVod) "Next episode" else "Next channel",
                                    tint = Color.White
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { subtitlesOnDemandEnabled = !subtitlesOnDemandEnabled },
                                modifier = Modifier
                                    .tvFocusRing(CircleShape)
                                    .testTag("player_subtitles_toggle_btn")
                            ) {
                                val ccActive = subtitlesOnDemandEnabled ||
                                    (settings.subtitlePreferenceMode == SubtitlePreferenceMode.FOREIGN_AUDIO && activeAudioIsForeign)
                                Icon(
                                    imageVector = if (ccActive) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionDisabled,
                                    contentDescription = "Toggle Subtitles (${settings.subtitlePreferenceMode.label})",
                                    tint = if (ccActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.65f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val modes = AspectRatioMode.entries
                                    val next = modes[(modes.indexOf(settings.aspectRatioMode) + 1) % modes.size]
                                    onCycleAspectRatio(next)
                                },
                                modifier = Modifier
                                    .tvFocusRing(CircleShape)
                                    .testTag("player_aspect_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AspectRatio,
                                    contentDescription = stringResource(R.string.cd_aspect_ratio),
                                    tint = Color.White
                                )
                            }
                            Text(
                                text = settings.aspectRatioMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            if (!session.isVod) {
                                Spacer(Modifier.width(6.dp))
                                IconButton(
                                    onClick = { onToggleFavorite(session.channel) },
                                    modifier = Modifier.tvFocusRing(CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (session.channel.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = stringResource(R.string.cd_favorite_toggle),
                                        tint = if (session.channel.isFavorite) TrophyAmber else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // In-Player Match Centre Overlay Drawer (IPTV Deck signature!)
        AnimatedVisibility(
            visible = activeMatchCentre != null,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .safeDrawingPadding()
                .then(
                    if (isWide) Modifier.width(400.dp).fillMaxHeight()
                    else Modifier.fillMaxWidth().fillMaxHeight(0.75f).align(Alignment.BottomCenter)
                )
        ) {
            activeMatchCentre?.let { detail ->
                MatchCentreContent(
                    detail = detail,
                    isLoading = isLoadingMatchCentre,
                    hideScores = settings.hideScores,
                    isOverlayMode = true,
                    onClose = onCloseMatchCentre,
                    onWatchChannel = onWatchChannel,
                    onAddToMultiview = onAddToMultiview,
                    onScheduleSingleMatch = onScheduleSingleMatch,
                    onScheduleAllTeamMatches = onScheduleAllTeamMatches
                )
            }
        }
    }
}
