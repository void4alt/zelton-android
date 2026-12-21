package com.zelton.tools.gps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class GpsToolsTest {

    @Test
    fun exifGpsWriteReadBackAndStripWorkWithJpegAndWarnOnPng() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val jpgFile = File(ctx.cacheDir, "gps_sample.jpg")
        val pngFile = File(ctx.cacheDir, "gps_sample.png")
        try {
            val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.DKGRAY) }
            jpgFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            pngFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()

            // 1. Write GPS to JPEG and verify read-back
            val liveRes = GpsGeotagLiveTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(Uri.fromFile(jpgFile).toString()),
                    options = mapOf("latitude" to "18.5204", "longitude" to "73.8567", "altitude" to "560")
                )
            )
            assertTrue(liveRes is ToolExecutionResult.FileOutput)
            val taggedPath = (liveRes as ToolExecutionResult.FileOutput).files.first().filePath
            val readExif = ExifInterface(taggedPath)
            val coords = readExif.latLong!!
            assertEquals(18.5204, coords[0], 0.001)
            assertEquals(73.8567, coords[1], 0.001)

            // 2. Strip GPS tags and verify read-back is null
            val strippedRes = GpsGeotagCustomTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(Uri.fromFile(File(taggedPath)).toString()),
                    options = mapOf("stripGps" to "true")
                )
            ) as ToolExecutionResult.FileOutput
            val strippedExif = ExifInterface(strippedRes.files.first().filePath)
            assertNull(strippedExif.latLong)

            // 3. PNG without convertNonJpeg must return clear format limitation error
            val pngStrictErr = GpsGeotagCustomTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(Uri.fromFile(pngFile).toString()),
                    options = mapOf("latitude" to "19.0760", "longitude" to "72.8777", "convertNonJpeg" to "false")
                )
            )
            assertTrue(pngStrictErr is ToolExecutionResult.Error)
            assertTrue((pngStrictErr as ToolExecutionResult.Error).message.contains("JPEG"))

            // 4. PNG with convertNonJpeg=true embeds verified EXIF GPS cleanly
            val pngConverted = GpsGeotagCustomTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(Uri.fromFile(pngFile).toString()),
                    options = mapOf("latitude" to "19.0760", "longitude" to "72.8777", "convertNonJpeg" to "true")
                )
            ) as ToolExecutionResult.FileOutput
            val convCoords = ExifInterface(pngConverted.files.first().filePath).latLong!!
            assertEquals(19.0760, convCoords[0], 0.001)
            assertEquals(72.8777, convCoords[1], 0.001)
        } finally {
            jpgFile.delete()
            pngFile.delete()
            saf.clearAllCachedFiles()
        }
    }

    @Test
    fun geodesyCoordConvertDistanceAndLocationQrWork() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        try {
            val conv = GpsCoordConvertTool().execute(
                ToolExecutionRequest(textInput = "18.5204, 73.8567")
            ) as ToolExecutionResult.TextOutput
            assertTrue(conv.text.contains("Zone 43N"))
            assertTrue(conv.text.contains("18° 31'"))

            val dist = GpsDistanceTool().execute(
                ToolExecutionRequest(
                    textInput = "19.0760, 72.8777",
                    options = mapOf("destination" to "18.5204, 73.8567")
                )
            ) as ToolExecutionResult.TextOutput
            val km = GpsGeodesy.haversineKm(19.0760, 72.8777, 18.5204, 73.8567)
            assertTrue(km in 115.0..125.0)
            assertTrue(dist.text.contains("Kilometers:"))

            val qr = GpsLocationQrTool(saf).execute(
                ToolExecutionRequest(textInput = "18.5204, 73.8567")
            ) as ToolExecutionResult.FileOutput
            assertTrue(File(qr.files.first().filePath).length() > 100L)
        } finally {
            saf.clearAllCachedFiles()
        }
    }
}
