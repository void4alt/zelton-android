package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Inline loading banner preserving backwards-compatible signature for tool execution feedback.
 */
@Composable
fun ZeltonLoadingIndicator(
    message: String,
    progress: Float? = null,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ZeltonTheme.shapes.input,
        color = colors.surfaceElevated,
        contentColor = colors.textPrimary,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ZeltonSpacing.lg, vertical = ZeltonSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (progress != null && progress > 0f) {
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.size(ZeltonSpacing.iconMd),
                    strokeWidth = 2.5.dp,
                    color = colors.primaryAccent,
                    trackColor = colors.border
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(ZeltonSpacing.iconMd),
                    strokeWidth = 2.5.dp,
                    color = colors.primaryAccent,
                    trackColor = colors.border
                )
            }
            Spacer(modifier = Modifier.width(ZeltonSpacing.md))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Full loading state card with optional progress bar for long-running local media jobs.
 */
@Composable
fun ZeltonLoadingState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(
        modifier = modifier.fillMaxWidth(),
        elevated = true
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(ZeltonSpacing.iconMd),
                    strokeWidth = 2.5.dp,
                    color = colors.primaryAccent,
                    trackColor = colors.border
                )
                Spacer(modifier = Modifier.width(ZeltonSpacing.md))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(ZeltonSpacing.xs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
            if (progress != null) {
                Spacer(modifier = Modifier.height(ZeltonSpacing.md))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primaryAccent,
                    trackColor = colors.border
                )
            }
        }
    }
}
