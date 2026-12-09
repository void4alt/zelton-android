package app.zelton.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    @Query("SELECT * FROM tool_usage ORDER BY lastUsedAt DESC")
    fun observeUsage(): Flow<List<ToolUsageEntity>>

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsage(usage: ToolUsageEntity)

    @Query("SELECT * FROM tool_usage WHERE toolId = :toolId")
    suspend fun usageFor(toolId: String): ToolUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE toolId = :toolId")
    suspend fun removeFavorite(toolId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE toolId = :toolId)")
    fun observeIsFavorite(toolId: String): Flow<Boolean>

    @Query("SELECT * FROM history ORDER BY createdAt DESC LIMIT :limit")
    fun observeHistory(limit: Int = 200): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insertHistory(entry: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    @Query("SELECT * FROM exports ORDER BY createdAt DESC LIMIT :limit")
    fun observeExports(limit: Int = 100): Flow<List<ExportRecordEntity>>

    @Insert
    suspend fun insertExport(record: ExportRecordEntity)

    @Query("DELETE FROM exports")
    suspend fun clearExports()
}
