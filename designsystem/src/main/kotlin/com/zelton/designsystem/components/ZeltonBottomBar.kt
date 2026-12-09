package com.zelton.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme

/**
 * Navigation destination metadata consumed by ZeltonBottomBar and ZeltonNavigationRail.
 */
data class ZeltonNavDestination(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon
)

/**
 * Obsidian / Light bottom navigation bar with hairline top divider and Honey-Gold active state.
 */
@Composable
fun ZeltonBottomBar(
    destinations: List<ZeltonNavDestination>,
    selectedId: String,
    onSelect: (ZeltonNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.onPrimaryAccent,
        selectedTextColor = colors.primaryAccent,
        indicatorColor = colors.primaryAccent,
        unselectedIconColor = colors.textMuted,
        unselectedTextColor = colors.textMuted
    )

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = ZeltonSpacing.borderWidth, color = colors.borderSubtle)
        NavigationBar(
            containerColor = colors.backgroundSecondary,
            contentColor = colors.textPrimary,
            tonalElevation = 0.dp
        ) {
            destinations.forEach { dest ->
                val selected = dest.id == selectedId
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(dest) },
                    icon = {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.icon,
                            contentDescription = dest.label
                        )
                    },
                    label = {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = itemColors
                )
            }
        }
    }
}

/**
 * Adaptive navigation rail companion for >= 600dp tablets and foldables.
 */
@Composable
fun ZeltonNavigationRail(
    destinations: List<ZeltonNavDestination>,
    selectedId: String,
    onSelect: (ZeltonNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable (() -> Unit)? = {
        Spacer(Modifier.height(ZeltonSpacing.md))
        ZeltonBeeLogoMark(size = 32.dp, contentDescription = "Zelton")
        Spacer(Modifier.height(ZeltonSpacing.sm))
    }
) {
    val colors = ZeltonTheme.colors
    val itemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = colors.onPrimaryAccent,
        selectedTextColor = colors.primaryAccent,
        indicatorColor = colors.primaryAccent,
        unselectedIconColor = colors.textMuted,
        unselectedTextColor = colors.textMuted
    )

    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = colors.backgroundSecondary,
        contentColor = colors.textPrimary,
        header = { header?.invoke() }
    ) {
        destinations.forEach { dest ->
            val selected = dest.id == selectedId
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(dest) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.icon,
                        contentDescription = dest.label
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = itemColors
            )
        }
    }
}

/**
 * Consistent top app bar with optional back navigation, subtitle, and right-aligned actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZeltonTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = ZeltonTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary
                        )
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = colors.backgroundPrimary,
                titleContentColor = colors.textPrimary,
                navigationIconContentColor = colors.textPrimary,
                actionIconContentColor = colors.textSecondary
            )
        )
        HorizontalDivider(thickness = ZeltonSpacing.borderWidth, color = colors.borderSubtle)
    }
}
