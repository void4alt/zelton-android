package app.zelton.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.zelton.data.repo.ExportItem
import app.zelton.data.repo.HistoryItem
import app.zelton.data.repo.LibraryRepository
import app.zelton.data.repo.RecentTool
import app.zelton.domain.ToolSpec
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryState(
    val favorites: List<ToolSpec> = emptyList(),
    val recents: List<RecentTool> = emptyList(),
    val exports: List<ExportItem> = emptyList(),
    val history: List<HistoryItem> = emptyList()
)

@HiltViewModel
class LibraryViewModel @Inject constructor(private val library: LibraryRepository) : ViewModel() {

    val state: StateFlow<LibraryState> = combine(
        library.favorites, library.recents, library.exports, library.history
    ) { favorites, recents, exports, history ->
        LibraryState(favorites, recents, exports, history)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryState())

    fun clearHistory() {
        viewModelScope.launch { library.clearHistory() }
    }
}
