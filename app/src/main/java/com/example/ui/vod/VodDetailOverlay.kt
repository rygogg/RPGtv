package com.example.ui.vod

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.data.local.AppSettings
import com.example.data.local.TrailerAutoplayMode
import com.example.data.local.VodEpisodeEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import okhttp3.OkHttpClient
import java.util.Locale

private fun isUnmeteredNonCellular(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val isWifiOrEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        isWifiOrEthernet && !isCellular && !cm.isActiveNetworkMetered
    }.getOrDefault(false)
}

@OptIn(UnstableApi::class)
@Composable
fun VodDetailOverlay(
    detail: ActiveVodDetail,
    settings: AppSettings,
    httpClient: OkHttpClient,
    onClose: () -> Unit,
    onPlayMovie: (VodMovieEntity, Boolean) -> Unit,
    onToggleMovieFavorite: (VodMovieEntity) -> Unit,
    onSelectSeason: (Int) -> Unit,
    onPlayEpisode: (VodSeriesEntity, VodEpisodeEntity, Boolean) -> Unit,
    onToggleSeriesFavorite: (VodSeriesEntity) -> Unit,
    onRefreshSeriesEpisodes: (VodSeriesEntity) -> Unit,
    onOpenMatchedMovie: (VodMovieEntity) -> Unit,
    onOpenMatchedSeries: (VodSeriesEntity) -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onClose)

    val backdropUrl = when (detail) {
        is ActiveVodDetail.Movie -> detail.movie.backdropUrl.ifBlank { detail.movie.posterUrl }
        is ActiveVodDetail.Series -> detail.series.backdropUrl.ifBlank { detail.series.posterUrl }
        is ActiveVodDetail.ExternalItem -> detail.item.backdropUrl.ifBlank { detail.item.posterUrl }
    }

    val previewStreamUrl = when (detail) {
        is ActiveVodDetail.Movie -> detail.movie.streamUrl
        is ActiveVodDetail.Series -> detail.episodes.firstOrNull()?.streamUrl.orEmpty()
        is ActiveVodDetail.ExternalItem -> detail.matchedMovies.firstOrNull()?.streamUrl.orEmpty()
    }

    val isWifiOrEthernet = remember(context) { isUnmeteredNonCellular(context) }
    var trailerDismissed by remember(previewStreamUrl) { mutableStateOf(false) }
    var trailerMuted by remember(settings.trailerAutoplayMode, previewStreamUrl) {
        mutableStateOf(settings.trailerAutoplayMode != TrailerAutoplayMode.WITH_SOUND)
    }

    val shouldAutoplayTrailer = settings.trailerAutoplayMode != TrailerAutoplayMode.OFF &&
        isWifiOrEthernet &&
        !trailerDismissed &&
        previewStreamUrl.startsWith("http", ignoreCase = true)

    val trailerPlayer = remember(context, shouldAutoplayTrailer, settings.customUserAgent) {
        if (!shouldAutoplayTrailer) {
            null
        } else {
            val ds = OkHttpDataSource.Factory(httpClient).setUserAgent(settings.customUserAgent)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(ds))
                .build()
                .apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    volume = if (trailerMuted) 0f else 1f
                }
        }
    }

    LaunchedEffect(trailerPlayer, trailerMuted) {
        trailerPlayer?.volume = if (trailerMuted) 0f else 1f
    }

    LaunchedEffect(trailerPlayer, previewStreamUrl) {
        val player = trailerPlayer ?: return@LaunchedEffect
        if (previewStreamUrl.startsWith("http", ignoreCase = true)) {
            player.setMediaItem(MediaItem.fromUri(previewStreamUrl))
            player.prepare()
            player.playWhenReady = true
        }
    }

    DisposableEffect(trailerPlayer) {
        onDispose {
            trailerPlayer?.release()
        }
    }

    val backdropRequest = remember(context, backdropUrl, settings.sharperAppBackground) {
        ImageRequest.Builder(context)
            .data(backdropUrl)
            .crossfade(true)
            .allowHardware(settings.sharperAppBackground)
            .apply {
                if (settings.sharperAppBackground) {
                    size(Size.ORIGINAL)
                } else {
                    size(640, 360)
                }
            }
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("vod_detail_overlay")
    ) {
        if (trailerPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        player = trailerPlayer
                    }
                },
                update = { it.player = trailerPlayer },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BroadcastObsidian.copy(alpha = 0.35f),
                                BroadcastObsidian.copy(alpha = 0.78f),
                                BroadcastObsidian
                            )
                        )
                    )
            )
        } else if (backdropUrl.isNotBlank()) {
            AsyncImage(
                model = backdropRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BroadcastObsidian.copy(alpha = 0.52f),
                                BroadcastObsidian.copy(alpha = 0.88f),
                                BroadcastObsidian
                            )
                        )
                    )
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar with Back button & Trailer Autoplay status/controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BroadcastSurface.copy(alpha = 0.85f)
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .tvFocusRing(CircleShape)
                                    .testTag("vod_detail_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Close details",
                                    tint = Color.White
                                )
                            }
                        }
                        Text(
                            text = when (detail) {
                                is ActiveVodDetail.Movie -> "MOVIE DETAILS"
                                is ActiveVodDetail.Series -> "SERIES & EPISODES"
                                is ActiveVodDetail.ExternalItem -> detail.item.sourceName.uppercase(Locale.US)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (trailerPlayer != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BroadcastSurface.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = if (trailerMuted) "PREVIEW • MUTED" else "PREVIEW • SOUND",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StadiumEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(shape = CircleShape, color = BroadcastSurface.copy(alpha = 0.85f)) {
                                IconButton(
                                    onClick = { trailerMuted = !trailerMuted },
                                    modifier = Modifier
                                        .tvFocusRing(CircleShape)
                                        .testTag("vod_trailer_mute_btn")
                                ) {
                                    Icon(
                                        imageVector = if (trailerMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (trailerMuted) "Unmute trailer preview" else "Mute trailer preview",
                                        tint = Color.White
                                    )
                                }
                            }
                            Surface(shape = CircleShape, color = BroadcastSurface.copy(alpha = 0.85f)) {
                                IconButton(
                                    onClick = { trailerDismissed = true },
                                    modifier = Modifier
                                        .tvFocusRing(CircleShape)
                                        .testTag("vod_trailer_stop_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Stop trailer preview",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    } else if (settings.trailerAutoplayMode != TrailerAutoplayMode.OFF && !isWifiOrEthernet && previewStreamUrl.startsWith("http", ignoreCase = true)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BroadcastSurface.copy(alpha = 0.82f)
                        ) {
                            Text(
                                text = "Trailer autoplay paused on mobile data",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            when (detail) {
                is ActiveVodDetail.Movie -> {
                    val movie = detail.movie
                    item {
                        DetailHeaderSection(
                            title = movie.title,
                            posterUrl = movie.posterUrl,
                            year = movie.year,
                            rating = movie.rating,
                            extraBadges = listOfNotNull(
                                movie.qualityTag.takeIf { it.isNotBlank() },
                                movie.streamingServiceTag.takeIf { it.isNotBlank() },
                                if (movie.durationMinutes > 0) "${movie.durationMinutes} min" else null,
                                movie.categoryName.takeIf { it.isNotBlank() }
                            ),
                            plot = movie.plot.ifBlank {
                                if (detail.isLoadingInfo) "Loading synopsis from provider..." else "Available from ${movie.playlistName.ifBlank { "your playlist" }}."
                            }
                        )
                    }

                    item {
                        val hasResume = movie.resumePositionMs > 15_000L
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onPlayMovie(movie, false) },
                                modifier = Modifier
                                    .tvFocusRing(RoundedCornerShape(24.dp))
                                    .testTag("vod_detail_play_movie_btn")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (hasResume) "Resume (${formatVodDurationMs(movie.resumePositionMs)})" else "Play Movie")
                            }
                            if (hasResume) {
                                OutlinedButton(
                                    onClick = { onPlayMovie(movie, true) },
                                    modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Over")
                                }
                            }
                            OutlinedButton(
                                onClick = { onToggleMovieFavorite(movie) },
                                modifier = Modifier
                                    .tvFocusRing(RoundedCornerShape(24.dp))
                                    .testTag("vod_detail_favorite_btn")
                            ) {
                                Icon(
                                    imageVector = if (movie.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (movie.isFavorite) "In My List" else "My List")
                            }
                        }
                    }
                }

                is ActiveVodDetail.Series -> {
                    val series = detail.series
                    val seasons = detail.episodes.map { it.seasonNumber }.distinct().sorted()
                    val activeSeason = if (seasons.contains(detail.selectedSeason)) detail.selectedSeason else (seasons.firstOrNull() ?: 1)
                    val seasonEpisodes = detail.episodes.filter { it.seasonNumber == activeSeason }
                    val nextUpEpisode = detail.episodes.firstOrNull { it.lastWatchedMs > 0L } ?: detail.episodes.firstOrNull()

                    item {
                        DetailHeaderSection(
                            title = series.title,
                            posterUrl = series.posterUrl,
                            year = series.year,
                            rating = series.rating,
                            extraBadges = listOfNotNull(
                                series.streamingServiceTag.takeIf { it.isNotBlank() },
                                series.categoryName.takeIf { it.isNotBlank() },
                                series.genre.takeIf { it.isNotBlank() },
                                if (seasons.isNotEmpty()) "${seasons.size} Season${if (seasons.size > 1) "s" else ""}" else null
                            ),
                            plot = series.plot.ifBlank {
                                if (detail.isLoadingEpisodes) "Loading series overview and episodes..." else "Select a season and episode below to start watching."
                            },
                            cast = series.cast
                        )
                    }

                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (nextUpEpisode != null) {
                                Button(
                                    onClick = { onPlayEpisode(series, nextUpEpisode, false) },
                                    modifier = Modifier
                                        .tvFocusRing(RoundedCornerShape(24.dp))
                                        .testTag("vod_detail_play_series_btn")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Play S${nextUpEpisode.seasonNumber.toString().padStart(2, '0')}E${nextUpEpisode.episodeNumber.toString().padStart(2, '0')}"
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onToggleSeriesFavorite(series) },
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                            ) {
                                Icon(
                                    imageVector = if (series.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (series.isFavorite) "In My List" else "My List")
                            }
                            OutlinedButton(
                                onClick = { onRefreshSeriesEpisodes(series) },
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(24.dp))
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reload Episodes")
                            }
                        }
                    }

                    if (detail.isLoadingEpisodes) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                Text("Loading seasons & episodes from provider...")
                            }
                        }
                    } else if (seasons.isNotEmpty()) {
                        item {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("series_seasons_row")
                            ) {
                                items(seasons, key = { it }) { seasonNum ->
                                    VodPillChip(
                                        label = "Season $seasonNum",
                                        selected = seasonNum == activeSeason,
                                        onClick = { onSelectSeason(seasonNum) }
                                    )
                                }
                            }
                        }

                        items(seasonEpisodes, key = { it.id }) { ep ->
                            EpisodeRowCard(
                                episode = ep,
                                fallbackPoster = series.posterUrl,
                                onClick = { onPlayEpisode(series, ep, false) }
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "No episodes returned for this series by your provider.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is ActiveVodDetail.ExternalItem -> {
                    val ext = detail.item
                    item {
                        DetailHeaderSection(
                            title = ext.title,
                            posterUrl = ext.posterUrl,
                            year = ext.year,
                            rating = ext.rating,
                            extraBadges = listOf(ext.type.uppercase(Locale.US)) + ext.genres,
                            plot = ext.description.ifBlank { "Catalog title from ${ext.sourceName}." }
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BroadcastSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Watch from Your Playlists",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                when {
                                    detail.isSearchingPlaylists -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Text("Matching title against your playlist VOD...")
                                        }
                                    }
                                    detail.matchedMovies.isNotEmpty() -> {
                                        detail.matchedMovies.forEach { matched ->
                                            Button(
                                                onClick = { onPlayMovie(matched, false) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .tvFocusRing(RoundedCornerShape(24.dp))
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    "Play: ${matched.title} (${matched.qualityTag} • ${matched.playlistName})",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    detail.matchedSeries.isNotEmpty() -> {
                                        detail.matchedSeries.forEach { matched ->
                                            Button(
                                                onClick = { onOpenMatchedSeries(matched) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .tvFocusRing(RoundedCornerShape(24.dp))
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    "Open Series: ${matched.title} (${matched.playlistName})",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = "No matching VOD entry for \"${ext.title}\" was found in your synced playlists yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun DetailHeaderSection(
    title: String,
    posterUrl: String,
    year: String,
    rating: Double,
    extraBadges: List<String>,
    plot: String,
    cast: String = ""
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (posterUrl.isNotBlank()) {
            AsyncImage(
                model = posterUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(136.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(BroadcastNavy)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (year.isNotBlank()) {
                    item {
                        DetailBadge(text = year, highlight = true)
                    }
                }
                if (rating > 0.0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BroadcastSurfaceElevated
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = TrophyAmber, modifier = Modifier.size(13.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", rating),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
                items(extraBadges.distinct().take(5)) { badge ->
                    DetailBadge(text = badge, highlight = false)
                }
            }
            if (plot.isNotBlank()) {
                Text(
                    text = plot,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
            if (cast.isNotBlank()) {
                Text(
                    text = "Cast: $cast",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DetailBadge(text: String, highlight: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer else BroadcastSurfaceElevated
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EpisodeRowCard(
    episode: VodEpisodeEntity,
    fallbackPoster: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val thumb = episode.stillUrl.ifBlank { fallbackPoster }
    val progress = if (episode.durationMs > 0L && episode.resumePositionMs > 0L) {
        (episode.resumePositionMs.toFloat() / episode.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = shape,
        color = BroadcastSurface,
        modifier = Modifier
            .fillMaxWidth()
            .tvRemoteFocusable(shape = shape, onClick = onClick)
            .testTag("episode_row_${episode.seasonNumber}_${episode.episodeNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BroadcastSurfaceElevated)
            ) {
                if (thumb.isNotBlank()) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = episode.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play episode",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                )
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = StadiumEmerald,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "E${episode.episodeNumber.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (episode.durationText.isNotBlank()) {
                        Text(
                            text = episode.durationText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (episode.plot.isNotBlank()) {
                    Text(
                        text = episode.plot,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (episode.resumePositionMs > 15_000L) {
                    Text(
                        text = "Resume at ${formatVodDurationMs(episode.resumePositionMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StadiumEmerald
                    )
                }
            }
        }
    }
}
