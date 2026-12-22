package com.zelton.tools.utilities

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.QRCodeWriter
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
class UtilityToolsTest {

    @Test
    fun utilityDescriptorsCountIsFifteen() {
        assertEquals(15, UtilityDescriptors.all.size)
        assertEquals(15, UtilityDescriptors.all.map { it.id }.toSet().size)
    }

    @Test
    fun unitTemperatureCurrencyPercentageWorkAndRejectEdgeCases() = runTest {
        val unitTool = UnitConverterTool()
        val unit = unitTool.execute(
            ToolExecutionRequest("1000", options = mapOf("category" to "Length (m/km/mi/ft)", "fromUnit" to "Base (m/kg/kmh/MB)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(unit.text.contains("Kilometers (km): 1"))
        assertTrue(unitTool.execute(ToolExecutionRequest("NaN")) is ToolExecutionResult.Error)
        assertTrue(unitTool.execute(ToolExecutionRequest("Infinity")) is ToolExecutionResult.Error)
        assertTrue(unitTool.execute(ToolExecutionRequest("-Infinity")) is ToolExecutionResult.Error)
        assertTrue(unitTool.execute(ToolExecutionRequest("abc")) is ToolExecutionResult.Error)

        val tempTool = TemperatureConverterTool()
        val temp = tempTool.execute(
            ToolExecutionRequest("100", options = mapOf("scale" to "Celsius (°C)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(temp.text.contains("212.00 °F"))
        assertTrue(temp.text.contains("373.15 K"))
        val absZero = tempTool.execute(
            ToolExecutionRequest("-273.15", options = mapOf("scale" to "Celsius (°C)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(absZero.text.contains("0.00 K"))
        assertTrue(tempTool.execute(ToolExecutionRequest("-300", options = mapOf("scale" to "Celsius (°C)"))) is ToolExecutionResult.Error)
        assertTrue(tempTool.execute(ToolExecutionRequest("-500", options = mapOf("scale" to "Fahrenheit (°F)"))) is ToolExecutionResult.Error)
        assertTrue(tempTool.execute(ToolExecutionRequest("-1", options = mapOf("scale" to "Kelvin (K)"))) is ToolExecutionResult.Error)
        assertTrue(tempTool.execute(ToolExecutionRequest("NaN")) is ToolExecutionResult.Error)
        assertTrue(tempTool.execute(ToolExecutionRequest("Infinity")) is ToolExecutionResult.Error)

        val curTool = CurrencyConverterTool()
        val cur = curTool.execute(
            ToolExecutionRequest("10", options = mapOf("from" to "USD", "to" to "INR", "customRate" to "85", "sendLive" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(cur.text.contains("850.00 INR"))
        assertTrue(curTool.execute(ToolExecutionRequest("NaN")) is ToolExecutionResult.Error)
        assertTrue(curTool.execute(ToolExecutionRequest("10", options = mapOf("customRate" to "abc"))) is ToolExecutionResult.Error)
        assertTrue(curTool.execute(ToolExecutionRequest("10", options = mapOf("customRate" to "-5"))) is ToolExecutionResult.Error)
        assertTrue(curTool.execute(ToolExecutionRequest("10", options = mapOf("customRate" to "0"))) is ToolExecutionResult.Error)
        assertTrue(curTool.execute(ToolExecutionRequest("10", options = mapOf("customRate" to "NaN"))) is ToolExecutionResult.Error)

        val pctTool = PercentageCalculatorTool()
        val pct = pctTool.execute(
            ToolExecutionRequest(options = mapOf("a" to "20", "b" to "250"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(pct.text.contains("20% of 250 = 50"))
        assertTrue(pctTool.execute(ToolExecutionRequest(options = mapOf("a" to "NaN", "b" to "100"))) is ToolExecutionResult.Error)
        assertTrue(pctTool.execute(ToolExecutionRequest(options = mapOf("a" to "10", "b" to "Infinity"))) is ToolExecutionResult.Error)
    }

    @Test
    fun ageDateAndRngWorkAndRejectInvalidInputs() = runTest {
        val ageTool = AgeCalculatorTool()
        val age = ageTool.execute(ToolExecutionRequest("2000-01-01")) as ToolExecutionResult.TextOutput
        assertTrue(age.text.contains("Total days lived:"))
        assertTrue(ageTool.execute(ToolExecutionRequest("2999-01-01")) is ToolExecutionResult.Error)
        assertTrue(ageTool.execute(ToolExecutionRequest("not-a-date")) is ToolExecutionResult.Error)

        val dateTool = DateCalculatorTool()
        val dates = dateTool.execute(
            ToolExecutionRequest("2026-01-01", options = mapOf("endDate" to "2026-01-11", "offsetDays" to "5"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(dates.text.contains("10 days"))
        assertTrue(dates.text.contains("2026-01-06"))
        assertTrue(
            dateTool.execute(
                ToolExecutionRequest("2026-01-01", options = mapOf("endDate" to "2026-01-11", "offsetDays" to "abc"))
            ) is ToolExecutionResult.Error
        )
        assertTrue(
            dateTool.execute(
                ToolExecutionRequest("2026-01-01", options = mapOf("endDate" to "2026-01-11", "offsetDays" to "999999999999999"))
            ) is ToolExecutionResult.Error
        )

        val rngTool = RandomNumberGeneratorTool()
        val rng = rngTool.execute(
            ToolExecutionRequest(options = mapOf("min" to "1", "max" to "5", "count" to "5", "unique" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(5, rng.text.lines().toSet().size)
        assertTrue(rngTool.execute(ToolExecutionRequest(options = mapOf("min" to "10", "max" to "5"))) is ToolExecutionResult.Error)
        assertTrue(rngTool.execute(ToolExecutionRequest(options = mapOf("min" to "1", "max" to "3", "count" to "5", "unique" to "true"))) is ToolExecutionResult.Error)

        val fullRange = rngTool.execute(
            ToolExecutionRequest(options = mapOf("min" to Int.MIN_VALUE.toString(), "max" to Int.MAX_VALUE.toString(), "count" to "10"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(10, fullRange.text.lines().size)
        fullRange.text.lines().forEach { line -> line.toInt() }
    }

    @Test
    fun calculatorToolEvaluatesExpressionsAndRejectsMathSyntaxErrors() = runTest {
        val calc = CalculatorTool()
        val ok = calc.execute(ToolExecutionRequest("2 + 3 * 4")) as ToolExecutionResult.TextOutput
        assertEquals("14", ok.text)

        val sqrtRes = calc.execute(ToolExecutionRequest("sqrt(16)")) as ToolExecutionResult.TextOutput
        assertEquals("4", sqrtRes.text)

        val trigRes = calc.execute(ToolExecutionRequest("sin(30)")) as ToolExecutionResult.TextOutput
        assertEquals("0.5", trigRes.text)

        assertTrue(calc.execute(ToolExecutionRequest("")) is ToolExecutionResult.Error)
        assertTrue(calc.execute(ToolExecutionRequest("1/0")) is ToolExecutionResult.Error)
        assertTrue(calc.execute(ToolExecutionRequest("sqrt(-1)")) is ToolExecutionResult.Error)
        assertTrue(calc.execute(ToolExecutionRequest("2+")) is ToolExecutionResult.Error)
    }

    @Test
    fun stopwatchTimerToolHandlesEmptyDefaultAndConfiguredInputs() = runTest {
        val tool = StopwatchTimerTool()
        val defaultRes = tool.execute(ToolExecutionRequest()) as ToolExecutionResult.TextOutput
        assertTrue(defaultRes.text.contains("05:00.0"))
        assertTrue(defaultRes.text.contains("00:00.0"))
        assertEquals(2, defaultRes.stats.size)

        val optRes = tool.execute(ToolExecutionRequest(options = mapOf("minutes" to "2", "seconds" to "30"))) as ToolExecutionResult.TextOutput
        assertTrue(optRes.text.contains("02:30.0"))

        val textSecRes = tool.execute(ToolExecutionRequest("90")) as ToolExecutionResult.TextOutput
        assertTrue(textSecRes.text.contains("01:30.0"))

        val mmssRes = tool.execute(ToolExecutionRequest("03:15")) as ToolExecutionResult.TextOutput
        assertTrue(mmssRes.text.contains("03:15.0"))

        assertTrue(tool.execute(ToolExecutionRequest("-5")) is ToolExecutionResult.Error)
        assertTrue(tool.execute(ToolExecutionRequest("NaN")) is ToolExecutionResult.Error)
        assertTrue(tool.execute(ToolExecutionRequest("abc")) is ToolExecutionResult.Error)
        assertTrue(tool.execute(ToolExecutionRequest(options = mapOf("minutes" to "-1"))) is ToolExecutionResult.Error)
        assertTrue(tool.execute(ToolExecutionRequest(options = mapOf("seconds" to "Infinity"))) is ToolExecutionResult.Error)
    }

    @Test
    fun qrScannerToolDecodesQrBitmapAndHandlesErrors() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        val scanner = QrScannerTool(saf)

        // Empty URIs
        assertTrue(scanner.execute(ToolExecutionRequest()) is ToolExecutionResult.Error)

        // Corrupt image
        val corruptFile = File.createTempFile("bad_qr_", ".png", ctx.cacheDir).apply { writeText("not an image") }
        // Blank white image (no QR)
        val blankFile = File.createTempFile("blank_qr_", ".png", ctx.cacheDir)
        // Valid QR image
        val qrFile = File.createTempFile("valid_qr_", ".png", ctx.cacheDir)
        try {
            assertTrue(scanner.execute(ToolExecutionRequest(inputUris = listOf("file://${corruptFile.absolutePath}"))) is ToolExecutionResult.Error)

            val blankBmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
            blankFile.outputStream().use { blankBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            blankBmp.recycle()
            assertTrue(scanner.execute(ToolExecutionRequest(inputUris = listOf("file://${blankFile.absolutePath}"))) is ToolExecutionResult.Error)

            val payload = "https://zelton.local/offline-test"
            val size = 240
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
            val qrBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    qrBmp.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            qrFile.outputStream().use { qrBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            qrBmp.recycle()

            val decoded = scanner.execute(ToolExecutionRequest(inputUris = listOf("file://${qrFile.absolutePath}")))
                as ToolExecutionResult.TextOutput
            assertEquals(payload, decoded.text)
            assertTrue(decoded.stats.any { it.value == "QR_CODE" })

            // Vertical (90° rotated) 1D Code-128 barcode should succeed via rotation fallback
            val barcodePayload = "ZELTON-90DEG-128"
            val c128Matrix = MultiFormatWriter().encode(barcodePayload, BarcodeFormat.CODE_128, 320, 100)
            val rotatedBmp = Bitmap.createBitmap(100, 320, Bitmap.Config.ARGB_8888)
            for (y in 0 until c128Matrix.height) {
                for (x in 0 until c128Matrix.width) {
                    rotatedBmp.setPixel(c128Matrix.height - 1 - y, x, if (c128Matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            val rotatedFile = File.createTempFile("rot_c128_", ".png", ctx.cacheDir)
            try {
                rotatedFile.outputStream().use { rotatedBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                rotatedBmp.recycle()
                val rotDecoded = scanner.execute(ToolExecutionRequest(inputUris = listOf("file://${rotatedFile.absolutePath}")))
                    as ToolExecutionResult.TextOutput
                assertEquals(barcodePayload, rotDecoded.text)
                assertTrue(rotDecoded.stats.any { it.label == "Format" && it.value == "CODE_128" })
            } finally {
                rotatedFile.delete()
            }
        } finally {
            corruptFile.delete()
            blankFile.delete()
            qrFile.delete()
        }
    }
}
