package app.zelton.core.di

import android.content.Context
import androidx.room.Room
import app.zelton.data.db.LibraryDao
import app.zelton.data.db.ZeltonDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): ZeltonDatabase =
        Room.databaseBuilder(context, ZeltonDatabase::class.java, "zelton.db").build()

    @Provides
    fun libraryDao(db: ZeltonDatabase): LibraryDao = db.libraryDao()

    @Provides
    @Singleton
    fun httpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}
