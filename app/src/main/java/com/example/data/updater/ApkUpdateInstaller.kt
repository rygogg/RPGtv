package com.example.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

sealed class UpdateInstallState {
    data object Idle : UpdateInstallState()
    data class Downloading(
        val progress: Float, // -1f if indeterminate, else 0f..1f
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateInstallState()
    data class NeedsUnknownAppsPermission(val apkPath: String) : UpdateInstallState()
    data class ReadyToInstall(val apkPath: String) : UpdateInstallState()
    data class Error(val message: String) : UpdateInstallState()
}

enum class LaunchInstallResult {
    LAUNCHED_INSTALLER,
    OPENED_UNKNOWN_SOURCES_SETTINGS,
    FAILED
}

/**
 * Downloads RPGtv.apk strictly from the allowlisted rygogg/RPGtv GitHub Releases URL into
 * app-private cache storage and launches Android's system package installer via FileProvider.
 * Works identically on Android phones, tablets, and Google TV / Onn 4K Pro devices.
 */
class ApkUpdateInstaller(private val httpClient: OkHttpClient) {

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = apkUrl.trim()
            require(
                cleanUrl.startsWith("https://github.com/${GitHubUpdateChecker.REPO_OWNER}/${GitHubUpdateChecker.REPO_NAME}/")
            ) {
                "Blocked untrusted update URL."
            }

            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            // Clean previous partial or old APK files
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val targetFile = File(updatesDir, "RPGtv-update.apk")
            val req = Request.Builder()
                .url(cleanUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "RPGtv-Updater/Android")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: error("Empty APK response")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastReportMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var firstChunkChecked = false
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            if (!firstChunkChecked) {
                                firstChunkChecked = true
                                // Verify APK / ZIP magic bytes ("PK") so HTML error pages are rejected
                                if (read < 2 || buffer[0] != 0x50.toByte() || buffer[1] != 0x4B.toByte()) {
                                    error("Downloaded file is not a valid APK package.")
                                }
                            }
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 120L || (totalBytes > 0 && downloadedBytes >= totalBytes)) {
                                lastReportMs = now
                                onProgress(downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (!targetFile.exists() || targetFile.length() < 1024L) {
                error("Downloaded APK appears incomplete.")
            }
            targetFile
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            // Fallback for Android TV builds where direct package URI isn't handled
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }.getOrDefault(false)
        }
    }

    fun launchSystemInstaller(context: Context, apkFile: File): LaunchInstallResult {
        if (!apkFile.exists()) return LaunchInstallResult.FAILED

        if (!canRequestPackageInstalls(context)) {
            val opened = openUnknownAppSourcesSettings(context)
            return if (opened) {
                LaunchInstallResult.OPENED_UNKNOWN_SOURCES_SETTINGS
            } else {
                LaunchInstallResult.FAILED
            }
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(installIntent) }.isSuccess) {
            LaunchInstallResult.LAUNCHED_INSTALLER
        } else {
            LaunchInstallResult.FAILED
        }
    }
}
