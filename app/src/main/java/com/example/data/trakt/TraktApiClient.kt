package com.example.data.trakt

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Trakt API v2 client supporting OAuth 2.0 Device Code authentication (TV & mobile friendly),
 * token refresh, watchlist, watched history, Up Next show progress, search, trending, and real-time scrobbling.
 */
class TraktApiClient(
    private val httpClient: OkHttpClient,
    private val tokenStore: TraktTokenStore
) {
    private val baseUrl = "https://api.trakt.tv"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val clientId: String
        get() = BuildConfig.TRAKT_CLIENT_ID.trim()

    private val clientSecret: String
        get() = BuildConfig.TRAKT_CLIENT_SECRET.trim()

    fun isConfigured(): Boolean {
        return clientId.isNotBlank() &&
            clientSecret.isNotBlank() &&
            !clientId.startsWith("YOUR_") &&
            !clientSecret.startsWith("YOUR_")
    }

    // --- OAuth 2.0 Device Code Flow ---

    suspend fun requestDeviceCode(): Result<TraktDeviceCode> = withContext(Dispatchers.IO) {
        runCatching {
            require(isConfigured()) {
                "Add TRAKT_CLIENT_ID and TRAKT_CLIENT_SECRET in the AI Studio Secrets panel first."
            }
            val payload = JSONObject().put("client_id", clientId)
            val bodyStr = executeJsonPost("$baseUrl/oauth/device/code", payload, accessToken = null)
            val obj = JSONObject(bodyStr)
            TraktDeviceCode(
                deviceCode = obj.getString("device_code"),
                userCode = obj.getString("user_code"),
                verificationUrl = obj.optString("verification_url", "https://trakt.tv/activate"),
                expiresInSec = obj.optInt("expires_in", 600),
                intervalSec = obj.optInt("interval", 5).coerceAtLeast(3)
            )
        }
    }

    suspend fun pollDeviceToken(deviceCode: String): DeviceTokenPollResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject()
                .put("code", deviceCode)
                .put("client_id", clientId)
                .put("client_secret", clientSecret)
            val req = Request.Builder()
                .url("$baseUrl/oauth/device/token")
                .header("Content-Type", "application/json")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", clientId)
                .header("User-Agent", "RPGtv/1.0 (Android)")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                when (resp.code) {
                    200 -> {
                        val obj = JSONObject(resp.body?.string().orEmpty())
                        val access = obj.getString("access_token")
                        val refresh = obj.getString("refresh_token")
                        val createdAt = obj.optLong("created_at", System.currentTimeMillis() / 1000L)
                        val expiresIn = obj.optLong("expires_in", 7_776_000L)
                        val expiresAt = createdAt + expiresIn
                        tokenStore.saveTokens(access, refresh, expiresAt)
                        val username = fetchUsernameInternal(access)
                        if (username.isNotBlank()) tokenStore.saveUsername(username)
                        DeviceTokenPollResult.Authorized(access, refresh, expiresAt)
                    }
                    400 -> DeviceTokenPollResult.Pending
                    429 -> DeviceTokenPollResult.SlowDown
                    404 -> DeviceTokenPollResult.Failed("Invalid activation code. Please try again.")
                    409 -> DeviceTokenPollResult.Failed("Code was already used. Request a new code.")
                    410 -> DeviceTokenPollResult.Failed("Activation code expired. Tap Connect to get a new code.")
                    418 -> DeviceTokenPollResult.Failed("Authorization was denied in Trakt.")
                    else -> DeviceTokenPollResult.Failed("Trakt auth error (HTTP ${resp.code}).")
                }
            }
        } catch (e: Exception) {
            DeviceTokenPollResult.Failed(e.message ?: "Network error while checking Trakt authorization.")
        }
    }

    suspend fun disconnect(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = tokenStore.getSessionOnce()
            if (session.accessToken.isNotBlank() && isConfigured()) {
                val payload = JSONObject()
                    .put("token", session.accessToken)
                    .put("client_id", clientId)
                    .put("client_secret", clientSecret)
                runCatching { executeJsonPost("$baseUrl/oauth/revoke", payload, accessToken = null) }
            }
            tokenStore.clearSession()
        }
    }

    private suspend fun getValidAccessToken(): String? {
        val session = tokenStore.getSessionOnce()
        if (!session.isConnected) return null
        if (!session.isExpired) return session.accessToken

        // Refresh expired OAuth token
        if (session.refreshToken.isBlank() || !isConfigured()) {
            tokenStore.clearSession()
            return null
        }
        return try {
            val payload = JSONObject()
                .put("refresh_token", session.refreshToken)
                .put("client_id", clientId)
                .put("client_secret", clientSecret)
                .put("redirect_uri", "urn:ietf:wg:oauth:2.0:oob")
                .put("grant_type", "refresh_token")
            val bodyStr = executeJsonPost("$baseUrl/oauth/token", payload, accessToken = null)
            val obj = JSONObject(bodyStr)
            val newAccess = obj.getString("access_token")
            val newRefresh = obj.getString("refresh_token")
            val createdAt = obj.optLong("created_at", System.currentTimeMillis() / 1000L)
            val expiresIn = obj.optLong("expires_in", 7_776_000L)
            tokenStore.saveTokens(newAccess, newRefresh, createdAt + expiresIn)
            newAccess
        } catch (_: Exception) {
            tokenStore.clearSession()
            null
        }
    }

    private fun fetchUsernameInternal(accessToken: String): String {
        return try {
            val body = executeGet("$baseUrl/users/settings", accessToken) ?: return ""
            val root = JSONObject(body)
            root.optJSONObject("user")?.optString("username").orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    // --- User Profile & Stats ---

    suspend fun fetchUserStats(): Result<TraktUserStats> = withContext(Dispatchers.IO) {
        runCatching {
            val token = getValidAccessToken() ?: error("Not signed in to Trakt")
            val body = executeGet("$baseUrl/users/me/stats", token) ?: error("Could not fetch Trakt stats")
            val root = JSONObject(body)
            val movies = root.optJSONObject("movies")
            val shows = root.optJSONObject("shows")
            val episodes = root.optJSONObject("episodes")
            TraktUserStats(
                moviesWatched = movies?.optInt("watched", 0) ?: 0,
                showsWatched = shows?.optInt("watched", 0) ?: 0,
                episodesWatched = episodes?.optInt("watched", 0) ?: 0,
                minutesWatched = (movies?.optInt("minutes", 0) ?: 0) + (episodes?.optInt("minutes", 0) ?: 0)
            )
        }
    }

    // --- Up Next (Active Show Progress) ---

    suspend fun fetchUpNextShows(): Result<List<TraktUpNextShow>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = getValidAccessToken() ?: error("Not signed in to Trakt")
            val watchedBody = executeGet("$baseUrl/sync/watched/shows?extended=noseasons", token)
                ?: return@runCatching emptyList()
            val arr = JSONArray(watchedBody)
            val candidates = mutableListOf<TraktMediaItem>()
            for (i in 0 until minOf(arr.length(), 14)) {
                val entry = arr.optJSONObject(i) ?: continue
                val showObj = entry.optJSONObject("show") ?: continue
                val item = parseShowOrMovie(showObj, TraktMediaType.SHOW)?.copy(
                    watchedAtIso = entry.optString("last_watched_at", ""),
                    plays = entry.optInt("plays", 0)
                ) ?: continue
                candidates.add(item)
            }

            val upNextList = mutableListOf<TraktUpNextShow>()
            for (show in candidates.sortedByDescending { it.watchedAtIso }.take(10)) {
                val progBody = executeGet(
                    "$baseUrl/shows/${show.ids.trakt}/progress/watched?hidden=false&specials=false",
                    token
                ) ?: continue
                val prog = JSONObject(progBody)
                val aired = prog.optInt("aired", 0)
                val completed = prog.optInt("completed", 0)
                val nextEp = prog.optJSONObject("next_episode") ?: continue
                val epIds = nextEp.optJSONObject("ids") ?: continue
                val epTraktId = epIds.optInt("trakt", 0)
                if (epTraktId <= 0) continue
                upNextList.add(
                    TraktUpNextShow(
                        show = show,
                        airedEpisodes = aired,
                        completedEpisodes = completed,
                        nextSeason = nextEp.optInt("season", 1),
                        nextEpisodeNumber = nextEp.optInt("number", 1),
                        nextEpisodeTitle = nextEp.optString("title", "Next Episode"),
                        nextEpisodeTraktId = epTraktId
                    )
                )
            }
            upNextList
        }
    }

    // --- Watchlist ---

    suspend fun fetchWatchlist(): Result<List<TraktMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = getValidAccessToken() ?: error("Not signed in to Trakt")
            val body = executeGet("$baseUrl/sync/watchlist?extended=full", token)
                ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val typeStr = obj.optString("type")
                    when (typeStr) {
                        "movie" -> obj.optJSONObject("movie")?.let { m ->
                            parseShowOrMovie(m, TraktMediaType.MOVIE)?.let { add(it) }
                        }
                        "show" -> obj.optJSONObject("show")?.let { s ->
                            parseShowOrMovie(s, TraktMediaType.SHOW)?.let { add(it) }
                        }
                    }
                }
            }
        }
    }

    suspend fun addToWatchlist(item: TraktMediaItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(item.ids.trakt > 0) { "Invalid Trakt ID" }
            val token = getValidAccessToken() ?: error("Connect Trakt first")
            val key = if (item.type == TraktMediaType.MOVIE) "movies" else "shows"
            val payload = JSONObject().put(
                key,
                JSONArray().put(JSONObject().put("ids", JSONObject().put("trakt", item.ids.trakt)))
            )
            executeJsonPost("$baseUrl/sync/watchlist", payload, token)
            Unit
        }
    }

    suspend fun removeFromWatchlist(item: TraktMediaItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(item.ids.trakt > 0) { "Invalid Trakt ID" }
            val token = getValidAccessToken() ?: error("Connect Trakt first")
            val key = if (item.type == TraktMediaType.MOVIE) "movies" else "shows"
            val payload = JSONObject().put(
                key,
                JSONArray().put(JSONObject().put("ids", JSONObject().put("trakt", item.ids.trakt)))
            )
            executeJsonPost("$baseUrl/sync/watchlist/remove", payload, token)
            Unit
        }
    }

    // --- Watched History ---

    suspend fun fetchHistory(limit: Int = 35): Result<List<TraktMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = getValidAccessToken() ?: error("Not signed in to Trakt")
            val body = executeGet("$baseUrl/sync/history?limit=$limit", token)
                ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val historyId = obj.optLong("id", 0L)
                    val watchedAt = obj.optString("watched_at", "")
                    when (obj.optString("type")) {
                        "movie" -> obj.optJSONObject("movie")?.let { m ->
                            parseShowOrMovie(m, TraktMediaType.MOVIE)?.copy(
                                watchedAtIso = watchedAt,
                                historyEntryId = historyId
                            )?.let { add(it) }
                        }
                        "episode" -> {
                            val showObj = obj.optJSONObject("show")
                            val epObj = obj.optJSONObject("episode")
                            if (showObj != null && epObj != null) {
                                val baseShow = parseShowOrMovie(showObj, TraktMediaType.EPISODE)
                                if (baseShow != null) {
                                    add(
                                        baseShow.copy(
                                            watchedAtIso = watchedAt,
                                            historyEntryId = historyId,
                                            episodeSeason = epObj.optInt("season", 1),
                                            episodeNumber = epObj.optInt("number", 1),
                                            episodeTitle = epObj.optString("title", ""),
                                            episodeTraktId = epObj.optJSONObject("ids")?.optInt("trakt", 0)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    suspend fun markWatched(item: TraktMediaItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(item.ids.trakt > 0) { "Invalid Trakt ID" }
            val token = getValidAccessToken() ?: error("Connect Trakt first")
            val key = when (item.type) {
                TraktMediaType.MOVIE -> "movies"
                TraktMediaType.SHOW -> "shows"
                TraktMediaType.EPISODE -> "episodes"
            }
            val targetId = if (item.type == TraktMediaType.EPISODE && (item.episodeTraktId ?: 0) > 0) {
                item.episodeTraktId!!
            } else {
                item.ids.trakt
            }
            val payload = JSONObject().put(
                key,
                JSONArray().put(JSONObject().put("ids", JSONObject().put("trakt", targetId)))
            )
            executeJsonPost("$baseUrl/sync/history", payload, token)
            Unit
        }
    }

    suspend fun markEpisodeWatched(episodeTraktId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(episodeTraktId > 0) { "Invalid episode ID" }
            val token = getValidAccessToken() ?: error("Connect Trakt first")
            val payload = JSONObject().put(
                "episodes",
                JSONArray().put(JSONObject().put("ids", JSONObject().put("trakt", episodeTraktId)))
            )
            executeJsonPost("$baseUrl/sync/history", payload, token)
            Unit
        }
    }

    suspend fun removeHistoryEntry(historyEntryId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(historyEntryId > 0L) { "Invalid history entry ID" }
            val token = getValidAccessToken() ?: error("Connect Trakt first")
            val payload = JSONObject().put("ids", JSONArray().put(historyEntryId))
            executeJsonPost("$baseUrl/sync/history/remove", payload, token)
            Unit
        }
    }

    // --- Search & Trending Discovery ---

    suspend fun searchCatalog(query: String): Result<List<TraktMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            require(isConfigured()) { "Configure TRAKT_CLIENT_ID in AI Studio Secrets to search Trakt." }
            val q = URLEncoder.encode(query.trim(), "UTF-8")
            val body = executeGet("$baseUrl/search/movie,show?query=$q&extended=full&limit=25", accessToken = null)
                ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    when (obj.optString("type")) {
                        "movie" -> obj.optJSONObject("movie")?.let { m ->
                            parseShowOrMovie(m, TraktMediaType.MOVIE)?.let { add(it) }
                        }
                        "show" -> obj.optJSONObject("show")?.let { s ->
                            parseShowOrMovie(s, TraktMediaType.SHOW)?.let { add(it) }
                        }
                    }
                }
            }
        }
    }

    suspend fun fetchTrending(): Result<List<TraktMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured()) return@runCatching emptyList()
            val showsBody = executeGet("$baseUrl/shows/trending?extended=full&limit=10", accessToken = null)
            val moviesBody = executeGet("$baseUrl/movies/trending?extended=full&limit=10", accessToken = null)
            buildList {
                if (showsBody != null) {
                    val arr = JSONArray(showsBody)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
                        parseShowOrMovie(obj, TraktMediaType.SHOW)?.let { add(it) }
                    }
                }
                if (moviesBody != null) {
                    val arr = JSONArray(moviesBody)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i)?.optJSONObject("movie") ?: continue
                        parseShowOrMovie(obj, TraktMediaType.MOVIE)?.let { add(it) }
                    }
                }
            }
        }
    }

    // --- Real-Time Playback Scrobbling (/scrobble/start, /pause, /stop) ---

    suspend fun scrobble(
        action: String, // "start", "pause", "stop"
        item: TraktMediaItem,
        progressPercent: Float
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(action in setOf("start", "pause", "stop")) { "Invalid scrobble action" }
            require(item.ids.trakt > 0) { "Invalid Trakt ID" }
            val token = getValidAccessToken() ?: error("Not signed in to Trakt")
            val pct = progressPercent.coerceIn(0f, 100f)
            val payload = JSONObject().put("progress", pct.toDouble())
            when (item.type) {
                TraktMediaType.MOVIE -> payload.put(
                    "movie",
                    JSONObject().put("ids", JSONObject().put("trakt", item.ids.trakt))
                )
                TraktMediaType.EPISODE -> {
                    val epId = item.episodeTraktId ?: item.ids.trakt
                    payload.put("episode", JSONObject().put("ids", JSONObject().put("trakt", epId)))
                }
                TraktMediaType.SHOW -> {
                    // For a show check-in without a specific episode ID, mark latest next episode or show movie fallback
                    payload.put("show", JSONObject().put("ids", JSONObject().put("trakt", item.ids.trakt)))
                }
            }
            executeJsonPost("$baseUrl/scrobble/$action", payload, token)
            Unit
        }
    }

    // --- Low-Level HTTP Helpers (never log secrets or tokens) ---

    private fun executeGet(url: String, accessToken: String?): String? {
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId)
            .header("User-Agent", "RPGtv/1.0 (Android)")
        if (!accessToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $accessToken")
        }
        httpClient.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun executeJsonPost(url: String, body: JSONObject, accessToken: String?): String {
        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId)
            .header("User-Agent", "RPGtv/1.0 (Android)")
            .post(body.toString().toRequestBody(jsonMediaType))
        if (!accessToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $accessToken")
        }
        httpClient.newCall(builder.build()).execute().use { resp ->
            val respStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                error("Trakt API returned HTTP ${resp.code}")
            }
            return respStr
        }
    }

    private fun parseShowOrMovie(obj: JSONObject, type: TraktMediaType): TraktMediaItem? {
        val title = obj.optString("title").trim()
        val idsObj = obj.optJSONObject("ids") ?: return null
        val traktId = idsObj.optInt("trakt", 0)
        if (title.isBlank() || traktId <= 0) return null

        val genresArr = obj.optJSONArray("genres")
        val genres = buildList {
            if (genresArr != null) {
                for (i in 0 until minOf(genresArr.length(), 4)) {
                    val g = genresArr.optString(i)
                    if (g.isNotBlank()) add(g)
                }
            }
        }
        val yearVal = obj.optInt("year", 0).takeIf { it > 1800 }
        return TraktMediaItem(
            type = type,
            title = title,
            year = yearVal,
            ids = TraktIds(
                trakt = traktId,
                slug = idsObj.optString("slug", ""),
                imdb = idsObj.optString("imdb", ""),
                tmdb = idsObj.optInt("tmdb", 0)
            ),
            overview = obj.optString("overview", ""),
            rating = obj.optDouble("rating", 0.0),
            runtimeMin = obj.optInt("runtime", 0),
            genres = genres,
            status = obj.optString("status", ""),
            network = obj.optString("network", "")
        )
    }
}
