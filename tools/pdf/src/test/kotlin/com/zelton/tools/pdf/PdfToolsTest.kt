package com.zelton.tools.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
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
class PdfToolsTest {
    private fun createSamplePdf(context: Context, init: PdfBoxInitializer, text: String): String {
        init.ensureReady()
        val f = File.createTempFile("sample_", ".pdf", context.cacheDir)
        PDDocument().use { doc ->
            val page = PDPage()
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
                cs.beginText()
                cs.setFont(PDType1Font.HELVETICA, 14f)
                cs.newLineAtOffset(50f, 700f)
                cs.showText(text)
                cs.endText()
            }
            doc.save(f)
        }
        return "file://${f.absolutePath}"
    }

    private fun createSampleImage(context: Context): String {
        val f = File.createTempFile("pdf_img_", ".png", context.cacheDir)
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.MAGENTA)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return "file://${f.absolutePath}"
    }

    @Test
    fun allTwelvePdfToolsWorkOnRealPdfs() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val init = PdfBoxInitializer(ctx)
        val p1 = createSamplePdf(ctx, init, "Page One Zelton")
        val p2 = createSamplePdf(ctx, init, "Page Two Zelton")

        val merged = PdfMergeTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(p1, p2))
        ) as ToolExecutionResult.FileOutput
        val mergedUri = "file://${merged.files.first().filePath}"

        val count = PdfPageCountTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(mergedUri))) as ToolExecutionResult.TextOutput
        assertTrue(count.text.contains("Total Pages: 2"))

        val extracted = PdfExtractTextTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(mergedUri))) as ToolExecutionResult.TextOutput
        assertTrue(extracted.text.contains("Page One Zelton"))
        assertTrue(extracted.text.contains("Page Two Zelton"))

        val rotated = PdfRotateTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(mergedUri), options = mapOf("degrees" to "90"))
        ) as ToolExecutionResult.FileOutput
        PDDocument.load(File(rotated.files.first().filePath)).use { doc ->
            assertEquals(90, doc.getPage(0).rotation)
        }

        val split = PdfSplitTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(mergedUri), options = mapOf("mode" to "Every Page Separately"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(2, split.files.size)

        val deleted = PdfDeletePagesTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(mergedUri), options = mapOf("pages" to "1"))
        ) as ToolExecutionResult.FileOutput
        PDDocument.load(File(deleted.files.first().filePath)).use { doc ->
            assertEquals(1, doc.numberOfPages)
        }

        val reordered = PdfReorderTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(mergedUri), options = mapOf("order" to "2,1"))
        ) as ToolExecutionResult.FileOutput
        val reordText = PdfExtractTextTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf("file://${reordered.files.first().filePath}"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(reordText.text.indexOf("Page Two") < reordText.text.indexOf("Page One"))

        assertTrue(PdfMetadataTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(mergedUri))) is ToolExecutionResult.TextOutput)
        assertTrue(PdfWatermarkTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(mergedUri))) is ToolExecutionResult.FileOutput)

        // ImagesToPdf -> PdfToImages -> PdfCompress (using image-backed PDF so PDFBox renderer renders cleanly on JVM)
        val imgUri = createSampleImage(ctx)
        val imgPdf = ImagesToPdfTool(ctx, saf).execute(
            ToolExecutionRequest(inputUris = listOf(imgUri, imgUri))
        ) as ToolExecutionResult.FileOutput
        val imgPdfUri = "file://${imgPdf.files.first().filePath}"
        assertTrue(File(imgPdf.files.first().filePath).length() > 100)

        val renderedImgs = PdfToImagesTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(imgPdfUri), options = mapOf("format" to "PNG", "dpi" to "72"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(2, renderedImgs.files.size)

        val compressedPdf = PdfCompressTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(imgPdfUri), options = mapOf("quality" to "50", "dpi" to "72"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(compressedPdf.files.first().filePath).length() > 100)
    }
}
