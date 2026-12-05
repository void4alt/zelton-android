package com.zelton.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.robolectric.shadows.ShadowLooper
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.coroutines.DispatcherProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.data.local.ZeltonDatabase
import com.zelton.data.repository.RoomWorkspaceRepository
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.domain.model.ThemeMode
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ZeltonTool
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.UserPreferences
import com.zelton.feature.explore.ExploreScreen
import com.zelton.feature.explore.ExploreViewModel
import com.zelton.feature.tool.CalculatorPanel
import com.zelton.feature.tool.StopwatchTimerPanel
import com.zelton.feature.tool.ToolScreen
import com.zelton.feature.tool.ToolViewModel
import com.zelton.feature.tool.evaluateMathExpression
import com.zelton.tools.audio.AudioDescriptors
import com.zelton.tools.data.DataDescriptors
import com.zelton.tools.developer.DevDescriptors
import com.zelton.tools.developer.JsonFormatterTool
import com.zelton.tools.files.FileDescriptors
import com.zelton.tools.image.ImageDescriptors
import com.zelton.tools.pdf.PdfDescriptors
import com.zelton.tools.text.TextDescriptors
import com.zelton.tools.text.WordCountTool
import com.zelton.tools.utilities.UtilityDescriptors
import com.zelton.tools.video.VideoDescriptors
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.inject.Provider

