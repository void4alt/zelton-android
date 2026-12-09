package app.zelton.tools.engine

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.random.Random

enum class UnitCategory(val label: String, val baseLabel: String, val units: Map<String, Double>) {
    LENGTH(
        "Length", "meters",
        linkedMapOf(
            "Millimeters" to 0.001, "Centimeters" to 0.01, "Meters" to 1.0, "Kilometers" to 1000.0,
            "Inches" to 0.0254, "Feet" to 0.3048, "Yards" to 0.9144, "Miles" to 1609.344, "Nautical miles" to 1852.0
        )
    ),
    MASS(
        "Mass", "kilograms",
        linkedMapOf(
            "Milligrams" to 1e-6, "Grams" to 0.001, "Kilograms" to 1.0, "Tonnes" to 1000.0,
            "Ounces" to 0.028349523125, "Pounds" to 0.45359237, "Stone" to 6.35029318
        )
    ),
    VOLUME(
        "Volume", "liters",
        linkedMapOf(
            "Milliliters" to 0.001, "Liters" to 1.0, "Cubic meters" to 1000.0, "Teaspoons" to 0.00492892159375,
            "Tablespoons" to 0.01478676478125, "Fluid ounces" to 0.0295735295625, "Cups" to 0.2365882365,
            "Pints" to 0.473176473, "Quarts" to 0.946352946, "Gallons" to 3.785411784
        )
    ),
    AREA(
        "Area", "square meters",
        linkedMapOf(
            "Square millimeters" to 1e-6, "Square centimeters" to 1e-4, "Square meters" to 1.0,
            "Square kilometers" to 1e6, "Square inches" to 0.00064516, "Square feet" to 0.09290304,
            "Square yards" to 0.83612736, "Acres" to 4046.8564224, "Hectares" to 10000.0
        )
    ),
    SPEED(
        "Speed", "meters/second",
        linkedMapOf(
            "Meters/second" to 1.0, "Kilometers/hour" to 0.2777777778, "Miles/hour" to 0.44704,
            "Knots" to 0.5144444444, "Feet/second" to 0.3048
        )
    ),
    DATA(
        "Data", "bytes",
        linkedMapOf(
            "Bytes" to 1.0, "Kilobytes (1000)" to 1e3, "Megabytes (1000)" to 1e6, "Gigabytes (1000)" to 1e9,
            "Terabytes (1000)" to 1e12, "Kibibytes (1024)" to 1024.0, "Mebibytes (1024)" to 1048576.0,
            "Gibibytes (1024)" to 1073741824.0, "Tebibytes (1024)" to 1099511627776.0
        )
    ),
    TIME(
        "Time", "seconds",
        linkedMapOf(
            "Milliseconds" to 0.001, "Seconds" to 1.0, "Minutes" to 60.0, "Hours" to 3600.0,
            "Days" to 86400.0, "Weeks" to 604800.0
        )
    );

    companion object {
        val ALL: List<UnitCategory> = entries
    }
}

object UnitEngine {

    fun convert(category: UnitCategory, value: Double, from: String, to: String): Result<Double> = runCatching {
        val fromFactor = category.units[from] ?: error("Unknown unit: $from")
        val toFactor = category.units[to] ?: error("Unknown unit: $to")
        value * fromFactor / toFactor
    }

    fun format(value: Double): String {
        if (!value.isFinite()) return "Invalid"
        val abs = kotlin.math.abs(value)
        return when {
            abs == 0.0 -> "0"
            abs >= 1e12 || abs < 1e-6 -> "%.6e".format(java.util.Locale.US, value)
            abs >= 1000 -> String.format(java.util.Locale.US, "%.2f", value)
            abs >= 1 -> String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
            else -> String.format(java.util.Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        }
    }
}

object TemperatureEngine {

    val units = listOf("Celsius", "Fahrenheit", "Kelvin")

    fun convert(value: Double, from: String, to: String): Double {
        val celsius = when (from) {
            "Celsius" -> value
            "Fahrenheit" -> (value - 32.0) * 5.0 / 9.0
            "Kelvin" -> value - 273.15
            else -> value
        }
        return when (to) {
            "Celsius" -> celsius
            "Fahrenheit" -> celsius * 9.0 / 5.0 + 32.0
            "Kelvin" -> celsius + 273.15
            else -> celsius
        }
    }

    fun isValid(value: Double, unit: String): Boolean = when (unit) {
        "Celsius" -> value >= -273.15
        "Fahrenheit" -> value >= -459.67
        "Kelvin" -> value >= 0.0
        else -> true
    }
}

object PercentageEngine {

    fun percentOf(percent: Double, value: Double): Double = value * percent / 100.0

    fun whatPercent(part: Double, whole: Double): Double = if (whole == 0.0) Double.NaN else part / whole * 100.0

