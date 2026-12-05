package com.zelton.tools.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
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
class ImageToolsTest {
    private fun createTempPng(context: Context, w: Int = 64, h: Int = 48, color: Int = Color.BLUE): String {
        val f = File.createTempFile("test_img_", ".png", context.cacheDir)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return "file://${f.absolutePath}"
    }

    @Test
    fun allImageToolsExecuteOnRealBitmaps() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val uri = createTempPng(ctx, 100, 50, Color.rgb(200, 40, 20))

        val compressed = ImageCompressTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("format" to "JPEG", "quality" to "60"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(compressed.files.first().filePath).length() > 0)

        val converted = ImageConvertTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("format" to "WEBP"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(converted.files.first().displayName.endsWith(".webp"))

        val resized = ImageResizeTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("width" to "50", "keepAspect" to "true"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(resized.stats.any { it.value == "50×25" })

        val cropped = ImageCropTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("ratio" to "1:1 Square"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(cropped.stats.any { it.value == "50×50" })

        assertTrue(ImageRotateTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(ImageFlipTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(ImageFiltersTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(GrayscaleTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(SepiaTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(WatermarkTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(ImageMetadataTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.TextOutput)

        val colors = ColorExtractTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) as ToolExecutionResult.TextOutput
        assertTrue(colors.text.contains("#"))

        assertTrue(PaletteGeneratorTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(PixelateTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(BlurTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(SharpenTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(MemeGeneratorTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)
        assertTrue(ScreenshotStitcherTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri, uri))) is ToolExecutionResult.FileOutput)
        assertTrue(ContactSheetTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri, uri))) is ToolExecutionResult.FileOutput)
        assertTrue(BackgroundRemovalTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.FileOutput)

        val pdf = ImageToPdfTool(ctx, saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri, uri))
        ) as ToolExecutionResult.FileOutput
        val pdfFile = File(pdf.files.first().filePath)
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)
        assertEquals("2", pdf.stats.first().value)
    }
}
