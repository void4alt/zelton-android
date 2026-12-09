package app.zelton.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tool_usage")
data class ToolUsageEntity(
    @PrimaryKey val toolId: String,
    val lastUsedAt: Long,
    val useCount: Int
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val toolId: String,
    val addedAt: Long
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val toolTitle: String,
    val ok: Boolean,
    val summary: String,
    val createdAt: Long
)

@Entity(tableName = "exports")
data class ExportRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mime: String,
    val sizeBytes: Long,
    val localPath: String,
    val toolId: String,
    val createdAt: Long
)
