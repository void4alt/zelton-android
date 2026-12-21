package com.zelton.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val toolId: String,
    val addedAtMillis: Long
)

@Entity(tableName = "recent_tools")
data class RecentToolEntity(
    @PrimaryKey val toolId: String,
    val lastUsedMillis: Long,
    val openCount: Int
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val toolName: String,
    val summary: String,
    val timestampMillis: Long
)

@Entity(tableName = "recent_files")
data class RecentFileEntity(
    @PrimaryKey val uri: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastOpenedMillis: Long
)

@Entity(tableName = "student_items")
data class StudentItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val title: String,
    val payloadJson: String,
    val dueAtMillis: Long?,
    val updatedAtMillis: Long
)

@Dao
interface WorkspaceDao {
    @Query("SELECT toolId FROM favorites ORDER BY addedAtMillis DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE toolId = :toolId)")
    suspend fun isFavorite(toolId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE toolId = :toolId")
    suspend fun deleteFavorite(toolId: String)

    @Query("SELECT toolId FROM recent_tools ORDER BY lastUsedMillis DESC LIMIT 30")
    fun observeRecentToolIds(): Flow<List<String>>

    @Query("SELECT * FROM recent_tools WHERE toolId = :toolId LIMIT 1")
    suspend fun getRecentTool(toolId: String): RecentToolEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentTool(entity: RecentToolEntity)

    @Query("SELECT * FROM history ORDER BY timestampMillis DESC LIMIT 100")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insertHistory(entity: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    @Query("DELETE FROM recent_tools")
    suspend fun clearRecentTools()

    @Query("SELECT * FROM recent_files ORDER BY lastOpenedMillis DESC LIMIT 30")
    fun observeRecentFiles(): Flow<List<RecentFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentFile(entity: RecentFileEntity)

    @Query("DELETE FROM recent_files")
    suspend fun clearRecentFiles()

    @Query("DELETE FROM favorites")
    suspend fun clearFavorites()
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM student_items ORDER BY COALESCE(dueAtMillis, 9223372036854775807) ASC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<StudentItemEntity>>

    @Query("SELECT * FROM student_items WHERE kind = :kind ORDER BY COALESCE(dueAtMillis, 9223372036854775807) ASC, updatedAtMillis DESC")
    fun observeByKind(kind: String): Flow<List<StudentItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StudentItemEntity): Long

    @Query("DELETE FROM student_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM student_items WHERE kind = :kind")
    suspend fun clearKind(kind: String)
}

@Database(
    entities = [
        FavoriteEntity::class,
        RecentToolEntity::class,
        HistoryEntity::class,
        RecentFileEntity::class,
        StudentItemEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ZeltonDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun studentDao(): StudentDao
}
