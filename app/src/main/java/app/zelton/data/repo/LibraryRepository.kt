package app.zelton.data.repo

import app.zelton.data.db.ExportRecordEntity
import app.zelton.data.db.FavoriteEntity
import app.zelton.data.db.HistoryEntity
import app.zelton.data.db.LibraryDao
import app.zelton.data.db.ToolUsageEntity
import app.zelton.domain.ToolRegistry
import app.zelton.domain.ToolSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class RecentTool(val spec: ToolSpec, val lastUsedAt: Long, val useCount: Int)

data class HistoryItem(val id: Long, val toolId: String, val title: String, val ok: Boolean, val summary: String, val createdAt: Long)

data class ExportItem(val id: Long, val name: String, val mime: String, val sizeBytes: Long, val localPath: String, val toolId: String, val createdAt: Long)

@Singleton
class LibraryRepository @Inject constructor(private val dao: LibraryDao) {

    val favorites: Flow<List<ToolSpec>> = dao.observeFavorites().map { rows ->
        rows.mapNotNull { ToolRegistry.byId[it.toolId] }
    }

    val favoriteIds: Flow<Set<String>> = dao.observeFavorites().map { rows -> rows.map { it.toolId }.toSet() }

    fun isFavorite(toolId: String): Flow<Boolean> = dao.observeIsFavorite(toolId)

    val recents: Flow<List<RecentTool>> = dao.observeUsage().map { rows ->
        rows.mapNotNull { row -> ToolRegistry.byId[row.toolId]?.let { RecentTool(it, row.lastUsedAt, row.useCount) } }
    }

    val history: Flow<List<HistoryItem>> = dao.observeHistory().map { rows ->
        rows.map { HistoryItem(it.id, it.toolId, it.toolTitle, it.ok, it.summary, it.createdAt) }
    }

    val exports: Flow<List<ExportItem>> = dao.observeExports().map { rows ->
        rows.map { ExportItem(it.id, it.name, it.mime, it.sizeBytes, it.localPath, it.toolId, it.createdAt) }
    }

    suspend fun toggleFavorite(toolId: String, favorite: Boolean) {
        if (favorite) dao.addFavorite(FavoriteEntity(toolId, System.currentTimeMillis()))
        else dao.removeFavorite(toolId)
    }

    suspend fun recordUsage(toolId: String, ok: Boolean, summary: String) {
        val now = System.currentTimeMillis()
        val existing = dao.usageFor(toolId)
        dao.upsertUsage(ToolUsageEntity(toolId, now, (existing?.useCount ?: 0) + 1))
        val title = ToolRegistry.byId[toolId]?.title ?: toolId
        dao.insertHistory(HistoryEntity(toolId = toolId, toolTitle = title, ok = ok, summary = summary.take(280), createdAt = now))
    }

    suspend fun recordExport(toolId: String, name: String, mime: String, size: Long, path: String) {
        dao.insertExport(ExportRecordEntity(name = name, mime = mime, sizeBytes = size, localPath = path, toolId = toolId, createdAt = System.currentTimeMillis()))
    }

    suspend fun clearHistory() {
        dao.clearHistory()
        dao.clearExports()
    }
}
