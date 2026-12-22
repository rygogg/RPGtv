package com.example.ui.vod

import com.example.data.TiviDeckRepository
import com.example.data.local.VodCatalogSourceEntity
import com.example.data.local.VodCategoryCount
import com.example.data.local.VodEpisodeEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.vod.ExternalCatalogItem
import com.example.data.vod.ExternalCatalogShelf
import com.example.data.vod.StremioCatalogClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VodSortOrder(val label: String) {
    RECENT("Recently Added"),
    TOP_RATED("Top Rated"),
    YEAR("Newest"),
    ALPHABETICAL("A–Z")
}

sealed interface VodFilter {
    data object All : VodFilter
    data object Favorites : VodFilter
    data class Category(val name: String) : VodFilter
    data class Service(val serviceId: String) : VodFilter
}

sealed interface ActiveVodDetail {
    data class Movie(
        val movie: VodMovieEntity,
        val isLoadingInfo: Boolean = false
    ) : ActiveVodDetail

    data class Series(
        val series: VodSeriesEntity,
        val episodes: List<VodEpisodeEntity> = emptyList(),
        val selectedSeason: Int = 1,
        val isLoadingEpisodes: Boolean = false
    ) : ActiveVodDetail

    data class ExternalItem(
        val item: ExternalCatalogItem,
        val matchedMovies: List<VodMovieEntity> = emptyList(),
        val matchedSeries: List<VodSeriesEntity> = emptyList(),
        val isSearchingPlaylists: Boolean = false
    ) : ActiveVodDetail
}

