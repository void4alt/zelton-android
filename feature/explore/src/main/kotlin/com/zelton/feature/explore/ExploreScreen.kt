package com.zelton.feature.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.designsystem.components.LocalStatusBadge
import com.zelton.designsystem.components.ZeltonEmptyState
import com.zelton.designsystem.components.ZeltonSurfaceCard
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolSortOption
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExploreUiState(
    val query: String = "",
    val selectedCategory: ToolCategory? = null,
    val sortOption: ToolSortOption = ToolSortOption.POPULAR,
    val favoritesOnly: Boolean = false,
    val tools: List<ToolDefinition> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val categoryCounts: Map<ToolCategory, Int> = emptyMap(),
    val totalCount: Int = 0
)

@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val registry: ToolRegistry,
    private val workspaceRepository: WorkspaceRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val categoryFlow = MutableStateFlow<ToolCategory?>(null)
    private val sortFlow = MutableStateFlow(ToolSortOption.POPULAR)
    private val favoritesOnlyFlow = MutableStateFlow(false)

    val uiState: StateFlow<ExploreUiState> = combine(
        queryFlow,
        categoryFlow,
        sortFlow,
        favoritesOnlyFlow,
        workspaceRepository.observeFavoriteIds(),
        workspaceRepository.observeRecentToolIds()
    ) { values ->
        val query = values[0] as String
        val category = values[1] as ToolCategory?
        val sort = values[2] as ToolSortOption
        val favOnly = values[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val favIds = values[4] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val recentIds = values[5] as List<String>

        ExploreUiState(
            query = query,
            selectedCategory = category,
            sortOption = sort,
            favoritesOnly = favOnly,
            tools = registry.filter(
                query = query,
                category = category,
                sort = sort,
                favoritesOnly = favOnly,
                favoriteIds = favIds,
                recentOrder = recentIds
            ),
            favoriteIds = favIds,
            categoryCounts = registry.countByCategory(),
            totalCount = registry.count()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExploreUiState(
            tools = registry.getAllDescriptors(),
            categoryCounts = registry.countByCategory(),
            totalCount = registry.count()
        )
    )

    fun setQuery(value: String) { queryFlow.value = value }
    fun setCategory(category: ToolCategory?) { categoryFlow.value = category }
    fun setSort(sort: ToolSortOption) { sortFlow.value = sort }
    fun toggleFavoritesOnly() { favoritesOnlyFlow.value = !favoritesOnlyFlow.value }
    fun toggleFavorite(toolId: String) {
        viewModelScope.launch { workspaceRepository.toggleFavorite(toolId) }
    }
}

@Composable
fun ExploreScreen(
    initialCategory: ToolCategory? = null,
    onOpenTool: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var lastAppliedInitial by rememberSaveable { mutableStateOf<String?>(null) }
    val categoryRowState = rememberLazyListState()
    val sortedCategories = ToolCategory.entries.sortedBy { it.order }

    LaunchedEffect(initialCategory) {
        if (initialCategory != null && lastAppliedInitial != initialCategory.name) {
            viewModel.setCategory(initialCategory)
            lastAppliedInitial = initialCategory.name
            val targetIdx = sortedCategories.indexOf(initialCategory)
            if (targetIdx >= 0) {
                categoryRowState.animateScrollToItem(targetIdx + 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Explore (${state.tools.size}/${state.totalCount})",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Filter catalogue by name, tag, format…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            LazyRow(
                state = categoryRowState,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { viewModel.setCategory(null) },
                        label = { Text("All (${state.totalCount})") }
                    )
                }
                items(sortedCategories) { cat ->
                    FilterChip(
                        selected = state.selectedCategory == cat,
                        onClick = {
                            viewModel.setCategory(if (state.selectedCategory == cat) null else cat)
                        },
                        label = { Text("${cat.displayName} (${state.categoryCounts[cat] ?: 0})") }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.favoritesOnly,
                        onClick = viewModel::toggleFavoritesOnly,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Favorites") }
                    )
                }
                items(ToolSortOption.entries) { sort ->
                    FilterChip(
                        selected = state.sortOption == sort,
                        onClick = { viewModel.setSort(sort) },
                        label = { Text(sort.label) }
                    )
                }
            }
        }

        if (state.tools.isEmpty()) {
            ZeltonEmptyState(
                title = "No tools match these filters",
                subtitle = "Reset search or category filters to browse the catalogue.",
                actionLabel = "Reset filters",
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                onAction = {
                    viewModel.setQuery("")
                    viewModel.setCategory(null)
                    if (state.favoritesOnly) viewModel.toggleFavoritesOnly()
                }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = when {
                    maxWidth >= 840.dp -> 3
                    maxWidth >= 600.dp -> 2
                    else -> 1
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.tools, key = { it.id }) { tool ->
                        val isFav = tool.id in state.favoriteIds
                        ZeltonSurfaceCard(onClick = { onOpenTool(tool.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = tool.category.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        LocalStatusBadge(requiresNetwork = tool.requiresNetwork)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = tool.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tool.shortDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { viewModel.toggleFavorite(tool.id) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = if (isFav) "Remove favorite" else "Favorite",
                                        tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
