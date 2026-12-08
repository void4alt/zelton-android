package com.zelton.app

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.coroutines.DispatcherProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.HistoryRecord
import com.zelton.domain.model.RecentFileRecord
import com.zelton.domain.model.ThemeMode
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ZeltonTool
import com.zelton.domain.registry.ToolRegistry
import com.zelton.domain.repository.PreferencesRepository
import com.zelton.domain.repository.UserPreferences
import com.zelton.domain.repository.WorkspaceRepository
import com.zelton.feature.tool.ToolViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.File
import java.io.IOException
import java.io.OutputStream
import javax.inject.Provider

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ToolViewModelTest {

    private class FakePreferencesRepository(
        initial: UserPreferences = UserPreferences(onboardingCompleted = true)
    ) : PreferencesRepository {
        private val state = MutableStateFlow(initial)
        override val preferences = state
        override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
        override suspend fun setOfflineOnlyMode(enabled: Boolean) { state.value = state.value.copy(offlineOnlyMode = enabled) }
        override suspend fun setAutoCleanTempFiles(enabled: Boolean) { state.value = state.value.copy(autoCleanTempFiles = enabled) }
        override suspend fun setOnboardingCompleted(completed: Boolean) { state.value = state.value.copy(onboardingCompleted = completed) }
    }

    private class FakeWorkspaceRepository : WorkspaceRepository {
        private val favorites = MutableStateFlow<Set<String>>(emptySet())
        private val recentTools = MutableStateFlow<List<String>>(emptyList())
        private val history = MutableStateFlow<List<HistoryRecord>>(emptyList())
        private val recentFiles = MutableStateFlow<List<RecentFileRecord>>(emptyList())

        override fun observeFavoriteIds() = favorites
        override fun observeRecentToolIds() = recentTools
        override fun observeHistory() = history
        override fun observeRecentFiles() = recentFiles
        override suspend fun toggleFavorite(toolId: String) {
            favorites.value = if (toolId in favorites.value) favorites.value - toolId else favorites.value + toolId
        }
        override suspend fun recordToolUsed(toolId: String, toolName: String, summary: String) {
            recentTools.value = listOf(toolId) + recentTools.value.filterNot { it == toolId }
            history.value = listOf(
                HistoryRecord(toolId = toolId, toolName = toolName, summary = summary, timestampMillis = 1L)
            ) + history.value
        }
        override suspend fun recordRecentFile(file: RecentFileRecord) {
            recentFiles.value = listOf(file) + recentFiles.value.filterNot { it.uri == file.uri }
        }
        override suspend fun clearHistory() {
            recentTools.value = emptyList()
            history.value = emptyList()
            recentFiles.value = emptyList()
        }
        override suspend fun clearAllWorkspaceData() {
            clearHistory()
            favorites.value = emptySet()
        }
    }

    private lateinit var ctx: Context
    private lateinit var workspaceRepo: FakeWorkspaceRepository
    private lateinit var saf: SafFileHelper
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }
    private val tempInputFiles = mutableListOf<File>()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        ctx = ApplicationProvider.getApplicationContext()
        workspaceRepo = FakeWorkspaceRepository()
        saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()
    }

    @After
    fun teardown() {
        saf.clearAllCachedFiles()
        tempInputFiles.forEach { it.delete() }
        Dispatchers.resetMain()
    }

    @Test
    fun offlineOnlyModeBlocksLiveNetworkToolAndAllowsOfflineFallback() = runTest(testDispatcher) {
        var executedCount = 0
        val netDef = ToolDefinition(
            id = "test_net_tool",
            name = "Net Tool",
            shortDescription = "Optional live request",
            category = ToolCategory.UTILITIES,
            inputType = ToolInputType.TEXT,
            outputType = ToolOutputType.TEXT,
            requiresNetwork = true,
            options = listOf(ToolOption.ToggleOption("sendLive", "Live", false))
        )
        val netTool = object : ZeltonTool {
            override val definition = netDef
            override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
                executedCount++
                return ToolExecutionResult.TextOutput("ok")
            }
        }
        val prefs = FakePreferencesRepository(UserPreferences(offlineOnlyMode = true, onboardingCompleted = true))
        val vm = ToolViewModel(
            savedStateHandle = SavedStateHandle(mapOf("toolId" to netDef.id)),
            registry = ToolRegistry(setOf(netDef), mapOf(netDef.id to Provider { netTool })),
            workspaceRepository = workspaceRepo,
            preferencesRepository = prefs,
            safFileHelper = saf,
            dispatchers = dispatchers,
            appContext = ctx
        )
        advanceUntilIdle()

        vm.onOptionChanged("sendLive", "true")
        vm.runNow()
        advanceUntilIdle()

        val blocked = vm.uiState.value.result
        assertTrue(blocked is ToolExecutionResult.Error)
        assertTrue((blocked as ToolExecutionResult.Error).message.contains("Offline-only mode"))
        assertEquals(0, executedCount)

        vm.onOptionChanged("sendLive", "false")
        vm.runNow()
        advanceUntilIdle()
        assertEquals(ToolExecutionResult.TextOutput("ok"), vm.uiState.value.result)
        assertEquals(1, executedCount)
    }

    @Test
    fun autoCleanTempFilesCleansWorkDirWhilePreservingExportsAndHonorsDisableToggle() = runTest(testDispatcher) {
        val workDef = ToolDefinition(
            id = "test_work_tool",
            name = "Work Tool",
            shortDescription = "Writes temp and export",
            category = ToolCategory.FILES,
            inputType = ToolInputType.NONE,
            outputType = ToolOutputType.TEXT
        )
        lateinit var createdTemp: File
        lateinit var createdExport: File
        val workTool = object : ZeltonTool {
            override val definition = workDef
            override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
                createdTemp = saf.createTempFile("work_", "tmp").apply { writeText("temp") }
                createdExport = saf.createOutputFile("out.txt").apply { writeText("keep") }
                return ToolExecutionResult.TextOutput("done")
            }
        }
        val prefs = FakePreferencesRepository(UserPreferences(autoCleanTempFiles = true, onboardingCompleted = true))
        val vm = ToolViewModel(
            savedStateHandle = SavedStateHandle(mapOf("toolId" to workDef.id)),
            registry = ToolRegistry(setOf(workDef), mapOf(workDef.id to Provider { workTool })),
            workspaceRepository = workspaceRepo,
            preferencesRepository = prefs,
            safFileHelper = saf,
            dispatchers = dispatchers,
            appContext = ctx
        )
        advanceUntilIdle()

        vm.runNow()
        advanceUntilIdle()
        assertFalse(createdTemp.exists())
        assertTrue(createdExport.exists())

        prefs.setAutoCleanTempFiles(false)
        advanceUntilIdle()
        vm.runNow()
        advanceUntilIdle()
        assertTrue(createdTemp.exists())
        assertTrue(createdExport.exists())
    }

    @Test
    fun cancellingRunningToolStillCleansWorkTempFilesViaNonCancellable() = runTest(testDispatcher) {
        val slowDef = ToolDefinition(
            id = "test_slow_tool",
            name = "Slow Tool",
            shortDescription = "Suspends after creating temp",
            category = ToolCategory.FILES,
            inputType = ToolInputType.NONE,
            outputType = ToolOutputType.TEXT
        )
        val started = CompletableDeferred<Unit>()
        val neverCompletes = CompletableDeferred<Unit>()
        lateinit var createdTemp: File
        val slowTool = object : ZeltonTool {
            override val definition = slowDef
            override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
                createdTemp = saf.createTempFile("cancel_", "bin").apply { writeBytes(byteArrayOf(7, 8, 9)) }
                started.complete(Unit)
                neverCompletes.await()
                return ToolExecutionResult.TextOutput("unreachable")
            }
        }
        val prefs = FakePreferencesRepository(UserPreferences(autoCleanTempFiles = true, onboardingCompleted = true))
        val vm = ToolViewModel(
            savedStateHandle = SavedStateHandle(mapOf("toolId" to slowDef.id)),
            registry = ToolRegistry(setOf(slowDef), mapOf(slowDef.id to Provider { slowTool })),
            workspaceRepository = workspaceRepo,
            preferencesRepository = prefs,
            safFileHelper = saf,
            dispatchers = dispatchers,
            appContext = ctx
        )
        advanceUntilIdle()

        vm.runNow()
        runCurrent()
        started.await()
        assertTrue(createdTemp.exists())

        vm.reset()
        advanceUntilIdle()
        assertFalse(createdTemp.exists())
    }

    @Test
    fun moveAndRemoveInputFilesAndExportErrorsUpdateStateCleanly() = runTest(testDispatcher) {
        val def = ToolDefinition(
            id = "test_files_tool",
            name = "Files Tool",
            shortDescription = "Manages input list",
            category = ToolCategory.FILES,
            inputType = ToolInputType.FILE,
            outputType = ToolOutputType.TEXT
        )
        val vm = ToolViewModel(
            savedStateHandle = SavedStateHandle(mapOf("toolId" to def.id)),
            registry = ToolRegistry(setOf(def), emptyMap()),
            workspaceRepository = workspaceRepo,
            preferencesRepository = FakePreferencesRepository(),
            safFileHelper = saf,
            dispatchers = dispatchers,
            appContext = ctx
        )
        advanceUntilIdle()

        val f1 = File.createTempFile("in1_", ".txt", ctx.cacheDir).apply { writeText("1") }.also { tempInputFiles.add(it) }
        val f2 = File.createTempFile("in2_", ".txt", ctx.cacheDir).apply { writeText("2") }.also { tempInputFiles.add(it) }
        val f3 = File.createTempFile("in3_", ".txt", ctx.cacheDir).apply { writeText("3") }.also { tempInputFiles.add(it) }

        vm.addInputUris(
            listOf(
                "file://${f1.absolutePath}",
                "file://${f2.absolutePath}",
                "file://${f3.absolutePath}"
            )
        )
        repeat(100) {
            advanceUntilIdle()
            if (vm.uiState.value.selectedFiles.size == 3) return@repeat
            Thread.sleep(10)
        }
        assertEquals(listOf(f1.name, f2.name, f3.name), vm.uiState.value.selectedFiles.map { it.displayName })

        vm.moveInputFile(0, 2)
        assertEquals(listOf(f2.name, f3.name, f1.name), vm.uiState.value.selectedFiles.map { it.displayName })

        vm.moveInputFile(-1, 1)
        vm.moveInputFile(0, 99)
        assertEquals(listOf(f2.name, f3.name, f1.name), vm.uiState.value.selectedFiles.map { it.displayName })

        vm.removeInputFile(1)
        assertEquals(listOf(f2.name, f1.name), vm.uiState.value.selectedFiles.map { it.displayName })

        vm.removeInputFile(99)
        assertEquals(listOf(f2.name, f1.name), vm.uiState.value.selectedFiles.map { it.displayName })

        val failingUri = Uri.parse("content://com.zelton.test/failing_export.txt")
        Shadows.shadowOf(ctx.contentResolver).registerOutputStream(
            failingUri,
            object : OutputStream() {
                override fun write(b: Int) {
                    throw IOException("Simulated write failure")
                }
            }
        )
        vm.exportTextToUri("data", failingUri.toString())
        repeat(50) {
            advanceUntilIdle()
            if (vm.uiState.value.statusMessage != null) return@repeat
            Thread.sleep(10)
        }
        val textErrMsg = vm.uiState.value.statusMessage
        assertNotNull(textErrMsg)
        assertTrue(textErrMsg!!.startsWith("Export failed:"))

        vm.exportFileToUri(
            GeneratedFile(
                filePath = File(ctx.cacheDir, "does_not_exist.bin").absolutePath,
                displayName = "does_not_exist.bin",
                mimeType = "application/octet-stream",
                sizeBytes = 10L
            ),
            "content://com.zelton.nonexistent/out.bin"
        )
        advanceUntilIdle()
        val fileErrMsg = vm.uiState.value.statusMessage
        assertNotNull(fileErrMsg)
        assertTrue(fileErrMsg!!.contains("Save failed:"))
        assertTrue(fileErrMsg.contains("no longer available"))
    }

    @Test
    fun runNowAwaitsCancelledJobCleanupBeforeStartingSecondJob() = runTest(testDispatcher) {
        val def = ToolDefinition(
            id = "test_race_tool",
            name = "Race Tool",
            shortDescription = "Checks cancel-and-cleanup serialization",
            category = ToolCategory.FILES,
            inputType = ToolInputType.NONE,
            outputType = ToolOutputType.TEXT
        )
        var invocation = 0
        val job1Started = CompletableDeferred<Unit>()
        val job1Gate = CompletableDeferred<Unit>()
        val job2Started = CompletableDeferred<Unit>()
        val job2Gate = CompletableDeferred<Unit>()
        lateinit var oldTemp: File
        lateinit var newTemp: File
        var oldTempExistedWhenJob2Started = true
        var newTempExistedAtEndOfJob2 = false

        val raceTool = object : ZeltonTool {
            override val definition = def
            override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
                val runIndex = ++invocation
                if (runIndex == 1) {
                    oldTemp = saf.createTempFile("old_job_", "tmp").apply { writeText("old") }
                    job1Started.complete(Unit)
                    job1Gate.await()
                    return ToolExecutionResult.TextOutput("job1")
                }
                oldTempExistedWhenJob2Started = oldTemp.exists()
                newTemp = saf.createTempFile("new_job_", "tmp").apply { writeText("new") }
                job2Started.complete(Unit)
                job2Gate.await()
                newTempExistedAtEndOfJob2 = newTemp.exists()
                return ToolExecutionResult.TextOutput("job2")
            }
        }

        val prefs = FakePreferencesRepository(UserPreferences(autoCleanTempFiles = true, onboardingCompleted = true))
        val vm = ToolViewModel(
            savedStateHandle = SavedStateHandle(mapOf("toolId" to def.id)),
            registry = ToolRegistry(setOf(def), mapOf(def.id to Provider { raceTool })),
            workspaceRepository = workspaceRepo,
            preferencesRepository = prefs,
            safFileHelper = saf,
            dispatchers = dispatchers,
            appContext = ctx
        )
        advanceUntilIdle()

        vm.runNow()
        runCurrent()
        job1Started.await()
        assertTrue(oldTemp.exists())

        vm.runNow()
        runCurrent()
        job2Started.await()

        assertFalse("First job's finally must clean oldTemp before second job executes", oldTempExistedWhenJob2Started)
        assertTrue("Second job's newTemp must remain intact during execution", newTemp.exists())

        prefs.setAutoCleanTempFiles(false)
        job2Gate.complete(Unit)
        advanceUntilIdle()

        assertTrue("Second job's newTemp must stay intact until end of job 2", newTempExistedAtEndOfJob2)
        assertTrue(newTemp.exists())
        assertEquals(ToolExecutionResult.TextOutput("job2"), vm.uiState.value.result)
        assertFalse(vm.uiState.value.isRunning)
    }

    @Test
    fun cancellingViaResetAndLivePreviewResetsIsRunningImmediately() = runTest(testDispatcher) {
        val def = ToolDefinition(
            id = "test_live_cancel_tool",
            name = "Live Cancel Tool",
            shortDescription = "Checks isRunning reset on cancel",
            category = ToolCategory.TEXT,
            inputType = ToolInputType.TEXT,
            outputType = ToolOutputType.TEXT,
            supportsLivePreview = true,
            options = listOf(ToolOption.ToggleOption("mode", "Mode", false))
        )
        var runCount = 0
        val run1Started = CompletableDeferred<Unit>()
        val run1Gate = CompletableDeferred<Unit>()
        val run2Started = CompletableDeferred<Unit>()
        val run2Gate = CompletableDeferred<Unit>()
        lateinit var run1Temp: File
        lateinit var run2Temp: File

        val tool = object : ZeltonTool {
            override val definition = def
            override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
                return when (++runCount) {
                    1 -> {
                        run1Temp = saf.createTempFile("reset_cancel_", "tmp").apply { writeText("1") }
                        run1Started.complete(Unit)
                        run1Gate.await()
                        ToolExecutionResult.TextOutput("run1")
                    }
                    2 -> {
                        run2Temp = saf.createTempFile("live_cancel_", "tmp").apply { writeText("2") }
                        run2Started.complete(Unit)
                        run2Gate.await()
                        ToolExecutionResult.TextOutput("run2")
                    }
                    else -> ToolExecutionResult.TextOutput("run3:${request.options["mode"]}")
                }
            }
        }

        val prefs = FakePreferencesRepository(UserPreferences(autoCleanTempFiles = true, onboardingCompleted = true))
        val vm = ToolViewModel(
            savedStateHandle = SavedStateHandle(mapOf("toolId" to def.id)),
            registry = ToolRegistry(setOf(def), mapOf(def.id to Provider { tool })),
            workspaceRepository = workspaceRepo,
            preferencesRepository = prefs,
            safFileHelper = saf,
            dispatchers = dispatchers,
            appContext = ctx
        )
        advanceUntilIdle()

        // Part A: reset() cancels active runNow() and clears isRunning + temp files
        vm.runNow()
        runCurrent()
        run1Started.await()
        assertTrue(vm.uiState.value.isRunning)
        assertTrue(run1Temp.exists())

        vm.reset()
        assertFalse(vm.uiState.value.isRunning)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRunning)
        assertFalse(run1Temp.exists())

        // Part B: onOptionChanged cancels active live-preview and resets isRunning during 250ms debounce
        vm.onOptionChanged("mode", "true")
        advanceTimeBy(250)
        runCurrent()
        run2Started.await()
        assertTrue(vm.uiState.value.isRunning)
        assertTrue(run2Temp.exists())

        vm.onOptionChanged("mode", "false")
        runCurrent()
        assertFalse("isRunning must reset immediately on cancellation before 250ms debounce elapses", vm.uiState.value.isRunning)
        assertFalse("Cancelled live-preview temp file must be cleaned up", run2Temp.exists())

        advanceTimeBy(250)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isRunning)
        assertEquals(ToolExecutionResult.TextOutput("run3:false"), vm.uiState.value.result)
    }
}
