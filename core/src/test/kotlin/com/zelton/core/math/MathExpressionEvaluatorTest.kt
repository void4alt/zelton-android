package com.zelton.core.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathExpressionEvaluatorTest {

    @Test
    fun evaluatesPrecedenceParenthesesAndUnaryOperators() {
        assertEquals("14", MathExpressionEvaluator.evaluate("2 + 3 * 4"))
        assertEquals("20", MathExpressionEvaluator.evaluate("(2 + 3) * 4"))
        assertEquals("5", MathExpressionEvaluator.evaluate("10 - 3 - 2"))
        assertEquals("3", MathExpressionEvaluator.evaluate("12 / 4"))
        assertEquals("3.5", MathExpressionEvaluator.evaluate("7 / 2"))
        assertEquals("-3", MathExpressionEvaluator.evaluate("-5 + 2"))
        assertEquals("5", MathExpressionEvaluator.evaluate("+5"))
        assertEquals("5", MathExpressionEvaluator.evaluate("--5"))
        assertEquals("0", MathExpressionEvaluator.evaluate("-0"))
        assertEquals("0", MathExpressionEvaluator.evaluate("0 * -1"))
    }

    @Test
    fun evaluatesExponentsAndScientificFunctions() {
        assertEquals("8", MathExpressionEvaluator.evaluate("2^3"))
        assertEquals("512", MathExpressionEvaluator.evaluate("2^3^2"))
        assertEquals("-4", MathExpressionEvaluator.evaluate("-2^2"))
        assertEquals("4", MathExpressionEvaluator.evaluate("(-2)^2"))
        assertEquals("4", MathExpressionEvaluator.evaluate("sqrt(16)"))
        assertEquals("1", MathExpressionEvaluator.evaluate("sin(90)"))
        assertEquals("1", MathExpressionEvaluator.evaluate("cos(0)"))
        assertEquals("0.5", MathExpressionEvaluator.evaluate("cos(60)"))
        assertEquals("0", MathExpressionEvaluator.evaluate("ln(1)"))
        assertEquals("2", MathExpressionEvaluator.evaluate("log(100)"))
        assertEquals("3", MathExpressionEvaluator.evaluate("log(1000)"))
        assertEquals("0.125", MathExpressionEvaluator.evaluate("1 / 8"))
    }

    @Test
    fun formatsHugeFiniteNumbersWithoutClampingToLongMaxValue() {
        val result = MathExpressionEvaluator.evaluateDetailed("10^20")
        assertTrue(result is MathExpressionEvaluator.EvalResult.Success)
        val success = result as MathExpressionEvaluator.EvalResult.Success
        assertEquals(1e20, success.value, 1e10)
        assertEquals("1.0E20", success.formatted)
        assertEquals("1000000000000000000", MathExpressionEvaluator.evaluate("10^18"))
    }

    @Test
    fun returnsMathErrorForNonFiniteResults() {
        assertEquals("Math error", MathExpressionEvaluator.evaluate("1/0"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("-1/0"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("0/0"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("sqrt(-1)"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("ln(0)"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("ln(-5)"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("log(0)"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("log(-2)"))
        assertEquals("Math error", MathExpressionEvaluator.evaluate("10^400"))

        assertEquals(
            MathExpressionEvaluator.EvalResult.Failure("Math error"),
            MathExpressionEvaluator.evaluateDetailed("1/0")
        )
    }

    @Test
    fun returnsSyntaxErrorForMalformedOrTooDeepExpressions() {
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate(""))
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate("   "))
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate("(2+3"))
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate("2+3)"))
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate("2++"))
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate("foo(4)"))
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate("1.2.3"))
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate("2 @ 3"))

        val deep = "(".repeat(300) + "1" + ")".repeat(300)
        assertEquals("Syntax error", MathExpressionEvaluator.evaluate(deep))

        assertEquals(
            MathExpressionEvaluator.EvalResult.Failure("Syntax error"),
            MathExpressionEvaluator.evaluateDetailed("bad(")
        )
    }
}
