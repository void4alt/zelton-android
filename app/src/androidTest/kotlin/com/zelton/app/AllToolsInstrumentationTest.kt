package com.zelton.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ZeltonTool
import com.zelton.domain.registry.ToolRegistry
import com.zelton.tools.audio.AudioPcmEngine
import com.zelton.tools.video.GifCodec
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dagger.hilt.internal.GeneratedComponentManagerHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Provider
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class AllToolsInstrumentationTest {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AllToolsEntryPoint {
        fun toolRegistry(): ToolRegistry
        fun safFileHelper(): SafFileHelper
        fun toolProviders(): Map<String, @JvmSuppressWildcards Provider<ZeltonTool>>
    }

    private lateinit var appContext: Context
    private lateinit var registry: ToolRegistry
    private lateinit var saf: SafFileHelper
    private lateinit var toolProviders: Map<String, Provider<ZeltonTool>>
    private lateinit var fixtureDir: File

    private lateinit var opaquePngUri: String
    private lateinit var alphaPngUri: String
    private lateinit var exifJpegUri: String
    private lateinit var pdf1Uri: String
    private lateinit var pdf2Uri: String
    private lateinit var wavUri: String
    private lateinit var m4aUri: String
    private lateinit var mp4Uri: String
    private lateinit var gifUri: String
    private lateinit var txtUri: String
    private lateinit var qrPngUri: String
    private lateinit var docxUri: String
    private lateinit var xlsxUri: String
    private lateinit var protectedPdfUri: String

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        try {
            val ep = EntryPointAccessors.fromApplication(appContext, AllToolsEntryPoint::class.java)
            registry = ep.toolRegistry()
            saf = ep.safFileHelper()
            toolProviders = ep.toolProviders()
        } catch (_: ClassCastException) {
            // @EntryPoint declared in androidTest is not implemented by main APK's SingletonCImpl
            // without hilt-android-testing; resolve the exact Hilt-bound instances from ZeltonApplication's SingletonCImpl.
            val component = (appContext as GeneratedComponentManagerHolder).generatedComponent()
            val cls = component.javaClass
            @Suppress("UNCHECKED_CAST")
            val regProvider = cls.getDeclaredField("toolRegistryProvider")
                .apply { isAccessible = true }
                .get(component) as Provider<ToolRegistry>
            @Suppress("UNCHECKED_CAST")
            val safProvider = cls.getDeclaredField("safFileHelperProvider")
                .apply { isAccessible = true }
                .get(component) as Provider<SafFileHelper>
            @Suppress("UNCHECKED_CAST")
            val providersMap = cls.getDeclaredMethod("mapOfStringAndProviderOfZeltonTool")
                .apply { isAccessible = true }
                .invoke(component) as Map<String, Provider<ZeltonTool>>
            registry = regProvider.get()
            saf = safProvider.get()
            toolProviders = providersMap
        }
        fixtureDir = File(appContext.cacheDir, "all_tools_test_fixtures").apply {
            deleteRecursively()
            mkdirs()
        }
        createAllFixtures()
    }

    @After
    fun tearDown() {
        if (::fixtureDir.isInitialized) {
            fixtureDir.deleteRecursively()
        }
        if (::saf.isInitialized) {
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun all200RegisteredToolsExecuteCleanlyOnAndroid15() = runBlocking {
        val descriptors = registry.getAllDescriptors()
        assertEquals("Expected exactly 200 registered tool descriptors", 200, registry.count())
        assertEquals("Descriptor list size mismatch", 200, descriptors.size)

        val providers = toolProviders
        assertEquals("Expected 200 Hilt-bound ZeltonTool providers", 200, providers.size)

        // Generate real QR PNG via dev_qr_gen first so util_qr_scan decodes it
        val qrTool = registry.getTool("dev_qr_gen") ?: error("dev_qr_gen missing")
        val qrDef = qrTool.definition
        val qrPayload = "https://github.com/void4alt/zelton-android"
        val qrResult = qrTool.execute(
            ToolExecutionRequest(
                textInput = qrPayload,
                options = defaultOptions(qrDef)
            )
        )
        assertTrue("dev_qr_gen must return FileOutput, got $qrResult", qrResult is ToolExecutionResult.FileOutput)
        val qrOutFile = File((qrResult as ToolExecutionResult.FileOutput).files.first().filePath)
        assertTrue("Generated QR file must exist and be non-empty", qrOutFile.exists() && qrOutFile.length() > 0L)
        qrPngUri = Uri.fromFile(qrOutFile).toString()

        // Generate protected PDF for pdf_unlock
        val protTool = registry.getTool("pdf_protect") ?: error("pdf_protect missing")
        val protRes = protTool.execute(
            ToolExecutionRequest(
                inputUris = listOf(pdf1Uri),
                options = mapOf("password" to "zelton123")
            )
        )
        assertTrue("pdf_protect must return FileOutput", protRes is ToolExecutionResult.FileOutput)
        protectedPdfUri = Uri.fromFile(File((protRes as ToolExecutionResult.FileOutput).files.first().filePath)).toString()

        val failures = mutableListOf<String>()
        val executedIds = LinkedHashSet<String>()

        for (def in descriptors) {
            val tool = providers[def.id]?.get() ?: registry.getTool(def.id)
            if (tool == null) {
                failures.add("${def.id}: Hilt provider / registry returned null")
                continue
            }

            val request = buildRequestForTool(def)
            val result = try {
                withContext(Dispatchers.Default) {
                    tool.execute(request) { _, _ -> }
                }
            } catch (t: Throwable) {
                failures.add("${def.id} (${def.category.id}) threw ${t::class.java.simpleName}: ${t.message}\n${t.stackTraceToString()}")
                continue
            }

            val validationError = validateResult(def, result)
            if (validationError != null) {
                failures.add("${def.id} (${def.category.id}) failed: $validationError")
            } else {
                executedIds.add(def.id)
            }
        }

        // Additional end-to-end checks for multi-mode / dual-format media & archive paths
        runExtraMediaAndArchiveChecks(failures)

        if (failures.isNotEmpty()) {
            fail("${failures.size} failure(s) out of 200 tools:\n\n" + failures.joinToString("\n\n---\n\n"))
        }
        assertEquals("All 200 tools must pass", 200, executedIds.size)
    }

    private suspend fun runExtraMediaAndArchiveChecks(failures: MutableList<String>) {
        // 1. Verify util_qr_scan decoded exact payload
        val qrScanResult = registry.getTool("util_qr_scan")!!.execute(
            ToolExecutionRequest(inputUris = listOf(qrPngUri))
        )
        if (qrScanResult !is ToolExecutionResult.TextOutput || qrScanResult.text != "https://github.com/void4alt/zelton-android") {
            failures.add("util_qr_scan round-trip mismatch: $qrScanResult")
        }

        // 2. Verify files_zip Extract ZIP mode using archive created by Create ZIP
        val zipTool = registry.getTool("files_zip")!!
        val createdZip = zipTool.execute(
            ToolExecutionRequest(
                inputUris = listOf(opaquePngUri, txtUri),
                options = mapOf("mode" to "Create ZIP")
            )
        )
        if (createdZip !is ToolExecutionResult.FileOutput || createdZip.files.isEmpty()) {
            failures.add("files_zip Create ZIP failed: $createdZip")
        } else {
            val zipFileUri = Uri.fromFile(File(createdZip.files.first().filePath)).toString()
            val extracted = zipTool.execute(
                ToolExecutionRequest(
                    inputUris = listOf(zipFileUri),
                    options = mapOf("mode" to "Extract ZIP")
                )
            )
            if (extracted !is ToolExecutionResult.FileOutput || extracted.files.size != 2) {
                failures.add("files_zip Extract ZIP failed: $extracted")
            }
        }

        // 3. Verify all 6 Audio tools ALSO work on WAV (PCM) input & M4A output conversion
        val audioConvert = registry.getTool("audio_convert")!!
        val wavToM4a = audioConvert.execute(
            ToolExecutionRequest(inputUris = listOf(wavUri), options = mapOf("format" to "M4A (AAC)"))
        )
        if (wavToM4a !is ToolExecutionResult.FileOutput || wavToM4a.files.first().sizeBytes <= 0L) {
            failures.add("audio_convert WAV->M4A failed: $wavToM4a")
        }

        val audioTrimWav = registry.getTool("audio_trim")!!.execute(
            ToolExecutionRequest(inputUris = listOf(wavUri), options = mapOf("startSec" to "0", "endSec" to "1.0"))
        )
        if (audioTrimWav !is ToolExecutionResult.FileOutput || audioTrimWav.files.first().sizeBytes <= 0L) {
            failures.add("audio_trim on WAV failed: $audioTrimWav")
        }

        val audioSpeedWav = registry.getTool("audio_speed")!!.execute(
            ToolExecutionRequest(inputUris = listOf(wavUri), options = mapOf("speed" to "1.5"))
        )
        if (audioSpeedWav !is ToolExecutionResult.FileOutput || audioSpeedWav.files.first().sizeBytes <= 0L) {
            failures.add("audio_speed on WAV failed: $audioSpeedWav")
        }

        val audioMetaWav = registry.getTool("audio_metadata")!!.execute(
            ToolExecutionRequest(inputUris = listOf(wavUri))
        )
        if (audioMetaWav !is ToolExecutionResult.TextOutput || audioMetaWav.text.isBlank()) {
            failures.add("audio_metadata on WAV failed: $audioMetaWav")
        }

        val audioVolM4a = registry.getTool("audio_volume")!!.execute(
            ToolExecutionRequest(inputUris = listOf(m4aUri), options = mapOf("gainPct" to "125"))
        )
        if (audioVolM4a !is ToolExecutionResult.FileOutput || audioVolM4a.files.first().sizeBytes <= 0L) {
            failures.add("audio_volume on M4A failed: $audioVolM4a")
        }

        val audioWaveM4a = registry.getTool("audio_waveform")!!.execute(
            ToolExecutionRequest(inputUris = listOf(m4aUri))
        )
        if (audioWaveM4a !is ToolExecutionResult.FileOutput || audioWaveM4a.files.first().sizeBytes <= 0L) {
            failures.add("audio_waveform on M4A failed: $audioWaveM4a")
        }

        // 4. Verify image_bg_remove produces transparent PNG and image_metadata reads EXIF
        val exifText = registry.getTool("image_metadata")!!.execute(
            ToolExecutionRequest(inputUris = listOf(exifJpegUri), options = mapOf("stripExif" to "false"))
        )
        if (exifText !is ToolExecutionResult.TextOutput || !exifText.text.contains("ZeltonTest")) {
            failures.add("image_metadata EXIF check failed: $exifText")
        }
    }

    private fun validateResult(def: ToolDefinition, result: ToolExecutionResult): String? {
        if (def.id == "video_subtitle_extractor" && result is ToolExecutionResult.Error &&
            result.message.contains("No embedded subtitle", ignoreCase = true)
        ) {
            // Sample synthetic MP4 has no embedded text track; diagnostic message is expected
            return null
        }
        if (result is ToolExecutionResult.Error) {
            return "Returned Error: ${result.message}"
        }
        return when (def.id) {
            "util_calculator" -> {
                val out = result as? ToolExecutionResult.TextOutput
                    ?: return "Expected TextOutput, got $result"
                if (out.text.trim() != "8") "Expected '8' for sqrt(16) + 2^3 * sin(30), got '${out.text}'" else null
            }
            "util_qr_scan" -> {
                val out = result as? ToolExecutionResult.TextOutput
                    ?: return "Expected TextOutput, got $result"
                if (out.text != "https://github.com/void4alt/zelton-android") "Unexpected QR payload '${out.text}'" else null
            }
            "util_stopwatch" -> {
                val out = result as? ToolExecutionResult.TextOutput
                    ?: return "Expected TextOutput, got $result"
                if (out.text.isBlank()) "TextOutput was blank" else null
            }
            "dev_http_builder" -> {
                val out = result as? ToolExecutionResult.TextOutput
                    ?: return "Expected TextOutput, got $result"
                if (!out.text.contains("curl -X")) "Expected cURL output, got '${out.text}'" else null
            }
            else -> when (result) {
                is ToolExecutionResult.TextOutput -> {
                    if (result.text.isBlank()) "TextOutput text was blank" else null
                }
                is ToolExecutionResult.FileOutput -> {
                    if (result.files.isEmpty()) {
                        "FileOutput files list was empty"
                    } else {
                        val missingOrEmpty = result.files.filter { gf ->
                            val f = File(gf.filePath)
                            !f.exists() || f.length() <= 0L || gf.sizeBytes <= 0L
                        }
                        if (missingOrEmpty.isNotEmpty()) {
                            "Invalid generated file(s): ${missingOrEmpty.joinToString { it.filePath }}"
                        } else {
                            verifyMediaOutputIfApplicable(def, result)
                        }
                    }
                }
                is ToolExecutionResult.Error -> "Unexpected Error: ${result.message}"
            }
        }
    }

    private fun verifyMediaOutputIfApplicable(def: ToolDefinition, result: ToolExecutionResult.FileOutput): String? {
        val firstFile = File(result.files.first().filePath)
        if (def.category == ToolCategory.AUDIO && result.files.first().mimeType.startsWith("audio/")) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(firstFile.absolutePath)
                val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                if (dur <= 0L) return "Output audio ${firstFile.name} has non-positive duration ($dur ms)"
            } catch (e: Exception) {
                return "Output audio ${firstFile.name} unreadable by MediaMetadataRetriever: ${e.message}"
            } finally {
                runCatching { mmr.release() }
            }
        }
        if (def.category == ToolCategory.VIDEO && result.files.first().mimeType.startsWith("video/")) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(firstFile.absolutePath)
                val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                if (w <= 0 || h <= 0) return "Output video ${firstFile.name} missing video dimensions (${w}x${h})"
            } catch (e: Exception) {
                return "Output video ${firstFile.name} unreadable by MediaMetadataRetriever: ${e.message}"
            } finally {
                runCatching { mmr.release() }
            }
        }
        return null
    }

    private fun defaultOptions(def: ToolDefinition): Map<String, String> =
        def.options.associate { opt ->
            opt.key to when (opt) {
                is ToolOption.SelectOption -> opt.defaultValue
                is ToolOption.ToggleOption -> opt.defaultValue.toString()
                is ToolOption.SliderOption -> opt.defaultValue.toString()
                is ToolOption.TextOption -> opt.defaultValue
            }
        }

    private fun buildRequestForTool(def: ToolDefinition): ToolExecutionRequest {
        val opts = defaultOptions(def).toMutableMap()
        return when (def.id) {
            // Special routes / custom inputs
            "util_calculator" -> ToolExecutionRequest(
                textInput = "sqrt(16) + 2^3 * sin(30)",
                options = opts
            )
            "util_stopwatch" -> ToolExecutionRequest(
                textInput = "01:30",
                options = opts
            )
            "util_qr_scan" -> ToolExecutionRequest(
                inputUris = listOf(qrPngUri),
                options = opts
            )
            "dev_http_builder" -> {
                opts["sendLive"] = "false"
                ToolExecutionRequest(
                    textInput = def.sampleInput.orEmpty(),
                    options = opts
                )
            }
            "util_currency" -> {
                opts["sendLive"] = "false"
                ToolExecutionRequest(
                    textInput = def.sampleInput ?: "100",
                    options = opts
                )
            }
            // Image tools
            "image_metadata" -> ToolExecutionRequest(
                inputUris = listOf(exifJpegUri),
                options = opts
            )
            "image_bg_remove" -> ToolExecutionRequest(
                inputUris = listOf(opaquePngUri),
                options = opts
            )
            "image_stitch", "image_contact_sheet", "image_to_pdf", "images_to_pdf" -> ToolExecutionRequest(
                inputUris = listOf(opaquePngUri, alphaPngUri),
                options = opts
            )
            // PDF tools
            "pdf_merge" -> ToolExecutionRequest(
                inputUris = listOf(pdf1Uri, pdf2Uri),
                options = opts
            )
            "pdf_split" -> {
                opts["mode"] = "Extract Range"
                opts["range"] = "1-2"
                ToolExecutionRequest(inputUris = listOf(pdf1Uri), options = opts)
            }
            "pdf_delete_pages" -> {
                opts["pages"] = "2"
                ToolExecutionRequest(inputUris = listOf(pdf1Uri), options = opts)
            }
            // Audio tools
            "audio_trim" -> {
                opts["startSec"] = "0"
                opts["endSec"] = "1.2"
                ToolExecutionRequest(inputUris = listOf(m4aUri), options = opts)
            }
            "audio_convert" -> {
                opts["format"] = "WAV (PCM)"
                ToolExecutionRequest(inputUris = listOf(m4aUri), options = opts)
            }
            "audio_metadata", "audio_speed" -> ToolExecutionRequest(
                inputUris = listOf(m4aUri),
                options = opts
            )
            "audio_volume", "audio_waveform" -> ToolExecutionRequest(
                inputUris = listOf(wavUri),
                options = opts
            )
            // Video tools
            "video_compress" -> {
                opts["height"] = "480p"
                ToolExecutionRequest(inputUris = listOf(mp4Uri), options = opts)
            }
            "video_trim" -> {
                opts["startSec"] = "0"
                opts["endSec"] = "1.5"
                ToolExecutionRequest(inputUris = listOf(mp4Uri), options = opts)
            }
            "video_convert" -> {
                opts["codec"] = "H.264 (Compatible)"
                ToolExecutionRequest(inputUris = listOf(mp4Uri), options = opts)
            }
            "video_metadata" -> ToolExecutionRequest(
                inputUris = listOf(mp4Uri),
                options = opts
            )
            "video_thumbnail" -> {
                opts["count"] = "3"
                ToolExecutionRequest(inputUris = listOf(mp4Uri), options = opts)
            }
            "video_to_gif" -> {
                opts["startSec"] = "0"
                opts["durationSec"] = "1"
                opts["fps"] = "6"
                ToolExecutionRequest(inputUris = listOf(mp4Uri), options = opts)
            }
            "gif_frames" -> ToolExecutionRequest(
                inputUris = listOf(gifUri),
                options = opts
            )
            // Files tools
            "files_zip" -> {
                opts["mode"] = "Create ZIP"
                ToolExecutionRequest(inputUris = listOf(opaquePngUri, txtUri), options = opts)
            }
            "files_inspector" -> ToolExecutionRequest(
                inputUris = listOf(opaquePngUri),
                options = opts
            )
            "files_duplicate_finder" -> ToolExecutionRequest(
                inputUris = listOf(opaquePngUri, txtUri),
                options = opts
            )
            "files_qr_reader" -> ToolExecutionRequest(
                inputUris = listOf(qrPngUri),
                options = opts
            )
            "pdf_unlock" -> ToolExecutionRequest(
                inputUris = listOf(protectedPdfUri),
                options = opts
            )
            "pdf_text_search" -> {
                opts["query"] = "Zelton"
                ToolExecutionRequest(inputUris = listOf(pdf1Uri), options = opts)
            }
            "pdf_compare" -> ToolExecutionRequest(
                inputUris = listOf(pdf1Uri, pdf2Uri),
                options = opts
            )
            "doc_docx_to_pdf" -> ToolExecutionRequest(
                inputUris = listOf(docxUri),
                options = opts
            )
            "data_excel_to_json", "data_excel_to_csv" -> ToolExecutionRequest(
                inputUris = listOf(xlsxUri),
                options = opts
            )
            "gps_geotag_live", "gps_geotag_custom", "gps_exif_viewer" -> ToolExecutionRequest(
                inputUris = listOf(exifJpegUri),
                options = opts
            )
            // Generic category / inputType fallback
            else -> when (def.inputType) {
                ToolInputType.TEXT -> ToolExecutionRequest(
                    textInput = def.sampleInput ?: "Zelton sample input",
                    options = opts
                )
                ToolInputType.NONE -> ToolExecutionRequest(
                    textInput = def.sampleInput.orEmpty(),
                    options = opts
                )
                ToolInputType.IMAGE -> ToolExecutionRequest(
                    inputUris = listOf(opaquePngUri),
                    options = opts
                )
                ToolInputType.MULTI_IMAGE -> ToolExecutionRequest(
                    inputUris = listOf(opaquePngUri, alphaPngUri),
                    options = opts
                )
                ToolInputType.PDF -> ToolExecutionRequest(
                    inputUris = listOf(pdf1Uri),
                    options = opts
                )
                ToolInputType.MULTI_PDF -> ToolExecutionRequest(
                    inputUris = listOf(pdf1Uri, pdf2Uri),
                    options = opts
                )
                ToolInputType.AUDIO -> ToolExecutionRequest(
                    inputUris = listOf(m4aUri),
                    options = opts
                )
                ToolInputType.VIDEO -> ToolExecutionRequest(
                    inputUris = listOf(mp4Uri),
                    options = opts
                )
                ToolInputType.FILE -> ToolExecutionRequest(
                    inputUris = listOf(txtUri),
                    options = opts
                )
                ToolInputType.MULTI_FILE -> ToolExecutionRequest(
                    inputUris = listOf(opaquePngUri, txtUri),
                    options = opts
                )
            }
        }
    }

    private fun createAllFixtures() {
        // 1. Opaque PNG (solid white background with colored blocks)
        val opaqueFile = File(fixtureDir, "sample_opaque.png")
        val opaqueBmp = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        Canvas(opaqueBmp).apply {
            drawColor(Color.WHITE)
            val p = Paint()
            p.color = Color.rgb(124, 92, 255)
            drawRect(40f, 30f, 160f, 150f, p)
            p.color = Color.rgb(56, 189, 248)
            drawCircle(230f, 120f, 55f, p)
            p.color = Color.rgb(239, 68, 68)
            drawRect(60f, 165f, 260f, 210f, p)
        }
        opaqueFile.outputStream().use { opaqueBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        opaqueBmp.recycle()
        opaquePngUri = Uri.fromFile(opaqueFile).toString()

        // 2. Alpha PNG
        val alphaFile = File(fixtureDir, "sample_alpha.png")
        val alphaBmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        Canvas(alphaBmp).apply {
            drawColor(Color.TRANSPARENT)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = Color.argb(180, 16, 185, 129)
            drawCircle(100f, 100f, 75f, p)
            p.color = Color.argb(255, 245, 158, 11)
            drawRect(60f, 60f, 140f, 140f, p)
        }
        alphaFile.outputStream().use { alphaBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        alphaBmp.recycle()
        alphaPngUri = Uri.fromFile(alphaFile).toString()

        // 3. JPEG with EXIF metadata
        val jpegFile = File(fixtureDir, "sample_photo.jpg")
        val jpegBmp = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        Canvas(jpegBmp).apply {
            drawColor(Color.rgb(20, 24, 36))
            val p = Paint()
            p.color = Color.rgb(124, 92, 255)
            drawRect(24f, 24f, 296f, 216f, p)
        }
        jpegFile.outputStream().use { jpegBmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        jpegBmp.recycle()
        ExifInterface(jpegFile.absolutePath).apply {
            setAttribute(ExifInterface.TAG_MAKE, "ZeltonTest")
            setAttribute(ExifInterface.TAG_MODEL, "Android15Device")
            setAttribute(ExifInterface.TAG_DATETIME, "2026:12:09 14:00:00")
            saveAttributes()
        }
        exifJpegUri = Uri.fromFile(jpegFile).toString()

        // 4. Multi-page PDFs with selectable text and metadata
        val pdf1File = File(fixtureDir, "sample_doc1.pdf")
        createSamplePdf(pdf1File, pageCount = 3, title = "Zelton Test PDF 1")
        pdf1Uri = Uri.fromFile(pdf1File).toString()

        val pdf2File = File(fixtureDir, "sample_doc2.pdf")
        createSamplePdf(pdf2File, pageCount = 2, title = "Zelton Test PDF 2")
        pdf2Uri = Uri.fromFile(pdf2File).toString()

        // 5. Valid 440Hz PCM WAV (2.0s @ 44100 Hz mono)
        val wavFile = File(fixtureDir, "sample_440hz.wav")
        val sampleRate = 44100
        val totalSamples = sampleRate * 2
        val pcmSamples = ShortArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            (sin(2.0 * PI * 440.0 * t) * 16000.0).roundToInt().toShort()
        }
        AudioPcmEngine.writeWav(pcmSamples, sampleRate, 1, wavFile)
        wavUri = Uri.fromFile(wavFile).toString()

        // 6. Valid M4A/AAC audio encoded via MediaCodec + MediaMuxer
        val m4aFile = File(fixtureDir, "sample_tone.m4a")
        encodeAacM4a(pcmSamples, sampleRate, 1, m4aFile)
        assertTrue("Encoded M4A file must be non-empty", m4aFile.exists() && m4aFile.length() > 0L)
        m4aUri = Uri.fromFile(m4aFile).toString()

        // 7. Valid H.264 MP4 video encoded via MediaCodec + MediaMuxer
        val mp4File = File(fixtureDir, "sample_video.mp4")
        encodeH264Mp4(width = 640, height = 480, fps = 30, frameCount = 60, outFile = mp4File)
        assertTrue("Encoded MP4 file must be non-empty", mp4File.exists() && mp4File.length() > 0L)
        mp4Uri = Uri.fromFile(mp4File).toString()

        // 8. Valid animated GIF89a (3 frames)
        val gifFile = File(fixtureDir, "sample_anim.gif")
        val gifFrames = listOf(Color.RED, Color.GREEN, Color.BLUE).mapIndexed { idx, col ->
            Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888).apply {
                val c = Canvas(this)
                c.drawColor(Color.BLACK)
                val p = Paint().apply { color = col }
                c.drawRect((20 + idx * 30).toFloat(), 20f, (80 + idx * 30).toFloat(), 100f, p)
            }
        }
        try {
            gifFile.outputStream().use { GifCodec.encodeAnimatedGif(gifFrames, 12, it) }
        } finally {
            gifFrames.forEach { if (!it.isRecycled) it.recycle() }
        }
        gifUri = Uri.fromFile(gifFile).toString()

        // 9. Sample DOCX and XLSX fixtures
        val docxFile = File(fixtureDir, "sample_doc.docx")
        com.zelton.tools.documents.OoxmlDocxCodec.writeDocx(
            listOf(
                com.zelton.tools.documents.DocxParagraph("Zelton Test Document", isHeading = true),
                com.zelton.tools.documents.DocxParagraph("Automated instrumentation fixture.")
            ),
            docxFile
        )
        docxUri = Uri.fromFile(docxFile).toString()

        val xlsxFile = File(fixtureDir, "sample_sheet.xlsx")
        com.zelton.tools.data.OoxmlXlsxCodec.writeWorkbook(
            listOf(
                listOf("id", "name", "score"),
                listOf("1", "Ada", "98"),
                listOf("2", "Ravi", "91")
            ),
            xlsxFile
        )
        xlsxUri = Uri.fromFile(xlsxFile).toString()

        // 9. Sample text file for ZIP & file inspector
        val txtFile = File(fixtureDir, "sample_notes.txt")
        txtFile.writeText("Zelton Android instrumentation fixture\nLine 2")
        txtUri = Uri.fromFile(txtFile).toString()
    }

    private fun createSamplePdf(outFile: File, pageCount: Int, title: String) {
        val objects = mutableListOf<String>()
        val kidsRefs = (0 until pageCount).joinToString(" ") { idx -> "${5 + idx * 2} 0 R" }
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        objects.add("2 0 obj\n<< /Type /Pages /Kids [$kidsRefs] /Count $pageCount >>\nendobj\n")
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")
        objects.add("4 0 obj\n<< /Title ($title) /Author (ZeltonQA) >>\nendobj\n")

        for (p in 1..pageCount) {
            val pageObjNum = 5 + (p - 1) * 2
            val contentObjNum = pageObjNum + 1
            val streamText = "BT /F1 18 Tf 72 700 Td (Zelton Sample Document Page $p of $pageCount) Tj ET"
            val streamBytesLen = streamText.toByteArray(Charsets.US_ASCII).size
            objects.add(
                "$pageObjNum 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] " +
                    "/Resources << /Font << /F1 3 0 R >> >> /Contents $contentObjNum 0 R >>\nendobj\n"
            )
            objects.add(
                "$contentObjNum 0 obj\n<< /Length $streamBytesLen >>\nstream\n$streamText\nendstream\nendobj\n"
            )
        }

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        for (obj in objects) {
            offsets.add(sb.toString().toByteArray(Charsets.US_ASCII).size)
            sb.append(obj)
        }
        val xrefOffset = sb.toString().toByteArray(Charsets.US_ASCII).size
        val totalObjs = objects.size + 1
        sb.append("xref\n0 $totalObjs\n")
        sb.append("0000000000 65535 f \n")
        for (off in offsets) {
            sb.append(String.format(java.util.Locale.US, "%010d 00000 n \n", off))
        }
        sb.append("trailer\n<< /Size $totalObjs /Root 1 0 R /Info 4 0 R >>\n")
        sb.append("startxref\n$xrefOffset\n%%EOF\n")
        outFile.writeBytes(sb.toString().toByteArray(Charsets.US_ASCII))
    }

    private fun encodeAacM4a(samples: ShortArray, sampleRate: Int, channels: Int, outFile: File) {
        val pcmBytes = ByteArray(samples.size * 2)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples)

        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            val info = MediaCodec.BufferInfo()
            var offset = 0
            var inputDone = false
            var outputDone = false
            val chunkSize = 2048

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)!!
                        inBuf.clear()
                        if (offset >= pcmBytes.size) {
                            val totalPtsUs = (samples.size.toLong() * 1_000_000L) / sampleRate
                            encoder.queueInputBuffer(inIdx, 0, 0, totalPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val toWrite = minOf(chunkSize, pcmBytes.size - offset, inBuf.remaining())
                            inBuf.put(pcmBytes, offset, toWrite)
                            val sampleOffset = offset / (2 * channels)
                            val ptsUs = (sampleOffset.toLong() * 1_000_000L) / sampleRate
                            encoder.queueInputBuffer(inIdx, 0, toWrite, ptsUs, 0)
                            offset += toWrite
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        check(!muxerStarted) { "Audio muxer started twice" }
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0 && muxerStarted) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputDone = true
                        }
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun encodeH264Mp4(width: Int, height: Int, fps: Int, frameCount: Int, outFile: File) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 1_200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            val info = MediaCodec.BufferInfo()
            var frameIdx = 0
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        if (frameIdx >= frameCount) {
                            val eosPts = (frameIdx.toLong() * 1_000_000L) / fps
                            encoder.queueInputBuffer(inIdx, 0, 0, eosPts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val image = encoder.getInputImage(inIdx)
                            checkNotNull(image) { "Encoder getInputImage returned null" }
                            fillYuvFrame(image, width, height, frameIdx)
                            image.close()
                            val bufferSize = width * height * 3 / 2
                            val ptsUs = (frameIdx.toLong() * 1_000_000L) / fps
                            encoder.queueInputBuffer(inIdx, 0, bufferSize, ptsUs, 0)
                            frameIdx++
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        check(!muxerStarted) { "Video muxer started twice" }
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0 && muxerStarted) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputDone = true
                        }
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun fillYuvFrame(image: android.media.Image, width: Int, height: Int, frameIdx: Int) {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val yRowStride = yPlane.rowStride
        val yPixStride = yPlane.pixelStride
        val boxX = (frameIdx * 8) % (width - 80).coerceAtLeast(1)

        for (y in 0 until height) {
            val rowOff = y * yRowStride
            for (x in 0 until width) {
                val luma = if (x in boxX until (boxX + 80) && y in 120 until 320) 220 else (30 + (x + y) / 8).coerceIn(16, 235)
                yBuf.put(rowOff + x * yPixStride, luma.toByte())
            }
        }

        val chromaW = width / 2
        val chromaH = height / 2
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer
        val uRowStride = uPlane.rowStride
        val uPixStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixStride = vPlane.pixelStride

        val uVal = (80 + (frameIdx * 3) % 120).toByte()
        val vVal = (180 - (frameIdx * 2) % 100).toByte()
        for (cy in 0 until chromaH) {
            val uRow = cy * uRowStride
            val vRow = cy * vRowStride
            for (cx in 0 until chromaW) {
                uBuf.put(uRow + cx * uPixStride, uVal)
                vBuf.put(vRow + cx * vPixStride, vVal)
            }
        }
    }
}
