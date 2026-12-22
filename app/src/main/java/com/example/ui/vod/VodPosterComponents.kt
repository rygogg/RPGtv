package com.example.ui.vod

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.vod.ExternalCatalogItem
import com.example.data.vod.StreamingServiceBrand
import com.example.data.vod.StreamingServiceCatalog
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.TrophyAmber
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable
import java.util.Locale

@Composable
fun VodMoviePosterCard(
    movie: VodMovieEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 148.dp
) {
    VodPosterCardBase(
        title = movie.title,
        subtitle = buildString {
            if (movie.year.isNotBlank()) append(movie.year)
            if (movie.streamingServiceTag.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(movie.streamingServiceTag)
            } else if (movie.categoryName.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(movie.categoryName)
            }
        },
        posterUrl = movie.posterUrl,
        badgeTopStart = movie.qualityTag.takeIf { it == "4K" || it == "FHD" }.orEmpty(),
        rating = movie.rating,
        isSeries = false,
        onClick = onClick,
        modifier = modifier
            .width(cardWidth)
            .testTag("vod_movie_card_${movie.id}")
    )
}

@Composable
fun VodSeriesPosterCard(
    series: VodSeriesEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 148.dp
) {
    VodPosterCardBase(
        title = series.title,
        subtitle = buildString {
            if (series.year.isNotBlank()) append(series.year)
            if (series.streamingServiceTag.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(series.streamingServiceTag)
            } else if (series.categoryName.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(series.categoryName)
            }
        },
        posterUrl = series.posterUrl,
        badgeTopStart = if (series.episodeCount > 0) "${series.episodeCount} EP" else "SERIES",
        rating = series.rating,
        isSeries = true,
        onClick = onClick,
        modifier = modifier
            .width(cardWidth)
            .testTag("vod_series_card_${series.id}")
    )
}

@Composable
fun ExternalPosterCard(
    item: ExternalCatalogItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 148.dp
) {
    VodPosterCardBase(
        title = item.title,
        subtitle = buildString {
            if (item.year.isNotBlank()) append(item.year)
            if (item.genres.isNotEmpty()) {
                if (isNotEmpty()) append(" • ")
                append(item.genres.first())
            }
        },
        posterUrl = item.posterUrl,
        badgeTopStart = if (item.type == "series") "SERIES" else "MOVIE",
        rating = item.rating,
        isSeries = item.type == "series",
        onClick = onClick,
        modifier = modifier
            .width(cardWidth)
            .testTag("external_catalog_card_${item.id}")
    )
}

