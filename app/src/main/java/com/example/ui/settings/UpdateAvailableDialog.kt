package com.example.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.updater.AppUpdateInfo
import com.example.data.updater.UpdateInstallState
import com.example.ui.theme.BroadcastNavy
import com.example.ui.theme.BroadcastObsidian
import com.example.ui.theme.StadiumEmerald
import com.example.ui.theme.tvFocusRing
import java.util.Locale

/**
 * TV- and phone-friendly Update Available prompt backed by rygogg/RPGtv GitHub Releases.
 * Supports one-click in-app APK download with live progress and direct Android installer launch.
 */
@Composable
fun UpdateAvailableDialog(
    updateInfo: AppUpdateInfo,
    installState: UpdateInstallState,
    savedDownloaderCode: String,
    onDownloadAndInstall: () -> Unit,
    onRetryInstall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDownloading = installState is UpdateInstallState.Downloading

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = BroadcastNavy,
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = StadiumEmerald,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "RPGtv ${updateInfo.tagName} Available",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Installed: v${updateInfo.currentVersion}  →  Latest: v${updateInfo.latestVersion}",
                    style = MaterialTheme.typography.labelLarge,
                    color = StadiumEmerald
                )

                if (updateInfo.releaseNotes.isNotBlank()) {
                    Text(
                        text = updateInfo.releaseNotes.take(260),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (installState) {
                    is UpdateInstallState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (installState.progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { installState.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = BroadcastObsidian
                                )
                                val dlMb = installState.downloadedBytes / (1024f * 1024f)
                                val totMb = installState.totalBytes / (1024f * 1024f)
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Downloading RPGtv.apk... %.1f / %.1f MB (%d%%)",
                                        dlMb,
                                        totMb,
                                        (installState.progress * 100).toInt()
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = BroadcastObsidian
                                )
                                val dlMb = installState.downloadedBytes / (1024f * 1024f)
                                Text(
                                    text = String.format(Locale.US, "Downloading RPGtv.apk... %.1f MB", dlMb),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    is UpdateInstallState.NeedsUnknownAppsPermission -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BroadcastObsidian,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "APK downloaded! Allow 'Install unknown apps' for RPGtv in Android settings once, then press Install Now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    is UpdateInstallState.ReadyToInstall -> {
                        Text(
                            text = "APK downloaded. Tap Install Now if the Android installer didn't stay open.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StadiumEmerald
                        )
                    }

                    is UpdateInstallState.Error -> {
                        Text(
                            text = "Update error: ${installState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    UpdateInstallState.Idle -> {
                        if (savedDownloaderCode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BroadcastObsidian,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Backup Downloader Code: $savedDownloaderCode",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val readyPath = when (installState) {
                is UpdateInstallState.NeedsUnknownAppsPermission -> installState.apkPath
                is UpdateInstallState.ReadyToInstall -> installState.apkPath
                else -> null
            }
            Button(
                onClick = {
                    if (readyPath != null) {
                        onRetryInstall(readyPath)
                    } else {
                        onDownloadAndInstall()
                    }
                },
                enabled = !isDownloading,
                modifier = Modifier
                    .tvFocusRing(RoundedCornerShape(24.dp))
                    .testTag("update_dialog_install_btn")
            ) {
                Icon(
                    imageVector = if (readyPath != null) Icons.Filled.InstallMobile else Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        isDownloading -> "Downloading..."
                        readyPath != null -> "Install Now"
                        else -> "Update Now"
                    }
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isDownloading,
                modifier = Modifier
                    .tvFocusRing(RoundedCornerShape(24.dp))
                    .testTag("update_dialog_later_btn")
            ) {
                Text("Later")
            }
        }
    )
}
