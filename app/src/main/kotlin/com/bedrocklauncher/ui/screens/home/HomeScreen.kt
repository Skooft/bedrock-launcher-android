package com.bedrocklauncher.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bedrocklauncher.R
import com.bedrocklauncher.model.DownloadStatus
import com.bedrocklauncher.model.Formatters
import com.bedrocklauncher.model.MinecraftVersion
import com.bedrocklauncher.model.NewsItem
import com.bedrocklauncher.ui.LauncherUiState
import com.bedrocklauncher.ui.components.BeveledPrimaryButton
import com.bedrocklauncher.ui.components.LauncherProgressBar
import com.bedrocklauncher.ui.components.StatusTag
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

@Composable
fun HomeScreen(
    state: LauncherUiState,
    onPlayClick: () -> Unit,
    onSelectVersion: (MinecraftVersion) -> Unit,
    onOpenVersions: () -> Unit,
    onOpenDownloads: () -> Unit,
    onSyncCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current
    val selected = state.selectedVersion
    val runtimeMatchesSelected = selected != null && state.installedRuntime?.versionName == selected.versionName
    var showVersionMenu by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().background(palette.canvasBg)) {
        // Hero Banner Section (60% of height in landscape)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.60f)
        ) {
            Image(
                painter = painterResource(id = R.drawable.hero_bedrock_banner),
                contentDescription = "Minecraft Bedrock landscape artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Crisp directional vignette for text contrast (subtle, not noisy gradient)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x99121212),
                                Color(0x22121212),
                                Color(0xDD141414)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xBB141414),
                                Color(0x22141414),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Top bar overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "MINECRAFT",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp
                        ),
                        color = Color.White
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusTag(label = "BEDROCK EDITION", color = palette.accentHighlight)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0xAA161616),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudSync,
                                contentDescription = null,
                                tint = if (state.catalog.isUsingCachedOrDemoCatalog) palette.warning else palette.accentHighlight,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = state.catalog.lastSyncedLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = onSyncCatalog,
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xAA161616), RoundedCornerShape(3.dp))
                            .border(1.dp, palette.border, RoundedCornerShape(3.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Check catalogue updates",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Hero bottom-left title & runtime badge
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                if (state.installedRuntime != null) {
                    StatusTag(
                        label = "INSTALLED: ${state.installedRuntime.versionName}",
                        color = palette.accentHighlight
                    )
                } else {
                    StatusTag(
                        label = "NO RUNTIME DETECTED",
                        color = palette.warning
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = selected?.let { "Bedrock ${it.versionName}" } ?: "Bedrock Edition",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = selected?.releaseNotes ?: "Select a version from the catalogue to inspect details or install.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD8D8D8),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(440.dp)
                )
            }
        }

        // Docked Play Action Strip (iconic Windows Minecraft Launcher bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .background(palette.surface)
                .border(1.dp, palette.border)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Version selector dropdown
            Box(modifier = Modifier.width(210.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(palette.surfaceElevated, RoundedCornerShape(3.dp))
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(3.dp))
                        .clickable { showVersionMenu = true }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selected?.versionName ?: "Select Version",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selected?.channel?.name ?: "NO VERSION",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = palette.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = "Choose version",
                        tint = palette.textSecondary
                    )
                }

                DropdownMenu(
                    expanded = showVersionMenu,
                    onDismissRequest = { showVersionMenu = false },
                    modifier = Modifier.background(palette.surfaceElevated)
                ) {
                    state.visibleVersions.forEach { version ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = version.versionName,
                                        color = palette.textPrimary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (version.isLatest) {
                                        StatusTag("LATEST", palette.accentHighlight)
                                    }
                                    if (state.installedRuntime?.versionName == version.versionName) {
                                        StatusTag("INSTALLED", palette.info)
                                    }
                                }
                            },
                            onClick = {
                                showVersionMenu = false
                                onSelectVersion(version)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Manage all versions…",
                                color = palette.accentHighlight,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        onClick = {
                            showVersionMenu = false
                            onOpenVersions()
                        }
                    )
                }
            }

            // Primary PLAY button
            BeveledPrimaryButton(
                text = if (runtimeMatchesSelected) "Play" else "Launch / Setup",
                subLabel = if (runtimeMatchesSelected) "Bedrock ${selected?.versionName}" else selected?.let { "Check runtime • ${it.versionName}" },
                leadingIcon = if (runtimeMatchesSelected) Icons.Outlined.PlayArrow else Icons.Outlined.Security,
                onClick = onPlayClick,
                height = 50.dp,
                modifier = Modifier.width(210.dp)
            )

            // Active Download Status OR Quick Versions summary
            val activeDownload = state.latestDownload
            if (activeDownload != null) {
                Column(
                    modifier = Modifier
                        .width(200.dp)
                        .clickable { onOpenDownloads() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when (activeDownload.status) {
                                DownloadStatus.VERIFYING -> "Verifying ${activeDownload.versionName}"
                                DownloadStatus.PAUSED -> "Paused ${activeDownload.versionName}"
                                else -> "Downloading ${activeDownload.versionName}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${activeDownload.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentHighlight
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    LauncherProgressBar(progress = activeDownload.progressFraction)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${Formatters.formatSpeed(activeDownload.speedBytesPerSec)} • ${Formatters.formatBytes(activeDownload.downloadedBytes)} / ${Formatters.formatBytes(activeDownload.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = palette.textMuted,
                        maxLines = 1
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .width(200.dp)
                        .clickable { onOpenDownloads() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Downloads Ready",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${state.downloadedVersionIds.size} cached • ${Formatters.formatBytes(state.storageUsageBytes)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                            color = palette.textMuted
                        )
                    }
                }
            }
        }

        // News & Announcements strip (remaining 40%)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.40f)
                .padding(top = 10.dp, bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NEWS & ANNOUNCEMENTS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, letterSpacing = 1.sp),
                    color = palette.textSecondary
                )
                Text(
                    text = "${state.visibleVersions.size} catalogue versions available",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentHighlight,
                    modifier = Modifier.clickable { onOpenVersions() }
                )
            }

            Spacer(Modifier.height(6.dp))

            val newsItems = state.catalog.manifest?.news.orEmpty()
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(newsItems, key = { it.id }) { item ->
                    NewsCard(item = item, onClick = onOpenVersions)
                }
            }
        }
    }
}

@Composable
private fun NewsCard(
    item: NewsItem,
    onClick: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val artRes = when (item.artworkKey) {
        "cave" -> R.drawable.news_cave_update
        "village" -> R.drawable.news_village_dock
        else -> R.drawable.hero_bedrock_banner
    }

    Row(
        modifier = Modifier
            .width(308.dp)
            .background(palette.surface, RoundedCornerShape(3.dp))
            .border(1.dp, palette.border, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(106.dp)
                .height(74.dp)
                .border(1.dp, palette.border)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusTag(label = item.category, color = palette.info)
                Text(
                    text = item.publishedDate,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.textMuted
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.5.sp),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
