package com.zelton.tools.utilities

import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilityToolsTest {
    @Test
    fun unitTemperatureCurrencyPercentageAgeDateRngWork() = runTest {
        val unit = UnitConverterTool().execute(
            ToolExecutionRequest("1000", options = mapOf("category" to "Length (m/km/mi/ft)", "fromUnit" to "Base (m/kg/kmh/MB)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(unit.text.contains("Kilometers (km): 1"))

        val temp = TemperatureConverterTool().execute(
            ToolExecutionRequest("100", options = mapOf("scale" to "Celsius (°C)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(temp.text.contains("212.00 °F"))
        assertTrue(temp.text.contains("373.15 K"))

        val cur = CurrencyConverterTool().execute(
            ToolExecutionRequest("10", options = mapOf("from" to "USD", "to" to "INR", "customRate" to "85", "sendLive" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(cur.text.contains("850.00 INR"))

        val pct = PercentageCalculatorTool().execute(
            ToolExecutionRequest(options = mapOf("a" to "20", "b" to "250"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(pct.text.contains("20% of 250 = 50"))

        val age = AgeCalculatorTool().execute(ToolExecutionRequest("2000-01-01")) as ToolExecutionResult.TextOutput
        assertTrue(age.text.contains("Total days lived:"))

        val dates = DateCalculatorTool().execute(
            ToolExecutionRequest("2026-01-01", options = mapOf("endDate" to "2026-01-11", "offsetDays" to "5"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(dates.text.contains("10 days"))
        assertTrue(dates.text.contains("2026-01-06"))

        val rng = RandomNumberGeneratorTool().execute(
            ToolExecutionRequest(options = mapOf("min" to "1", "max" to "5", "count" to "5", "unique" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(5, rng.text.lines().toSet().size)
    }
}
