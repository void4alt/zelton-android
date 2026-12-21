package com.zelton.feature.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.GoldenAmber
import com.zelton.designsystem.color.HoneyForestGreen
import com.zelton.designsystem.components.BeeMascot
import com.zelton.designsystem.components.BeeState
import com.zelton.designsystem.components.HoneyGradientCard
import com.zelton.designsystem.components.HoneycombDecoration
import com.zelton.designsystem.components.OfflineModeBanner
import com.zelton.designsystem.components.PixelDaisy
import com.zelton.designsystem.components.PixelFlower
import com.zelton.designsystem.components.PixelQuickActionTile
import com.zelton.designsystem.components.PixelSectionHeader
import com.zelton.designsystem.components.PixelSparkle
import com.zelton.designsystem.components.PollenField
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
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.PixelNumberStyle
import com.zelton.designsystem.typography.SilkscreenFamily
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenTool: (toolId: String, initialUri: String?) -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenExplore: () -> Unit,
    onOpenStudentHub: () -> Unit = {},
    onOpenDevCenter: () -> Unit = {},
    incomingFileUri: String? = null,
    onConsumeIncomingFile: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val colors = ZeltonTheme.colors
    val spacing = ZeltonTheme.spacing
    val shapes = ZeltonTheme.shapes
    val snackbarHostState = remember { SnackbarHostState() }
    val greeting = remember { contextualGreeting() }

    val listState = rememberLazyListState()
    var beeState by remember { mutableStateOf(BeeState.WELCOME) }
    var beeGlide by remember { mutableFloatStateOf(0f) }
    val glide by animateFloatAsState(
        targetValue = beeGlide,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "bee-glide"
    )

    LaunchedEffect(Unit) {
        delay(1700)
        if (beeState == BeeState.WELCOME && !listState.isScrollInProgress) {
            beeState = BeeState.IDLE
        }
    }

    LaunchedEffect(listState) {
        var lastPosition = 0
        snapshotFlow {
            listState.isScrollInProgress to
                (listState.firstVisibleItemIndex * 100_000 + listState.firstVisibleItemScrollOffset)
        }.collectLatest { (scrolling, position) ->
            if (beeState == BeeState.WELCOME) {
                lastPosition = position
                return@collectLatest
            }
            if (scrolling) {
                beeState = BeeState.FLYING
                val delta = position - lastPosition
                if (delta != 0) {
                    beeGlide = (beeGlide + delta * 0.04f).coerceIn(-16f, 16f)
                }
            } else {
                delay(650)
                beeState = BeeState.IDLE
                beeGlide = 0f
            }
            lastPosition = position
        }
    }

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
        containerColor = Color.Transparent,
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
                else -> 2
            }
            val categoryColumns = when {
                maxWidth >= 840.dp -> 3
                maxWidth >= 360.dp -> 2
                else -> 1
            }
            val horizontalPadding = if (isWide) spacing.xxl else spacing.lg

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = spacing.md,
                    bottom = spacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ZeltonWordmark(
                            subtitle = "PIXEL HONEY STUDIO",
                            markSize = 46.dp
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = state.totalToolCount.toString(),
                                style = PixelNumberStyle,
                                color = GoldenAmber
                            )
                            Text(
                                text = "${state.totalToolCount} native utilities",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                if (state.searchQuery.isBlank()) {
                    item(key = "hero_banner") {
                        HoneyGradientCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(136.dp)
                            ) {
                                HoneycombDecoration(
                                    modifier = Modifier.fillMaxSize(),
                                    color = DeepEspresso,
                                    alpha = 0.10f,
                                    cell = 24.dp
                                )
                                PollenField(
                                    modifier = Modifier.fillMaxSize(),
                                    count = 18,
                                    seed = 7,
                                    tint = DeepEspresso,
                                    alpha = 0.10f
                                )
                                BeeMascot(
                                    state = beeState,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 10.dp, top = 6.dp)
                                        .offset {
                                            IntOffset(
                                                x = (glide * density).roundToInt(),
                                                y = (-glide / 3f * density).roundToInt()
                                            )
                                        }
                                        .size(92.dp)
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 16.dp, end = 98.dp)
                                ) {
                                    Text(
                                        text = "$greeting · THE HIVE IS OPEN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepEspresso.copy(alpha = 0.68f),
                                        letterSpacing = 0.8.sp
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Tools, fresh\nfrom the hive.",
                                        style = TextStyle(
                                            fontFamily = SilkscreenFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            lineHeight = 22.sp
                                        ),
                                        color = DeepEspresso,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Offline-first native utilities gathered in one warm toolbox.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeepEspresso.copy(alpha = 0.80f),
                                        maxLines = 2
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 14.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    PixelDaisy(Modifier.size(16.dp), alpha = 0.85f)
                                    PixelFlower(Modifier.size(20.dp), alpha = 0.9f)
                                    PixelSparkle(Modifier.size(10.dp), alpha = 0.7f)
                                }
                            }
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
                            placeholder = "Search ${state.totalToolCount} tools...",
                            showGoAction = true,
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
                    } else if (maxWidth < 600.dp) {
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
                            onImportFile = { filePicker.launch(arrayOf("*/*")) },
                            onExploreAll = onOpenExplore
                        )
                    }

                    item(key = "flagship_hubs") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            PixelQuickActionTile(
                                label = "Student Hub",
                                icon = Icons.Rounded.School,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenStudentHub
                            )
                            PixelQuickActionTile(
                                label = "Dev Center",
                                icon = Icons.Rounded.Code,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = onOpenDevCenter
                            )
                            PixelQuickActionTile(
                                label = "GPS Studio",
                                icon = Icons.Rounded.LocationOn,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onClick = { onOpenTool("gps_geotag_live", null) }
                            )
                        }
                    }

                    if (state.favoriteTools.isNotEmpty()) {
                        item(key = "favorites_header") {
                            PixelSectionHeader(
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
                            PixelSectionHeader(title = "Recently used")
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
                        PixelSectionHeader(
                            title = "Popular tools",
                            actionLabel = "View all",
                            onAction = onOpenExplore
                        )
                    }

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

                    item(key = "categories_header") {
                        PixelSectionHeader(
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

                    item(key = "local_guarantee_footer") {
                        HoneyGradientCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BeeMascot(state = BeeState.SUCCESS, modifier = Modifier.size(60.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "EVERYTHING STAYS LOCAL",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = DeepEspresso
                                    )
                                    Text(
                                        text = "Files run on-device. No accounts, no tracking, no uploads.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DeepEspresso.copy(alpha = 0.80f)
                                    )
                                }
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
    onImportFile: () -> Unit,
    onExploreAll: () -> Unit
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Universal File Import",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(HoneyForestGreen)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "ON-DEVICE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.success
                )
            }
        }
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = "Pick an image, PDF, or any file. Zelton routes it straight to the right local tool.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(spacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            PixelQuickActionTile(
                label = "Image",
                icon = Icons.Rounded.Image,
                modifier = Modifier.weight(1f),
                onClick = onImportImage
            )
            PixelQuickActionTile(
                label = "PDF",
                icon = Icons.Rounded.PictureAsPdf,
                modifier = Modifier.weight(1f),
                onClick = onImportPdf
            )
            PixelQuickActionTile(
                label = "Any File",
                icon = Icons.Rounded.FileUpload,
                modifier = Modifier.weight(1f),
                onClick = onImportFile
            )
            PixelQuickActionTile(
                label = "All Tools",
                icon = Icons.Rounded.GridView,
                modifier = Modifier.weight(1f),
                onClick = onExploreAll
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
                fontWeight = FontWeight.Bold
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

private fun contextualGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "GOOD MORNING"
        in 12..16 -> "GOOD AFTERNOON"
        in 17..20 -> "GOOD EVENING"
        else -> "UP LATE WITH THE HIVE"
    }
}
