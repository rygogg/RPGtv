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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.ScheduledRecordingEntity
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
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvRemoteFocusable
import java.util.Locale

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
    val followedIds = remember(followedItems) { followedItems.map { it.id }.toSet() }
    val allEvents = uiState.allEnrichedEvents.ifEmpty { uiState.events }
    val liveEvents = remember(allEvents) { allEvents.filter { it.phase == EventPhase.LIVE } }
    val followedEvents = remember(allEvents) { allEvents.filter { it.isFollowed } }
    val matchedCount = remember(uiState.events) { uiState.events.count { it.matchedStreams.isNotEmpty() } }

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
                onSelectEvent = onOpenMatchCentre
            )

            // 2. Compact Broadcast Command Header & 5 IPTV Deck Navigation Tabs
            SportsCommandHeader(
                activeTab = uiState.activeTab,
                liveCount = liveEvents.size,
                matchedCount = matchedCount,
                sportsChannelCount = sportsChannels.size,
                followedCount = followedItems.size,
                hideScores = settings.hideScores,
                showSearch = showSearch,
                onSelectTab = onSelectTab,
                onToggleHideScores = onToggleHideScores,
                onToggleSearch = { showSearch = !showSearch },
                onRefresh = onRefresh
            )

            // Optional Search Bar (works across Fixtures, Live, and Sports Channels)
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
                SportsHubTab.FIXTURES -> {
                    FixturesTabContent(
                        uiState = uiState,
                        daySlots = daySlots,
                        followedIds = followedIds,
                        hideScores = settings.hideScores,
                        gridColumns = gridColumns,
                        onSelectDay = onSelectDay,
                        onSelectCategory = onSelectCategory,
                        onSelectLeague = onSelectLeague,
                        onToggleOnlyLive = onToggleOnlyLive,
                        onToggleOnlyMatched = onToggleOnlyMatched,
                        onToggleFollowLeague = onToggleFollowLeague,
                        onOpenLeagueStandings = onOpenLeagueStandings,
                        onOpenCollegeConferences = onOpenCollegeConferences,
                        onOpenMatchCentre = onOpenMatchCentre,
                        onWatchChannel = onWatchChannel,
                        onAddToMultiview = onAddToMultiview,
                        onRefresh = onRefresh
                    )
                }

                SportsHubTab.LIVE -> {
                    LiveWarRoomTabContent(
                        liveEvents = liveEvents,
                        hideScores = settings.hideScores,
                        gridColumns = gridColumns,
                        onOpenMatchCentre = onOpenMatchCentre,
                        onWatchChannel = onWatchChannel,
                        onAddToMultiview = onAddToMultiview,
                        onLaunchLiveGamesMultiview = onLaunchLiveGamesMultiview,
                        onSwitchToFixtures = { onSelectTab(SportsHubTab.FIXTURES) }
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
}

@Composable
private fun SportsCommandHeader(
    activeTab: SportsHubTab,
    liveCount: Int,
    matchedCount: Int,
    sportsChannelCount: Int,
    followedCount: Int,
    hideScores: Boolean,
    showSearch: Boolean,
    onSelectTab: (SportsHubTab) -> Unit,
    onToggleHideScores: () -> Unit,
    onToggleSearch: () -> Unit,
    onRefresh: () -> Unit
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
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onToggleHideScores,
                    modifier = Modifier.testTag("hide_scores_toggle")
                ) {
                    Icon(
                        imageVector = if (hideScores) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(R.string.cd_hide_scores),
                        tint = if (hideScores) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier.testTag("sports_search_toggle")
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = if (showSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("sports_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // IPTV Deck 5-Tab Bar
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

@Composable
private fun FixturesTabContent(
    uiState: SportsUiState,
    daySlots: List<DaySlot>,
    followedIds: Set<String>,
    hideScores: Boolean,
    gridColumns: Int,
    onSelectDay: (Int) -> Unit,
    onSelectCategory: (SportCategory) -> Unit,
    onSelectLeague: (String?) -> Unit,
    onToggleOnlyLive: () -> Unit,
    onToggleOnlyMatched: () -> Unit,
    onToggleFollowLeague: (LeagueDefinition) -> Unit,
    onOpenLeagueStandings: (String) -> Unit,
    onOpenCollegeConferences: (String) -> Unit,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onWatchChannel: (ChannelEntity, String, SportEvent?) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onRefresh: () -> Unit
) {
    val leaguesInCategory = remember(uiState.selectedCategory) {
        SportsCatalog.leaguesForCategory(uiState.selectedCategory)
    }
    val spotlightEvent = remember(uiState.events) {
        uiState.events.firstOrNull { it.phase == EventPhase.LIVE && it.matchedStreams.isNotEmpty() }
            ?: uiState.events.firstOrNull { it.phase == EventPhase.LIVE }
            ?: uiState.events.firstOrNull { it.matchedStreams.isNotEmpty() }
            ?: uiState.events.firstOrNull()
    }
    val groupedByLeague = remember(uiState.events) {
        uiState.events.groupBy { it.leagueId }.entries.toList()
    }
    val liveCount = remember(uiState.events) { uiState.events.count { it.phase == EventPhase.LIVE } }
    val matchedCount = remember(uiState.events) { uiState.events.count { it.matchedStreams.isNotEmpty() } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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

        // 3. League Sub-Pills + Quick Live / Playlist Filters (clean single-focus pills)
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (uiState.onlyMatchedChannels) StadiumEmerald else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .border(
                                1.dp,
                                if (uiState.onlyMatchedChannels) StadiumEmerald else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(10.dp)
                            )
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = uiState.onlyMatchedChannels,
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
                                tint = if (uiState.onlyMatchedChannels) Color.White else StadiumEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "In Playlists ($matchedCount)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.onlyMatchedChannels) Color.White else MaterialTheme.colorScheme.onSurface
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
                    hideScores = hideScores,
                    onWatchNow = { ch -> onWatchChannel(ch, spotlightEvent.shortName, spotlightEvent) },
                    onAddToMultiview = onAddToMultiview,
                    onOpenMatchCentre = { onOpenMatchCentre(spotlightEvent) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 5. Loading / Error / Empty / League-Grouped Multi-Column Broadcast Grid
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
                    subtitle = "Try another date on the 8-day timeline, turn off filters, or switch leagues.",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            groupedByLeague.forEach { (leagueId, leagueEvents) ->
                val leagueDef = SportsCatalog.findById(leagueId)
                val firstEv = leagueEvents.first()
                val leagueLive = leagueEvents.count { it.phase == EventPhase.LIVE }
                val isFollowed = followedIds.contains("league:$leagueId")

                item(key = "header_$leagueId") {
                    LeagueSectionHeader(
                        leagueName = leagueDef?.name ?: firstEv.leagueName,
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
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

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
        }
    }
}

/**
 * IPTV Deck "Live Now" Game-Day War Room Tab with 1-Click Game-Day Multiview Launch.
 */
@Composable
private fun LiveWarRoomTabContent(
    liveEvents: List<SportEvent>,
    hideScores: Boolean,
    gridColumns: Int,
    onOpenMatchCentre: (SportEvent) -> Unit,
    onWatchChannel: (ChannelEntity, String, SportEvent?) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onLaunchLiveGamesMultiview: (List<ChannelEntity>) -> Unit,
    onSwitchToFixtures: () -> Unit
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
                        subtitle = "Check Fixtures to see upcoming kickoffs, tip-offs, and countdowns for today."
                    )
                    Button(
                        onClick = onSwitchToFixtures,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Browse Today's Schedule")
                    }
                }
            }
        } else {
            val leadLive = liveEvents.first()
            item {
                SportsSpotlightHeroCard(
                    event = leadLive,
                    hideScores = hideScores,
                    onWatchNow = { ch -> onWatchChannel(ch, leadLive.shortName, leadLive) },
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
    }
}
