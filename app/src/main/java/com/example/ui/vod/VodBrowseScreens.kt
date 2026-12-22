package com.example.ui.vod

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlaylistEntity
import com.example.data.local.VodCategoryCount
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable

@Composable
fun MoviesLibraryScreen(
    movies: List<VodMovieEntity>,
    totalMovieCount: Int,
    categories: List<VodCategoryCount>,
    playlists: List<PlaylistEntity>,
    selectedFilter: VodFilter,
    selectedSort: VodSortOrder,
    searchQuery: String,
    isPlaylistBusy: Boolean,
    onSelectFilter: (VodFilter) -> Unit,
    onSelectSort: (VodSortOrder) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenMovie: (VodMovieEntity) -> Unit,
    onSyncAllPlaylists: () -> Unit,
    onOpenPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUserPlaylists = remember(playlists) {
        playlists.any { it.type == "XTREAM" || (it.type == "M3U" && it.sourceUrl.startsWith("http", ignoreCase = true)) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("movies_library_screen")
    ) {
        val columns = when {
            maxWidth >= 1000.dp -> 6
            maxWidth >= 720.dp -> 5
            maxWidth >= 500.dp -> 3
            else -> 2
        }

        Column(modifier = Modifier.fillMaxSize()) {
            VodLibraryHeader(
                title = "MOVIES",
                subtitle = "$totalMovieCount VOD movies available",
                searchPlaceholder = "Search movies or categories...",
                searchQuery = searchQuery,
                categories = categories,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                hasUserPlaylists = hasUserPlaylists,
                isPlaylistBusy = isPlaylistBusy,
                onSelectFilter = onSelectFilter,
                onSelectSort = onSelectSort,
                onSearchChange = onSearchChange,
                onSyncAllPlaylists = onSyncAllPlaylists
            )

            if (totalMovieCount == 0) {
                Box(modifier = Modifier.padding(16.dp)) {
                    VodEmptyOrSyncCard(
                        hasUserPlaylists = hasUserPlaylists,
                        isPlaylistBusy = isPlaylistBusy,
                        sectionName = "Movies",
                        onSyncAllPlaylists = onSyncAllPlaylists,
                        onOpenPlaylists = onOpenPlaylists
                    )
                }
            } else if (movies.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No movies match this filter or search.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("movies_poster_grid")
                ) {
                    items(movies, key = { it.id }) { movie ->
                        VodMoviePosterCard(
                            movie = movie,
                            onClick = { onOpenMovie(movie) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item(span = { GridItemSpan(columns) }) {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SeriesLibraryScreen(
    seriesList: List<VodSeriesEntity>,
    totalSeriesCount: Int,
    categories: List<VodCategoryCount>,
    playlists: List<PlaylistEntity>,
    selectedFilter: VodFilter,
    selectedSort: VodSortOrder,
    searchQuery: String,
    isPlaylistBusy: Boolean,
    onSelectFilter: (VodFilter) -> Unit,
    onSelectSort: (VodSortOrder) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenSeries: (VodSeriesEntity) -> Unit,
    onSyncAllPlaylists: () -> Unit,
    onOpenPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUserPlaylists = remember(playlists) {
        playlists.any { it.type == "XTREAM" || (it.type == "M3U" && it.sourceUrl.startsWith("http", ignoreCase = true)) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("series_library_screen")
    ) {
        val columns = when {
            maxWidth >= 1000.dp -> 6
            maxWidth >= 720.dp -> 5
            maxWidth >= 500.dp -> 3
            else -> 2
        }

        Column(modifier = Modifier.fillMaxSize()) {
            VodLibraryHeader(
                title = "SERIES",
                subtitle = "$totalSeriesCount TV shows & series available",
                searchPlaceholder = "Search series or categories...",
                searchQuery = searchQuery,
                categories = categories,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                hasUserPlaylists = hasUserPlaylists,
                isPlaylistBusy = isPlaylistBusy,
                onSelectFilter = onSelectFilter,
                onSelectSort = onSelectSort,
                onSearchChange = onSearchChange,
                onSyncAllPlaylists = onSyncAllPlaylists
            )

            if (totalSeriesCount == 0) {
                Box(modifier = Modifier.padding(16.dp)) {
                    VodEmptyOrSyncCard(
                        hasUserPlaylists = hasUserPlaylists,
                        isPlaylistBusy = isPlaylistBusy,
                        sectionName = "Series",
                        onSyncAllPlaylists = onSyncAllPlaylists,
                        onOpenPlaylists = onOpenPlaylists
                    )
                }
            } else if (seriesList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No series match this filter or search.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("series_poster_grid")
                ) {
                    items(seriesList, key = { it.id }) { series ->
                        VodSeriesPosterCard(
                            series = series,
                            onClick = { onOpenSeries(series) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item(span = { GridItemSpan(columns) }) {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun VodLibraryHeader(
    title: String,
    subtitle: String,
    searchPlaceholder: String,
    searchQuery: String,
    categories: List<VodCategoryCount>,
    selectedFilter: VodFilter,
    selectedSort: VodSortOrder,
    hasUserPlaylists: Boolean,
    isPlaylistBusy: Boolean,
    onSelectFilter: (VodFilter) -> Unit,
    onSelectSort: (VodSortOrder) -> Unit,
    onSearchChange: (String) -> Unit,
    onSyncAllPlaylists: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BroadcastSurface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (hasUserPlaylists) {
                OutlinedButton(
                    onClick = onSyncAllPlaylists,
                    enabled = !isPlaylistBusy,
                    modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPlaylistBusy) "Syncing..." else "Refresh")
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(searchPlaceholder) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vod_search_input")
        )

        // Category & Favorites Filter Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "filter_all") {
                VodPillChip(
                    label = "All",
                    selected = selectedFilter is VodFilter.All,
                    onClick = { onSelectFilter(VodFilter.All) }
                )
            }
            item(key = "filter_favorites") {
                VodPillChip(
                    label = "My List",
                    selected = selectedFilter is VodFilter.Favorites,
                    showStar = true,
                    onClick = { onSelectFilter(VodFilter.Favorites) }
                )
            }
            if (selectedFilter is VodFilter.Service) {
                item(key = "filter_active_service") {
                    VodPillChip(
                        label = "Service: ${selectedFilter.serviceId}",
                        selected = true,
                        onClick = { onSelectFilter(VodFilter.All) }
                    )
                }
            }
            items(categories.take(35), key = { it.categoryName }) { cat ->
                val isSelected = selectedFilter is VodFilter.Category && selectedFilter.name == cat.categoryName
                VodPillChip(
                    label = "${cat.categoryName} (${cat.itemCount})",
                    selected = isSelected,
                    onClick = { onSelectFilter(VodFilter.Category(cat.categoryName)) }
                )
            }
        }

        // Sort Strip (when viewing All)
        if (selectedFilter is VodFilter.All && searchQuery.isBlank()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VodSortOrder.entries, key = { it.name }) { sort ->
                    VodPillChip(
                        label = sort.label,
                        selected = selectedSort == sort,
                        compact = true,
                        onClick = { onSelectSort(sort) }
                    )
                }
            }
        }
    }
}

@Composable
fun VodPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    showStar: Boolean = false,
    compact: Boolean = false
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else BroadcastSurfaceElevated,
        modifier = Modifier
            .height(48.dp)
            .tvRemoteFocusable(shape = shape, selected = selected, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showStar) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
