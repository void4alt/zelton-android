package com.zelton.domain.repository

import com.zelton.domain.model.HistoryRecord
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.StudentItemKind
import com.zelton.domain.model.StudentItemRecord
import com.zelton.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface WorkspaceRepository {
    fun observeFavoriteIds(): Flow<Set<String>>
    fun observeRecentToolIds(): Flow<List<String>>
    fun observeHistory(): Flow<List<HistoryRecord>>
    fun observeRecentFiles(): Flow<List<RecentFileRecord>>

    suspend fun toggleFavorite(toolId: String)
    suspend fun recordToolUsed(toolId: String, toolName: String, summary: String)
    suspend fun recordRecentFile(file: RecentFileRecord)
    suspend fun clearHistory()
    suspend fun clearAllWorkspaceData()
}

interface StudentRepository {
    fun observeItems(kind: StudentItemKind? = null): Flow<List<StudentItemRecord>>
    suspend fun upsertItem(item: StudentItemRecord): Long
    suspend fun deleteItem(id: Long)
    suspend fun clearKind(kind: StudentItemKind)
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val offlineOnlyMode: Boolean = false,
    val autoCleanTempFiles: Boolean = true,
    val onboardingCompleted: Boolean = false
)

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setOfflineOnlyMode(enabled: Boolean)
    suspend fun setAutoCleanTempFiles(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
}
