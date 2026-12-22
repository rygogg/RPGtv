package com.example.data

import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.EpgSourceEntity
import com.example.data.local.FollowedSportsItemEntity
import com.example.data.local.GroupCount
import com.example.data.local.PlaylistEntity
import com.example.data.local.ScheduledRecordingEntity
import com.example.data.local.ServiceCount
import com.example.data.local.SettingsDataStore
import com.example.data.local.TiviDeckDatabase
import com.example.data.local.VodCatalogSourceEntity
import com.example.data.local.VodCategoryCount
import com.example.data.local.VodEpisodeEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.VodSeriesEntity
import com.example.data.parser.M3uParser
import com.example.data.parser.StarterStreamsCatalog
import com.example.data.parser.XmltvParser
import com.example.data.parser.XtreamClient
import com.example.data.sports.CollegeConference
import com.example.data.sports.CollegeSportDirectory
import com.example.data.sports.CollegeTeamInfo
import com.example.data.sports.EspnCollegeService
import com.example.data.sports.EspnSportsService
import com.example.data.sports.LeagueDefinition
import com.example.data.sports.LeagueStandings
import com.example.data.sports.MatchCentreDetail
import com.example.data.sports.SportEvent
import com.example.data.sports.TeamScheduleDetail
import com.example.data.vod.ExternalCatalogShelf
import com.example.data.vod.StremioCatalogClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class PlaylistImportOutcome(
    val channelCount: Int,
    val movieCount: Int = 0,
    val seriesCount: Int = 0,
    val epgUrl: String = ""
)

