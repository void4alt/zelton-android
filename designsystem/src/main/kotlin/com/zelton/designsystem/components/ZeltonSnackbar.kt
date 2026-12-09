package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Styled SnackbarHost rendering Obsidian / Light bordered snackbars with Honey-Gold actions.
 */
@Composable
fun ZeltonSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        ZeltonSnackbar(snackbarData = data, isError = isError)
    }
}

/**
 * Individual snackbar surface matching Zelton's elevated surface and semantic border tokens.
 */
@Composable
fun ZeltonSnackbar(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val colors = ZeltonTheme.colors
    val containerColor = if (isError) colors.errorContainer else colors.surfaceElevated
    val borderColor = if (isError) colors.error.copy(alpha = 0.55f) else colors.border
    val textColor = if (isError) colors.error else colors.textPrimary
    val actionLabel = snackbarData.visuals.actionLabel

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ZeltonSpacing.lg, vertical = ZeltonSpacing.sm),
        shape = ZeltonTheme.shapes.input,
        color = containerColor,
        contentColor = textColor,
        border = BorderStroke(ZeltonSpacing.borderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ZeltonSpacing.lg, vertical = ZeltonSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = snackbarData.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                modifier = Modifier.weight(1f)
            )
            if (!actionLabel.isNullOrBlank()) {
                TextButton(
                    onClick = { snackbarData.performAction() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (isError) colors.error else colors.primaryAccent
                    )
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
