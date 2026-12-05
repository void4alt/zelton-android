package com.zelton.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonEmptyState
import com.zelton.designsystem.components.ZeltonSurfaceCard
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
    val history: List<HistoryRecord> = emptyList()
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val registry: ToolRegistry,
    private val workspaceRepository: WorkspaceRepository
) : ViewModel() {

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
            history = history
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    fun clearHistory() {
        viewModelScope.launch { workspaceRepository.clearHistory() }
    }

    fun suggestToolForFile(file: RecentFileRecord): String? {
        val ext = file.displayName.substringAfterLast('.', "")
        return registry.suggestForInput(ext, file.mimeType).firstOrNull()?.id
    }
}

@Composable
fun LibraryScreen(
    onOpenTool: (toolId: String, initialUri: String?) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Favorites", "Recent", "Files", "History")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Library", style = MaterialTheme.typography.headlineMedium)
            if (state.history.isNotEmpty() || state.recentTools.isNotEmpty() || state.recentFiles.isNotEmpty()) {
                TextButton(onClick = viewModel::clearHistory) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                    Text(" Clear history")
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (state.favorites.isEmpty()) {
                    ZeltonEmptyState(
                        title = "No favorites yet",
                        subtitle = "Star any tool from Explore or inside a tool screen.",
                        icon = Icons.Rounded.Star
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.favorites, key = { it.id }) { tool ->
                            ZeltonSurfaceCard(onClick = { onOpenTool(tool.id, null) }) {
                                Text(tool.name, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    tool.shortDescription,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (state.recentTools.isEmpty()) {
                    ZeltonEmptyState(
                        title = "No recently used tools",
                        subtitle = "Tools you run appear here for quick access.",
                        icon = Icons.Rounded.History
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.recentTools, key = { it.id }) { tool ->
                            ZeltonSurfaceCard(onClick = { onOpenTool(tool.id, null) }) {
                                Text(tool.name, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    tool.category.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                if (state.recentFiles.isEmpty()) {
                    ZeltonEmptyState(
                        title = "No recent files",
                        subtitle = "Files opened via Universal Import or tools appear here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.recentFiles, key = { it.uri }) { file ->
                            ZeltonSurfaceCard(
                                onClick = {
                                    val target = viewModel.suggestToolForFile(file)
                                    if (target != null) onOpenTool(target, file.uri)
                                }
                            ) {
                                Text(file.displayName, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${file.mimeType} · ${SafFileHelper.formatBytes(file.sizeBytes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                        icon = Icons.Rounded.History
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.history, key = { it.id }) { entry ->
                            ZeltonSurfaceCard(onClick = { onOpenTool(entry.toolId, null) }) {
                                Text(entry.toolName, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    entry.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                        .format(Date(entry.timestampMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
