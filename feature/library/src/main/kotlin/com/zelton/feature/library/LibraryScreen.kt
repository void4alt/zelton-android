package com.zelton.feature.library

import android.animation.ValueAnimator
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.BeeMascot
import com.zelton.designsystem.components.BeeState
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryIcon
import com.zelton.designsystem.components.ZeltonConfirmDialog
import com.zelton.designsystem.components.ZeltonEmptyState
import com.zelton.designsystem.components.ZeltonSnackbarHost
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.components.ZeltonToolCard
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.HistoryRecord
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

data class LibraryUiState(
    val favorites: List<ToolDefinition> = emptyList(),
    val recentTools: List<ToolDefinition> = emptyList(),
    val recentFiles: List<RecentFileRecord> = emptyList(),
    val history: List<HistoryRecord> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val toolCategoriesById: Map<String, String> = emptyMap()
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val registry: ToolRegistry,
    private val workspaceRepository: WorkspaceRepository
) : ViewModel() {

    private val categoriesById: Map<String, String> =
        registry.getAllDescriptors().associate { it.id to it.category.id }

    val uiState: StateFlow<LibraryUiState> = combine(
        workspaceRepository.observeFavoriteIds(),
        workspaceRepository.observeRecentToolIds(),
        workspaceRepository.observeRecentFiles(),
        workspaceRepository.observeHistory()
    ) { favIds, recentIds, files, history ->
        val byId = registry.getAllDescriptors().associateBy { it.id }
        LibraryUiState(
            favorites = favIds.mapNotNull { byId[it] },
            recentTools = recentIds.mapNotNull { byId[it] },
            recentFiles = files,
            history = history,
            favoriteIds = favIds,
            toolCategoriesById = categoriesById
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState(toolCategoriesById = categoriesById)
    )

    fun toggleFavorite(toolId: String) {
        viewModelScope.launch { workspaceRepository.toggleFavorite(toolId) }
    }

    fun ensureFavorite(toolId: String, shouldBeFavorite: Boolean) {
        viewModelScope.launch {
            val currentlyFavorite = toolId in uiState.value.favoriteIds
            if (currentlyFavorite != shouldBeFavorite) {
                workspaceRepository.toggleFavorite(toolId)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { workspaceRepository.clearHistory() }
    }

    fun suggestToolForFile(file: RecentFileRecord): String? {
        val ext = file.displayName.substringAfterLast('.', "")
        return registry.suggestForInput(ext, file.mimeType).firstOrNull()?.id
            ?: registry.getDescriptor("files_inspector")?.id
            ?: registry.getAllDescriptors().firstOrNull()?.id
    }
}

private fun categoryIdForFile(file: RecentFileRecord): String {
    val mime = file.mimeType.lowercase()
    val ext = file.displayName.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("image/") || ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp") -> "image"
        mime == "application/pdf" || ext == "pdf" -> "pdf"
        mime.startsWith("audio/") || ext in setOf("mp3", "wav", "m4a", "aac", "ogg", "flac") -> "audio"
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "webm") -> "video"
        mime.contains("json") || mime.contains("csv") || ext in setOf("json", "csv", "tsv", "sql") -> "data"
        mime.startsWith("text/") || ext in setOf("txt", "md", "log") -> "text"
        ext in setOf("xml", "yaml", "yml", "html", "css", "js") -> "developer"
        else -> "files"
    }
}

@Composable
fun LibraryScreen(
    onOpenTool: (toolId: String, initialUri: String?) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val colors = ZeltonTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current

    val reducedMotion = remember(context) {
        !ValueAnimator.areAnimatorsEnabled() ||
            runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) == 0f
            }.getOrDefault(false)
    }

    val tabs = remember { listOf("Favorites", "Recently Used", "Recent Files", "History") }

    val handleFavoriteToggle: (ToolDefinition) -> Unit = { tool ->
        val wasFavorite = tool.id in state.favoriteIds
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.toggleFavorite(tool.id)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = if (wasFavorite) {
                "Removed ${tool.name} from favorites"
            } else {
                "Added ${tool.name} to favorites"
            }
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.ensureFavorite(tool.id, shouldBeFavorite = wasFavorite)
            }
        }
    }

    Scaffold(
        snackbarHost = { ZeltonSnackbarHost(hostState = snackbarHostState) },
        containerColor = androidx.compose.ui.graphics.Color.Transparent
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZeltonSpacing.lg, vertical = ZeltonSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    BeeMascot(
                        state = BeeState.IDLE,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.width(ZeltonSpacing.sm))
                    Column {
                        Text(
                            text = "LIBRARY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Favorites, recents and history",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                if (state.history.isNotEmpty() || state.recentTools.isNotEmpty() || state.recentFiles.isNotEmpty()) {
                    ZeltonTextButton(
                        text = "Clear history",
                        onClick = { showClearConfirm = true },
                        leadingIcon = Icons.Rounded.DeleteSweep,
                        contentColor = colors.primaryAccent
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = colors.backgroundSecondary.copy(alpha = 0.92f),
                contentColor = colors.primaryAccent,
                edgePadding = ZeltonSpacing.lg,
                indicator = { tabPositions ->
                    if (selectedTab in tabPositions.indices) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = colors.honeyBrand
                        )
                    }
                },
                divider = {
                    HorizontalDivider(
                        thickness = ZeltonSpacing.borderWidth,
                        color = colors.borderSubtle
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    val selected = selectedTab == index
                    Tab(
                        selected = selected,
                        onClick = { selectedTab = index },
                        selectedContentColor = colors.primaryAccent,
                        unselectedContentColor = colors.textSecondary,
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = when {
                    maxWidth >= 960.dp -> 3
                    maxWidth >= 600.dp -> 2
                    else -> 1
                }
                val itemFadeInSpec = if (reducedMotion) snap<Float>() else tween<Float>(200)
                val itemPlacementSpec = if (reducedMotion) {
                    snap<IntOffset>()
                } else {
                    tween<IntOffset>(240, easing = FastOutSlowInEasing)
                }
                val itemFadeOutSpec = if (reducedMotion) snap<Float>() else tween<Float>(180)

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(animationSpec = snap()) togetherWith fadeOut(animationSpec = snap())
                        } else {
                            fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(180, easing = FastOutSlowInEasing))
                        }
                    },
                    label = "LibraryTabContent"
                ) { activeTab ->
                    when (activeTab) {
                        0 -> {
                            if (state.favorites.isEmpty()) {
                                ZeltonEmptyState(
                                    title = "No favorites yet",
                                    subtitle = "Star any tool from Explore or inside a tool screen.",
                                    icon = Icons.Rounded.Star,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(columns),
                                    contentPadding = PaddingValues(ZeltonSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
                                ) {
                                    items(state.favorites, key = { it.id }) { tool ->
                                        ZeltonToolCard(
                                            title = tool.name,
                                            description = tool.shortDescription,
                                            categoryLabel = tool.category.displayName,
                                            categoryId = tool.category.id,
                                            onClick = { onOpenTool(tool.id, null) },
                                            isFavorite = true,
                                            onFavoriteToggle = { handleFavoriteToggle(tool) },
                                            requiresNetwork = tool.requiresNetwork,
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = itemFadeInSpec,
                                                placementSpec = itemPlacementSpec,
                                                fadeOutSpec = itemFadeOutSpec
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (state.recentTools.isEmpty()) {
                                ZeltonEmptyState(
                                    title = "No recently used tools",
                                    subtitle = "Tools you run appear here for quick access.",
                                    icon = Icons.Rounded.History,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(columns),
                                    contentPadding = PaddingValues(ZeltonSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
                                ) {
                                    items(state.recentTools, key = { it.id }) { tool ->
                                        ZeltonToolCard(
                                            title = tool.name,
                                            description = tool.shortDescription,
                                            categoryLabel = tool.category.displayName,
                                            categoryId = tool.category.id,
                                            onClick = { onOpenTool(tool.id, null) },
                                            isFavorite = tool.id in state.favoriteIds,
                                            onFavoriteToggle = { handleFavoriteToggle(tool) },
                                            requiresNetwork = tool.requiresNetwork,
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = itemFadeInSpec,
                                                placementSpec = itemPlacementSpec,
                                                fadeOutSpec = itemFadeOutSpec
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (state.recentFiles.isEmpty()) {
                                ZeltonEmptyState(
                                    title = "No recent files",
                                    subtitle = "Files opened via Universal Import or tools appear here.",
                                    icon = Icons.Rounded.FolderOpen,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(columns),
                                    contentPadding = PaddingValues(ZeltonSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
                                ) {
                                    items(state.recentFiles, key = { it.uri }) { file ->
                                        ZeltonCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem(
                                                    fadeInSpec = itemFadeInSpec,
                                                    placementSpec = itemPlacementSpec,
                                                    fadeOutSpec = itemFadeOutSpec
                                                ),
                                            onClick = {
                                                val target = viewModel.suggestToolForFile(file)
                                                if (target != null) {
                                                    onOpenTool(target, file.uri)
                                                } else {
                                                    scope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        snackbarHostState.showSnackbar("No matching tool available for this file")
                                                    }
                                                }
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ZeltonCategoryIcon(
                                                    categoryId = categoryIdForFile(file),
                                                    showContainer = true,
                                                    containerSize = 36.dp,
                                                    size = 18.dp
                                                )
                                                Spacer(Modifier.width(ZeltonSpacing.md))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = file.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(ZeltonSpacing.xs))
                                                    Text(
                                                        text = "${file.mimeType} · ${SafFileHelper.formatBytes(file.sizeBytes)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(Modifier.width(ZeltonSpacing.sm))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = colors.textMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            if (state.history.isEmpty()) {
                                ZeltonEmptyState(
                                    title = "No processing history",
                                    subtitle = "Local operations executed in Zelton are logged here.",
                                    icon = Icons.Rounded.History,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(columns),
                                    contentPadding = PaddingValues(ZeltonSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md),
                                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
                                ) {
                                    items(state.history, key = { it.id }) { entry ->
                                        val categoryId = state.toolCategoriesById[entry.toolId] ?: "utilities"
                                        ZeltonCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem(
                                                    fadeInSpec = itemFadeInSpec,
                                                    placementSpec = itemPlacementSpec,
                                                    fadeOutSpec = itemFadeOutSpec
                                                ),
                                            onClick = { onOpenTool(entry.toolId, null) }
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
                                                Spacer(Modifier.width(ZeltonSpacing.md))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = entry.toolName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                                            .format(Date(entry.timestampMillis)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(ZeltonSpacing.sm))
                                            Text(
                                                text = entry.summary,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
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
    }

    if (showClearConfirm) {
        ZeltonConfirmDialog(
            title = "Clear history?",
            message = "This clears your recent tools, recent files, and processing history. Your favorites stay saved.",
            confirmLabel = "Clear",
            dismissLabel = "Cancel",
            isDestructive = true,
            icon = Icons.Rounded.DeleteSweep,
            onConfirm = {
                showClearConfirm = false
                viewModel.clearHistory()
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Library history cleared")
                }
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}
