package app.zelton.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ToolUsageEntity::class, FavoriteEntity::class, HistoryEntity::class, ExportRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ZeltonDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}
