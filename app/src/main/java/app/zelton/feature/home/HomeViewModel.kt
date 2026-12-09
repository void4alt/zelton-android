package app.zelton.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.zelton.data.repo.LibraryRepository
import app.zelton.data.repo.RecentTool
import app.zelton.domain.ToolRegistry
import app.zelton.domain.ToolSpec
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeState(
    val favorites: List<ToolSpec> = emptyList(),
    val recents: List<RecentTool> = emptyList(),
    val popular: List<ToolSpec> = ToolRegistry.popular,
    val totalTools: Int = ToolRegistry.count
)

@HiltViewModel
class HomeViewModel @Inject constructor(library: LibraryRepository) : ViewModel() {

    val state: StateFlow<HomeState> = combine(
        library.favorites,
        library.recents
    ) { favorites, recents ->
        HomeState(favorites = favorites, recents = recents.take(8))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())
}
