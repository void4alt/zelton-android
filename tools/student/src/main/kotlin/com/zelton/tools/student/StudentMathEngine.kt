package com.zelton.tools.student

import java.util.Locale
import kotlin.math.PI
import kotlin.math.E
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object StudentMathEngine {

    fun formatNum(value: Double): String {
        if (!value.isFinite()) return "Undefined"
        val clean = if (abs(value) < 1e-12) 0.0 else value
        val rounded = clean.toLong()
        if (abs(clean) <= 9e15 && abs(clean - rounded.toDouble()) < 1e-10) {
            return rounded.toString()
        }
        return String.format(Locale.US, "%.6f", clean).trimEnd('0').trimEnd('.')
    }

    fun evaluateScientific(expr: String, angleDeg: Boolean = true): Double {
        return SciParser(expr, angleDeg).parse()
    }

    private class SciParser(private val str: String, private val angleDeg: Boolean) {
        private var pos = -1
        private var ch = -1
        private var depth = 0

        private fun nextChar() { ch = if (++pos < str.length) str[pos].code else -1 }
        private fun skipWs() { while (ch != -1 && ch.toChar().isWhitespace()) nextChar() }
        private fun eat(c: Int): Boolean {
            skipWs()
            if (ch == c) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val v = parseExpr()
            skipWs()
            if (pos < str.length) throw IllegalArgumentException("Unexpected '${ch.toChar()}' at position $pos")
            return v
        }

        private fun parseExpr(): Double {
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
            var x = parsePower()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parsePower()
                    eat('/'.code) -> x / parsePower()
                    eat('%'.code) -> x % parsePower()
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseUnary()
            if (eat('^'.code)) x = x.pow(parsePower())
            return x
        }

        private fun parseUnary(): Double {
            if (eat('+'.code)) return parseUnary()
            if (eat('-'.code)) return -parseUnary()
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            if (++depth > 200) throw IllegalArgumentException("Expression too deep")
            try {
                skipWs()
                var x: Double
                val start = pos
                if (eat('('.code)) {
                    x = parseExpr()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code || ch == 'e'.code || ch == 'E'.code) {
                        if ((ch == 'e'.code || ch == 'E'.code) && pos + 1 < str.length && (str[pos + 1] == '+' || str[pos + 1] == '-')) {
                            nextChar()
                        }
                        nextChar()
                    }
                    val token = str.substring(start, pos)
                    x = token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $token")
                } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                    while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code || ch in '0'.code..'9'.code) nextChar()
                    val name = str.substring(start, pos).lowercase(Locale.ROOT)
                    x = when (name) {
                        "pi" -> PI
                        "e" -> E
                        else -> {
                            val arg = parsePrimary()
                            val rad = if (angleDeg) Math.toRadians(arg) else arg
                            when (name) {
                                "sin" -> sin(rad)
                                "cos" -> cos(rad)
                                "tan" -> tan(rad)
                                "asin" -> if (angleDeg) Math.toDegrees(asin(arg)) else asin(arg)
                                "acos" -> if (angleDeg) Math.toDegrees(acos(arg)) else acos(arg)
                                "atan" -> if (angleDeg) Math.toDegrees(atan(arg)) else atan(arg)
                                "sqrt" -> sqrt(arg)
                                "abs" -> abs(arg)
                                "ln" -> ln(arg)
                                "log", "log10" -> log10(arg)
                                "log2" -> log2(arg)
                                "exp" -> exp(arg)
                                else -> throw IllegalArgumentException("Unknown function or constant: $name")
                            }
                        }
                    }
                } else {
                    throw IllegalArgumentException("Unexpected character at position $pos")
                }
                while (eat('!'.code)) {
                    val n = x.toInt()
                    require(n >= 0 && n <= 20 && x == n.toDouble()) { "Factorial requires integer 0..20" }
                    var f = 1.0
                    for (i in 2..n) f *= i
                    x = f
                }
                return x
            } finally {
                depth--
            }
        }
    }

    fun parseMatrix(raw: String): Array<DoubleArray> {
        val rows = raw.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        require(rows.isNotEmpty()) { "Matrix is empty" }
        val parsed = rows.map { line ->
            line.split(Regex("[,\\s;]+")).filter { it.isNotBlank() }.map {
                it.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid matrix number: '$it'")
            }.toDoubleArray()
        }
        val cols = parsed.first().size
        require(cols > 0 && parsed.all { it.size == cols }) { "All matrix rows must have equal column count" }
        return parsed.toTypedArray()
    }

    fun formatMatrix(m: Array<DoubleArray>): String =
        m.joinToString("\n") { row ->
            row.joinToString("  ", prefix = "[ ", postfix = " ]") { formatNum(it).padStart(7) }
        }

    fun addMatrices(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        require(a.size == b.size && a[0].size == b[0].size) { "Matrix dimensions must match (${a.size}x${a[0].size} vs ${b.size}x${b[0].size})" }
        return Array(a.size) { r -> DoubleArray(a[0].size) { c -> a[r][c] + b[r][c] } }
    }

    fun subtractMatrices(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        require(a.size == b.size && a[0].size == b[0].size) { "Matrix dimensions must match" }
        return Array(a.size) { r -> DoubleArray(a[0].size) { c -> a[r][c] - b[r][c] } }
    }

    fun multiplyMatrices(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        require(a[0].size == b.size) { "Incompatible dimensions: (${a.size}x${a[0].size}) * (${b.size}x${b[0].size})" }
        return Array(a.size) { r ->
            DoubleArray(b[0].size) { c ->
                var sum = 0.0
                for (k in 0 until a[0].size) sum += a[r][k] * b[k][c]
                sum
            }
        }
    }

    fun transposeMatrix(a: Array<DoubleArray>): Array<DoubleArray> =
        Array(a[0].size) { c -> DoubleArray(a.size) { r -> a[r][c] } }

    fun determinant(a: Array<DoubleArray>): Double {
        val n = a.size
        require(n == a[0].size) { "Determinant requires a square matrix" }
        val m = Array(n) { r -> a[r].clone() }
        var det = 1.0
        for (i in 0 until n) {
            var pivot = i
            for (r in i + 1 until n) {
                if (abs(m[r][i]) > abs(m[pivot][i])) pivot = r
            }
            if (abs(m[pivot][i]) < 1e-12) return 0.0
            if (pivot != i) {
                val tmp = m[i]; m[i] = m[pivot]; m[pivot] = tmp
                det = -det
            }
            det *= m[i][i]
            for (r in i + 1 until n) {
                val factor = m[r][i] / m[i][i]
                for (c in i until n) m[r][c] -= factor * m[i][c]
            }
        }
        return det
    }

    fun inverseMatrix(a: Array<DoubleArray>): Array<DoubleArray> {
        val n = a.size
        require(n == a[0].size) { "Inverse requires a square matrix" }
        val aug = Array(n) { r ->
            DoubleArray(2 * n) { c ->
                if (c < n) a[r][c] else if (c - n == r) 1.0 else 0.0
            }
        }
        for (i in 0 until n) {
            var pivot = i
            for (r in i + 1 until n) {
                if (abs(aug[r][i]) > abs(aug[pivot][i])) pivot = r
            }
            require(abs(aug[pivot][i]) > 1e-12) { "Matrix is singular (determinant = 0) and has no inverse" }
            if (pivot != i) {
                val tmp = aug[i]; aug[i] = aug[pivot]; aug[pivot] = tmp
            }
            val div = aug[i][i]
            for (c in 0 until 2 * n) aug[i][c] /= div
            for (r in 0 until n) {
                if (r != i) {
                    val factor = aug[r][i]
                    for (c in 0 until 2 * n) aug[r][c] -= factor * aug[i][c]
                }
            }
        }
        return Array(n) { r -> DoubleArray(n) { c -> aug[r][c + n] } }
    }

    fun solveLinearSystem(augmented: Array<DoubleArray>): DoubleArray {
        val n = augmented.size
        require(augmented[0].size == n + 1) { "Expected N rows and N+1 columns [A|b]" }
        val m = Array(n) { r -> augmented[r].clone() }
        for (i in 0 until n) {
            var pivot = i
            for (r in i + 1 until n) {
                if (abs(m[r][i]) > abs(m[pivot][i])) pivot = r
            }
            require(abs(m[pivot][i]) > 1e-12) { "System has no unique solution (singular matrix)" }
            if (pivot != i) {
                val tmp = m[i]; m[i] = m[pivot]; m[pivot] = tmp
            }
            for (r in i + 1 until n) {
                val factor = m[r][i] / m[i][i]
                for (c in i..n) m[r][c] -= factor * m[i][c]
            }
        }
        val x = DoubleArray(n)
        for (i in n - 1 downTo 0) {
            var sum = m[i][n]
            for (c in i + 1 until n) sum -= m[i][c] * x[c]
            x[i] = sum / m[i][i]
        }
        return x
    }

    fun symbolicDerivativePolynomial(poly: String): String {
        // Parses sum of terms like "3x^2 - 5x + 7"
        val clean = poly.replace(" ", "").replace("-", "+-")
        val terms = clean.split("+").filter { it.isNotBlank() }
        val out = mutableListOf<String>()
        for (t in terms) {
            if (!t.contains('x', ignoreCase = true)) continue
            val parts = t.lowercase(Locale.ROOT).split("x")
            val coef = when (parts[0]) {
                "", "+" -> 1.0
                "-" -> -1.0
                else -> parts[0].toDoubleOrNull() ?: throw IllegalArgumentException("Unsupported term: $t")
            }
            val exp = if (parts.size > 1 && parts[1].startsWith("^")) {
                parts[1].substring(1).toDoubleOrNull() ?: throw IllegalArgumentException("Invalid exponent in: $t")
            } else {
                1.0
            }
            val newCoef = coef * exp
            val newExp = exp - 1.0
            val termStr = when {
                abs(newCoef) < 1e-12 -> ""
                abs(newExp) < 1e-12 -> formatNum(newCoef)
                abs(newExp - 1.0) < 1e-12 -> "${formatNum(newCoef)}x"
                else -> "${formatNum(newCoef)}x^${formatNum(newExp)}"
            }
            if (termStr.isNotEmpty()) out.add(termStr)
        }
        return if (out.isEmpty()) "0" else out.joinToString(" + ").replace("+ -", "- ")
    }

    fun simpsonIntegrate(exprWithX: String, a: Double, b: Double, steps: Int = 200): Double {
        val n = if (steps % 2 == 0) steps else steps + 1
        val h = (b - a) / n
        fun f(x: Double): Double {
            val sub = exprWithX.replace(Regex("\\bx\\b", RegexOption.IGNORE_CASE), "(${x})")
            return evaluateScientific(sub, angleDeg = false)
        }
        var sum = f(a) + f(b)
        for (i in 1 until n) {
            val x = a + i * h
            sum += (if (i % 2 == 0) 2.0 else 4.0) * f(x)
        }
        return sum * h / 3.0
    }

    fun nCr(n: Int, r: Int): Long {
        require(n in 0..30 && r in 0..n) { "Require 0 <= r <= n <= 30" }
        var res = 1L
        val k = minOf(r, n - r)
        for (i in 1..k) {
            res = res * (n - k + i) / i
        }
        return res
    }

    fun nPr(n: Int, r: Int): Long {
        require(n in 0..20 && r in 0..n) { "Require 0 <= r <= n <= 20" }
        var res = 1L
        for (i in 0 until r) res *= (n - i)
        return res
    }
}
