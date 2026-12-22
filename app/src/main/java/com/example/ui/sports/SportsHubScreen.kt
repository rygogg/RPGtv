package com.example.ui.sports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.sports.CompetitorInfo
import com.example.data.sports.EventPhase
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.SportCategory
import com.example.data.sports.SportEvent
import com.example.data.sports.SportsCatalog
import com.example.ui.DaySlot
import com.example.ui.SportsUiState
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvRemoteFocusable
import com.example.ui.tvguide.ChannelLogoBadge
import com.example.ui.tvguide.QualityPill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SportsHubScreen(
    uiState: SportsUiState,
    daySlots: List<DaySlot>,
    sportsChannels: List<ChannelEntity>,
    epgPrograms: List<EpgProgramEntity>,
    followedItems: List<FollowedSportsItemEntity>,
    settings: AppSettings,
    onSelectDay: (Int) -> Unit,
    onSelectCategory: (SportCategory) -> Unit,
    onSelectLeague: (String?) -> Unit,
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
    onScheduleRecording: (SportEvent, Boolean, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }
    val followedIds = remember(followedItems) { followedItems.map { it.id }.toSet() }
    val leaguesInCategory = remember(uiState.selectedCategory) {
        SportsCatalog.leaguesForCategory(uiState.selectedCategory)
    }
    val liveCount = remember(uiState.events) { uiState.events.count { it.phase == EventPhase.LIVE } }
    val matchedCount = remember(uiState.events) { uiState.events.count { it.matchedStreams.isNotEmpty() } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("sports_hub_screen"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Atmospheric Broadcast Stadium Hero Banner
        item {
            SportsHeroBanner(
                liveCount = liveCount,
                matchedCount = matchedCount,
                hideScores = settings.hideScores,
                showSearch = showSearch,
                onToggleSearch = { showSearch = !showSearch },
                onToggleHideScores = onToggleHideScores,
                onRefresh = onRefresh
            )
        }

        // Optional Search Input
        if (showSearch) {
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search teams, leagues, USA, networks (ESPN, CBS, FOX)...") },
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
                        .padding(horizontal = 16.dp)
                        .testTag("sports_search_input")
                )
            }
        }

        // 2. 8-Day Timeline Selector (Yesterday .. +6 Days — IPTV Deck spec!)
        item {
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
                            .width(64.dp)
                            .height(54.dp)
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
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = slot.dayNumber,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Sport Category Bar (NFL/CFB, NBA/NCAAM/NCAAW/WNBA, MLB/Softball, Soccer & MLS, College Soccer, World Cup & USA, College Volleyball, More)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("sports_category_bar")
            ) {
                items(SportCategory.entries, key = { it.id }) { cat ->
                    val isSelected = uiState.selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else BroadcastSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = isSelected,
                                onClick = { onSelectCategory(cat) }
                            )
                            .testTag("sport_cat_${cat.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            if (cat == SportCategory.FOLLOWING) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else TrophyAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 4. League Sub-Selector + Follow League Toggle
        if (uiState.selectedCategory != SportCategory.FOLLOWING && leaguesInCategory.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("sports_league_bar")
                ) {
                    item(key = "all_in_cat") {
                        FilterChip(
                            selected = uiState.selectedLeagueId == null,
                            onClick = { onSelectLeague(null) },
                            label = { Text("All ${uiState.selectedCategory.label}") }
                        )
                    }
                    items(leaguesInCategory, key = { it.id }) { league ->
                        val isSelected = uiState.selectedLeagueId == league.id
                        val isFollowed = followedIds.contains("league:${league.id}")
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectLeague(if (isSelected) null else league.id) },
                            label = { Text(league.name) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { onToggleFollowLeague(league) },
                                    modifier = Modifier.testTag("follow_league_${league.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = stringResource(R.string.cd_follow_toggle),
                                        tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            modifier = Modifier.testTag("league_chip_${league.id}")
                        )
                    }
                }
            }
        }

        // 5. Smart Filter Bar (Live Now, Matched to My Playlists, Spoiler Shield status)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = uiState.onlyLiveNow,
                    onClick = onToggleOnlyLive,
                    label = { Text("Live ($liveCount)") },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(LiveCrimson)
                        )
                    },
                    modifier = Modifier.testTag("filter_live_only")
                )
                FilterChip(
                    selected = uiState.onlyMatchedChannels,
                    onClick = onToggleOnlyMatched,
                    label = { Text("In My Playlists ($matchedCount)") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.LiveTv,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("filter_matched_only")
                )
            }
        }

        // 6. Dedicated Sports Channels Hub Strip ("Sports Networks Now" — IPTV Deck feature)
        if (sportsChannels.isNotEmpty()) {
            item {
                SportsChannelsStrip(
                    sportsChannels = sportsChannels,
                    epgPrograms = epgPrograms,
                    onWatchChannel = { ch, title -> onWatchChannel(ch, title, null) },
                    onAddToMultiview = onAddToMultiview
                )
            }
        }

        // 7. Loading / Error / Empty / Match Cards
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
                            text = "Fetching live scores & matching playlist channels...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (uiState.errorMessage != null && uiState.events.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onRefresh) {
                            Text("Retry Live Schedule")
                        }
                    }
                }
            }
        } else if (uiState.events.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsScore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "No scheduled matches for this filter & day",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Try switching dates across the 8-day timeline or selecting another league.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.events, key = { "${it.leagueId}_${it.id}" }) { event ->
                SportsEventCard(
                    event = event,
                    hideScores = settings.hideScores,
                    isAwayFollowed = followedIds.contains("team:${event.leagueId}:${event.away.id}"),
                    isHomeFollowed = followedIds.contains("team:${event.leagueId}:${event.home.id}"),
                    onOpenMatchCentre = { onOpenMatchCentre(event) },
                    onToggleFollowTeam = { comp ->
                        onToggleFollowTeam(event.leagueId, comp.id, comp.name, comp.shortName, comp.logoUrl)
                    },
                    onWatchChannel = { ch -> onWatchChannel(ch, event.shortName, event) },
                    onAddToMultiview = onAddToMultiview,
                    onScheduleRecording = { onScheduleRecording(event, false, "") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun SportsHeroBanner(
    liveCount: Int,
    matchedCount: Int,
    hideScores: Boolean,
    showSearch: Boolean,
    onToggleSearch: () -> Unit,
    onToggleHideScores: () -> Unit,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_sports_hero_banner_1797832506372),
            contentDescription = "Broadcast Stadium Backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BroadcastObsidian.copy(alpha = 0.45f),
                            BroadcastObsidian.copy(alpha = 0.72f),
                            BroadcastObsidian
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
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
                        shape = RoundedCornerShape(8.dp),
                        color = if (liveCount > 0) LiveCrimson else StadiumEmerald
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = if (liveCount > 0) "$liveCount LIVE NOW" else "SPORTS HUB",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BroadcastSurface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "$matchedCount matched to playlists",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleHideScores,
                        modifier = Modifier.testTag("hide_scores_toggle")
                    ) {
                        Icon(
                            imageVector = if (hideScores) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = stringResource(R.string.cd_hide_scores),
                            tint = if (hideScores) TrophyAmber else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier.testTag("sports_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("sports_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "LIVE SPORTS HUB",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hideScores) {
                        "Spoiler Protection ON • Scores hidden until revealed"
                    } else {
                        "Auto-matched to your playlists • Direct tuning & Multiview"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hideScores) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SportsChannelsStrip(
    sportsChannels: List<ChannelEntity>,
    epgPrograms: List<EpgProgramEntity>,
    onWatchChannel: (ChannelEntity, String) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit
) {
    val nowMs = remember { System.currentTimeMillis() }
    val epgMap = remember(epgPrograms) { epgPrograms.groupBy { it.tvgId.lowercase(Locale.US) } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SPORTS CHANNELS IN YOUR PLAYLISTS (${sportsChannels.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "NOW & NEXT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("sports_channels_strip")
        ) {
            items(sportsChannels.take(16), key = { it.id }) { ch ->
                val currentProg = epgMap[ch.tvgId.lowercase(Locale.US)]?.firstOrNull {
                    it.startTimeMs <= nowMs && it.endTimeMs >= nowMs
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .width(224.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .tvRemoteFocusable(
                                    shape = RoundedCornerShape(8.dp),
                                    onClick = { onWatchChannel(ch, currentProg?.title ?: ch.name) }
                                )
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChannelLogoBadge(channel = ch, modifier = Modifier.size(34.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    QualityPill(tag = ch.qualityTag)
                                }
                                Text(
                                    text = currentProg?.title ?: ch.groupTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onAddToMultiview(ch) }) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = stringResource(R.string.cd_add_multiview),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SportsEventCard(
    event: SportEvent,
    hideScores: Boolean,
    isAwayFollowed: Boolean,
    isHomeFollowed: Boolean,
    onOpenMatchCentre: () -> Unit,
    onToggleFollowTeam: (CompetitorInfo) -> Unit,
    onWatchChannel: (ChannelEntity) -> Unit,
    onAddToMultiview: (ChannelEntity) -> Unit,
    onScheduleRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    var revealedOverride by remember(event.id, hideScores) { mutableStateOf(false) }
    val showActualScores = !hideScores || revealedOverride
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.US) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BroadcastSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (event.phase == EventPhase.LIVE) 1.5.dp else 1.dp,
                color = when {
                    event.phase == EventPhase.LIVE -> LiveCrimson.copy(alpha = 0.65f)
                    event.isFollowed -> TrophyAmber.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("sport_event_card_${event.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Top Bar: League + USA badge + Live/Time Status + Match Centre
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BroadcastSurfaceElevated
                    ) {
                        Text(
                            text = event.leagueShortName.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (event.isUsaNationalMatch) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = LiveCrimson.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "USA",
                                style = MaterialTheme.typography.labelSmall,
                                color = LiveCrimson,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (event.isFollowed) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Followed",
                            tint = TrophyAmber,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Status badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (event.phase) {
                        EventPhase.LIVE -> {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = LiveCrimson.copy(alpha = 0.22f)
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
                                            .background(LiveCrimson)
                                    )
                                    Text(
                                        text = event.statusDetail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LiveCrimson
                                    )
                                }
                            }
                        }
                        EventPhase.UPCOMING -> {
                            Text(
                                text = timeFmt.format(Date(event.startTimeMs)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        EventPhase.FINAL -> {
                            Text(
                                text = event.statusDetail.ifBlank { "FINAL" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Away & Home Team Score Rows
            CompetitorScoreRow(
                competitor = event.away,
                phase = event.phase,
                showScore = showActualScores,
                isFollowed = isAwayFollowed,
                onToggleFollow = { onToggleFollowTeam(event.away) },
                onRevealScore = { revealedOverride = true }
            )
            CompetitorScoreRow(
                competitor = event.home,
                phase = event.phase,
                showScore = showActualScores,
                isFollowed = isHomeFollowed,
                onToggleFollow = { onToggleFollowTeam(event.home) },
                onRevealScore = { revealedOverride = true }
            )

            // Official Broadcast Networks Row
            if (event.broadcasts.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "TV:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = event.broadcasts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Playlist-Aware Matched Streams ("Which Channel Has It?" — IPTV Deck signature!)
            if (event.matchedStreams.isNotEmpty()) {
                val primaryMatch = event.matchedStreams.first()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StadiumEmerald.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StadiumEmerald.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = primaryMatch.channel.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    QualityPill(tag = primaryMatch.channel.qualityTag)
                                }
                                Text(
                                    text = "${primaryMatch.matchReason} • ${primaryMatch.channel.playlistName}" +
                                        if (event.matchedStreams.size > 1) " (+${event.matchedStreams.size - 1} feeds)" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StadiumEmerald
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onWatchChannel(primaryMatch.channel) },
                                colors = ButtonDefaults.buttonColors(containerColor = StadiumEmerald),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("watch_matched_${event.id}")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Watch")
                            }
                            OutlinedButton(
                                onClick = { onAddToMultiview(primaryMatch.channel) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("multiview_matched_${event.id}")
                            ) {
                                Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Multi")
                            }
                            IconButton(
                                onClick = onOpenMatchCentre,
                                modifier = Modifier.testTag("match_centre_btn_${event.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Analytics,
                                    contentDescription = stringResource(R.string.cd_match_centre),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onScheduleRecording,
                                modifier = Modifier.testTag("record_match_btn_${event.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FiberManualRecord,
                                    contentDescription = stringResource(R.string.cd_record_match),
                                    tint = LiveCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "No matching channel in loaded playlists",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = onOpenMatchCentre,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Match Centre")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompetitorScoreRow(
    competitor: CompetitorInfo,
    phase: EventPhase,
    showScore: Boolean,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
    onRevealScore: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TeamCrestAvatar(logoUrl = competitor.logoUrl, abbr = competitor.abbreviation, modifier = Modifier.size(34.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (competitor.rank != null) {
                    Text(
                        text = "#${competitor.rank}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrophyAmber
                    )
                }
                Text(
                    text = competitor.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (competitor.isWinner) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (competitor.record.isNotBlank()) {
                Text(
                    text = competitor.record,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(onClick = onToggleFollow) {
            Icon(
                imageVector = if (isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = stringResource(R.string.cd_follow_toggle),
                tint = if (isFollowed) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp)
            )
        }

        if (phase != EventPhase.UPCOMING && competitor.score.isNotBlank()) {
            if (showScore) {
                Text(
                    text = competitor.score,
                    style = MaterialTheme.typography.displayMedium,
                    color = if (competitor.isWinner || phase == EventPhase.LIVE) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BroadcastSurfaceElevated,
                    modifier = Modifier.tvRemoteFocusable(
                        shape = RoundedCornerShape(8.dp),
                        onClick = onRevealScore
                    )
                ) {
                    Text(
                        text = "••",
                        style = MaterialTheme.typography.titleMedium,
                        color = TrophyAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TeamCrestAvatar(logoUrl: String, abbr: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = BroadcastSurfaceElevated
    ) {
        if (logoUrl.startsWith("http", ignoreCase = true)) {
            AsyncImage(
                model = logoUrl,
                contentDescription = stringResource(R.string.cd_team_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = abbr.take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
