package com.zelton.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.zelton.data.local.StudentDao
import com.zelton.data.local.WorkspaceDao
import com.zelton.data.local.ZeltonDatabase
import com.zelton.data.repository.DataStorePreferencesRepository
import com.zelton.data.repository.RoomStudentRepository
import com.zelton.data.repository.RoomWorkspaceRepository
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.StudentRepository
import com.zelton.domain.repository.WorkspaceRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `student_items` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `kind` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `payloadJson` TEXT NOT NULL,
                    `dueAtMillis` INTEGER,
                    `updatedAtMillis` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ZeltonDatabase =
        Room.databaseBuilder(context, ZeltonDatabase::class.java, "zelton.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideWorkspaceDao(db: ZeltonDatabase): WorkspaceDao = db.workspaceDao()

    @Provides
    fun provideStudentDao(db: ZeltonDatabase): StudentDao = db.studentDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindWorkspaceRepository(impl: RoomWorkspaceRepository): WorkspaceRepository

    @Binds
    @Singleton
    abstract fun bindStudentRepository(impl: RoomStudentRepository): StudentRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: DataStorePreferencesRepository): PreferencesRepository
}
