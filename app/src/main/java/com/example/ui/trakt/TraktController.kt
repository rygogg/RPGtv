package com.example.ui.trakt

import com.example.data.trakt.DeviceTokenPollResult
import com.example.data.trakt.TraktApiClient
import com.example.data.trakt.TraktDeviceCode
import com.example.data.trakt.TraktMediaItem
import com.example.data.trakt.TraktMediaType
import com.example.data.trakt.TraktSession
import com.example.data.trakt.TraktTokenStore
import com.example.data.trakt.TraktUpNextShow
import com.example.data.trakt.TraktUserStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TraktTab(val label: String) {
    UP_NEXT("Up Next"),
    WATCHLIST("Watchlist"),
    HISTORY("History"),
    DISCOVER("Search")
}

data class TraktUiState(
    val isApiConfigured: Boolean = false,
    val selectedTab: TraktTab = TraktTab.UP_NEXT,
    val mediaTypeFilter: TraktMediaType? = null, // null = All
    val isLoading: Boolean = false,
    val isPollingAuth: Boolean = false,
    val pendingDeviceCode: TraktDeviceCode? = null,
    val authError: String? = null,
    val stats: TraktUserStats = TraktUserStats(),
    val upNextShows: List<TraktUpNextShow> = emptyList(),
    val watchlist: List<TraktMediaItem> = emptyList(),
    val history: List<TraktMediaItem> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<TraktMediaItem> = emptyList(),
    val trendingItems: List<TraktMediaItem> = emptyList(),
    val activeScrobbleItem: TraktMediaItem? = null
)

