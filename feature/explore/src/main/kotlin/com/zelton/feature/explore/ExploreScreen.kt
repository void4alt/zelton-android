package com.zelton.feature.explore

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.designsystem.components.BeeMascot
import com.zelton.designsystem.components.BeeState
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonEmptyState
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonSearchBar
import com.zelton.designsystem.components.ZeltonToolCard
import com.zelton.designsystem.theme.ZeltonTheme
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
    val totalCount: Int = 0,
    val isLoading: Boolean = false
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
            totalCount = registry.count(),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExploreUiState(
            tools = registry.getAllDescriptors(),
            categoryCounts = registry.countByCategory(),
            totalCount = registry.count(),
            isLoading = false
        )
    )

    fun setQuery(value: String) {
        queryFlow.value = value
    }

    fun setCategory(category: ToolCategory?) {
        categoryFlow.value = category
    }

    fun setSort(sort: ToolSortOption) {
        sortFlow.value = sort
    }

    fun toggleFavoritesOnly() {
        favoritesOnlyFlow.value = !favoritesOnlyFlow.value
    }

    fun toggleFavorite(toolId: String) {
        viewModelScope.launch { workspaceRepository.toggleFavorite(toolId) }
    }

    fun resetFilters() {
        queryFlow.value = ""
        categoryFlow.value = null
        favoritesOnlyFlow.value = false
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
    val sortedCategories = remember { ToolCategory.entries.sortedBy { it.order } }
    val sortOptions = remember {
        listOf(
            ToolSortOption.POPULAR,
            ToolSortOption.RECENTLY_ADDED,
            ToolSortOption.ALPHABETICAL,
            ToolSortOption.RECENTLY_USED
        )
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val colors = ZeltonTheme.colors
    val spacing = ZeltonTheme.spacing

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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.ime.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            )
    ) {
        val isWide = maxWidth >= 600.dp
        val columns = when {
            maxWidth >= 840.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 2
        }
        val horizontalPadding = if (isWide) spacing.xxl else spacing.lg

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EXPLORE (${state.tools.size}/${state.totalCount})",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.semantics {
                                heading()
                                contentDescription = "Explore, showing ${state.tools.size} of ${state.totalCount} tools"
                            }
                        )
                        Text(
                            text = "${state.tools.size} tools in the hive",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    BeeMascot(
                        state = if (state.isLoading) BeeState.LOADING else BeeState.FLYING,
                        modifier = Modifier.size(56.dp)
                    )
                }

                ZeltonSearchBar(
                    query = state.query,
                    onQueryChange = viewModel::setQuery,
                    placeholder = "Filter catalogue by name, tag, format…",
                    onSearch = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                )

                LazyRow(
                    state = categoryRowState,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    item(key = "cat_all") {
                        val allSelected = state.selectedCategory == null
                        ZeltonCategoryChip(
                            label = "All",
                            selected = allSelected,
                            onClick = { viewModel.setCategory(null) },
                            count = state.totalCount,
                            leadingIcon = Icons.Outlined.Widgets,
                            modifier = Modifier.semantics {
                                stateDescription = if (allSelected) "Selected" else "Not selected"
                            }
                        )
                    }
                    items(sortedCategories, key = { it.id }) { cat ->
                        val selected = state.selectedCategory == cat
                        ZeltonCategoryChip(
                            label = cat.displayName,
                            selected = selected,
                            onClick = {
                                viewModel.setCategory(if (selected) null else cat)
                            },
                            categoryId = cat.id,
                            count = state.categoryCounts[cat] ?: 0,
                            modifier = Modifier.semantics {
                                stateDescription = if (selected) "Selected" else "Not selected"
                            }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    item(key = "filter_favorites") {
                        ZeltonCategoryChip(
                            label = "Favorites",
                            selected = state.favoritesOnly,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleFavoritesOnly()
                            },
                            leadingIcon = if (state.favoritesOnly) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            modifier = Modifier.semantics {
                                stateDescription = if (state.favoritesOnly) "Selected" else "Not selected"
                            }
                        )
                    }
                    items(sortOptions, key = { it.name }) { sort ->
                        val selected = state.sortOption == sort
                        ZeltonCategoryChip(
                            label = sort.label,
                            selected = selected,
                            onClick = { viewModel.setSort(sort) },
                            leadingIcon = sortIconFor(sort),
                            modifier = Modifier.semantics {
                                stateDescription = if (selected) "Selected" else "Not selected"
                            }
                        )
                    }
                }
            }

            when {
                state.isLoading -> {
                    ZeltonLoadingState(
                        title = "Loading tools",
                        subtitle = "Preparing your local utility catalogue…",
                        modifier = Modifier.padding(
                            horizontal = horizontalPadding,
                            vertical = spacing.lg
                        )
                    )
                }

                state.tools.isEmpty() -> {
                    ZeltonEmptyState(
                        title = "No tools match these filters",
                        subtitle = "Reset search or category filters to browse the catalogue.",
                        icon = Icons.Rounded.SearchOff,
                        actionLabel = "Reset filters",
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        onAction = viewModel::resetFilters
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            top = spacing.xs,
                            bottom = spacing.xxl
                        ),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        items(
                            items = state.tools,
                            key = { it.id }
                        ) { tool ->
                            ExploreFavoriteToolCard(
                                tool = tool,
                                isFavorite = tool.id in state.favoriteIds,
                                onClick = { onOpenTool(tool.id) },
                                onFavoriteToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleFavorite(tool.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreFavoriteToolCard(
    tool: ToolDefinition,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit
) {
    var pulseCount by remember { mutableIntStateOf(0) }
    val scale by animateFloatAsState(
        targetValue = if (pulseCount % 2 == 1) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        finishedListener = {
            if (pulseCount % 2 == 1) {
                pulseCount++
            }
        },
        label = "exploreFavoritePulse"
    )

    ZeltonToolCard(
        title = tool.name,
        description = tool.shortDescription,
        categoryLabel = tool.category.displayName,
        categoryId = tool.category.id,
        onClick = onClick,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        isFavorite = isFavorite,
        onFavoriteToggle = {
            pulseCount++
            onFavoriteToggle()
        },
        requiresNetwork = tool.requiresNetwork
    )
}

private fun sortIconFor(sort: ToolSortOption): ImageVector = when (sort) {
    ToolSortOption.POPULAR -> Icons.Rounded.Whatshot
    ToolSortOption.RECENTLY_ADDED -> Icons.Rounded.NewReleases
    ToolSortOption.ALPHABETICAL -> Icons.Rounded.SortByAlpha
    ToolSortOption.RECENTLY_USED -> Icons.Rounded.History
}
