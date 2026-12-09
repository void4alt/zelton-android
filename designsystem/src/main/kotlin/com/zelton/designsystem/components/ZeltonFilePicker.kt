package com.zelton.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
 * UI projection of a selected local SAF file for ZeltonFilePicker.
 */
data class ZeltonFileItem(
    val id: String,
    val displayName: String,
    val metadataText: String
)

/**
 * File input card with Honey-Gold picker CTA, empty state guidance, and accessible reorder/remove controls.
 */
@Composable
fun ZeltonFilePicker(
    title: String,
    files: List<ZeltonFileItem>,
    isMulti: Boolean,
    emptyHint: String,
    onPickFiles: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onMoveFile: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    pickButtonLabel: String = if (isMulti) "Add Files" else "Choose File"
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary
            )
            ZeltonPrimaryButton(
                text = pickButtonLabel,
                onClick = onPickFiles,
                leadingIcon = Icons.Rounded.FileOpen
            )
        }

        if (files.isEmpty()) {
            Spacer(modifier = Modifier.height(ZeltonSpacing.sm))
            Text(
                text = emptyHint,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        } else {
            Spacer(modifier = Modifier.height(ZeltonSpacing.md))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                files.forEachIndexed { idx, file ->
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.surfaceElevated,
                        contentColor = colors.textPrimary
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = file.metadataText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isMulti && files.size > 1 && onMoveFile != null) {
                                Spacer(modifier = Modifier.width(ZeltonSpacing.xs))
                                IconButton(
                                    onClick = { onMoveFile(idx, idx - 1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveFile(idx, idx + 1) },
                                    enabled = idx < files.lastIndex
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { onRemoveFile(idx) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
