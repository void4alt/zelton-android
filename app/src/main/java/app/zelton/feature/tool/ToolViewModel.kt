package app.zelton.feature.tool

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.zelton.core.io.ExportStore
import app.zelton.data.repo.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class ToolViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val exportStore: ExportStore,
    @ApplicationContext private val context: Context
) : ViewModel() {

    fun isFavorite(toolId: String): Flow<Boolean> = library.isFavorite(toolId)

    fun toggleFavorite(toolId: String, favorite: Boolean) {
        viewModelScope.launch { library.toggleFavorite(toolId, favorite) }
    }

    fun record(toolId: String, ok: Boolean, summary: String) {
        viewModelScope.launch { library.recordUsage(toolId, ok, summary) }
    }

    suspend fun saveToUri(toolId: String, name: String, mime: String, bytes: ByteArray, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("Could not open the destination")
                val cache = exportStore.write(bytes, name)
                library.recordExport(toolId, cache.name, mime, cache.length(), cache.absolutePath)
                cache.name
            }
        }

    suspend fun stageExport(toolId: String, name: String, mime: String, bytes: ByteArray): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cache = exportStore.write(bytes, name)
                library.recordExport(toolId, cache.name, mime, cache.length(), cache.absolutePath)
                cache
            }
        }
}
