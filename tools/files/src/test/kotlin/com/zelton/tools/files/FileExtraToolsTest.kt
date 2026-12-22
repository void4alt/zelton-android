package com.zelton.tools.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun batchQrImageReaderSupportsRotationFallbackAndStructuredOutput() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val qrFile = File(ctx.cacheDir, "batch_qr.png")
        val rotBarcodeFile = File(ctx.cacheDir, "batch_rot_128.png")
        val blankFile = File(ctx.cacheDir, "batch_blank.png")
        try {
            assertEquals("qr_batch_reader_studio", FileDescriptors.qrReader.specialUiKey)

            val qrPayload = "WIFI:T:WPA;S:ZeltonHive;P:honey123;;"
            val qrMatrix = QRCodeWriter().encode(qrPayload, BarcodeFormat.QR_CODE, 220, 220)
            val qrBmp = Bitmap.createBitmap(220, 220, Bitmap.Config.ARGB_8888)
            for (y in 0 until 220) {
                for (x in 0 until 220) {
                    qrBmp.setPixel(x, y, if (qrMatrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            qrFile.outputStream().use { qrBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            qrBmp.recycle()

            val barPayload = "ZELTON-BATCH-270"
            val c128 = MultiFormatWriter().encode(barPayload, BarcodeFormat.CODE_128, 300, 96)
            val rotBmp = Bitmap.createBitmap(96, 300, Bitmap.Config.ARGB_8888)
            for (y in 0 until c128.height) {
                for (x in 0 until c128.width) {
                    rotBmp.setPixel(y, c128.width - 1 - x, if (c128.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            rotBarcodeFile.outputStream().use { rotBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            rotBmp.recycle()

            val blankBmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
            blankFile.outputStream().use { blankBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            blankBmp.recycle()

            val res = BatchQrImageReaderTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(
                        Uri.fromFile(qrFile).toString(),
                        Uri.fromFile(rotBarcodeFile).toString(),
                        Uri.fromFile(blankFile).toString()
                    )
                )
            ) as ToolExecutionResult.TextOutput

            assertTrue(res.stats.any { it.label == "Decoded" && it.value == "2/3" })
            val json = JSONArray(res.secondaryPreview)
            assertEquals(3, json.length())

            val item0 = json.getJSONObject(0)
            assertTrue(item0.getBoolean("success"))
            assertEquals("QR_CODE", item0.getString("format"))
            assertEquals(qrPayload, item0.getString("text"))

            val item1 = json.getJSONObject(1)
            assertTrue(item1.getBoolean("success"))
            assertEquals("CODE_128", item1.getString("format"))
            assertEquals(barPayload, item1.getString("text"))

            val item2 = json.getJSONObject(2)
            assertFalse(item2.getBoolean("success"))
        } finally {
            qrFile.delete()
            rotBarcodeFile.delete()
            blankFile.delete()
            saf.clearAllCachedFiles()
        }
    }
}
