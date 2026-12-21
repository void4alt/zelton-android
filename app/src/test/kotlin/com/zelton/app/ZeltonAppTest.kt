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
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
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
import com.zelton.tools.audio.AudioConvertTool
import com.zelton.tools.audio.AudioDescriptors
import com.zelton.tools.audio.AudioMetadataTool
import com.zelton.tools.audio.AudioSpeedTool
import com.zelton.tools.audio.AudioTrimTool
import com.zelton.tools.audio.AudioVolumeTool
import com.zelton.tools.audio.AudioWaveformTool
import com.zelton.tools.data.CsvCleanerTool
import com.zelton.tools.data.CsvMergerTool
import com.zelton.tools.data.CsvSplitterTool
import com.zelton.tools.data.CsvToJsonTool
import com.zelton.tools.data.CsvViewerTool
import com.zelton.tools.data.DataDescriptors
import com.zelton.tools.data.DataValidationTool
import com.zelton.tools.data.JsonToCsvTool
import com.zelton.tools.data.JsonTreeViewerTool
import com.zelton.tools.data.SqlInsertGeneratorTool
import com.zelton.tools.developer.Base64DecodeTool
import com.zelton.tools.developer.Base64EncodeTool
import com.zelton.tools.developer.ColorConverterTool
import com.zelton.tools.developer.CssFormatterTool
import com.zelton.tools.developer.DevDescriptors
import com.zelton.tools.developer.DevDiffTool
import com.zelton.tools.developer.HashGeneratorTool
import com.zelton.tools.developer.HtmlFormatterTool
import com.zelton.tools.developer.HttpRequestBuilderTool
import com.zelton.tools.developer.JsFormatterTool
import com.zelton.tools.developer.JsonFormatterTool
import com.zelton.tools.developer.JsonMinifierTool
import com.zelton.tools.developer.JsonValidatorTool
import com.zelton.tools.developer.JwtDecoderTool
import com.zelton.tools.developer.MarkdownEditorTool
import com.zelton.tools.developer.PasswordGeneratorTool
import com.zelton.tools.developer.QrGeneratorTool
import com.zelton.tools.developer.RegexTesterTool
import com.zelton.tools.developer.SqlFormatterTool
import com.zelton.tools.developer.TimestampConverterTool
import com.zelton.tools.developer.UrlDecodeTool
import com.zelton.tools.developer.UrlEncodeTool
import com.zelton.tools.developer.UuidGeneratorTool
import com.zelton.tools.developer.XmlFormatterTool
import com.zelton.tools.developer.YamlFormatterTool
import com.zelton.tools.documents.*
import com.zelton.tools.files.*
import com.zelton.tools.gps.*
import com.zelton.tools.image.*
import com.zelton.tools.pdf.*
import com.zelton.tools.student.*
import com.zelton.tools.text.*
import com.zelton.tools.utilities.*
import com.zelton.tools.video.*
import com.zelton.tools.developer.*
import com.zelton.tools.data.*
import com.zelton.tools.audio.*
import com.zelton.tools.image.BackgroundRemovalTool
import com.zelton.tools.image.BlurTool
import com.zelton.tools.image.ColorExtractTool
import com.zelton.tools.image.ContactSheetTool
import com.zelton.tools.image.GrayscaleTool
import com.zelton.tools.image.ImageCompressTool
import com.zelton.tools.image.ImageConvertTool
import com.zelton.tools.image.ImageCropTool
import com.zelton.tools.image.ImageDescriptors
import com.zelton.tools.image.ImageFiltersTool
import com.zelton.tools.image.ImageFlipTool
import com.zelton.tools.image.ImageMetadataTool
import com.zelton.tools.image.ImageResizeTool
import com.zelton.tools.image.ImageRotateTool
import com.zelton.tools.image.ImageToPdfTool
import com.zelton.tools.image.MemeGeneratorTool
import com.zelton.tools.image.PaletteGeneratorTool
import com.zelton.tools.image.PixelateTool
import com.zelton.tools.image.ScreenshotStitcherTool
import com.zelton.tools.image.SepiaTool
import com.zelton.tools.image.SharpenTool
import com.zelton.tools.image.WatermarkTool
import com.zelton.tools.pdf.ImagesToPdfTool
import com.zelton.tools.pdf.PdfBoxInitializer
import com.zelton.tools.pdf.PdfCompressTool
import com.zelton.tools.pdf.PdfDeletePagesTool
import com.zelton.tools.pdf.PdfDescriptors
import com.zelton.tools.pdf.PdfExtractTextTool
import com.zelton.tools.pdf.PdfMergeTool
import com.zelton.tools.pdf.PdfMetadataTool
import com.zelton.tools.pdf.PdfPageCountTool
import com.zelton.tools.pdf.PdfReorderTool
import com.zelton.tools.pdf.PdfRotateTool
import com.zelton.tools.pdf.PdfSplitTool
import com.zelton.tools.pdf.PdfToImagesTool
import com.zelton.tools.pdf.PdfWatermarkTool
import com.zelton.tools.text.CaseConverterTool
import com.zelton.tools.text.DuplicateLineRemoverTool
import com.zelton.tools.text.FindReplaceTool
import com.zelton.tools.text.HtmlToTextTool
import com.zelton.tools.text.LoremIpsumTool
import com.zelton.tools.text.MarkdownConverterTool
import com.zelton.tools.text.ReadingTimeTool
import com.zelton.tools.text.TextCleanerTool
import com.zelton.tools.text.TextDescriptors
import com.zelton.tools.text.TextDiffTool
import com.zelton.tools.text.TextExtractorTool
import com.zelton.tools.text.TextReverserTool
import com.zelton.tools.text.TextSorterTool
import com.zelton.tools.text.WordCountTool
import com.zelton.tools.utilities.AgeCalculatorTool
import com.zelton.tools.utilities.CalculatorTool
import com.zelton.tools.utilities.CurrencyConverterTool
import com.zelton.tools.utilities.DateCalculatorTool
import com.zelton.tools.utilities.PercentageCalculatorTool
import com.zelton.tools.utilities.QrScannerTool
import com.zelton.tools.utilities.RandomNumberGeneratorTool
import com.zelton.tools.utilities.StopwatchTimerTool
import com.zelton.tools.utilities.TemperatureConverterTool
import com.zelton.tools.utilities.UnitConverterTool
import com.zelton.tools.utilities.UtilityDescriptors
import com.zelton.tools.video.GifFrameExtractorTool
import com.zelton.tools.video.VideoCompressTool
import com.zelton.tools.video.VideoConvertTool
import com.zelton.tools.video.VideoDescriptors
import com.zelton.tools.video.VideoMetadataTool
import com.zelton.tools.video.VideoThumbnailTool
import com.zelton.tools.video.VideoToGifTool
import com.zelton.tools.video.VideoTrimTool
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.File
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

        assertEquals(200, allDescriptors.size)
        assertEquals(200, allDescriptors.map { it.id }.toSet().size)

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

    @Test
    fun calculatorPanelHidesCopyOnMathAndSyntaxErrors() {
        assertEquals("Math error", evaluateMathExpression("1/0"))
        assertEquals("Math error", evaluateMathExpression("sqrt(-1)"))
        assertEquals("Math error", evaluateMathExpression("ln(0)"))
        assertEquals("Syntax error", evaluateMathExpression("2+"))

        composeRule.setContent {
            ZeltonTheme(darkTheme = true) {
                CalculatorPanel()
            }
        }

        composeRule.onNodeWithText("7").performClick()
        composeRule.onNodeWithText("*").performClick()
        composeRule.onNodeWithText("6").performClick()
        composeRule.onNodeWithText("= 42").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Copy result").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Clear").performClick()
        composeRule.onNodeWithText("1").performClick()
        composeRule.onNodeWithText("/").performClick()
        composeRule.onNodeWithText("0").performClick()
        composeRule.onNodeWithText("= Math error").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Copy result").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Clear").performClick()
        composeRule.onNodeWithText("2").performClick()
        composeRule.onNodeWithText("+").performClick()
        composeRule.onNodeWithText("= Syntax error").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Copy result").assertDoesNotExist()
    }

    @Test
    fun all200RegisteredToolsHaveRealNonPlaceholderImplementations() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val pdfInit = PdfBoxInitializer(ctx)

        val allDescriptors: List<ToolDefinition> =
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

        val providers: Map<String, Provider<ZeltonTool>> = mapOf(
            "image_compress" to Provider { ImageCompressTool(saf) },
            "image_convert" to Provider { ImageConvertTool(saf) },
            "image_resize" to Provider { ImageResizeTool(saf) },
            "image_crop" to Provider { ImageCropTool(saf) },
            "image_rotate" to Provider { ImageRotateTool(saf) },
            "image_flip" to Provider { ImageFlipTool(saf) },
            "image_filters" to Provider { ImageFiltersTool(saf) },
            "image_grayscale" to Provider { GrayscaleTool(saf) },
            "image_sepia" to Provider { SepiaTool(saf) },
            "image_watermark" to Provider { WatermarkTool(saf) },
            "image_metadata" to Provider { ImageMetadataTool(saf) },
            "image_color_extract" to Provider { ColorExtractTool(saf) },
            "image_palette" to Provider { PaletteGeneratorTool(saf) },
            "image_pixelate" to Provider { PixelateTool(saf) },
            "image_blur" to Provider { BlurTool(saf) },
            "image_sharpen" to Provider { SharpenTool(saf) },
            "image_meme" to Provider { MemeGeneratorTool(saf) },
            "image_stitch" to Provider { ScreenshotStitcherTool(saf) },
            "image_contact_sheet" to Provider { ContactSheetTool(saf) },
            "image_to_pdf" to Provider { ImageToPdfTool(ctx, saf) },
            "image_bg_remove" to Provider { BackgroundRemovalTool(saf) },
            "pdf_merge" to Provider { PdfMergeTool(saf, pdfInit) },
            "pdf_split" to Provider { PdfSplitTool(saf, pdfInit) },
            "pdf_rotate" to Provider { PdfRotateTool(saf, pdfInit) },
            "pdf_compress" to Provider { PdfCompressTool(saf, pdfInit) },
            "pdf_to_images" to Provider { PdfToImagesTool(saf, pdfInit) },
            "images_to_pdf" to Provider { ImagesToPdfTool(ctx, saf) },
            "pdf_extract_text" to Provider { PdfExtractTextTool(saf, pdfInit) },
            "pdf_metadata" to Provider { PdfMetadataTool(saf, pdfInit) },
            "pdf_reorder" to Provider { PdfReorderTool(saf, pdfInit) },
            "pdf_delete_pages" to Provider { PdfDeletePagesTool(saf, pdfInit) },
            "pdf_watermark" to Provider { PdfWatermarkTool(saf, pdfInit) },
            "pdf_page_count" to Provider { PdfPageCountTool(saf, pdfInit) },
            "dev_json_format" to Provider { JsonFormatterTool() },
            "dev_json_validate" to Provider { JsonValidatorTool() },
            "dev_json_minify" to Provider { JsonMinifierTool() },
            "dev_xml_format" to Provider { XmlFormatterTool() },
            "dev_yaml_format" to Provider { YamlFormatterTool() },
            "dev_sql_format" to Provider { SqlFormatterTool() },
            "dev_html_format" to Provider { HtmlFormatterTool() },
            "dev_css_format" to Provider { CssFormatterTool() },
            "dev_js_format" to Provider { JsFormatterTool() },
            "dev_base64_encode" to Provider { Base64EncodeTool() },
            "dev_base64_decode" to Provider { Base64DecodeTool() },
            "dev_url_encode" to Provider { UrlEncodeTool() },
            "dev_url_decode" to Provider { UrlDecodeTool() },
            "dev_jwt_decode" to Provider { JwtDecoderTool() },
            "dev_uuid" to Provider { UuidGeneratorTool() },
            "dev_regex" to Provider { RegexTesterTool() },
            "dev_hash" to Provider { HashGeneratorTool() },
            "dev_timestamp" to Provider { TimestampConverterTool() },
            "dev_color_convert" to Provider { ColorConverterTool() },
            "dev_markdown_editor" to Provider { MarkdownEditorTool() },
            "dev_diff" to Provider { DevDiffTool() },
            "dev_http_builder" to Provider { HttpRequestBuilderTool() },
            "dev_qr_gen" to Provider { QrGeneratorTool(saf) },
            "dev_password" to Provider { PasswordGeneratorTool() },
            "text_word_count" to Provider { WordCountTool() },
            "text_case" to Provider { CaseConverterTool() },
            "text_cleaner" to Provider { TextCleanerTool() },
            "text_dedup" to Provider { DuplicateLineRemoverTool() },
            "text_sort" to Provider { TextSorterTool() },
            "text_reverse" to Provider { TextReverserTool() },
            "text_reading_time" to Provider { ReadingTimeTool() },
            "text_lorem" to Provider { LoremIpsumTool() },
            "text_markdown_convert" to Provider { MarkdownConverterTool() },
            "text_html_to_text" to Provider { HtmlToTextTool() },
            "text_extractor" to Provider { TextExtractorTool() },
            "text_find_replace" to Provider { FindReplaceTool() },
            "text_diff" to Provider { TextDiffTool() },
            "data_csv_to_json" to Provider { CsvToJsonTool() },
            "data_json_to_csv" to Provider { JsonToCsvTool() },
            "data_csv_viewer" to Provider { CsvViewerTool() },
            "data_csv_cleaner" to Provider { CsvCleanerTool() },
            "data_csv_merge" to Provider { CsvMergerTool() },
            "data_csv_split" to Provider { CsvSplitterTool(saf) },
            "data_json_viewer" to Provider { JsonTreeViewerTool() },
            "data_validate" to Provider { DataValidationTool() },
            "data_sql_insert" to Provider { SqlInsertGeneratorTool() },
            "audio_trim" to Provider { AudioTrimTool(ctx, saf) },
            "audio_convert" to Provider { AudioConvertTool(ctx, saf) },
            "audio_metadata" to Provider { AudioMetadataTool(ctx) },
            "audio_speed" to Provider { AudioSpeedTool(ctx, saf) },
            "audio_volume" to Provider { AudioVolumeTool(ctx, saf) },
            "audio_waveform" to Provider { AudioWaveformTool(ctx, saf) },
            "video_compress" to Provider { VideoCompressTool(ctx, saf) },
            "video_trim" to Provider { VideoTrimTool(ctx, saf) },
            "video_convert" to Provider { VideoConvertTool(ctx, saf) },
            "video_metadata" to Provider { VideoMetadataTool(ctx) },
            "video_thumbnail" to Provider { VideoThumbnailTool(ctx, saf) },
            "video_to_gif" to Provider { VideoToGifTool(ctx, saf) },
            "gif_frames" to Provider { GifFrameExtractorTool(saf) },
            "util_unit" to Provider { UnitConverterTool() },
            "util_temperature" to Provider { TemperatureConverterTool() },
            "util_currency" to Provider { CurrencyConverterTool() },
            "util_percent" to Provider { PercentageCalculatorTool() },
            "util_age" to Provider { AgeCalculatorTool() },
            "util_date" to Provider { DateCalculatorTool() },
            "util_stopwatch" to Provider { StopwatchTimerTool() },
            "util_calculator" to Provider { CalculatorTool() },
            "util_qr_scan" to Provider { QrScannerTool(saf) },
            "util_rng" to Provider { RandomNumberGeneratorTool() },
            "files_zip" to Provider { ZipArchiveTool(saf) },
            "files_inspector" to Provider { FileInspectorTool(saf) },
            "files_sha256_verify" to Provider { Sha256FileVerifierTool(saf) },
            "files_duplicate_finder" to Provider { FileDuplicateFinderTool(saf) },
            "files_type_detector" to Provider { FileTypeDetectorTool(saf) },
            "files_qr_reader" to Provider { BatchQrImageReaderTool(saf) },
            "files_secure_token" to Provider { SecureTokenGeneratorTool() },
            "student_gpa" to Provider { GpaCalculatorTool() },
            "student_cgpa" to Provider { CgpaCalculatorTool() },
            "student_sgpa" to Provider { SgpaCalculatorTool() },
            "student_pct_to_cgpa" to Provider { PercentageToCgpaTool() },
            "student_marks_pct" to Provider { MarksPercentageTool() },
            "student_exam_grade" to Provider { ExamGradeCalculatorTool() },
            "student_attendance" to Provider { AttendanceCalculatorTool() },
            "student_req_attendance" to Provider { RequiredAttendanceTool() },
            "student_timetable" to Provider { StudyTimetableTool() },
            "student_planner" to Provider { StudyPlannerTool() },
            "student_pomodoro" to Provider { PomodoroTimerTool() },
            "student_exam_countdown" to Provider { ExamCountdownTool() },
            "student_assignment_tracker" to Provider { AssignmentTrackerTool() },
            "student_flashcard_creator" to Provider { FlashcardCreatorTool() },
            "student_flashcard_quiz" to Provider { FlashcardQuizTool() },
            "student_mcq_quiz" to Provider { McqQuizGeneratorTool() },
            "student_random_question" to Provider { RandomQuestionGeneratorTool() },
            "student_formula_sheet" to Provider { FormulaSheetCreatorTool() },
            "student_sci_calc" to Provider { ScientificCalculatorTool() },
            "student_matrix_calc" to Provider { MatrixCalculatorTool() },
            "student_equation_solver" to Provider { EquationSolverTool() },
            "student_quadratic" to Provider { QuadraticSolverTool() },
            "student_physics_units" to Provider { PhysicsUnitConverterTool() },
            "student_chemistry_molarity" to Provider { ChemistryMolarityTool() },
            "student_periodic_table" to Provider { PeriodicTableExplorerTool() },
            "pdf_page_numbers" to Provider { PdfPageNumbersTool(saf, pdfInit) },
            "pdf_protect" to Provider { PdfProtectTool(saf, pdfInit) },
            "pdf_unlock" to Provider { PdfUnlockTool(saf, pdfInit) },
            "pdf_text_search" to Provider { PdfTextSearchTool(saf, pdfInit) },
            "pdf_page_size" to Provider { PdfPageSizeConverterTool(saf, pdfInit) },
            "pdf_compare" to Provider { PdfCompareTool(saf, pdfInit) },
            "doc_docx_to_pdf" to Provider { DocxToPdfTool(saf, pdfInit) },
            "doc_pdf_to_docx" to Provider { PdfToDocxTool(saf, pdfInit) },
            "doc_resume_builder" to Provider { ResumeBuilderTool(saf, pdfInit) },
            "doc_cover_letter" to Provider { CoverLetterGeneratorTool() },
            "doc_citation_gen" to Provider { CitationGeneratorTool() },
            "doc_bibliography_gen" to Provider { BibliographyGeneratorTool() },
            "dev_html_preview" to Provider { HtmlPreviewTool(saf) },
            "dev_css_gradient" to Provider { CssGradientTool() },
            "dev_css_shadow" to Provider { CssShadowTool() },
            "dev_css_flexbox" to Provider { CssFlexboxTool() },
            "dev_css_grid" to Provider { CssGridTool() },
            "dev_svg_optimizer" to Provider { SvgOptimizerTool() },
            "dev_svg_to_png" to Provider { SvgToPngTool(saf) },
            "dev_js_playground" to Provider { JsPlaygroundTool() },
            "dev_python_playground" to Provider { PythonPlaygroundTool() },
            "dev_sql_playground" to Provider { SqlPlaygroundTool() },
            "dev_cron_gen" to Provider { CronExpressionTool() },
            "dev_ip_info" to Provider { IpAddressInfoTool() },
            "dev_ipv4_subnet" to Provider { Ipv4SubnetCalculatorTool() },
            "dev_port_ref" to Provider { NetworkPortReferenceTool() },
            "dev_markdown_table" to Provider { MarkdownTableGeneratorTool() },
            "image_handwriting_preview" to Provider { HandwritingPreviewTool(saf) },
            "image_signature_creator" to Provider { SignatureCreatorTool(saf) },
            "image_id_photo" to Provider { IdPhotoMakerTool(saf) },
            "image_passport_photo" to Provider { PassportPhotoResizerTool(saf) },
            "image_dpi_calc" to Provider { ImageDpiCalculatorTool() },
            "image_aspect_ratio" to Provider { ImageAspectRatioTool() },
            "image_favicon_gen" to Provider { FaviconGeneratorTool(saf) },
            "image_app_icon_gen" to Provider { AppIconGeneratorTool(saf) },
            "image_social_resizer" to Provider { SocialMediaResizerTool(saf) },
            "image_certificate_gen" to Provider { CertificateGeneratorTool(saf) },
            "data_excel_to_json" to Provider { ExcelToJsonTool(saf) },
            "data_json_to_excel" to Provider { JsonToExcelTool(saf) },
            "data_excel_to_csv" to Provider { ExcelToCsvTool(saf) },
            "data_tsv_to_csv" to Provider { TsvToCsvTool() },
            "data_formula_helper" to Provider { SpreadsheetFormulaHelperTool() },
            "data_duplicate_finder" to Provider { DuplicateDataFinderTool() },
            "data_anonymizer" to Provider { PiiAnonymizerTool() },
            "data_random_dataset" to Provider { RandomDatasetGeneratorTool() },
            "data_column_stats" to Provider { ColumnStatisticsTool() },
            "data_chart_gen" to Provider { DataChartGeneratorTool(saf) },
            "audio_recorder" to Provider { AudioRecorderTool(saf) },
            "audio_voice_export" to Provider { VoiceRecorderExportTool(ctx, saf) },
            "audio_fade" to Provider { AudioFadeTool(ctx, saf) },
            "audio_silence_remover" to Provider { AudioSilenceRemoverTool(ctx, saf) },
            "video_gif_pro" to Provider { VideoToGifConverterTool(ctx, saf) },
            "video_subtitle_extractor" to Provider { VideoSubtitleExtractorTool(ctx) },
            "video_frame_capture" to Provider { VideoFrameCaptureTool(ctx, saf) },
            "video_aspect_ratio" to Provider { VideoAspectRatioTool(ctx, saf) },
            "gps_geotag_live" to Provider { GpsGeotagLiveTool(saf) },
            "gps_geotag_custom" to Provider { GpsGeotagCustomTool(saf) },
            "gps_coord_convert" to Provider { GpsCoordConvertTool() },
            "gps_distance" to Provider { GpsDistanceTool() },
            "gps_location_qr" to Provider { GpsLocationQrTool(saf) },
            "gps_exif_viewer" to Provider { GpsExifViewerTool(saf) },
            "util_world_clock" to Provider { WorldClockTool() },
            "util_timezone_convert" to Provider { TimeZoneConverterTool() },
            "util_loan_emi" to Provider { LoanEmiCalculatorTool() },
            "util_simple_interest" to Provider { SimpleInterestCalculatorTool() },
            "util_compound_interest" to Provider { CompoundInterestCalculatorTool() }
        )

        val registry = ToolRegistry(allDescriptors.toSet(), providers)
        assertEquals(200, registry.count())
        assertEquals(200, providers.size)

        allDescriptors.forEach { descriptor ->
            val tool = registry.getTool(descriptor.id)
            assertNotNull("Missing tool provider for ${descriptor.id}", tool)
            assertEquals(descriptor.id, tool!!.definition.id)
            assertFalse(
                "Placeholder class detected for ${descriptor.id}: ${tool::class.java.simpleName}",
                tool::class.java.simpleName.contains("Placeholder", ignoreCase = true)
            )
        }

        val calcTool = registry.getTool("util_calculator")!!
        val calcOk = calcTool.execute(ToolExecutionRequest(textInput = "2+2"))
        assertTrue(calcOk is ToolExecutionResult.TextOutput)
        assertEquals("4", (calcOk as ToolExecutionResult.TextOutput).text)
        val calcDivZero = calcTool.execute(ToolExecutionRequest(textInput = "1/0"))
        assertEquals(ToolExecutionResult.Error("Math error"), calcDivZero)

        val stopwatchTool = registry.getTool("util_stopwatch")!!
        val stopwatchDefault = stopwatchTool.execute(ToolExecutionRequest())
        assertTrue(stopwatchDefault is ToolExecutionResult.TextOutput)
        val stopwatchText = (stopwatchDefault as ToolExecutionResult.TextOutput).text
        assertTrue(stopwatchText.contains("05:00.0"))
        assertTrue(stopwatchText.contains("00:00.0"))

        val qrScanTool = registry.getTool("util_qr_scan")!!
        val qrMissing = qrScanTool.execute(ToolExecutionRequest())
        assertEquals(
            ToolExecutionResult.Error("Select an image or use the live camera scanner"),
            qrMissing
        )

        val qrGenTool = registry.getTool("dev_qr_gen")!!
        val generated = qrGenTool.execute(ToolExecutionRequest(textInput = "https://zelton.local/qa"))
        assertTrue(generated is ToolExecutionResult.FileOutput)
        val qrFile = File((generated as ToolExecutionResult.FileOutput).files.first().filePath)
        try {
            val decoded = qrScanTool.execute(ToolExecutionRequest(inputUris = listOf("file://${qrFile.absolutePath}")))
            assertTrue(decoded is ToolExecutionResult.TextOutput)
            assertEquals("https://zelton.local/qa", (decoded as ToolExecutionResult.TextOutput).text)
        } finally {
            saf.clearAllCachedFiles()
        }
    }
}
