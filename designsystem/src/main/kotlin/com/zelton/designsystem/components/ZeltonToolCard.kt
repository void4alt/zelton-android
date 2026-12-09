package com.zelton.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelton.designsystem.color.GoldenAmber
import com.zelton.designsystem.color.HoneyForestGreen
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Pixel Honey Studio tool discovery card with glossy honey icon badge, two-line title, and pixel badges.
 */
@Composable
fun ZeltonToolCard(
    title: String,
    description: String,
    categoryLabel: String,
    categoryId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onFavoriteToggle: (() -> Unit)? = null,
    requiresNetwork: Boolean = false
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ZeltonCategoryIcon(
                categoryId = categoryId,
                showContainer = true,
                containerSize = 42.dp,
                size = 21.dp
            )
            if (onFavoriteToggle != null) {
                IconButton(onClick = onFavoriteToggle, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (isFavorite) GoldenAmber else colors.textMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PixelBadge(categoryLabel.uppercase())
            if (requiresNetwork) {
                PixelBadge(
                    text = "NET OPT",
                    container = HoneyForestGreen.copy(alpha = 0.16f),
                    contentColor = colors.success
                )
            }
        }
    }
}

/**
 * Compact horizontal row card for Home search results, popular tools, and routing sheets.
 */
@Composable
fun ZeltonToolCompactRow(
    title: String,
    description: String,
    categoryId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        shape = ZeltonTheme.shapes.input,
        contentPadding = PaddingValues(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZeltonCategoryIcon(
                categoryId = categoryId,
                showContainer = true,
                containerSize = 36.dp,
                size = 18.dp
            )
            Spacer(modifier = Modifier.width(ZeltonSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(ZeltonSpacing.sm))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Horizontal carousel pill card for Favorites and Recently used tools.
 */
@Composable
fun ZeltonToolPillCard(
    title: String,
    description: String,
    categoryLabel: String,
    categoryId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(
        modifier = modifier.width(172.dp),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZeltonCategoryIcon(
                categoryId = categoryId,
                showContainer = true,
                containerSize = 34.dp,
                size = 17.dp
            )
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Favorite",
                    tint = GoldenAmber,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = categoryLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
