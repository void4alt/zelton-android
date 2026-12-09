package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Resolves a consistent outlined stroke icon for any Zelton tool category id.
 */
fun zeltonCategoryIconFor(categoryId: String): ImageVector = when (categoryId.lowercase()) {
    "image" -> Icons.Outlined.Image
    "pdf" -> Icons.Outlined.PictureAsPdf
    "developer" -> Icons.Outlined.Code
    "text" -> Icons.AutoMirrored.Outlined.TextSnippet
    "data" -> Icons.Outlined.TableChart
    "audio" -> Icons.Outlined.GraphicEq
    "video" -> Icons.Outlined.Videocam
    "utilities" -> Icons.Outlined.Build
    "files" -> Icons.Outlined.FolderZip
    else -> Icons.Outlined.Widgets
}

/**
 * Renders a consistent category stroke icon, optionally framed inside a honey-tinted badge.
 */
@Composable
fun ZeltonCategoryIcon(
    categoryId: String,
    modifier: Modifier = Modifier,
    size: Dp = ZeltonSpacing.iconMd,
    showContainer: Boolean = false,
    containerSize: Dp = 36.dp,
    tint: Color = ZeltonTheme.colors.primaryAccent,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(
        alpha = if (ZeltonTheme.colors.isDark) 0.55f else 0.75f
    ),
    contentDescription: String? = null
) {
    val iconVector = zeltonCategoryIconFor(categoryId)
    if (!showContainer) {
        Icon(
            imageVector = iconVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.size(size)
        )
    } else {
        Surface(
            modifier = modifier.size(containerSize),
            shape = ZeltonTheme.shapes.small,
            color = containerColor,
            border = BorderStroke(
                ZeltonSpacing.borderWidth,
                ZeltonTheme.colors.primaryAccent.copy(alpha = 0.24f)
            )
        ) {
            Box(
                modifier = Modifier.padding(ZeltonSpacing.xs),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(size)
                )
            }
        }
    }
}
