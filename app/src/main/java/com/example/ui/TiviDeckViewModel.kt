package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TiviDeckRepository
import com.example.data.local.AppSettings
import com.example.data.local.AspectRatioMode
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgDensity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.EpgSourceEntity
import com.example.data.local.FinalResultPosition
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.GroupCount
import com.example.data.local.PlaylistEntity
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SportsStreamFailoverMode
import com.example.data.local.TiviDeckDatabase
import com.example.data.local.VodEpisodeEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.parser.M3uParser
import com.example.data.sports.ChannelMatcher
import com.example.data.sports.CollegeConference
import com.example.data.sports.CollegeSportDirectory
import com.example.data.sports.CollegeTeamInfo
import com.example.data.sports.EventPhase
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.LeagueStandings
import com.example.data.sports.LiveAlertKind
import com.example.data.sports.LiveScoreAlert
import com.example.data.sports.MatchCentreDetail
import com.example.data.sports.SportCategory
import com.example.data.sports.SportEvent
import com.example.data.sports.SportsCatalog
import com.example.data.sports.SportsHubTab
import com.example.data.sports.TeamScheduleDetail
import com.example.data.trakt.TraktApiClient
import com.example.data.trakt.TraktTokenStore
import com.example.data.updater.ApkUpdateInstaller
import com.example.data.updater.AppUpdateInfo
import com.example.data.updater.GitHubUpdateChecker
import com.example.data.updater.LaunchInstallResult
import com.example.data.updater.UpdateInstallState
import com.example.ui.theme.AccentPreset
import java.io.File
import com.example.ui.trakt.TraktController
import com.example.ui.vod.VodController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class PlaybackSession(
    val channel: ChannelEntity,
    val streamUrl: String,
    val programTitle: String,
    val programSubtitle: String = "",
    val isCatchup: Boolean = false,
    val isVod: Boolean = false,
    val vodMovieId: Long? = null,
    val vodSeriesId: Long? = null,
    val vodEpisodeId: Long? = null,
    val resumePositionMs: Long = 0L,
    val associatedEvent: SportEvent? = null
)

data class DaySlot(
    val dayOffset: Int, // -1 (Yesterday) .. +6
    val dateKey: String, // yyyyMMdd
    val shortLabel: String, // "Yest", "Today", "Mon"
    val dayNumber: String // "20"
)

enum class ChannelGroupFilterType {
    ALL,
    FAVORITES,
    RECENT,
    SPORTS_ONLY,
    CATCHUP_ONLY,
    PLAYLIST,
    CATEGORY
}

data class ChannelGroupFilter(
    val type: ChannelGroupFilterType,
    val label: String,
    val value: String = ""
)

data class SportsUiState(
    val activeTab: SportsHubTab = SportsHubTab.FOR_YOU,
    val selectedDayOffset: Int = 0,
    val selectedCategory: SportCategory = SportCategory.ALL,
    val selectedLeagueId: String? = null,
    val onlyMatchedChannels: Boolean = false,
    val onlyLiveNow: Boolean = false,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val events: List<SportEvent> = emptyList(),
    val allEnrichedEvents: List<SportEvent> = emptyList(),
    val activeMatchCentre: MatchCentreDetail? = null,
    val isLoadingMatchCentre: Boolean = false,
    val selectedStandingsLeagueId: String = "nba",
    val activeStandings: LeagueStandings? = null,
    val isLoadingStandings: Boolean = false,
    val selectedCollegeLeagueId: String = "cfb",
    val collegeDirectory: CollegeSportDirectory? = null,
    val isLoadingCollegeDirectory: Boolean = false,
    val selectedCollegeConference: CollegeConference? = null,
    val collegeConferenceTeams: List<CollegeTeamInfo> = emptyList(),
    val isLoadingCollegeTeams: Boolean = false,
    val collegeConferenceEvents: List<SportEvent> = emptyList(),
    val isLoadingCollegeConfEvents: Boolean = false,
    val activeTeamSchedule: TeamScheduleDetail? = null,
    val isLoadingTeamSchedule: Boolean = false,
    val manualChannelSearchResults: List<ChannelEntity> = emptyList(),
    val isSearchingManualChannels: Boolean = false
)

