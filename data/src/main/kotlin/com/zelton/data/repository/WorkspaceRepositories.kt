package com.zelton.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zelton.data.local.FavoriteEntity
import com.zelton.data.local.HistoryEntity
import com.zelton.data.local.RecentFileEntity
import com.zelton.data.local.RecentToolEntity
import com.zelton.data.local.StudentDao
import com.zelton.data.local.StudentItemEntity
import com.zelton.data.local.WorkspaceDao
import com.zelton.domain.model.HistoryRecord
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.StudentItemKind
import com.zelton.domain.model.StudentItemRecord
import com.zelton.domain.model.ThemeMode
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.StudentRepository
import com.zelton.domain.repository.UserPreferences
import com.zelton.domain.repository.WorkspaceRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.zeltonPrefs by preferencesDataStore(name = "zelton_preferences")

@Singleton
class RoomWorkspaceRepository @Inject constructor(
    private val dao: WorkspaceDao
) : WorkspaceRepository {

    override fun observeFavoriteIds(): Flow<Set<String>> =
        dao.observeFavoriteIds().map { it.toSet() }

    override fun observeRecentToolIds(): Flow<List<String>> =
        dao.observeRecentToolIds()

    override fun observeHistory(): Flow<List<HistoryRecord>> =
        dao.observeHistory().map { list ->
            list.map {
                HistoryRecord(
                    id = it.id,
                    toolId = it.toolId,
                    toolName = it.toolName,
                    summary = it.summary,
                    timestampMillis = it.timestampMillis
                )
            }
        }

    override fun observeRecentFiles(): Flow<List<RecentFileRecord>> =
        dao.observeRecentFiles().map { list ->
            list.map {
                RecentFileRecord(
                    uri = it.uri,
                    displayName = it.displayName,
                    mimeType = it.mimeType,
                    sizeBytes = it.sizeBytes,
                    lastOpenedMillis = it.lastOpenedMillis
                )
            }
        }

    override suspend fun toggleFavorite(toolId: String) {
        if (dao.isFavorite(toolId)) {
            dao.deleteFavorite(toolId)
        } else {
            dao.insertFavorite(FavoriteEntity(toolId = toolId, addedAtMillis = System.currentTimeMillis()))
        }
    }

    override suspend fun recordToolUsed(toolId: String, toolName: String, summary: String) {
        val now = System.currentTimeMillis()
        val existing = dao.getRecentTool(toolId)
        dao.upsertRecentTool(
            RecentToolEntity(
                toolId = toolId,
                lastUsedMillis = now,
                openCount = (existing?.openCount ?: 0) + 1
            )
        )
        dao.insertHistory(
            HistoryEntity(
                toolId = toolId,
                toolName = toolName,
                summary = summary,
                timestampMillis = now
            )
        )
    }

    override suspend fun recordRecentFile(file: RecentFileRecord) {
        dao.upsertRecentFile(
            RecentFileEntity(
                uri = file.uri,
                displayName = file.displayName,
                mimeType = file.mimeType,
                sizeBytes = file.sizeBytes,
                lastOpenedMillis = file.lastOpenedMillis
            )
        )
    }

    override suspend fun clearHistory() {
        dao.clearHistory()
        dao.clearRecentTools()
        dao.clearRecentFiles()
    }

    override suspend fun clearAllWorkspaceData() {
        dao.clearHistory()
        dao.clearRecentTools()
        dao.clearRecentFiles()
        dao.clearFavorites()
    }
}

@Singleton
class RoomStudentRepository @Inject constructor(
    private val studentDao: StudentDao
) : StudentRepository {

    override fun observeItems(kind: StudentItemKind?): Flow<List<StudentItemRecord>> {
        val source = if (kind == null) {
            studentDao.observeAll()
        } else {
            studentDao.observeByKind(kind.name)
        }
        return source.map { rows ->
            rows.mapNotNull { row ->
                val parsedKind = runCatching { StudentItemKind.valueOf(row.kind) }.getOrNull() ?: return@mapNotNull null
                StudentItemRecord(
                    id = row.id,
                    kind = parsedKind,
                    title = row.title,
                    payloadJson = row.payloadJson,
                    dueAtMillis = row.dueAtMillis,
                    updatedAtMillis = row.updatedAtMillis
                )
            }
        }
    }

    override suspend fun upsertItem(item: StudentItemRecord): Long =
        studentDao.upsert(
            StudentItemEntity(
                id = item.id,
                kind = item.kind.name,
                title = item.title,
                payloadJson = item.payloadJson,
                dueAtMillis = item.dueAtMillis,
                updatedAtMillis = item.updatedAtMillis
            )
        )

    override suspend fun deleteItem(id: Long) {
        studentDao.deleteById(id)
    }

    override suspend fun clearKind(kind: StudentItemKind) {
        studentDao.clearKind(kind.name)
    }
}

@Singleton
class DataStorePreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : PreferencesRepository {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only")
        val AUTO_CLEAN_TEMP = booleanPreferencesKey("auto_clean_temp")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    override val preferences: Flow<UserPreferences> =
        context.zeltonPrefs.data.map { prefs ->
            val theme = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK)
            UserPreferences(
                themeMode = theme,
                offlineOnlyMode = prefs[Keys.OFFLINE_ONLY] ?: false,
                autoCleanTempFiles = prefs[Keys.AUTO_CLEAN_TEMP] ?: true,
                onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.zeltonPrefs.edit { it[Keys.THEME] = mode.name }
    }

    override suspend fun setOfflineOnlyMode(enabled: Boolean) {
        context.zeltonPrefs.edit { it[Keys.OFFLINE_ONLY] = enabled }
    }

    override suspend fun setAutoCleanTempFiles(enabled: Boolean) {
        context.zeltonPrefs.edit { it[Keys.AUTO_CLEAN_TEMP] = enabled }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.zeltonPrefs.edit { it[Keys.ONBOARDING_DONE] = completed }
    }
}
