package com.example.data.updater

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val releasePageUrl: String,
    val isUpdateAvailable: Boolean
)

/**
 * Checks public GitHub Releases for rygogg/RPGtv and returns update metadata.
 * Uses only standard HTTPS GET requests (no REQUEST_INSTALL_PACKAGES or dynamic code loading).
 */
class GitHubUpdateChecker(private val httpClient: OkHttpClient) {
    companion object {
        const val REPO_OWNER = "rygogg"
        const val REPO_NAME = "RPGtv"
        const val LATEST_APK_PERMALINK = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/RPGtv.apk"
        const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"
        private const val LATEST_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    }

    suspend fun checkForUpdates(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val currentVersion = BuildConfig.VERSION_NAME
            val req = Request.Builder()
                .url(LATEST_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "RPGtv/$currentVersion (Android)")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching AppUpdateInfo(
                        currentVersion = currentVersion,
                        latestVersion = currentVersion,
                        tagName = "v$currentVersion",
                        releaseName = "No GitHub releases published yet",
                        releaseNotes = "Push to $REPO_OWNER/$REPO_NAME to trigger the automatic APK release workflow.",
                        apkDownloadUrl = LATEST_APK_PERMALINK,
                        releasePageUrl = RELEASES_PAGE_URL,
                        isUpdateAvailable = false
                    )
                }
                if (!resp.isSuccessful) {
                    error("GitHub Releases returned HTTP ${resp.code}")
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                val tag = root.optString("tag_name", "").trim()
                val latestClean = tag.removePrefix("v").removePrefix("V").ifBlank { currentVersion }
                val releaseName = root.optString("name").ifBlank { "RPGtv $tag" }
                val notes = root.optString("body", "").trim()
                val htmlUrl = sanitizeGitHubUrl(root.optString("html_url"), RELEASES_PAGE_URL)

                var apkUrl = LATEST_APK_PERMALINK
                val assets = root.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val name = a.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = sanitizeGitHubUrl(a.optString("browser_download_url"), LATEST_APK_PERMALINK)
                            break
                        }
                    }
                }

                AppUpdateInfo(
                    currentVersion = currentVersion,
                    latestVersion = latestClean,
                    tagName = tag.ifBlank { "v$latestClean" },
                    releaseName = releaseName,
                    releaseNotes = notes.ifBlank { "New RPGtv update ready to download." },
                    apkDownloadUrl = apkUrl,
                    releasePageUrl = htmlUrl,
                    isUpdateAvailable = isNewerVersion(latestClean, currentVersion)
                )
            }
        }
    }

    private fun sanitizeGitHubUrl(candidate: String?, fallback: String): String {
        val trimmed = candidate?.trim().orEmpty()
        return if (trimmed.startsWith("https://github.com/$REPO_OWNER/$REPO_NAME/")) {
            trimmed
        } else {
            fallback
        }
    }

    fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = parseVersionParts(latest)
        val currentParts = parseVersionParts(current)
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        return version
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .split(".")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
    }
}
