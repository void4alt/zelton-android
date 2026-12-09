package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Filter / category selection chip with Honey-Gold selected fill and accessible ink contrast.
 */
@Composable
fun ZeltonCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    categoryId: String? = null,
    count: Int? = null,
    leadingIcon: ImageVector? = null
) {
    val colors = ZeltonTheme.colors
    val resolvedIcon = leadingIcon ?: categoryId?.let(::zeltonCategoryIconFor)
    val displayText = if (count != null) "$label ($count)" else label

    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = ZeltonTheme.shapes.small,
        label = {
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = resolvedIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surfaceCard,
            labelColor = colors.textSecondary,
            iconColor = colors.textSecondary,
            selectedContainerColor = colors.primaryAccent,
            selectedLabelColor = colors.onPrimaryAccent,
            selectedLeadingIconColor = colors.onPrimaryAccent
        ),
        border = BorderStroke(
            width = ZeltonSpacing.borderWidth,
            color = if (selected) colors.primaryAccent else colors.border
        )
    )
}
