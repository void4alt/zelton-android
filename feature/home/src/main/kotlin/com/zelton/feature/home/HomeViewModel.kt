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
import com.zelton.domain.repository.UserPreferences
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val favoriteIds: Set<String> = emptySet(),
    val recentTools: List<ToolDefinition> = emptyList(),
    val searchResults: List<ToolDefinition> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val offlineOnlyMode: Boolean = false,
    val importedFileRouting: ImportedFileRouting? = null,
    val importError: String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val registry: ToolRegistry,
    private val workspaceRepository: WorkspaceRepository,
    private val preferencesRepository: PreferencesRepository,
    private val safFileHelper: SafFileHelper
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val recentSearchesFlow = MutableStateFlow<List<String>>(emptyList())
    private val importedRoutingFlow = MutableStateFlow<ImportedFileRouting?>(null)
    private val importErrorFlow = MutableStateFlow<String?>(null)

    private val quickIds = listOf(
        "image_compress", "pdf_merge", "dev_json_format", "data_csv_to_json",
        "text_word_count", "dev_qr_gen", "dev_password", "files_zip"
    )

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            queryFlow,
            recentSearchesFlow,
            workspaceRepository.observeFavoriteIds(),
            workspaceRepository.observeRecentToolIds(),
            preferencesRepository.preferences
        ) { query, recentSearches, favIds, recentIds, prefs ->
            HomeCombinedInputs(query, recentSearches, favIds, recentIds, prefs)
        },
        importedRoutingFlow,
        importErrorFlow
    ) { inputs, imported, importErr ->
        val all = registry.getAllDescriptors()
        val byId = all.associateBy { it.id }
        HomeUiState(
            searchQuery = inputs.query,
            totalToolCount = registry.count(),
            categoryCounts = registry.countByCategory(),
            quickActionTools = quickIds.mapNotNull { byId[it] },
            popularTools = all.take(8),
            favoriteTools = inputs.favoriteIds.mapNotNull { byId[it] },
            favoriteIds = inputs.favoriteIds,
            recentTools = inputs.recentToolIds.mapNotNull { byId[it] }.take(6),
            searchResults = if (inputs.query.isBlank()) emptyList() else registry.filter(query = inputs.query),
            recentSearches = inputs.recentSearches,
            offlineOnlyMode = inputs.prefs.offlineOnlyMode,
            importedFileRouting = imported,
            importError = importErr
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(
            totalToolCount = registry.count(),
            categoryCounts = registry.countByCategory(),
            popularTools = registry.getAllDescriptors().take(8)
        )
    )

    fun onSearchQueryChange(query: String) {
        queryFlow.value = query
    }

    fun searchDirect(query: String): List<ToolDefinition> =
        registry.filter(query = query)

    fun onSearchSubmitted(query: String = queryFlow.value) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        recentSearchesFlow.value = buildList {
            add(normalized)
            recentSearchesFlow.value
                .filterNot { it.equals(normalized, ignoreCase = true) }
                .take(MAX_RECENT_SEARCHES - 1)
                .forEach { add(it) }
        }
    }

    fun selectRecentSearch(term: String) {
        queryFlow.value = term
        onSearchSubmitted(term)
    }

    fun removeRecentSearch(term: String) {
        recentSearchesFlow.value = recentSearchesFlow.value.filterNot {
            it.equals(term, ignoreCase = true)
        }
    }

    fun clearRecentSearches() {
        recentSearchesFlow.value = emptyList()
    }

    fun clearSearch() {
        queryFlow.value = ""
    }

    fun toggleFavorite(toolId: String) {
        viewModelScope.launch {
            workspaceRepository.toggleFavorite(toolId)
        }
    }

    fun onUniversalFilePicked(uriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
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
                    ImportedFileRouting(
                        metadata = meta,
                        suggestedTools = if (suggested.isNotEmpty()) suggested else registry.getAllDescriptors().take(6)
                    )
                }
            }.onSuccess { routing ->
                importErrorFlow.value = null
                importedRoutingFlow.value = routing
            }.onFailure { err ->
                importErrorFlow.value = err.message ?: "Unable to read shared file"
            }
        }
    }

    fun dismissImportedRouting() {
        importedRoutingFlow.value = null
    }

    fun dismissImportError() {
        importErrorFlow.value = null
    }

    private companion object {
        const val MAX_RECENT_SEARCHES = 6
    }
}

private data class HomeCombinedInputs(
    val query: String,
    val recentSearches: List<String>,
    val favoriteIds: Set<String>,
    val recentToolIds: List<String>,
    val prefs: UserPreferences
)
