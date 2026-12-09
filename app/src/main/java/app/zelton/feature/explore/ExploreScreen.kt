package app.zelton.feature.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.zelton.designsystem.BeeMascot
import app.zelton.designsystem.BeeState
import app.zelton.designsystem.Caramel
import app.zelton.designsystem.DeepEspresso
import app.zelton.designsystem.HoneyBrush
import app.zelton.designsystem.PixelSearchBar
import app.zelton.designsystem.ToolCard
import app.zelton.domain.ToolCategory
import app.zelton.feature.tool.ToolViewModel

@Composable
fun ExploreScreen(
    initialQuery: String,
    initialCategory: String,
    onOpenTool: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toolViewModel: ToolViewModel = hiltViewModel()
    LaunchedEffect(initialQuery, initialCategory) {
        viewModel.setInitial(initialQuery, initialCategory)
    }
    var sortOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("EXPLORE", style = MaterialTheme.typography.headlineMedium)
                Text(
                    state.results.size.toString() + " tools in the hive",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BeeMascot(state = BeeState.FLYING, modifier = Modifier.size(62.dp))
        }

        PixelSearchBar(
            value = state.query,
            onValueChange = viewModel::setQuery,
            placeholder = "Search by name, format or task",
            modifier = Modifier.padding(horizontal = 20.dp),
            trailing = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setQuery("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                    }
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChipSimple(
                    label = "All",
                    selected = state.category == null && !state.favoritesOnly,
                    onClick = {
                        viewModel.setCategory(null)
                        viewModel.setFavoritesOnly(false)
                    }
                )
            }
            item {
                FilterChipSimple(
                    label = "Favorites",
                    selected = state.favoritesOnly,
                    icon = true,
                    onClick = { viewModel.setFavoritesOnly(!state.favoritesOnly) }
                )
            }
            items(ToolCategory.entries) { category ->
                FilterChipSimple(
                    label = category.displayName,
                    selected = state.category == category,
                    onClick = {
                        viewModel.setCategory(if (state.category == category) null else category)
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.weight(1f))
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .clickable { sortOpen = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = null,
                        tint = Caramel,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        state.sort.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                    ExploreSort.entries.forEach { sort ->
                        DropdownMenuItem(
                            text = { Text(sort.label) },
                            onClick = {
                                viewModel.setSort(sort)
                                sortOpen = false
                            }
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(state.results, key = { it.id }) { spec ->
                ToolCard(
                    spec = spec,
                    isFavorite = spec.id in state.favorites,
                    onClick = { onOpenTool(spec.id) },
                    onToggleFavorite = {
                        toolViewModel.toggleFavorite(spec.id, spec.id !in state.favorites)
                    }
                )
            }
        }
    }
}

@Composable
private fun FilterChipSimple(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: Boolean = false
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) HoneyBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh))
            .border(
                1.dp,
                if (selected) DeepEspresso.copy(alpha = 0.30f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon) {
            Icon(
                Icons.Rounded.Star,
                contentDescription = null,
                tint = if (selected) DeepEspresso else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) DeepEspresso else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