    fun change(old: Double, new: Double): Double = if (old == 0.0) Double.NaN else (new - old) / old * 100.0
}

data class AgeResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val totalHours: Long,
    val nextBirthdayDays: Long,
    val nextBirthdayDate: String
)

object AgeEngine {

    fun calculate(birthDate: LocalDate, today: LocalDate = LocalDate.now()): AgeResult {
        require(!birthDate.isAfter(today)) { "Birth date is in the future" }
        val period = Period.between(birthDate, today)
        val totalDays = ChronoUnit.DAYS.between(birthDate, today)
        var next = birthDate.withYear(today.year)
        if (!next.isAfter(today)) next = next.plusYears(1)
        if (birthDate.month == java.time.Month.FEBRUARY && birthDate.dayOfMonth == 29 && !next.isLeapYear()) {
            next = LocalDate.of(next.year, 2, 28)
        }
        return AgeResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7,
            totalHours = totalDays * 24,
            nextBirthdayDays = ChronoUnit.DAYS.between(today, next),
            nextBirthdayDate = next.format(DateTimeFormatter.ISO_LOCAL_DATE)
        )
    }
}

object DateCalcEngine {

    fun add(date: LocalDate, amount: Long, unit: String): LocalDate = when (unit) {
        "Days" -> date.plusDays(amount)
        "Weeks" -> date.plusWeeks(amount)
        "Months" -> date.plusMonths(amount)
        "Years" -> date.plusYears(amount)
        else -> date.plusDays(amount)
    }

    fun difference(from: LocalDate, to: LocalDate): Map<String, Long> {
        val days = ChronoUnit.DAYS.between(from, to)
        return mapOf(
            "Days" to days,
            "Weeks" to days / 7,
            "Months" to ChronoUnit.MONTHS.between(from, to),
            "Years" to ChronoUnit.YEARS.between(from, to)
        )
    }
}

data class RandomResult(val values: List<String>, val error: String?)

object RandomEngine {

    fun generate(min: Double, max: Double, count: Int, decimals: Int, unique: Boolean, random: Random = Random.Default): RandomResult {
        if (max < min) return RandomResult(emptyList(), "Maximum must be greater than minimum")
        if (count < 1) return RandomResult(emptyList(), "Count must be at least 1")
        if (count > 10_000) return RandomResult(emptyList(), "Count must be 10,000 or fewer")
        if (decimals == 0 && unique) {
            val lo = kotlin.math.ceil(min).toLong()
            val hi = kotlin.math.floor(max).toLong()
            val available = hi - lo + 1
            if (available < count) return RandomResult(emptyList(), "Not enough unique integers in that range")
            val set = mutableSetOf<Long>()
            while (set.size < count) set.add((lo..hi).random(random))
            val sorted = if (unique) set.toList().sortedBy { _ -> random.nextInt() } else set.toList()
            return RandomResult(sorted.map { it.toString() }, null)
        }
        val values = List(count) {
            val raw = min + random.nextDouble() * (max - min)
            if (decimals <= 0) kotlin.math.round(raw).toLong().toString()
            else String.format(java.util.Locale.US, "%." + decimals + "f", raw)
        }
        return RandomResult(values, null)
    }
}

object CalculatorEngine {

    fun evaluate(expression: String): Double {
        val tokens = tokenize(expression)
        require(tokens.isNotEmpty()) { "Empty expression" }
        val rpn = toRpn(tokens)
        return evaluateRpn(rpn)
    }

    private sealed interface Token {
        data class Num(val value: Double) : Token
        data class Op(val symbol: String) : Token
        data class Func(val name: String) : Token
        data object ParenOpen : Token
        data object ParenClose : Token
    }

    private val functions = setOf("sin", "cos", "tan", "asin", "acos", "atan", "sqrt", "cbrt", "abs", "ln", "log", "round", "floor", "ceil")

