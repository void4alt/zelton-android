package com.zelton.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zelton.data.local.ZeltonDatabase
import com.zelton.data.repository.RoomWorkspaceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WorkspaceRepositoryTest {
    private lateinit var db: ZeltonDatabase
    private lateinit var repo: RoomWorkspaceRepository

    @Before
    fun setup() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, ZeltonDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomWorkspaceRepository(db.workspaceDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun favoritesRecentsAndHistoryPersistAndClear() = runTest {
        repo.toggleFavorite("dev_json_format")
        assertTrue("dev_json_format" in repo.observeFavoriteIds().first())

        repo.recordToolUsed("dev_json_format", "JSON Formatter", "Formatted 100 B")
        assertEquals(listOf("dev_json_format"), repo.observeRecentToolIds().first())
        assertEquals(1, repo.observeHistory().first().size)

        repo.clearHistory()
        assertTrue(repo.observeHistory().first().isEmpty())
        assertTrue(repo.observeRecentToolIds().first().isEmpty())
        assertTrue("dev_json_format" in repo.observeFavoriteIds().first())
    }
}