@Composable
fun VodPosterCardBase(
    title: String,
    subtitle: String,
    posterUrl: String,
    badgeTopStart: String,
    rating: Double,
    isSeries: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = BroadcastSurface,
        modifier = modifier
            .tvRemoteFocusable(shape = shape, onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(BroadcastSurfaceElevated, BroadcastNavy)
                        )
                    )
            ) {
                if (posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSeries) Icons.Filled.Tv else Icons.Filled.LocalMovies,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom vignette for legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                )

                if (badgeTopStart.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.76f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                    ) {
                        Text(
                            text = badgeTopStart,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (rating > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.76f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = TrophyAmber,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", rating),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ContinueWatchingMovieCard(
    movie: VodMovieEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val progress = if (movie.durationMs > 0L) {
        (movie.resumePositionMs.toFloat() / movie.durationMs.toFloat()).coerceIn(0.04f, 1f)
    } else {
        0.15f
    }

    Surface(
        shape = shape,
        color = BroadcastSurface,
        modifier = modifier
            .width(248.dp)
            .tvRemoteFocusable(shape = shape, onClick = onClick)
            .testTag("continue_movie_${movie.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(BroadcastSurfaceElevated)
            ) {
                val img = movie.backdropUrl.ifBlank { movie.posterUrl }
                if (img.isNotBlank()) {
                    AsyncImage(
                        model = img,
                        contentDescription = movie.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.8f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume ${movie.title}",
                        tint = Color.Black,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.BottomCenter)
                )
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Resume • ${movie.categoryName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StreamingServiceTile(
    brand: StreamingServiceBrand,
    itemCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .width(152.dp)
            .height(82.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        brand.accentColor.copy(alpha = if (selected) 0.48f else 0.28f),
                        brand.secondaryColor.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) brand.accentColor else brand.accentColor.copy(alpha = 0.35f),
                shape = shape
            )
            .tvRemoteFocusable(shape = shape, selected = selected, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("service_tile_${brand.id.lowercase(Locale.US).replace(" ", "_")}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = brand.accentColor.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = brand.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = if (brand.id == "Apple TV+" || brand.id == "Hulu" || brand.id == "Peacock" || brand.id == "4K UHD") {
                            Color.Black
                        } else {
                            Color.White
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (itemCount > 0) {
                    Text(
                        text = "$itemCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
            Text(
                text = brand.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VodHeroBanner(
    title: String,
    subtitle: String,
    description: String,
    backdropUrl: String,
    badgeLabel: String,
    rating: Double,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    sharperAppBackground: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    val heroImageRequest = remember(context, backdropUrl, sharperAppBackground) {
        ImageRequest.Builder(context)
            .data(backdropUrl)
            .crossfade(true)
            .allowHardware(sharperAppBackground)
            .apply {
                if (sharperAppBackground) {
                    size(Size.ORIGINAL)
                } else {
                    size(640, 360)
                }
            }
            .build()
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(shape)
            .background(BroadcastNavy)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .testTag("vod_hero_banner")
    ) {
        if (backdropUrl.isNotBlank()) {
            AsyncImage(
                model = heroImageRequest,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            BroadcastObsidian.copy(alpha = 0.96f),
                            BroadcastObsidian.copy(alpha = 0.78f),
                            Color.Black.copy(alpha = 0.25f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, BroadcastObsidian.copy(alpha = 0.85f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (rating > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = TrophyAmber, modifier = Modifier.size(12.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", rating),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onPlay,
                        modifier = Modifier
                            .tvFocusRing(RoundedCornerShape(24.dp))
                            .testTag("hero_play_btn")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Watch Now")
                    }
                    OutlinedButton(
                        onClick = onDetails,
                        modifier = Modifier
                            .tvFocusRing(RoundedCornerShape(24.dp))
                            .testTag("hero_details_btn")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Details")
                    }
                }
            }
        }
    }
}

@Composable
fun VodEmptyOrSyncCard(
    hasUserPlaylists: Boolean,
    isPlaylistBusy: Boolean,
    sectionName: String,
    onSyncAllPlaylists: () -> Unit,
    onOpenPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BroadcastSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (hasUserPlaylists) {
                    "Sync Your Playlist VOD ($sectionName)"
                } else {
                    "No $sectionName Loaded Yet"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (hasUserPlaylists) {
                    "Your existing playlists haven't imported their Movies & Series VOD catalogs yet. Tap Sync Playlists below to pull Movies & Series from your Xtream Codes or M3U provider."
                } else {
                    "Add an Xtream Codes or M3U Plus playlist with VOD Movies & Series to unlock your full Nuvio-style cinema library here."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasUserPlaylists) {
                    Button(
                        onClick = onSyncAllPlaylists,
                        enabled = !isPlaylistBusy,
                        modifier = Modifier
                            .tvFocusRing(RoundedCornerShape(24.dp))
                            .testTag("sync_playlists_vod_btn")
                    ) {
                        if (isPlaylistBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (isPlaylistBusy) "Syncing VOD..." else "Sync Playlists for VOD")
                    }
                }
                OutlinedButton(
                    onClick = onOpenPlaylists,
                    modifier = Modifier
                        .tvFocusRing(RoundedCornerShape(24.dp))
                        .testTag("open_playlists_from_vod_btn")
                ) {
                    Icon(Icons.Filled.PlaylistPlay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Manage Playlists")
                }
            }
        }
    }
}

fun formatVodDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
