package com.zelton.tools.developer

import android.content.Context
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
class DeveloperExtraToolsTest {

    @Test
    fun pythonSubsetVmRunsRecursionAndGuardsInfiniteLoops() = runBlocking {
        val tool = PythonPlaygroundTool()
        val okRaw = tool.execute(
            ToolExecutionRequest(
                textInput = """
                    def fact(n):
                        if n <= 1:
                            return 1
                        return n * fact(n - 1)
                    vals = [x * 2 for x in range(4) if x % 2 == 1]
                    print("fact=", fact(5), "vals=", vals)
                """.trimIndent()
            )
        )
        assertTrue("Expected TextOutput but got: $okRaw", okRaw is ToolExecutionResult.TextOutput)
        val ok = okRaw as ToolExecutionResult.TextOutput
        assertTrue(ok.text.contains("fact= 120"))
        assertTrue(ok.text.contains("[2, 6]"))

        val inf = tool.execute(
            ToolExecutionRequest(textInput = "x = 0\nwhile True:\n    x += 1")
        )
        assertTrue(inf is ToolExecutionResult.Error)
        assertTrue((inf as ToolExecutionResult.Error).message.contains("step budget"))

        val edgePy = tool.execute(
            ToolExecutionRequest(
                textInput = """
                    calls = 0
                    def bump():
                        return 2
                    print(3 not in [1, 2])
                    print(2 ** 3 ** 2)
                    print(1e-5 + 1)
                    print(sorted([-10, -2, 3, -1]))
                    print(len("a\"(b"))
                    print(bump() ** 3)
                """.trimIndent()
            )
        ) as ToolExecutionResult.TextOutput
        val lines = edgePy.text.lines()
        assertEquals("True", lines[0])
        assertEquals("512", lines[1])
        assertEquals("1.00001", lines[2])
        assertEquals("[-10, -2, -1, 3]", lines[3])
        assertEquals("4", lines[4])
        assertEquals("8", lines[5])
    }

    @Test
    fun sqlPlaygroundExecutesRealSqliteQueries() = runBlocking {
        val res = SqlPlaygroundTool().execute(
            ToolExecutionRequest(textInput = "SELECT name, gpa FROM students WHERE major='CS' ORDER BY gpa DESC;")
        ) as ToolExecutionResult.TextOutput
        assertTrue(res.text.contains("Ada"))
        assertTrue(res.text.contains("Leo"))
        assertFalse(res.text.contains("Ravi"))

        val commentAndSemiRes = SqlPlaygroundTool().execute(
            ToolExecutionRequest(
                textInput = """
                    -- Insert a value with an embedded semicolon
                    INSERT INTO students VALUES (5, 'A;B', 'CS', 3.5);
                    /* Leading block comment before SELECT */
                    SELECT name FROM students WHERE id = 5;
                """.trimIndent()
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(commentAndSemiRes.text.contains("A;B"))
    }

    @Test
    fun svgSanitizesXssAndRasterizesToPngAndSubnetAndCronWork() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)
        try {
            val dirtySvg = """<svg viewBox="0 0 100 100"><script>alert(1)</script><rect x="0" y="0" width="100" height="100" fill="#F59E0B" onclick="evil()"/></svg>"""
            val opt = SvgOptimizerTool().execute(ToolExecutionRequest(textInput = dirtySvg)) as ToolExecutionResult.TextOutput
            assertFalse(opt.text.contains("<script"))
            assertFalse(opt.text.contains("onclick"))

            val png = SvgToPngTool(saf).execute(
                ToolExecutionRequest(textInput = dirtySvg, options = mapOf("sizePx" to "128"))
            ) as ToolExecutionResult.FileOutput
            assertTrue(File(png.files.first().filePath).length() > 100L)

            val subnet = Ipv4SubnetCalculatorTool().execute(
                ToolExecutionRequest(textInput = "192.168.10.42/24")
            ) as ToolExecutionResult.TextOutput
            assertTrue(subnet.text.contains("Network Address: 192.168.10.0"))
            assertTrue(subnet.text.contains("Broadcast Address: 192.168.10.255"))
            assertTrue(subnet.text.contains("Usable Hosts: 254"))

            val cron = CronExpressionTool().execute(
                ToolExecutionRequest(textInput = "*/15 * * * *")
            ) as ToolExecutionResult.TextOutput
            assertTrue(cron.text.contains("Next 6 Scheduled Runs"))
            assertEquals(39, DevDescriptors.all.size)
        } finally {
            saf.clearAllCachedFiles()
        }
    }
}
