package com.bedrocklauncher.ui.screens.versions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bedrocklauncher.model.DownloadStatus
import com.bedrocklauncher.model.Formatters
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.model.ReleaseChannel
import com.bedrocklauncher.ui.LauncherUiState
import com.bedrocklauncher.ui.components.BeveledPrimaryButton
import com.bedrocklauncher.ui.components.EmptyStatePanel
import com.bedrocklauncher.ui.components.LauncherConfirmDialog
import com.bedrocklauncher.ui.components.LauncherOutlineButton
import com.bedrocklauncher.ui.components.LauncherProgressBar
import com.bedrocklauncher.ui.components.LoadingStateRow
import com.bedrocklauncher.ui.components.StatusTag
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

@Composable
fun VersionsScreen(
    state: LauncherUiState,
    onSelectActive: (MinecraftVersion) -> Unit,
    onDownloadOrDowngrade: (MinecraftVersion) -> Unit,
    onStartDowngradeWizard: (MinecraftVersion) -> Unit,
    onInstallDownloaded: (MinecraftVersion) -> Unit,
    onRemoveArchive: (String) -> Unit,
    onRequestUninstallRuntime: () -> Unit,
    onSyncCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Available, 1: Installed
    var searchQuery by remember { mutableStateOf("") }
    var channelFilter by remember { mutableStateOf<ReleaseChannel?>(null) }
    var focusedVersionId by remember(state.visibleVersions) {
        mutableStateOf(state.selectedVersion?.id ?: state.visibleVersions.firstOrNull()?.id)
    }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val filteredVersions = remember(state.visibleVersions, state.downloadedVersionIds, state.installedRuntime, selectedTab, searchQuery, channelFilter) {
        state.visibleVersions.filter { ver ->
            val matchesSearch = searchQuery.isBlank() ||
                ver.versionName.contains(searchQuery, ignoreCase = true) ||
                ver.releaseNotes.contains(searchQuery, ignoreCase = true)
            val matchesChannel = channelFilter == null || ver.channel == channelFilter
            val matchesTab = if (selectedTab == 0) {
                true
            } else {
                ver.id in state.downloadedVersionIds || state.installedRuntime?.versionName == ver.versionName
            }
            matchesSearch && matchesChannel && matchesTab
        }
    }

    val focusedVersion = filteredVersions.firstOrNull { it.id == focusedVersionId }
        ?: filteredVersions.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header row with tabs & refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "VERSION MANAGER",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 17.sp),
                    color = palette.textPrimary
                )
                Spacer(Modifier.width(8.dp))
                TabButton(label = "Available (${state.visibleVersions.size})", selected = selectedTab == 0) { selectedTab = 0 }
                TabButton(
                    label = "Installed / Cached (${(state.downloadedVersionIds.size + if (state.installedRuntime != null) 1 else 0)})",
                    selected = selectedTab == 1
                ) { selectedTab = 1 }
            }

            LauncherOutlineButton(
                text = "Refresh Catalogue",
                leadingIcon = Icons.Outlined.Refresh,
                onClick = onSyncCatalog
            )
        }

        Spacer(Modifier.height(10.dp))

        // Search + channel filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search version (e.g. 1.20.81)…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accentHighlight,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            )
            FilterChipButton("ALL", channelFilter == null) { channelFilter = null }
            FilterChipButton("RELEASE", channelFilter == ReleaseChannel.RELEASE) { channelFilter = ReleaseChannel.RELEASE }
            FilterChipButton("PREVIEW", channelFilter == ReleaseChannel.PREVIEW) { channelFilter = ReleaseChannel.PREVIEW }
        }

        Spacer(Modifier.height(10.dp))

        if (state.catalog.isLoading) {
            LoadingStateRow("Checking catalogue backend for new releases…")
            Spacer(Modifier.height(10.dp))
        }

        // Split landscape layout: version list left (56%), detail pane right (44%)
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredVersions.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Outlined.History,
                    title = if (selectedTab == 1) "No installed or cached versions yet" else "No matching versions",
                    subtitle = if (selectedTab == 1) "Download a release from the Available tab to manage it here." else "Try clearing the search filter.",
                    actionLabel = if (selectedTab == 1) "Browse Available" else "Clear Filter",
                    onAction = {
                        if (selectedTab == 1) selectedTab = 0 else {
                            searchQuery = ""
                            channelFilter = null
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(0.56f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredVersions, key = { it.id }) { version ->
                        val isFocused = version.id == focusedVersion?.id
                        val isActive = version.id == state.selectedVersion?.id
                        val isInstalled = state.installedRuntime?.versionName == version.versionName
                        val isDownloaded = version.id in state.downloadedVersionIds
                        val isOlder = state.installedRuntime != null && version.versionCode < state.installedRuntime.versionCode
                        val activeTask = state.downloads.firstOrNull {
                            it.versionId == version.id && it.status in setOf(
                                DownloadStatus.DOWNLOADING,
                                DownloadStatus.VERIFYING,
                                DownloadStatus.PAUSED
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isFocused) palette.surfaceElevated else palette.surface, RoundedCornerShape(3.dp))
                                .border(
                                    1.dp,
                                    if (isFocused) palette.accentHighlight else palette.border,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { focusedVersionId = version.id }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = version.versionName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    if (version.isLatest) StatusTag("LATEST", palette.accentHighlight)
                                    if (version.channel != ReleaseChannel.RELEASE) StatusTag(version.channel.name, palette.warning)
                                    if (isInstalled) StatusTag("INSTALLED", palette.info)
                                    else if (isDownloaded) StatusTag("CACHED", palette.accentHighlight)
                                    else if (isOlder) StatusTag("DOWNGRADE", palette.warning)
                                }
                                Text(
                                    text = Formatters.formatBytes(version.fileSizeBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Released ${version.releaseDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                if (isActive) {
                                    Text(
                                        text = "ACTIVE ON HOME",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = palette.accentHighlight
                                    )
                                }
                            }
                            if (activeTask != null) {
                                Spacer(Modifier.height(6.dp))
                                LauncherProgressBar(progress = activeTask.progressFraction)
                            }
                        }
                    }
                }
            }

            // Detail Inspector Pane
            if (focusedVersion != null) {
                val isInstalled = state.installedRuntime?.versionName == focusedVersion.versionName
                val isDownloaded = focusedVersion.id in state.downloadedVersionIds
                val isDowngrade = state.installedRuntime != null && focusedVersion.versionCode < state.installedRuntime.versionCode
                val isActive = state.selectedVersion?.id == focusedVersion.id

                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                        .background(palette.surface, RoundedCornerShape(3.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(3.dp))
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Minecraft ${focusedVersion.versionName}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.textPrimary
                            )
                            StatusTag(focusedVersion.channel.name, if (focusedVersion.channel == ReleaseChannel.RELEASE) palette.accentHighlight else palette.warning)
                        }
                        Text(
                            text = "Code ${focusedVersion.versionCode} • Released ${focusedVersion.releaseDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = palette.border)
                        Spacer(Modifier.height(10.dp))

                        Text("RELEASE NOTES", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = focusedVersion.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )

                        Spacer(Modifier.height(12.dp))
                        Text("COMPATIBILITY & INTEGRITY", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        Spacer(Modifier.height(4.dp))
                        MetaLine("Package Size", Formatters.formatBytes(focusedVersion.fileSizeBytes))
                        MetaLine("Min Android API", "API ${focusedVersion.compatibility.minSdk}+ (Device: ${state.deviceSdk})")
                        MetaLine("Supported ABIs", focusedVersion.compatibility.supportedAbis.joinToString())
                        MetaLine("World Format", "v${focusedVersion.compatibility.worldFormatVersion}")
                        MetaLine("SHA-256", focusedVersion.sha256.take(18) + "…")
                        if (focusedVersion.compatibility.notes.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = focusedVersion.compatibility.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDowngrade) palette.warning else palette.textSecondary,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = palette.border)
                    Spacer(Modifier.height(10.dp))

                    // Action buttons
                    if (!isActive) {
                        LauncherOutlineButton(
                            text = "Set as Active Version",
                            leadingIcon = Icons.Outlined.CheckCircle,
                            onClick = { onSelectActive(focusedVersion) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                    }

                    when {
                        isInstalled -> {
                            LauncherOutlineButton(
                                text = "Uninstall Installed Runtime",
                                leadingIcon = Icons.Outlined.DeleteOutline,
                                tint = palette.danger,
                                onClick = onRequestUninstallRuntime,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        isDownloaded -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                BeveledPrimaryButton(
                                    text = if (isDowngrade) "Downgrade Install" else "Install Package",
                                    leadingIcon = Icons.Outlined.InstallMobile,
                                    height = 40.dp,
                                    onClick = {
                                        if (isDowngrade) onStartDowngradeWizard(focusedVersion)
                                        else onInstallDownloaded(focusedVersion)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                LauncherOutlineButton(
                                    text = "Delete",
                                    tint = palette.danger,
                                    onClick = { pendingDeleteId = focusedVersion.id }
                                )
                            }
                        }
                        else -> {
                            BeveledPrimaryButton(
                                text = if (isDowngrade) "Start Downgrade Workflow" else "Download Release",
                                leadingIcon = if (isDowngrade) Icons.Outlined.History else Icons.Outlined.Download,
                                height = 40.dp,
                                onClick = { onDownloadOrDowngrade(focusedVersion) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteId?.let { id ->
        LauncherConfirmDialog(
            title = "Remove Cached Package?",
            message = "This removes the downloaded APK archive from launcher storage. Any installed game data stays untouched.",
            confirmLabel = "Remove",
            isDestructive = true,
            onConfirm = {
                onRemoveArchive(id)
                pendingDeleteId = null
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun TabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLauncherPalette.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
        color = if (selected) palette.accentHighlight else palette.textSecondary,
        modifier = Modifier
            .background(if (selected) palette.surfaceElevated else Color.Transparent, RoundedCornerShape(3.dp))
            .border(1.dp, if (selected) palette.accentHighlight else palette.border, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}

@Composable
private fun FilterChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLauncherPalette.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) Color.White else palette.textSecondary,
        modifier = Modifier
            .background(if (selected) palette.accentBase else palette.surface, RoundedCornerShape(3.dp))
            .border(1.dp, if (selected) palette.accentHighlight else palette.border, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    )
}

@Composable
private fun MetaLine(label: String, value: String) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        Text(value, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
    }
}
