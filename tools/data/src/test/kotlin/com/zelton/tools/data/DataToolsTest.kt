package com.zelton.tools.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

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

    @Test
    fun csvCustomDelimitersQuotedNewlinesAndMalformedDiagnosticsWork() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)

        // Quoted newlines (LF & CRLF) and custom semicolon delimiter
        val semiCsv = "name;bio\nAda;\"Line 1\nLine 2\"\r\nBob;\"Hello\r\nWorld\""
        val semiJson = CsvToJsonTool().execute(
            ToolExecutionRequest(semiCsv, options = mapOf("delimiter" to "Semicolon"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(semiJson.text.contains("Line 1\\nLine 2"))

        // Viewer keeps multiline quoted cell on one table row
        val viewer = CsvViewerTool().execute(
            ToolExecutionRequest("a\t\"line1\nline2\"", options = mapOf("delimiter" to "Tab"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(2, viewer.text.lines().size)

        // Cleaner, Merger, DataValidation with pipe/semicolon delimiters
        val cleanedPipe = CsvCleanerTool().execute(
            ToolExecutionRequest("a | b\n1 | 2\n | \n1 | 2", options = mapOf("delimiter" to "Pipe"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("a|b\n1|2", cleanedPipe.text)

        val validSemi = DataValidationTool().execute(
            ToolExecutionRequest("a;b\n1;\"x\ny\"", options = mapOf("delimiter" to "Semicolon"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(validSemi.text.contains("Valid CSV: 2 rows, 2 consistent columns."))

        // Empty quoted cell on last row & BOM stripping
        val bomRows = CsvCodec.parse("\uFEFFa\n\"\"")
        assertEquals(listOf(listOf("a"), listOf("")), bomRows)

        // Malformed CSV diagnostics with exact line & column
        val unclosed = CsvToJsonTool().execute(
            ToolExecutionRequest("a,b\n1,\"unclosed\nstill open")
        ) as ToolExecutionResult.Error
        assertEquals(2, unclosed.line)
        assertEquals(3, unclosed.column)

        val unexpectedQuote = DataValidationTool().execute(
            ToolExecutionRequest("a,b\nfoo\"bar,2")
        ) as ToolExecutionResult.Error
        assertEquals(2, unexpectedQuote.line)
        assertEquals(4, unexpectedQuote.column)

        val trailingAfterQuote = CsvViewerTool().execute(
            ToolExecutionRequest("a,b\n\"ok\"bad,2")
        ) as ToolExecutionResult.Error
        assertEquals(2, trailingAfterQuote.line)
        assertEquals(5, trailingAfterQuote.column)

        // Empty/whitespace checks
        assertTrue(CsvViewerTool().execute(ToolExecutionRequest("   ")) is ToolExecutionResult.Error)
        assertTrue(CsvCleanerTool().execute(ToolExecutionRequest("   ")) is ToolExecutionResult.Error)
        assertTrue(CsvMergerTool().execute(ToolExecutionRequest("   ")) is ToolExecutionResult.Error)
        assertTrue(CsvSplitterTool(saf).execute(ToolExecutionRequest("   ")) is ToolExecutionResult.Error)

        // Splitter chunk bound (> 500 output files)
        val manyRows = (listOf("id") + (1..505).map { "$it" }).joinToString("\n")
        val splitTooMany = CsvSplitterTool(saf).execute(
            ToolExecutionRequest(manyRows, options = mapOf("rowsPerFile" to "1"))
        )
        assertTrue(splitTooMany is ToolExecutionResult.Error)
    }

    @Test
    fun sqlEscapingNumericBoundsAndJsonDiagnosticsWork() = runTest {
        val sqlCsv = SqlInsertGeneratorTool().execute(
            ToolExecutionRequest(
                "id,zip,ratio,weird,num_s,note\n0,007,0.5,-0.5,1d,NaN\n1,Infinity,,'q',\"\"\"hi\"\"\",a;b",
                options = mapOf("tableName" to "orders-2026")
            )
        ) as ToolExecutionResult.TextOutput
        val lines = sqlCsv.text.lines()
        assertEquals(
            "INSERT INTO orders_2026 (id, zip, ratio, weird, num_s, note) VALUES (0, '007', 0.5, -0.5, '1d', 'NaN');",
            lines[0]
        )
        assertEquals(
            "INSERT INTO orders_2026 (id, zip, ratio, weird, num_s, note) VALUES (1, 'Infinity', NULL, '''q''', '\"hi\"', 'a;b');",
            lines[1]
        )

        val sqlJson = SqlInsertGeneratorTool().execute(
            ToolExecutionRequest(
                "[{\"first name\":\"O'Reilly\",\"score\":9.5}]",
                options = mapOf("tableName" to "users")
            )
        ) as ToolExecutionResult.TextOutput
        assertEquals(
            "INSERT INTO users (first_name, score) VALUES ('O''Reilly', 9.5);",
            sqlJson.text
        )

        val badJsonSql = SqlInsertGeneratorTool().execute(
            ToolExecutionRequest("[{\n\"a\": }]")
        ) as ToolExecutionResult.Error
        assertEquals(2, badJsonSql.line)
        assertNotNull(badJsonSql.column)

        val singleObjSql = SqlInsertGeneratorTool().execute(
            ToolExecutionRequest("{\"a\":1}")
        )
        assertTrue(singleObjSql is ToolExecutionResult.Error)
    }

    @Test
    fun csvSplitterCleansUpPartialOutputsOnFailureAndCancellation() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        saf.clearAllCachedFiles()

        val csv = "id,name\n1,A\n2,B\n3,C\n4,D"
        val splitter = CsvSplitterTool(saf)

        // Failure mid-loop deletes previously written parts
        var seenParts = 0
        val failed = splitter.execute(
            ToolExecutionRequest(csv, options = mapOf("rowsPerFile" to "1"))
        ) { _, _ ->
            seenParts++
            if (seenParts == 3) {
                throw IOException("Simulated disk full")
            }
        }
        assertTrue(failed is ToolExecutionResult.Error)
        assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)

        // Cancellation mid-loop deletes previously written parts and rethrows CancellationException
        seenParts = 0
        var cancelled = false
        try {
            splitter.execute(
                ToolExecutionRequest(csv, options = mapOf("rowsPerFile" to "1"))
            ) { _, _ ->
                seenParts++
                if (seenParts == 2) {
                    throw CancellationException("Cancelled by user")
                }
            }
        } catch (e: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertEquals(0, saf.outputExportDir().listFiles()?.size ?: 0)
    }

    @Test
    fun csvMergerValidationAndJsonEdgeCasesWork() = runTest {
        // Merger aligns mismatched headers & handles empty secondary CSV
        val merged = CsvMergerTool().execute(
            ToolExecutionRequest("id,name\n1,Ada", options = mapOf("secondCsv" to "id,city\n2,Pune"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("id,name,city\n1,Ada,\n2,,Pune", merged.text)

        val mergedNoSecond = CsvMergerTool().execute(
            ToolExecutionRequest("id,name\n1,Ada", options = mapOf("secondCsv" to ""))
        ) as ToolExecutionResult.TextOutput
        assertEquals("id,name\n1,Ada", mergedNoSecond.text)

        // DataValidation detects column mismatch with line number
        val mismatch = DataValidationTool().execute(
            ToolExecutionRequest("a,b,c\n1,2,3\n4,5")
        ) as ToolExecutionResult.Error
        assertEquals(3, mismatch.line)

        // CsvToJson without header & JsonToCsv error on non-array
        val noHeaderJson = CsvToJsonTool().execute(
            ToolExecutionRequest("1,Ada", options = mapOf("hasHeader" to "false", "detectTypes" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(noHeaderJson.text.contains("1"))
        assertTrue(noHeaderJson.text.contains("\"Ada\""))

        assertTrue(JsonToCsvTool().execute(ToolExecutionRequest("[]")) is ToolExecutionResult.Error)
        assertTrue(JsonToCsvTool().execute(ToolExecutionRequest("{\"a\":1}")) is ToolExecutionResult.Error)
        assertFalse(JsonTreeViewerTool().execute(ToolExecutionRequest("{bad")) is ToolExecutionResult.TextOutput)
    }
}
