package com.zelton.tools.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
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

        val splitRange = PdfSplitTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(mergedUri), options = mapOf("mode" to "Extract Range", "range" to "2"))
        ) as ToolExecutionResult.FileOutput
        PDDocument.load(File(splitRange.files.first().filePath)).use { doc ->
            assertEquals(1, doc.numberOfPages)
        }
        val splitRangeText = PdfExtractTextTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf("file://${splitRange.files.first().filePath}"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(splitRangeText.text.contains("Page Two Zelton"))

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

        val reversed = PdfReorderTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(mergedUri), options = mapOf("order" to "reverse"))
        ) as ToolExecutionResult.FileOutput
        val revText = PdfExtractTextTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf("file://${reversed.files.first().filePath}"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(revText.text.indexOf("Page Two") < revText.text.indexOf("Page One"))

        assertTrue(PdfMetadataTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(mergedUri))) is ToolExecutionResult.TextOutput)
        val wmOut = PdfWatermarkTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(mergedUri), options = mapOf("text" to "DRAFT", "opacity" to "0.4"))
        ) as ToolExecutionResult.FileOutput
        PDDocument.load(File(wmOut.files.first().filePath)).use { doc ->
            assertEquals(2, doc.numberOfPages)
        }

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
        assertTrue(File(renderedImgs.files.first().filePath).length() > 0)

        val renderedJpgs = PdfToImagesTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(imgPdfUri), options = mapOf("format" to "JPEG", "dpi" to "72"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(2, renderedJpgs.files.size)
        assertTrue(renderedJpgs.files.first().displayName.endsWith(".jpg"))

        val compressedPdf = PdfCompressTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(imgPdfUri), options = mapOf("quality" to "50", "dpi" to "72"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(compressedPdf.files.first().filePath).length() > 100)
        PDDocument.load(File(compressedPdf.files.first().filePath)).use { doc ->
            assertEquals(2, doc.numberOfPages)
        }
    }

    @Test
    fun zeroByteAndCorruptPdfsReturnExactErrors() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val init = PdfBoxInitializer(ctx)
        init.ensureReady()

        val emptyFile = File.createTempFile("empty_", ".pdf", ctx.cacheDir).apply { writeBytes(ByteArray(0)) }
        val corruptFile = File.createTempFile("corrupt_", ".pdf", ctx.cacheDir).apply {
            writeText("%PDF-1.4\nnot-a-valid-pdf-stream")
        }
        val emptyUri = "file://${emptyFile.absolutePath}"
        val corruptUri = "file://${corruptFile.absolutePath}"
        val validUri = createSamplePdf(ctx, init, "Valid Page")

        assertEquals(
            ToolExecutionResult.Error("PDF file is empty (0 bytes)"),
            PdfExtractTextTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(emptyUri)))
        )
        assertEquals(
            ToolExecutionResult.Error("PDF file is empty (0 bytes)"),
            PdfToImagesTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(emptyUri)))
        )
        assertEquals(
            ToolExecutionResult.Error("PDF file is empty (0 bytes)"),
            PdfPageCountTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(emptyUri)))
        )
        assertEquals(
            ToolExecutionResult.Error("PDF file #2 is empty (0 bytes)"),
            PdfMergeTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(validUri, emptyUri)))
        )

        val corruptExtract = PdfExtractTextTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(corruptUri)))
        assertTrue(corruptExtract is ToolExecutionResult.Error)
        assertTrue((corruptExtract as ToolExecutionResult.Error).message.startsWith("Invalid or corrupted PDF file:"))

        val corruptMerge = PdfMergeTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(validUri, corruptUri)))
        assertTrue(corruptMerge is ToolExecutionResult.Error)
        assertTrue((corruptMerge as ToolExecutionResult.Error).message.startsWith("Invalid or corrupted PDF file:"))

        val corruptImages = PdfToImagesTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(corruptUri)))
        assertTrue(corruptImages is ToolExecutionResult.Error)
        assertTrue((corruptImages as ToolExecutionResult.Error).message.startsWith("Invalid or corrupted PDF file:"))

        val missingPdfUri = "file://${File(ctx.cacheDir, "missing_doc_999.pdf").absolutePath}"
        val missingPdfErr = PdfExtractTextTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(missingPdfUri)))
        assertTrue(missingPdfErr is ToolExecutionResult.Error)
        assertTrue((missingPdfErr as ToolExecutionResult.Error).message.startsWith("Unable to open PDF file:"))

        val missingImgUri = "file://${File(ctx.cacheDir, "missing_img_999.png").absolutePath}"
        val missingImgPdfErr = ImagesToPdfTool(ctx, saf).execute(ToolExecutionRequest(inputUris = listOf(missingImgUri)))
        assertTrue(missingImgPdfErr is ToolExecutionResult.Error)
        assertTrue(!(missingImgPdfErr as ToolExecutionResult.Error).message.contains("corrupted PDF"))
    }

    @Test
    fun encryptedPdfsAreHandledCleanly() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val init = PdfBoxInitializer(ctx)
        init.ensureReady()

        val userLockedFile = File.createTempFile("locked_user_", ".pdf", ctx.cacheDir)
        PDDocument().use { doc ->
            doc.addPage(PDPage())
            doc.protect(StandardProtectionPolicy("owner123", "user123", AccessPermission()))
            doc.save(userLockedFile)
        }
        val lockedUri = "file://${userLockedFile.absolutePath}"
        val expectedLockedErr = ToolExecutionResult.Error("PDF is encrypted / password-protected and cannot be processed")

        assertEquals(expectedLockedErr, PdfExtractTextTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(lockedUri))))
        assertEquals(expectedLockedErr, PdfSplitTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(lockedUri))))
        assertEquals(expectedLockedErr, PdfRotateTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(lockedUri))))
        assertEquals(expectedLockedErr, PdfToImagesTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(lockedUri))))
        assertEquals(expectedLockedErr, PdfPageCountTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(lockedUri))))

        val ownerLockedFile = File.createTempFile("locked_owner_", ".pdf", ctx.cacheDir)
        PDDocument().use { doc ->
            doc.addPage(PDPage())
            val perms = AccessPermission().apply { setCanModify(false) }
            doc.protect(StandardProtectionPolicy("owner123", "", perms))
            doc.save(ownerLockedFile)
        }
        val ownerLockedUri = "file://${ownerLockedFile.absolutePath}"
        val meta = PdfMetadataTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(ownerLockedUri))) as ToolExecutionResult.TextOutput
        assertTrue(meta.text.contains("Encrypted: true"))

        val expectedModifyErr = ToolExecutionResult.Error("PDF is encrypted and restricts modifications")
        assertEquals(expectedModifyErr, PdfRotateTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(ownerLockedUri))))
        assertEquals(expectedModifyErr, PdfWatermarkTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(ownerLockedUri))))
        assertEquals(
            expectedModifyErr,
            PdfMetadataTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(ownerLockedUri), options = mapOf("strip" to "true")))
        )
    }

    @Test
    fun outOfRangeAndMalformedPageSpecsAndZeroPagePdfErrors() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val init = PdfBoxInitializer(ctx)
        init.ensureReady()

        val p1 = createSamplePdf(ctx, init, "Page 1")
        val p2 = createSamplePdf(ctx, init, "Page 2")
        val merged = PdfMergeTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(p1, p2))) as ToolExecutionResult.FileOutput
        val twoPageUri = "file://${merged.files.first().filePath}"

        assertEquals(
            ToolExecutionResult.Error("Page 5 is out of range for 2-page PDF"),
            PdfSplitTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("mode" to "Extract Range", "range" to "5"))
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Page range '1-1000000000' is out of range for 2-page PDF"),
            PdfSplitTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("mode" to "Extract Range", "range" to "1-1000000000"))
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Invalid page range '-1' for 2-page PDF"),
            PdfSplitTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("mode" to "Extract Range", "range" to "-1"))
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Page 3 is out of range for 2-page PDF"),
            PdfReorderTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("order" to "2,3"))
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Page 4 is out of range for 2-page PDF"),
            PdfDeletePagesTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("pages" to "4"))
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Cannot delete all pages of the PDF"),
            PdfDeletePagesTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("pages" to "1-2"))
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Rotation angle must be a multiple of 90°"),
            PdfRotateTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("degrees" to "45"))
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Watermark text contains characters not supported by standard PDF font"),
            PdfWatermarkTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("text" to "Snowman \u2603"))
            )
        )

        val zeroPageFile = File.createTempFile("zero_pages_", ".pdf", ctx.cacheDir)
        PDDocument().use { it.save(zeroPageFile) }
        val zeroPageUri = "file://${zeroPageFile.absolutePath}"
        assertEquals(
            ToolExecutionResult.Error("PDF has no pages"),
            PdfSplitTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(zeroPageUri)))
        )
        assertEquals(
            ToolExecutionResult.Error("PDF has no pages"),
            PdfRotateTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(zeroPageUri)))
        )
        assertEquals(
            ToolExecutionResult.Error("PDF has no pages"),
            PdfCompressTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(zeroPageUri)))
        )
        assertEquals(
            ToolExecutionResult.Error("Add at least 2 PDF files to merge"),
            PdfMergeTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(p1)))
        )
        assertEquals(
            ToolExecutionResult.Error("Enter watermark text"),
            PdfWatermarkTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(twoPageUri), options = mapOf("text" to "   ")))
        )
    }

    @Test
    fun metadataStripAndCancellationCleanup() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val init = PdfBoxInitializer(ctx)
        init.ensureReady()
        saf.clearAllCachedFiles()

        val metaFile = File.createTempFile("meta_src_", ".pdf", ctx.cacheDir)
        PDDocument().use { doc ->
            doc.addPage(PDPage())
            doc.documentInformation.title = "Secret Title"
            doc.documentInformation.author = "Alice"
            doc.documentInformation.subject = "Confidential"
            doc.save(metaFile)
        }
        val metaUri = "file://${metaFile.absolutePath}"
        val inspected = PdfMetadataTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(metaUri))
        ) as ToolExecutionResult.TextOutput
        assertTrue(inspected.text.contains("Secret Title"))

        val stripped = PdfMetadataTool(saf, init).execute(
            ToolExecutionRequest(inputUris = listOf(metaUri), options = mapOf("strip" to "true"))
        ) as ToolExecutionResult.FileOutput
        PDDocument.load(File(stripped.files.first().filePath)).use { doc ->
            assertNull(doc.documentInformation.title)
            assertNull(doc.documentInformation.author)
            assertNull(doc.documentInformation.subject)
        }

        saf.clearAllCachedFiles()
        val imgUri = createSampleImage(ctx)
        val imgPdf = ImagesToPdfTool(ctx, saf).execute(
            ToolExecutionRequest(inputUris = listOf(imgUri, imgUri))
        ) as ToolExecutionResult.FileOutput
        val imgPdfUri = "file://${imgPdf.files.first().filePath}"
        saf.clearWorkTempFiles()

        // Cancel mid-PDF-to-images: CancellationException must propagate and partial outputs/temps must be cleaned up
        try {
            PdfToImagesTool(saf, init).execute(
                ToolExecutionRequest(inputUris = listOf(imgPdfUri), options = mapOf("format" to "PNG", "dpi" to "72"))
            ) { _, _ ->
                throw CancellationException("cancelled")
            }
            fail("Expected CancellationException to propagate")
        } catch (_: CancellationException) {
            // Expected
        }
        assertEquals(0, saf.workspaceTempDir().listFiles().orEmpty().size)
        assertTrue(saf.outputExportDir().listFiles().orEmpty().none { it.name.startsWith("page_") })

        // Cancel mid-merge: CancellationException must propagate and merged.pdf / temp files must be deleted
        val p1 = createSamplePdf(ctx, init, "One")
        val p2 = createSamplePdf(ctx, init, "Two")
        try {
            PdfMergeTool(saf, init).execute(ToolExecutionRequest(inputUris = listOf(p1, p2))) { _, _ ->
                throw CancellationException("cancelled")
            }
            fail("Expected CancellationException to propagate")
        } catch (_: CancellationException) {
            // Expected
        }
        assertEquals(0, saf.workspaceTempDir().listFiles().orEmpty().size)
        assertTrue(saf.outputExportDir().listFiles().orEmpty().none { it.name.startsWith("merged") })
    }
}
