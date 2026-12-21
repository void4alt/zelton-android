package com.zelton.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zelton.data.local.ZeltonDatabase
import com.zelton.data.repository.RoomStudentRepository
import com.zelton.data.repository.RoomWorkspaceRepository
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.StudentItemKind
import com.zelton.domain.model.StudentItemRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun favoritesToggleOnAndOffCleanly() = runTest {
        repo.toggleFavorite("dev_json_format")
        repo.toggleFavorite("pdf_merge")
        val favs = repo.observeFavoriteIds().first()
        assertEquals(setOf("dev_json_format", "pdf_merge"), favs)

        repo.toggleFavorite("dev_json_format")
        val afterToggle = repo.observeFavoriteIds().first()
        assertFalse("dev_json_format" in afterToggle)
        assertTrue("pdf_merge" in afterToggle)
    }

    @Test
    fun recordToolUsedIncrementsOpenCountAndOrdersMostRecentFirst() = runTest {
        repo.recordToolUsed("dev_json_format", "JSON Formatter", "Formatted 100 B")
        Thread.sleep(5)
        repo.recordToolUsed("text_word_count", "Word Counter", "12 words")
        Thread.sleep(5)
        repo.recordToolUsed("dev_json_format", "JSON Formatter", "Formatted 240 B")

        val recentIds = repo.observeRecentToolIds().first()
        assertEquals(listOf("dev_json_format", "text_word_count"), recentIds)

        val recentEntity = db.workspaceDao().getRecentTool("dev_json_format")
        assertNotNull(recentEntity)
        assertEquals(2, recentEntity!!.openCount)

        val history = repo.observeHistory().first()
        assertEquals(3, history.size)
        assertEquals("Formatted 240 B", history.first().summary)
    }

    @Test
    fun recentFilesUpsertWithoutDuplicationAndOrderNewestFirst() = runTest {
        repo.recordRecentFile(
            RecentFileRecord(
                uri = "content://doc/1",
                displayName = "old.json",
                mimeType = "application/json",
                sizeBytes = 128L,
                lastOpenedMillis = 1000L
            )
        )
        repo.recordRecentFile(
            RecentFileRecord(
                uri = "content://doc/2",
                displayName = "report.pdf",
                mimeType = "application/pdf",
                sizeBytes = 2048L,
                lastOpenedMillis = 2000L
            )
        )
        repo.recordRecentFile(
            RecentFileRecord(
                uri = "content://doc/1",
                displayName = "updated.json",
                mimeType = "application/json",
                sizeBytes = 512L,
                lastOpenedMillis = 3000L
            )
        )

        val files = repo.observeRecentFiles().first()
        assertEquals(2, files.size)
        assertEquals("content://doc/1", files[0].uri)
        assertEquals("updated.json", files[0].displayName)
        assertEquals(512L, files[0].sizeBytes)
        assertEquals("content://doc/2", files[1].uri)
    }

    @Test
    fun clearHistoryPreservesFavoritesWhileClearAllWipesEverything() = runTest {
        repo.toggleFavorite("dev_json_format")
        repo.recordToolUsed("dev_json_format", "JSON Formatter", "Formatted 100 B")
        repo.recordRecentFile(
            RecentFileRecord(
                uri = "content://doc/1",
                displayName = "sample.json",
                mimeType = "application/json",
                sizeBytes = 64L,
                lastOpenedMillis = 1000L
            )
        )

        repo.clearHistory()
        assertTrue(repo.observeHistory().first().isEmpty())
        assertTrue(repo.observeRecentToolIds().first().isEmpty())
        assertTrue(repo.observeRecentFiles().first().isEmpty())
        assertTrue("dev_json_format" in repo.observeFavoriteIds().first())

        repo.recordToolUsed("text_word_count", "Word Counter", "5 words")
        repo.clearAllWorkspaceData()
        assertTrue(repo.observeHistory().first().isEmpty())
        assertTrue(repo.observeRecentToolIds().first().isEmpty())
        assertTrue(repo.observeRecentFiles().first().isEmpty())
        assertTrue(repo.observeFavoriteIds().first().isEmpty())
    }

    @Test
    fun distinctToolsTrackIndependentOpenCounts() = runTest {
        repo.recordToolUsed("dev_json_format", "JSON Formatter", "Formatted")
        repo.recordToolUsed("dev_json_format", "JSON Formatter", "Formatted again")
        repo.recordToolUsed("pdf_merge", "Merge PDF", "Merged 2 files")

        assertEquals(2, db.workspaceDao().getRecentTool("dev_json_format")?.openCount)
        assertEquals(1, db.workspaceDao().getRecentTool("pdf_merge")?.openCount)
        assertEquals(3, repo.observeHistory().first().size)
    }

    @Test
    fun studentRepositoryPersistsAndFiltersByKind() = runTest {
        val studentRepo = RoomStudentRepository(db.studentDao())
        val id1 = studentRepo.upsertItem(
            StudentItemRecord(kind = StudentItemKind.EXAM, title = "OS Midterm", payloadJson = "2027-02-15")
        )
        val id2 = studentRepo.upsertItem(
            StudentItemRecord(kind = StudentItemKind.ASSIGNMENT, title = "Lab 3", payloadJson = "2027-02-10")
        )
        assertTrue(id1 > 0 && id2 > 0)
        assertEquals(2, studentRepo.observeItems().first().size)
        assertEquals(1, studentRepo.observeItems(StudentItemKind.EXAM).first().size)

        studentRepo.deleteItem(id1)
        assertEquals(0, studentRepo.observeItems(StudentItemKind.EXAM).first().size)
        assertEquals(1, studentRepo.observeItems(StudentItemKind.ASSIGNMENT).first().size)
    }
}
