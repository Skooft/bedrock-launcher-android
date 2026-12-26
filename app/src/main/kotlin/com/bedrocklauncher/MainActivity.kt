package com.bedrocklauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bedrocklauncher.ui.BannerTone
import com.bedrocklauncher.ui.LauncherDestination
import com.bedrocklauncher.ui.LauncherSidebar
import com.bedrocklauncher.ui.MainViewModel
import com.bedrocklauncher.ui.components.StatusBanner
import com.bedrocklauncher.ui.screens.downgrade.DowngradeWizardDialog
import com.bedrocklauncher.ui.screens.downloads.DownloadsScreen
import com.bedrocklauncher.ui.screens.home.HomeScreen
import com.bedrocklauncher.ui.screens.settings.SettingsScreen
import com.bedrocklauncher.ui.screens.versions.VersionsScreen
import com.bedrocklauncher.ui.theme.BedrockLauncherTheme
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            BedrockLauncherTheme(accent = state.settings.accent) {
                LauncherShell(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshRuntimeAndStorage()
    }
}

@Composable
private fun LauncherShell(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalLauncherPalette.current

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvasBg)
    ) {
        LauncherSidebar(
            current = state.destination,
            activeDownloadCount = state.activeDownloadCount,
            profile = state.profile,
            onSelect = viewModel::navigateTo
        )

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.border)
        )

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            state.notice?.let { notice ->
                val accent = when (notice.tone) {
                    BannerTone.SUCCESS -> palette.accentHighlight
                    BannerTone.WARNING -> palette.warning
                    BannerTone.ERROR -> palette.danger
                    BannerTone.INFO -> palette.info
                }
                val icon = when (notice.tone) {
                    BannerTone.SUCCESS -> Icons.Outlined.CheckCircle
                    BannerTone.WARNING -> Icons.Outlined.WarningAmber
                    BannerTone.ERROR -> Icons.Outlined.ErrorOutline
                    BannerTone.INFO -> Icons.Outlined.Info
                }
                StatusBanner(
                    message = notice.message,
                    accentColor = accent,
                    icon = icon,
                    actionLabel = notice.actionLabel ?: "Dismiss",
                    onAction = {
                        if (notice.actionType != null) viewModel.handleNoticeAction(notice.actionType)
                        else viewModel.dismissNotice()
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Crossfade(
                targetState = state.destination,
                modifier = Modifier.weight(1f),
                label = "launcherScreen"
            ) { destination ->
                when (destination) {
                    LauncherDestination.HOME -> HomeScreen(
                        state = state,
                        onPlayClick = viewModel::onPlayClicked,
                        onSelectVersion = viewModel::selectVersion,
                        onOpenVersions = { viewModel.navigateTo(LauncherDestination.VERSIONS) },
                        onOpenDownloads = { viewModel.navigateTo(LauncherDestination.DOWNLOADS) },
                        onSyncCatalog = viewModel::syncCatalogNow
                    )
                    LauncherDestination.VERSIONS -> VersionsScreen(
                        state = state,
                        onSelectActive = viewModel::selectVersion,
                        onDownloadOrDowngrade = viewModel::requestDownloadOrDowngrade,
                        onStartDowngradeWizard = viewModel::startDowngradeWizard,
                        onInstallDownloaded = viewModel::installDownloadedPackage,
                        onRemoveArchive = viewModel::removeDownloadedArchive,
                        onRequestUninstallRuntime = viewModel::requestUninstallInstalledRuntime,
                        onSyncCatalog = viewModel::syncCatalogNow
                    )
                    LauncherDestination.DOWNLOADS -> DownloadsScreen(
                        state = state,
                        onPause = viewModel::pauseDownload,
                        onResume = viewModel::resumeDownload,
                        onRetry = viewModel::retryDownload,
                        onCancel = viewModel::cancelDownload,
                        onRemoveHistory = viewModel::removeDownloadHistory,
                        onInstallVersion = viewModel::installDownloadedPackage,
                        onOpenVersions = { viewModel.navigateTo(LauncherDestination.VERSIONS) }
                    )
                    LauncherDestination.SETTINGS -> SettingsScreen(
                        state = state,
                        onSaveEndpoint = viewModel::updateCatalogEndpoint,
                        onSyncCatalog = viewModel::syncCatalogNow,
                        onToggleWifiOnly = viewModel::updateWifiOnly,
                        onToggleAutoCheck = viewModel::updateAutoCheck,
                        onToggleAutoVerify = viewModel::updateAutoVerify,
                        onToggleKeepPackages = viewModel::updateKeepPackages,
                        onTogglePromptBackup = viewModel::updatePromptBackup,
                        onToggleShowBetaPreview = viewModel::updateShowBetaPreview,
                        onSelectAccent = viewModel::updateAccent,
                        onSaveRuntimePackage = viewModel::updateRuntimePackage,
                        onCreateBackup = { label -> viewModel.createWorldBackup(label, advanceWizard = false) },
                        onDeleteBackup = viewModel::deleteBackup,
                        onClearAllPackages = viewModel::clearAllDownloadedArchives
                    )
                }
            }
        }
    }

    state.downgradeSession?.let { session ->
        DowngradeWizardDialog(
            session = session,
            installedRuntime = state.installedRuntime,
            isDownloaded = session.targetVersion.id in state.downloadedVersionIds,
            onCreateBackup = { label -> viewModel.createWorldBackup(label, advanceWizard = true) },
            onSkipBackup = viewModel::skipBackupInDowngrade,
            onNextStep = viewModel::setDowngradeStep,
            onDownload = { viewModel.enqueueDownload(session.targetVersion) },
            onUninstallCurrent = viewModel::requestUninstallInstalledRuntime,
            onInstallTarget = { viewModel.installDownloadedPackage(session.targetVersion) },
            onRefreshRuntime = viewModel::refreshRuntimeAndStorage,
            onDismiss = viewModel::dismissDowngradeWizard
        )
    }
}
