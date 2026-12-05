package com.zelton.data.di

import android.content.Context
import androidx.room.Room
import com.zelton.data.local.WorkspaceDao
import com.zelton.data.local.ZeltonDatabase
import com.zelton.data.repository.DataStorePreferencesRepository
import com.zelton.data.repository.RoomWorkspaceRepository
import com.zelton.domain.repository.PreferencesRepository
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
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ZeltonDatabase =
        Room.databaseBuilder(context, ZeltonDatabase::class.java, "zelton.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideWorkspaceDao(db: ZeltonDatabase): WorkspaceDao = db.workspaceDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindWorkspaceRepository(impl: RoomWorkspaceRepository): WorkspaceRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: DataStorePreferencesRepository): PreferencesRepository
}
