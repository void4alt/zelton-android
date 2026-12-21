package com.zelton.app

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.data.local.ZeltonDatabase
import com.zelton.data.repository.RoomWorkspaceRepository
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.ThemeMode
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.UserPreferences
import com.zelton.feature.home.HomeScreen
import com.zelton.feature.home.HomeViewModel
import com.zelton.feature.library.LibraryScreen
import com.zelton.feature.library.LibraryViewModel
import com.zelton.feature.settings.SettingsScreen
import com.zelton.feature.settings.SettingsViewModel
import com.zelton.tools.audio.AudioDescriptors
import com.zelton.tools.data.DataDescriptors
import com.zelton.tools.developer.DevDescriptors
import com.zelton.tools.documents.DocumentDescriptors
import com.zelton.tools.files.FileDescriptors
import com.zelton.tools.gps.GpsDescriptors
import com.zelton.tools.image.ImageDescriptors
import com.zelton.tools.pdf.PdfDescriptors
import com.zelton.tools.student.StudentDescriptors
import com.zelton.tools.text.TextDescriptors
import com.zelton.tools.utilities.UtilityDescriptors
import com.zelton.tools.video.VideoDescriptors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ZeltonScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakePreferencesRepository(
        initial: UserPreferences = UserPreferences(onboardingCompleted = true)
    ) : PreferencesRepository {
        val state = MutableStateFlow(initial)
        override val preferences = state
        override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
        override suspend fun setOfflineOnlyMode(enabled: Boolean) { state.value = state.value.copy(offlineOnlyMode = enabled) }
        override suspend fun setAutoCleanTempFiles(enabled: Boolean) { state.value = state.value.copy(autoCleanTempFiles = enabled) }
        override suspend fun setOnboardingCompleted(completed: Boolean) { state.value = state.value.copy(onboardingCompleted = completed) }
    }

    private val verticalLazyList =
        hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    private fun fullRegistry(): ToolRegistry {
        val all: List<ToolDefinition> =
            ImageDescriptors.all +
                PdfDescriptors.all +
                DocumentDescriptors.all +
                DevDescriptors.all +
                StudentDescriptors.all +
                TextDescriptors.all +
                DataDescriptors.all +
                AudioDescriptors.all +
                VideoDescriptors.all +
                GpsDescriptors.all +
                UtilityDescriptors.all +
                FileDescriptors.all
        return ToolRegistry(all.toSet(), emptyMap())
    }

    @Test
    fun homeScreenDisplaysCategoriesSearchesAndClearsEmptyState() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, ZeltonDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo = RoomWorkspaceRepository(db.workspaceDao())
            val prefs = FakePreferencesRepository()
            val saf = SafFileHelper(ctx)
            val vm = HomeViewModel(fullRegistry(), repo, prefs, saf)
            var openedCategory: ToolCategory? = null

            composeRule.setContent {
                ZeltonTheme(darkTheme = true) {
                    HomeScreen(
                        onOpenTool = { _, _ -> },
                        onOpenCategory = { openedCategory = it },
                        onOpenExplore = {},
                        viewModel = vm
                    )
                }
            }

            composeRule.onNodeWithText("ZELTON").assertIsDisplayed()
            composeRule.onNodeWithText("200 native utilities").assertIsDisplayed()

            composeRule.onNode(verticalLazyList).performScrollToNode(hasText("Browse categories"))
            composeRule.onNode(verticalLazyList).performScrollToNode(hasText("PDF") and hasText("18 tools"))
            composeRule.onNodeWithText("18 tools").assertIsDisplayed()
            composeRule.onNode(hasText("PDF") and hasText("18 tools")).performClick()
            assertEquals(ToolCategory.PDF, openedCategory)

            composeRule.onNode(verticalLazyList).performScrollToNode(hasText("Search 200 tools..."))
            composeRule.onNodeWithText("Search 200 tools...").performTextInput("Merge PDF")
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            composeRule.onNode(
                hasText("Merge PDF") and hasText("Combine multiple PDF files", substring = true)
            ).assertIsDisplayed()

            composeRule.onNode(hasSetTextAction()).performTextReplacement("zzzz_missing")
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("No matching tools").assertIsDisplayed()
            composeRule.onNodeWithText("Clear search").performClick()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            composeRule.onNode(verticalLazyList).performScrollToNode(hasText("Universal File Import"))
            composeRule.onNodeWithText("Universal File Import").assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun homeScreenShowsOfflineBannerFavoritesRecentsAndRoutesIncomingFile() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, ZeltonDatabase::class.java).allowMainThreadQueries().build()
        val tempJson = File.createTempFile("incoming_", ".json", ctx.cacheDir).apply {
            writeText("{\"hello\":true}")
        }
        try {
            val repo = RoomWorkspaceRepository(db.workspaceDao())
            runBlocking {
                repo.toggleFavorite(PdfDescriptors.merge.id)
                repo.recordToolUsed(TextDescriptors.wordCount.id, TextDescriptors.wordCount.name, "2 words")
            }
            val prefs = FakePreferencesRepository(
                UserPreferences(offlineOnlyMode = true, onboardingCompleted = true)
            )
            val saf = SafFileHelper(ctx)
            val vm = HomeViewModel(fullRegistry(), repo, prefs, saf)
            val uriString = "file://${tempJson.absolutePath}"
            var routedToolId: String? = null
            var routedUri: String? = null
            var consumed = false

            composeRule.setContent {
                ZeltonTheme(darkTheme = true) {
                    HomeScreen(
                        onOpenTool = { id, uri ->
                            routedToolId = id
                            routedUri = uri
                        },
                        onOpenCategory = {},
                        onOpenExplore = {},
                        incomingFileUri = uriString,
                        onConsumeIncomingFile = { consumed = true },
                        viewModel = vm
                    )
                }
            }

            composeRule.waitUntil(timeoutMillis = 5_000) {
                consumed
            }
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.mainClock.advanceTimeBy(500)
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Open with a matching tool:").assertIsDisplayed()
            composeRule.onNode(
                hasText("JSON Formatter") and hasAnyAncestor(isDialog())
            ).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()

            assertEquals(DevDescriptors.jsonFormat.id, routedToolId)
            assertEquals(uriString, routedUri)

            composeRule.onNodeWithText("Offline-only mode active · Zero network calls").assertIsDisplayed()
            composeRule.onNode(verticalLazyList).performScrollToNode(hasText("Favorites"))
            composeRule.onNodeWithText("Favorites").assertIsDisplayed()
            composeRule.onNode(verticalLazyList).performScrollToNode(hasText("Recently used"))
            composeRule.onNodeWithText("Recently used").assertIsDisplayed()
        } finally {
            tempJson.delete()
            db.close()
        }
    }

    @Test
    fun libraryScreenShowsAllTabsAndClearHistoryPreservesFavorites() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, ZeltonDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo = RoomWorkspaceRepository(db.workspaceDao())
            val vm = LibraryViewModel(fullRegistry(), repo)
            var openedTool: String? = null
            var openedUri: String? = null

            composeRule.setContent {
                ZeltonTheme(darkTheme = true) {
                    LibraryScreen(
                        onOpenTool = { id, uri ->
                            openedTool = id
                            openedUri = uri
                        },
                        viewModel = vm
                    )
                }
            }

            composeRule.onNodeWithText("No favorites yet").assertIsDisplayed()
            composeRule.onNodeWithText("Recently Used").performClick()
            composeRule.onNodeWithText("No recently used tools").assertIsDisplayed()
            composeRule.onNodeWithText("Recent Files").performClick()
            composeRule.onNodeWithText("No recent files").assertIsDisplayed()
            composeRule.onNodeWithText("History").performClick()
            composeRule.onNodeWithText("No processing history").assertIsDisplayed()

            runBlocking {
                repo.toggleFavorite(DevDescriptors.jsonFormat.id)
                repo.recordToolUsed(TextDescriptors.wordCount.id, TextDescriptors.wordCount.name, "42 words")
                repo.recordRecentFile(
                    RecentFileRecord(
                        uri = "file:///tmp/data.json",
                        displayName = "data.json",
                        mimeType = "application/json",
                        sizeBytes = 256L,
                        lastOpenedMillis = 1234L
                    )
                )
            }
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("42 words").assertIsDisplayed()
            composeRule.onNodeWithText("Recent Files").performClick()
            composeRule.onNodeWithText("data.json").assertIsDisplayed()
            composeRule.onNodeWithText("data.json").performClick()
            assertEquals("file:///tmp/data.json", openedUri)
            assertTrue(openedTool != null)

            composeRule.onNodeWithText("Recently Used").performClick()
            composeRule.onNodeWithText("Word & Character Counter").assertIsDisplayed()

            composeRule.onNodeWithText("Favorites").performClick()
            composeRule.onNodeWithText("JSON Formatter").assertIsDisplayed()

            composeRule.onNodeWithText("Clear history", substring = true).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Clear").performClick()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("JSON Formatter").assertIsDisplayed()
            composeRule.onNodeWithText("History").performClick()
            composeRule.onNodeWithText("No processing history").assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun settingsScreenUpdatesPreferencesClearsCacheAndResetsAllData() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, ZeltonDatabase::class.java).allowMainThreadQueries().build()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()
        val tempWorkFile = File(saf.workspaceTempDir(), "temp_payload.bin").apply {
            writeBytes(ByteArray(2048) { 1 })
        }
        try {
            val repo = RoomWorkspaceRepository(db.workspaceDao())
            runBlocking {
                repo.toggleFavorite(DevDescriptors.jsonFormat.id)
                repo.recordToolUsed(DevDescriptors.jsonFormat.id, DevDescriptors.jsonFormat.name, "Formatted 20 B")
            }
            val prefs = FakePreferencesRepository()
            val vm = SettingsViewModel(prefs, repo, saf, fullRegistry())

            composeRule.setContent {
                ZeltonTheme(darkTheme = true) {
                    SettingsScreen(appVersionName = "1.0.0", viewModel = vm)
                }
            }

            composeRule.onNodeWithText("Light").performClick()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            assertEquals(ThemeMode.LIGHT, prefs.state.value.themeMode)

            composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Offline-only mode"))
            val switches = composeRule.onAllNodes(isToggleable())
            switches[0].performClick()
            switches[1].performClick()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            assertTrue(prefs.state.value.offlineOnlyMode)
            assertFalse(prefs.state.value.autoCleanTempFiles)

            composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Storage management"))
            assertTrue(tempWorkFile.exists())
            composeRule.onNodeWithText("Clear cache").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) { saf.cacheUsageBytes() == 0L }
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            assertEquals(0L, saf.cacheUsageBytes())
            runBlocking {
                assertTrue(DevDescriptors.jsonFormat.id in repo.observeFavoriteIds().first())
            }

            File(saf.workspaceTempDir(), "temp_payload_2.bin").writeBytes(ByteArray(1024) { 2 })
            composeRule.onNodeWithText("Reset local data").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Reset").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                saf.cacheUsageBytes() == 0L && runBlocking { repo.observeFavoriteIds().first().isEmpty() }
            }
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            assertEquals(0L, saf.cacheUsageBytes())
            runBlocking {
                assertTrue(repo.observeFavoriteIds().first().isEmpty())
                assertTrue(repo.observeHistory().first().isEmpty())
            }

            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Local workspace data reset")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.mainClock.advanceTimeBy(5_000)
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Local workspace data reset")
                    .fetchSemanticsNodes().isEmpty()
            }

            composeRule.onNode(verticalLazyList).performScrollToNode(hasText("Open-source licenses"))
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Version 1.0.0 · 200 registered utilities").assertIsDisplayed()
            composeRule.onNodeWithText("Open-source licenses").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Open-Source Licenses").assertIsDisplayed()
            composeRule.onNodeWithText("Close").performClick()
            composeRule.waitForIdle()
        } finally {
            saf.clearAllCachedFiles()
            db.close()
        }
    }
}