data class CatalogsUiState(
    val selectedServiceId: String? = null,
    val externalShelves: List<ExternalCatalogShelf> = emptyList(),
    val isLoadingExternal: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class VodController(
    private val scope: CoroutineScope,
    private val repository: TiviDeckRepository,
    private val userAgentProvider: () -> String,
    private val onStatus: (String) -> Unit
) {
    val totalMovieCount: StateFlow<Int> = repository.totalMovieCountFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val totalSeriesCount: StateFlow<Int> = repository.totalSeriesCountFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val movieCategories: StateFlow<List<VodCategoryCount>> = repository.movieCategoryCountsFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesCategories: StateFlow<List<VodCategoryCount>> = repository.seriesCategoryCountsFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val serviceCounts: StateFlow<Map<String, Int>> = repository.combinedServiceCountsFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val continueWatchingMovies: StateFlow<List<VodMovieEntity>> = repository.continueWatchingMoviesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatchingSeries: StateFlow<List<VodSeriesEntity>> = repository.continueWatchingSeriesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMovies: StateFlow<List<VodMovieEntity>> = repository.recentMoviesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topRatedMovies: StateFlow<List<VodMovieEntity>> = repository.topRatedMoviesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSeries: StateFlow<List<VodSeriesEntity>> = repository.recentSeriesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topRatedSeries: StateFlow<List<VodSeriesEntity>> = repository.topRatedSeriesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val catalogSources: StateFlow<List<VodCatalogSourceEntity>> = repository.catalogSourcesFlow
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Movies Browse State ---
    private val _movieFilter = MutableStateFlow<VodFilter>(VodFilter.All)
    val movieFilter: StateFlow<VodFilter> = _movieFilter.asStateFlow()

    private val _movieSort = MutableStateFlow(VodSortOrder.RECENT)
    val movieSort: StateFlow<VodSortOrder> = _movieSort.asStateFlow()

    private val _movieSearch = MutableStateFlow("")
    val movieSearch: StateFlow<String> = _movieSearch.asStateFlow()

    val filteredMovies: StateFlow<List<VodMovieEntity>> = combine(
        _movieFilter,
        _movieSort,
        _movieSearch.debounce(180L)
    ) { filter, sort, q -> Triple(filter, sort, q.trim()) }
        .flatMapLatest { (filter, sort, q) ->
            if (q.isNotEmpty()) {
                repository.observeSearchMovies(q, limit = 150)
            } else {
                when (filter) {
                    VodFilter.All -> when (sort) {
                        VodSortOrder.RECENT -> repository.observeMoviesRecent(180)
                        VodSortOrder.TOP_RATED -> repository.observeMoviesTopRated(180)
                        VodSortOrder.YEAR -> repository.observeMoviesByYear(180)
                        VodSortOrder.ALPHABETICAL -> repository.observeMoviesAlphabetical(180)
                    }
                    VodFilter.Favorites -> repository.observeFavoriteMovies()
                    is VodFilter.Category -> repository.observeMoviesByCategory(filter.name, 200)
                    is VodFilter.Service -> repository.observeMoviesByService(filter.serviceId, 200)
                }
            }
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Series Browse State ---
    private val _seriesFilter = MutableStateFlow<VodFilter>(VodFilter.All)
    val seriesFilter: StateFlow<VodFilter> = _seriesFilter.asStateFlow()

    private val _seriesSort = MutableStateFlow(VodSortOrder.RECENT)
    val seriesSort: StateFlow<VodSortOrder> = _seriesSort.asStateFlow()

    private val _seriesSearch = MutableStateFlow("")
    val seriesSearch: StateFlow<String> = _seriesSearch.asStateFlow()

    val filteredSeries: StateFlow<List<VodSeriesEntity>> = combine(
        _seriesFilter,
        _seriesSort,
        _seriesSearch.debounce(180L)
    ) { filter, sort, q -> Triple(filter, sort, q.trim()) }
        .flatMapLatest { (filter, sort, q) ->
            if (q.isNotEmpty()) {
                repository.observeSearchSeries(q, limit = 150)
            } else {
                when (filter) {
                    VodFilter.All -> when (sort) {
                        VodSortOrder.RECENT -> repository.observeSeriesRecent(180)
                        VodSortOrder.TOP_RATED -> repository.observeSeriesTopRated(180)
                        VodSortOrder.YEAR -> repository.observeSeriesByYear(180)
                        VodSortOrder.ALPHABETICAL -> repository.observeSeriesAlphabetical(180)
                    }
                    VodFilter.Favorites -> repository.observeFavoriteSeries()
                    is VodFilter.Category -> repository.observeSeriesByCategory(filter.name, 200)
                    is VodFilter.Service -> repository.observeSeriesByService(filter.serviceId, 200)
                }
            }
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Catalogs & Streaming Service Hub State ---
    private val _catalogsState = MutableStateFlow(CatalogsUiState())
    val catalogsState: StateFlow<CatalogsUiState> = _catalogsState.asStateFlow()

    val selectedServiceMovies: StateFlow<List<VodMovieEntity>> = _catalogsState
        .flatMapLatest { st ->
            val sid = st.selectedServiceId
            if (sid.isNullOrBlank()) repository.observeMoviesRecent(0)
            else repository.observeMoviesByService(sid, limit = 80)
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedServiceSeries: StateFlow<List<VodSeriesEntity>> = _catalogsState
        .flatMapLatest { st ->
            val sid = st.selectedServiceId
            if (sid.isNullOrBlank()) repository.observeSeriesRecent(0)
            else repository.observeSeriesByService(sid, limit = 80)
        }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active Detail Overlay ---
    private val _activeDetail = MutableStateFlow<ActiveVodDetail?>(null)
    val activeDetail: StateFlow<ActiveVodDetail?> = _activeDetail.asStateFlow()

    private var externalLoadJob: Job? = null
    private var detailJob: Job? = null

    init {
        scope.launch {
            catalogSources.collect { sources ->
                if (sources.isNotEmpty()) {
                    refreshExternalCatalogs(sources)
                } else {
                    _catalogsState.update { it.copy(externalShelves = emptyList(), isLoadingExternal = false) }
                }
            }
        }
    }

    fun selectMovieFilter(filter: VodFilter) {
        _movieFilter.value = filter
    }

    fun selectMovieSort(sort: VodSortOrder) {
        _movieSort.value = sort
    }

    fun updateMovieSearch(q: String) {
        _movieSearch.value = q
    }

    fun selectSeriesFilter(filter: VodFilter) {
        _seriesFilter.value = filter
    }

    fun selectSeriesSort(sort: VodSortOrder) {
        _seriesSort.value = sort
    }

    fun updateSeriesSearch(q: String) {
        _seriesSearch.value = q
    }

    fun selectStreamingService(serviceId: String?) {
        _catalogsState.update { it.copy(selectedServiceId = serviceId) }
    }

    fun openMovieDetail(movie: VodMovieEntity) {
        detailJob?.cancel()
        _activeDetail.value = ActiveVodDetail.Movie(movie = movie, isLoadingInfo = movie.plot.isBlank())
        detailJob = scope.launch {
            val enriched = repository.enrichMovieDetail(movie, userAgentProvider())
            val current = _activeDetail.value
            if (current is ActiveVodDetail.Movie && current.movie.id == movie.id) {
                _activeDetail.value = ActiveVodDetail.Movie(movie = enriched, isLoadingInfo = false)
            }
        }
    }

    fun openSeriesDetail(series: VodSeriesEntity, forceRefresh: Boolean = false) {
        detailJob?.cancel()
        _activeDetail.value = ActiveVodDetail.Series(
            series = series,
            episodes = emptyList(),
            selectedSeason = 1,
            isLoadingEpisodes = true
        )
        detailJob = scope.launch {
            val (enrichedSeries, episodes) = repository.loadSeriesEpisodes(
                series = series,
                userAgent = userAgentProvider(),
                forceRefresh = forceRefresh
            )
            val firstSeason = episodes.minOfOrNull { it.seasonNumber } ?: 1
            val current = _activeDetail.value
            if (current is ActiveVodDetail.Series && current.series.id == series.id) {
                _activeDetail.value = ActiveVodDetail.Series(
                    series = enrichedSeries,
                    episodes = episodes,
                    selectedSeason = firstSeason,
                    isLoadingEpisodes = false
                )
            }
        }
    }

    fun selectSeriesSeason(seasonNumber: Int) {
        _activeDetail.update { current ->
            if (current is ActiveVodDetail.Series) current.copy(selectedSeason = seasonNumber) else current
        }
    }

    fun openExternalCatalogItem(item: ExternalCatalogItem) {
        detailJob?.cancel()
        _activeDetail.value = ActiveVodDetail.ExternalItem(
            item = item,
            isSearchingPlaylists = true
        )
        detailJob = scope.launch {
            val cleanQuery = item.title.trim()
            val matchedMovies = if (item.type == "movie") {
                repository.searchPlaylistMovieOnce(cleanQuery)
            } else {
                emptyList()
            }
            val matchedSeries = if (item.type == "series") {
                repository.searchPlaylistSeriesOnce(cleanQuery)
            } else {
                emptyList()
            }
            val current = _activeDetail.value
            if (current is ActiveVodDetail.ExternalItem && current.item.id == item.id) {
                _activeDetail.value = current.copy(
                    matchedMovies = matchedMovies,
                    matchedSeries = matchedSeries,
                    isSearchingPlaylists = false
                )
            }
        }
    }

    fun closeDetail() {
        detailJob?.cancel()
        _activeDetail.value = null
    }

    fun toggleMovieFavorite(movie: VodMovieEntity) {
        scope.launch {
            repository.toggleMovieFavorite(movie)
            val nextFav = !movie.isFavorite
            _activeDetail.update { current ->
                if (current is ActiveVodDetail.Movie && current.movie.id == movie.id) {
                    current.copy(movie = current.movie.copy(isFavorite = nextFav))
                } else current
            }
            onStatus(if (nextFav) "Added \"${movie.title}\" to My List" else "Removed from My List")
        }
    }

    fun toggleSeriesFavorite(series: VodSeriesEntity) {
        scope.launch {
            repository.toggleSeriesFavorite(series)
            val nextFav = !series.isFavorite
            _activeDetail.update { current ->
                if (current is ActiveVodDetail.Series && current.series.id == series.id) {
                    current.copy(series = current.series.copy(isFavorite = nextFav))
                } else current
            }
            onStatus(if (nextFav) "Added \"${series.title}\" to My List" else "Removed from My List")
        }
    }

    fun addCinemetaCatalogPreset() {
        addCatalogSource(
            name = StremioCatalogClient.CINEMETA_NAME,
            manifestUrl = StremioCatalogClient.CINEMETA_MANIFEST_URL
        )
    }

    fun addCatalogSource(name: String, manifestUrl: String) {
        scope.launch {
            _catalogsState.update { it.copy(isLoadingExternal = true) }
            val result = repository.addCatalogSource(name, manifestUrl)
            result.fold(
                onSuccess = { addedName ->
                    onStatus("Connected catalog \"$addedName\"")
                },
                onFailure = { err ->
                    _catalogsState.update { it.copy(isLoadingExternal = false) }
                    onStatus("Catalog error: ${err.message}")
                }
            )
        }
    }

    fun removeCatalogSource(source: VodCatalogSourceEntity) {
        scope.launch {
            repository.removeCatalogSource(source.id)
            onStatus("Removed catalog \"${source.name}\"")
        }
    }

    fun refreshExternalCatalogs(sources: List<VodCatalogSourceEntity> = catalogSources.value) {
        if (sources.isEmpty()) return
        externalLoadJob?.cancel()
        externalLoadJob = scope.launch {
            _catalogsState.update { it.copy(isLoadingExternal = true) }
            val shelves = repository.fetchExternalCatalogShelves(sources)
            _catalogsState.update {
                it.copy(
                    externalShelves = shelves,
                    isLoadingExternal = false
                )
            }
        }
    }
}
