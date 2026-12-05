package com.zelton.tools.files

import android.content.Context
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
class FileToolsTest {
    @Test
    fun zipCreateExtractAndInspectorHashWork() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val f1 = File.createTempFile("sample_", ".txt", ctx.cacheDir).apply { writeText("hello zelton") }
        val uri1 = "file://${f1.absolutePath}"

        val zipped = ZipArchiveTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri1), options = mapOf("mode" to "Create ZIP"))
        ) as ToolExecutionResult.FileOutput
        val zipUri = "file://${zipped.files.first().filePath}"

        val extracted = ZipArchiveTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(zipUri), options = mapOf("mode" to "Extract ZIP"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(1, extracted.files.size)
        assertEquals("hello zelton", File(extracted.files.first().filePath).readText())

        val info = FileInspectorTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri1))) as ToolExecutionResult.TextOutput
        assertTrue(info.text.contains("SHA-256:"))
    }
}
