package com.zelton.tools.utilities

import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilityExtraToolsTest {

    @Test
    fun worldClockTimezoneAndFinanceCalculatorsWork() = runBlocking {
        assertEquals(15, UtilityDescriptors.all.size)

        val clock = WorldClockTool().execute(ToolExecutionRequest()) as ToolExecutionResult.TextOutput
        assertTrue(clock.text.contains("Asia/Kolkata") || clock.text.contains("New Delhi"))

        val tz = TimeZoneConverterTool().execute(
            ToolExecutionRequest(
                textInput = "2026-12-21 14:30",
                options = mapOf("fromZone" to "UTC", "toZone" to "Asia/Kolkata")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(tz.text.contains("20:00"))

        val emi = LoanEmiCalculatorTool().execute(
            ToolExecutionRequest(options = mapOf("principal" to "120000", "annualRate" to "0", "tenureMonths" to "12"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(emi.text.contains("10,000.00"))

        val si = SimpleInterestCalculatorTool().execute(
            ToolExecutionRequest(options = mapOf("principal" to "10000", "rate" to "10", "years" to "2"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(si.text.contains("2,000.00"))

        val ci = CompoundInterestCalculatorTool().execute(
            ToolExecutionRequest(options = mapOf("principal" to "10000", "rate" to "10", "years" to "2", "frequency" to "Yearly (1)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(ci.text.contains("12,100.00"))
    }
}
