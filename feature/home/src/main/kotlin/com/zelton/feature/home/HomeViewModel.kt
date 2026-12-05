package com.zelton.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zelton.core.io.SafFileHelper
import com.zelton.core.io.UriFileMetadata
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ImportedFileRouting(
    val metadata: UriFileMetadata,
    val suggestedTools: List<ToolDefinition>
)

data class HomeUiState(
    val searchQuery: String = "",
    val totalToolCount: Int = 0,
    val categoryCounts: Map<ToolCategory, Int> = emptyMap(),
    val quickActionTools: List<ToolDefinition> = emptyList(),
    val popularTools: List<ToolDefinition> = emptyList(),
    val favoriteTools: List<ToolDefinition> = emptyList(),
    val recentTools: List<ToolDefinition> = emptyList(),
    val searchResults: List<ToolDefinition> = emptyList(),
    val offlineOnlyMode: Boolean = false,
    val importedFileRouting: ImportedFileRouting? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val registry: ToolRegistry,
    private val workspaceRepository: WorkspaceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val safFileHelper: SafFileHelper
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val importedRoutingFlow = MutableStateFlow<ImportedFileRouting?>(null)

    private val quickIds = listOf(
        "image_compress", "pdf_merge", "dev_json_format", "data_csv_to_json",
        "text_word_count", "dev_qr_gen", "dev_password", "files_zip"
    )

    val uiState: StateFlow<HomeUiState> = combine(
        queryFlow,
        workspaceRepository.observeFavoriteIds(),
        workspaceRepository.observeRecentToolIds(),
        preferencesRepository.preferences,
        importedRoutingFlow
    ) { query, favIds, recentIds, prefs, imported ->
        val all = registry.getAllDescriptors()
        val byId = all.associateBy { it.id }
        HomeUiState(
            searchQuery = query,
            totalToolCount = registry.count(),
            categoryCounts = registry.countByCategory(),
            quickActionTools = quickIds.mapNotNull { byId[it] },
            popularTools = all.take(8),
            favoriteTools = favIds.mapNotNull { byId[it] },
            recentTools = recentIds.mapNotNull { byId[it] }.take(6),
            searchResults = if (query.isBlank()) emptyList() else registry.filter(query = query),
            offlineOnlyMode = prefs.offlineOnlyMode,
            importedFileRouting = imported
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(
            totalToolCount = registry.count(),
            categoryCounts = registry.countByCategory()
        )
    )

    fun onSearchQueryChange(query: String) {
        queryFlow.value = query
    }

    fun onUniversalFilePicked(uriString: String) {
        viewModelScope.launch {
            val meta = safFileHelper.inspectUri(uriString)
            workspaceRepository.recordRecentFile(
                RecentFileRecord(
                    uri = uriString,
                    displayName = meta.displayName,
                    mimeType = meta.mimeType,
                    sizeBytes = meta.sizeBytes,
                    lastOpenedMillis = System.currentTimeMillis()
                )
            )
            val suggested = registry.suggestForInput(meta.extension, meta.mimeType)
            importedRoutingFlow.value = ImportedFileRouting(
                metadata = meta,
                suggestedTools = if (suggested.isNotEmpty()) suggested else registry.getAllDescriptors().take(6)
            )
        }
    }

    fun dismissImportedRouting() {
        importedRoutingFlow.value = null
    }
}
