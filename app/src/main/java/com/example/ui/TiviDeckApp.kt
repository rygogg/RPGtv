package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsScore
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.GroupCount
import com.example.data.sports.EventPhase
import com.example.data.trakt.TraktSession
import com.example.data.updater.AppUpdateInfo
import com.example.data.updater.UpdateInstallState
import com.example.ui.multiview.MultiviewScreen
import com.example.ui.player.VideoPlayerOverlay
import com.example.ui.playlists.PlaylistManagerScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.UpdateAvailableDialog
import com.example.ui.sports.MatchCentreContent
import com.example.ui.sports.SportsHubScreen
import com.example.ui.splash.RpgtvSplashOverlay
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.TiviDeckTheme
import com.example.ui.theme.tvRemoteFocusable
import com.example.ui.trakt.TraktHubScreen
import com.example.ui.trakt.TraktUiState
import com.example.ui.tvguide.TvGuideScreen

private enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val showInCompactBar: Boolean = true
) {
    TV_GUIDE("tv_guide", "TV Guide", Icons.Filled.LiveTv, Icons.Outlined.LiveTv, true),
    SPORTS_HUB("sports_hub", "Sports", Icons.Filled.SportsScore, Icons.Outlined.SportsScore, true),
    TRAKT("trakt", "Trakt", Icons.Filled.Movie, Icons.Outlined.Movie, true),
    MULTIVIEW("multiview", "Multiview", Icons.Filled.GridView, Icons.Outlined.GridView, true),
    PLAYLISTS("playlists", "Playlists", Icons.Filled.PlaylistPlay, Icons.Outlined.PlaylistPlay, false),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TiviDeckApp(viewModel: TiviDeckViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val totalChannelCount by viewModel.totalChannelCount.collectAsStateWithLifecycle()
    val groupCounts by viewModel.groupCounts.collectAsStateWithLifecycle()
    val quickChannels by viewModel.quickChannels.collectAsStateWithLifecycle()
    val sportsChannels by viewModel.sportsChannels.collectAsStateWithLifecycle()
    val filteredChannels by viewModel.filteredChannels.collectAsStateWithLifecycle()
    val epgPrograms by viewModel.epgPrograms.collectAsStateWithLifecycle()
    val epgByTvgId by viewModel.epgByTvgId.collectAsStateWithLifecycle()
    val selectedGroupFilter by viewModel.selectedGroupFilter.collectAsStateWithLifecycle()
    val tvSearchQuery by viewModel.tvSearchQuery.collectAsStateWithLifecycle()
    val sportsUiState by viewModel.sportsUiState.collectAsStateWithLifecycle()
    val followedSports by viewModel.followedSports.collectAsStateWithLifecycle()
    val recordings by viewModel.scheduledRecordings.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val multiviewSlots by viewModel.multiviewSlots.collectAsStateWithLifecycle()
    val activeMultiviewAudioIndex by viewModel.activeMultiviewAudioIndex.collectAsStateWithLifecycle()
    val liveScoreAlert by viewModel.liveScoreAlert.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isPlaylistBusy by viewModel.isPlaylistBusy.collectAsStateWithLifecycle()
    val traktSession by viewModel.trakt.session.collectAsStateWithLifecycle()
    val traktUiState by viewModel.trakt.uiState.collectAsStateWithLifecycle()
    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val isCheckingUpdates by viewModel.isCheckingUpdates.collectAsStateWithLifecycle()
    val updateInstallState by viewModel.updateInstallState.collectAsStateWithLifecycle()

    var currentTabName by rememberSaveable { mutableStateOf(AppDestination.TV_GUIDE.name) }
    val currentTab = remember(currentTabName) { AppDestination.valueOf(currentTabName) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var isNavRailFocused by remember { mutableStateOf(false) }

    val navRailRequesters = remember {
        AppDestination.entries.associateWith { FocusRequester() }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val liveEventsCount = remember(sportsUiState.events) {
        sportsUiState.events.count { it.phase == EventPhase.LIVE }
    }

    TiviDeckTheme(accentPreset = settings.accentPreset) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BroadcastObsidian)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 720.dp

                // Give Android TV remote immediate visible focus on the left rail once splash ends
                LaunchedEffect(showSplash, useNavigationRail) {
                    if (!showSplash && useNavigationRail) {
                        runCatching { navRailRequesters[currentTab]?.requestFocus() }
                    }
                }

                // TiviMate-style TV Back behavior: Back inside a screen jumps cleanly to the left Navigation Rail!
                BackHandler(
                    enabled = activePlayback == null &&
                        sportsUiState.activeMatchCentre == null &&
                        !showSplash &&
                        (
                            (useNavigationRail && !isNavRailFocused) ||
                                (!useNavigationRail && currentTab != AppDestination.TV_GUIDE)
                            )
                ) {
                    if (useNavigationRail) {
                        runCatching { navRailRequesters[currentTab]?.requestFocus() }
                    } else {
                        currentTabName = AppDestination.TV_GUIDE.name
                    }
                }

                if (useNavigationRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        TvSideNavigationRail(
                            currentTab = currentTab,
                            liveEventsCount = liveEventsCount,
                            multiviewCount = multiviewSlots.size,
                            upNextCount = traktUiState.upNextShows.size,
                            requesters = navRailRequesters,
                            onRailFocusChanged = { isNavRailFocused = it },
                            onSelectTab = { currentTabName = it.name }
                        )

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                            containerColor = BroadcastObsidian,
                            modifier = Modifier.weight(1f)
                        ) { innerPadding ->
                            MainTabContent(
                                currentTab = currentTab,
                                viewModel = viewModel,
                                filteredChannels = filteredChannels,
                                totalChannelCount = totalChannelCount,
                                groupCounts = groupCounts,
                                quickChannels = quickChannels,
                                sportsChannels = sportsChannels,
                                playlists = playlists,
                                epgPrograms = epgPrograms,
                                epgByTvgId = epgByTvgId,
                                settings = settings,
                                selectedGroupFilter = selectedGroupFilter,
                                tvSearchQuery = tvSearchQuery,
                                sportsUiState = sportsUiState,
                                followedSports = followedSports,
                                recordings = recordings,
                                multiviewSlots = multiviewSlots,
                                activeMultiviewAudioIndex = activeMultiviewAudioIndex,
                                isPlaylistBusy = isPlaylistBusy,
                                traktSession = traktSession,
                                traktUiState = traktUiState,
                                updateInfo = updateInfo,
                                updateInstallState = updateInstallState,
                                isCheckingUpdates = isCheckingUpdates,
                                onNavigateToTab = { currentTabName = it.name },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                } else {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        containerColor = BroadcastObsidian,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            NavigationBar(
                                containerColor = BroadcastNavy,
                                modifier = Modifier.testTag("main_bottom_nav")
                            ) {
                                AppDestination.entries.filter { it.showInCompactBar }.forEach { dest ->
                                    val selected = currentTab == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTabName = dest.name },
                                        icon = {
                                            DestinationIconWithBadge(
                                                dest = dest,
                                                selected = selected,
                                                liveEventsCount = liveEventsCount,
                                                multiviewCount = multiviewSlots.size,
                                                upNextCount = traktUiState.upNextShows.size
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("nav_item_${dest.route}")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        MainTabContent(
                            currentTab = currentTab,
                            viewModel = viewModel,
                            filteredChannels = filteredChannels,
                            totalChannelCount = totalChannelCount,
                            groupCounts = groupCounts,
                            quickChannels = quickChannels,
                            sportsChannels = sportsChannels,
                            playlists = playlists,
                            epgPrograms = epgPrograms,
                            epgByTvgId = epgByTvgId,
                            settings = settings,
                            selectedGroupFilter = selectedGroupFilter,
                            tvSearchQuery = tvSearchQuery,
                            sportsUiState = sportsUiState,
                            followedSports = followedSports,
                            recordings = recordings,
                            multiviewSlots = multiviewSlots,
                            activeMultiviewAudioIndex = activeMultiviewAudioIndex,
                            isPlaylistBusy = isPlaylistBusy,
                            traktSession = traktSession,
                            traktUiState = traktUiState,
                            updateInfo = updateInfo,
                            updateInstallState = updateInstallState,
                            isCheckingUpdates = isCheckingUpdates,
                            onNavigateToTab = { currentTabName = it.name },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }

            if (activePlayback == null && sportsUiState.activeMatchCentre != null) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { viewModel.closeMatchCentre() },
                    sheetState = sheetState,
                    containerColor = BroadcastNavy,
                    dragHandle = null
                ) {
                    sportsUiState.activeMatchCentre?.let { detail ->
                        MatchCentreContent(
                            detail = detail,
                            isLoading = sportsUiState.isLoadingMatchCentre,
                            hideScores = settings.hideScores,
                            isOverlayMode = false,
                            onClose = { viewModel.closeMatchCentre() },
                            onWatchChannel = { ch, ev ->
                                viewModel.closeMatchCentre()
                                viewModel.playLiveChannel(ch, ev.shortName, ev)
                            },
                            onAddToMultiview = { ch -> viewModel.addToMultiview(ch) },
                            onScheduleSingleMatch = { ev -> viewModel.scheduleMatchRecording(ev, false) },
                            onScheduleAllTeamMatches = { ev, team -> viewModel.scheduleMatchRecording(ev, true, team) }
                        )
                    }
                }
            }

            activePlayback?.let { session ->
                VideoPlayerOverlay(
                    session = session,
                    httpClient = viewModel.repository.httpClient,
                    settings = settings,
                    liveEvents = sportsUiState.events,
                    liveScoreAlert = liveScoreAlert,
                    activeMatchCentre = sportsUiState.activeMatchCentre,
                    isLoadingMatchCentre = sportsUiState.isLoadingMatchCentre,
                    onClose = { pct -> viewModel.closePlayer(pct) },
                    onChannelPrev = { viewModel.tuneAdjacentChannel(-1) },
                    onChannelNext = { viewModel.tuneAdjacentChannel(1) },
                    onToggleFavorite = { viewModel.toggleChannelFavorite(it) },
                    onAddToMultiview = { ch ->
                        viewModel.addToMultiview(ch)
                        viewModel.closePlayer(0f)
                        currentTabName = AppDestination.MULTIVIEW.name
                    },
                    onCycleAspectRatio = { viewModel.setAspectRatio(it) },
                    onOpenMatchCentre = { viewModel.openMatchCentre(it) },
                    onCloseMatchCentre = { viewModel.closeMatchCentre() },
                    onWatchChannel = { ch, ev ->
                        viewModel.closeMatchCentre()
                        viewModel.playLiveChannel(ch, ev.shortName, ev)
                    },
                    onScheduleSingleMatch = { ev -> viewModel.scheduleMatchRecording(ev, false) },
                    onScheduleAllTeamMatches = { ev, team -> viewModel.scheduleMatchRecording(ev, true, team) },
                    onDismissScoreAlert = { viewModel.dismissScoreAlert() },
                    onTraktScrobbleNow = { title, pct -> viewModel.trakt.manualScrobbleCurrentProgram(title, pct) },
                    onTraktPause = { pct -> viewModel.trakt.onPlaybackPaused(pct) },
                    isTraktScrobbling = traktUiState.activeScrobbleItem != null
                )
            }

            RpgtvSplashOverlay(
                visible = showSplash,
                onFinished = { showSplash = false }
            )

            if (!showSplash && showUpdateDialog && updateInfo?.isUpdateAvailable == true) {
                updateInfo?.let { info ->
                    UpdateAvailableDialog(
                        updateInfo = info,
                        installState = updateInstallState,
                        savedDownloaderCode = settings.downloaderCode,
                        onDownloadAndInstall = { viewModel.downloadAndInstallUpdate(info.apkDownloadUrl) },
                        onRetryInstall = { path -> viewModel.retryInstallDownloadedApk(path) },
                        onDismiss = { viewModel.dismissUpdateDialog() }
                    )
                }
            }
        }
    }
}

/**
 * TV-native left Navigation Rail built specifically for smooth, lag-free D-pad remote control:
 * - Unmistakable bright cyan focus ring + active pill highlight
 * - Instant Up/Down movement across sections and Right into active content
 * - Back button from anywhere inside a tab returns focus smoothly here
 */
@Composable
private fun TvSideNavigationRail(
    currentTab: AppDestination,
    liveEventsCount: Int,
    multiviewCount: Int,
    upNextCount: Int,
    requesters: Map<AppDestination, FocusRequester>,
    onRailFocusChanged: (Boolean) -> Unit,
    onSelectTab: (AppDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .width(124.dp)
            .fillMaxHeight()
            .background(BroadcastNavy)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 14.dp)
            .onFocusChanged { onRailFocusChanged(it.hasFocus) }
            .focusGroup()
            .testTag("main_nav_rail"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "RPGtv",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        AppDestination.entries.forEach { dest ->
            val selected = currentTab == dest
            val requester = requesters[dest] ?: remember { FocusRequester() }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .focusRequester(requester)
                    .tvRemoteFocusable(
                        shape = RoundedCornerShape(12.dp),
                        selected = selected,
                        onClick = { onSelectTab(dest) }
                    )
                    .testTag("nav_item_${dest.route}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DestinationIconWithBadge(
                        dest = dest,
                        selected = selected,
                        liveEventsCount = liveEventsCount,
                        multiviewCount = multiviewCount,
                        upNextCount = upNextCount
                    )
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = BroadcastSurface
        ) {
            Text(
                text = "BACK = Menu",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun DestinationIconWithBadge(
    dest: AppDestination,
    selected: Boolean,
    liveEventsCount: Int,
    multiviewCount: Int,
    upNextCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    when {
        dest == AppDestination.SPORTS_HUB && liveEventsCount > 0 -> {
            BadgedBox(badge = { Badge { Text(liveEventsCount.toString()) } }) {
                Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        dest == AppDestination.TRAKT && upNextCount > 0 -> {
            BadgedBox(badge = { Badge { Text(upNextCount.toString()) } }) {
                Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        dest == AppDestination.MULTIVIEW && multiviewCount > 0 -> {
            BadgedBox(badge = { Badge { Text(multiviewCount.toString()) } }) {
                Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        else -> Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MainTabContent(
    currentTab: AppDestination,
    viewModel: TiviDeckViewModel,
    filteredChannels: List<ChannelEntity>,
    totalChannelCount: Int,
    groupCounts: List<GroupCount>,
    quickChannels: List<ChannelEntity>,
    sportsChannels: List<ChannelEntity>,
    playlists: List<com.example.data.local.PlaylistEntity>,
    epgPrograms: List<EpgProgramEntity>,
    epgByTvgId: Map<String, List<EpgProgramEntity>>,
    settings: com.example.data.local.AppSettings,
    selectedGroupFilter: ChannelGroupFilter,
    tvSearchQuery: String,
    sportsUiState: SportsUiState,
    followedSports: List<com.example.data.local.FollowedSportsItemEntity>,
    recordings: List<com.example.data.local.ScheduledRecordingEntity>,
    multiviewSlots: List<ChannelEntity>,
    activeMultiviewAudioIndex: Int,
    isPlaylistBusy: Boolean,
    traktSession: TraktSession,
    traktUiState: TraktUiState,
    updateInfo: AppUpdateInfo?,
    updateInstallState: UpdateInstallState,
    isCheckingUpdates: Boolean,
    onNavigateToTab: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    when (currentTab) {
        AppDestination.TV_GUIDE -> {
            TvGuideScreen(
                channels = filteredChannels,
                totalChannelCount = totalChannelCount,
                groupCounts = groupCounts,
                playlists = playlists,
                epgByTvgId = epgByTvgId,
                settings = settings,
                selectedFilter = selectedGroupFilter,
                searchQuery = tvSearchQuery,
                onSelectFilter = viewModel::selectGroupFilter,
                onSearchChange = viewModel::updateTvSearchQuery,
                onPlayLive = { ch, title -> viewModel.playLiveChannel(ch, title) },
                onPlayCatchup = { ch, prog -> viewModel.playCatchupProgram(ch, prog) },
                onToggleFavorite = viewModel::toggleChannelFavorite,
                onAddToMultiview = { ch ->
                    viewModel.addToMultiview(ch)
                    onNavigateToTab(AppDestination.MULTIVIEW)
                },
                onNavigateToPlaylists = { onNavigateToTab(AppDestination.PLAYLISTS) },
                modifier = modifier
            )
        }

        AppDestination.SPORTS_HUB -> {
            SportsHubScreen(
                uiState = sportsUiState,
                daySlots = viewModel.daySlots,
                sportsChannels = sportsChannels,
                epgPrograms = epgPrograms,
                followedItems = followedSports,
                settings = settings,
                onSelectDay = viewModel::selectSportsDay,
                onSelectCategory = viewModel::selectSportsCategory,
                onSelectLeague = viewModel::selectSportsLeague,
                onToggleOnlyMatched = viewModel::toggleOnlyMatchedChannels,
                onToggleOnlyLive = viewModel::toggleOnlyLiveNow,
                onToggleHideScores = viewModel::toggleHideScores,
                onSearchChange = viewModel::updateSportsSearch,
                onRefresh = viewModel::refreshSports,
                onToggleFollowLeague = viewModel::toggleFollowLeague,
                onToggleFollowTeam = viewModel::toggleFollowTeam,
                onOpenMatchCentre = viewModel::openMatchCentre,
                onWatchChannel = { ch, title, ev -> viewModel.playLiveChannel(ch, title, ev) },
                onAddToMultiview = { ch ->
                    viewModel.addToMultiview(ch)
                    onNavigateToTab(AppDestination.MULTIVIEW)
                },
                onScheduleRecording = viewModel::scheduleMatchRecording,
                modifier = modifier
            )
        }

        AppDestination.TRAKT -> {
            TraktHubScreen(
                uiState = traktUiState,
                session = traktSession,
                onSelectTab = viewModel.trakt::selectTab,
                onSelectMediaFilter = viewModel.trakt::setMediaTypeFilter,
                onStartDeviceAuth = viewModel.trakt::startDeviceAuth,
                onCancelDeviceAuth = viewModel.trakt::cancelDeviceAuth,
                onDisconnect = viewModel.trakt::disconnect,
                onSyncNow = viewModel.trakt::syncAllUserData,
                onToggleAutoScrobble = viewModel.trakt::setAutoScrobble,
                onSearchChange = viewModel.trakt::updateSearchQuery,
                onMarkUpNextWatched = viewModel.trakt::markUpNextEpisodeWatched,
                onMarkItemWatched = viewModel.trakt::markItemWatched,
                onToggleWatchlist = viewModel.trakt::toggleWatchlist,
                onRemoveHistory = viewModel.trakt::removeFromHistory,
                onFindInChannels = { title ->
                    viewModel.selectGroupFilter(ChannelGroupFilter(ChannelGroupFilterType.ALL, "All Channels"))
                    viewModel.updateTvSearchQuery(title)
                    onNavigateToTab(AppDestination.TV_GUIDE)
                },
                modifier = modifier
            )
        }

        AppDestination.MULTIVIEW -> {
            MultiviewScreen(
                slots = multiviewSlots,
                activeAudioIndex = activeMultiviewAudioIndex,
                allChannels = quickChannels,
                httpClient = viewModel.repository.httpClient,
                userAgent = settings.customUserAgent,
                onSelectAudioIndex = viewModel::setMultiviewAudioFocus,
                onAddChannel = viewModel::addToMultiview,
                onRemoveChannel = viewModel::removeFromMultiview,
                onClearAll = viewModel::clearMultiview,
                onExpandChannel = { ch -> viewModel.playLiveChannel(ch) },
                modifier = modifier
            )
        }

        AppDestination.PLAYLISTS -> {
            PlaylistManagerScreen(
                playlists = playlists,
                isBusy = isPlaylistBusy,
                onAddM3u = viewModel::addM3uPlaylist,
                onAddXtream = viewModel::addXtreamPlaylist,
                onAddStalker = viewModel::addStalkerPortal,
                onSyncEpgUrl = viewModel::syncManualEpgUrl,
                onLoadOpenDemo = viewModel::loadOpenDemoStreams,
                onRefreshPlaylist = viewModel::refreshPlaylist,
                onDeletePlaylist = viewModel::deletePlaylist,
                modifier = modifier
            )
        }

        AppDestination.SETTINGS -> {
            SettingsScreen(
                settings = settings,
                recordings = recordings,
                followedSports = followedSports,
                onSelectAccent = viewModel::setAccentPreset,
                onSelectEpgDensity = viewModel::setEpgDensity,
                onToggleShowLogos = viewModel::setShowChannelLogos,
                onToggleShowNumbers = viewModel::setShowChannelNumbers,
                onToggleShowCatchup = viewModel::setShowCatchupBadge,
                onChangeEpgOffset = viewModel::setEpgTimeOffset,
                onToggleHideScores = viewModel::toggleHideScores,
                onToggleSportsPopups = viewModel::setSportsModePopups,
                onSelectAspectRatio = viewModel::setAspectRatio,
                onChangeExtraBuffer = viewModel::setExtraBufferMinutes,
                onDeleteRecording = viewModel::deleteRecording,
                onOpenPlaylists = { onNavigateToTab(AppDestination.PLAYLISTS) },
                updateInfo = updateInfo,
                updateInstallState = updateInstallState,
                isCheckingUpdates = isCheckingUpdates,
                onCheckForUpdates = { viewModel.checkForAppUpdates(userInitiated = true) },
                onDownloadAndInstallUpdate = { viewModel.downloadAndInstallUpdate() },
                onRetryInstallDownloadedApk = viewModel::retryInstallDownloadedApk,
                onSaveDownloaderCode = viewModel::setDownloaderCode,
                modifier = modifier
            )
        }
    }
}
