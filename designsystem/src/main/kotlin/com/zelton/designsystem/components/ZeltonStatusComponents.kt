package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Pill badge communicating on-device vs optional-network execution status.
 */
@Composable
fun LocalStatusBadge(
    requiresNetwork: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val bg = if (requiresNetwork) MaterialTheme.colorScheme.secondaryContainer else colors.successContainer
    val fg = if (requiresNetwork) MaterialTheme.colorScheme.onSecondaryContainer else colors.success
    val label = if (requiresNetwork) "Network optional" else "On-device"
    val icon = if (requiresNetwork) Icons.Rounded.Public else Icons.Rounded.Shield

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = ZeltonSpacing.sm + 2.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Persistent status banner shown when Offline-only mode is enabled.
 */
@Composable
fun OfflineModeBanner(modifier: Modifier = Modifier) {
    val colors = ZeltonTheme.colors
    Surface(
        modifier = modifier,
        shape = ZeltonTheme.shapes.input,
        color = colors.warningContainer,
        contentColor = colors.warning,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.warning.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = colors.warning,
                modifier = Modifier.size(ZeltonSpacing.iconSm)
            )
            Spacer(modifier = Modifier.width(ZeltonSpacing.sm))
            Text(
                text = "Offline-only mode active · Zero network calls",
                style = MaterialTheme.typography.labelMedium,
                color = colors.warning
            )
        }
    }
}

/**
 * Error diagnostic banner supporting optional line/column jump action.
 */
@Composable
fun ZeltonErrorBanner(
    message: String,
    line: Int? = null,
    column: Int? = null,
    onJumpToError: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZeltonTheme.shapes.input,
        color = colors.errorContainer,
        contentColor = colors.error,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.error.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(ZeltonSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = colors.error,
                modifier = Modifier.size(ZeltonSpacing.iconMd)
            )
            Spacer(modifier = Modifier.width(ZeltonSpacing.sm + 2.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error
                )
                if (line != null) {
                    val loc = if (column != null) "Line $line, column $column" else "Line $line"
                    Text(
                        text = loc,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
            if (onJumpToError != null) {
                TextButton(
                    onClick = onJumpToError,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error)
                ) {
                    Text(text = "Go to error", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
