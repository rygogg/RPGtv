package com.example.ui.trakt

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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.trakt.TraktMediaItem
import com.example.data.trakt.TraktMediaType
import com.example.data.trakt.TraktSession
import com.example.data.trakt.TraktUpNextShow
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvRemoteFocusable
import java.util.Locale

/**
 * Full Trakt.tv Shows & Movies Tracker inside RPGtv:
 * - OAuth 2.0 Device Code Activation (ideal for Onn 4K Pro TV & Android phones)
 * - Up Next episode progress with 1-tap Mark Watched
 * - Watchlist, Watched History, and Search & Trending discovery
 * - Real-time Auto-Scrobble toggle & cross-search into user IPTV channels
 */
@Composable
fun TraktHubScreen(
    uiState: TraktUiState,
    session: TraktSession,
    onSelectTab: (TraktTab) -> Unit,
    onSelectMediaFilter: (TraktMediaType?) -> Unit,
    onStartDeviceAuth: () -> Unit,
    onCancelDeviceAuth: () -> Unit,
    onDisconnect: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoScrobble: (Boolean) -> Unit,
    onSearchChange: (String) -> Unit,
    onMarkUpNextWatched: (TraktUpNextShow) -> Unit,
    onMarkItemWatched: (TraktMediaItem) -> Unit,
    onToggleWatchlist: (TraktMediaItem) -> Unit,
    onRemoveHistory: (TraktMediaItem) -> Unit,
    onFindInChannels: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val watchlistIds = remember(uiState.watchlist) {
        uiState.watchlist.map { "${it.type}_${it.ids.trakt}" }.toSet()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("trakt_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Account Card
        item {
            TraktAccountHeader(
                uiState = uiState,
                session = session,
                onStartDeviceAuth = onStartDeviceAuth,
                onCancelDeviceAuth = onCancelDeviceAuth,
                onDisconnect = onDisconnect,
                onSyncNow = onSyncNow,
                onToggleAutoScrobble = onToggleAutoScrobble
            )
        }

        // Sub-Tab Selector (Up Next, Watchlist, History, Search)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trakt_tab_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TraktTab.entries.forEach { tab ->
                    val selected = uiState.selectedTab == tab
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else BroadcastSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvRemoteFocusable(
                                shape = RoundedCornerShape(10.dp),
                                selected = selected,
                                onClick = { onSelectTab(tab) }
                            )
                            .testTag("trakt_tab_${tab.name.lowercase(Locale.US)}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Media Type Filter (All / Shows / Movies) for Watchlist & Search
        if (uiState.selectedTab == TraktTab.WATCHLIST || uiState.selectedTab == TraktTab.DISCOVER) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.mediaTypeFilter == null,
                        onClick = { onSelectMediaFilter(null) },
                        label = { Text("All") }
                    )
                    FilterChip(
                        selected = uiState.mediaTypeFilter == TraktMediaType.SHOW,
                        onClick = { onSelectMediaFilter(TraktMediaType.SHOW) },
                        label = { Text("Shows") },
                        leadingIcon = { Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = uiState.mediaTypeFilter == TraktMediaType.MOVIE,
                        onClick = { onSelectMediaFilter(TraktMediaType.MOVIE) },
                        label = { Text("Movies") },
                        leadingIcon = { Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Search input when on Search tab
        if (uiState.selectedTab == TraktTab.DISCOVER) {
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search Trakt shows and movies...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = BroadcastSurface,
                        unfocusedContainerColor = BroadcastSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trakt_search_input")
                )
            }
        }

        if (uiState.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        when (uiState.selectedTab) {
            TraktTab.UP_NEXT -> {
                if (!session.isConnected) {
                    item {
                        EmptyTraktPrompt("Connect your Trakt account above to see your Up Next episodes and sync show progress.")
                    }
                } else if (uiState.upNextShows.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyTraktPrompt("You're all caught up! Search for a show or watch an episode to build your Up Next queue.")
                    }
                } else {
                    items(uiState.upNextShows, key = { it.show.ids.trakt }) { upNext ->
                        UpNextCard(
                            item = upNext,
                            onMarkEpisodeWatched = { onMarkUpNextWatched(upNext) },
                            onFindInChannels = { onFindInChannels(upNext.show.title) }
                        )
                    }
                }
            }

            TraktTab.WATCHLIST -> {
                val list = uiState.watchlist.filter {
                    uiState.mediaTypeFilter == null || it.type == uiState.mediaTypeFilter
                }
                if (!session.isConnected) {
                    item {
                        EmptyTraktPrompt("Connect your Trakt account above to view and manage your Shows & Movies Watchlist.")
                    }
                } else if (list.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyTraktPrompt("Your Trakt Watchlist is empty. Use the Search tab to bookmark shows and movies.")
                    }
                } else {
                    items(list, key = { "${it.type}_${it.ids.trakt}" }) { item ->
                        TraktMediaCard(
                            item = item,
                            inWatchlist = true,
                            isConnected = true,
                            onMarkWatched = { onMarkItemWatched(item) },
                            onToggleWatchlist = { onToggleWatchlist(item) },
                            onFindInChannels = { onFindInChannels(item.title) }
                        )
                    }
                }
            }

            TraktTab.HISTORY -> {
                if (!session.isConnected) {
                    item {
                        EmptyTraktPrompt("Connect your Trakt account above to view your recently watched shows and movies.")
                    }
                } else if (uiState.history.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyTraktPrompt("No watched history yet. Mark a movie or episode watched or enable Auto-Scrobble.")
                    }
                } else {
                    items(uiState.history, key = { "${it.historyEntryId}_${it.ids.trakt}" }) { item ->
                        TraktHistoryCard(
                            item = item,
                            onRemove = { onRemoveHistory(item) }
                        )
                    }
                }
            }

            TraktTab.DISCOVER -> {
                val itemsToShow = if (uiState.searchQuery.trim().length >= 2) {
                    uiState.searchResults
                } else {
                    uiState.trendingItems
                }.filter { uiState.mediaTypeFilter == null || it.type == uiState.mediaTypeFilter }

                if (!uiState.isApiConfigured) {
                    item {
                        EmptyTraktPrompt(
                            "Add TRAKT_CLIENT_ID and TRAKT_CLIENT_SECRET in the AI Studio Secrets panel to browse Trending titles and search Trakt."
                        )
                    }
                } else if (itemsToShow.isEmpty() && !uiState.isLoading) {
                    item {
                        EmptyTraktPrompt(
                            if (uiState.searchQuery.isNotBlank()) "No Trakt matches found for \"${uiState.searchQuery}\"."
                            else "Loading trending shows and movies..."
                        )
                    }
                } else {
                    item {
                        Text(
                            text = if (uiState.searchQuery.trim().length >= 2) {
                                "SEARCH RESULTS (${itemsToShow.size})"
                            } else {
                                "TRENDING ON TRAKT"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(itemsToShow, key = { "${it.type}_${it.ids.trakt}" }) { item ->
                        TraktMediaCard(
                            item = item,
                            inWatchlist = watchlistIds.contains("${item.type}_${item.ids.trakt}"),
                            isConnected = session.isConnected,
                            onMarkWatched = { onMarkItemWatched(item) },
                            onToggleWatchlist = { onToggleWatchlist(item) },
                            onFindInChannels = { onFindInChannels(item.title) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TraktAccountHeader(
    uiState: TraktUiState,
    session: TraktSession,
    onStartDeviceAuth: () -> Unit,
    onCancelDeviceAuth: () -> Unit,
    onDisconnect: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoScrobble: (Boolean) -> Unit
) {
    val headerBrush = Brush.horizontalGradient(
        colors = listOf(
            LiveCrimson.copy(alpha = 0.22f),
            BroadcastSurface,
            BroadcastSurface
        )
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBrush)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TRAKT SHOWS & MOVIES",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (session.isConnected) {
                            "Signed in as @${session.username.ifBlank { "trakt_user" }} • Two-way sync active"
                        } else {
                            "Track watched episodes, movies, watchlist, and auto-scrobble playback"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (session.isConnected) StadiumEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (session.isConnected) {
                    Row {
                        IconButton(onClick = onSyncNow, modifier = Modifier.testTag("trakt_sync_btn")) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Sync Trakt", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onDisconnect, modifier = Modifier.testTag("trakt_disconnect_btn")) {
                            Icon(Icons.Filled.LinkOff, contentDescription = "Disconnect Trakt", tint = LiveCrimson)
                        }
                    }
                }
            }

            if (session.isConnected) {
                // Profile Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadge("MOVIES", uiState.stats.moviesWatched.toString(), Modifier.weight(1f))
                    StatBadge("SHOWS", uiState.stats.showsWatched.toString(), Modifier.weight(1f))
                    StatBadge("EPISODES", uiState.stats.episodesWatched.toString(), Modifier.weight(1f))
                    StatBadge("HOURS", "${uiState.stats.minutesWatched / 60}h", Modifier.weight(1f))
                }

                // Auto-Scrobble Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Scrobble Playback", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Automatically track active shows & movies while watching in RPGtv",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = session.autoScrobble,
                        onCheckedChange = onToggleAutoScrobble,
                        modifier = Modifier.testTag("trakt_auto_scrobble_switch")
                    )
                }
            } else if (uiState.pendingDeviceCode != null) {
                // TV & Mobile OAuth Device Code Activation Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BroadcastObsidian,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "1. Visit ${uiState.pendingDeviceCode.verificationUrl} on your phone or browser",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "2. Enter this activation code:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = uiState.pendingDeviceCode.userCode,
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("trakt_device_user_code")
                        )
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "Waiting for Trakt approval...",
                            style = MaterialTheme.typography.labelSmall,
                            color = StadiumEmerald
                        )
                        OutlinedButton(onClick = onCancelDeviceAuth) {
                            Text("Cancel")
                        }
                    }
                }
            } else {
                if (!uiState.isApiConfigured) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BroadcastObsidian,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Setup Required in AI Studio Secrets",
                                style = MaterialTheme.typography.labelLarge,
                                color = TrophyAmber
                            )
                            Text(
                                text = "Create an API app at trakt.tv/oauth/applications, then add TRAKT_CLIENT_ID and TRAKT_CLIENT_SECRET in the AI Studio Secrets panel and rebuild.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (uiState.authError != null) {
                    Text(
                        text = uiState.authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = LiveCrimson
                    )
                }
                Button(
                    onClick = onStartDeviceAuth,
                    enabled = uiState.isApiConfigured && !uiState.isPollingAuth,
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trakt_connect_btn")
                ) {
                    Icon(Icons.Filled.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Connect Trakt via Activation Code")
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = BroadcastObsidian,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun UpNextCard(
    item: TraktUpNextShow,
    onMarkEpisodeWatched: () -> Unit,
    onFindInChannels: () -> Unit
) {
    val progress = if (item.airedEpisodes > 0) {
        (item.completedEpisodes.toFloat() / item.airedEpisodes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .tvRemoteFocusable(shape = RoundedCornerShape(14.dp), onClick = onMarkEpisodeWatched)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.show.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Next: S%02dE%02d • %s".format(
                            Locale.US,
                            item.nextSeason,
                            item.nextEpisodeNumber,
                            item.nextEpisodeTitle
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${item.completedEpisodes}/${item.airedEpisodes}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = StadiumEmerald,
                trackColor = BroadcastObsidian
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onMarkEpisodeWatched,
                    colors = ButtonDefaults.buttonColors(containerColor = StadiumEmerald),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mark S%02dE%02d Watched".format(Locale.US, item.nextSeason, item.nextEpisodeNumber))
                }
                OutlinedButton(
                    onClick = onFindInChannels,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Find")
                }
            }
        }
    }
}

@Composable
private fun TraktMediaCard(
    item: TraktMediaItem,
    inWatchlist: Boolean,
    isConnected: Boolean,
    onMarkWatched: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onFindInChannels: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = BroadcastSurfaceElevated
                    ) {
                        Text(
                            text = item.type.label.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append(item.title)
                            item.year?.let { append(" ($it)") }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.rating > 0.0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = TrophyAmber, modifier = Modifier.size(14.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", item.rating),
                            style = MaterialTheme.typography.labelMedium,
                            color = TrophyAmber
                        )
                    }
                }
            }

            if (item.overview.isNotBlank()) {
                Text(
                    text = item.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.genres.isNotEmpty() || item.network.isNotBlank() || item.runtimeMin > 0) {
                Text(
                    text = buildList {
                        if (item.network.isNotBlank()) add(item.network)
                        if (item.runtimeMin > 0) add("${item.runtimeMin}m")
                        addAll(item.genres.take(3))
                    }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onMarkWatched,
                    enabled = isConnected,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Mark Watched")
                }
                IconButton(
                    onClick = onToggleWatchlist,
                    enabled = isConnected
                ) {
                    Icon(
                        imageVector = if (inWatchlist) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Toggle Watchlist",
                        tint = if (inWatchlist) TrophyAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onFindInChannels,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Find")
                }
            }
        }
    }
}

@Composable
private fun TraktHistoryCard(
    item: TraktMediaItem,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (item.type == TraktMediaType.MOVIE) Icons.Filled.Movie else Icons.Filled.Tv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (item.episodeSeason != null && item.episodeNumber != null) {
                    "S%02dE%02d • %s".format(Locale.US, item.episodeSeason, item.episodeNumber, item.episodeTitle)
                } else {
                    item.year?.toString() ?: "Movie"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.watchedAtIso.isNotBlank()) {
                    Text(
                        text = "Watched ${item.watchedAtIso.take(10)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StadiumEmerald
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove from history", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun EmptyTraktPrompt(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(20.dp)
        )
    }
}