@RunWith(RobolectricTestRunner::class)
class ZeltonAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakePreferencesRepository : PreferencesRepository {
        private val state = MutableStateFlow(UserPreferences(onboardingCompleted = true))
        override val preferences = state
        override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
        override suspend fun setOfflineOnlyMode(enabled: Boolean) { state.value = state.value.copy(offlineOnlyMode = enabled) }
        override suspend fun setAutoCleanTempFiles(enabled: Boolean) { state.value = state.value.copy(autoCleanTempFiles = enabled) }
        override suspend fun setOnboardingCompleted(completed: Boolean) { state.value = state.value.copy(onboardingCompleted = completed) }
    }

    private val testDispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = Dispatchers.Main
        override val io: CoroutineDispatcher = Dispatchers.Main
        override val default: CoroutineDispatcher = Dispatchers.Main
    }

    @Test
    fun allCategoriesHaveRegisteredDescriptors() {
        val allDescriptors: List<ToolDefinition> =
            ImageDescriptors.all +
                PdfDescriptors.all +
                DevDescriptors.all +
                TextDescriptors.all +
                DataDescriptors.all +
                AudioDescriptors.all +
                VideoDescriptors.all +
                UtilityDescriptors.all +
                FileDescriptors.all

        assertEquals(104, allDescriptors.size)
        assertEquals(104, allDescriptors.map { it.id }.toSet().size)

        val registry = ToolRegistry(allDescriptors.toSet(), emptyMap())
        val counts = registry.countByCategory()
        ToolCategory.entries.forEach { cat ->
            assertTrue("Category $cat must have tools", (counts[cat] ?: 0) > 0)
        }
    }

    @Test
    fun zeltonThemeAndOnboardingRenderAndAdvance() {
        var completed = false
        composeRule.setContent {
            ZeltonTheme(darkTheme = true) {
                com.zelton.navigation.ZeltonNavHost(
                    showOnboarding = true,
                    onCompleteOnboarding = { completed = true },
                    appVersionName = "1.0.0"
                )
            }
        }
        composeRule.onNodeWithText("Local-First Utilities").assertIsDisplayed()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Universal File Import").assertIsDisplayed()
        composeRule.onNodeWithText("Skip").performClick()
        assertTrue(completed)
    }

    @Test
    fun exploreScreenFiltersToolsAndNavigates() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, ZeltonDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo = RoomWorkspaceRepository(db.workspaceDao())
            val registry = ToolRegistry(
                descriptors = setOf(DevDescriptors.jsonFormat, TextDescriptors.wordCount),
                providers = emptyMap()
            )
            val vm = ExploreViewModel(registry, repo)
            var openedTool: String? = null
            composeRule.setContent {
                ZeltonTheme(darkTheme = true) {
                    ExploreScreen(onOpenTool = { openedTool = it }, viewModel = vm)
                }
            }
            composeRule.onNodeWithText("JSON Formatter").assertIsDisplayed()
            composeRule.onNodeWithText("Word & Character Counter").assertIsDisplayed()
            composeRule.onNodeWithText("Filter catalogue by name, tag, format…").performTextInput("JSON")
            composeRule.waitForIdle()
            composeRule.onNodeWithText("JSON Formatter").assertIsDisplayed()
            composeRule.onNodeWithText("JSON Formatter").performClick()
            assertEquals("dev_json_format", openedTool)
        } finally {
            db.close()
        }
    }

    @Test
    fun toolScreenExecutesSampleAndShowsErrorLineColumn() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, ZeltonDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo = RoomWorkspaceRepository(db.workspaceDao())
            val prefs = FakePreferencesRepository()
            val saf = SafFileHelper(ctx)
            val registry = ToolRegistry(
                descriptors = setOf(DevDescriptors.jsonFormat, TextDescriptors.wordCount),
                providers = mapOf(
                    DevDescriptors.jsonFormat.id to Provider<ZeltonTool> { JsonFormatterTool() },
                    TextDescriptors.wordCount.id to Provider<ZeltonTool> { WordCountTool() }
                )
            )
            val vm = ToolViewModel(
                savedStateHandle = SavedStateHandle(mapOf("toolId" to DevDescriptors.jsonFormat.id)),
                registry = registry,
                workspaceRepository = repo,
                preferencesRepository = prefs,
                safFileHelper = saf,
                dispatchers = testDispatchers,
                appContext = ctx
            )
            composeRule.setContent {
                ZeltonTheme(darkTheme = true) {
                    ToolScreen(onBack = {}, viewModel = vm)
                }
            }
            composeRule.onNodeWithText("Sample").performClick()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Output"))
            composeRule.onNodeWithText("Output").assertIsDisplayed()

            composeRule.onNodeWithContentDescription("Reset").performClick()
            composeRule.onNodeWithText("Enter or paste input…").performTextInput("{\"bad\": }")
            composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Format JSON"))
            composeRule.onNodeWithText("Format JSON").performClick()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeRule.waitForIdle()
            composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Go to error"))
            composeRule.onNodeWithText("Go to error").assertIsDisplayed()
        } finally {
            db.close()
        }
    }

    @Test
    fun calculatorAndStopwatchPanelsAndMathEvaluatorWork() {
        assertEquals("14", evaluateMathExpression("2 + 3 * 4"))
        assertEquals("4", evaluateMathExpression("sqrt(16)"))
        assertEquals("1", evaluateMathExpression("sin(90)"))

        composeRule.setContent {
            ZeltonTheme(darkTheme = true) {
                CalculatorPanel()
            }
        }
        composeRule.onNodeWithText("7").performClick()
        composeRule.onNodeWithText("*").performClick()
        composeRule.onNodeWithText("6").performClick()
        composeRule.onNodeWithText("= 42").assertIsDisplayed()
    }

    @Test
    fun stopwatchTimerPanelSwitchesTabs() {
        composeRule.setContent {
            ZeltonTheme(darkTheme = true) {
                StopwatchTimerPanel()
            }
        }
        composeRule.onNodeWithText("00:00.0").assertIsDisplayed()
        composeRule.onNodeWithText("Timer").performClick()
        composeRule.onNodeWithText("05:00.0").assertIsDisplayed()
    }

    @Test
    fun safFileHelperFormatsBytesCorrectly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        assertTrue(saf.cacheUsageBytes() >= 0L)
        assertEquals("512 B", SafFileHelper.formatBytes(512))
        assertEquals("1.0 KB", SafFileHelper.formatBytes(1024))
    }
}
