package com.example.ui.vod

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.ChannelEntity
import com.example.data.local.EventCardStyle
import com.example.data.local.PlaylistEntity
import com.example.data.local.VodCategoryCount
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.sports.EventPhase
import com.example.data.sports.SportEvent
import com.example.data.vod.ExternalCatalogItem
import com.example.data.vod.ExternalCatalogShelf
import com.example.data.vod.StreamingServiceCatalog
import com.example.ui.sports.BroadcastMatchCard
import com.example.ui.sports.SportsSpotlightHeroCard
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable

/**
 * Nuvio-inspired Home / Discover Hub:
 * - Cinematic Hero Spotlight
 * - Streaming Services strip (Netflix, Disney+, Max, Prime Video, Apple TV+, Hulu, 4K UHD...)
 * - Continue Watching (Movies & Series with resume progress)
 * - Recently Added & Top Rated Movies from user playlists
 * - Popular & Recent Series from user playlists
 * - External Metadata Catalogs (if connected)
 */
@Composable
fun DiscoverHubScreen(
    playlists: List<PlaylistEntity>,
    totalMovies: Int,
    totalSeries: Int,
    isPlaylistBusy: Boolean,
    serviceCounts: Map<String, Int>,
    continueMovies: List<VodMovieEntity>,
    continueSeries: List<VodSeriesEntity>,
    recentMovies: List<VodMovieEntity>,
    topRatedMovies: List<VodMovieEntity>,
    recentSeries: List<VodSeriesEntity>,
    movieCategories: List<VodCategoryCount>,
    externalShelves: List<ExternalCatalogShelf>,
    onOpenMovie: (VodMovieEntity) -> Unit,
    onPlayMovie: (VodMovieEntity) -> Unit,
    onOpenSeries: (VodSeriesEntity) -> Unit,
    onOpenExternalItem: (ExternalCatalogItem) -> Unit,
    onSelectStreamingService: (String) -> Unit,
    onBrowseMovieCategory: (String) -> Unit,
    onOpenMoviesTab: () -> Unit,
    onOpenSeriesTab: () -> Unit,
    onOpenCatalogsTab: () -> Unit,
    onSyncAllPlaylists: () -> Unit,
    onOpenPlaylists: () -> Unit,
    sharperAppBackground: Boolean = true,
    sportsEvents: List<SportEvent> = emptyList(),
    settings: AppSettings = AppSettings(),
    onOpenMatchCentre: (SportEvent) -> Unit = {},
    onWatchSportsChannel: (ChannelEntity, String, SportEvent) -> Unit = { _, _, _ -> },
    onAddSportsToMultiview: (ChannelEntity) -> Unit = {},
    onOpenSportsHub: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hasUserPlaylists = remember(playlists) {
        playlists.any { it.type == "XTREAM" || (it.type == "M3U" && it.sourceUrl.startsWith("http", ignoreCase = true)) }
    }
    val heroMovie = remember(recentMovies, topRatedMovies) {
        topRatedMovies.firstOrNull { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }
            ?: recentMovies.firstOrNull()
    }
    val heroSeries = remember(recentSeries) {
        recentSeries.firstOrNull { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }
            ?: recentSeries.firstOrNull()
    }
    val homeSportsEvents = remember(sportsEvents, settings.myChannelsOnly) {
        if (settings.myChannelsOnly) sportsEvents.filter { it.matchedStreams.isNotEmpty() } else sportsEvents
    }
    val pinnedLiveSport = remember(homeSportsEvents) {
        homeSportsEvents.firstOrNull { it.isFollowed && it.phase == EventPhase.LIVE }
            ?: homeSportsEvents.firstOrNull { it.phase == EventPhase.LIVE && it.matchedStreams.isNotEmpty() }
            ?: homeSportsEvents.firstOrNull { it.phase == EventPhase.LIVE }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("discover_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DISCOVER CINEMA",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (totalMovies > 0 || totalSeries > 0) {
                            "$totalMovies Movies • $totalSeries Series from your playlists"
                        } else {
                            "Movies, Series, Catalogs & Streaming Services"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasUserPlaylists) {
                    OutlinedButton(
                        onClick = onSyncAllPlaylists,
                        enabled = !isPlaylistBusy,
                        modifier = Modifier
                            .tvFocusRing(RoundedCornerShape(24.dp))
                            .testTag("discover_sync_vod_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlaylistBusy) "Syncing..." else "Sync VOD")
                    }
                }
            }
        }

        // IPTV Deck: Pinned Live Event on Home (configured under Appearance → Home Screen Sports)
        if (settings.showSportsOnHome && settings.pinLiveEventOnHome && pinnedLiveSport != null) {
            item(key = "home_pinned_sport_${pinnedLiveSport.id}") {
                SportsSpotlightHeroCard(
                    event = pinnedLiveSport,
                    hideScores = settings.hideScores,
                    hideEventClock = settings.hideEventClock,
                    teamColoursMode = settings.teamColoursMode,
                    homeTeamOrder = settings.homeTeamOrder,
                    onWatchNow = { ch -> onWatchSportsChannel(ch, pinnedLiveSport.shortName, pinnedLiveSport) },
                    onAddToMultiview = onAddSportsToMultiview,
                    onOpenMatchCentre = { onOpenMatchCentre(pinnedLiveSport) }
                )
            }
        }

        // IPTV Deck: Sports Row on Home
        if (settings.showSportsOnHome && homeSportsEvents.isNotEmpty()) {
            val homeCardWidth = if (settings.eventCardStyle == EventCardStyle.BIG) 326.dp else 296.dp
            item(key = "home_sports_row") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "Sports on Home",
                        actionLabel = "Sports Hub",
                        onAction = onOpenSportsHub
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("discover_sports_on_home_row")
                    ) {
                        items(homeSportsEvents.take(16), key = { "home_ev_${it.id}" }) { ev ->
                            BroadcastMatchCard(
                                event = ev,
                                hideScores = settings.hideScores,
                                hideEventClock = settings.hideEventClock,
                                teamColoursMode = settings.teamColoursMode,
                                homeTeamOrder = settings.homeTeamOrder,
                                cardStyle = settings.eventCardStyle,
                                onClick = { onOpenMatchCentre(ev) },
                                modifier = Modifier.width(homeCardWidth)
                            )
                        }
                    }
                }
            }
        }

        // Featured Hero Banner or Sync CTA
        if (heroMovie != null) {
            item {
                VodHeroBanner(
                    title = heroMovie.title,
                    subtitle = listOfNotNull(
                        heroMovie.year.takeIf { it.isNotBlank() },
                        heroMovie.streamingServiceTag.takeIf { it.isNotBlank() },
                        heroMovie.categoryName.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    description = heroMovie.plot.ifBlank {
                        "Featured from ${heroMovie.playlistName.ifBlank { "your playlist" }} • Instant playback in ${heroMovie.qualityTag}"
                    },
                    backdropUrl = heroMovie.backdropUrl.ifBlank { heroMovie.posterUrl },
                    badgeLabel = "FEATURED MOVIE",
                    rating = heroMovie.rating,
                    onPlay = { onPlayMovie(heroMovie) },
                    onDetails = { onOpenMovie(heroMovie) },
                    sharperAppBackground = sharperAppBackground
                )
            }
        } else if (heroSeries != null) {
            item {
                VodHeroBanner(
                    title = heroSeries.title,
                    subtitle = listOfNotNull(
                        heroSeries.year.takeIf { it.isNotBlank() },
                        heroSeries.streamingServiceTag.takeIf { it.isNotBlank() },
                        heroSeries.categoryName.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    description = heroSeries.plot.ifBlank {
                        "Featured series from ${heroSeries.playlistName.ifBlank { "your playlist" }}"
                    },
                    backdropUrl = heroSeries.backdropUrl.ifBlank { heroSeries.posterUrl },
                    badgeLabel = "FEATURED SERIES",
                    rating = heroSeries.rating,
                    onPlay = { onOpenSeries(heroSeries) },
                    onDetails = { onOpenSeries(heroSeries) },
                    sharperAppBackground = sharperAppBackground
                )
            }
        } else {
            item {
                VodEmptyOrSyncCard(
                    hasUserPlaylists = hasUserPlaylists,
                    isPlaylistBusy = isPlaylistBusy,
                    sectionName = "Movies & Series",
                    onSyncAllPlaylists = onSyncAllPlaylists,
                    onOpenPlaylists = onOpenPlaylists
                )
            }
        }

        // Streaming Services Strip (Nuvio signature!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(
                    title = "Streaming Services",
                    actionLabel = "All Catalogs",
                    onAction = onOpenCatalogsTab
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("discover_streaming_services_row")
                ) {
                    val orderedBrands = StreamingServiceCatalog.services.sortedByDescending {
                        serviceCounts[it.id] ?: 0
                    }
                    items(orderedBrands, key = { it.id }) { brand ->
                        StreamingServiceTile(
                            brand = brand,
                            itemCount = serviceCounts[brand.id] ?: 0,
                            selected = false,
                            onClick = { onSelectStreamingService(brand.id) }
                        )
                    }
                }
            }
        }

        // Continue Watching Movies
        if (continueMovies.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(title = "Continue Watching")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(continueMovies, key = { it.id }) { movie ->
                            ContinueWatchingMovieCard(
                                movie = movie,
                                onClick = { onPlayMovie(movie) }
                            )
                        }
                    }
                }
            }
        }

        // Continue Watching Series
        if (continueSeries.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(title = "Recently Watched Series")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(continueSeries, key = { it.id }) { series ->
                            VodSeriesPosterCard(
                                series = series,
                                onClick = { onOpenSeries(series) }
                            )
                        }
                    }
                }
            }
        }

        // Recently Added Movies
        if (recentMovies.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "Latest Movies",
                        actionLabel = "All $totalMovies Movies",
                        onAction = onOpenMoviesTab
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("discover_latest_movies_row")
                    ) {
                        items(recentMovies.take(24), key = { it.id }) { movie ->
                            VodMoviePosterCard(
                                movie = movie,
                                onClick = { onOpenMovie(movie) }
                            )
                        }
                    }
                }
            }
        }

        // Popular / Recent Series
        if (recentSeries.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "Popular Series",
                        actionLabel = "All $totalSeries Series",
                        onAction = onOpenSeriesTab
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("discover_popular_series_row")
                    ) {
                        items(recentSeries.take(24), key = { it.id }) { series ->
                            VodSeriesPosterCard(
                                series = series,
                                onClick = { onOpenSeries(series) }
                            )
                        }
                    }
                }
            }
        }

        // Top Rated Movies
        if (topRatedMovies.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "Top Rated Cinema",
                        actionLabel = "Browse Movies",
                        onAction = onOpenMoviesTab
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(topRatedMovies.take(20), key = { it.id }) { movie ->
                            VodMoviePosterCard(
                                movie = movie,
                                onClick = { onOpenMovie(movie) }
                            )
                        }
                    }
                }
            }
        }

        // Quick Playlist Categories Shelf
        if (movieCategories.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "Playlist Movie Collections",
                        actionLabel = "Browse All",
                        onAction = onOpenCatalogsTab
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(movieCategories.take(18), key = { it.categoryName }) { cat ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BroadcastSurface,
                                modifier = Modifier
                                    .tvRemoteFocusable(
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = { onBrowseMovieCategory(cat.categoryName) }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalMovies,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${cat.categoryName} (${cat.itemCount})",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // External Nuvio/Stremio Metadata Catalogs (if connected)
        externalShelves.forEach { shelf ->
            item(key = "ext_${shelf.descriptor.sourceName}_${shelf.descriptor.type}_${shelf.descriptor.id}") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        title = "${shelf.descriptor.name} • ${shelf.descriptor.sourceName}",
                        actionLabel = "Catalogs",
                        onAction = onOpenCatalogsTab
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(shelf.items, key = { it.id }) { item ->
                            ExternalPosterCard(
                                item = item,
                                onClick = { onOpenExternalItem(item) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.tvFocusRing(RoundedCornerShape(20.dp))
            ) {
                Text(actionLabel)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}
