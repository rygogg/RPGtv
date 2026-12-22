package com.example.ui.vod

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VodCatalogSourceEntity
import com.example.data.local.VodCategoryCount
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.vod.ExternalCatalogItem
import com.example.data.vod.StreamingServiceCatalog
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.BroadcastSurface
import com.example.ui.theme.BroadcastSurfaceElevated
import com.example.ui.theme.tvFocusRing
import com.example.ui.theme.tvRemoteFocusable

/**
 * Nuvio-style Streaming Services & Catalogs Hub:
 * 1. Branded Streaming Services selector (Netflix, Disney+, Max, Prime Video, Apple TV+, Hulu, Paramount+, Peacock, Anime, 4K UHD, Kids)
 *    with instant Movies & Series rows pulled from the user's playlists.
 * 2. Browse all Playlist Movie & Series Collections (provider VOD categories).
 * 3. Connect Stremio / Nuvio-compatible metadata catalog addons (like Cinemeta) that automatically
 *    resolve titles against the user's playlists for playback.
 */
@Composable
fun CatalogsHubScreen(
    catalogsState: CatalogsUiState,
    serviceCounts: Map<String, Int>,
    selectedServiceMovies: List<VodMovieEntity>,
    selectedServiceSeries: List<VodSeriesEntity>,
    movieCategories: List<VodCategoryCount>,
    seriesCategories: List<VodCategoryCount>,
    catalogSources: List<VodCatalogSourceEntity>,
    onSelectService: (String?) -> Unit,
    onOpenMovie: (VodMovieEntity) -> Unit,
    onOpenSeries: (VodSeriesEntity) -> Unit,
    onOpenExternalItem: (ExternalCatalogItem) -> Unit,
    onBrowseMovieCategory: (String) -> Unit,
    onBrowseSeriesCategory: (String) -> Unit,
    onAddCinemetaPreset: () -> Unit,
    onAddCatalogSource: (name: String, manifestUrl: String) -> Unit,
    onRemoveCatalogSource: (VodCatalogSourceEntity) -> Unit,
    onRefreshExternalCatalogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var addonName by remember { mutableStateOf("") }
    var addonManifestUrl by remember { mutableStateOf("") }

    val orderedServices = remember(serviceCounts) {
        StreamingServiceCatalog.services.sortedByDescending { serviceCounts[it.id] ?: 0 }
    }
    val activeServiceId = catalogsState.selectedServiceId
        ?: orderedServices.firstOrNull { (serviceCounts[it.id] ?: 0) > 0 }?.id

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BroadcastObsidian)
            .testTag("catalogs_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "STREAMING SERVICES & CATALOGS",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Explore your playlist VOD organized by streaming service, provider collections, or connected metadata catalogs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Streaming Services Selector Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Streaming Services",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("catalogs_services_row")
                ) {
                    items(orderedServices, key = { it.id }) { brand ->
                        val isSelected = activeServiceId == brand.id
                        StreamingServiceTile(
                            brand = brand,
                            itemCount = serviceCounts[brand.id] ?: 0,
                            selected = isSelected,
                            onClick = { onSelectService(brand.id) }
                        )
                    }
                }
            }
        }

        // Selected Streaming Service Results
        if (!activeServiceId.isNullOrBlank()) {
            val brand = StreamingServiceCatalog.findBrandById(activeServiceId)
            val totalInService = selectedServiceMovies.size + selectedServiceSeries.size
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BroadcastSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            (brand?.accentColor ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.45f),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "${brand?.displayName ?: activeServiceId} in Your Playlists ($totalInService titles)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedServiceMovies.isEmpty() && selectedServiceSeries.isEmpty()) {
                            Text(
                                text = "No titles tagged for ${brand?.displayName ?: activeServiceId} yet. Sync your Xtream or M3U VOD playlists or select another service above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedServiceMovies.isNotEmpty()) {
                            Text(
                                text = "Movies (${selectedServiceMovies.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(selectedServiceMovies.take(30), key = { it.id }) { movie ->
                                    VodMoviePosterCard(
                                        movie = movie,
                                        onClick = { onOpenMovie(movie) }
                                    )
                                }
                            }
                        }
                        if (selectedServiceSeries.isNotEmpty()) {
                            Text(
                                text = "Series (${selectedServiceSeries.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(selectedServiceSeries.take(30), key = { it.id }) { series ->
                                    VodSeriesPosterCard(
                                        series = series,
                                        onClick = { onOpenSeries(series) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Playlist Movie Categories
        if (movieCategories.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Playlist Movie Catalogs (${movieCategories.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(movieCategories.take(30), key = { "mcat_${it.categoryName}" }) { cat ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BroadcastSurface,
                                modifier = Modifier.tvRemoteFocusable(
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
                                        Icons.Filled.LocalMovies,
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

        // Playlist Series Categories
        if (seriesCategories.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Playlist Series Catalogs (${seriesCategories.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(seriesCategories.take(30), key = { "scat_${it.categoryName}" }) { cat ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BroadcastSurface,
                                modifier = Modifier.tvRemoteFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = { onBrowseSeriesCategory(cat.categoryName) }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Tv,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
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

        // Connected External Metadata Catalog Shelves (Nuvio/Stremio-compatible addons)
        if (catalogsState.isLoadingExternal) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Loading metadata catalog shelves...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        catalogsState.externalShelves.forEach { shelf ->
            item(key = "cat_shelf_${shelf.descriptor.sourceName}_${shelf.descriptor.type}_${shelf.descriptor.id}") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${shelf.descriptor.name} (${shelf.descriptor.type.uppercase()}) • ${shelf.descriptor.sourceName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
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

        // Nuvio / Stremio Catalog Addon Manager Card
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Catalog Addons (Nuvio / Stremio Format)",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (catalogSources.isNotEmpty()) {
                            IconButton(
                                onClick = onRefreshExternalCatalogs,
                                modifier = Modifier.tvFocusRing(CircleShape)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh catalogs")
                            }
                        }
                    }

                    Text(
                        text = "Add public metadata catalog manifests (like Cinemeta) to browse Trending & Popular Movies and Series, then match and play them directly from your own playlists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onAddCinemetaPreset,
                            modifier = Modifier
                                .tvFocusRing(RoundedCornerShape(24.dp))
                                .testTag("add_cinemeta_preset_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enable Cinemeta Trending Catalogs")
                        }
                    }

                    OutlinedTextField(
                        value = addonName,
                        onValueChange = { addonName = it },
                        label = { Text("Custom Catalog Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = addonManifestUrl,
                        onValueChange = { addonManifestUrl = it },
                        label = { Text("Catalog Manifest URL (manifest.json)") },
                        placeholder = { Text("https://.../manifest.json") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_manifest_url_input")
                    )
                    OutlinedButton(
                        onClick = {
                            if (addonManifestUrl.isNotBlank()) {
                                onAddCatalogSource(addonName, addonManifestUrl)
                                addonName = ""
                                addonManifestUrl = ""
                            }
                        },
                        enabled = addonManifestUrl.startsWith("http", ignoreCase = true),
                        modifier = Modifier
                            .tvFocusRing(RoundedCornerShape(24.dp))
                            .testTag("add_custom_catalog_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Catalog Manifest")
                    }

                    if (catalogSources.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            catalogSources.forEach { src ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = BroadcastSurfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(src.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                            Text(
                                                src.manifestUrl,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveCatalogSource(src) },
                                            modifier = Modifier.tvFocusRing(CircleShape)
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Remove catalog",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
