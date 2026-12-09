package com.zelton.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Confirmation AlertDialog with 24dp radius, semantic destructive or Honey-Gold confirm action.
 */
@Composable
fun ZeltonConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Cancel",
    isDestructive: Boolean = false,
    icon: ImageVector? = null
) {
    val colors = ZeltonTheme.colors
    val confirmTint = if (isDestructive) colors.error else colors.primaryAccent

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = ZeltonTheme.shapes.dialog,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        icon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = confirmTint,
                    modifier = Modifier.size(ZeltonSpacing.iconLg)
                )
            }
        },
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = confirmTint)
            ) {
                Text(text = confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary)
            ) {
                Text(text = dismissLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

/**
 * Scrollable modal content dialog for licenses, diagnostics, or structured forms.
 */
@Composable
fun ZeltonContentDialog(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Close",
    confirmLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ZeltonTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = ZeltonTheme.shapes.dialog,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                content = content
            )
        },
        confirmButton = {
            if (confirmLabel != null && onConfirm != null) {
                TextButton(
                    onClick = onConfirm,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent)
                ) {
                    Text(text = confirmLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary)
            ) {
                Text(text = dismissLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
