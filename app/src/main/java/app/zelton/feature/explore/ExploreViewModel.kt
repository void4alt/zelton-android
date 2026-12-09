package app.zelton.feature.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.zelton.data.repo.LibraryRepository
import app.zelton.domain.ToolCategory
import app.zelton.domain.ToolRegistry
import app.zelton.domain.ToolSpec
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class ExploreSort(val label: String) {
    POPULAR("Popular"),
    ALPHABETICAL("A-Z"),
    NEWEST("Newest"),
    CATEGORY("Category")
}

data class ExploreState(
    val results: List<ToolSpec> = emptyList(),
    val query: String = "",
    val category: ToolCategory? = null,
    val favoritesOnly: Boolean = false,
    val sort: ExploreSort = ExploreSort.POPULAR,
    val favorites: Set<String> = emptySet()
)

@HiltViewModel
class ExploreViewModel @Inject constructor(library: LibraryRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<ToolCategory?>(null)
    private val favoritesOnly = MutableStateFlow(false)
    private val sort = MutableStateFlow(ExploreSort.POPULAR)

    val state: StateFlow<ExploreState> = combine(
        query, category, favoritesOnly, sort, library.favoriteIds
    ) { q, cat, favOnly, s, favoriteIds ->
        var items = ToolRegistry.search(q)
        if (cat != null) items = items.filter { it.category == cat }
        if (favOnly) items = items.filter { it.id in favoriteIds }
        items = when (s) {
            ExploreSort.ALPHABETICAL -> items.sortedBy { it.title.lowercase() }
            ExploreSort.NEWEST -> items.sortedByDescending { ToolRegistry.all.indexOf(it) }
            ExploreSort.CATEGORY -> items.sortedWith(compareBy({ it.category.ordinal }, { it.title }))
            ExploreSort.POPULAR -> items.sortedBy {
                val popularIndex = ToolRegistry.popularIds.indexOf(it.id)
                if (popularIndex >= 0) popularIndex else 10_000 + ToolRegistry.all.indexOf(it)
            }
        }
        ExploreState(
            results = items,
            query = q,
            category = cat,
            favoritesOnly = favOnly,
            sort = s,
            favorites = favoriteIds
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExploreState())

    fun setInitial(initialQuery: String, initialCategory: String) {
        if (query.value.isEmpty() && initialQuery.isNotEmpty()) query.value = initialQuery
        val parsed = ToolCategory.entries.firstOrNull { it.name == initialCategory }
        if (category.value == null && parsed != null) category.value = parsed
        if (initialCategory == "FAVORITES") favoritesOnly.value = true
    }

    fun setQuery(value: String) { query.value = value }
    fun setCategory(value: ToolCategory?) { category.value = value }
    fun setFavoritesOnly(value: Boolean) { favoritesOnly.value = value }
    fun setSort(value: ExploreSort) { sort.value = value }
}
