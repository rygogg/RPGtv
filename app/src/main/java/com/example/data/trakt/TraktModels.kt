package com.example.data.trakt

enum class TraktMediaType(val apiPath: String, val label: String) {
    MOVIE("movies", "Movie"),
    SHOW("shows", "Show"),
    EPISODE("episodes", "Episode")
}

data class TraktIds(
    val trakt: Int,
    val slug: String = "",
    val imdb: String = "",
    val tmdb: Int = 0
)

data class TraktMediaItem(
    val type: TraktMediaType,
    val title: String,
    val year: Int? = null,
    val ids: TraktIds,
    val overview: String = "",
    val rating: Double = 0.0,
    val runtimeMin: Int = 0,
    val genres: List<String> = emptyList(),
    val status: String = "",
    val network: String = "",
    val watchedAtIso: String = "",
    val plays: Int = 0,
    val historyEntryId: Long = 0L,
    val episodeSeason: Int? = null,
    val episodeNumber: Int? = null,
    val episodeTitle: String = "",
    val episodeTraktId: Int? = null
)

data class TraktUpNextShow(
    val show: TraktMediaItem,
    val airedEpisodes: Int,
    val completedEpisodes: Int,
    val nextSeason: Int,
    val nextEpisodeNumber: Int,
    val nextEpisodeTitle: String,
    val nextEpisodeTraktId: Int
)

data class TraktUserStats(
    val moviesWatched: Int = 0,
    val showsWatched: Int = 0,
    val episodesWatched: Int = 0,
    val minutesWatched: Int = 0
)

data class TraktDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val expiresInSec: Int,
    val intervalSec: Int,
    val createdAtMs: Long = System.currentTimeMillis()
)

sealed class DeviceTokenPollResult {
    data object Pending : DeviceTokenPollResult()
    data class Authorized(
        val accessToken: String,
        val refreshToken: String,
        val expiresAtEpochSec: Long
    ) : DeviceTokenPollResult()
    data object SlowDown : DeviceTokenPollResult()
    data class Failed(val message: String) : DeviceTokenPollResult()
}