class TraktController(
    private val scope: CoroutineScope,
    private val api: TraktApiClient,
    private val tokenStore: TraktTokenStore,
    private val onStatus: (String) -> Unit
) {
    val session: StateFlow<TraktSession> = tokenStore.sessionFlow.stateIn(
        scope,
        SharingStarted.WhileSubscribed(5000),
        TraktSession()
    )

    private val _uiState = MutableStateFlow(TraktUiState(isApiConfigured = api.isConfigured()))
    val uiState: StateFlow<TraktUiState> = _uiState.asStateFlow()

    private var devicePollJob: Job? = null
    private var searchJob: Job? = null

    init {
        scope.launch {
            tokenStore.sessionFlow.collect { sess ->
                if (sess.isConnected && _uiState.value.watchlist.isEmpty() && _uiState.value.history.isEmpty()) {
                    syncAllUserData()
                }
            }
        }
        if (api.isConfigured()) {
            loadTrending()
        }
    }

    fun selectTab(tab: TraktTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == TraktTab.DISCOVER && _uiState.value.trendingItems.isEmpty() && api.isConfigured()) {
            loadTrending()
        }
    }

    fun setMediaTypeFilter(type: TraktMediaType?) {
        _uiState.update { it.copy(mediaTypeFilter = type) }
    }

    fun startDeviceAuth() {
        devicePollJob?.cancel()
        scope.launch {
            _uiState.update { it.copy(authError = null, isPollingAuth = true) }
            val result = api.requestDeviceCode()
            result.fold(
                onSuccess = { code ->
                    _uiState.update { it.copy(pendingDeviceCode = code, isPollingAuth = true) }
                    beginPollingDeviceToken(code)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isPollingAuth = false,
                            authError = err.message ?: "Unable to start Trakt activation."
                        )
                    }
                }
            )
        }
    }

    fun cancelDeviceAuth() {
        devicePollJob?.cancel()
        _uiState.update { it.copy(pendingDeviceCode = null, isPollingAuth = false, authError = null) }
    }

    private fun beginPollingDeviceToken(code: TraktDeviceCode) {
        devicePollJob?.cancel()
        devicePollJob = scope.launch {
            var intervalMs = code.intervalSec * 1000L
            val deadlineMs = code.createdAtMs + code.expiresInSec * 1000L
            while (isActive && System.currentTimeMillis() < deadlineMs) {
                delay(intervalMs)
                when (val poll = api.pollDeviceToken(code.deviceCode)) {
                    is DeviceTokenPollResult.Authorized -> {
                        _uiState.update {
                            it.copy(
                                pendingDeviceCode = null,
                                isPollingAuth = false,
                                authError = null
                            )
                        }
                        onStatus("Connected to Trakt! Syncing your shows & movies...")
                        syncAllUserData()
                        return@launch
                    }
                    DeviceTokenPollResult.Pending -> Unit
                    DeviceTokenPollResult.SlowDown -> intervalMs += 2000L
                    is DeviceTokenPollResult.Failed -> {
                        _uiState.update {
                            it.copy(
                                pendingDeviceCode = null,
                                isPollingAuth = false,
                                authError = poll.message
                            )
                        }
                        return@launch
                    }
                }
            }
            _uiState.update {
                it.copy(
                    pendingDeviceCode = null,
                    isPollingAuth = false,
                    authError = "Activation code expired. Tap Connect to generate a new code."
                )
            }
        }
    }

    fun disconnect() {
        devicePollJob?.cancel()
        scope.launch {
            api.disconnect()
            _uiState.update {
                it.copy(
                    stats = TraktUserStats(),
                    upNextShows = emptyList(),
                    watchlist = emptyList(),
                    history = emptyList(),
                    activeScrobbleItem = null,
                    pendingDeviceCode = null,
                    isPollingAuth = false
                )
            }
            onStatus("Disconnected from Trakt")
        }
    }

    fun setAutoScrobble(enabled: Boolean) {
        scope.launch { tokenStore.setAutoScrobble(enabled) }
    }

    fun syncAllUserData() {
        scope.launch {
            if (!tokenStore.getSessionOnce().isConnected) return@launch
            _uiState.update { it.copy(isLoading = true) }
            val stats = api.fetchUserStats().getOrDefault(_uiState.value.stats)
            val upNext = api.fetchUpNextShows().getOrDefault(_uiState.value.upNextShows)
            val watchlist = api.fetchWatchlist().getOrDefault(_uiState.value.watchlist)
            val history = api.fetchHistory().getOrDefault(_uiState.value.history)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    stats = stats,
                    upNextShows = upNext,
                    watchlist = watchlist,
                    history = history
                )
            }
        }
    }

    fun loadTrending() {
        scope.launch {
            val items = api.fetchTrending().getOrDefault(emptyList())
            _uiState.update { it.copy(trendingItems = items) }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList()) }
            return
        }
        searchJob = scope.launch {
            delay(350L)
            _uiState.update { it.copy(isLoading = true) }
            val res = api.searchCatalog(query)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    searchResults = res.getOrDefault(emptyList())
                )
            }
        }
    }

    fun markUpNextEpisodeWatched(upNext: TraktUpNextShow) {
        scope.launch {
            val res = api.markEpisodeWatched(upNext.nextEpisodeTraktId)
            res.fold(
                onSuccess = {
                    onStatus("Marked ${upNext.show.title} S${upNext.nextSeason}E${upNext.nextEpisodeNumber} watched")
                    syncAllUserData()
                },
                onFailure = { onStatus("Trakt sync error: ${it.message}") }
            )
        }
    }

    fun markItemWatched(item: TraktMediaItem) {
        scope.launch {
            val res = api.markWatched(item)
            res.fold(
                onSuccess = {
                    onStatus("Added \"${item.title}\" to Trakt watched history")
                    syncAllUserData()
                },
                onFailure = { onStatus("Trakt error: ${it.message}") }
            )
        }
    }

    fun toggleWatchlist(item: TraktMediaItem) {
        val inWatchlist = _uiState.value.watchlist.any { it.ids.trakt == item.ids.trakt && it.type == item.type }
        scope.launch {
            val res = if (inWatchlist) api.removeFromWatchlist(item) else api.addToWatchlist(item)
            res.fold(
                onSuccess = {
                    onStatus(
                        if (inWatchlist) "Removed \"${item.title}\" from Trakt Watchlist"
                        else "Added \"${item.title}\" to Trakt Watchlist"
                    )
                    syncAllUserData()
                },
                onFailure = { onStatus("Trakt error: ${it.message}") }
            )
        }
    }

    fun removeFromHistory(item: TraktMediaItem) {
        if (item.historyEntryId <= 0L) return
        scope.launch {
            val res = api.removeHistoryEntry(item.historyEntryId)
            res.fold(
                onSuccess = {
                    onStatus("Removed \"${item.title}\" from history")
                    syncAllUserData()
                },
                onFailure = { onStatus("Trakt error: ${it.message}") }
            )
        }
    }

    /**
     * Automatically looks up a currently playing program title on Trakt and starts a scrobble
     * session when Auto-Scrobble is enabled and the user is connected.
     */
    fun onPlaybackStarted(programTitle: String) {
        scope.launch {
            val sess = tokenStore.getSessionOnce()
            if (!sess.isConnected || !sess.autoScrobble || !api.isConfigured()) return@launch
            val clean = cleanProgramTitle(programTitle)
            if (clean.length < 3) return@launch
            val found = api.searchCatalog(clean).getOrDefault(emptyList()).firstOrNull() ?: return@launch
            _uiState.update { it.copy(activeScrobbleItem = found) }
            api.scrobble("start", found, progressPercent = 1f)
        }
    }

    fun onPlaybackPaused(progressPercent: Float) {
        val item = _uiState.value.activeScrobbleItem ?: return
        scope.launch {
            if (!tokenStore.getSessionOnce().isConnected) return@launch
            api.scrobble("pause", item, progressPercent)
        }
    }

    fun onPlaybackStopped(progressPercent: Float) {
        val item = _uiState.value.activeScrobbleItem ?: return
        _uiState.update { it.copy(activeScrobbleItem = null) }
        scope.launch {
            if (!tokenStore.getSessionOnce().isConnected) return@launch
            api.scrobble("stop", item, progressPercent)
            if (progressPercent >= 80f) {
                syncAllUserData()
            }
        }
    }

    fun manualScrobbleCurrentProgram(programTitle: String, progressPercent: Float) {
        scope.launch {
            val sess = tokenStore.getSessionOnce()
            if (!sess.isConnected) {
                onStatus("Connect your Trakt account in the Trakt tab to scrobble")
                return@launch
            }
            val clean = cleanProgramTitle(programTitle)
            val match = api.searchCatalog(clean).getOrDefault(emptyList()).firstOrNull()
            if (match == null) {
                onStatus("No exact Trakt show/movie match found for \"$clean\"")
                return@launch
            }
            _uiState.update { it.copy(activeScrobbleItem = match) }
            val res = api.scrobble("start", match, progressPercent)
            res.fold(
                onSuccess = { onStatus("Scrobbling \"${match.title}\" to Trakt") },
                onFailure = { onStatus("Trakt scrobble error: ${it.message}") }
            )
        }
    }

    private fun cleanProgramTitle(raw: String): String {
        return raw
            .replace(Regex("""\([^)]*\)"""), "")
            .replace(Regex("""\[[^\]]*]"""), "")
            .replace(Regex("""\b(4K|UHD|FHD|HD|SD|LIVE|CATCH-UP|REPLAY)\b""", RegexOption.IGNORE_CASE), "")
            .trim()
    }
}
