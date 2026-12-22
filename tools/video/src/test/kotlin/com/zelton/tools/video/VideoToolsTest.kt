package com.zelton.tools.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class VideoToolsTest {

    @Test
    fun videoDescriptorsCountIsTen() {
        assertEquals(10, VideoDescriptors.all.size)
        assertEquals(10, VideoDescriptors.all.map { it.id }.toSet().size)
        assertTrue(VideoDescriptors.all.none { it.id == "video_gif_pro" })
        val gifDef = VideoDescriptors.all.first { it.id == "video_to_gif" }
        assertEquals("video_to_gif_studio", gifDef.specialUiKey)
        assertEquals("media_trim_studio", VideoDescriptors.all.first { it.id == "video_trim" }.specialUiKey)
    }

    @Test
    fun videoToGifToolValidatesInputsAndTimeBounds() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val tool = VideoToGifTool(ctx, saf)

        assertTrue(tool.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

        val dummyUri = "file://${File(ctx.cacheDir, "dummy.mp4").absolutePath}"
        assertTrue(
            tool.execute(
                ToolExecutionRequest(
                    inputUris = listOf(dummyUri),
                    options = mapOf("startSec" to "5", "endSec" to "3")
                )
            ) is ToolExecutionResult.Error
        )
    }

    @Test
    fun videoTrimToolRejectsMissingUriAndInvalidTimeBounds() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val tool = VideoTrimTool(ctx, saf)

        assertTrue(tool.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

        val dummyUri = "file://${File(ctx.cacheDir, "dummy.mp4").absolutePath}"
        val badOptions = listOf(
            mapOf("startSec" to "-1", "endSec" to "5"),
            mapOf("startSec" to "0", "endSec" to "-2"),
            mapOf("startSec" to "NaN", "endSec" to "5"),
            mapOf("startSec" to "0", "endSec" to "Infinity"),
            mapOf("startSec" to "abc", "endSec" to "5"),
            mapOf("startSec" to "0", "endSec" to "xyz"),
            mapOf("startSec" to "10", "endSec" to "5"),
            mapOf("startSec" to "5", "endSec" to "5")
        )
        badOptions.forEach { opts ->
            val res = tool.execute(ToolExecutionRequest(inputUris = listOf(dummyUri), options = opts))
            assertTrue("Expected Error for options=$opts", res is ToolExecutionResult.Error)
        }
    }

    @Test
    fun videoToGifToolRejectsMissingAndInvalidStartTime() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()
        val tool = VideoToGifTool(ctx, saf)

        assertTrue(tool.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

        val badVideo = File.createTempFile("bad_vid_", ".mp4", ctx.cacheDir).apply { writeText("not a video") }
        val uri = "file://${badVideo.absolutePath}"
        try {
            listOf("-1", "NaN", "Infinity", "abc").forEach { start ->
                val res = tool.execute(ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("startSec" to start)))
                assertTrue("Expected Error for startSec=$start", res is ToolExecutionResult.Error)
            }
            val invalidFileRes = tool.execute(ToolExecutionRequest(inputUris = listOf(uri)))
            assertTrue(invalidFileRes is ToolExecutionResult.Error)
            assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)
        } finally {
            badVideo.delete()
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun gifFrameExtractorExtractsMultiFrameGifAndHandlesCorruptInputs() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()
        val tool = GifFrameExtractorTool(saf)

        assertTrue(tool.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

        val emptyFile = File.createTempFile("empty_", ".gif", ctx.cacheDir).apply { writeBytes(byteArrayOf()) }
        val corruptFile = File.createTempFile("corrupt_", ".gif", ctx.cacheDir).apply { writeText("corrupt") }
        val validGif = File.createTempFile("valid_", ".gif", ctx.cacheDir)
        try {
            assertTrue(tool.execute(ToolExecutionRequest(inputUris = listOf("file://${emptyFile.absolutePath}"))) is ToolExecutionResult.Error)
            assertTrue(tool.execute(ToolExecutionRequest(inputUris = listOf("file://${corruptFile.absolutePath}"))) is ToolExecutionResult.Error)

            val f1 = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
            val f2 = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
            validGif.outputStream().use { GifCodec.encodeAnimatedGif(listOf(f1, f2), 10, it) }
            f1.recycle()
            f2.recycle()

            val res = tool.execute(ToolExecutionRequest(inputUris = listOf("file://${validGif.absolutePath}")))
                as ToolExecutionResult.FileOutput
            assertEquals(2, res.files.size)
            res.files.forEach { assertTrue(File(it.filePath).length() > 0) }
        } finally {
            emptyFile.delete()
            corruptFile.delete()
            validGif.delete()
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun videoMetadataThumbnailCompressAndConvertHandleMissingAndBadUris() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()
        val badFile = File.createTempFile("bad_media_", ".mp4", ctx.cacheDir).apply { writeText("invalid") }
        val badUri = "file://${badFile.absolutePath}"
        try {
            val metadata = VideoMetadataTool(ctx)
            assertTrue(metadata.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(metadata.execute(ToolExecutionRequest(inputUris = listOf(badUri))) is ToolExecutionResult.Error)

            val thumb = VideoThumbnailTool(ctx, saf)
            assertTrue(thumb.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(thumb.execute(ToolExecutionRequest(inputUris = listOf(badUri))) is ToolExecutionResult.Error)

            val compress = VideoCompressTool(ctx, saf)
            assertTrue(compress.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

            val convert = VideoConvertTool(ctx, saf)
            assertTrue(convert.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

            assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)
        } finally {
            badFile.delete()
            saf.clearAllCachedFiles()
        }
    }
}
