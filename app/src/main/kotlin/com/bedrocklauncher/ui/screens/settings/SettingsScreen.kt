package com.bedrocklauncher.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bedrocklauncher.model.Formatters
import com.bedrocklauncher.model.LauncherAccent
import com.bedrocklauncher.ui.LauncherUiState
import com.bedrocklauncher.ui.components.BeveledPrimaryButton
import com.bedrocklauncher.ui.components.LauncherConfirmDialog
import com.bedrocklauncher.ui.components.LauncherOutlineButton
import com.bedrocklauncher.ui.components.StatusTag
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

@Composable
fun SettingsScreen(
    state: LauncherUiState,
    onSaveEndpoint: (String) -> Unit,
    onSyncCatalog: () -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleAutoCheck: (Boolean) -> Unit,
    onToggleAutoVerify: (Boolean) -> Unit,
    onToggleKeepPackages: (Boolean) -> Unit,
    onTogglePromptBackup: (Boolean) -> Unit,
    onToggleShowBetaPreview: (Boolean) -> Unit,
    onSelectAccent: (LauncherAccent) -> Unit,
    onSaveRuntimePackage: (String) -> Unit,
    onCreateBackup: (String) -> Unit,
    onDeleteBackup: (String) -> Unit,
    onClearAllPackages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current
    var endpointDraft by remember(state.settings.catalogEndpointUrl) {
        mutableStateOf(state.settings.catalogEndpointUrl)
    }
    var runtimePkgDraft by remember(state.settings.customRuntimePackage) {
        mutableStateOf(state.settings.customRuntimePackage)
    }
    var backupLabelDraft by remember { mutableStateOf("Manual Snapshot") }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "SETTINGS",
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 17.sp),
            color = palette.textPrimary
        )

        // Two-column landscape grid for clean density
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Backend Catalogue & Update Checker
                SettingsSection("BACKEND & UPDATE CHECKER") {
                    Text(
                        text = "Configure your HTTPS catalogue manifest endpoint. Release URLs are never hardcoded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = endpointDraft,
                        onValueChange = { endpointDraft = it },
                        placeholder = { Text("https://releases.yourdomain.com/manifest.json", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accentHighlight,
                            unfocusedBorderColor = palette.border,
                            focusedContainerColor = palette.canvasBg,
                            unfocusedContainerColor = palette.canvasBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BeveledPrimaryButton(
                            text = "Save URL",
                            height = 36.dp,
                            onClick = { onSaveEndpoint(endpointDraft) }
                        )
                        LauncherOutlineButton(
                            text = "Check Now",
                            leadingIcon = Icons.Outlined.CloudSync,
                            onClick = {
                                onSaveEndpoint(endpointDraft)
                                onSyncCatalog()
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ToggleRow("Auto-check updates on launch", state.settings.autoCheckUpdates, onToggleAutoCheck)
                }

                // Download Preferences
                SettingsSection("DOWNLOAD & SECURITY") {
                    ToggleRow("Wi-Fi only downloads", state.settings.wifiOnlyDownloads, onToggleWifiOnly)
                    ToggleRow("Verify SHA-256 package integrity", state.settings.autoVerifyIntegrity, onToggleAutoVerify)
                    ToggleRow("Keep cached APK archives after install", state.settings.keepDownloadedPackages, onToggleKeepPackages)
                }

                // Storage Management
                SettingsSection("STORAGE MANAGEMENT") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cached packages", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                "${state.downloadedVersionIds.size} file(s) • ${Formatters.formatBytes(state.storageUsageBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        LauncherOutlineButton(
                            text = "Clear Cache",
                            leadingIcon = Icons.Outlined.DeleteOutline,
                            tint = palette.danger,
                            onClick = { showClearDialog = true }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Version Management & Runtime Package
                SettingsSection("VERSION & RUNTIME INTEGRATION") {
                    ToggleRow("Show Beta & Preview channels", state.settings.showBetaAndPreviewChannels, onToggleShowBetaPreview)
                    ToggleRow("Prompt world backup before downgrading", state.settings.promptWorldBackupOnDowngrade, onTogglePromptBackup)
                    Spacer(Modifier.height(6.dp))
                    Text("Target Android package name", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = runtimePkgDraft,
                            onValueChange = { runtimePkgDraft = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accentHighlight,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.canvasBg,
                                unfocusedContainerColor = palette.canvasBg
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        LauncherOutlineButton("Apply", onClick = { onSaveRuntimePackage(runtimePkgDraft) })
                    }
                }

                // World Backups
                SettingsSection("WORLD BACKUP & RESTORE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = backupLabelDraft,
                            onValueChange = { backupLabelDraft = it },
                            placeholder = { Text("Backup label", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accentHighlight,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.canvasBg,
                                unfocusedContainerColor = palette.canvasBg
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        LauncherOutlineButton(
                            text = "Backup",
                            leadingIcon = Icons.Outlined.Backup,
                            onClick = { onCreateBackup(backupLabelDraft) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.backups.isEmpty()) {
                        Text("No backups saved yet.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    } else {
                        state.backups.take(4).forEach { backup ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(backup.label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    Text(
                                        "v${backup.sourceVersionName} • ${Formatters.formatBytes(backup.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                                LauncherOutlineButton(
                                    text = "Delete",
                                    tint = palette.danger,
                                    onClick = { onDeleteBackup(backup.id) }
                                )
                            }
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                        }
                    }
                }

                // Theme Accent
                SettingsSection("THEME ACCENT") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LauncherAccent.entries.forEach { accent ->
                            val selected = accent == state.settings.accent
                            Text(
                                text = accent.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else palette.textSecondary,
                                modifier = Modifier
                                    .background(if (selected) palette.accentBase else palette.canvasBg, RoundedCornerShape(3.dp))
                                    .border(1.dp, if (selected) palette.accentHighlight else palette.border, RoundedCornerShape(3.dp))
                                    .clickable { onSelectAccent(accent) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // App Info & Android Limitations
                SettingsSection("APP INFO & ANDROID NOTES") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Bedrock Launcher v1.0.0", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        StatusTag("API ${state.deviceSdk}", palette.info)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "ABIs: ${state.deviceAbis.joinToString()}\n" +
                            "Android requires user confirmation for APK installs, forbids in-place downgrades of signed apps, and restricts silent access to /Android/data/ on Android 11+. This launcher integrates cleanly with those platform rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        LauncherConfirmDialog(
            title = "Clear Downloaded Cache?",
            message = "Delete all cached APK archives (${Formatters.formatBytes(state.storageUsageBytes)}) from launcher storage?",
            confirmLabel = "Clear All",
            isDestructive = true,
            onConfirm = {
                onClearAllPackages()
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalLauncherPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(3.dp))
            .border(1.dp, palette.border, RoundedCornerShape(3.dp))
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp), color = palette.textMuted)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accentBase,
                uncheckedThumbColor = palette.textMuted,
                uncheckedTrackColor = palette.canvasBg
            )
        )
    }
}
