package com.zelton.tools.files

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
class FileExtraToolsTest {

    @Test
    fun sha256VerifierDuplicatesMagicBytesZipBundleAndTokensWork() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val f1 = File(ctx.cacheDir, "dup1.pdf").apply { writeBytes("%PDF-1.4\nhello".toByteArray()) }
        val f2 = File(ctx.cacheDir, "dup2.pdf").apply { writeBytes("%PDF-1.4\nhello".toByteArray()) }
        val spoofed = File(ctx.cacheDir, "fake_photo.jpg").apply { writeBytes("%PDF-1.4\ntrick".toByteArray()) }
        try {
            assertEquals(7, FileDescriptors.all.size)
            val expectedSha = MessageDigest.getInstance("SHA-256")
                .digest(f1.readBytes()).joinToString("") { "%02x".format(it) }

            val okVerify = Sha256FileVerifierTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(Uri.fromFile(f1).toString()),
                    options = mapOf("algorithm" to "SHA-256", "expectedHash" to expectedSha)
                )
            ) as ToolExecutionResult.TextOutput
            assertTrue(okVerify.text.contains("MATCH —"))

            val badVerify = Sha256FileVerifierTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(Uri.fromFile(f1).toString()),
                    options = mapOf("algorithm" to "SHA-256", "expectedHash" to "0000")
                )
            ) as ToolExecutionResult.TextOutput
            assertTrue(badVerify.text.contains("MISMATCH"))

            val dups = FileDuplicateFinderTool(saf).execute(
                ToolExecutionRequest(inputUris = listOf(Uri.fromFile(f1).toString(), Uri.fromFile(f2).toString()))
            ) as ToolExecutionResult.TextOutput
            assertTrue(dups.text.contains("Duplicate Groups: 1"))

            val magic = FileTypeDetectorTool(saf).execute(
                ToolExecutionRequest(inputUris = listOf(Uri.fromFile(spoofed).toString()))
            ) as ToolExecutionResult.TextOutput
            assertTrue(magic.text.contains("PDF Document"))
            assertTrue(magic.text.contains("WARNING"))

            // Test SafFileHelper Download All as ZIP helper
            val zip = saf.createZipArchiveFromGeneratedFiles(
                listOf(
                    GeneratedFile(f1.absolutePath, f1.name, "application/pdf", f1.length()),
                    GeneratedFile(f2.absolutePath, f2.name, "application/pdf", f2.length())
                ),
                "batch_test.zip"
            )
            assertTrue(File(zip.filePath).length() > 30L)

            val tokens = SecureTokenGeneratorTool().execute(
                ToolExecutionRequest(options = mapOf("format" to "Hexadecimal", "bytesOrLen" to "32", "count" to "3"))
            ) as ToolExecutionResult.TextOutput
            assertEquals(3, tokens.text.lines().size)
        } finally {
            f1.delete()
            f2.delete()
            spoofed.delete()
            saf.clearAllCachedFiles()
        }
    }
}
