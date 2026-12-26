package com.bedrocklauncher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bedrocklauncher.model.UserProfile
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

enum class LauncherDestination(
    val label: String,
    val icon: ImageVector
) {
    HOME("Play", Icons.Outlined.Home),
    VERSIONS("Versions", Icons.Outlined.Layers),
    DOWNLOADS("Downloads", Icons.Outlined.Download),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

@Composable
fun LauncherSidebar(
    current: LauncherDestination,
    activeDownloadCount: Int,
    profile: UserProfile,
    onSelect: (LauncherDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current

    Column(
        modifier = modifier
            .width(176.dp)
            .fillMaxHeight()
            .background(palette.sidebarBg)
            .padding(vertical = 12.dp)
    ) {
        // User profile header inspired by Windows Minecraft Launcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelect(LauncherDestination.SETTINGS) }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(palette.accentBase, RoundedCornerShape(3.dp))
                    .border(1.dp, palette.accentHighlight, RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = profile.accountLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = palette.border.copy(alpha = 0.7f), thickness = 1.dp)
        Spacer(Modifier.height(10.dp))

        // Primary edition label
        Text(
            text = "BEDROCK LAUNCHER",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 1.sp),
            color = palette.textMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Spacer(Modifier.height(4.dp))

        LauncherDestination.entries.forEach { destination ->
            val selected = destination == current
            val bg by animateColorAsState(
                targetValue = if (selected) palette.surfaceElevated else Color.Transparent,
                label = "navBg"
            )
            val fg = if (selected) palette.textPrimary else palette.textSecondary

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(bg)
                    .clickable { onSelect(destination) }
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(26.dp)
                        .background(if (selected) palette.accentHighlight else Color.Transparent)
                )
                Spacer(Modifier.width(13.dp))
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = if (selected) palette.accentHighlight else fg,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    text = destination.label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = fg,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                if (destination == LauncherDestination.DOWNLOADS && activeDownloadCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(palette.accentBase, RoundedCornerShape(2.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeDownloadCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        HorizontalDivider(color = palette.border.copy(alpha = 0.6f), thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "v1.0.0",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
            Text(
                text = "ANDROID",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = palette.textMuted
            )
        }
    }
}
