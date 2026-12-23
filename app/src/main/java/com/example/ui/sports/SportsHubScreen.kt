package com.example.ui.sports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.EventCardStyle
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.local.SportsLayoutMode
import com.example.data.sports.CollegeConference
import com.example.data.sports.CollegeTeamInfo
import com.example.data.sports.EventPhase
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.SportCategory
import com.example.data.sports.SportEvent
import com.example.data.sports.SportsCatalog
import com.example.data.sports.SportsHubTab
import com.example.ui.DaySlot
import com.example.ui.SportsUiState
import com.example.ui.settings.ArrangeSportsSheetContent
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import com.example.ui.tvguide.QualityPill
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportsHubScreen(
    uiState: SportsUiState,
    daySlots: List<DaySlot>,
    sportsChannels: List<ChannelEntity>,
    epgByTvgId: Map<String, List<EpgProgramEntity>>,
    followedItems: List<FollowedSportsItemEntity>,
    recordings: List<ScheduledRecordingEntity>,
    settings: AppSettings,
    onSelectTab: (SportsHubTab) -> Unit,
    onSelectDay: (Int) -> Unit,
    onSelectCategory: (SportCategory) -> Unit,
    onSelectLeague: (String?) -> Unit,
    onSelectStandingsLeague: (String) -> Unit,
    onOpenLeagueStandings: (String) -> Unit,
    onOpenCollegeConferences: (String) -> Unit,
    onSelectCollegeLeague: (String) -> Unit,
    onOpenCollegeConference: (CollegeConference) -> Unit,
    onCloseCollegeConference: () -> Unit,
    onOpenCollegeTeamSchedule: (CollegeTeamInfo) -> Unit,
    onCloseCollegeTeamSchedule: () -> Unit,
    onToggleFollowConference: (leagueId: String, conference: CollegeConference) -> Unit,
    onOpenFollowedConference: (FollowedSportsItemEntity) -> Unit,
    onToggleOnlyMatched: () -> Unit,
    onToggleOnlyLive: () -> Unit,
    onToggleHideScores: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onUpdateForYouRows: (String) -> Unit,
    onHideLeague: (leagueId: String, leagueName: String) -> Unit,
    onOpenSportsSettings: () -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleFollowLeague: (LeagueDefinition) -> Unit,
    onToggleFollowTeam: (leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onWatchChannel: (ChannelEntity, String, SportEvent?) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onLaunchLiveGamesMultiview: (List<ChannelEntity>) -> Unit,
    onDeleteRecording: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }
    var showArrangeSheet by remember { mutableStateOf(false) }
    var channelPickerEvent by remember { mutableStateOf<SportEvent?>(null) }
    var revealedScoreIds by remember(settings.hideScores) { mutableStateOf(emptySet<String>()) }

    val followedIds = remember(followedItems) { followedItems.map { it.id }.toSet() }
    val allEvents = uiState.allEnrichedEvents.ifEmpty { uiState.events }
    val liveEvents = remember(allEvents) { allEvents.filter { it.phase == EventPhase.LIVE } }
    val followedEvents = remember(allEvents) { allEvents.filter { it.isFollowed } }
    val matchedCount = remember(uiState.events) { uiState.events.count { it.matchedStreams.isNotEmpty() } }

    // IPTV Deck "Ask which channel to play" behavior
    val handleWatchEvent: (SportEvent) -> Unit = { event ->
        if (event.matchedStreams.size > 1 && settings.askWhichChannelToPlay) {
            channelPickerEvent = event
        } else {
            event.matchedStreams.firstOrNull()?.channel?.let { ch ->
                onWatchChannel(ch, event.shortName, event)
            } ?: onOpenMatchCentre(event)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("sports_hub_screen")
    ) {
        val gridColumns = when {
            maxWidth >= 1040.dp -> 3
            maxWidth >= 620.dp -> 2
            else -> 1
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. IPTV Deck Pinned Live Score Ticker
            LiveScoreTickerBar(
                events = allEvents,
                hideScores = settings.hideScores,
                hideEventClock = settings.hideEventClock,
                homeTeamOrder = settings.homeTeamOrder,
                revealedScoreIds = revealedScoreIds,
                onSelectEvent = onOpenMatchCentre
            )

            // 2. Broadcast Command Header & IPTV Deck Navigation Tabs (For you, Events, Live Now, College...)
            SportsCommandHeader(
                activeTab = uiState.activeTab,
                liveCount = liveEvents.size,
                matchedCount = matchedCount,
                sportsChannelCount = sportsChannels.size,
                followedCount = followedItems.size,
                hideScores = settings.hideScores,
                layoutMode = settings.sportsLayoutMode,
                showSearch = showSearch,
                onSelectTab = onSelectTab,
                onToggleHideScores = onToggleHideScores,
                onToggleLayoutMode = onToggleLayoutMode,
                onToggleSearch = { showSearch = !showSearch },
                onRefresh = onRefresh,
                onOpenSportsSettings = onOpenSportsSettings
            )

            // Optional Search Bar
            if (showSearch) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search teams, leagues, networks (ESPN, CBS, FOX, PPV)...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = BroadcastSurface,
                        unfocusedContainerColor = BroadcastSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("sports_search_input")
                )
            }

            // 3. Active Tab Content
            when (uiState.activeTab) {
                SportsHubTab.FOR_YOU -> {
                    ForYouTabContent(
                        allEvents = allEvents,
                        isLoading = uiState.isLoading,
                        errorMessage = uiState.errorMessage,
                        settings = settings,
                        revealedScoreIds = revealedScoreIds,
                        gridColumns = gridColumns,
                        onRevealScore = { id -> revealedScoreIds = revealedScoreIds + id },
                        onOpenArrangeSports = { showArrangeSheet = true },
                        onSwitchToEvents = { onSelectTab(SportsHubTab.EVENTS) },
                        onOpenCollegeTab = { onSelectTab(SportsHubTab.COLLEGE) },
                        onOpenMatchCentre = onOpenMatchCentre,
                        onWatchEvent = handleWatchEvent,
                        onWatchChannel = onWatchChannel,
                        onAddToMultiview = onAddToMultiview,
                        onRefresh = onRefresh
                    )
                }

                SportsHubTab.EVENTS -> {
                    EventsTabContent(
                        uiState = uiState,
                        daySlots = daySlots,
                        followedIds = followedIds,
                        settings = settings,
                        revealedScoreIds = revealedScoreIds,
                        gridColumns = gridColumns,
                        onRevealScore = { id -> revealedScoreIds = revealedScoreIds + id },
                        onSelectDay = onSelectDay,
                        onSelectCategory = onSelectCategory,
                        onSelectLeague = onSelectLeague,
                        onToggleOnlyLive = onToggleOnlyLive,
                        onToggleOnlyMatched = onToggleOnlyMatched,
                        onToggleFollowLeague = onToggleFollowLeague,
                        onHideLeague = onHideLeague,
                        onOpenLeagueStandings = onOpenLeagueStandings,
                        onOpenCollegeConferences = onOpenCollegeConferences,
                        onOpenMatchCentre = onOpenMatchCentre,
                        onWatchEvent = handleWatchEvent,
                        onWatchChannel = onWatchChannel,
                        onAddToMultiview = onAddToMultiview,
                        onRefresh = onRefresh
                    )
                }

                SportsHubTab.LIVE -> {
                    LiveWarRoomTabContent(
                        liveEvents = liveEvents,
                        settings = settings,
                        revealedScoreIds = revealedScoreIds,
                        gridColumns = gridColumns,
                        onRevealScore = { id -> revealedScoreIds = revealedScoreIds + id },
                        onOpenMatchCentre = onOpenMatchCentre,
                        onWatchEvent = handleWatchEvent,
                        onWatchChannel = onWatchChannel,
                        onAddToMultiview = onAddToMultiview,
                        onLaunchLiveGamesMultiview = onLaunchLiveGamesMultiview,
                        onSwitchToEvents = { onSelectTab(SportsHubTab.EVENTS) }
                    )
                }

                SportsHubTab.COLLEGE -> {
                    CollegeSportsTabContent(
                        uiState = uiState,
                        followedIds = followedIds,
                        hideScores = settings.hideScores,
                        gridColumns = gridColumns,
                        onSelectCollegeLeague = onSelectCollegeLeague,
                        onOpenConference = onOpenCollegeConference,
                        onCloseConference = onCloseCollegeConference,
                        onOpenTeamSchedule = onOpenCollegeTeamSchedule,
                        onCloseTeamSchedule = onCloseCollegeTeamSchedule,
                        onToggleFollowConference = onToggleFollowConference,
                        onToggleFollowTeam = onToggleFollowTeam,
                        onOpenLeagueStandings = onOpenLeagueStandings,
                        onOpenMatchCentre = onOpenMatchCentre,
                        onRefresh = onRefresh
                    )
                }

                SportsHubTab.CHANNELS -> {
                    SportsChannelsTabContent(
                        sportsChannels = sportsChannels,
                        epgByTvgId = epgByTvgId,
                        searchQuery = uiState.searchQuery,
                        gridColumns = gridColumns,
                        onWatchChannel = { ch, title -> onWatchChannel(ch, title, null) },
                        onAddToMultiview = onAddToMultiview
                    )
                }

                SportsHubTab.STANDINGS -> {
                    SportsStandingsTabContent(
                        selectedLeagueId = uiState.selectedStandingsLeagueId,
                        standings = uiState.activeStandings,
                        isLoading = uiState.isLoadingStandings,
                        followedIds = followedIds,
                        onSelectLeague = onSelectStandingsLeague,
                        onToggleFollowTeam = onToggleFollowTeam
                    )
                }

                SportsHubTab.FOLLOWING -> {
                    SportsFollowingTabContent(
                        followedItems = followedItems,
                        followedEvents = followedEvents,
                        recordings = recordings,
                        hideScores = settings.hideScores,
                        gridColumns = gridColumns,
                        onOpenMatchCentre = onOpenMatchCentre,
                        onToggleFollowLeague = onToggleFollowLeague,
                        onToggleFollowTeam = onToggleFollowTeam,
                        onOpenFollowedConference = onOpenFollowedConference,
                        onDeleteRecording = onDeleteRecording
                    )
                }
            }
        }
    }

    // IPTV Deck "Arrange Sports" Sheet right on the Sports tab
    if (showArrangeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showArrangeSheet = false },
            containerColor = BroadcastNavy
        ) {
            ArrangeSportsSheetContent(
                currentCsv = settings.forYouRowsConfig,
                onUpdateCsv = onUpdateForYouRows,
                onClose = { showArrangeSheet = false }
            )
        }
    }

    // IPTV Deck "Ask which channel to play" Modal Sheet
    channelPickerEvent?.let { ev ->
        ModalBottomSheet(
            onDismissRequest = { channelPickerEvent = null },
            containerColor = BroadcastNavy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Choose a channel",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${ev.shortName} • ${ev.matchedStreams.size} channels available in your playlists",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ev.matchedStreams.forEach { matched ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BroadcastSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, StadiumEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    channelPickerEvent = null
                                    onWatchChannel(matched.channel, ev.shortName, ev)
                                }
                            )
                            .testTag("channel_picker_item_${matched.channel.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = StadiumEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = matched.channel.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${matched.channel.groupTitle} • ${matched.matchReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            QualityPill(tag = matched.channel.qualityTag)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SportsCommandHeader(
    activeTab: SportsHubTab,
    liveCount: Int,
    matchedCount: Int,
    sportsChannelCount: Int,
    followedCount: Int,
    hideScores: Boolean,
    layoutMode: SportsLayoutMode,
    showSearch: Boolean,
    onSelectTab: (SportsHubTab) -> Unit,
    onToggleHideScores: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onToggleSearch: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSportsSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BroadcastNavy.copy(alpha = 0.72f))
            .padding(top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Title & Utility Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "SPORTS HUB",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (liveCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = LiveCrimson
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = "$liveCount LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
                if (matchedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StadiumEmerald.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "$matchedCount matched",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StadiumEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onToggleLayoutMode,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("sports_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (layoutMode == SportsLayoutMode.ROWS) Icons.Filled.ViewCarousel else Icons.Filled.ViewAgenda,
                        contentDescription = "Switch layout (${layoutMode.label})",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onToggleHideScores,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("hide_scores_toggle")
                ) {
                    Icon(
                        imageVector = if (hideScores) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(R.string.cd_hide_scores),
                        tint = if (hideScores) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("sports_search_toggle")
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("sports_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenSportsSettings,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("sports_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Sports Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // IPTV Deck Navigation Tab Bar (For you, Events, Live Now, College, Sports TV, Tables, Following)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.testTag("sports_hub_tabs")
        ) {
            items(SportsHubTab.entries, key = { it.id }) { tab ->
                val selected = activeTab == tab
                val badge = when (tab) {
                    SportsHubTab.LIVE -> if (liveCount > 0) liveCount.toString() else null
                    SportsHubTab.CHANNELS -> if (sportsChannelCount > 0) sportsChannelCount.toString() else null
                    SportsHubTab.FOLLOWING -> if (followedCount > 0) followedCount.toString() else null
                    else -> null
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else BroadcastSurface,
                    modifier = Modifier
                        .height(48.dp)
                        .tvRemoteFocusable(
                            shape = RoundedCornerShape(10.dp),
                            selected = selected,
                            onClick = { onSelectTab(tab) }
                        )
                        .testTag("sports_tab_${tab.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (tab == SportsHubTab.LIVE) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.onPrimary else LiveCrimson)
                            )
                        } else if (tab == SportsHubTab.COLLEGE) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        } else if (tab == SportsHubTab.FOLLOWING) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else TrophyAmber,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        if (badge != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                } else if (tab == SportsHubTab.LIVE) {
                                    LiveCrimson.copy(alpha = 0.22f)
                                } else {
                                    BroadcastSurfaceElevated
                                }
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else if (tab == SportsHubTab.LIVE) {
                                        LiveCrimson
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * IPTV Deck "For you" personalized home tab:
 * - Pinned live followed spotlight hero
 * - User-arranged rows (Live now, You follow, Starting soon, On your channels, College spotlight, Last results)
 * - Direct "Arrange Sports" button right on the Sports tab!
 */
@Composable
private fun ForYouTabContent(
    allEvents: List<SportEvent>,
    isLoading: Boolean,
    errorMessage: String?,
    settings: AppSettings,
    revealedScoreIds: Set<String>,
    gridColumns: Int,
    onRevealScore: (String) -> Unit,
    onOpenArrangeSports: () -> Unit,
    onSwitchToEvents: () -> Unit,
    onOpenCollegeTab: () -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onWatchEvent: (SportEvent) -> Unit,
    onWatchChannel: (ChannelEntity, String, SportEvent?) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onRefresh: () -> Unit
) {
    val nowMs = System.currentTimeMillis()
    val leadSpotlight = remember(allEvents) {
        allEvents.firstOrNull { it.isFollowed && it.phase == EventPhase.LIVE }
            ?: allEvents.firstOrNull { it.phase == EventPhase.LIVE && it.matchedStreams.isNotEmpty() }
            ?: allEvents.firstOrNull { it.phase == EventPhase.LIVE }
            ?: allEvents.firstOrNull { it.isFollowed }
            ?: allEvents.firstOrNull { it.matchedStreams.isNotEmpty() }
            ?: allEvents.firstOrNull()
    }

    val rowSections = remember(allEvents, settings.forYouVisibleRowIds) {
        val liveNow = allEvents.filter { it.phase == EventPhase.LIVE }
        val youFollow = allEvents.filter { it.isFollowed }
        val startingSoon = allEvents.filter {
            it.phase == EventPhase.UPCOMING && (it.startTimeMs - nowMs) in (-30 * 60_000L)..(8 * 3_600_000L)
        }.sortedBy { it.startTimeMs }
        val onYourChannels = allEvents.filter { it.matchedStreams.isNotEmpty() }
        val collegeEvents = allEvents.filter { SportsCatalog.findById(it.leagueId)?.isCollege == true }
        val lastResults = allEvents.filter { it.phase == EventPhase.FINAL }

        settings.forYouVisibleRowIds.mapNotNull { rowId ->
            when (rowId) {
                "live_now" -> if (liveNow.isNotEmpty()) Triple(rowId, "Live now", liveNow) else null
                "following" -> if (youFollow.isNotEmpty()) Triple(rowId, "You follow", youFollow) else null
                "starting_soon" -> if (startingSoon.isNotEmpty()) Triple(rowId, "Starting soon", startingSoon) else null
                "top_matchups" -> if (onYourChannels.isNotEmpty()) Triple(rowId, "On your channels", onYourChannels) else null
                "college" -> if (collegeEvents.isNotEmpty()) Triple(rowId, "College spotlight", collegeEvents) else null
                "last_results" -> if (lastResults.isNotEmpty()) Triple(rowId, "Last results", lastResults) else null
                else -> null
            }
        }
    }

    val cardWidth = if (settings.eventCardStyle == EventCardStyle.BIG) 332.dp else 304.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sports_for_you_tab"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick action bar: Arrange Sports + Browse All Events
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your live lineup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (settings.myChannelsOnly) {
                            "Showing events matched to your channels"
                        } else {
                            "Personalized across your followed teams & enabled sports"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenArrangeSports,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("for_you_arrange_btn")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Arrange Sports")
                    }
                }
            }
        }

        // Featured Live / Followed Spotlight
        if (leadSpotlight != null) {
            item(key = "for_you_hero_${leadSpotlight.id}") {
                SportsSpotlightHeroCard(
                    event = leadSpotlight,
                    hideScores = settings.hideScores,
                    hideEventClock = settings.hideEventClock,
                    teamColoursMode = settings.teamColoursMode,
                    homeTeamOrder = settings.homeTeamOrder,
                    scoreRevealed = leadSpotlight.id in revealedScoreIds,
                    onRevealScore = { onRevealScore(leadSpotlight.id) },
                    onWatchNow = { ch -> onWatchChannel(ch, leadSpotlight.shortName, leadSpotlight) },
                    onWatchEventRequest = onWatchEvent,
                    onAddToMultiview = onAddToMultiview,
                    onOpenMatchCentre = { onOpenMatchCentre(leadSpotlight) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (isLoading && allEvents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Building your Sports lineup...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (errorMessage != null && allEvents.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SportsEmptyCard(title = "Schedule unavailable", subtitle = errorMessage)
                    Button(onClick = onRefresh, modifier = Modifier.height(48.dp)) {
                        Text("Retry")
                    }
                }
            }
        } else if (rowSections.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SportsEmptyCard(
                        title = "Nothing matched for your For you rows right now",
                        subtitle = "Follow teams or competitions, browse Events across the 8-day timeline, or adjust Sports settings."
                    )
                    Button(onClick = onSwitchToEvents, modifier = Modifier.height(48.dp)) {
                        Text("Open Events Schedule")
                    }
                }
            }
        } else {
            rowSections.forEach { (rowId, title, events) ->
                item(key = "foryou_header_$rowId") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (rowId == "live_now") LiveCrimson else MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BroadcastSurfaceElevated
                            ) {
                                Text(
                                    text = "${events.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rowId == "live_now") LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (rowId == "college") {
                            OutlinedButton(
                                onClick = onOpenCollegeTab,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("All Conferences")
                            }
                        }
                    }
                }

                if (settings.sportsLayoutMode == SportsLayoutMode.ROWS) {
                    item(key = "foryou_row_$rowId") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(events.take(20), key = { "${rowId}_${it.id}" }) { ev ->
                                BroadcastMatchCard(
                                    event = ev,
                                    hideScores = settings.hideScores,
                                    hideEventClock = settings.hideEventClock,
                                    teamColoursMode = settings.teamColoursMode,
                                    homeTeamOrder = settings.homeTeamOrder,
                                    cardStyle = settings.eventCardStyle,
                                    scoreRevealed = ev.id in revealedScoreIds,
                                    onRevealScore = { onRevealScore(ev.id) },
                                    onClick = { onOpenMatchCentre(ev) },
                                    modifier = Modifier.width(cardWidth)
                                )
                            }
                        }
                    }
                } else {
                    val rows = events.take(12).chunked(gridColumns.coerceAtLeast(1))
                    items(
                        items = rows,
                        key = { r -> "foryou_grid_${rowId}_" + r.joinToString("_") { it.id } }
                    ) { rowEvents ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowEvents.forEach { ev ->
                                BroadcastMatchCard(
                                    event = ev,
                                    hideScores = settings.hideScores,
                                    hideEventClock = settings.hideEventClock,
                                    teamColoursMode = settings.teamColoursMode,
                                    homeTeamOrder = settings.homeTeamOrder,
                                    cardStyle = settings.eventCardStyle,
                                    scoreRevealed = ev.id in revealedScoreIds,
                                    onRevealScore = { onRevealScore(ev.id) },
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
            }
        }
    }
}

@Composable
private fun EventsTabContent(
    uiState: SportsUiState,
    daySlots: List<DaySlot>,
    followedIds: Set<String>,
    settings: AppSettings,
    revealedScoreIds: Set<String>,
    gridColumns: Int,
    onRevealScore: (String) -> Unit,
    onSelectDay: (Int) -> Unit,
    onSelectCategory: (SportCategory) -> Unit,
    onSelectLeague: (String?) -> Unit,
    onToggleOnlyLive: () -> Unit,
    onToggleOnlyMatched: () -> Unit,
    onToggleFollowLeague: (LeagueDefinition) -> Unit,
    onHideLeague: (leagueId: String, leagueName: String) -> Unit,
    onOpenLeagueStandings: (String) -> Unit,
    onOpenCollegeConferences: (String) -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onWatchEvent: (SportEvent) -> Unit,
    onWatchChannel: (ChannelEntity, String, SportEvent?) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onRefresh: () -> Unit
) {
    val leaguesInCategory = remember(uiState.selectedCategory, settings.hiddenSportsSet, settings.hiddenLeaguesSet) {
        SportsCatalog.leaguesForCategory(uiState.selectedCategory).filterNot { league ->
            SportsCatalog.isLeagueHidden(league.id, settings.hiddenSportsSet, settings.hiddenLeaguesSet) &&
                !followedIds.contains("league:${league.id}")
        }
    }
    val spotlightEvent = remember(uiState.events) {
        uiState.events.firstOrNull { it.phase == EventPhase.LIVE && it.matchedStreams.isNotEmpty() }
            ?: uiState.events.firstOrNull { it.phase == EventPhase.LIVE }
            ?: uiState.events.firstOrNull { it.matchedStreams.isNotEmpty() }
            ?: uiState.events.firstOrNull()
    }
    // IPTV Deck rule: competitions with what is on now come first in Events!
    val groupedByLeague = remember(uiState.events) {
        uiState.events
            .groupBy { it.leagueId }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<SportEvent>>> { entry ->
                    entry.value.any { it.phase == EventPhase.LIVE }
                }.thenByDescending { entry ->
                    entry.value.any { it.isFollowed }
                }.thenByDescending { entry ->
                    entry.value.count { it.phase == EventPhase.LIVE }
                }
            )
    }
    val liveCount = remember(uiState.events) { uiState.events.count { it.phase == EventPhase.LIVE } }
    val matchedCount = remember(uiState.events) { uiState.events.count { it.matchedStreams.isNotEmpty() } }
    val rowCardWidth = if (settings.eventCardStyle == EventCardStyle.BIG) 332.dp else 304.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sports_events_tab"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 8-Day Timeline Selector (Yesterday .. Today .. +6 Days)
        item {
            Spacer(Modifier.height(4.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("sports_day_selector")
            ) {
                items(daySlots, key = { it.dayOffset }) { slot ->
                    val selected = uiState.selectedDayOffset == slot.dayOffset
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                        modifier = Modifier
                            .width(66.dp)
                            .height(52.dp)
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                RoundedCornerShape(12.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(12.dp),
                                selected = selected,
                                onClick = { onSelectDay(slot.dayOffset) }
                            )
                            .testTag("day_slot_${slot.dayOffset}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = slot.shortLabel.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = slot.dayNumber,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 2. Sport Categories Row
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("sports_category_bar")
            ) {
                items(SportCategory.entries, key = { it.id }) { cat ->
                    val selected = uiState.selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = selected,
                                onClick = { onSelectCategory(cat) }
                            )
                            .testTag("sport_cat_${cat.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 3. League Sub-Pills + Quick Live / Playlist Filters
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("sports_league_bar")
            ) {
                item(key = "filter_live") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (uiState.onlyLiveNow) LiveCrimson else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .border(
                                1.dp,
                                if (uiState.onlyLiveNow) LiveCrimson else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = uiState.onlyLiveNow,
                                onClick = onToggleOnlyLive
                            )
                            .testTag("filter_live_only")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (uiState.onlyLiveNow) Color.White else LiveCrimson)
                            )
                            Text(
                                text = "Live ($liveCount)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.onlyLiveNow) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                item(key = "filter_matched") {
                    val activeMatched = uiState.onlyMatchedChannels || settings.myChannelsOnly
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (activeMatched) StadiumEmerald else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .border(
                                1.dp,
                                if (activeMatched) StadiumEmerald else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = activeMatched,
                                onClick = onToggleOnlyMatched
                            )
                            .testTag("filter_matched_only")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LiveTv,
                                contentDescription = null,
                                tint = if (activeMatched) Color.White else StadiumEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "My Channels ($matchedCount)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (activeMatched) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (uiState.selectedCategory != SportCategory.FOLLOWING && leaguesInCategory.isNotEmpty()) {
                    item(key = "league_all") {
                        val selected = uiState.selectedLeagueId == null
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                            modifier = Modifier
                                .height(48.dp)
                                .tvRemoteFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = selected,
                                    onClick = { onSelectLeague(null) }
                                )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "All Leagues",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    items(leaguesInCategory, key = { it.id }) { league ->
                        val selected = uiState.selectedLeagueId == league.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurface,
                            modifier = Modifier
                                .height(48.dp)
                                .tvRemoteFocusable(
                                    shape = RoundedCornerShape(10.dp),
                                    selected = selected,
                                    onClick = { onSelectLeague(if (selected) null else league.id) }
                                )
                                .testTag("league_chip_${league.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = league.shortName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Spotlight Team-Colored Hero Match Card
        if (spotlightEvent != null && uiState.searchQuery.isBlank()) {
            item(key = "spotlight_${spotlightEvent.id}") {
                SportsSpotlightHeroCard(
                    event = spotlightEvent,
                    hideScores = settings.hideScores,
                    hideEventClock = settings.hideEventClock,
                    teamColoursMode = settings.teamColoursMode,
                    homeTeamOrder = settings.homeTeamOrder,
                    scoreRevealed = spotlightEvent.id in revealedScoreIds,
                    onRevealScore = { onRevealScore(spotlightEvent.id) },
                    onWatchNow = { ch -> onWatchChannel(ch, spotlightEvent.shortName, spotlightEvent) },
                    onWatchEventRequest = onWatchEvent,
                    onAddToMultiview = onAddToMultiview,
                    onOpenMatchCentre = { onOpenMatchCentre(spotlightEvent) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 5. Loading / Error / Empty / Competition Rows or Vertical List Grid
        if (uiState.isLoading && uiState.events.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Fetching live scores & matching your playlist channels...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (uiState.errorMessage != null && uiState.events.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SportsEmptyCard(
                        title = "Schedule temporarily unavailable",
                        subtitle = uiState.errorMessage
                    )
                    Button(onClick = onRefresh) {
                        Text("Retry Schedule")
                    }
                }
            }
        } else if (uiState.events.isEmpty()) {
            item {
                SportsEmptyCard(
                    title = "No matches for this filter & day",
                    subtitle = "Try another date on the 8-day timeline, turn off filters, or check Settings → Sports → Sports and leagues.",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            groupedByLeague.forEach { (leagueId, leagueEvents) ->
                val leagueDef = SportsCatalog.findById(leagueId)
                val firstEv = leagueEvents.first()
                val leagueName = leagueDef?.name ?: firstEv.leagueName
                val leagueLive = leagueEvents.count { it.phase == EventPhase.LIVE }
                val isFollowed = followedIds.contains("league:$leagueId")

                item(key = "header_$leagueId") {
                    LeagueSectionHeader(
                        leagueName = leagueName,
                        leagueShortName = leagueDef?.shortName ?: firstEv.leagueShortName,
                        leagueDef = leagueDef,
                        matchCount = leagueEvents.size,
                        liveCount = leagueLive,
                        isFollowed = isFollowed,
                        onToggleFollow = { leagueDef?.let(onToggleFollowLeague) },
                        onOpenStandings = { onOpenLeagueStandings(leagueId) },
                        onOpenConferences = if (leagueDef?.isCollege == true) {
                            { onOpenCollegeConferences(leagueId) }
                        } else {
                            null
                        },
                        onHideLeague = { onHideLeague(leagueId, leagueName) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (settings.sportsLayoutMode == SportsLayoutMode.ROWS) {
                    // IPTV Deck Rows Mode: horizontal scrolling row per competition
                    item(key = "league_row_$leagueId") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.testTag("league_carousel_$leagueId")
                        ) {
                            items(leagueEvents, key = { "row_${leagueId}_${it.id}" }) { ev ->
                                BroadcastMatchCard(
                                    event = ev,
                                    hideScores = settings.hideScores,
                                    hideEventClock = settings.hideEventClock,
                                    teamColoursMode = settings.teamColoursMode,
                                    homeTeamOrder = settings.homeTeamOrder,
                                    cardStyle = settings.eventCardStyle,
                                    scoreRevealed = ev.id in revealedScoreIds,
                                    onRevealScore = { onRevealScore(ev.id) },
                                    onClick = { onOpenMatchCentre(ev) },
                                    modifier = Modifier.width(rowCardWidth)
                                )
                            }
                        }
                    }
                } else {
                    // IPTV Deck List Mode: stacked multi-column grid per competition
                    val rows = leagueEvents.chunked(gridColumns.coerceAtLeast(1))
                    items(
                        items = rows,
                        key = { row -> "row_${leagueId}_" + row.joinToString("_") { it.id } }
                    ) { rowEvents ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowEvents.forEach { ev ->
                                BroadcastMatchCard(
                                    event = ev,
                                    hideScores = settings.hideScores,
                                    hideEventClock = settings.hideEventClock,
                                    teamColoursMode = settings.teamColoursMode,
                                    homeTeamOrder = settings.homeTeamOrder,
                                    cardStyle = settings.eventCardStyle,
                                    scoreRevealed = ev.id in revealedScoreIds,
                                    onRevealScore = { onRevealScore(ev.id) },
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
            }
        }
    }
}

/**
 * IPTV Deck "Live Now" Game-Day War Room Tab with 1-Click Game-Day Multiview Launch.
 */
@Composable
private fun LiveWarRoomTabContent(
    liveEvents: List<SportEvent>,
    settings: AppSettings,
    revealedScoreIds: Set<String>,
    gridColumns: Int,
    onRevealScore: (String) -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onWatchEvent: (SportEvent) -> Unit,
    onWatchChannel: (ChannelEntity, String, SportEvent?) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onLaunchLiveGamesMultiview: (List<ChannelEntity>) -> Unit,
    onSwitchToEvents: () -> Unit
) {
    val liveMatchedChannels = remember(liveEvents) {
        liveEvents.mapNotNull { it.matchedStreams.firstOrNull()?.channel }.distinctBy { it.id }
    }
    val rows = remember(liveEvents, gridColumns) { liveEvents.chunked(gridColumns.coerceAtLeast(1)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sports_live_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (liveMatchedChannels.size >= 2) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StadiumEmerald.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StadiumEmerald.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GAME-DAY MULTIVIEW READY",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = StadiumEmerald
                            )
                            Text(
                                text = "${liveMatchedChannels.size} live games matched to your playlists right now",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = { onLaunchLiveGamesMultiview(liveMatchedChannels.take(4)) },
                            colors = ButtonDefaults.buttonColors(containerColor = StadiumEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Watch ${minOf(liveMatchedChannels.size, 4)} in Multiview")
                        }
                    }
                }
            }
        }

        if (liveEvents.isEmpty()) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SportsEmptyCard(
                        title = "No live games in progress right now",
                        subtitle = "Check Events to see upcoming kickoffs, tip-offs, and countdowns for today."
                    )
                    Button(
                        onClick = onSwitchToEvents,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Browse Today's Events")
                    }
                }
            }
        } else {
            val leadLive = liveEvents.first()
            item {
                SportsSpotlightHeroCard(
                    event = leadLive,
                    hideScores = settings.hideScores,
                    hideEventClock = settings.hideEventClock,
                    teamColoursMode = settings.teamColoursMode,
                    homeTeamOrder = settings.homeTeamOrder,
                    scoreRevealed = leadLive.id in revealedScoreIds,
                    onRevealScore = { onRevealScore(leadLive.id) },
                    onWatchNow = { ch -> onWatchChannel(ch, leadLive.shortName, leadLive) },
                    onWatchEventRequest = onWatchEvent,
                    onAddToMultiview = onAddToMultiview,
                    onOpenMatchCentre = { onOpenMatchCentre(leadLive) }
                )
            }

            items(rows, key = { r -> "live_row_" + r.joinToString("_") { it.id } }) { rowEvents ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowEvents.forEach { ev ->
                        BroadcastMatchCard(
                            event = ev,
                            hideScores = settings.hideScores,
                            hideEventClock = settings.hideEventClock,
                            teamColoursMode = settings.teamColoursMode,
                            homeTeamOrder = settings.homeTeamOrder,
                            cardStyle = settings.eventCardStyle,
                            scoreRevealed = ev.id in revealedScoreIds,
                            onRevealScore = { onRevealScore(ev.id) },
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
    }
}