    private fun tokenize(expression: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val src = expression.replace(" ", "")
        while (i < src.length) {
            val c = src[i]
            when {
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < src.length && (src[i].isDigit() || src[i] == '.')) i++
                    if (i < src.length && (src[i] == 'e' || src[i] == 'E')) {
                        i++
                        if (i < src.length && (src[i] == '+' || src[i] == '-')) i++
                        while (i < src.length && src[i].isDigit()) i++
                    }
                    val raw = src.substring(start, i)
                    tokens.add(Token.Num(raw.toDoubleOrNull() ?: error("Invalid number: $raw")))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < src.length && src[i].isLetter()) i++
                    val name = src.substring(start, i).lowercase()
                    when {
                        name == "pi" -> tokens.add(Token.Num(Math.PI))
                        name == "e" -> tokens.add(Token.Num(Math.E))
                        name in functions -> tokens.add(Token.Func(name))
                        else -> error("Unknown function or constant: $name")
                    }
                }
                c == '(' -> { tokens.add(Token.ParenOpen); i++ }
                c == ')' -> { tokens.add(Token.ParenClose); i++ }
                c == '+' || c == '-' || c == '*' || c == '/' || c == '%' || c == '^' -> { tokens.add(Token.Op(c.toString())); i++ }
                else -> error("Unexpected character: $c")
            }
        }
        return insertUnaryMinus(tokens)
    }

    private fun insertUnaryMinus(tokens: List<Token>): List<Token> {
        val out = mutableListOf<Token>()
        var previous: Token? = null
        for (token in tokens) {
            if (token is Token.Op && token.symbol == "-") {
                val prev = previous
                val unary = prev == null || prev is Token.Op || prev is Token.ParenOpen || prev is Token.Func
                out.add(if (unary) Token.Op("u-") else token)
            } else {
                out.add(token)
            }
            previous = token
        }
        return out
    }

    private fun precedence(op: String): Int = when (op) {
        "+", "-" -> 1
        "*", "/", "%" -> 2
        "u-" -> 3
        "^" -> 4
        else -> 0
    }

    private fun toRpn(tokens: List<Token>): List<Token> {
        val output = mutableListOf<Token>()
        val stack = ArrayDeque<Token>()
        for (token in tokens) {
            when (token) {
                is Token.Num -> output.add(token)
                is Token.Func -> stack.addLast(token)
                is Token.Op -> {
                    while (true) {
                        val top = stack.lastOrNull()
                        if (top is Token.Op) {
                            val shouldPop = if (token.symbol == "^" || token.symbol == "u-") precedence(top.symbol) > precedence(token.symbol) else precedence(top.symbol) >= precedence(token.symbol)
                            if (shouldPop) output.add(stack.removeLast()) else break
                        } else break
                    }
                    stack.addLast(token)
                }
                is Token.ParenOpen -> stack.addLast(token)
                is Token.ParenClose -> {
                    var found = false
                    while (stack.isNotEmpty()) {
                        val top = stack.removeLast()
                        if (top is Token.ParenOpen) { found = true; break }
                        output.add(top)
                    }
                    require(found) { "Mismatched parentheses" }
                    if (stack.lastOrNull() is Token.Func) output.add(stack.removeLast())
                }
            }
        }
        while (stack.isNotEmpty()) {
            val top = stack.removeLast()
            require(top !is Token.ParenOpen) { "Mismatched parentheses" }
            output.add(top)
        }
        return output
    }

    private fun evaluateRpn(rpn: List<Token>): Double {
        val stack = ArrayDeque<Double>()
        for (token in rpn) {
            when (token) {
                is Token.Num -> stack.addLast(token.value)
                is Token.Func -> {
                    require(stack.isNotEmpty()) { "Missing operand for ${token.name}" }
                    val v = stack.removeLast()
                    stack.addLast(applyFunction(token.name, v))
                }
                is Token.Op -> {
                    if (token.symbol == "u-") {
                        require(stack.isNotEmpty()) { "Missing operand" }
                        stack.addLast(-stack.removeLast())
                    } else {
                        require(stack.size >= 2) { "Missing operand" }
                        val b = stack.removeLast()
                        val a = stack.removeLast()
                        stack.addLast(applyOperator(token.symbol, a, b))
                    }
                }
                else -> error("Unexpected token")
            }
        }
        require(stack.size == 1) { "Malformed expression" }
        val result = stack.removeLast()
        require(result.isFinite()) { "Result is not a finite number" }
        return result
    }

    private fun applyFunction(name: String, v: Double): Double = when (name) {
        "sin" -> Math.sin(v)
        "cos" -> Math.cos(v)
        "tan" -> Math.tan(v)
        "asin" -> Math.asin(v)
        "acos" -> Math.acos(v)
        "atan" -> Math.atan(v)
        "sqrt" -> Math.sqrt(v)
        "cbrt" -> Math.cbrt(v)
        "abs" -> kotlin.math.abs(v)
        "ln" -> Math.log(v)
        "log" -> Math.log10(v)
        "round" -> kotlin.math.round(v)
        "floor" -> Math.floor(v)
        "ceil" -> Math.ceil(v)
        else -> error("Unknown function: $name")
    }

    private fun applyOperator(op: String, a: Double, b: Double): Double = when (op) {
        "+" -> a + b
        "-" -> a - b
        "*" -> a * b
        "/" -> {
            require(b != 0.0) { "Division by zero" }
            a / b
        }
        "%" -> {
            require(b != 0.0) { "Modulo by zero" }
            a % b
        }
        "^" -> a.pow(b)
        else -> error("Unknown operator: $op")
    }
}
