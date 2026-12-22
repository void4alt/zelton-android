package com.zelton.tools.gps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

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

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun burnLocationStampDrawsBottomBannerAndPreservesVerifiedExif() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val jpgFile = File(ctx.cacheDir, "gps_stamp_input.jpg")
        try {
            val baseColor = Color.rgb(60, 70, 80)
            val srcBmp = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(baseColor) }
            jpgFile.outputStream().use { srcBmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            srcBmp.recycle()

            val outcome = GpsExifEngine.writeOrStripGps(
                saf = saf,
                inputUri = Uri.fromFile(jpgFile).toString(),
                latitude = 18.5308,
                longitude = 73.8475,
                altitudeMeters = 560.0,
                dateTimeOriginal = "2026:12:21 14:30:00",
                placeNote = "Shivajinagar, Pune, India",
                stripGps = false,
                convertNonJpeg = true,
                burnLocationStamp = true,
                stampTheme = "dark",
                mapLayer = "offline",
                offlineOnlyMode = true,
                accuracyMeters = 8f,
                showMiniMap = true,
                showCoords = true,
                showTimestamp = true
            )

            val outFile = File(outcome.outputFile.filePath)
            assertTrue(outFile.exists() && outFile.length() > 0L)

            val exif = ExifInterface(outFile.absolutePath)
            val coords = exif.latLong
            assertNotNull(coords)
            assertEquals(18.5308, coords!![0], 0.001)
            assertEquals(73.8475, coords[1], 0.001)
            assertEquals("Shivajinagar, Pune, India", exif.getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION))

            val outBmp = BitmapFactory.decodeFile(outFile.absolutePath)
            assertNotNull(outBmp)
            assertEquals(600, outBmp!!.width)
            assertEquals(400, outBmp.height)

            val (headline, addr) = GpsStampRenderer.splitHeadlineAndAddress(
                "Hadimba Temple Rd, Old Manali, Manali, Himachal Pradesh 175131, India",
                32.2396,
                77.1887
            )
            assertEquals("Manali, Himachal Pradesh, India", headline)
            assertTrue(addr.contains("Hadimba Temple Rd"))

            val startY = (outBmp.height * 75) / 100
            var changedPixels = 0
            var totalBottomPixels = 0
            for (y in startY until outBmp.height) {
                for (x in 0 until outBmp.width) {
                    totalBottomPixels++
                    val px = outBmp.getPixel(x, y)
                    val dr = abs(Color.red(px) - Color.red(baseColor))
                    val dg = abs(Color.green(px) - Color.green(baseColor))
                    val db = abs(Color.blue(px) - Color.blue(baseColor))
                    if (dr + dg + db > 35) changedPixels++
                }
            }
            outBmp.recycle()
            assertTrue(
                "Expected bottom 25% banner pixels to differ significantly (changed=$changedPixels/$totalBottomPixels)",
                changedPixels > totalBottomPixels / 3
            )
        } finally {
            jpgFile.delete()
            saf.clearAllCachedFiles()
        }
    }
}
