package com.zelton.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.HoneyBrush
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Resolves a consistent vector icon for any Zelton tool category id.
 */
fun zeltonCategoryIconFor(categoryId: String): ImageVector = when (categoryId.lowercase()) {
    "image" -> Icons.Rounded.Image
    "pdf" -> Icons.Rounded.PictureAsPdf
    "documents" -> Icons.Rounded.Description
    "developer" -> Icons.Rounded.Code
    "student" -> Icons.Rounded.School
    "text" -> Icons.AutoMirrored.Rounded.TextSnippet
    "data" -> Icons.Rounded.TableChart
    "audio" -> Icons.Rounded.GraphicEq
    "video" -> Icons.Rounded.Videocam
    "gps" -> Icons.Rounded.LocationOn
    "utilities" -> Icons.Rounded.Build
    "files" -> Icons.Rounded.FolderZip
    else -> Icons.Rounded.Widgets
}

/**
 * Renders a category icon framed inside a glossy HoneyBrush container when showContainer is true.
 */
@Composable
fun ZeltonCategoryIcon(
    categoryId: String,
    modifier: Modifier = Modifier,
    size: Dp = ZeltonSpacing.iconMd,
    showContainer: Boolean = false,
    containerSize: Dp = 38.dp,
    tint: Color = if (showContainer) DeepEspresso else ZeltonTheme.colors.primaryAccent,
    containerColor: Color = Color.Unspecified,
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
        val shape = RoundedCornerShape(12.dp)
        val badgeModifier = if (containerColor != Color.Unspecified) {
            modifier
                .size(containerSize)
                .clip(shape)
                .background(containerColor)
                .border(1.2.dp, DeepEspresso.copy(alpha = 0.24f), shape)
        } else {
            modifier
                .size(containerSize)
                .clip(shape)
                .background(HoneyBrush)
                .border(1.2.dp, DeepEspresso.copy(alpha = 0.24f), shape)
        }
        Box(
            modifier = badgeModifier,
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
