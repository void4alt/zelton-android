package com.zelton.core.math

import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object MathExpressionEvaluator {

    sealed interface EvalResult {
        data class Success(val value: Double, val formatted: String) : EvalResult
        data class Failure(val reason: String) : EvalResult
    }

    fun evaluateDetailed(input: String): EvalResult {
        if (input.isBlank()) return EvalResult.Failure("Syntax error")
        val value = try {
            Parser(input).parse()
        } catch (_: IllegalArgumentException) {
            return EvalResult.Failure("Syntax error")
        }
        if (!value.isFinite()) return EvalResult.Failure("Math error")
        return EvalResult.Success(value = value, formatted = formatNumber(value))
    }

    fun evaluate(input: String): String = when (val result = evaluateDetailed(input)) {
        is EvalResult.Success -> result.formatted
        is EvalResult.Failure -> result.reason
    }

    private fun formatNumber(value: Double): String {
        val clean = if (value == 0.0) 0.0 else value
        val raw = when {
            abs(clean) <= 9.0e18 && clean == clean.toLong().toDouble() -> clean.toLong().toString()
            abs(clean) >= 1e15 || (clean != 0.0 && abs(clean) < 1e-6) -> clean.toString()
            else -> String.format(Locale.US, "%.8f", clean).trimEnd('0').trimEnd('.')
        }
        return if (raw == "-0" || raw.isEmpty()) "0" else raw
    }

    private class Parser(private val str: String) {
        private var pos = -1
        private var ch = -1
        private var depth = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun skipWhitespace() {
            while (ch != -1 && ch.toChar().isWhitespace()) nextChar()
        }

        private fun eat(charToEat: Int): Boolean {
            skipWhitespace()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            skipWhitespace()
            if (pos < str.length) throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (++depth > MAX_RECURSION_DEPTH) {
                throw IllegalArgumentException("Expression too deep")
            }
            try {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                skipWhitespace()
                var x: Double
                val startPos = pos
                if (eat('('.code)) {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    val token = str.substring(startPos, pos)
                    x = token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $token")
                } else if (ch in 'a'.code..'z'.code) {
                    while (ch in 'a'.code..'z'.code) nextChar()
                    val func = str.substring(startPos, pos)
                    x = parseFactor()
                    x = when (func) {
                        "sqrt" -> sqrt(x)
                        "sin" -> sin(Math.toRadians(x))
                        "cos" -> cos(Math.toRadians(x))
                        "ln" -> ln(x)
                        "log" -> log10(x)
                        else -> throw IllegalArgumentException("Unknown function: $func")
                    }
                } else {
                    throw IllegalArgumentException("Unexpected character")
                }
                if (eat('^'.code)) x = x.pow(parseFactor())
                return x
            } finally {
                depth--
            }
        }

        private companion object {
            const val MAX_RECURSION_DEPTH = 256
        }
    }
}