class TiviDeckRepository(
    private val db: TiviDeckDatabase,
    val settings: SettingsDataStore,
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val playlistDao = db.playlistDao()
    private val channelDao = db.channelDao()
    private val epgDao = db.epgDao()
    private val epgSourceDao = db.epgSourceDao()
    private val followedDao = db.followedSportsDao()
    private val recordingDao = db.scheduledRecordingDao()
    private val vodMovieDao = db.vodMovieDao()
    private val vodSeriesDao = db.vodSeriesDao()
    private val vodEpisodeDao = db.vodEpisodeDao()
    private val vodCatalogSourceDao = db.vodCatalogSourceDao()

    private val xtreamClient = XtreamClient(httpClient)
    val sportsService = EspnSportsService(httpClient)
    val stremioCatalogClient = StremioCatalogClient(httpClient)

    // Live TV Flows
    val playlistsFlow: Flow<List<PlaylistEntity>> = playlistDao.observeAll()
    val epgSourcesFlow: Flow<List<EpgSourceEntity>> = epgSourceDao.observeAll()
    val totalChannelCountFlow: Flow<Int> = channelDao.observeTotalVisibleCount()
    val groupCountsFlow: Flow<List<GroupCount>> = channelDao.observeGroupCounts()
    val sportsChannelsFlow: Flow<List<ChannelEntity>> = combine(
        channelDao.observeSportsGroupChannelsLimited(450),
        channelDao.observeBroadcastSportsChannelsLimited(300),
        channelDao.observeCableSportsChannelsLimited(250),
        channelDao.observeEventSportsChannelsLimited(300),
        channelDao.observeSpecialtySportsChannelsLimited(250)
    ) { groups, broadcast, cable, events, specialty ->
        val seen = HashSet<Long>(groups.size + broadcast.size + cable.size + events.size + specialty.size)
        val merged = ArrayList<ChannelEntity>(groups.size + broadcast.size + cable.size + events.size + specialty.size)
        for (ch in groups) if (seen.add(ch.id)) merged.add(ch)
        for (ch in broadcast) if (seen.add(ch.id)) merged.add(ch)
        for (ch in cable) if (seen.add(ch.id)) merged.add(ch)
        for (ch in events) if (seen.add(ch.id)) merged.add(ch)
        for (ch in specialty) if (seen.add(ch.id)) merged.add(ch)
        merged
    }.flowOn(Dispatchers.Default)
    val favoriteChannelsFlow: Flow<List<ChannelEntity>> = channelDao.observeFavorites()
    val recentChannelsFlow: Flow<List<ChannelEntity>> = channelDao.observeRecentlyWatched()
    val followedSportsFlow: Flow<List<FollowedSportsItemEntity>> = followedDao.observeAll()
    val recordingsFlow: Flow<List<ScheduledRecordingEntity>> = recordingDao.observeAll()

    // VOD Movies, Series & Catalogs Flows
    val totalMovieCountFlow: Flow<Int> = vodMovieDao.observeTotalCount()
    val totalSeriesCountFlow: Flow<Int> = vodSeriesDao.observeTotalCount()
    val movieCategoryCountsFlow: Flow<List<VodCategoryCount>> = vodMovieDao.observeCategoryCounts()
    val seriesCategoryCountsFlow: Flow<List<VodCategoryCount>> = vodSeriesDao.observeCategoryCounts()
    val continueWatchingMoviesFlow: Flow<List<VodMovieEntity>> = vodMovieDao.observeContinueWatching()
    val continueWatchingSeriesFlow: Flow<List<VodSeriesEntity>> = vodSeriesDao.observeContinueWatching()
    val recentMoviesFlow: Flow<List<VodMovieEntity>> = vodMovieDao.observeRecent(limit = 36)
    val topRatedMoviesFlow: Flow<List<VodMovieEntity>> = vodMovieDao.observeTopRated(limit = 30)
    val recentSeriesFlow: Flow<List<VodSeriesEntity>> = vodSeriesDao.observeRecent(limit = 36)
    val topRatedSeriesFlow: Flow<List<VodSeriesEntity>> = vodSeriesDao.observeTopRated(limit = 30)
    val catalogSourcesFlow: Flow<List<VodCatalogSourceEntity>> = vodCatalogSourceDao.observeAll()

    val combinedServiceCountsFlow: Flow<Map<String, Int>> = combine(
        vodMovieDao.observeServiceCounts(),
        vodSeriesDao.observeServiceCounts()
    ) { movieCounts: List<ServiceCount>, seriesCounts: List<ServiceCount> ->
        val merged = LinkedHashMap<String, Int>()
        for (c in movieCounts) {
            merged[c.streamingServiceTag] = (merged[c.streamingServiceTag] ?: 0) + c.itemCount
        }
        for (c in seriesCounts) {
            merged[c.streamingServiceTag] = (merged[c.streamingServiceTag] ?: 0) + c.itemCount
        }
        merged
    }.flowOn(Dispatchers.Default)

    fun observeMoviesRecent(limit: Int = 180): Flow<List<VodMovieEntity>> = vodMovieDao.observeRecent(limit)
    fun observeMoviesTopRated(limit: Int = 180): Flow<List<VodMovieEntity>> = vodMovieDao.observeTopRated(limit)
    fun observeMoviesAlphabetical(limit: Int = 180): Flow<List<VodMovieEntity>> = vodMovieDao.observeAlphabetical(limit)
    fun observeMoviesByYear(limit: Int = 180): Flow<List<VodMovieEntity>> = vodMovieDao.observeByYear(limit)
    fun observeMoviesByCategory(category: String, limit: Int = 200): Flow<List<VodMovieEntity>> =
        vodMovieDao.observeByCategory(category, limit)
    fun observeMoviesByService(serviceTag: String, limit: Int = 200): Flow<List<VodMovieEntity>> =
        vodMovieDao.observeByService(serviceTag, limit)
    fun observeFavoriteMovies(): Flow<List<VodMovieEntity>> = vodMovieDao.observeFavorites()
    fun observeSearchMovies(query: String, limit: Int = 150): Flow<List<VodMovieEntity>> =
        vodMovieDao.observeSearch(query, limit)

    fun observeSeriesRecent(limit: Int = 180): Flow<List<VodSeriesEntity>> = vodSeriesDao.observeRecent(limit)
    fun observeSeriesTopRated(limit: Int = 180): Flow<List<VodSeriesEntity>> = vodSeriesDao.observeTopRated(limit)
    fun observeSeriesAlphabetical(limit: Int = 180): Flow<List<VodSeriesEntity>> = vodSeriesDao.observeAlphabetical(limit)
    fun observeSeriesByYear(limit: Int = 180): Flow<List<VodSeriesEntity>> = vodSeriesDao.observeByYear(limit)
    fun observeSeriesByCategory(category: String, limit: Int = 200): Flow<List<VodSeriesEntity>> =
        vodSeriesDao.observeByCategory(category, limit)
    fun observeSeriesByService(serviceTag: String, limit: Int = 200): Flow<List<VodSeriesEntity>> =
        vodSeriesDao.observeByService(serviceTag, limit)
    fun observeFavoriteSeries(): Flow<List<VodSeriesEntity>> = vodSeriesDao.observeFavorites()
    fun observeSearchSeries(query: String, limit: Int = 150): Flow<List<VodSeriesEntity>> =
        vodSeriesDao.observeSearch(query, limit)

    fun observeChannelsAll(limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeVisibleChannelsLimited(limit)

    fun observeChannelsByPlaylist(playlistId: Long, limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeByPlaylistLimited(playlistId, limit)

    fun observeChannelsByGroup(groupTitle: String, limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeByGroupLimited(groupTitle, limit)

    fun observeCatchupChannels(limit: Int = 500): Flow<List<ChannelEntity>> =
        channelDao.observeCatchupLimited(limit)

    fun observeSearchChannels(query: String, limit: Int = 300): Flow<List<ChannelEntity>> =
        channelDao.observeSearchLimited(query, limit)

    fun observeEpgWindow(windowStartMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>> =
        epgDao.observeProgramsInWindow(windowStartMs, windowEndMs, limit = 3000)

    suspend fun getFirstVisibleChannelsOnce(limit: Int = 20): List<ChannelEntity> =
        withContext(Dispatchers.IO) { channelDao.getFirstVisibleOnce(limit) }

    suspend fun ensureStarterPlaylistIfEmpty() = withContext(Dispatchers.IO) {
        if (channelDao.countAll() == 0) {
            loadStarterOpenStreams()
        }
    }

    suspend fun loadStarterOpenStreams(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = StarterStreamsCatalog.STARTER_PLAYLIST_NAME,
                    type = "M3U",
                    sourceUrl = StarterStreamsCatalog.STARTER_SOURCE_URL,
                    epgUrl = "builtin://open-hls-epg",
                    channelCount = 16,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            val channels = StarterStreamsCatalog.buildStarterChannels(playlistId)
            channelDao.deleteByPlaylist(playlistId)
            channelDao.insertAll(channels)
            val epg = StarterStreamsCatalog.buildStarterEpg()
            epgDao.insertAll(epg)
            channels.size
        }
    }

    private suspend fun clearPlaylistItems(playlistId: Long) {
        channelDao.deleteByPlaylist(playlistId)
        vodMovieDao.deleteByPlaylist(playlistId)
        vodEpisodeDao.deleteByPlaylist(playlistId)
        vodSeriesDao.deleteByPlaylist(playlistId)
    }

    /**
     * If a user enters an Xtream M3U URL (e.g. http://host:port/get.php?username=U&password=P...),
     * automatically extracts (baseUrl, username, password) so we can also sync Xtream VOD Movies & Series
     * if the M3U file only included live streams.
     */
    private fun extractXtreamCredsFromM3uUrl(m3uUrl: String): Triple<String, String, String>? {
        val parsed = m3uUrl.toHttpUrlOrNull() ?: return null
        val user = parsed.queryParameter("username")?.trim().orEmpty()
        val pass = parsed.queryParameter("password")?.trim().orEmpty()
        if (user.isBlank() || pass.isBlank()) return null
        val portSuffix = if ((parsed.scheme == "http" && parsed.port == 80) || (parsed.scheme == "https" && parsed.port == 443)) {
            ""
        } else {
            ":${parsed.port}"
        }
        val base = "${parsed.scheme}://${parsed.host}$portSuffix"
        return Triple(base, user, pass)
    }

    suspend fun addM3uPlaylist(
        name: String,
        urlOrContent: String,
        epgUrlOverride: String,
        userAgent: String
    ): Result<PlaylistImportOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = urlOrContent.trim()
            val cleanName = name.ifBlank { "My M3U Playlist" }
            val isRawContent = trimmed.startsWith("#EXTM3U", ignoreCase = true) || trimmed.contains("#EXTINF:")
            val normalizedUrl = if (isRawContent) {
                "pasted://m3u"
            } else if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                trimmed
            } else {
                "http://$trimmed"
            }

            val detectedXtream = if (!isRawContent) extractXtreamCredsFromM3uUrl(normalizedUrl) else null

            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = cleanName,
                    type = "M3U",
                    sourceUrl = normalizedUrl,
                    epgUrl = epgUrlOverride.trim(),
                    username = detectedXtream?.second.orEmpty(),
                    password = detectedXtream?.third.orEmpty(),
                    userAgent = userAgent,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )

            clearPlaylistItems(playlistId)

            val summary = try {
                if (isRawContent) {
                    M3uParser.parseStringStreaming(
                        content = trimmed,
                        playlistId = playlistId,
                        playlistName = cleanName,
                        onChannelBatch = { batch -> channelDao.insertAll(batch) },
                        onMovieBatch = { batch -> vodMovieDao.insertAll(batch) },
                        onSeriesCompleted = { series, episodes ->
                            val sid = vodSeriesDao.insert(series)
                            if (episodes.isNotEmpty()) {
                                vodEpisodeDao.insertAll(episodes.map { it.copy(seriesId = sid) })
                            }
                        }
                    )
                } else {
                    val req = Request.Builder()
                        .url(normalizedUrl)
                        .header("User-Agent", userAgent)
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code} while loading M3U URL")
                        val stream = resp.body?.byteStream() ?: error("Empty M3U response")
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32 * 1024).use { reader ->
                            M3uParser.parseStreaming(
                                reader = reader,
                                playlistId = playlistId,
                                playlistName = cleanName,
                                onChannelBatch = { batch -> channelDao.insertAll(batch) },
                                onMovieBatch = { batch -> vodMovieDao.insertAll(batch) },
                                onSeriesCompleted = { series, episodes ->
                                    val sid = vodSeriesDao.insert(series)
                                    if (episodes.isNotEmpty()) {
                                        vodEpisodeDao.insertAll(episodes.map { it.copy(seriesId = sid) })
                                    }
                                }
                            )
                        }
                    }
                }
            } catch (t: Throwable) {
                clearPlaylistItems(playlistId)
                playlistDao.deleteById(playlistId)
                throw t
            }

            var totalMovies = summary.movieCount
            var totalSeries = summary.seriesCount

            // If this M3U came from an Xtream get.php URL and didn't embed VOD entries, also fetch Xtream VOD Movies & Series!
            if (detectedXtream != null && totalMovies == 0 && totalSeries == 0) {
                val (base, user, pass) = detectedXtream
                totalMovies = xtreamClient.fetchVodMoviesStreaming(
                    serverUrl = base,
                    username = user,
                    password = pass,
                    playlistId = playlistId,
                    playlistName = cleanName,
                    userAgent = userAgent
                ) { batch -> vodMovieDao.insertAll(batch) }

                totalSeries = xtreamClient.fetchVodSeriesStreaming(
                    serverUrl = base,
                    username = user,
                    password = pass,
                    playlistId = playlistId,
                    playlistName = cleanName,
                    userAgent = userAgent
                ) { batch -> vodSeriesDao.insertAll(batch) }
            }

            if (summary.channelCount == 0 && totalMovies == 0 && totalSeries == 0) {
                playlistDao.deleteById(playlistId)
                error("No playable streams or VOD entries found in playlist.")
            }

            val finalEpgUrl = epgUrlOverride.trim().ifBlank { summary.detectedEpgUrl }
            playlistDao.update(
                PlaylistEntity(
                    id = playlistId,
                    name = cleanName,
                    type = "M3U",
                    sourceUrl = normalizedUrl,
                    epgUrl = finalEpgUrl,
                    username = detectedXtream?.second.orEmpty(),
                    password = detectedXtream?.third.orEmpty(),
                    userAgent = userAgent,
                    channelCount = summary.channelCount,
                    movieCount = totalMovies,
                    seriesCount = totalSeries,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            PlaylistImportOutcome(
                channelCount = summary.channelCount,
                movieCount = totalMovies,
                seriesCount = totalSeries,
                epgUrl = finalEpgUrl
            )
        }
    }

    suspend fun addXtreamPlaylist(
        name: String,
        serverUrl: String,
        username: String,
        password: String,
        userAgent: String
    ): Result<PlaylistImportOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = name.ifBlank { "Xtream Playlist" }
            val cleanServer = serverUrl.trim()
            val playlistId = playlistDao.insert(
                PlaylistEntity(
                    name = cleanName,
                    type = "XTREAM",
                    sourceUrl = cleanServer,
                    username = username.trim(),
                    password = password.trim(),
                    userAgent = userAgent,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            clearPlaylistItems(playlistId)

            val summary = try {
                xtreamClient.fetchLiveStreamsStreaming(
                    serverUrl = cleanServer,
                    username = username,
                    password = password,
                    playlistId = playlistId,
                    playlistName = cleanName,
                    userAgent = userAgent
                ) { batch ->
                    channelDao.insertAll(batch)
                }
            } catch (t: Throwable) {
                clearPlaylistItems(playlistId)
                playlistDao.deleteById(playlistId)
                throw t
            }

            val movieCount = xtreamClient.fetchVodMoviesStreaming(
                serverUrl = cleanServer,
                username = username,
                password = password,
                playlistId = playlistId,
                playlistName = cleanName,
                userAgent = userAgent
            ) { batch ->
                vodMovieDao.insertAll(batch)
            }

            val seriesCount = xtreamClient.fetchVodSeriesStreaming(
                serverUrl = cleanServer,
                username = username,
                password = password,
                playlistId = playlistId,
                playlistName = cleanName,
                userAgent = userAgent
            ) { batch ->
                vodSeriesDao.insertAll(batch)
            }

            if (summary.channelCount == 0 && movieCount == 0 && seriesCount == 0) {
                playlistDao.deleteById(playlistId)
                error("No live channels or VOD returned by Xtream server.")
            }

            playlistDao.update(
                PlaylistEntity(
                    id = playlistId,
                    name = cleanName,
                    type = "XTREAM",
                    sourceUrl = cleanServer,
                    epgUrl = summary.epgUrl,
                    username = username.trim(),
                    password = password.trim(),
                    userAgent = userAgent,
                    channelCount = summary.channelCount,
                    movieCount = movieCount,
                    seriesCount = seriesCount,
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
            PlaylistImportOutcome(
                channelCount = summary.channelCount,
                movieCount = movieCount,
                seriesCount = seriesCount,
                epgUrl = summary.epgUrl
            )
        }
    }

    suspend fun addStalkerPortal(
        name: String,
        portalUrl: String,
        macAddress: String,
        epgUrl: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            playlistDao.insert(
                PlaylistEntity(
                    name = name.ifBlank { "Stalker Portal" },
                    type = "STALKER",
                    sourceUrl = portalUrl.trim(),
                    epgUrl = epgUrl.trim(),
                    macAddress = macAddress.trim().uppercase(),
                    lastUpdatedMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun syncEpgFromUrl(epgUrl: String, userAgent: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val windowStart = now - 6L * 3_600_000L
            val windowEnd = now + 24L * 3_600_000L
            val allowedTvgIds = channelDao.getDistinctLowerTvgIds().toHashSet()
            val req = Request.Builder()
                .url(epgUrl.trim())
                .header("User-Agent", userAgent)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("EPG HTTP ${resp.code}")
                val stream = resp.body?.byteStream() ?: error("Empty EPG stream")
                epgDao.pruneOld(windowStart)
                XmltvParser.parseStreaming(
                    rawStream = stream,
                    windowStartMs = windowStart,
                    windowEndMs = windowEnd,
                    allowedLowerTvgIds = allowedTvgIds
                ) { batch ->
                    epgDao.insertAll(batch)
                }
            }
        }
    }

    suspend fun addOrUpdateEpgSource(name: String, url: String): EpgSourceEntity = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val derivedName = name.trim().ifBlank {
            cleanUrl.toHttpUrlOrNull()?.host?.removePrefix("www.")?.ifBlank { "XMLTV EPG" } ?: "XMLTV EPG"
        }
        val existing = epgSourceDao.findByUrl(cleanUrl)
        if (existing != null) {
            val updated = existing.copy(
                name = if (name.isNotBlank()) name.trim() else existing.name,
                url = cleanUrl,
                isEnabled = true
            )
            epgSourceDao.update(updated)
            updated
        } else {
            val newEntity = EpgSourceEntity(
                name = derivedName,
                url = cleanUrl,
                isEnabled = true
            )
            val id = epgSourceDao.insert(newEntity)
            newEntity.copy(id = id)
        }
    }

    suspend fun updateEpgSource(source: EpgSourceEntity, newName: String, newUrl: String): EpgSourceEntity =
        withContext(Dispatchers.IO) {
            val cleanUrl = newUrl.trim()
            val cleanName = newName.trim().ifBlank { source.name }
            val updated = source.copy(name = cleanName, url = cleanUrl, lastError = "")
            epgSourceDao.update(updated)
            updated
        }

    suspend fun setEpgSourceEnabled(source: EpgSourceEntity, enabled: Boolean) = withContext(Dispatchers.IO) {
        epgSourceDao.update(source.copy(isEnabled = enabled))
    }

    suspend fun deleteEpgSource(id: Long) = withContext(Dispatchers.IO) {
        epgSourceDao.deleteById(id)
    }

    suspend fun syncEpgSource(source: EpgSourceEntity, userAgent: String): Result<Int> = withContext(Dispatchers.IO) {
        val result = syncEpgFromUrl(source.url, userAgent)
        result.fold(
            onSuccess = { count ->
                epgSourceDao.update(
                    source.copy(
                        programCount = count,
                        lastSyncedMs = System.currentTimeMillis(),
                        lastError = ""
                    )
                )
            },
            onFailure = { err ->
                epgSourceDao.update(
                    source.copy(
                        lastSyncedMs = System.currentTimeMillis(),
                        lastError = err.message ?: "Sync failed"
                    )
                )
            }
        )
        result
    }

    suspend fun updatePlaylistEpgUrl(playlistId: Long, epgUrl: String) = withContext(Dispatchers.IO) {
        playlistDao.updateEpgUrl(playlistId, epgUrl.trim())
    }

    suspend fun refreshPlaylist(playlist: PlaylistEntity, userAgent: String): Result<PlaylistImportOutcome> =
        withContext(Dispatchers.IO) {
            when {
                playlist.sourceUrl == StarterStreamsCatalog.STARTER_SOURCE_URL -> {
                    val channels = StarterStreamsCatalog.buildStarterChannels(playlist.id)
                    clearPlaylistItems(playlist.id)
                    channelDao.insertAll(channels)
                    epgDao.insertAll(StarterStreamsCatalog.buildStarterEpg())
                    playlistDao.update(
                        playlist.copy(
                            channelCount = channels.size,
                            movieCount = 0,
                            seriesCount = 0,
                            lastUpdatedMs = System.currentTimeMillis()
                        )
                    )
                    Result.success(PlaylistImportOutcome(channelCount = channels.size))
                }
                playlist.type == "XTREAM" -> {
                    runCatching {
                        clearPlaylistItems(playlist.id)
                        val summary = xtreamClient.fetchLiveStreamsStreaming(
                            serverUrl = playlist.sourceUrl,
                            username = playlist.username,
                            password = playlist.password,
                            playlistId = playlist.id,
                            playlistName = playlist.name,
                            userAgent = userAgent
                        ) { batch ->
                            channelDao.insertAll(batch)
                        }
                        val movieCount = xtreamClient.fetchVodMoviesStreaming(
                            serverUrl = playlist.sourceUrl,
                            username = playlist.username,
                            password = playlist.password,
                            playlistId = playlist.id,
                            playlistName = playlist.name,
                            userAgent = userAgent
                        ) { batch ->
                            vodMovieDao.insertAll(batch)
                        }
                        val seriesCount = xtreamClient.fetchVodSeriesStreaming(
                            serverUrl = playlist.sourceUrl,
                            username = playlist.username,
                            password = playlist.password,
                            playlistId = playlist.id,
                            playlistName = playlist.name,
                            userAgent = userAgent
                        ) { batch ->
                            vodSeriesDao.insertAll(batch)
                        }
                        playlistDao.update(
                            playlist.copy(
                                channelCount = summary.channelCount,
                                movieCount = movieCount,
                                seriesCount = seriesCount,
                                epgUrl = summary.epgUrl,
                                lastUpdatedMs = System.currentTimeMillis()
                            )
                        )
                        PlaylistImportOutcome(
                            channelCount = summary.channelCount,
                            movieCount = movieCount,
                            seriesCount = seriesCount,
                            epgUrl = summary.epgUrl
                        )
                    }
                }
                playlist.type == "M3U" && playlist.sourceUrl.startsWith("http", ignoreCase = true) -> {
                    runCatching {
                        val req = Request.Builder()
                            .url(playlist.sourceUrl)
                            .header("User-Agent", userAgent)
                            .build()
                        clearPlaylistItems(playlist.id)
                        val summary = httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val stream = resp.body?.byteStream() ?: error("Empty response")
                            BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32 * 1024).use { reader ->
                                M3uParser.parseStreaming(
                                    reader = reader,
                                    playlistId = playlist.id,
                                    playlistName = playlist.name,
                                    onChannelBatch = { batch -> channelDao.insertAll(batch) },
                                    onMovieBatch = { batch -> vodMovieDao.insertAll(batch) },
                                    onSeriesCompleted = { series, episodes ->
                                        val sid = vodSeriesDao.insert(series)
                                        if (episodes.isNotEmpty()) {
                                            vodEpisodeDao.insertAll(episodes.map { it.copy(seriesId = sid) })
                                        }
                                    }
                                )
                            }
                        }

                        var totalMovies = summary.movieCount
                        var totalSeries = summary.seriesCount
                        val detectedXtream = extractXtreamCredsFromM3uUrl(playlist.sourceUrl)
                        if (detectedXtream != null && totalMovies == 0 && totalSeries == 0) {
                            val (base, user, pass) = detectedXtream
                            totalMovies = xtreamClient.fetchVodMoviesStreaming(
                                serverUrl = base,
                                username = user,
                                password = pass,
                                playlistId = playlist.id,
                                playlistName = playlist.name,
                                userAgent = userAgent
                            ) { batch -> vodMovieDao.insertAll(batch) }

                            totalSeries = xtreamClient.fetchVodSeriesStreaming(
                                serverUrl = base,
                                username = user,
                                password = pass,
                                playlistId = playlist.id,
                                playlistName = playlist.name,
                                userAgent = userAgent
                            ) { batch -> vodSeriesDao.insertAll(batch) }
                        }

                        val epgUrl = playlist.epgUrl.ifBlank { summary.detectedEpgUrl }
                        playlistDao.update(
                            playlist.copy(
                                channelCount = summary.channelCount,
                                movieCount = totalMovies,
                                seriesCount = totalSeries,
                                epgUrl = epgUrl,
                                username = detectedXtream?.second ?: playlist.username,
                                password = detectedXtream?.third ?: playlist.password,
                                lastUpdatedMs = System.currentTimeMillis()
                            )
                        )
                        PlaylistImportOutcome(
                            channelCount = summary.channelCount,
                            movieCount = totalMovies,
                            seriesCount = totalSeries,
                            epgUrl = epgUrl
                        )
                    }
                }
                else -> Result.success(
                    PlaylistImportOutcome(
                        channelCount = playlist.channelCount,
                        movieCount = playlist.movieCount,
                        seriesCount = playlist.seriesCount,
                        epgUrl = playlist.epgUrl
                    )
                )
            }
        }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        clearPlaylistItems(playlistId)
        playlistDao.deleteById(playlistId)
    }

    // --- VOD Details, Episodes, Favorites, Progress & External Catalogs ---

    suspend fun enrichMovieDetail(movie: VodMovieEntity, userAgent: String): VodMovieEntity =
        withContext(Dispatchers.IO) {
            if (movie.plot.isNotBlank() && movie.durationMinutes > 0) return@withContext movie
            val playlist = playlistDao.getById(movie.playlistId) ?: return@withContext movie
            val xtreamCoords = resolveXtreamCoords(playlist) ?: return@withContext movie
            if (movie.externalId.isBlank() || movie.externalId.startsWith("m3u_")) return@withContext movie

            val detail = xtreamClient.fetchVodMovieDetail(
                serverUrl = xtreamCoords.first,
                username = xtreamCoords.second,
                password = xtreamCoords.third,
                vodId = movie.externalId,
                userAgent = userAgent
            ) ?: return@withContext movie

            val updated = movie.copy(
                plot = detail.plot.ifBlank { movie.plot },
                backdropUrl = detail.backdropUrl.ifBlank { movie.backdropUrl },
                year = detail.year.ifBlank { movie.year },
                durationMinutes = if (detail.durationMinutes > 0) detail.durationMinutes else movie.durationMinutes,
                rating = if (detail.rating > 0.0) detail.rating else movie.rating
            )
            vodMovieDao.update(updated)
            updated
        }

    suspend fun loadSeriesEpisodes(
        series: VodSeriesEntity,
        userAgent: String,
        forceRefresh: Boolean = false
    ): Pair<VodSeriesEntity, List<VodEpisodeEntity>> = withContext(Dispatchers.IO) {
        val cached = vodEpisodeDao.getBySeriesOnce(series.id)
        if (cached.isNotEmpty() && !forceRefresh) {
            return@withContext series to cached
        }
        val playlist = playlistDao.getById(series.playlistId) ?: return@withContext series to cached
        val xtreamCoords = resolveXtreamCoords(playlist) ?: return@withContext series to cached
        if (series.externalId.isBlank() || series.externalId.startsWith("m3u_")) {
            return@withContext series to cached
        }

        val detail = xtreamClient.fetchSeriesDetailAndEpisodes(
            serverUrl = xtreamCoords.first,
            username = xtreamCoords.second,
            password = xtreamCoords.third,
            seriesRowId = series.id,
            playlistId = series.playlistId,
            externalSeriesId = series.externalId,
            userAgent = userAgent
        ) ?: return@withContext series to cached

        val updatedSeries = series.copy(
            plot = detail.plot.ifBlank { series.plot },
            backdropUrl = detail.backdropUrl.ifBlank { series.backdropUrl },
            genre = detail.genre.ifBlank { series.genre },
            cast = detail.cast.ifBlank { series.cast },
            year = detail.year.ifBlank { series.year },
            rating = if (detail.rating > 0.0) detail.rating else series.rating,
            episodeCount = detail.episodes.size
        )
        vodSeriesDao.update(updatedSeries)
        if (detail.episodes.isNotEmpty()) {
            vodEpisodeDao.deleteBySeries(series.id)
            vodEpisodeDao.insertAll(detail.episodes)
        }
        val persisted = vodEpisodeDao.getBySeriesOnce(series.id)
        updatedSeries to persisted
    }

    private fun resolveXtreamCoords(playlist: PlaylistEntity): Triple<String, String, String>? {
        if (playlist.type == "XTREAM" && playlist.username.isNotBlank()) {
            return Triple(playlist.sourceUrl, playlist.username, playlist.password)
        }
        return extractXtreamCredsFromM3uUrl(playlist.sourceUrl)
    }

    suspend fun toggleMovieFavorite(movie: VodMovieEntity) = withContext(Dispatchers.IO) {
        vodMovieDao.setFavorite(movie.id, !movie.isFavorite)
    }

    suspend fun toggleSeriesFavorite(series: VodSeriesEntity) = withContext(Dispatchers.IO) {
        vodSeriesDao.setFavorite(series.id, !series.isFavorite)
    }

    suspend fun saveMovieProgress(movieId: Long, positionMs: Long, durationMs: Long) = withContext(Dispatchers.IO) {
        vodMovieDao.updateProgress(
            movieId = movieId,
            timestampMs = System.currentTimeMillis(),
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L)
        )
    }

    suspend fun saveEpisodeProgress(seriesId: Long, episodeId: Long, positionMs: Long, durationMs: Long) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            vodSeriesDao.markWatched(seriesId, now)
            vodEpisodeDao.updateProgress(
                episodeId = episodeId,
                timestampMs = now,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L)
            )
        }

    suspend fun searchPlaylistMovieOnce(query: String): List<VodMovieEntity> = withContext(Dispatchers.IO) {
        vodMovieDao.searchOnce(query.trim(), limit = 8)
    }

    suspend fun searchPlaylistSeriesOnce(query: String): List<VodSeriesEntity> = withContext(Dispatchers.IO) {
        vodSeriesDao.searchOnce(query.trim(), limit = 8)
    }

    suspend fun addCatalogSource(name: String, manifestUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = manifestUrl.trim()
            val (detectedName, descriptors) = stremioCatalogClient.fetchManifestCatalogs(cleanUrl, name).getOrThrow()
            if (descriptors.isEmpty()) error("No movie or series catalogs found in manifest")
            if (vodCatalogSourceDao.countByUrl(cleanUrl) == 0) {
                vodCatalogSourceDao.insert(
                    VodCatalogSourceEntity(
                        name = name.ifBlank { detectedName },
                        manifestUrl = cleanUrl
                    )
                )
            }
            name.ifBlank { detectedName }
        }
    }

    suspend fun removeCatalogSource(id: Long) = withContext(Dispatchers.IO) {
        vodCatalogSourceDao.deleteById(id)
    }

    suspend fun fetchExternalCatalogShelves(sources: List<VodCatalogSourceEntity>): List<ExternalCatalogShelf> =
        withContext(Dispatchers.IO) {
            val shelves = mutableListOf<ExternalCatalogShelf>()
            for (src in sources.filter { it.isEnabled }) {
                val (_, descriptors) = stremioCatalogClient.fetchManifestCatalogs(src.manifestUrl, src.name)
                    .getOrNull() ?: continue
                for (desc in descriptors.take(4)) {
                    val items = stremioCatalogClient.fetchCatalogItems(desc, limit = 20).getOrNull().orEmpty()
                    if (items.isNotEmpty()) {
                        shelves.add(ExternalCatalogShelf(descriptor = desc, items = items))
                    }
                }
            }
            shelves
        }

    // --- Live Channel, Sports & Recording Operations ---

    suspend fun toggleFavorite(channel: ChannelEntity) = withContext(Dispatchers.IO) {
        channelDao.setFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun hideChannel(channelId: Long) = withContext(Dispatchers.IO) {
        channelDao.setHidden(channelId, true)
    }

    suspend fun markChannelWatched(channelId: Long) = withContext(Dispatchers.IO) {
        channelDao.markWatched(channelId, System.currentTimeMillis())
    }

    suspend fun getLastWatchedChannelOnce(): ChannelEntity? = withContext(Dispatchers.IO) {
        channelDao.getLastWatchedChannelOnce()
    }

    suspend fun clearEpgCache() = withContext(Dispatchers.IO) {
        epgDao.clearAll()
    }

    suspend fun clearAllWatchHistory() = withContext(Dispatchers.IO) {
        channelDao.clearAllWatchHistory()
        vodMovieDao.clearAllWatchHistory()
        vodSeriesDao.clearAllWatchHistory()
        vodEpisodeDao.clearAllWatchHistory()
    }

    suspend fun toggleFollowItem(item: FollowedSportsItemEntity, currentlyFollowed: Boolean) =
        withContext(Dispatchers.IO) {
            if (currentlyFollowed) followedDao.deleteById(item.id) else followedDao.upsert(item)
        }

    suspend fun scheduleRecording(recording: ScheduledRecordingEntity) = withContext(Dispatchers.IO) {
        recordingDao.insert(recording)
    }

    suspend fun deleteRecording(id: Long) = withContext(Dispatchers.IO) {
        recordingDao.deleteById(id)
    }

    suspend fun fetchSportsForDate(
        leagues: List<LeagueDefinition>,
        dateKeyYyyyMmDd: String,
        forceRefresh: Boolean = false
    ): List<SportEvent> = sportsService.fetchLeaguesForDate(leagues, dateKeyYyyyMmDd, forceRefresh)

    suspend fun fetchMatchCentre(event: SportEvent): MatchCentreDetail =
        sportsService.fetchMatchCentre(event)

    suspend fun fetchLeagueStandings(
        league: LeagueDefinition,
        forceRefresh: Boolean = false
    ): LeagueStandings? = sportsService.fetchStandings(league, forceRefresh)

    private val collegeSportsService by lazy { EspnCollegeService(httpClient, sportsService) }

    suspend fun fetchCollegeDirectory(
        league: LeagueDefinition,
        forceRefresh: Boolean = false
    ): CollegeSportDirectory = collegeSportsService.fetchCollegeDirectory(league, forceRefresh)

    suspend fun fetchCollegeConferenceTeams(
        league: LeagueDefinition,
        conference: CollegeConference,
        forceRefresh: Boolean = false
    ): List<CollegeTeamInfo> = collegeSportsService.fetchConferenceTeams(league, conference, forceRefresh)

    suspend fun fetchCollegeConferenceGames(
        league: LeagueDefinition,
        conferenceId: String,
        dateKeyYyyyMmDd: String
    ): List<SportEvent> = collegeSportsService.fetchConferenceScoreboard(league, conferenceId, dateKeyYyyyMmDd)

    suspend fun fetchCollegeTeamSchedule(
        league: LeagueDefinition,
        team: CollegeTeamInfo,
        forceRefresh: Boolean = false
    ): TeamScheduleDetail = collegeSportsService.fetchTeamSchedule(league, team, forceRefresh)

    suspend fun searchChannelsOnce(query: String, limit: Int = 40): List<ChannelEntity> =
        withContext(Dispatchers.IO) { channelDao.searchChannelsOnce(query.trim(), limit) }
}
