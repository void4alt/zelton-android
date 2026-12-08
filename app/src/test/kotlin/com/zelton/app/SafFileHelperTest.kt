package com.zelton.app

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
class SafFileHelperTest {

    private lateinit var ctx: Context
    private lateinit var saf: SafFileHelper
    private val extraFiles = mutableListOf<File>()

    @Before
    fun setup() {
        ctx = ApplicationProvider.getApplicationContext()
        saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()
    }

    @After
    fun teardown() {
        saf.clearAllCachedFiles()
        extraFiles.forEach { it.delete() }
    }

    @Test
    fun readBytesEnforcesMaxBytesLimitAndReadsUtf8Text() {
        val smallFile = File.createTempFile("saf_small_", ".txt", ctx.cacheDir).apply {
            writeText("hello zelton", Charsets.UTF_8)
        }.also { extraFiles.add(it) }

        val uri = "file://${smallFile.absolutePath}"
        assertEquals("hello zelton", saf.readText(uri))
        assertEquals(12, saf.readBytes(uri, maxBytes = 64L).size)

        val meta = saf.inspectUri(uri)
        assertEquals(smallFile.name, meta.displayName)
        assertEquals("txt", meta.extension)
        assertEquals(12L, meta.sizeBytes)

        assertThrows(IllegalArgumentException::class.java) {
            saf.readBytes(uri, maxBytes = 4L)
        }
    }

    @Test
    fun clearWorkTempFilesPreservesExportsWhileClearAllWipesBoth() {
        val srcFile = File.createTempFile("saf_src_", ".bin", ctx.cacheDir).apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }.also { extraFiles.add(it) }

        val copiedTemp = saf.copyUriToTempFile("file://${srcFile.absolutePath}", prefix = "work_")
        val exportFile = saf.createOutputFile("report.txt").apply {
            writeText("exported", Charsets.UTF_8)
        }

        assertTrue(copiedTemp.exists())
        assertEquals(saf.workspaceTempDir().absolutePath, copiedTemp.parentFile?.absolutePath)
        assertTrue(exportFile.exists())
        assertEquals(saf.outputExportDir().absolutePath, exportFile.parentFile?.absolutePath)
        assertTrue(saf.cacheUsageBytes() >= 12L)

        saf.clearWorkTempFiles()
        assertFalse(copiedTemp.exists())
        assertTrue(exportFile.exists())
        assertTrue(saf.cacheUsageBytes() >= 8L)

        saf.clearAllCachedFiles()
        assertFalse(exportFile.exists())
        assertEquals(0L, saf.cacheUsageBytes())
    }

    @Test
    fun writeToSafUriAndMissingInputThrowCleanly() {
        val outTarget = File(ctx.cacheDir, "saf_out_target.txt").also { extraFiles.add(it) }
        saf.writeTextToSafUri("payload", "file://${outTarget.absolutePath}")
        assertEquals("payload", outTarget.readText(Charsets.UTF_8))

        assertThrows(Exception::class.java) {
            saf.readBytes("file:///nonexistent/zelton_missing_input.bin")
        }
        val failingUri = Uri.parse("content://com.zelton.test/failing_out.txt")
        Shadows.shadowOf(ctx.contentResolver).registerOutputStream(
            failingUri,
            object : OutputStream() {
                override fun write(b: Int) {
                    throw IOException("Simulated write failure")
                }
            }
        )
        assertThrows(IOException::class.java) {
            saf.writeTextToSafUri("payload", failingUri.toString())
        }
    }

    @Test
    fun readBytesStopsStreamingOversizedInputBeforeReadingPastLimit() {
        val uri = Uri.parse("content://com.zelton.test/unbounded_stream.bin")
        var bytesRead = 0L
        var closed = false
        val maxBytes = 10_000L

        val endlessStream = object : InputStream() {
            override fun read(): Int {
                bytesRead++
                return 0x5A
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val count = minOf(len, 4096)
                b.fill(0x5A, off, off + count)
                bytesRead += count
                return count
            }

            override fun close() {
                closed = true
            }
        }
        Shadows.shadowOf(ctx.contentResolver).registerInputStream(uri, endlessStream)

        assertThrows(IllegalArgumentException::class.java) {
            saf.readBytes(uri.toString(), maxBytes = maxBytes)
        }
        assertTrue("Expected stream to stop early, read $bytesRead bytes", bytesRead <= maxBytes + 8192L)
        assertTrue("Expected stream to be closed on rejection", closed)
    }

    @Test
    fun readBytesHandlesZeroAndNegativeMaxBytes() {
        val emptyUri = Uri.parse("content://com.zelton.test/empty.bin")
        Shadows.shadowOf(ctx.contentResolver).registerInputStream(emptyUri, ByteArrayInputStream(ByteArray(0)))
        assertEquals(0, saf.readBytes(emptyUri.toString(), maxBytes = 0L).size)

        val oneByteUri = Uri.parse("content://com.zelton.test/one_byte.bin")
        Shadows.shadowOf(ctx.contentResolver).registerInputStream(oneByteUri, ByteArrayInputStream(byteArrayOf(42)))
        assertThrows(IllegalArgumentException::class.java) {
            saf.readBytes(oneByteUri.toString(), maxBytes = 0L)
        }

        assertThrows(IllegalArgumentException::class.java) {
            saf.readBytes(emptyUri.toString(), maxBytes = -1L)
        }
    }
}
