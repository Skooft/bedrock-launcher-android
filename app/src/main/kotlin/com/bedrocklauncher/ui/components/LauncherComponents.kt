package com.bedrocklauncher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bedrocklauncher.ui.theme.LocalLauncherPalette

@Composable
fun BeveledPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    subLabel: String? = null,
    leadingIcon: ImageVector? = null
) {
    val palette = LocalLauncherPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val offsetY by animateDpAsState(targetValue = if (pressed && enabled) 2.dp else 0.dp, label = "pressOffset")
    val bgColor = if (enabled) palette.accentBase else Color(0xFF3B3B3B)
    val highlight = if (enabled) palette.accentHighlight else Color(0xFF4C4C4C)
    val shadow = if (enabled) palette.accentShadow else Color(0xFF282828)
    val textColor = if (enabled) Color.White else palette.textMuted

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(3.dp))
            .background(shadow)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 3.dp)
                .offset(y = offsetY)
                .clip(RoundedCornerShape(3.dp))
                .background(bgColor)
                .border(1.dp, highlight, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = text.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (height >= 52.dp) 18.sp else 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (height >= 52.dp) 1.4.sp else 0.8.sp
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!subLabel.isNullOrBlank()) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LauncherOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    tint: Color? = null
) {
    val palette = LocalLauncherPalette.current
    val fg = tint ?: if (enabled) palette.textPrimary else palette.textMuted
    val bg by animateColorAsState(
        targetValue = if (enabled) palette.surfaceElevated else palette.surface,
        label = "outlineBg"
    )
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(3.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(3.dp),
        color = bg,
        border = BorderStroke(1.dp, if (tint != null) tint.copy(alpha = 0.55f) else palette.borderStrong)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.6.sp),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusTag(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(2.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StatusBanner(
    message: String,
    accentColor: Color,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(3.dp))
            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(26.dp)
                .background(accentColor)
        )
        Spacer(Modifier.width(10.dp))
        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.width(10.dp))
            LauncherOutlineButton(
                text = actionLabel,
                onClick = onAction,
                tint = accentColor
            )
        }
    }
}

@Composable
fun LauncherProgressBar(
    progress: Float,
    color: Color? = null,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    val palette = LocalLauncherPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Color(0xFF121212), RoundedCornerShape(2.dp))
            .border(1.dp, palette.border, RoundedCornerShape(2.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .background(color ?: palette.accentHighlight, RoundedCornerShape(2.dp))
        )
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(3.dp))
            .border(1.dp, palette.border, RoundedCornerShape(3.dp))
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(14.dp))
            LauncherOutlineButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun LoadingStateRow(label: String, modifier: Modifier = Modifier) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(3.dp))
            .border(1.dp, palette.border, RoundedCornerShape(3.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = palette.accentHighlight
        )
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}

@Composable
fun LauncherConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false
) {
    val palette = LocalLauncherPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(3.dp),
        title = {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
        },
        text = {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        },
        confirmButton = {
            if (isDestructive) {
                LauncherOutlineButton(text = confirmLabel, onClick = onConfirm, tint = palette.danger)
            } else {
                BeveledPrimaryButton(text = confirmLabel, onClick = onConfirm, height = 38.dp)
            }
        },
        dismissButton = {
            LauncherOutlineButton(text = "Cancel", onClick = onDismiss)
        }
    )
}
