package com.bedrocklauncher.ui.screens.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bedrocklauncher.model.DownloadStatus
import com.bedrocklauncher.model.DownloadTask
import com.bedrocklauncher.model.Formatters
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.ui.LauncherUiState
import com.bedrocklauncher.ui.components.BeveledPrimaryButton
import com.bedrocklauncher.ui.components.EmptyStatePanel
import com.bedrocklauncher.ui.components.LauncherOutlineButton
import com.bedrocklauncher.ui.components.LauncherProgressBar
import com.bedrocklauncher.ui.components.StatusTag
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

@Composable
fun DownloadsScreen(
    state: LauncherUiState,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onInstallVersion: (MinecraftVersion) -> Unit,
    onOpenVersions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "DOWNLOAD MANAGER",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 17.sp),
                    color = palette.textPrimary
                )
                Text(
                    text = "Resumable HTTPS downloads with SHA-256 verification • Storage used: ${Formatters.formatBytes(state.storageUsageBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            LauncherOutlineButton(
                text = "Browse Versions",
                leadingIcon = Icons.Outlined.Download,
                onClick = onOpenVersions
            )
        }

        Spacer(Modifier.height(12.dp))

        if (state.downloads.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Outlined.Download,
                title = "No downloads yet",
                subtitle = "Select a Bedrock release in Version Manager to queue an authorized package download.",
                actionLabel = "Open Version Manager",
                onAction = onOpenVersions
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.downloads, key = { it.id }) { task ->
                    val matchingVersion = state.visibleVersions.firstOrNull { it.id == task.versionId }
                    DownloadTaskRow(
                        task = task,
                        onPause = { onPause(task.id) },
                        onResume = { onResume(task.id) },
                        onRetry = { onRetry(task.id) },
                        onCancel = { onCancel(task.id) },
                        onRemove = { onRemoveHistory(task.id) },
                        onInstall = matchingVersion?.let { ver -> { onInstallVersion(ver) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadTaskRow(
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    onInstall: (() -> Unit)?
) {
    val palette = LocalLauncherPalette.current
    val tagColor = when (task.status) {
        DownloadStatus.DOWNLOADING -> palette.accentHighlight
        DownloadStatus.VERIFYING -> palette.info
        DownloadStatus.READY_TO_INSTALL, DownloadStatus.COMPLETED -> palette.accentHighlight
        DownloadStatus.PAUSED, DownloadStatus.QUEUED -> palette.warning
        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> palette.danger
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(3.dp))
            .border(1.dp, palette.border, RoundedCornerShape(3.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Minecraft ${task.versionName}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                StatusTag(label = task.status.name.replace('_', ' '), color = tagColor)
            }

            Text(
                text = when (task.status) {
                    DownloadStatus.DOWNLOADING -> {
                        val eta = Formatters.formatEta(task.totalBytes - task.downloadedBytes, task.speedBytesPerSec)
                        "${task.progressPercent}% • ${Formatters.formatSpeed(task.speedBytesPerSec)} • ETA $eta"
                    }
                    else -> "${Formatters.formatBytes(task.downloadedBytes)} / ${Formatters.formatBytes(task.totalBytes)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }

        Spacer(Modifier.height(8.dp))
        LauncherProgressBar(progress = task.progressFraction, color = tagColor)

        if (!task.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = task.errorMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = if (task.status == DownloadStatus.FAILED) palette.danger else palette.warning
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (task.status) {
                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                    LauncherOutlineButton("Pause", onClick = onPause, leadingIcon = Icons.Outlined.Pause)
                    Spacer(Modifier.padding(start = 6.dp))
                    LauncherOutlineButton("Cancel", onClick = onCancel, leadingIcon = Icons.Outlined.Cancel, tint = palette.danger)
                }
                DownloadStatus.PAUSED -> {
                    LauncherOutlineButton("Resume", onClick = onResume, leadingIcon = Icons.Outlined.PlayArrow, tint = palette.accentHighlight)
                    Spacer(Modifier.padding(start = 6.dp))
                    LauncherOutlineButton("Cancel", onClick = onCancel, leadingIcon = Icons.Outlined.Cancel, tint = palette.danger)
                }
                DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                    LauncherOutlineButton("Retry", onClick = onRetry, leadingIcon = Icons.Outlined.Refresh, tint = palette.warning)
                    Spacer(Modifier.padding(start = 6.dp))
                    LauncherOutlineButton("Remove", onClick = onRemove, leadingIcon = Icons.Outlined.DeleteOutline)
                }
                DownloadStatus.READY_TO_INSTALL, DownloadStatus.COMPLETED -> {
                    if (onInstall != null) {
                        BeveledPrimaryButton("Install", onClick = onInstall, height = 36.dp, leadingIcon = Icons.Outlined.InstallMobile)
                        Spacer(Modifier.padding(start = 6.dp))
                    }
                    LauncherOutlineButton("Clear", onClick = onRemove, leadingIcon = Icons.Outlined.DeleteOutline)
                }
                DownloadStatus.VERIFYING -> {
                    Text("Checking SHA-256 digest…", style = MaterialTheme.typography.bodySmall, color = palette.info)
                }
            }
        }
    }
}
