package com.zelton.tools.student

import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentToolsTest {

    @Test
    fun descriptorsCountIsExactly25WithUniqueIds() {
        assertEquals(25, StudentDescriptors.all.size)
        assertEquals(25, StudentDescriptors.all.map { it.id }.toSet().size)
    }

    @Test
    fun gpaCgpaSgpaAndPctConvertersWorkAccurately() = runBlocking {
        val gpaRes = GpaCalculatorTool().execute(
            ToolExecutionRequest(
                textInput = "Math, 4, A\nCS, 4, B",
                options = mapOf("scale" to "US 4.0")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(gpaRes.text.contains("3.500"))

        val cgpaRes = CgpaCalculatorTool().execute(
            ToolExecutionRequest(
                textInput = "Sem1, 20, 8.0\nSem2, 20, 9.0",
                options = mapOf("formula" to "(CGPA - 0.75) × 10 (MU/SPPU)")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(cgpaRes.text.contains("8.500"))
        assertTrue(cgpaRes.text.contains("77.50%"))

        val sgpaRes = SgpaCalculatorTool().execute(
            ToolExecutionRequest(textInput = "OS, 4, O\nDBMS, 4, A")
        ) as ToolExecutionResult.TextOutput
        assertTrue(sgpaRes.text.contains("9.000"))

        val pctRes = PercentageToCgpaTool().execute(
            ToolExecutionRequest(
                textInput = "85.5",
                options = mapOf("direction" to "Percentage → CGPA", "formula" to "× 9.5 (CBSE)")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(pctRes.text.contains("9.000"))
    }

    @Test
    fun marksPracticalHscCetJeeAndAttendanceWork() = runBlocking {
        val marksRes = MarksPercentageTool().execute(
            ToolExecutionRequest(
                textInput = "Physics, 56/70, 28/30\nChemistry, 56/70, 24/30",
                options = mapOf("preset" to "Maharashtra HSC (650/600/500)")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(marksRes.text.contains("164 / 200"))
        assertTrue(marksRes.text.contains("82.00%"))

        val cetRes = MarksPercentageTool().execute(
            ToolExecutionRequest(
                textInput = "160",
                options = mapOf("preset" to "MHT-CET Score Helper")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(cetRes.text.contains("Disclaimer:"))

        val attShort = AttendanceCalculatorTool().execute(
            ToolExecutionRequest(options = mapOf("attended" to "60", "total" to "100", "preset" to "75% Standard"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(attShort.text.contains("60 consecutive class"))

        val attSafe = AttendanceCalculatorTool().execute(
            ToolExecutionRequest(options = mapOf("attended" to "90", "total" to "100", "preset" to "75% Standard"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(attSafe.text.contains("skip up to 20"))
    }

    @Test
    fun stemMathMatrixQuadraticCalculusAndPeriodicTableWork() = runBlocking {
        val sciBase = ScientificCalculatorTool().execute(
            ToolExecutionRequest(textInput = "255", options = mapOf("mode" to "Base Converter (Bin/Oct/Dec/Hex)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(sciBase.text.contains("0b11111111"))
        assertTrue(sciBase.text.contains("0xFF"))

        val deriv = ScientificCalculatorTool().execute(
            ToolExecutionRequest(textInput = "3x^3 - 2x + 7", options = mapOf("mode" to "Derivative d/dx (Polynomial)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(deriv.text.contains("9x^2 - 2"))

        val integral = ScientificCalculatorTool().execute(
            ToolExecutionRequest(
                textInput = "x^2",
                options = mapOf("mode" to "Definite Integral ∫ f(x)dx", "lowerBound" to "0", "upperBound" to "3")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(integral.text.contains("9"))

        val stats = ScientificCalculatorTool().execute(
            ToolExecutionRequest(textInput = "2, 4, 4, 4, 5, 5, 7, 9", options = mapOf("mode" to "Statistics & Probability"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(stats.text.contains("Mean: 5"))
        assertTrue(stats.text.contains("Population Std Dev (σ): 2"))

        val mat = MatrixCalculatorTool().execute(
            ToolExecutionRequest(textInput = "4 7\n2 6", options = mapOf("operation" to "Determinant & Inverse"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(mat.text.contains("Determinant: 10"))

        val eq = EquationSolverTool().execute(
            ToolExecutionRequest(textInput = "2, 1, 5\n1, -1, 1")
        ) as ToolExecutionResult.TextOutput
        assertTrue(eq.text.contains("x = 2"))
        assertTrue(eq.text.contains("y = 1"))

        val quadComplex = QuadraticSolverTool().execute(
            ToolExecutionRequest(options = mapOf("a" to "1", "b" to "0", "c" to "4"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(quadComplex.text.contains("2i"))

        assertEquals(118, PeriodicTableData.elements.size)
        val elem = PeriodicTableExplorerTool().execute(
            ToolExecutionRequest(textInput = "Au")
        ) as ToolExecutionResult.TextOutput
        assertTrue(elem.text.contains("Gold"))
        assertTrue(elem.text.contains("79"))
    }
}
