package com.bedrocklauncher.ui.screens.downgrade

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bedrocklauncher.model.Formatters
import com.bedrocklauncher.model.InstalledVersion
import com.bedrocklauncher.ui.DowngradeSession
import com.bedrocklauncher.ui.components.BeveledPrimaryButton
import com.bedrocklauncher.ui.components.LauncherOutlineButton
import com.bedrocklauncher.ui.components.StatusTag
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

@Composable
fun DowngradeWizardDialog(
    session: DowngradeSession,
    installedRuntime: InstalledVersion?,
    isDownloaded: Boolean,
    onCreateBackup: (String) -> Unit,
    onSkipBackup: () -> Unit,
    onNextStep: (Int) -> Unit,
    onDownload: () -> Unit,
    onUninstallCurrent: () -> Unit,
    onInstallTarget: () -> Unit,
    onRefreshRuntime: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val steps = listOf("1. Compatibility", "2. World Backup", "3. Download & Verify", "4. Android Install")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .background(palette.surface, RoundedCornerShape(4.dp))
                .border(1.dp, palette.borderStrong, RoundedCornerShape(4.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = palette.warning, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Downgrade to Minecraft ${session.targetVersion.versionName}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary
                    )
                }
                StatusTag("GUIDED WORKFLOW", palette.warning)
            }

            Spacer(Modifier.height(12.dp))

            // Step indicator bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.forEachIndexed { idx, label ->
                    val active = idx == session.currentStep
                    val done = idx < session.currentStep
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                when {
                                    active -> palette.accentBase
                                    done -> palette.surfaceElevated
                                    else -> palette.canvasBg
                                },
                                RoundedCornerShape(2.dp)
                            )
                            .border(
                                1.dp,
                                when {
                                    active -> palette.accentHighlight
                                    done -> palette.accentBase
                                    else -> palette.border
                                },
                                RoundedCornerShape(2.dp)
                            )
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active || done) Color.White else palette.textMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = palette.border)
            Spacer(Modifier.height(14.dp))

            when (session.currentStep) {
                0 -> {
                    Text(
                        text = "Installed: ${installedRuntime?.versionName ?: "None"}  →  Target: ${session.targetVersion.versionName} (${Formatters.formatBytes(session.targetVersion.fileSizeBytes)})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    StatusRow("Android SDK compatibility", session.compatibility.sdkCompatible, "Requires API ${session.targetVersion.compatibility.minSdk}+")
                    StatusRow("CPU architecture (ABI)", session.compatibility.abiCompatible, session.targetVersion.compatibility.supportedAbis.joinToString())
                    StatusRow("In-place downgrade allowed by Android", !session.compatibility.requiresUninstallFirst, "Android requires uninstalling newer version first")

                    Spacer(Modifier.height(10.dp))
                    session.compatibility.warnings.forEach { warning ->
                        Text("• $warning", style = MaterialTheme.typography.bodySmall, color = palette.warning)
                        Spacer(Modifier.height(3.dp))
                    }
                    session.compatibility.blockingReasons.forEach { reason ->
                        Text("✕ $reason", style = MaterialTheme.typography.bodySmall, color = palette.danger)
                    }
                }
                1 -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, tint = palette.accentHighlight)
                        Spacer(Modifier.width(8.dp))
                        Text("Back Up Worlds Before Changing Versions", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Opening a newer world in an older Bedrock release can permanently remove blocks or corrupt chunks. Save a backup snapshot before uninstalling ${installedRuntime?.versionName ?: "the current version"}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    if (session.backupCompleted) {
                        StatusTag("BACKUP SNAPSHOT SAVED", palette.accentHighlight)
                    }
                    session.backupError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = palette.danger)
                    }
                }
                2 -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Download, contentDescription = null, tint = palette.info)
                        Spacer(Modifier.width(8.dp))
                        Text("Download & Verify Authorized Package", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isDownloaded) {
                            "Package ${session.targetVersion.versionName} is cached locally and ready for SHA-256 verification before install handoff."
                        } else {
                            "Queue the authorized package from your HTTPS catalogue backend. SHA-256 integrity is verified automatically before installation."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Expected SHA-256: ${session.targetVersion.sha256.take(28)}…",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                3 -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.InstallMobile, contentDescription = null, tint = palette.warning)
                        Spacer(Modifier.width(8.dp))
                        Text("Android Installation Handoff", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Stock Android prohibits silent app installation and in-place downgrades. Follow these two system-confirmed steps:",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("1. Uninstall ${installedRuntime?.versionName ?: "the newer version"} (if still present).", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    Text("2. Install ${session.targetVersion.versionName} via Android's Package Installer.", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    Text("3. Tap Refresh Status so the launcher updates your active version.", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = palette.border)
            Spacer(Modifier.height(12.dp))

            // Footer controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LauncherOutlineButton(text = "Close", onClick = onDismiss)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (session.currentStep > 0) {
                        LauncherOutlineButton(text = "Back", onClick = { onNextStep(session.currentStep - 1) })
                    }

                    when (session.currentStep) {
                        0 -> {
                            BeveledPrimaryButton(
                                text = "Continue to Backup",
                                enabled = session.compatibility.isCompatible,
                                height = 38.dp,
                                onClick = { onNextStep(1) }
                            )
                        }
                        1 -> {
                            LauncherOutlineButton(text = "Skip Backup", onClick = onSkipBackup)
                            BeveledPrimaryButton(
                                text = if (session.isCreatingBackup) "Saving…" else "Create Backup & Next",
                                enabled = !session.isCreatingBackup,
                                height = 38.dp,
                                onClick = { onCreateBackup("Pre-${session.targetVersion.versionName}") }
                            )
                        }
                        2 -> {
                            if (!isDownloaded) {
                                LauncherOutlineButton(text = "Download Now", onClick = onDownload)
                            }
                            BeveledPrimaryButton(
                                text = "Next: Install Steps",
                                height = 38.dp,
                                onClick = { onNextStep(3) }
                            )
                        }
                        3 -> {
                            if (installedRuntime != null) {
                                LauncherOutlineButton(
                                    text = "Uninstall ${installedRuntime.versionName}",
                                    tint = palette.danger,
                                    onClick = onUninstallCurrent
                                )
                            }
                            LauncherOutlineButton(text = "Refresh Status", onClick = onRefreshRuntime)
                            BeveledPrimaryButton(
                                text = "Open Installer",
                                enabled = isDownloaded,
                                height = 38.dp,
                                onClick = onInstallTarget
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, detail: String) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = if (ok) palette.accentHighlight else palette.warning,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
    }
}
