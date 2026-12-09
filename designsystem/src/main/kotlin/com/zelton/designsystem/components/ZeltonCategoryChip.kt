package com.zelton.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.HoneyYellow
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Pixel Honey filter / category selection chip with warm honey pill fill and espresso ink contrast.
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
        shape = RoundedCornerShape(50),
        label = {
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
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
            containerColor = colors.surfaceElevated,
            labelColor = colors.textSecondary,
            iconColor = colors.textSecondary,
            selectedContainerColor = HoneyYellow,
            selectedLabelColor = DeepEspresso,
            selectedLeadingIconColor = DeepEspresso
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) DeepEspresso.copy(alpha = 0.35f) else colors.borderSubtle
        )
    )
}
