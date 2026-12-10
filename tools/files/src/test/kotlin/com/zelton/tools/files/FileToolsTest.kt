package com.zelton.tools.files

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class FileToolsTest {

    @Test
    fun zipCreateExtractAndDuplicateNameDisambiguationWork() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        val dirA = File(ctx.cacheDir, "zip_a").apply { mkdirs() }
        val dirB = File(ctx.cacheDir, "zip_b").apply { mkdirs() }
        val f1 = File(dirA, "note.txt").apply { writeText("first note") }
        val f2 = File(dirB, "note.txt").apply { writeText("second note") }
        try {
            val zipped = ZipArchiveTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf("file://${f1.absolutePath}", "file://${f2.absolutePath}"),
                    options = mapOf("mode" to "Create ZIP")
                )
            ) as ToolExecutionResult.FileOutput
            val zipUri = "file://${zipped.files.first().filePath}"

            val extracted = ZipArchiveTool(saf).execute(
                ToolExecutionRequest(inputUris = listOf(zipUri), options = mapOf("mode" to "Extract ZIP"))
            ) as ToolExecutionResult.FileOutput
            assertEquals(2, extracted.files.size)
            val contents = extracted.files.map { File(it.filePath).readText() }.toSet()
            assertEquals(setOf("first note", "second note"), contents)
            assertEquals(2, extracted.files.map { it.filePath }.toSet().size)
        } finally {
            dirA.deleteRecursively()
            dirB.deleteRecursively()
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun zipExtractSanitizesZipSlipAndHandlesDuplicateSubdirEntries() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        val maliciousZip = File.createTempFile("zipslip_", ".zip", ctx.cacheDir)
        val escapedTarget = File(saf.outputExportDir().parentFile, "evil.txt").apply { delete() }
        try {
            ZipOutputStream(maliciousZip.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("../../evil.txt"))
                zos.write("safe payload 1".toByteArray())
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("sub/a/dup.txt"))
                zos.write("dup A".toByteArray())
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("sub/b/dup.txt"))
                zos.write("dup B".toByteArray())
                zos.closeEntry()
            }

            val extracted = ZipArchiveTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf("file://${maliciousZip.absolutePath}"),
                    options = mapOf("mode" to "Extract ZIP")
                )
            ) as ToolExecutionResult.FileOutput
            assertEquals(3, extracted.files.size)
            assertFalse(escapedTarget.exists())
            extracted.files.forEach { gf ->
                assertEquals(saf.outputExportDir().canonicalPath, File(gf.filePath).parentFile?.canonicalPath)
                assertEquals("text/plain", gf.mimeType)
            }
            assertTrue(extracted.files.any { it.relativePath == "sub/a/dup.txt" })
            assertTrue(extracted.files.any { it.relativePath == "sub/b/dup.txt" })
            assertTrue(extracted.files.any { it.relativePath == "evil.txt" })
            assertEquals(
                setOf("safe payload 1", "dup A", "dup B"),
                extracted.files.map { File(it.filePath).readText() }.toSet()
            )
        } finally {
            maliciousZip.delete()
            escapedTarget.delete()
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun zipExtractRejectsEntryCountAndSizeBombsAndCleansPartialFiles() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        // 1. Entry count > 500
        val manyEntriesZip = File.createTempFile("many_entries_", ".zip", ctx.cacheDir)
        // 2. Single entry > 32 MB (compressed zeros -> tiny zip)
        val oversizedEntryZip = File.createTempFile("oversized_entry_", ".zip", ctx.cacheDir)
        try {
            ZipOutputStream(manyEntriesZip.outputStream()).use { zos ->
                for (i in 0 until ZipArchiveTool.MAX_ZIP_ENTRIES + 5) {
                    zos.putNextEntry(ZipEntry("f_$i.txt"))
                    zos.write("x".toByteArray())
                    zos.closeEntry()
                }
            }
            val manyRes = ZipArchiveTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf("file://${manyEntriesZip.absolutePath}"),
                    options = mapOf("mode" to "Extract ZIP")
                )
            )
            assertTrue(manyRes is ToolExecutionResult.Error)
            assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)

            ZipOutputStream(oversizedEntryZip.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("first_ok.txt"))
                zos.write("ok".toByteArray())
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("bomb.bin"))
                val zeros = ByteArray(1024 * 1024)
                repeat(33) { zos.write(zeros) } // 33 MB > 32 MB limit
                zos.closeEntry()
            }
            val bombRes = ZipArchiveTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf("file://${oversizedEntryZip.absolutePath}"),
                    options = mapOf("mode" to "Extract ZIP")
                )
            )
            assertTrue(bombRes is ToolExecutionResult.Error)
            assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)
        } finally {
            manyEntriesZip.delete()
            oversizedEntryZip.delete()
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun zipRejectsCorruptZipAndMissingInputUris() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        val notAZip = File.createTempFile("not_zip_", ".zip", ctx.cacheDir).apply { writeText("plain text not a zip") }
        val missingPath = File(ctx.cacheDir, "does_not_exist_999.txt")
        try {
            val tool = ZipArchiveTool(saf)
            assertTrue(tool.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
            assertTrue(
                tool.execute(
                    ToolExecutionRequest(inputUris = listOf("file://${notAZip.absolutePath}"), options = mapOf("mode" to "Extract ZIP"))
                ) is ToolExecutionResult.Error
            )
            assertTrue(
                tool.execute(
                    ToolExecutionRequest(inputUris = listOf("file://${missingPath.absolutePath}"), options = mapOf("mode" to "Create ZIP"))
                ) is ToolExecutionResult.Error
            )
            assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)
        } finally {
            notAZip.delete()
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun fileInspectorComputesExactMd5AndSha256AndHandlesMissingUri() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val tool = FileInspectorTool(saf)

        assertTrue(tool.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)
        assertTrue(tool.execute(ToolExecutionRequest(inputUris = listOf("file://${File(ctx.cacheDir, "missing_inspect.bin").absolutePath}"))) is ToolExecutionResult.Error)

        val helloFile = File.createTempFile("hello_", ".txt", ctx.cacheDir).apply { writeBytes("hello".toByteArray(Charsets.US_ASCII)) }
        try {
            val info = tool.execute(ToolExecutionRequest(inputUris = listOf("file://${helloFile.absolutePath}")))
                as ToolExecutionResult.TextOutput
            // Known MD5("hello") = 5d41402abc4b2a76b9719d911017c592
            // Known SHA-256("hello") = 2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824
            assertTrue(info.text.contains("MD5: 5d41402abc4b2a76b9719d911017c592"))
            assertTrue(info.text.contains("SHA-256: 2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824"))
            assertTrue(info.text.contains("(5 bytes)"))
            assertEquals(2, FileDescriptors.all.size)
        } finally {
            helloFile.delete()
        }
    }
}
