package com.zelton.feature.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.LocalStatusBadge
import com.zelton.designsystem.components.OfflineModeBanner
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonCategoryIcon
import com.zelton.designsystem.components.ZeltonEmptyState
import com.zelton.designsystem.components.ZeltonSearchBar
import com.zelton.designsystem.components.ZeltonSnackbarHost
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.components.ZeltonToolCard
import com.zelton.designsystem.components.ZeltonToolCompactRow
import com.zelton.designsystem.components.ZeltonToolPillCard
import com.zelton.designsystem.components.ZeltonWordmark
import com.zelton.designsystem.components.zeltonCategoryIconFor
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenTool: (toolId: String, initialUri: String?) -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenExplore: () -> Unit,
    incomingFileUri: String? = null,
    onConsumeIncomingFile: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val colors = ZeltonTheme.colors
    val spacing = ZeltonTheme.spacing
    val shapes = ZeltonTheme.shapes
    val snackbarHostState = remember { SnackbarHostState() }
    val greeting = remember { contextualGreeting() }

    LaunchedEffect(incomingFileUri) {
        if (!incomingFileUri.isNullOrBlank()) {
            viewModel.onUniversalFilePicked(incomingFileUri)
            onConsumeIncomingFile()
        }
    }

    LaunchedEffect(state.importError) {
        val err = state.importError
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.dismissImportError()
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onUniversalFilePicked(uri.toString())
        }
    }

    val sortedCategories = remember {
        ToolCategory.entries.sortedBy { it.order }
    }

    Scaffold(
        snackbarHost = {
            ZeltonSnackbarHost(
                hostState = snackbarHostState,
                isError = true
            )
        },
        containerColor = colors.backgroundPrimary,
        contentWindowInsets = WindowInsets.ime.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
        )
    ) { scaffoldPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
        ) {
            val isWide = maxWidth >= 600.dp
            val toolColumns = when {
                maxWidth >= 840.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }
            val categoryColumns = when {
                maxWidth >= 840.dp -> 3
                maxWidth >= 360.dp -> 2
                else -> 1
            }
            val horizontalPadding = if (isWide) spacing.xxl else spacing.lg

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = spacing.lg,
                    bottom = spacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.lg)
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ZeltonWordmark(
                            subtitle = "${state.totalToolCount} native utilities",
                            markSize = 36.dp
                        )
                        LocalStatusBadge(requiresNetwork = false)
                    }
                }

                if (state.searchQuery.isBlank()) {
                    item(key = "greeting") {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            Text(
                                text = "$greeting — ready on-device",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Fast local tools for images, PDFs, text, data, and media.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                if (state.offlineOnlyMode) {
                    item(key = "offline_banner") {
                        OfflineModeBanner(modifier = Modifier.fillMaxWidth())
                    }
                }

                item(key = "hero_search") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        ZeltonSearchBar(
                            query = state.searchQuery,
                            onQueryChange = viewModel::onSearchQueryChange,
                            placeholder = "Search 100+ tools...",
                            onSearch = {
                                viewModel.onSearchSubmitted()
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        )

                        if (state.recentSearches.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Recent searches",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted
                                )
                                ZeltonTextButton(
                                    text = "Clear",
                                    onClick = viewModel::clearRecentSearches,
                                    modifier = Modifier.semantics {
                                        contentDescription = "Clear recent searches"
                                    }
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                items(state.recentSearches, key = { "recent_search_$it" }) { term ->
                                    ZeltonCategoryChip(
                                        label = term,
                                        selected = state.searchQuery.equals(term, ignoreCase = true),
                                        onClick = {
                                            viewModel.selectRecentSearch(term)
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        },
                                        leadingIcon = Icons.Rounded.History
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.searchQuery.isNotBlank()) {
                    if (state.searchResults.isNotEmpty()) {
                        item(key = "search_results_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${state.searchResults.size} matching tools",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.semantics { heading() }
                                )
                                ZeltonTextButton(
                                    text = "Clear",
                                    onClick = {
                                        viewModel.clearSearch()
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                )
                            }
                        }
                    }

                    if (state.searchResults.isEmpty()) {
                        item(key = "search_empty") {
                            ZeltonEmptyState(
                                title = "No matching tools",
                                subtitle = "Try another keyword or clear your search.",
                                icon = Icons.Rounded.SearchOff,
                                actionLabel = "Clear search",
                                onAction = { viewModel.clearSearch() }
                            )
                        }
                    } else if (toolColumns == 1) {
                        items(state.searchResults, key = { "search_${it.id}" }) { tool ->
                            ZeltonToolCompactRow(
                                title = tool.name,
                                description = tool.shortDescription,
                                categoryId = tool.category.id,
                                onClick = {
                                    viewModel.onSearchSubmitted()
                                    onOpenTool(tool.id, null)
                                }
                            )
                        }
                    } else {
                        items(
                            items = state.searchResults.chunked(toolColumns),
                            key = { "search_row_${it.first().id}" }
                        ) { rowTools ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(spacing.md)
                            ) {
                                rowTools.forEach { tool ->
                                    ZeltonToolCompactRow(
                                        title = tool.name,
                                        description = tool.shortDescription,
                                        categoryId = tool.category.id,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        onClick = {
                                            viewModel.onSearchSubmitted()
                                            onOpenTool(tool.id, null)
                                        }
                                    )
                                }
                                repeat(toolColumns - rowTools.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    item(key = "quick_import") {
                        QuickImportSurface(
                            onImportImage = { filePicker.launch(arrayOf("image/*")) },
                            onImportPdf = { filePicker.launch(arrayOf("application/pdf")) },
                            onImportFile = { filePicker.launch(arrayOf("*/*")) }
                        )
                    }

                    if (state.favoriteTools.isNotEmpty()) {
                        item(key = "favorites_header") {
                            SectionHeader(
                                title = "Favorites",
                                actionLabel = "Explore",
                                onAction = onOpenExplore
                            )
                        }
                        item(key = "favorites_row") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                                items(state.favoriteTools, key = { "fav_${it.id}" }) { tool ->
                                    ZeltonToolPillCard(
                                        title = tool.name,
                                        description = tool.shortDescription,
                                        categoryLabel = tool.category.displayName,
                                        categoryId = tool.category.id,
                                        isFavorite = true,
                                        onClick = { onOpenTool(tool.id, null) }
                                    )
                                }
                            }
                        }
                    }

                    if (state.recentTools.isNotEmpty()) {
                        item(key = "recents_header") {
                            SectionHeader(
                                title = "Recently used",
                                actionLabel = null,
                                onAction = {}
                            )
                        }
                        item(key = "recents_row") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                                items(state.recentTools, key = { "rec_${it.id}" }) { tool ->
                                    ZeltonToolPillCard(
                                        title = tool.name,
                                        description = tool.shortDescription,
                                        categoryLabel = tool.category.displayName,
                                        categoryId = tool.category.id,
                                        isFavorite = tool.id in state.favoriteIds,
                                        onClick = { onOpenTool(tool.id, null) }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "popular_header") {
                        SectionHeader(
                            title = "Popular tools",
                            actionLabel = "View all",
                            onAction = onOpenExplore
                        )
                    }

                    if (toolColumns == 1) {
                        items(state.popularTools, key = { "pop_${it.id}" }) { tool ->
                            AnimatedFavoriteToolCard(
                                tool = tool,
                                isFavorite = tool.id in state.favoriteIds,
                                onClick = { onOpenTool(tool.id, null) },
                                onFavoriteToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleFavorite(tool.id)
                                }
                            )
                        }
                    } else {
                        items(
                            items = state.popularTools.chunked(toolColumns),
                            key = { "pop_row_${it.first().id}" }
                        ) { rowTools ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(spacing.md)
                            ) {
                                rowTools.forEach { tool ->
                                    AnimatedFavoriteToolCard(
                                        tool = tool,
                                        isFavorite = tool.id in state.favoriteIds,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        onClick = { onOpenTool(tool.id, null) },
                                        onFavoriteToggle = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.toggleFavorite(tool.id)
                                        }
                                    )
                                }
                                repeat(toolColumns - rowTools.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item(key = "categories_header") {
                        SectionHeader(
                            title = "Browse categories",
                            actionLabel = "Explore",
                            onAction = onOpenExplore
                        )
                    }

                    items(
                        items = sortedCategories.chunked(categoryColumns),
                        key = { "cat_row_${it.first().id}" }
                    ) { rowCategories ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md)
                        ) {
                            rowCategories.forEach { category ->
                                CategoryBrowserCard(
                                    category = category,
                                    toolCount = state.categoryCounts[category] ?: 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    onClick = { onOpenCategory(category) }
                                )
                            }
                            repeat(categoryColumns - rowCategories.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    state.importedFileRouting?.let { routing ->
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissImportedRouting,
            containerColor = colors.surfaceCard,
            contentColor = colors.textPrimary,
            shape = shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xl, vertical = spacing.sm)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                Text(
                    text = routing.metadata.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${routing.metadata.mimeType} · ${SafFileHelper.formatBytes(routing.metadata.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Text(
                    text = "Open with a matching tool:",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                routing.suggestedTools.take(8).forEach { tool ->
                    ZeltonToolCompactRow(
                        title = tool.name,
                        description = tool.shortDescription,
                        categoryId = tool.category.id,
                        onClick = {
                            val uri = routing.metadata.uriString
                            viewModel.dismissImportedRouting()
                            onOpenTool(tool.id, uri)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(spacing.lg))
            }
        }
    }
}

@Composable
private fun QuickImportSurface(
    onImportImage: () -> Unit,
    onImportPdf: () -> Unit,
    onImportFile: () -> Unit
) {
    val colors = ZeltonTheme.colors
    val spacing = ZeltonTheme.spacing
    val shapes = ZeltonTheme.shapes

    ZeltonCard(
        modifier = Modifier.fillMaxWidth(),
        shape = shapes.large,
        containerColor = colors.surfaceCard,
        borderColor = colors.border
    ) {
        Text(
            text = "Universal File Import",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = "Pick an image, PDF, or any file. Zelton routes it straight to the right local tool.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(spacing.md))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            QuickImportTile(
                label = "Import Image",
                icon = zeltonCategoryIconFor("image"),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onImportImage
            )
            QuickImportTile(
                label = "Import PDF",
                icon = zeltonCategoryIconFor("pdf"),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onImportPdf
            )
            QuickImportTile(
                label = "Import File",
                icon = Icons.Outlined.FolderOpen,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onImportFile
            )
        }
    }
}

@Composable
private fun QuickImportTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val spacing = ZeltonTheme.spacing
    val shapes = ZeltonTheme.shapes

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .semantics(mergeDescendants = true) {
                contentDescription = label
            },
        shape = shapes.input,
        color = colors.surfaceElevated,
        contentColor = colors.textPrimary,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sm, vertical = spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primaryAccent,
                modifier = Modifier.size(ZeltonSpacing.iconMd)
            )
            Spacer(modifier = Modifier.height(spacing.xs))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnimatedFavoriteToolCard(
    tool: ToolDefinition,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var togglePulseCount by remember { mutableIntStateOf(0) }
    val scale by animateFloatAsState(
        targetValue = if (togglePulseCount % 2 == 1) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        finishedListener = {
            if (togglePulseCount % 2 == 1) {
                togglePulseCount++
            }
        },
        label = "favoriteCardPulse"
    )

    ZeltonToolCard(
        title = tool.name,
        description = tool.shortDescription,
        categoryLabel = tool.category.displayName,
        categoryId = tool.category.id,
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        isFavorite = isFavorite,
        onFavoriteToggle = {
            togglePulseCount++
            onFavoriteToggle()
        },
        requiresNetwork = tool.requiresNetwork
    )
}

@Composable
private fun CategoryBrowserCard(
    category: ToolCategory,
    toolCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val spacing = ZeltonTheme.spacing

    ZeltonCard(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "${category.displayName}, $toolCount tools"
        },
        onClick = onClick,
        containerColor = colors.surfaceCard,
        borderColor = colors.borderSubtle,
        contentPadding = PaddingValues(spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ZeltonCategoryIcon(
                categoryId = category.id,
                showContainer = true,
                containerSize = 36.dp,
                size = 18.dp
            )
            Text(
                text = "$toolCount tools",
                style = MaterialTheme.typography.labelMedium,
                color = colors.primaryAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(spacing.md))
        Text(
            text = category.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = category.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val colors = ZeltonTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )
        if (actionLabel != null) {
            ZeltonTextButton(text = actionLabel, onClick = onAction)
        }
    }
}

private fun contextualGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Working late"
    }
}
