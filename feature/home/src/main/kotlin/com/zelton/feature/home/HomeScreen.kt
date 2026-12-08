package com.zelton.feature.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.LocalStatusBadge
import com.zelton.designsystem.components.OfflineModeBanner
import com.zelton.designsystem.components.ZeltonEmptyState
import com.zelton.designsystem.components.ZeltonLogoMark
import com.zelton.designsystem.components.ZeltonSurfaceCard
import com.zelton.designsystem.theme.LocalZeltonColors
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition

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
    val ext = LocalZeltonColors.current
    val snackbarHostState = remember { SnackbarHostState() }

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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { scaffoldPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
        ) {
            val isWide = maxWidth >= 600.dp
            val categoryColumns = if (isWide) 3 else 2
            val toolRowColumns = if (isWide) 2 else 1

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ZeltonLogoMark(size = 34.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "ZELTON",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${state.totalToolCount} native utilities",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        LocalStatusBadge(requiresNetwork = false)
                    }
                }

                if (state.offlineOnlyMode) {
                    item {
                        OfflineModeBanner(modifier = Modifier.fillMaxWidth())
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search tools, formats, actions…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                if (state.searchQuery.isNotBlank()) {
                    if (state.searchResults.isEmpty()) {
                        item {
                            ZeltonEmptyState(
                                title = "No matching tools",
                                subtitle = "Try another keyword or clear your search.",
                                actionLabel = "Clear search",
                                onAction = { viewModel.onSearchQueryChange("") }
                            )
                        }
                    } else if (toolRowColumns == 1) {
                        items(state.searchResults, key = { "search_${it.id}" }) { tool ->
                            ToolCompactRow(tool = tool, onClick = { onOpenTool(tool.id, null) })
                        }
                    } else {
                        items(state.searchResults.chunked(toolRowColumns), key = { "search_row_${it.first().id}" }) { rowTools ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowTools.forEach { tool ->
                                    ToolCompactRow(
                                        tool = tool,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onOpenTool(tool.id, null) }
                                    )
                                }
                                if (rowTools.size < toolRowColumns) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            ext.accentGradientStart.copy(alpha = 0.22f),
                                            ext.accentGradientEnd.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Universal File Import",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Pick any Image, PDF, CSV, JSON, Audio, Video, or ZIP file. Zelton routes it straight to the right local tool.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Import Any File")
                                }
                            }
                        }
                    }

                    if (state.favoriteTools.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Favorites", actionLabel = "Explore", onAction = onOpenExplore)
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(state.favoriteTools, key = { "fav_${it.id}" }) { tool ->
                                    ToolPillCard(tool = tool, isFavorite = true, onClick = { onOpenTool(tool.id, null) })
                                }
                            }
                        }
                    }

                    if (state.recentTools.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Recently used", actionLabel = null, onAction = {})
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(state.recentTools, key = { "rec_${it.id}" }) { tool ->
                                    ToolPillCard(tool = tool, isFavorite = false, onClick = { onOpenTool(tool.id, null) })
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Quick actions", actionLabel = "All tools", onAction = onOpenExplore)
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.quickActionTools, key = { "quick_${it.id}" }) { tool ->
                                ToolPillCard(tool = tool, isFavorite = false, onClick = { onOpenTool(tool.id, null) })
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Browse categories", actionLabel = "Explore", onAction = onOpenExplore)
                    }
                    items(ToolCategory.entries.sortedBy { it.order }.chunked(categoryColumns)) { rowCategories ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCategories.forEach { category ->
                                ZeltonSurfaceCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpenCategory(category) }
                                ) {
                                    Text(
                                        text = category.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${state.categoryCounts[category] ?: 0} tools",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = category.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(categoryColumns - rowCategories.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Popular tools", actionLabel = "View all", onAction = onOpenExplore)
                    }
                    if (toolRowColumns == 1) {
                        items(state.popularTools, key = { "pop_${it.id}" }) { tool ->
                            ToolCompactRow(tool = tool, onClick = { onOpenTool(tool.id, null) })
                        }
                    } else {
                        items(state.popularTools.chunked(toolRowColumns), key = { "pop_row_${it.first().id}" }) { rowTools ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowTools.forEach { tool ->
                                    ToolCompactRow(
                                        tool = tool,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onOpenTool(tool.id, null) }
                                    )
                                }
                                if (rowTools.size < toolRowColumns) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.importedFileRouting?.let { routing ->
        ModalBottomSheet(onDismissRequest = viewModel::dismissImportedRouting) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = routing.metadata.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${routing.metadata.mimeType} · ${SafFileHelper.formatBytes(routing.metadata.sizeBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Open with a matching tool:",
                    style = MaterialTheme.typography.titleMedium
                )
                routing.suggestedTools.take(8).forEach { tool ->
                    ToolCompactRow(
                        tool = tool,
                        onClick = {
                            val uri = routing.metadata.uriString
                            viewModel.dismissImportedRouting()
                            onOpenTool(tool.id, uri)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String?, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun ToolPillCard(tool: ToolDefinition, isFavorite: Boolean, onClick: () -> Unit) {
    ZeltonSurfaceCard(
        modifier = Modifier.width(176.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tool.category.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Favorite",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tool.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tool.shortDescription,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToolCompactRow(
    tool: ToolDefinition,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tool.shortDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