private data class SportsMatchingInputs(
    val channels: List<ChannelEntity>,
    val epg: List<EpgProgramEntity>,
    val followed: List<FollowedSportsItemEntity>,
    val settings: AppSettings
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class TiviDeckViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TiviDeckDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    val repository = TiviDeckRepository(db, settingsStore)

    private val traktTokenStore = TraktTokenStore(application)
    private val traktApiClient = TraktApiClient(repository.httpClient, traktTokenStore)
    val trakt: TraktController by lazy {
        TraktController(
            scope = viewModelScope,
            api = traktApiClient,
            tokenStore = traktTokenStore,
            onStatus = { _statusMessage.value = it }
        )
    }

    val vod: VodController by lazy {
        VodController(
            scope = viewModelScope,
            repository = repository,
            userAgentProvider = { settings.value.customUserAgent },
            onStatus = { _statusMessage.value = it }
        )
    }

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlistsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val epgSources: StateFlow<List<EpgSourceEntity>> = repository.epgSourcesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val totalChannelCount: StateFlow<Int> = repository.totalChannelCountFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        0
    )

    val groupCounts: StateFlow<List<GroupCount>> = repository.groupCountsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    // Bounded SQL-backed channels for Multiview picker & fallback (never loads 30k rows at once)
    val quickChannels: StateFlow<List<ChannelEntity>> = repository.observeChannelsAll(limit = 300).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    // Bounded SQL-backed sports/broadcast channels (instant, never scans full playlist in Kotlin)
    val sportsChannels: StateFlow<List<ChannelEntity>> = repository.sportsChannelsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val followedSports: StateFlow<List<FollowedSportsItemEntity>> = repository.followedSportsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val scheduledRecordings: StateFlow<List<ScheduledRecordingEntity>> = repository.recordingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val epgWindowStartMs = System.currentTimeMillis() - 4L * 3_600_000L
    private val epgWindowEndMs = System.currentTimeMillis() + 14L * 3_600_000L

    val epgPrograms: StateFlow<List<EpgProgramEntity>> =
        repository.observeEpgWindow(epgWindowStartMs, epgWindowEndMs).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    // Pre-grouped EPG map built off the main thread so TvGuide never stutters
    val epgByTvgId: StateFlow<Map<String, List<EpgProgramEntity>>> =
        epgPrograms
            .map { list -> list.groupBy { it.tvgId.lowercase(Locale.US) } }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // TV Guide filtering state — backed directly by SQL queries (smooth even with 40,000+ channels)
    private val _selectedGroupFilter = MutableStateFlow(
        ChannelGroupFilter(ChannelGroupFilterType.ALL, "All Channels")
    )
    val selectedGroupFilter: StateFlow<ChannelGroupFilter> = _selectedGroupFilter.asStateFlow()

    private val _tvSearchQuery = MutableStateFlow("")
    val tvSearchQuery: StateFlow<String> = _tvSearchQuery.asStateFlow()

    val filteredChannels: StateFlow<List<ChannelEntity>> = combine(
        _selectedGroupFilter,
        _tvSearchQuery.debounce(160L)
    ) { filter, query -> filter to query.trim() }
        .flatMapLatest { (filter, q) ->
            if (q.isNotEmpty()) {
                repository.observeSearchChannels(q, limit = 300)
            } else {
                when (filter.type) {
                    ChannelGroupFilterType.ALL -> repository.observeChannelsAll(limit = 400)
                    ChannelGroupFilterType.FAVORITES -> repository.favoriteChannelsFlow
                    ChannelGroupFilterType.RECENT -> repository.recentChannelsFlow
                    ChannelGroupFilterType.SPORTS_ONLY -> repository.sportsChannelsFlow
                    ChannelGroupFilterType.CATCHUP_ONLY -> repository.observeCatchupChannels(limit = 400)
                    ChannelGroupFilterType.PLAYLIST -> {
                        val pid = filter.value.toLongOrNull() ?: -1L
                        repository.observeChannelsByPlaylist(pid, limit = 400)
                    }
                    ChannelGroupFilterType.CATEGORY -> repository.observeChannelsByGroup(filter.value, limit = 400)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Playback & Multiview
    private val _activePlayback = MutableStateFlow<PlaybackSession?>(null)
    val activePlayback: StateFlow<PlaybackSession?> = _activePlayback.asStateFlow()

    private val _multiviewSlots = MutableStateFlow<List<ChannelEntity>>(emptyList())
    val multiviewSlots: StateFlow<List<ChannelEntity>> = _multiviewSlots.asStateFlow()

    private val _activeMultiviewAudioIndex = MutableStateFlow(0)
    val activeMultiviewAudioIndex: StateFlow<Int> = _activeMultiviewAudioIndex.asStateFlow()

    // Sports Hub state — runs channel matching strictly on Dispatchers.Default!
    val daySlots: List<DaySlot> = buildDaySlots()

    private val _rawSportsEvents = MutableStateFlow<List<SportEvent>>(emptyList())
    private val _sportsUiState = MutableStateFlow(SportsUiState())
    private val sportsMatchingInputs = combine(
        sportsChannels,
        epgPrograms,
        followedSports,
        settings
    ) { channels, epg, followed, appSettings ->
        SportsMatchingInputs(channels, epg, followed, appSettings)
    }

    val sportsUiState: StateFlow<SportsUiState> = combine(
        _sportsUiState,
        _rawSportsEvents,
        sportsMatchingInputs
    ) { ui, rawEvents, inputs ->
        val channels = inputs.channels
        val epg = inputs.epg
        val followed = inputs.followed
        val appSettings = inputs.settings

        val followedIds = followed.map { it.id }.toHashSet()
        val matchOptions = ChannelMatcher.SportsMatchOptions(
            countryPriorityCodes = appSettings.channelCountryCodes,
            sportsChannelGroup = appSettings.sportsChannelGroup,
            preferredVersion = appSettings.preferredStreamVersion,
            includeHiddenCategories = appSettings.includeHiddenCategoriesInSports
        )
        val matchIndex = if (rawEvents.isNotEmpty() && channels.isNotEmpty()) {
            ChannelMatcher.buildIndex(channels, epg, matchOptions)
        } else {
            null
        }
        val hiddenSports = appSettings.hiddenSportsSet
        val hiddenLeagues = appSettings.hiddenLeaguesSet

        val enriched = rawEvents.map { ev ->
            val awayFollowKey = "team:${ev.leagueId}:${ev.away.id}"
            val homeFollowKey = "team:${ev.leagueId}:${ev.home.id}"
            val leagueFollowKey = "league:${ev.leagueId}"
            val isFollowed = followedIds.contains(awayFollowKey) ||
                followedIds.contains(homeFollowKey) ||
                followedIds.contains(leagueFollowKey)
            val matches = if (matchIndex != null) {
                ChannelMatcher.matchEventWithIndex(ev, matchIndex)
            } else {
                emptyList()
            }
            ev.copy(matchedStreams = matches, isFollowed = isFollowed)
        }.filter { ev ->
            // IPTV Deck rule: Hidden sports and leagues stay out of Sports, except teams and competitions you follow
            ev.isFollowed || !SportsCatalog.isLeagueHidden(ev.leagueId, hiddenSports, hiddenLeagues)
        }

        val sortedAll = enriched.sortedWith(
            compareByDescending<SportEvent> { it.isFollowed }
                .thenBy { phaseSortOrder(it.phase) }
                .thenByDescending { it.isUsaNationalMatch }
                .thenByDescending { it.matchedStreams.isNotEmpty() }
                .thenBy { it.startTimeMs }
        )

        val q = ui.searchQuery.trim().lowercase(Locale.US)
        val requireMatched = ui.onlyMatchedChannels || appSettings.myChannelsOnly
        val filtered = sortedAll.filter { ev ->
            if (ui.selectedCategory == SportCategory.FOLLOWING && !ev.isFollowed) return@filter false
            if (requireMatched && ev.matchedStreams.isEmpty()) return@filter false
            if (ui.onlyLiveNow && ev.phase != EventPhase.LIVE) return@filter false
            if (q.isNotEmpty()) {
                val hay = "${ev.name} ${ev.away.name} ${ev.home.name} ${ev.leagueName} ${ev.broadcasts.joinToString(" ")}".lowercase(Locale.US)
                if (!hay.contains(q)) return@filter false
            }
            true
        }

        val effectiveAll = if (appSettings.myChannelsOnly) {
            sortedAll.filter { it.matchedStreams.isNotEmpty() }
        } else {
            sortedAll
        }

        ui.copy(events = filtered, allEnrichedEvents = effectiveAll)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SportsUiState())

    // Live score alert popups for Sports Mode in Player
    private val _liveScoreAlert = MutableStateFlow<LiveScoreAlert?>(null)
    val liveScoreAlert: StateFlow<LiveScoreAlert?> = _liveScoreAlert.asStateFlow()
    private val previousScoresByEventId = mutableMapOf<String, String>()
    private val previousPhasesByEventId = mutableMapOf<String, EventPhase>()
    private val remindedStartEventIds = mutableSetOf<String>()

    // Transient UI status messages
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isPlaylistBusy = MutableStateFlow(false)
    val isPlaylistBusy: StateFlow<Boolean> = _isPlaylistBusy.asStateFlow()

    private val updateChecker = GitHubUpdateChecker(repository.httpClient)
    private val apkUpdateInstaller = ApkUpdateInstaller(repository.httpClient)
    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _updateInstallState = MutableStateFlow<UpdateInstallState>(UpdateInstallState.Idle)
    val updateInstallState: StateFlow<UpdateInstallState> = _updateInstallState.asStateFlow()

    private var updateDownloadJob: Job? = null

    private var sportsFetchJob: Job? = null
    private var standingsFetchJob: Job? = null
    private var collegeDirJob: Job? = null
    private var collegeConfJob: Job? = null
    private var teamScheduleJob: Job? = null
    private var manualChannelSearchJob: Job? = null
    private var livePollJob: Job? = null
    private var backgroundEpgJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureStarterPlaylistIfEmpty()
            val initialChannels = repository.getFirstVisibleChannelsOnce(limit = 4)
            if (_multiviewSlots.value.isEmpty() && initialChannels.size >= 2) {
                _multiviewSlots.value = initialChannels.take(2)
            }
            val currentSettings = settingsStore.settingsFlow.first()
            if (currentSettings.autoCheckUpdates) {
                checkForAppUpdates(userInitiated = false)
            }
            if (currentSettings.turnOnLastChannelOnStart) {
                repository.getLastWatchedChannelOnce()?.let { lastCh ->
                    playLiveChannel(lastCh)
                }
            }
        }
        loadSportsForCurrentSelection(forceRefresh = false)
        startLiveScorePolling()
    }

    private fun buildDaySlots(): List<DaySlot> {
        val keyFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dowFmt = SimpleDateFormat("EEE", Locale.US)
        val dayFmt = SimpleDateFormat("d", Locale.US)
        return (-1..6).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, offset)
            val label = when (offset) {
                -1 -> "Yest"
                0 -> "Today"
                1 -> "Tmrw"
                else -> dowFmt.format(cal.time)
            }
            DaySlot(
                dayOffset = offset,
                dateKey = keyFmt.format(cal.time),
                shortLabel = label,
                dayNumber = dayFmt.format(cal.time)
            )
        }
    }

    private fun phaseSortOrder(phase: EventPhase): Int = when (phase) {
        EventPhase.LIVE -> 0
        EventPhase.UPCOMING -> 1
        EventPhase.FINAL -> 2
    }

    // --- TV Guide & Channel Actions ---

    fun selectGroupFilter(filter: ChannelGroupFilter) {
        _selectedGroupFilter.value = filter
    }

    fun updateTvSearchQuery(query: String) {
        _tvSearchQuery.value = query
    }

    fun toggleChannelFavorite(channel: ChannelEntity) {
        viewModelScope.launch { repository.toggleFavorite(channel) }
    }

    fun hideChannel(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.hideChannel(channel.id)
            _statusMessage.value = "Hidden ${channel.name}"
        }
    }

    fun playLiveChannel(channel: ChannelEntity, programTitle: String = "", associatedEvent: SportEvent? = null) {
        viewModelScope.launch { repository.markChannelWatched(channel.id) }
        val resolvedTitle = programTitle.ifBlank { channel.name }
        _activePlayback.value = PlaybackSession(
            channel = channel,
            streamUrl = channel.streamUrl,
            programTitle = resolvedTitle,
            programSubtitle = "${channel.groupTitle} • ${channel.qualityTag}",
            isCatchup = false,
            associatedEvent = associatedEvent
        )
        trakt.onPlaybackStarted(resolvedTitle)
    }

    fun playCatchupProgram(channel: ChannelEntity, program: EpgProgramEntity) {
        val catchupUrl = M3uParser.buildCatchupUrl(channel, program.startTimeMs, program.endTimeMs)
        viewModelScope.launch { repository.markChannelWatched(channel.id) }
        _activePlayback.value = PlaybackSession(
            channel = channel,
            streamUrl = catchupUrl,
            programTitle = program.title,
            programSubtitle = "Catch-up TV • ${channel.name}",
            isCatchup = true,
            associatedEvent = null
        )
        trakt.onPlaybackStarted(program.title)
    }

    fun playVodMovie(movie: VodMovieEntity, startFromBeginning: Boolean = false) {
        val resumeMs = if (startFromBeginning) 0L else movie.resumePositionMs
        val subtitleParts = buildList {
            if (movie.year.isNotBlank()) add(movie.year)
            add(movie.categoryName)
            if (movie.playlistName.isNotBlank()) add(movie.playlistName)
        }
        val syntheticChannel = ChannelEntity(
            id = -movie.id,
            playlistId = movie.playlistId,
            playlistName = movie.playlistName,
            name = movie.title,
            streamUrl = movie.streamUrl,
            logoUrl = movie.posterUrl,
            groupTitle = movie.categoryName,
            qualityTag = movie.qualityTag,
            isFavorite = movie.isFavorite
        )
        _activePlayback.value = PlaybackSession(
            channel = syntheticChannel,
            streamUrl = movie.streamUrl,
            programTitle = movie.title,
            programSubtitle = subtitleParts.joinToString(" • "),
            isCatchup = false,
            isVod = true,
            vodMovieId = movie.id,
            resumePositionMs = resumeMs
        )
        viewModelScope.launch {
            repository.saveMovieProgress(movie.id, resumeMs, movie.durationMs)
        }
        trakt.onPlaybackStarted(movie.title)
    }

    fun playVodEpisode(
        series: VodSeriesEntity,
        episode: VodEpisodeEntity,
        startFromBeginning: Boolean = false
    ) {
        val resumeMs = if (startFromBeginning) 0L else episode.resumePositionMs
        val code = "S${episode.seasonNumber.toString().padStart(2, '0')}E${episode.episodeNumber.toString().padStart(2, '0')}"
        val syntheticChannel = ChannelEntity(
            id = -episode.id,
            playlistId = series.playlistId,
            playlistName = series.playlistName,
            name = series.title,
            streamUrl = episode.streamUrl,
            logoUrl = episode.stillUrl.ifBlank { series.posterUrl },
            groupTitle = series.categoryName,
            qualityTag = "HD",
            isFavorite = series.isFavorite
        )
        _activePlayback.value = PlaybackSession(
            channel = syntheticChannel,
            streamUrl = episode.streamUrl,
            programTitle = "${series.title} • $code",
            programSubtitle = episode.title,
            isCatchup = false,
            isVod = true,
            vodSeriesId = series.id,
            vodEpisodeId = episode.id,
            resumePositionMs = resumeMs
        )
        viewModelScope.launch {
            repository.saveEpisodeProgress(series.id, episode.id, resumeMs, episode.durationMs)
        }
        trakt.onPlaybackStarted("${series.title} $code")
    }

    fun closePlayer(progressPercent: Float = 0f, positionMs: Long = 0L, durationMs: Long = 0L) {
        val session = _activePlayback.value
        if (session != null && session.isVod) {
            viewModelScope.launch {
                val savePos = if (durationMs > 0L && positionMs > (durationMs * 0.94f).toLong()) 0L else positionMs
                session.vodMovieId?.let { movieId ->
                    repository.saveMovieProgress(movieId, savePos, durationMs)
                }
                val sid = session.vodSeriesId
                val eid = session.vodEpisodeId
                if (sid != null && eid != null) {
                    repository.saveEpisodeProgress(sid, eid, savePos, durationMs)
                }
            }
        }
        trakt.onPlaybackStopped(progressPercent)
        _activePlayback.value = null
    }

    fun tuneAdjacentChannel(delta: Int) {
        val session = _activePlayback.value ?: return
        if (session.isVod) {
            val detail = vod.activeDetail.value
            val currentEpId = session.vodEpisodeId
            if (detail is com.example.ui.vod.ActiveVodDetail.Series && currentEpId != null && detail.episodes.isNotEmpty()) {
                val idx = detail.episodes.indexOfFirst { it.id == currentEpId }
                if (idx >= 0) {
                    val nextIdx = idx + delta
                    if (nextIdx in detail.episodes.indices) {
                        playVodEpisode(detail.series, detail.episodes[nextIdx], startFromBeginning = true)
                    } else {
                        _statusMessage.value = if (delta > 0) "Reached last episode" else "Already on first episode"
                    }
                }
            }
            return
        }
        val current = session.channel
        val list = filteredChannels.value.ifEmpty { quickChannels.value }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }
        val nextIdx = if (idx < 0) 0 else (idx + delta + list.size) % list.size
        val nextCh = list[nextIdx]
        val now = System.currentTimeMillis()
        val currentProg = epgByTvgId.value[nextCh.tvgId.lowercase(Locale.US)]?.firstOrNull {
            it.startTimeMs <= now && it.endTimeMs >= now
        }
        playLiveChannel(nextCh, currentProg?.title.orEmpty())
    }

    // --- Multiview Actions ---

    fun addToMultiview(channel: ChannelEntity) {
        _multiviewSlots.update { current ->
            if (current.any { it.id == channel.id }) {
                _statusMessage.value = "${channel.name} is already in Multiview"
                current
            } else if (current.size >= 4) {
                _statusMessage.value = "Multiview full (4 streams). Replaced oldest slot."
                current.drop(1) + channel
            } else {
                _statusMessage.value = "Added ${channel.name} to Multiview (${current.size + 1}/4)"
                current + channel
            }
        }
    }

    fun removeFromMultiview(channelId: Long) {
        _multiviewSlots.update { list ->
            val next = list.filterNot { it.id == channelId }
            if (_activeMultiviewAudioIndex.value >= next.size) {
                _activeMultiviewAudioIndex.value = 0
            }
            next
        }
    }

    fun setMultiviewAudioFocus(index: Int) {
        _activeMultiviewAudioIndex.value = index
    }

    fun clearMultiview() {
        _multiviewSlots.value = emptyList()
        _activeMultiviewAudioIndex.value = 0
    }

    // --- Sports Hub Actions ---

    fun selectSportsTab(tab: SportsHubTab) {
        _sportsUiState.update { it.copy(activeTab = tab) }
        if (tab == SportsHubTab.STANDINGS && _sportsUiState.value.activeStandings == null) {
            loadStandingsForLeague(_sportsUiState.value.selectedStandingsLeagueId, forceRefresh = false)
        } else if (tab == SportsHubTab.COLLEGE && _sportsUiState.value.collegeDirectory == null) {
            loadCollegeDirectory(_sportsUiState.value.selectedCollegeLeagueId, forceRefresh = false)
        }
    }

    fun openLeagueStandings(leagueId: String) {
        _sportsUiState.update {
            it.copy(
                activeTab = SportsHubTab.STANDINGS,
                selectedStandingsLeagueId = leagueId
            )
        }
        loadStandingsForLeague(leagueId, forceRefresh = false)
    }

    fun selectStandingsLeague(leagueId: String) {
        _sportsUiState.update { it.copy(selectedStandingsLeagueId = leagueId) }
        loadStandingsForLeague(leagueId, forceRefresh = false)
    }

    fun openCollegeConferences(leagueId: String) {
        _sportsUiState.update {
            it.copy(
                activeTab = SportsHubTab.COLLEGE,
                selectedCollegeLeagueId = leagueId,
                selectedCollegeConference = null,
                collegeConferenceTeams = emptyList(),
                collegeConferenceEvents = emptyList(),
                activeTeamSchedule = null
            )
        }
        loadCollegeDirectory(leagueId, forceRefresh = false)
    }

    fun selectCollegeLeague(leagueId: String) {
        _sportsUiState.update {
            it.copy(
                selectedCollegeLeagueId = leagueId,
                selectedCollegeConference = null,
                collegeConferenceTeams = emptyList(),
                collegeConferenceEvents = emptyList(),
                activeTeamSchedule = null
            )
        }
        loadCollegeDirectory(leagueId, forceRefresh = false)
    }

    private fun loadCollegeDirectory(leagueId: String, forceRefresh: Boolean) {
        collegeDirJob?.cancel()
        val league = SportsCatalog.findById(leagueId) ?: return
        collegeDirJob = viewModelScope.launch {
            _sportsUiState.update { it.copy(isLoadingCollegeDirectory = true) }
            val dir = runCatching { repository.fetchCollegeDirectory(league, forceRefresh) }.getOrNull()
            _sportsUiState.update {
                it.copy(
                    isLoadingCollegeDirectory = false,
                    collegeDirectory = dir ?: CollegeSportDirectory(league.id, league.name, emptyList())
                )
            }
        }
    }

    fun openCollegeConference(conference: CollegeConference) {
        collegeConfJob?.cancel()
        val league = SportsCatalog.findById(conference.leagueId) ?: return
        _sportsUiState.update {
            it.copy(
                selectedCollegeConference = conference,
                collegeConferenceTeams = conference.teams,
                isLoadingCollegeTeams = conference.teams.isEmpty(),
                collegeConferenceEvents = emptyList(),
                isLoadingCollegeConfEvents = true,
                activeTeamSchedule = null
            )
        }
        val dateKey = daySlots.find { it.dayOffset == _sportsUiState.value.selectedDayOffset }?.dateKey
            ?: daySlots.first { it.dayOffset == 0 }.dateKey
        collegeConfJob = viewModelScope.launch {
            val teams = if (conference.teams.isEmpty()) {
                runCatching { repository.fetchCollegeConferenceTeams(league, conference, forceRefresh = false) }
                    .getOrDefault(emptyList())
            } else {
                conference.teams
            }
            _sportsUiState.update { state ->
                val updatedConf = state.selectedCollegeConference?.copy(teams = teams)
                state.copy(
                    selectedCollegeConference = updatedConf,
                    collegeConferenceTeams = teams,
                    isLoadingCollegeTeams = false
                )
            }

            val rawConfGames = runCatching {
                repository.fetchCollegeConferenceGames(league, conference.id, dateKey)
            }.getOrDefault(emptyList())
            val enrichedGames = enrichSportsEventsWithChannels(rawConfGames)
            _sportsUiState.update {
                it.copy(
                    collegeConferenceEvents = enrichedGames,
                    isLoadingCollegeConfEvents = false
                )
            }
        }
    }

    fun closeCollegeConference() {
        collegeConfJob?.cancel()
        teamScheduleJob?.cancel()
        _sportsUiState.update {
            it.copy(
                selectedCollegeConference = null,
                collegeConferenceTeams = emptyList(),
                collegeConferenceEvents = emptyList(),
                isLoadingCollegeTeams = false,
                isLoadingCollegeConfEvents = false,
                activeTeamSchedule = null,
                isLoadingTeamSchedule = false
            )
        }
    }

    fun openCollegeTeamSchedule(team: CollegeTeamInfo) {
        teamScheduleJob?.cancel()
        val league = SportsCatalog.findById(team.leagueId) ?: return
        _sportsUiState.update {
            it.copy(
                isLoadingTeamSchedule = true,
                activeTeamSchedule = TeamScheduleDetail(
                    team = team,
                    league = league,
                    seasonRecord = team.overallRecord
                )
            )
        }
        teamScheduleJob = viewModelScope.launch {
            val detail = runCatching {
                repository.fetchCollegeTeamSchedule(league, team, forceRefresh = false)
            }.getOrNull()
            val enrichedEvents = detail?.events?.let { enrichSportsEventsWithChannels(it) }.orEmpty()
            _sportsUiState.update {
                it.copy(
                    isLoadingTeamSchedule = false,
                    activeTeamSchedule = (detail ?: TeamScheduleDetail(team, league, team.overallRecord))
                        .copy(events = enrichedEvents)
                )
            }
        }
    }

    fun closeCollegeTeamSchedule() {
        teamScheduleJob?.cancel()
        _sportsUiState.update {
            it.copy(
                activeTeamSchedule = null,
                isLoadingTeamSchedule = false
            )
        }
    }

    fun toggleFollowConference(leagueId: String, conference: CollegeConference) {
        val followId = "conf:$leagueId:${conference.id}"
        val currentlyFollowed = followedSports.value.any { it.id == followId }
        val leagueShort = SportsCatalog.findById(leagueId)?.shortName ?: leagueId.uppercase(Locale.US)
        viewModelScope.launch {
            repository.toggleFollowItem(
                FollowedSportsItemEntity(
                    id = followId,
                    itemType = "CONFERENCE",
                    leagueSlug = leagueId,
                    name = conference.name,
                    shortName = "${conference.shortName} • $leagueShort",
                    logoUrl = conference.logoUrl
                ),
                currentlyFollowed
            )
            _statusMessage.value = if (currentlyFollowed) {
                "Unfollowed ${conference.shortName} ($leagueShort)"
            } else {
                "Following ${conference.name} ($leagueShort)"
            }
        }
    }

    fun openFollowedConference(item: FollowedSportsItemEntity) {
        val league = SportsCatalog.findById(item.leagueSlug) ?: return
        val confId = item.id.substringAfterLast(':')
        _sportsUiState.update {
            it.copy(
                activeTab = SportsHubTab.COLLEGE,
                selectedCollegeLeagueId = league.id,
                activeTeamSchedule = null
            )
        }
        collegeDirJob?.cancel()
        collegeDirJob = viewModelScope.launch {
            _sportsUiState.update { it.copy(isLoadingCollegeDirectory = true) }
            val dir = runCatching { repository.fetchCollegeDirectory(league, forceRefresh = false) }.getOrNull()
            _sportsUiState.update {
                it.copy(
                    isLoadingCollegeDirectory = false,
                    collegeDirectory = dir ?: CollegeSportDirectory(league.id, league.name, emptyList())
                )
            }
            dir?.conferences?.firstOrNull { it.id == confId }?.let { matched ->
                openCollegeConference(matched)
            }
        }
    }

    private fun enrichSportsEventsWithChannels(rawEvents: List<SportEvent>): List<SportEvent> {
        if (rawEvents.isEmpty()) return emptyList()
        val channels = sportsChannels.value
        val epg = epgPrograms.value
        val appSettings = settings.value
        val followedIds = followedSports.value.map { it.id }.toHashSet()
        val matchOptions = ChannelMatcher.SportsMatchOptions(
            countryPriorityCodes = appSettings.channelCountryCodes,
            sportsChannelGroup = appSettings.sportsChannelGroup,
            preferredVersion = appSettings.preferredStreamVersion,
            includeHiddenCategories = appSettings.includeHiddenCategoriesInSports
        )
        val matchIndex = if (channels.isNotEmpty()) ChannelMatcher.buildIndex(channels, epg, matchOptions) else null
        return rawEvents.map { ev ->
            val isFollowed = followedIds.contains("team:${ev.leagueId}:${ev.away.id}") ||
                followedIds.contains("team:${ev.leagueId}:${ev.home.id}") ||
                followedIds.contains("league:${ev.leagueId}")
            val matches = if (matchIndex != null) ChannelMatcher.matchEventWithIndex(ev, matchIndex) else emptyList()
            ev.copy(matchedStreams = matches, isFollowed = isFollowed)
        }
    }

    private fun loadStandingsForLeague(leagueId: String, forceRefresh: Boolean) {
        standingsFetchJob?.cancel()
        val league = SportsCatalog.findById(leagueId) ?: return
        standingsFetchJob = viewModelScope.launch {
            _sportsUiState.update { it.copy(isLoadingStandings = true) }
            val result = runCatching { repository.fetchLeagueStandings(league, forceRefresh) }.getOrNull()
            _sportsUiState.update {
                it.copy(
                    isLoadingStandings = false,
                    activeStandings = result
                )
            }
        }
    }

    fun launchLiveGamesMultiview(channels: List<ChannelEntity>) {
        val unique = channels.distinctBy { it.id }.take(4)
        if (unique.isEmpty()) {
            _statusMessage.value = "No live matched sports streams available for Multiview"
            return
        }
        _multiviewSlots.value = unique
        _activeMultiviewAudioIndex.value = 0
        _statusMessage.value = "Loaded ${unique.size} live games into Game-Day Multiview"
    }

    fun searchManualChannelsForMatch(query: String) {
        manualChannelSearchJob?.cancel()
        val clean = query.trim()
        if (clean.length < 2) {
            _sportsUiState.update {
                it.copy(manualChannelSearchResults = emptyList(), isSearchingManualChannels = false)
            }
            return
        }
        manualChannelSearchJob = viewModelScope.launch {
            _sportsUiState.update { it.copy(isSearchingManualChannels = true) }
            delay(180L)
            val results = repository.searchChannelsOnce(clean, limit = 30)
            _sportsUiState.update {
                it.copy(
                    manualChannelSearchResults = results,
                    isSearchingManualChannels = false
                )
            }
        }
    }

    fun selectSportsDay(dayOffset: Int) {
        _sportsUiState.update { it.copy(selectedDayOffset = dayOffset) }
        loadSportsForCurrentSelection(forceRefresh = false)
    }

    fun selectSportsCategory(category: SportCategory) {
        _sportsUiState.update { it.copy(selectedCategory = category, selectedLeagueId = null) }
        loadSportsForCurrentSelection(forceRefresh = false)
    }

    fun selectSportsLeague(leagueId: String?) {
        _sportsUiState.update { it.copy(selectedLeagueId = leagueId) }
        loadSportsForCurrentSelection(forceRefresh = false)
    }

    fun toggleOnlyMatchedChannels() {
        _sportsUiState.update { it.copy(onlyMatchedChannels = !it.onlyMatchedChannels) }
    }

    fun toggleOnlyLiveNow() {
        _sportsUiState.update { it.copy(onlyLiveNow = !it.onlyLiveNow) }
    }

    fun updateSportsSearch(query: String) {
        _sportsUiState.update { it.copy(searchQuery = query) }
    }

    fun refreshSports() {
        loadSportsForCurrentSelection(forceRefresh = true)
        val state = _sportsUiState.value
        if (state.activeTab == SportsHubTab.STANDINGS) {
            loadStandingsForLeague(state.selectedStandingsLeagueId, forceRefresh = true)
        } else if (state.activeTab == SportsHubTab.COLLEGE) {
            loadCollegeDirectory(state.selectedCollegeLeagueId, forceRefresh = true)
            state.selectedCollegeConference?.let { openCollegeConference(it) }
        }
    }

    private fun loadSportsForCurrentSelection(forceRefresh: Boolean) {
        sportsFetchJob?.cancel()
        sportsFetchJob = viewModelScope.launch {
            val state = _sportsUiState.value
            val dateKey = daySlots.find { it.dayOffset == state.selectedDayOffset }?.dateKey
                ?: daySlots.first { it.dayOffset == 0 }.dateKey

            val leaguesToFetch: List<LeagueDefinition> = when {
                state.selectedLeagueId != null -> listOfNotNull(SportsCatalog.findById(state.selectedLeagueId))
                state.selectedCategory == SportCategory.FOLLOWING -> {
                    val followedLeagueIds = followedSports.value.map { it.leagueSlug }.distinct()
                    val matched = followedLeagueIds.mapNotNull { SportsCatalog.findById(it) }
                    matched.ifEmpty { SportsCatalog.leaguesForCategory(SportCategory.ALL) }
                }
                else -> SportsCatalog.leaguesForCategory(state.selectedCategory)
            }

            _sportsUiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val fetched = repository.fetchSportsForDate(leaguesToFetch, dateKey, forceRefresh)
                _rawSportsEvents.value = fetched
                fetched.filter { it.phase == EventPhase.LIVE }.forEach { ev ->
                    previousScoresByEventId.putIfAbsent(ev.id, "${ev.away.score}-${ev.home.score}")
                }
                _sportsUiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _sportsUiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Could not load live schedule (${e.message ?: "check connection"})"
                    )
                }
            }
        }
    }

    fun openMatchCentre(event: SportEvent) {
        viewModelScope.launch {
            _sportsUiState.update {
                it.copy(
                    isLoadingMatchCentre = true,
                    activeMatchCentre = MatchCentreDetail(
                        event = event,
                        venueFull = event.venue.ifBlank { "Loading venue..." },
                        attendance = "",
                        headlineNote = "",
                        lineScores = emptyList(),
                        teamStats = emptyList(),
                        keyPlays = emptyList(),
                        awayLeaders = emptyList(),
                        homeLeaders = emptyList()
                    )
                )
            }
            val detail = repository.fetchMatchCentre(event)
            val enrichedEvent = sportsUiState.value.events.find { it.id == event.id } ?: event
            _sportsUiState.update {
                it.copy(
                    isLoadingMatchCentre = false,
                    activeMatchCentre = detail.copy(event = enrichedEvent)
                )
            }
        }
    }

    fun closeMatchCentre() {
        manualChannelSearchJob?.cancel()
        _sportsUiState.update {
            it.copy(
                activeMatchCentre = null,
                isLoadingMatchCentre = false,
                manualChannelSearchResults = emptyList(),
                isSearchingManualChannels = false
            )
        }
    }

    fun toggleFollowTeam(leagueId: String, teamId: String, name: String, shortName: String, logoUrl: String) {
        val followId = "team:$leagueId:$teamId"
        val currentlyFollowed = followedSports.value.any { it.id == followId }
        viewModelScope.launch {
            repository.toggleFollowItem(
                FollowedSportsItemEntity(
                    id = followId,
                    itemType = "TEAM",
                    leagueSlug = leagueId,
                    name = name,
                    shortName = shortName,
                    logoUrl = logoUrl
                ),
                currentlyFollowed
            )
            _statusMessage.value = if (currentlyFollowed) "Unfollowed $shortName" else "Following $shortName"
        }
    }

    fun toggleFollowLeague(league: LeagueDefinition) {
        val followId = "league:${league.id}"
        val currentlyFollowed = followedSports.value.any { it.id == followId }
        viewModelScope.launch {
            repository.toggleFollowItem(
                FollowedSportsItemEntity(
                    id = followId,
                    itemType = "LEAGUE",
                    leagueSlug = league.id,
                    name = league.name,
                    shortName = league.shortName
                ),
                currentlyFollowed
            )
            _statusMessage.value = if (currentlyFollowed) "Unfollowed ${league.shortName}" else "Following ${league.name}"
        }
    }

    fun scheduleMatchRecording(event: SportEvent, isTeamRule: Boolean, teamName: String = "") {
        val bestStream = event.matchedStreams.firstOrNull()?.channel
        viewModelScope.launch {
            repository.scheduleRecording(
                ScheduledRecordingEntity(
                    eventId = event.id,
                    title = if (isTeamRule && teamName.isNotBlank()) "All $teamName Matches" else event.shortName,
                    leagueName = event.leagueShortName,
                    channelName = bestStream?.name ?: (event.broadcasts.firstOrNull() ?: "Auto-match channel"),
                    streamUrl = bestStream?.streamUrl.orEmpty(),
                    startTimeMs = event.startTimeMs,
                    extraBufferMinutes = settings.value.extraBufferMinutes,
                    isTeamRule = isTeamRule,
                    teamName = teamName
                )
            )
            _statusMessage.value = if (isTeamRule) {
                "Auto-record rule saved for $teamName (+${settings.value.extraBufferMinutes}m buffer)"
            } else {
                "Scheduled ${event.shortName} (+${settings.value.extraBufferMinutes}m extra-time buffer)"
            }
        }
    }

    fun deleteRecording(id: Long) {
        viewModelScope.launch { repository.deleteRecording(id) }
    }

    fun hideLeagueFromEvents(leagueId: String, leagueName: String) {
        viewModelScope.launch {
            val next = (settings.value.hiddenLeaguesSet + leagueId).sorted().joinToString(",")
            settingsStore.updateString("hidden_leagues_csv", next)
            _statusMessage.value = "Hidden $leagueName — re-enable in Settings → Sports"
        }
    }

    fun failoverSportsStream(
        failedChannelId: Long,
        event: SportEvent,
        mode: SportsStreamFailoverMode
    ) {
        if (mode == SportsStreamFailoverMode.OFF) return
        val candidates = event.matchedStreams.map { it.channel }.filter { it.id != failedChannelId }
        if (candidates.isEmpty()) return

        val failedChannel = event.matchedStreams.firstOrNull { it.channel.id == failedChannelId }?.channel
        val nextChannel = if (mode == SportsStreamFailoverMode.ANOTHER_VERSION_FIRST && failedChannel != null) {
            val baseKey = normalizeBaseChannelName(failedChannel.name)
            candidates.firstOrNull { normalizeBaseChannelName(it.name) == baseKey } ?: candidates.first()
        } else {
            candidates.first()
        }

        _statusMessage.value = "Switched to ${nextChannel.name} (${nextChannel.qualityTag})"
        playLiveChannel(nextChannel, event.shortName, event)
    }

    private fun normalizeBaseChannelName(name: String): String {
        return name.lowercase(Locale.US)
            .replace(Regex("\\b(uhd|4k|fhd|hd|sd|hevc|h265|60fps|50fps|raw|vip|backup|us|uk|ca|es|de|fr)\\b"), "")
            .replace(Regex("[^a-z0-9]+"), "")
            .trim()
    }

    private fun startLiveScorePolling() {
        livePollJob?.cancel()
        livePollJob = viewModelScope.launch {
            while (isActive) {
                delay(35_000L)
                val s = settings.value
                val sportsModeActive = s.sportsModeEnabled || s.sportsModePopups
                val allNow = _rawSportsEvents.value
                val followedIds = followedSports.value.map { it.id }.toHashSet()

                // 1. Start alerts for followed upcoming events (works even outside player or while watching)
                if (s.startAlertsEnabled && allNow.isNotEmpty()) {
                    val nowMs = System.currentTimeMillis()
                    val leadWindowMs = s.startAlertMinutes.coerceIn(5, 30) * 60_000L
                    val upcomingFollowed = allNow.firstOrNull { ev ->
                        if (ev.phase != EventPhase.UPCOMING || ev.id in remindedStartEventIds) return@firstOrNull false
                        val isFollowed = followedIds.contains("team:${ev.leagueId}:${ev.away.id}") ||
                            followedIds.contains("team:${ev.leagueId}:${ev.home.id}") ||
                            followedIds.contains("league:${ev.leagueId}")
                        val diff = ev.startTimeMs - nowMs
                        isFollowed && diff in 0L..leadWindowMs
                    }
                    if (upcomingFollowed != null) {
                        remindedStartEventIds.add(upcomingFollowed.id)
                        val minsLeft = ((upcomingFollowed.startTimeMs - nowMs) / 60_000L).coerceAtLeast(1L)
                        if (_activePlayback.value != null) {
                            _liveScoreAlert.value = LiveScoreAlert(
                                eventId = upcomingFollowed.id,
                                leagueShortName = upcomingFollowed.leagueShortName,
                                summaryText = "${upcomingFollowed.away.shortName} vs ${upcomingFollowed.home.shortName}",
                                statusDetail = "Starts in ${minsLeft}m",
                                kind = LiveAlertKind.START_REMINDER
                            )
                        } else {
                            _statusMessage.value = "Starting in ${minsLeft}m: ${upcomingFollowed.away.shortName} vs ${upcomingFollowed.home.shortName}"
                        }
                    }
                }

                if (!sportsModeActive || s.hideScores || _activePlayback.value == null) continue
                val liveNow = allNow.filter { it.phase == EventPhase.LIVE }
                if (liveNow.isEmpty()) continue

                val todayKey = daySlots.firstOrNull { it.dayOffset == 0 }?.dateKey ?: continue
                val leagueIds = liveNow.map { it.leagueId }.distinct()
                val leagues = leagueIds.mapNotNull { SportsCatalog.findById(it) }
                if (leagues.isEmpty()) continue

                val updated = runCatching {
                    repository.fetchSportsForDate(leagues, todayKey, forceRefresh = true)
                }.getOrNull() ?: continue

                for (ev in updated) {
                    val newSig = "${ev.away.score}-${ev.home.score}"
                    val prevSig = previousScoresByEventId[ev.id]
                    val prevPhase = previousPhasesByEventId[ev.id]
                    val isFollowed = followedIds.contains("team:${ev.leagueId}:${ev.away.id}") ||
                        followedIds.contains("team:${ev.leagueId}:${ev.home.id}") ||
                        followedIds.contains("league:${ev.leagueId}")

                    if (ev.phase == EventPhase.LIVE && s.goalAlertsEnabled && prevSig != null && prevSig != newSig) {
                        _liveScoreAlert.value = LiveScoreAlert(
                            eventId = ev.id,
                            leagueShortName = ev.leagueShortName,
                            summaryText = "${ev.away.abbreviation} ${ev.away.score} - ${ev.home.score} ${ev.home.abbreviation}",
                            statusDetail = ev.statusDetail,
                            kind = LiveAlertKind.GOAL_OR_SCORE
                        )
                    } else if (
                        ev.phase == EventPhase.FINAL &&
                        prevPhase == EventPhase.LIVE &&
                        isFollowed &&
                        s.finalResultsPosition != FinalResultPosition.OFF
                    ) {
                        _liveScoreAlert.value = LiveScoreAlert(
                            eventId = ev.id,
                            leagueShortName = ev.leagueShortName,
                            summaryText = "${ev.away.abbreviation} ${ev.away.score} - ${ev.home.score} ${ev.home.abbreviation}",
                            statusDetail = "FINAL",
                            kind = LiveAlertKind.FINAL_RESULT
                        )
                    }

                    previousScoresByEventId[ev.id] = newSig
                    previousPhasesByEventId[ev.id] = ev.phase
                }
            }
        }
    }

    fun dismissScoreAlert() {
        _liveScoreAlert.value = null
    }

    // --- Playlist & EPG Management ---

    private fun launchEpgSyncInBackground(epgUrl: String) {
        if (!epgUrl.startsWith("http", ignoreCase = true)) return
        backgroundEpgJob?.cancel()
        backgroundEpgJob = viewModelScope.launch {
            val res = repository.syncEpgFromUrl(epgUrl, settings.value.customUserAgent)
            res.onSuccess { count ->
                if (count > 0) {
                    _statusMessage.value = "EPG updated ($count programs)"
                }
            }
        }
    }

    private fun formatImportCounts(outcome: com.example.data.PlaylistImportOutcome): String {
        val parts = buildList {
            if (outcome.channelCount > 0) add("${outcome.channelCount} live")
            if (outcome.movieCount > 0) add("${outcome.movieCount} movies")
            if (outcome.seriesCount > 0) add("${outcome.seriesCount} series")
        }
        return if (parts.isEmpty()) "0 items" else parts.joinToString(" • ")
    }

    fun addM3uPlaylist(name: String, urlOrContent: String, epgUrl: String) {
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val result = repository.addM3uPlaylist(name, urlOrContent, epgUrl, settings.value.customUserAgent)
            _isPlaylistBusy.value = false
            result.fold(
                onSuccess = { outcome ->
                    _statusMessage.value = "Loaded \"$name\": ${formatImportCounts(outcome)}"
                    launchEpgSyncInBackground(outcome.epgUrl)
                },
                onFailure = { err ->
                    _statusMessage.value = "Failed to load M3U: ${err.message}"
                }
            )
        }
    }

    fun addXtreamPlaylist(name: String, serverUrl: String, username: String, password: String) {
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val result = repository.addXtreamPlaylist(name, serverUrl, username, password, settings.value.customUserAgent)
            _isPlaylistBusy.value = false
            result.fold(
                onSuccess = { outcome ->
                    _statusMessage.value = "Connected \"$name\": ${formatImportCounts(outcome)}"
                    launchEpgSyncInBackground(outcome.epgUrl)
                },
                onFailure = { err ->
                    _statusMessage.value = "Xtream error: ${err.message}"
                }
            )
        }
    }

    fun addStalkerPortal(name: String, portalUrl: String, macAddress: String, epgUrl: String) {
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val result = repository.addStalkerPortal(name, portalUrl, macAddress, epgUrl)
            _isPlaylistBusy.value = false
            _statusMessage.value = result.fold(
                onSuccess = { "Saved Stalker Portal \"$name\"" },
                onFailure = { err -> "Error: ${err.message}" }
            )
        }
    }

    fun loadOpenDemoStreams() {
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val res = repository.loadStarterOpenStreams()
            _isPlaylistBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Loaded $it open HLS demo streams & EPG" },
                onFailure = { "Error: ${it.message}" }
            )
        }
    }

    fun refreshPlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val res = repository.refreshPlaylist(playlist, settings.value.customUserAgent)
            _isPlaylistBusy.value = false
            res.fold(
                onSuccess = { outcome ->
                    _statusMessage.value = "Refreshed ${playlist.name}: ${formatImportCounts(outcome)}"
                    launchEpgSyncInBackground(outcome.epgUrl)
                },
                onFailure = { err ->
                    _statusMessage.value = "Refresh failed: ${err.message}"
                }
            )
        }
    }

    fun refreshAllPlaylistsForVod() {
        val currentPlaylists = playlists.value.filter { it.type == "XTREAM" || (it.type == "M3U" && it.sourceUrl.startsWith("http", ignoreCase = true)) }
        if (currentPlaylists.isEmpty()) {
            _statusMessage.value = "Add an M3U or Xtream playlist first to import Movies & Series"
            return
        }
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            var movies = 0
            var series = 0
            var channels = 0
            for (pl in currentPlaylists) {
                val res = repository.refreshPlaylist(pl, settings.value.customUserAgent)
                res.onSuccess { out ->
                    channels += out.channelCount
                    movies += out.movieCount
                    series += out.seriesCount
                }
            }
            _isPlaylistBusy.value = false
            _statusMessage.value = "VOD Sync complete: $channels live • $movies movies • $series series"
        }
    }

    fun syncManualEpgUrl(epgUrl: String) {
        addAndSyncEpgSource(name = "", epgUrl = epgUrl)
    }

    fun addAndSyncEpgSource(name: String, epgUrl: String) {
        val cleanUrl = epgUrl.trim()
        if (!cleanUrl.startsWith("http", ignoreCase = true)) {
            _statusMessage.value = "Enter a valid http:// or https:// XMLTV EPG URL"
            return
        }
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val saved = repository.addOrUpdateEpgSource(name = name, url = cleanUrl)
            val res = repository.syncEpgSource(saved, settings.value.customUserAgent)
            _isPlaylistBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Saved \"${saved.name}\" & synced $it XMLTV programs" },
                onFailure = { "Saved \"${saved.name}\" (sync error: ${errMsg(it)})" }
            )
        }
    }

    fun syncEpgSource(source: EpgSourceEntity) {
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val res = repository.syncEpgSource(source, settings.value.customUserAgent)
            _isPlaylistBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "${source.name}: synced $it programs" },
                onFailure = { "${source.name} sync failed: ${errMsg(it)}" }
            )
        }
    }

    fun updateEpgSource(source: EpgSourceEntity, newName: String, newUrl: String) {
        val cleanUrl = newUrl.trim()
        if (!cleanUrl.startsWith("http", ignoreCase = true)) {
            _statusMessage.value = "Enter a valid http:// or https:// XMLTV EPG URL"
            return
        }
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val updated = repository.updateEpgSource(source, newName, cleanUrl)
            val res = repository.syncEpgSource(updated, settings.value.customUserAgent)
            _isPlaylistBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Updated \"${updated.name}\" ($it programs)" },
                onFailure = { "Updated \"${updated.name}\" (sync error: ${errMsg(it)})" }
            )
        }
    }

    fun toggleEpgSourceEnabled(source: EpgSourceEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEpgSourceEnabled(source, enabled)
        }
    }

    fun deleteEpgSource(source: EpgSourceEntity) {
        viewModelScope.launch {
            repository.deleteEpgSource(source.id)
            _statusMessage.value = "Removed EPG provider \"${source.name}\""
        }
    }

    fun updatePlaylistEpgUrl(playlist: PlaylistEntity, newEpgUrl: String) {
        viewModelScope.launch {
            val trimmed = newEpgUrl.trim()
            repository.updatePlaylistEpgUrl(playlist.id, trimmed)
            if (trimmed.startsWith("http", ignoreCase = true)) {
                _isPlaylistBusy.value = true
                val res = repository.syncEpgFromUrl(trimmed, settings.value.customUserAgent)
                _isPlaylistBusy.value = false
                _statusMessage.value = res.fold(
                    onSuccess = { "Updated EPG for ${playlist.name} ($it programs)" },
                    onFailure = { "Saved EPG URL for ${playlist.name} (sync error: ${errMsg(it)})" }
                )
            } else {
                _statusMessage.value = "Updated EPG URL for ${playlist.name}"
            }
        }
    }

    fun syncPlaylistEpg(playlist: PlaylistEntity) {
        val url = playlist.epgUrl.trim()
        if (!url.startsWith("http", ignoreCase = true)) {
            _statusMessage.value = "${playlist.name} has no XMLTV URL configured yet — tap Edit to add one"
            return
        }
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            val res = repository.syncEpgFromUrl(url, settings.value.customUserAgent)
            _isPlaylistBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "${playlist.name} EPG synced ($it programs)" },
                onFailure = { "${playlist.name} EPG sync failed: ${errMsg(it)}" }
            )
        }
    }

    private fun errMsg(t: Throwable): String = t.message ?: "Unknown error"

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            _statusMessage.value = "Removed ${playlist.name}"
        }
    }

    // --- Settings Actions ---

    fun updateSettingBoolean(key: String, value: Boolean) = viewModelScope.launch {
        settingsStore.updateBoolean(key, value)
    }

    fun updateSettingInt(key: String, value: Int) = viewModelScope.launch {
        settingsStore.updateInt(key, value)
    }

    fun updateSettingString(key: String, value: String) = viewModelScope.launch {
        settingsStore.updateString(key, value)
        if (key == "parental_pin") {
            _statusMessage.value = "Parental PIN updated"
        } else if (key == "custom_user_agent") {
            _statusMessage.value = "User-Agent saved"
        } else if (key == "udp_proxy_address") {
            _statusMessage.value = if (value.isBlank()) "UDP Proxy cleared" else "UDP Proxy saved"
        } else if (key == "downloader_code") {
            _statusMessage.value = if (value.isBlank()) "Downloader code cleared" else "Downloader code saved"
        }
    }

    fun syncAllEpg() {
        val enabledCustomSources = epgSources.value.filter { it.isEnabled && it.url.startsWith("http", ignoreCase = true) }
        val customUrlsLower = enabledCustomSources.map { it.url.trim().lowercase(Locale.US) }.toSet()
        val playlistUrls = playlists.value
            .map { it.epgUrl.trim() }
            .filter { it.startsWith("http", ignoreCase = true) && it.lowercase(Locale.US) !in customUrlsLower }
            .distinct()

        if (enabledCustomSources.isEmpty() && playlistUrls.isEmpty()) {
            _statusMessage.value = "No active XMLTV EPG providers found yet — add an EPG URL to sync"
            return
        }
        viewModelScope.launch {
            _isPlaylistBusy.value = true
            var total = 0
            for (src in enabledCustomSources) {
                repository.syncEpgSource(src, settings.value.customUserAgent).onSuccess { count ->
                    total += count
                }
            }
            for (url in playlistUrls) {
                repository.syncEpgFromUrl(url, settings.value.customUserAgent).onSuccess { count ->
                    total += count
                }
            }
            _isPlaylistBusy.value = false
            _statusMessage.value = "EPG updated across ${enabledCustomSources.size + playlistUrls.size} provider(s) ($total programs)"
        }
    }

    fun clearEpgCache() {
        viewModelScope.launch {
            repository.clearEpgCache()
            _statusMessage.value = "EPG cache cleared"
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearAllWatchHistory()
            _statusMessage.value = "Watch history and VOD resume positions cleared"
        }
    }

    fun clearAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val cacheDir = getApplication<Application>().cacheDir
            val freedBytes = deleteDirectoryContents(cacheDir)
            val mb = freedBytes / (1024f * 1024f)
            _statusMessage.value = String.format(Locale.US, "Cleared %.1f MB of app cache", mb)
        }
    }

    private fun deleteDirectoryContents(dir: File): Long {
        if (!dir.exists()) return 0L
        var freed = 0L
        dir.listFiles()?.forEach { child ->
            freed += if (child.isDirectory) {
                val sub = deleteDirectoryContents(child)
                child.delete()
                sub
            } else {
                val len = child.length()
                if (child.delete()) len else 0L
            }
        }
        return freed
    }

    fun backupSettingsData() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val s = settings.value
                val json = JSONObject().apply {
                    put("accent_preset", s.accentPreset.id)
                    put("sharper_app_background", s.sharperAppBackground)
                    put("epg_density", s.epgDensity.id)
                    put("tv_guide_start_mode", s.tvGuideStartMode.id)
                    put("preview_follows_cursor", s.previewFollowsCursorInGuide)
                    put("show_channel_logos", s.showChannelLogos)
                    put("show_channel_numbers", s.showChannelNumbers)
                    put("show_catchup_badge", s.showCatchupBadge)
                    put("epg_time_offset_hours", s.epgTimeOffsetHours)
                    put("timeshift_enabled", s.timeshiftEnabled)
                    put("timeshift_length_minutes", s.timeshiftLengthMinutes)
                    put("low_latency_live", s.lowLatencyLive)
                    put("buffer_size_mode", s.bufferSizeMode.id)
                    put("auto_frame_rate_mode", s.autoFrameRateMode.id)
                    put("audio_output_mode", s.audioOutputMode.id)
                    put("subtitle_preference_mode", s.subtitlePreferenceMode.id)
                    put("subtitle_size_preset", s.subtitleSize.id)
                    put("trailer_autoplay_mode", s.trailerAutoplayMode.id)
                    put("ok_guide_fullscreen", s.okInTvGuideOpensFullScreen)
                    put("ok_channels_fullscreen", s.okInTvChannelsOpensFullScreen)
                    put("aspect_ratio_mode", s.aspectRatioMode.id)
                    put("custom_user_agent", s.customUserAgent)
                    put("udp_proxy_address", s.udpProxyAddress)
                    put("osd_timeout_seconds", s.osdTimeoutSeconds)
                    put("vod_seek_step_seconds", s.vodSeekStepSeconds)
                    put("hide_adult_content", s.hideAdultContent)
                    put("downloader_code", s.downloaderCode)
                }
                val backupFile = File(getApplication<Application>().filesDir, "rpgtv_settings_backup.json")
                backupFile.writeText(json.toString(2))
            }.fold(
                onSuccess = { _statusMessage.value = "Settings backup saved to device storage" },
                onFailure = { _statusMessage.value = "Backup failed: ${it.message}" }
            )
        }
    }

    fun restoreSettingsData() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val backupFile = File(getApplication<Application>().filesDir, "rpgtv_settings_backup.json")
                if (!backupFile.exists()) error("No backup file found yet")
                val json = JSONObject(backupFile.readText())
                json.optString("accent_preset").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("accent_preset", it) }
                if (json.has("sharper_app_background")) settingsStore.updateBoolean("sharper_app_background", json.optBoolean("sharper_app_background", true))
                json.optString("epg_density").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("epg_density", it) }
                json.optString("tv_guide_start_mode").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("tv_guide_start_mode", it) }
                if (json.has("preview_follows_cursor")) settingsStore.updateBoolean("preview_follows_cursor", json.optBoolean("preview_follows_cursor", true))
                if (json.has("show_channel_logos")) settingsStore.updateBoolean("show_channel_logos", json.optBoolean("show_channel_logos", true))
                if (json.has("show_channel_numbers")) settingsStore.updateBoolean("show_channel_numbers", json.optBoolean("show_channel_numbers", true))
                if (json.has("show_catchup_badge")) settingsStore.updateBoolean("show_catchup_badge", json.optBoolean("show_catchup_badge", true))
                if (json.has("epg_time_offset_hours")) settingsStore.updateInt("epg_time_offset_hours", json.optInt("epg_time_offset_hours", 0))
                if (json.has("timeshift_enabled")) settingsStore.updateBoolean("timeshift_enabled", json.optBoolean("timeshift_enabled", false))
                if (json.has("timeshift_length_minutes")) settingsStore.updateInt("timeshift_length_minutes", json.optInt("timeshift_length_minutes", 30))
                if (json.has("low_latency_live")) settingsStore.updateBoolean("low_latency_live", json.optBoolean("low_latency_live", false))
                json.optString("buffer_size_mode").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("buffer_size_mode", it) }
                json.optString("auto_frame_rate_mode").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("auto_frame_rate_mode", it) }
                json.optString("audio_output_mode").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("audio_output_mode", it) }
                json.optString("subtitle_preference_mode").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("subtitle_preference_mode", it) }
                json.optString("subtitle_size_preset").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("subtitle_size_preset", it) }
                json.optString("trailer_autoplay_mode").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("trailer_autoplay_mode", it) }
                if (json.has("ok_guide_fullscreen")) settingsStore.updateBoolean("ok_guide_fullscreen", json.optBoolean("ok_guide_fullscreen", true))
                if (json.has("ok_channels_fullscreen")) settingsStore.updateBoolean("ok_channels_fullscreen", json.optBoolean("ok_channels_fullscreen", true))
                json.optString("aspect_ratio_mode").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("aspect_ratio_mode", it) }
                json.optString("custom_user_agent").takeIf { it.isNotBlank() }?.let { settingsStore.updateString("custom_user_agent", it) }
                if (json.has("udp_proxy_address")) settingsStore.updateString("udp_proxy_address", json.optString("udp_proxy_address"))
                if (json.has("osd_timeout_seconds")) settingsStore.updateInt("osd_timeout_seconds", json.optInt("osd_timeout_seconds", 6))
                if (json.has("vod_seek_step_seconds")) settingsStore.updateInt("vod_seek_step_seconds", json.optInt("vod_seek_step_seconds", 15))
                if (json.has("hide_adult_content")) settingsStore.updateBoolean("hide_adult_content", json.optBoolean("hide_adult_content", true))
                if (json.has("downloader_code")) settingsStore.updateString("downloader_code", json.optString("downloader_code"))
            }.fold(
                onSuccess = { _statusMessage.value = "Settings restored from backup" },
                onFailure = { _statusMessage.value = "Restore failed: ${it.message}" }
            )
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsStore.resetToDefaults()
            _statusMessage.value = "All settings restored to factory defaults"
        }
    }

    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { settingsStore.setAccentPreset(preset) }
    fun setEpgDensity(density: EpgDensity) = viewModelScope.launch { settingsStore.setEpgDensity(density) }
    fun setShowChannelLogos(show: Boolean) = viewModelScope.launch { settingsStore.setShowChannelLogos(show) }
    fun setShowChannelNumbers(show: Boolean) = viewModelScope.launch { settingsStore.setShowChannelNumbers(show) }
    fun setShowCatchupBadge(show: Boolean) = viewModelScope.launch { settingsStore.setShowCatchupBadge(show) }
    fun setEpgTimeOffset(hours: Int) = viewModelScope.launch { settingsStore.setEpgTimeOffset(hours) }
    fun toggleHideScores() = viewModelScope.launch { settingsStore.setHideScores(!settings.value.hideScores) }
    fun setSportsModePopups(enabled: Boolean) = viewModelScope.launch { settingsStore.setSportsModePopups(enabled) }
    fun setAspectRatio(mode: AspectRatioMode) = viewModelScope.launch { settingsStore.setAspectRatio(mode) }
    fun setExtraBufferMinutes(minutes: Int) = viewModelScope.launch { settingsStore.setExtraBufferMinutes(minutes) }
    fun setCustomUserAgent(ua: String) = viewModelScope.launch { settingsStore.setCustomUserAgent(ua) }
    fun setDownloaderCode(code: String) = viewModelScope.launch { settingsStore.setDownloaderCode(code) }

    fun checkForAppUpdates(userInitiated: Boolean) {
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            val result = updateChecker.checkForUpdates()
            _isCheckingUpdates.value = false
            result.fold(
                onSuccess = { info ->
                    _updateInfo.value = info
                    if (info.isUpdateAvailable) {
                        _showUpdateDialog.value = true
                    } else if (userInitiated) {
                        _statusMessage.value = "RPGtv v${info.currentVersion} is up to date"
                    }
                },
                onFailure = { err ->
                    if (userInitiated) {
                        _statusMessage.value = "Could not check GitHub updates: ${err.message}"
                    }
                }
            )
        }
    }

    fun downloadAndInstallUpdate(apkUrlOverride: String? = null) {
        if (_updateInstallState.value is UpdateInstallState.Downloading) return
        val targetUrl = apkUrlOverride
            ?: _updateInfo.value?.apkDownloadUrl
            ?: GitHubUpdateChecker.LATEST_APK_PERMALINK

        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _updateInstallState.value = UpdateInstallState.Downloading(
                progress = -1f,
                downloadedBytes = 0L,
                totalBytes = -1L
            )
            val appCtx = getApplication<Application>().applicationContext
            val downloadResult = apkUpdateInstaller.downloadApk(
                context = appCtx,
                apkUrl = targetUrl,
                onProgress = { downloaded, total ->
                    val pct = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                    _updateInstallState.value = UpdateInstallState.Downloading(
                        progress = pct,
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                }
            )
            downloadResult.fold(
                onSuccess = { apkFile ->
                    launchDownloadedApkFile(apkFile)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Download failed"
                    _updateInstallState.value = UpdateInstallState.Error(msg)
                    _statusMessage.value = "Update download failed: $msg"
                }
            )
        }
    }

    fun retryInstallDownloadedApk(apkPath: String) {
        val file = File(apkPath)
        if (!file.exists()) {
            downloadAndInstallUpdate()
            return
        }
        launchDownloadedApkFile(file)
    }

    private fun launchDownloadedApkFile(apkFile: File) {
        val appCtx = getApplication<Application>().applicationContext
        when (apkUpdateInstaller.launchSystemInstaller(appCtx, apkFile)) {
            LaunchInstallResult.LAUNCHED_INSTALLER -> {
                _updateInstallState.value = UpdateInstallState.ReadyToInstall(apkFile.absolutePath)
                _statusMessage.value = "Installer opened — tap Update to finish"
            }
            LaunchInstallResult.OPENED_UNKNOWN_SOURCES_SETTINGS -> {
                _updateInstallState.value = UpdateInstallState.NeedsUnknownAppsPermission(apkFile.absolutePath)
                _statusMessage.value = "Enable 'Install unknown apps' for RPGtv, then select Install Now"
            }
            LaunchInstallResult.FAILED -> {
                _updateInstallState.value = UpdateInstallState.Error("Could not open Android installer")
                _statusMessage.value = "Could not launch installer — try opening Settings → Apps → Special app access"
            }
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
