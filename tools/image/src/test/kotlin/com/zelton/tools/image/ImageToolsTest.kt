package com.zelton.tools.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.core.media.GifCodec
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ImageToolsTest {
    private fun createTempPng(context: Context, w: Int = 64, h: Int = 48, color: Int = Color.BLUE): String {
        val f = File.createTempFile("test_img_", ".png", context.cacheDir)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return "file://${f.absolutePath}"
    }

    private fun createTempBytes(context: Context, suffix: String, bytes: ByteArray): String {
        val f = File.createTempFile("test_raw_", suffix, context.cacheDir)
        f.writeBytes(bytes)
        return "file://${f.absolutePath}"
    }

    @Test
    fun allImageToolsExecuteOnRealBitmaps() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val uri = createTempPng(ctx, 100, 50, Color.rgb(200, 40, 20))

        val compressed = ImageCompressTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("format" to "JPEG", "quality" to "60"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(compressed.files.first().filePath).length() > 0)

        val converted = ImageConvertTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("format" to "WEBP"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(converted.files.first().displayName.endsWith(".webp"))

        val resized = ImageResizeTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("width" to "50", "keepAspect" to "true"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(resized.stats.any { it.value == "50×25" })

        val croppedSquare = ImageCropTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("ratio" to "1:1 Square"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(croppedSquare.stats.any { it.value == "50×50" })
        val cropped43 = ImageCropTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("ratio" to "4:3"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(cropped43.stats.any { it.value == "67×50" })
        val croppedInset = ImageCropTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("ratio" to "Center Inset", "insetPct" to "10"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(croppedInset.stats.any { it.value == "80×40" })

        val rotated = ImageRotateTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("angle" to "90°"))
        ) as ToolExecutionResult.FileOutput
        val rotatedBmp = BitmapFactory.decodeFile(rotated.files.first().filePath)
        assertEquals(50, rotatedBmp.width)
        assertEquals(100, rotatedBmp.height)
        rotatedBmp.recycle()

        val splitFile = File.createTempFile("split_lr_", ".png", ctx.cacheDir)
        val splitBmp = Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888)
        for (y in 0 until 10) {
            for (x in 0 until 20) {
                splitBmp.setPixel(x, y, if (x < 10) Color.RED else Color.BLUE)
            }
        }
        splitFile.outputStream().use { splitBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        splitBmp.recycle()
        val flipped = ImageFlipTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf("file://${splitFile.absolutePath}"), options = mapOf("direction" to "Horizontal"))
        ) as ToolExecutionResult.FileOutput
        val flippedBmp = BitmapFactory.decodeFile(flipped.files.first().filePath)
        assertEquals(Color.BLUE, flippedBmp.getPixel(2, 5))
        assertEquals(Color.RED, flippedBmp.getPixel(17, 5))
        flippedBmp.recycle()
        assertTrue(
            ImageFlipTool(saf).execute(
                ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("direction" to "Both"))
            ) is ToolExecutionResult.FileOutput
        )

        val filtered = ImageFiltersTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("brightness" to "20", "contrast" to "1.2", "saturation" to "0.8"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(filtered.files.first().filePath).length() > 0)

        val gray = GrayscaleTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) as ToolExecutionResult.FileOutput
        val grayBmp = BitmapFactory.decodeFile(gray.files.first().filePath)
        val gp = grayBmp.getPixel(10, 10)
        grayBmp.recycle()
        assertTrue(kotlin.math.abs(Color.red(gp) - Color.green(gp)) <= 2)

        val sepia = SepiaTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) as ToolExecutionResult.FileOutput
        val sepiaBmp = BitmapFactory.decodeFile(sepia.files.first().filePath)
        val sp = sepiaBmp.getPixel(10, 10)
        sepiaBmp.recycle()
        assertTrue(Color.red(sp) >= Color.green(sp) && Color.green(sp) >= Color.blue(sp))

        val wm = WatermarkTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("text" to "TEST", "position" to "Center", "opacity" to "70"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(wm.files.first().filePath).length() > 0)

        assertTrue(ImageMetadataTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) is ToolExecutionResult.TextOutput)

        val colors = ColorExtractTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("count" to "4"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(colors.text.contains("#") && colors.text.contains("rgb("))

        val palette = PaletteGeneratorTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri))) as ToolExecutionResult.FileOutput
        val paletteBmp = BitmapFactory.decodeFile(palette.files.first().filePath)
        assertEquals(280, paletteBmp.height)
        assertTrue(paletteBmp.width >= 200)
        paletteBmp.recycle()

        val pix = PixelateTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("block" to "8"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(pix.files.first().filePath).length() > 0)

        val blurred = BlurTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("radius" to "4"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(blurred.files.first().filePath).length() > 0)

        val sharpened = SharpenTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("amount" to "1.0"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(sharpened.files.first().filePath).length() > 0)

        val meme = MemeGeneratorTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("topText" to "TOP", "bottomText" to "BOTTOM"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(meme.files.first().filePath).length() > 0)

        val stitchV = ScreenshotStitcherTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri, uri), options = mapOf("direction" to "Vertical"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(stitchV.stats.any { it.value == "100×100" })
        val stitchH = ScreenshotStitcherTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri, uri), options = mapOf("direction" to "Horizontal"))
        ) as ToolExecutionResult.FileOutput
        assertTrue(stitchH.stats.any { it.value == "200×50" })

        val sheet = ContactSheetTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri, uri, uri), options = mapOf("columns" to "2"))
        ) as ToolExecutionResult.FileOutput
        val sheetBmp = BitmapFactory.decodeFile(sheet.files.first().filePath)
        assertEquals(720, sheetBmp.width)
        assertEquals(720, sheetBmp.height)
        sheetBmp.recycle()

        val bgWhite = BackgroundRemovalTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(createTempPng(ctx, 20, 20, Color.WHITE)), options = mapOf("mode" to "White"))
        ) as ToolExecutionResult.FileOutput
        val bgWhiteBmp = BitmapFactory.decodeFile(bgWhite.files.first().filePath)
        assertEquals(0, Color.alpha(bgWhiteBmp.getPixel(10, 10)))
        bgWhiteBmp.recycle()

        val bgGreen = BackgroundRemovalTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(createTempPng(ctx, 20, 20, Color.GREEN)), options = mapOf("mode" to "Green Screen"))
        ) as ToolExecutionResult.FileOutput
        val bgGreenBmp = BitmapFactory.decodeFile(bgGreen.files.first().filePath)
        assertEquals(0, Color.alpha(bgGreenBmp.getPixel(10, 10)))
        bgGreenBmp.recycle()

        val pdf = ImageToPdfTool(ctx, saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri, uri))
        ) as ToolExecutionResult.FileOutput
        val pdfFile = File(pdf.files.first().filePath)
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)
        assertEquals("2", pdf.stats.first().value)
    }

    @Test
    fun zeroByteAndUnreadableImagesReturnExactErrors() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val emptyUri = createTempBytes(ctx, ".png", ByteArray(0))
        val missingUri = "file://${File(ctx.cacheDir, "does_not_exist_12345.png").absolutePath}"

        val emptyCompress = ImageCompressTool(saf).execute(ToolExecutionRequest(inputUris = listOf(emptyUri)))
        assertEquals(ToolExecutionResult.Error("Image file is empty (0 bytes)"), emptyCompress)

        val emptyMeta = ImageMetadataTool(saf).execute(ToolExecutionRequest(inputUris = listOf(emptyUri)))
        assertEquals(ToolExecutionResult.Error("Image file is empty (0 bytes)"), emptyMeta)

        val emptyPdf = ImageToPdfTool(ctx, saf).execute(ToolExecutionRequest(inputUris = listOf(emptyUri)))
        assertEquals(ToolExecutionResult.Error("Image file is empty (0 bytes)"), emptyPdf)

        val missingConvert = ImageConvertTool(saf).execute(ToolExecutionRequest(inputUris = listOf(missingUri)))
        assertTrue(missingConvert is ToolExecutionResult.Error)

        val corruptUri = createTempBytes(ctx, ".png", "not-an-image-payload".toByteArray())
        assertEquals(
            ToolExecutionResult.Error("Unsupported or corrupted image file"),
            ImageCompressTool(saf).execute(ToolExecutionRequest(inputUris = listOf(corruptUri)))
        )

        val validUri = createTempPng(ctx, 32, 32, Color.RED)
        val stitchPartialFail = ScreenshotStitcherTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(validUri, emptyUri))
        )
        assertEquals(ToolExecutionResult.Error("Image file is empty (0 bytes)"), stitchPartialFail)
    }

    @Test
    fun transparentPngConvertsToJpegWithWhiteBackground() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val f = File.createTempFile("transparent_", ".png", ctx.cacheDir)
        val bmp = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.TRANSPARENT)
        // Paint center red, leave edges transparent
        for (y in 15 until 25) {
            for (x in 15 until 25) {
                bmp.setPixel(x, y, Color.RED)
            }
        }
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        val uri = "file://${f.absolutePath}"

        val converted = ImageConvertTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("format" to "JPEG", "quality" to "95"))
        ) as ToolExecutionResult.FileOutput

        val decoded = BitmapFactory.decodeFile(converted.files.first().filePath)
        val corner = decoded.getPixel(0, 0)
        decoded.recycle()
        assertTrue("Expected white background, got rgb(${Color.red(corner)},${Color.green(corner)},${Color.blue(corner)})",
            Color.red(corner) >= 245 && Color.green(corner) >= 245 && Color.blue(corner) >= 245)

        val compressedJpg = ImageCompressTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("format" to "JPEG", "quality" to "95"))
        ) as ToolExecutionResult.FileOutput
        val decodedCompressed = BitmapFactory.decodeFile(compressedJpg.files.first().filePath)
        val compressedCorner = decodedCompressed.getPixel(0, 0)
        decodedCompressed.recycle()
        assertTrue(
            "Expected white background in compressed JPEG, got rgb(${Color.red(compressedCorner)},${Color.green(compressedCorner)},${Color.blue(compressedCorner)})",
            Color.red(compressedCorner) >= 245 && Color.green(compressedCorner) >= 245 && Color.blue(compressedCorner) >= 245
        )

        val pdfOut = ImageToPdfTool(ctx, saf).execute(
            ToolExecutionRequest(inputUris = listOf(uri))
        ) as ToolExecutionResult.FileOutput
        assertTrue(File(pdfOut.files.first().filePath).length() > 100)
    }

    @Test
    fun resizeValidationAndDownsamplingEdgeCases() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val uri = createTempPng(ctx, 160, 80, Color.GREEN)

        assertEquals(
            ToolExecutionResult.Error("Enter valid width"),
            ImageResizeTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("width" to "abc")))
        )
        assertEquals(
            ToolExecutionResult.Error("Width must be between 1 and 8192"),
            ImageResizeTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("width" to "0")))
        )
        assertEquals(
            ToolExecutionResult.Error("Height must be between 1 and 8192"),
            ImageResizeTool(saf).execute(
                ToolExecutionRequest(
                    inputUris = listOf(uri),
                    options = mapOf("width" to "100", "height" to "9000", "keepAspect" to "false")
                )
            )
        )
        assertEquals(
            ToolExecutionResult.Error("Enter watermark text"),
            WatermarkTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("text" to "   ")))
        )
        assertEquals(
            ToolExecutionResult.Error("Invalid rotation angle"),
            ImageRotateTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri), options = mapOf("angle" to "NaN")))
        )

        val (downsampled, _) = ImageEngine.decodeSafely(saf, uri, maxDimension = 64)
        assertTrue(downsampled.width <= 64 && downsampled.height <= 64)
        downsampled.recycle()

        val transparentUri = createTempPng(ctx, 16, 16, Color.TRANSPARENT)
        assertEquals(
            ToolExecutionResult.Error("No colors extracted"),
            PaletteGeneratorTool(saf).execute(ToolExecutionRequest(inputUris = listOf(transparentUri)))
        )

        assertEquals(
            ToolExecutionResult.Error("Select at least 2 images to stitch"),
            ScreenshotStitcherTool(saf).execute(ToolExecutionRequest(inputUris = listOf(uri)))
        )
        assertEquals(
            ToolExecutionResult.Error("Add one or more images"),
            ContactSheetTool(saf).execute(ToolExecutionRequest(inputUris = emptyList()))
        )
    }

    @Test
    fun exifMetadataStripAndCancellationCleanup() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        val jpg = File.createTempFile("exif_src_", ".jpg", ctx.cacheDir)
        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.CYAN)
        jpg.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bmp.recycle()
        ExifInterface(jpg).apply {
            setAttribute(ExifInterface.TAG_MAKE, "ZeltonCam")
            setAttribute(ExifInterface.TAG_MODEL, "Z-1")
            saveAttributes()
        }
        val jpgUri = "file://${jpg.absolutePath}"

        val inspected = ImageMetadataTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(jpgUri))
        ) as ToolExecutionResult.TextOutput
        assertTrue(inspected.text.contains("ZeltonCam"))

        val stripped = ImageMetadataTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(jpgUri), options = mapOf("stripExif" to "true"))
        ) as ToolExecutionResult.FileOutput
        val strippedExif = ExifInterface(stripped.files.first().filePath)
        assertEquals(null, strippedExif.getAttribute(ExifInterface.TAG_MAKE))

        saf.clearAllCachedFiles()
        val pngUri = createTempPng(ctx, 24, 24, Color.MAGENTA)
        try {
            ImageToPdfTool(ctx, saf).execute(ToolExecutionRequest(inputUris = listOf(pngUri))) { _, _ ->
                throw CancellationException("cancelled")
            }
            fail("Expected CancellationException to propagate")
        } catch (_: CancellationException) {
            // Expected
        }
        val leftoverOutputs = saf.outputExportDir().listFiles().orEmpty()
        assertFalse("Partial output file should be deleted on cancellation", leftoverOutputs.any { it.name.contains("images_to_pdf") })

        // Batch support on compress, watermark, metadata
        val batchCompress = ImageCompressTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(pngUri, jpgUri), options = mapOf("format" to "JPEG", "quality" to "70"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(2, batchCompress.files.size)

        val batchWm = WatermarkTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(pngUri, jpgUri), options = mapOf("text" to "Zelton"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(2, batchWm.files.size)

        val batchMeta = ImageMetadataTool(saf).execute(
            ToolExecutionRequest(inputUris = listOf(jpgUri, pngUri), options = mapOf("stripExif" to "true"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(2, batchMeta.files.size)
    }

    @Test
    fun imageToGifAndMemeCaptionBoxEnginesWork() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        val u1 = createTempPng(ctx, 120, 80, Color.RED)
        val u2 = createTempPng(ctx, 80, 120, Color.BLUE)
        val u3 = createTempPng(ctx, 100, 100, Color.GREEN)

        val gifTool = ImageToGifTool(saf)
        assertTrue(gifTool.execute(ToolExecutionRequest(inputUris = listOf(u1))) is ToolExecutionResult.Error)

        val gifRes = gifTool.execute(
            ToolExecutionRequest(
                inputUris = listOf(u1, u2, u3),
                options = mapOf(
                    "fps" to "5",
                    "widthPx" to "160 px",
                    "fitMode" to "Contain White",
                    "loopMode" to "Boomerang",
                    "dither" to "true",
                    "captionEnabled" to "true",
                    "captionText" to "Boomerang Slideshow",
                    "captionPosition" to "Top",
                    "captionTheme" to "White"
                )
            )
        ) as ToolExecutionResult.FileOutput
        val outGif = File(gifRes.files.first().filePath)
        assertTrue(outGif.name.endsWith("_slideshow.gif"))
        assertEquals("image/gif", gifRes.files.first().mimeType)
        val decodedFrames = GifCodec.decodeGifFrames(outGif.readBytes())
        // 3 frames in Boomerang -> 3 + 1 = 4 frames
        assertEquals(4, decodedFrames.size)
        decodedFrames.forEach { it.recycle() }

        val memeRes = MemeGeneratorTool(saf).execute(
            ToolExecutionRequest(
                inputUris = listOf(u1),
                options = mapOf(
                    "styleMode" to "White Caption Box",
                    "boxPosition" to "Top",
                    "boxTheme" to "White",
                    "topText" to "When the GIF engine ships clean"
                )
            )
        ) as ToolExecutionResult.FileOutput
        val memeBmp = BitmapFactory.decodeFile(memeRes.files.first().filePath)
        try {
            assertEquals(120, memeBmp.width)
            assertTrue("Expected White Caption Box to expand height above 80, got ${memeBmp.height}", memeBmp.height > 80)
        } finally {
            memeBmp.recycle()
        }
    }
}
