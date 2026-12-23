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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.LocalMovies
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsScore
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.local.EpgSourceEntity
import com.example.data.local.GroupCount
import com.example.data.sports.EventPhase
import com.example.data.trakt.TraktSession
import com.example.data.updater.AppUpdateInfo
import com.example.data.updater.UpdateInstallState
import com.example.ui.multiview.MultiviewScreen
import com.example.ui.player.VideoPlayerOverlay
import com.example.ui.playlists.PlaylistManagerScreen
import com.example.data.local.SportsLayoutMode
import com.example.ui.settings.SettingsCallbacks
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.TiviSettingsSection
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
import com.example.ui.vod.CatalogsHubScreen
import com.example.ui.vod.DiscoverHubScreen
import com.example.ui.vod.MoviesLibraryScreen
import com.example.ui.vod.SeriesLibraryScreen
import com.example.ui.vod.VodDetailOverlay
import com.example.ui.vod.VodFilter

private enum class SidebarGroup(val header: String) {
    STREAMING("STREAMING"),
    LIVE_TV("LIVE TV"),
    LIBRARY("LIBRARY")
}

private enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val group: SidebarGroup,
    val showInCompactBar: Boolean = false,
    val showInSidebar: Boolean = true
) {
    DISCOVER("discover", "Discover", Icons.Filled.Explore, Icons.Outlined.Explore, SidebarGroup.STREAMING, true),
    MOVIES("movies", "Movies", Icons.Filled.LocalMovies, Icons.Outlined.LocalMovies, SidebarGroup.STREAMING, true),
    SERIES("series", "Series", Icons.Filled.Tv, Icons.Outlined.Tv, SidebarGroup.STREAMING, true),
    CATALOGS("catalogs", "Catalogs", Icons.Filled.Apps, Icons.Outlined.Apps, SidebarGroup.STREAMING, false),
    TV_GUIDE("tv_guide", "Live TV", Icons.Filled.LiveTv, Icons.Outlined.LiveTv, SidebarGroup.LIVE_TV, true),
    SPORTS_HUB("sports_hub", "Sports", Icons.Filled.SportsScore, Icons.Outlined.SportsScore, SidebarGroup.LIVE_TV, false),
    MULTIVIEW("multiview", "Multiview", Icons.Filled.GridView, Icons.Outlined.GridView, SidebarGroup.LIVE_TV, false),
    TRAKT("trakt", "Trakt", Icons.Filled.Movie, Icons.Outlined.Movie, SidebarGroup.LIBRARY, false),
    PLAYLISTS("playlists", "Playlists", Icons.Filled.PlaylistPlay, Icons.Outlined.PlaylistPlay, SidebarGroup.LIBRARY, false, showInSidebar = false),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, SidebarGroup.LIBRARY, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TiviDeckApp(viewModel: TiviDeckViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val epgSources by viewModel.epgSources.collectAsStateWithLifecycle()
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

    // VOD & Nuvio Cinema States
    val totalMovieCount by viewModel.vod.totalMovieCount.collectAsStateWithLifecycle()
    val totalSeriesCount by viewModel.vod.totalSeriesCount.collectAsStateWithLifecycle()
    val activeVodDetail by viewModel.vod.activeDetail.collectAsStateWithLifecycle()

    var currentTabName by rememberSaveable { mutableStateOf(AppDestination.DISCOVER.name) }
    val currentTab = remember(currentTabName) {
        runCatching { AppDestination.valueOf(currentTabName) }.getOrDefault(AppDestination.DISCOVER)
    }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var isNavRailFocused by remember { mutableStateOf(false) }
    var showCompactMoreSheet by remember { mutableStateOf(false) }
    var pendingSettingsSection by remember { mutableStateOf<TiviSettingsSection?>(null) }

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
                        val focusDest = if (currentTab.showInSidebar) currentTab else AppDestination.SETTINGS
                        runCatching { navRailRequesters[focusDest]?.requestFocus() }
                    }
                }

                // TiviMate / Nuvio-style TV Back behavior:
                // - From Playlists sub-screen, Back returns to Settings.
                // - Otherwise Back inside a screen returns focus to the sidebar (TV) or Discover (phone).
                BackHandler(
                    enabled = activePlayback == null &&
                        activeVodDetail == null &&
                        sportsUiState.activeMatchCentre == null &&
                        !(currentTab == AppDestination.SPORTS_HUB &&
                            (sportsUiState.activeTeamSchedule != null || sportsUiState.selectedCollegeConference != null)) &&
                        !showSplash &&
                        (
                            currentTab == AppDestination.PLAYLISTS ||
                                (useNavigationRail && settings.tvBackToSidebar && !isNavRailFocused) ||
                                (!useNavigationRail && currentTab != AppDestination.DISCOVER)
                            )
                ) {
                    if (currentTab == AppDestination.PLAYLISTS) {
                        currentTabName = AppDestination.SETTINGS.name
                    } else if (useNavigationRail) {
                        val focusDest = if (currentTab.showInSidebar) currentTab else AppDestination.SETTINGS
                        runCatching { navRailRequesters[focusDest]?.requestFocus() }
                    } else {
                        currentTabName = AppDestination.DISCOVER.name
                    }
                }

                if (useNavigationRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        TvSideNavigationRail(
                            currentTab = currentTab,
                            liveEventsCount = liveEventsCount,
                            multiviewCount = multiviewSlots.size,
                            upNextCount = traktUiState.upNextShows.size,
                            totalMovieCount = totalMovieCount,
                            totalSeriesCount = totalSeriesCount,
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
                                epgSources = epgSources,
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
                                pendingSettingsSection = pendingSettingsSection,
                                onConsumedSettingsSection = { pendingSettingsSection = null },
                                onOpenSettingsSection = { section ->
                                    pendingSettingsSection = section
                                    currentTabName = AppDestination.SETTINGS.name
                                },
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
                                val isMoreActive = !currentTab.showInCompactBar
                                NavigationBarItem(
                                    selected = isMoreActive,
                                    onClick = { showCompactMoreSheet = true },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Menu,
                                            contentDescription = "More sections",
                                            tint = if (isMoreActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = { Text("More", maxLines = 1) },
                                    modifier = Modifier.testTag("nav_item_more")
                                )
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
                            epgSources = epgSources,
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
                            pendingSettingsSection = pendingSettingsSection,
                            onConsumedSettingsSection = { pendingSettingsSection = null },
                            onOpenSettingsSection = { section ->
                                pendingSettingsSection = section
                                currentTabName = AppDestination.SETTINGS.name
                            },
                            onNavigateToTab = { currentTabName = it.name },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }

            // Compact Phone "More" Drawer Sheet for Catalogs, Sports, Multiview, Trakt, Playlists & Settings
            if (showCompactMoreSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showCompactMoreSheet = false },
                    containerColor = BroadcastNavy
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "MORE IN RPGTV",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        AppDestination.entries.filter { !it.showInCompactBar && it.showInSidebar }.forEach { dest ->
                            val selected = currentTab == dest || (currentTab == AppDestination.PLAYLISTS && dest == AppDestination.SETTINGS)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(12.dp),
                                        selected = selected,
                                        onClick = {
                                            currentTabName = dest.name
                                            showCompactMoreSheet = false
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DestinationIconWithBadge(
                                        dest = dest,
                                        selected = selected,
                                        liveEventsCount = liveEventsCount,
                                        multiviewCount = multiviewSlots.size,
                                        upNextCount = traktUiState.upNextShows.size
                                    )
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            if (activePlayback == null && sportsUiState.activeMatchCentre != null) {
                val followedIds = remember(followedSports) { followedSports.map { it.id }.toSet() }
                sportsUiState.activeMatchCentre?.let { detail ->
                    MatchCentreContent(
                        detail = detail,
                        isLoading = sportsUiState.isLoadingMatchCentre,
                        hideScores = settings.hideScores,
                        isOverlayMode = false,
                        followedIds = followedIds,
                        manualChannelResults = sportsUiState.manualChannelSearchResults,
                        isSearchingChannels = sportsUiState.isSearchingManualChannels,
                        onSearchManualChannels = viewModel::searchManualChannelsForMatch,
                        onToggleFollowTeam = viewModel::toggleFollowTeam,
                        onClose = { viewModel.closeMatchCentre() },
                        onWatchChannel = { ch, ev ->
                            viewModel.closeMatchCentre()
                            viewModel.playLiveChannel(ch, ev.shortName, ev)
                        },
                        onAddToMultiview = { ch ->
                            viewModel.addToMultiview(ch)
                            viewModel.closeMatchCentre()
                            currentTabName = AppDestination.MULTIVIEW.name
                        },
                        onScheduleSingleMatch = { ev -> viewModel.scheduleMatchRecording(ev, false) },
                        onScheduleAllTeamMatches = { ev, team -> viewModel.scheduleMatchRecording(ev, true, team) }
                    )
                }
            }

            // Full-screen Nuvio-style Movie / Series / Catalog Detail Overlay
            if (activePlayback == null && activeVodDetail != null) {
                activeVodDetail?.let { detail ->
                    VodDetailOverlay(
                        detail = detail,
                        settings = settings,
                        httpClient = viewModel.repository.httpClient,
                        onClose = viewModel.vod::closeDetail,
                        onPlayMovie = { movie, startOver -> viewModel.playVodMovie(movie, startOver) },
                        onToggleMovieFavorite = viewModel.vod::toggleMovieFavorite,
                        onSelectSeason = viewModel.vod::selectSeriesSeason,
                        onPlayEpisode = { series, ep, startOver -> viewModel.playVodEpisode(series, ep, startOver) },
                        onToggleSeriesFavorite = viewModel.vod::toggleSeriesFavorite,
                        onRefreshSeriesEpisodes = { series -> viewModel.vod.openSeriesDetail(series, forceRefresh = true) },
                        onOpenMatchedMovie = { movie -> viewModel.vod.openMovieDetail(movie) },
                        onOpenMatchedSeries = { series -> viewModel.vod.openSeriesDetail(series) }
                    )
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
                    onClose = { pct, posMs, durMs -> viewModel.closePlayer(pct, posMs, durMs) },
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
                    onFailoverSportsStream = viewModel::failoverSportsStream,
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
 * Nuvio-inspired TV-native left Sidebar organized into Streaming, Live TV, and Library sections
 * with smooth D-pad scrolling, unmistakable focus rings, and instant BACK-to-sidebar navigation.
 */
@Composable
private fun TvSideNavigationRail(
    currentTab: AppDestination,
    liveEventsCount: Int,
    multiviewCount: Int,
    upNextCount: Int,
    totalMovieCount: Int,
    totalSeriesCount: Int,
    requesters: Map<AppDestination, FocusRequester>,
    onRailFocusChanged: (Boolean) -> Unit,
    onSelectTab: (AppDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .width(164.dp)
            .fillMaxHeight()
            .background(BroadcastNavy)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .onFocusChanged { onRailFocusChanged(it.hasFocus) }
            .focusGroup()
            .testTag("main_nav_rail"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "RPGtv",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )

        SidebarGroup.entries.forEachIndexed { groupIdx, group ->
            if (groupIdx > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            Text(
                text = group.header,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )

            AppDestination.entries.filter { it.group == group && it.showInSidebar }.forEach { dest ->
                val selected = currentTab == dest || (currentTab == AppDestination.PLAYLISTS && dest == AppDestination.SETTINGS)
                val requester = requesters[dest] ?: remember { FocusRequester() }
                val trailingCount = when (dest) {
                    AppDestination.MOVIES -> if (totalMovieCount > 0) formatCompactCount(totalMovieCount) else null
                    AppDestination.SERIES -> if (totalSeriesCount > 0) formatCompactCount(totalSeriesCount) else null
                    else -> null
                }

                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .focusRequester(requester)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(11.dp),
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
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (trailingCount != null) {
                            Text(
                                text = trailingCount,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = BroadcastSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "BACK = Sidebar",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

private fun formatCompactCount(n: Int): String = when {
    n >= 1000 -> "${n / 1000}k"
    else -> n.toString()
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
                Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        dest == AppDestination.TRAKT && upNextCount > 0 -> {
            BadgedBox(badge = { Badge { Text(upNextCount.toString()) } }) {
                Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        dest == AppDestination.MULTIVIEW && multiviewCount > 0 -> {
            BadgedBox(badge = { Badge { Text(multiviewCount.toString()) } }) {
                Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        else -> Icon(icon, contentDescription = dest.label, tint = tint, modifier = Modifier.size(20.dp))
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
    epgSources: List<EpgSourceEntity>,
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
    pendingSettingsSection: TiviSettingsSection?,
    onConsumedSettingsSection: () -> Unit,
    onOpenSettingsSection: (TiviSettingsSection) -> Unit,
    onNavigateToTab: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    when (currentTab) {
        AppDestination.DISCOVER -> {
            val totalMovies by viewModel.vod.totalMovieCount.collectAsStateWithLifecycle()
            val totalSeries by viewModel.vod.totalSeriesCount.collectAsStateWithLifecycle()
            val serviceCounts by viewModel.vod.serviceCounts.collectAsStateWithLifecycle()
            val continueMovies by viewModel.vod.continueWatchingMovies.collectAsStateWithLifecycle()
            val continueSeries by viewModel.vod.continueWatchingSeries.collectAsStateWithLifecycle()
            val recentMovies by viewModel.vod.recentMovies.collectAsStateWithLifecycle()
            val topRatedMovies by viewModel.vod.topRatedMovies.collectAsStateWithLifecycle()
            val recentSeries by viewModel.vod.recentSeries.collectAsStateWithLifecycle()
            val movieCategories by viewModel.vod.movieCategories.collectAsStateWithLifecycle()
            val catalogsState by viewModel.vod.catalogsState.collectAsStateWithLifecycle()

            DiscoverHubScreen(
                playlists = playlists,
                totalMovies = totalMovies,
                totalSeries = totalSeries,
                isPlaylistBusy = isPlaylistBusy,
                serviceCounts = serviceCounts,
                continueMovies = continueMovies,
                continueSeries = continueSeries,
                recentMovies = recentMovies,
                topRatedMovies = topRatedMovies,
                recentSeries = recentSeries,
                movieCategories = movieCategories,
                externalShelves = catalogsState.externalShelves,
                onOpenMovie = viewModel.vod::openMovieDetail,
                onPlayMovie = { movie -> viewModel.playVodMovie(movie) },
                onOpenSeries = viewModel.vod::openSeriesDetail,
                onOpenExternalItem = viewModel.vod::openExternalCatalogItem,
                onSelectStreamingService = { serviceId ->
                    viewModel.vod.selectStreamingService(serviceId)
                    onNavigateToTab(AppDestination.CATALOGS)
                },
                onBrowseMovieCategory = { categoryName ->
                    viewModel.vod.selectMovieFilter(VodFilter.Category(categoryName))
                    onNavigateToTab(AppDestination.MOVIES)
                },
                onOpenMoviesTab = { onNavigateToTab(AppDestination.MOVIES) },
                onOpenSeriesTab = { onNavigateToTab(AppDestination.SERIES) },
                onOpenCatalogsTab = { onNavigateToTab(AppDestination.CATALOGS) },
                onSyncAllPlaylists = viewModel::refreshAllPlaylistsForVod,
                onOpenPlaylists = { onNavigateToTab(AppDestination.PLAYLISTS) },
                sharperAppBackground = settings.sharperAppBackground,
                sportsEvents = sportsUiState.allEnrichedEvents.ifEmpty { sportsUiState.events },
                settings = settings,
                onOpenMatchCentre = viewModel::openMatchCentre,
                onWatchSportsChannel = { ch, title, ev -> viewModel.playLiveChannel(ch, title, ev) },
                onAddSportsToMultiview = { ch ->
                    viewModel.addToMultiview(ch)
                    onNavigateToTab(AppDestination.MULTIVIEW)
                },
                onOpenSportsHub = { onNavigateToTab(AppDestination.SPORTS_HUB) },
                modifier = modifier
            )
        }

        AppDestination.MOVIES -> {
            val movies by viewModel.vod.filteredMovies.collectAsStateWithLifecycle()
            val totalMovies by viewModel.vod.totalMovieCount.collectAsStateWithLifecycle()
            val categories by viewModel.vod.movieCategories.collectAsStateWithLifecycle()
            val filter by viewModel.vod.movieFilter.collectAsStateWithLifecycle()
            val sort by viewModel.vod.movieSort.collectAsStateWithLifecycle()
            val search by viewModel.vod.movieSearch.collectAsStateWithLifecycle()

            MoviesLibraryScreen(
                movies = movies,
                totalMovieCount = totalMovies,
                categories = categories,
                playlists = playlists,
                selectedFilter = filter,
                selectedSort = sort,
                searchQuery = search,
                isPlaylistBusy = isPlaylistBusy,
                onSelectFilter = viewModel.vod::selectMovieFilter,
                onSelectSort = viewModel.vod::selectMovieSort,
                onSearchChange = viewModel.vod::updateMovieSearch,
                onOpenMovie = viewModel.vod::openMovieDetail,
                onSyncAllPlaylists = viewModel::refreshAllPlaylistsForVod,
                onOpenPlaylists = { onNavigateToTab(AppDestination.PLAYLISTS) },
                modifier = modifier
            )
        }

        AppDestination.SERIES -> {
            val seriesList by viewModel.vod.filteredSeries.collectAsStateWithLifecycle()
            val totalSeries by viewModel.vod.totalSeriesCount.collectAsStateWithLifecycle()
            val categories by viewModel.vod.seriesCategories.collectAsStateWithLifecycle()
            val filter by viewModel.vod.seriesFilter.collectAsStateWithLifecycle()
            val sort by viewModel.vod.seriesSort.collectAsStateWithLifecycle()
            val search by viewModel.vod.seriesSearch.collectAsStateWithLifecycle()

            SeriesLibraryScreen(
                seriesList = seriesList,
                totalSeriesCount = totalSeries,
                categories = categories,
                playlists = playlists,
                selectedFilter = filter,
                selectedSort = sort,
                searchQuery = search,
                isPlaylistBusy = isPlaylistBusy,
                onSelectFilter = viewModel.vod::selectSeriesFilter,
                onSelectSort = viewModel.vod::selectSeriesSort,
                onSearchChange = viewModel.vod::updateSeriesSearch,
                onOpenSeries = viewModel.vod::openSeriesDetail,
                onSyncAllPlaylists = viewModel::refreshAllPlaylistsForVod,
                onOpenPlaylists = { onNavigateToTab(AppDestination.PLAYLISTS) },
                modifier = modifier
            )
        }

        AppDestination.CATALOGS -> {
            val catalogsState by viewModel.vod.catalogsState.collectAsStateWithLifecycle()
            val serviceCounts by viewModel.vod.serviceCounts.collectAsStateWithLifecycle()
            val selectedServiceMovies by viewModel.vod.selectedServiceMovies.collectAsStateWithLifecycle()
            val selectedServiceSeries by viewModel.vod.selectedServiceSeries.collectAsStateWithLifecycle()
            val movieCategories by viewModel.vod.movieCategories.collectAsStateWithLifecycle()
            val seriesCategories by viewModel.vod.seriesCategories.collectAsStateWithLifecycle()
            val catalogSources by viewModel.vod.catalogSources.collectAsStateWithLifecycle()

            CatalogsHubScreen(
                catalogsState = catalogsState,
                serviceCounts = serviceCounts,
                selectedServiceMovies = selectedServiceMovies,
                selectedServiceSeries = selectedServiceSeries,
                movieCategories = movieCategories,
                seriesCategories = seriesCategories,
                catalogSources = catalogSources,
                onSelectService = viewModel.vod::selectStreamingService,
                onOpenMovie = viewModel.vod::openMovieDetail,
                onOpenSeries = viewModel.vod::openSeriesDetail,
                onOpenExternalItem = viewModel.vod::openExternalCatalogItem,
                onBrowseMovieCategory = { cat ->
                    viewModel.vod.selectMovieFilter(VodFilter.Category(cat))
                    onNavigateToTab(AppDestination.MOVIES)
                },
                onBrowseSeriesCategory = { cat ->
                    viewModel.vod.selectSeriesFilter(VodFilter.Category(cat))
                    onNavigateToTab(AppDestination.SERIES)
                },
                onAddCinemetaPreset = viewModel.vod::addCinemetaCatalogPreset,
                onAddCatalogSource = viewModel.vod::addCatalogSource,
                onRemoveCatalogSource = viewModel.vod::removeCatalogSource,
                onRefreshExternalCatalogs = { viewModel.vod.refreshExternalCatalogs() },
                modifier = modifier
            )
        }

        AppDestination.TV_GUIDE -> {
            val activePlaybackNow by viewModel.activePlayback.collectAsStateWithLifecycle()
            TvGuideScreen(
                channels = filteredChannels,
                totalChannelCount = totalChannelCount,
                groupCounts = groupCounts,
                playlists = playlists,
                epgByTvgId = epgByTvgId,
                settings = settings,
                httpClient = viewModel.repository.httpClient,
                isFullScreenPlayerActive = activePlaybackNow != null,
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
                epgByTvgId = epgByTvgId,
                followedItems = followedSports,
                recordings = recordings,
                settings = settings,
                onSelectTab = viewModel::selectSportsTab,
                onSelectDay = viewModel::selectSportsDay,
                onSelectCategory = viewModel::selectSportsCategory,
                onSelectLeague = viewModel::selectSportsLeague,
                onSelectStandingsLeague = viewModel::selectStandingsLeague,
                onOpenLeagueStandings = viewModel::openLeagueStandings,
                onOpenCollegeConferences = viewModel::openCollegeConferences,
                onSelectCollegeLeague = viewModel::selectCollegeLeague,
                onOpenCollegeConference = viewModel::openCollegeConference,
                onCloseCollegeConference = viewModel::closeCollegeConference,
                onOpenCollegeTeamSchedule = viewModel::openCollegeTeamSchedule,
                onCloseCollegeTeamSchedule = viewModel::closeCollegeTeamSchedule,
                onToggleFollowConference = viewModel::toggleFollowConference,
                onOpenFollowedConference = viewModel::openFollowedConference,
                onToggleOnlyMatched = viewModel::toggleOnlyMatchedChannels,
                onToggleOnlyLive = viewModel::toggleOnlyLiveNow,
                onToggleHideScores = viewModel::toggleHideScores,
                onToggleLayoutMode = {
                    val next = if (settings.sportsLayoutMode == SportsLayoutMode.ROWS) {
                        SportsLayoutMode.LIST.id
                    } else {
                        SportsLayoutMode.ROWS.id
                    }
                    viewModel.updateSettingString("sports_layout_mode", next)
                },
                onUpdateForYouRows = { csv -> viewModel.updateSettingString("for_you_rows_config", csv) },
                onHideLeague = viewModel::hideLeagueFromEvents,
                onOpenSportsSettings = { onOpenSettingsSection(TiviSettingsSection.SPORTS) },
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
                onLaunchLiveGamesMultiview = { channels ->
                    viewModel.launchLiveGamesMultiview(channels)
                    onNavigateToTab(AppDestination.MULTIVIEW)
                },
                onDeleteRecording = viewModel::deleteRecording,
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
                    viewModel.vod.updateMovieSearch(title)
                    onNavigateToTab(AppDestination.MOVIES)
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
                epgSources = epgSources,
                isBusy = isPlaylistBusy,
                onAddM3u = viewModel::addM3uPlaylist,
                onAddXtream = viewModel::addXtreamPlaylist,
                onAddStalker = viewModel::addStalkerPortal,
                onAddEpgSource = viewModel::addAndSyncEpgSource,
                onSyncEpgSource = viewModel::syncEpgSource,
                onToggleEpgSource = viewModel::toggleEpgSourceEnabled,
                onDeleteEpgSource = viewModel::deleteEpgSource,
                onSyncPlaylistEpg = viewModel::syncPlaylistEpg,
                onUpdatePlaylistEpgUrl = viewModel::updatePlaylistEpgUrl,
                onLoadOpenDemo = viewModel::loadOpenDemoStreams,
                onRefreshPlaylist = viewModel::refreshPlaylist,
                onDeletePlaylist = viewModel::deletePlaylist,
                onBack = { onNavigateToTab(AppDestination.SETTINGS) },
                modifier = modifier
            )
        }

        AppDestination.SETTINGS -> {
            val totalMovies by viewModel.vod.totalMovieCount.collectAsStateWithLifecycle()
            val totalSeries by viewModel.vod.totalSeriesCount.collectAsStateWithLifecycle()
            val callbacks = remember(viewModel) {
                SettingsCallbacks(
                    onUpdateBoolean = viewModel::updateSettingBoolean,
                    onUpdateInt = viewModel::updateSettingInt,
                    onUpdateString = viewModel::updateSettingString,
                    onOpenPlaylists = { onNavigateToTab(AppDestination.PLAYLISTS) },
                    onRefreshPlaylist = viewModel::refreshPlaylist,
                    onDeletePlaylist = viewModel::deletePlaylist,
                    onRefreshAllPlaylistsVod = viewModel::refreshAllPlaylistsForVod,
                    onSyncAllEpg = viewModel::syncAllEpg,
                    onAddEpgSource = viewModel::addAndSyncEpgSource,
                    onSyncEpgSource = viewModel::syncEpgSource,
                    onUpdateEpgSource = viewModel::updateEpgSource,
                    onToggleEpgSource = viewModel::toggleEpgSourceEnabled,
                    onDeleteEpgSource = viewModel::deleteEpgSource,
                    onSyncPlaylistEpg = viewModel::syncPlaylistEpg,
                    onUpdatePlaylistEpgUrl = viewModel::updatePlaylistEpgUrl,
                    onClearEpgCache = viewModel::clearEpgCache,
                    onClearWatchHistory = viewModel::clearWatchHistory,
                    onClearAppCache = viewModel::clearAppCache,
                    onBackupSettings = viewModel::backupSettingsData,
                    onRestoreSettings = viewModel::restoreSettingsData,
                    onResetSettings = viewModel::resetAllSettings,
                    onDeleteRecording = viewModel::deleteRecording,
                    onCheckForUpdates = { viewModel.checkForAppUpdates(userInitiated = true) },
                    onDownloadAndInstallUpdate = { viewModel.downloadAndInstallUpdate() },
                    onRetryInstallDownloadedApk = viewModel::retryInstallDownloadedApk
                )
            }
            SettingsScreen(
                settings = settings,
                playlists = playlists,
                epgSources = epgSources,
                groupCounts = groupCounts,
                totalChannels = totalChannelCount,
                totalMovies = totalMovies,
                totalSeries = totalSeries,
                epgProgramCount = epgPrograms.size,
                isPlaylistBusy = isPlaylistBusy,
                recordings = recordings,
                followedSports = followedSports,
                updateInfo = updateInfo,
                updateInstallState = updateInstallState,
                isCheckingUpdates = isCheckingUpdates,
                callbacks = callbacks,
                initialSection = pendingSettingsSection,
                onConsumedInitialSection = onConsumedSettingsSection,
                modifier = modifier
            )
        }
    }
}
