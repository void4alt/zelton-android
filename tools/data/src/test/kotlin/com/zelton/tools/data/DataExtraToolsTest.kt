package com.zelton.tools.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DataExtraToolsTest {

    @Test
    fun xlsxRoundTripAnonymizerStatsAndChartWork() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        try {
            assertEquals(19, DataDescriptors.all.size)
            val json = """[{"id":1,"name":"Ada","score":98,"ratio":0.5,"zip":"007"},{"id":2,"name":"Ravi","score":91,"ratio":-0.25,"zip":"042"}]"""
            val xlsxRes = JsonToExcelTool(saf).execute(ToolExecutionRequest(textInput = json)) as ToolExecutionResult.FileOutput
            val xlsxUri = Uri.fromFile(File(xlsxRes.files.first().filePath)).toString()

            val backToJson = ExcelToJsonTool(saf).execute(ToolExecutionRequest(inputUris = listOf(xlsxUri))) as ToolExecutionResult.TextOutput
            assertTrue(backToJson.text.contains("Ada"))
            assertTrue(backToJson.text.contains("98"))
            assertTrue(backToJson.text.contains("\"ratio\": 0.5"))
            assertTrue(backToJson.text.contains("\"ratio\": -0.25"))
            assertTrue(backToJson.text.contains("\"zip\": \"007\""))

            val backToCsv = ExcelToCsvTool(saf).execute(ToolExecutionRequest(inputUris = listOf(xlsxUri))) as ToolExecutionResult.TextOutput
            assertTrue(backToCsv.text.contains("id,name,score"))

            val pii = PiiAnonymizerTool().execute(
                ToolExecutionRequest(textInput = "Email ada@example.com Phone 9876543210")
            ) as ToolExecutionResult.TextOutput
            assertFalse(pii.text.contains("ada@example.com"))
            assertFalse(pii.text.contains("9876543210"))

            val stats = ColumnStatisticsTool().execute(
                ToolExecutionRequest(textInput = "name,score\nA,10\nB,20\nC,30")
            ) as ToolExecutionResult.TextOutput
            assertTrue(stats.text.contains("Mean: 20"))

            val chart = DataChartGeneratorTool(saf).execute(
                ToolExecutionRequest(textInput = "A,10\nB,25\nC,15")
            ) as ToolExecutionResult.FileOutput
            assertTrue(File(chart.files.first().filePath).length() > 500L)
        } finally {
            saf.clearAllCachedFiles()
        }
    }
}
