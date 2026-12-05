package com.zelton.tools.data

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

@RunWith(RobolectricTestRunner::class)
class DataToolsTest {
    @Test
    fun csvCodecHandlesQuotedFieldsCommasAndEscapedQuotes() {
        val input = "name,note\n\"Ada, Lovelace\",\"Says \"\"Hi\"\"\""
        val rows = CsvCodec.parse(input)
        assertEquals(2, rows.size)
        assertEquals("Ada, Lovelace", rows[1][0])
        assertEquals("Says \"Hi\"", rows[1][1])
    }

    @Test
    fun allNineDataToolsWorkAccurately() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)

        val csv = "id,user.name,active\n1,Ada,true\n2,Bob,false"
        val jsonOut = CsvToJsonTool().execute(
            ToolExecutionRequest(csv, options = mapOf("detectTypes" to "true", "nestDotted" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(jsonOut.text.contains("\"user\": {"))
        assertTrue(jsonOut.text.contains("\"active\": true"))

        val backToCsv = JsonToCsvTool().execute(ToolExecutionRequest(jsonOut.text)) as ToolExecutionResult.TextOutput
        assertTrue(backToCsv.text.contains("user.name"))

        val viewer = CsvViewerTool().execute(ToolExecutionRequest(csv)) as ToolExecutionResult.TextOutput
        assertTrue(viewer.text.contains("Ada"))

        val cleaner = CsvCleanerTool().execute(ToolExecutionRequest("a,b\n1 , 2\n1 , 2\n , ")) as ToolExecutionResult.TextOutput
        assertEquals("a,b\n1,2", cleaner.text)

        val merged = CsvMergerTool().execute(
            ToolExecutionRequest("id,name\n1,Ada", options = mapOf("secondCsv" to "id,name\n2,Bob"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(merged.text.contains("Bob"))

        val split = CsvSplitterTool(saf).execute(
            ToolExecutionRequest("id,name\n1,A\n2,B\n3,C", options = mapOf("rowsPerFile" to "2"))
        ) as ToolExecutionResult.FileOutput
        assertEquals(2, split.files.size)

        val tree = JsonTreeViewerTool().execute(ToolExecutionRequest("{\"a\":[1,2]}")) as ToolExecutionResult.TextOutput
        assertTrue(tree.text.contains("a [2 items]"))

        val validCsv = DataValidationTool().execute(ToolExecutionRequest("a,b\n1,2")) as ToolExecutionResult.TextOutput
        assertTrue(validCsv.text.contains("Valid CSV"))

        val sql = SqlInsertGeneratorTool().execute(
            ToolExecutionRequest("id,name\n1,O'Brien", options = mapOf("tableName" to "users"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("INSERT INTO users (id, name) VALUES (1, 'O''Brien');", sql.text)
    }
}
