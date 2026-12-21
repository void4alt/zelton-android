package com.zelton.tools.documents

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.tools.pdf.PdfBoxInitializer
import com.zelton.tools.pdf.PdfProtectTool
import com.zelton.tools.pdf.PdfTextSearchTool
import com.zelton.tools.pdf.PdfUnlockTool
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DocumentToolsTest {

    @Test
    fun docxPdfRoundTripAndCitationsWork(): Unit = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val pdfInit = PdfBoxInitializer(ctx)
        try {
            val docxFile = File(ctx.cacheDir, "sample_test.docx")
            OoxmlDocxCodec.writeDocx(
                listOf(
                    DocxParagraph("Zelton Architecture", isHeading = true),
                    DocxParagraph("Local offline Android utilities.")
                ),
                docxFile
            )
            val parsed = docxFile.inputStream().use { OoxmlDocxCodec.extractParagraphs(it) }
            assertEquals(2, parsed.size)
            assertEquals("Zelton Architecture", parsed[0].text)

            val pdfRes = DocxToPdfTool(saf, pdfInit).execute(
                ToolExecutionRequest(inputUris = listOf(Uri.fromFile(docxFile).toString()))
            )
            assertTrue(pdfRes is ToolExecutionResult.FileOutput)
            val pdfFile = File((pdfRes as ToolExecutionResult.FileOutput).files.first().filePath)
            assertTrue(pdfFile.exists() && pdfFile.length() > 0L)

            val citeRes = CitationGeneratorTool().execute(
                ToolExecutionRequest(
                    options = mapOf(
                        "style" to "All Styles",
                        "sourceType" to "Journal Article",
                        "author" to "Knuth, Donald",
                        "title" to "Literate Programming",
                        "container" to "Comput. J.",
                        "year" to "1984"
                    )
                )
            ) as ToolExecutionResult.TextOutput
            assertTrue(citeRes.text.contains("[APA 7]"))
            assertTrue(citeRes.text.contains("[IEEE]"))

            docxFile.delete()
            Unit
        } finally {
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun pdfProtectAndUnlockRejectWrongPasswordAndRecoverWithRightPassword(): Unit = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val pdfInit = PdfBoxInitializer(ctx)
        try {
            val pdfFile = File(ctx.cacheDir, "plain_test.pdf")
            pdfInit.ensureReady()
            renderParagraphsToPdf(
                listOf(DocxParagraph("Confidential Student Report")),
                pdfFile
            )
            val plainUri = Uri.fromFile(pdfFile).toString()

            val searchRes = PdfTextSearchTool(saf, pdfInit).execute(
                ToolExecutionRequest(inputUris = listOf(plainUri), options = mapOf("query" to "Confidential"))
            ) as ToolExecutionResult.TextOutput
            assertTrue(searchRes.text.contains("Page 1:"))

            val protectedRes = PdfProtectTool(saf, pdfInit).execute(
                ToolExecutionRequest(inputUris = listOf(plainUri), options = mapOf("password" to "secret99"))
            ) as ToolExecutionResult.FileOutput
            val protUri = Uri.fromFile(File(protectedRes.files.first().filePath)).toString()

            val wrongUnlock = PdfUnlockTool(saf, pdfInit).execute(
                ToolExecutionRequest(inputUris = listOf(protUri), options = mapOf("password" to "wrong"))
            )
            assertTrue(wrongUnlock is ToolExecutionResult.Error)

            val rightUnlock = PdfUnlockTool(saf, pdfInit).execute(
                ToolExecutionRequest(inputUris = listOf(protUri), options = mapOf("password" to "secret99"))
            )
            assertTrue(rightUnlock is ToolExecutionResult.FileOutput)

            pdfFile.delete()
            Unit
        } finally {
            saf.clearAllCachedFiles()
        }
    }
}
