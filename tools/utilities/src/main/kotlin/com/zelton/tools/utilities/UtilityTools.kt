package com.zelton.tools.utilities

import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.SecureRandom
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

object UtilityDescriptors {
    val unit = ToolDefinition(
        id = "util_unit",
        name = "Unit Converter",
        shortDescription = "Convert Length, Weight, Speed, Area, Volume and Digital Bytes offline",
        category = ToolCategory.UTILITIES,
        tags = listOf("unit", "convert", "length", "weight", "bytes"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 9,
        sampleInput = "10",
        options = listOf(
            ToolOption.SelectOption("category", "Category", listOf("Length (m/km/mi/ft)", "Weight (kg/lb/g)", "Speed (kmh/mph/mps)", "Bytes (B/KB/MB/GB)"), "Length (m/km/mi/ft)"),
            ToolOption.SelectOption("fromUnit", "Source Unit", listOf("Base (m/kg/kmh/MB)", "Secondary (km/lb/mph/GB)", "Tertiary (mi/g/mps/KB)", "Quaternary (ft/oz/kt/B)"), "Base (m/kg/kmh/MB)")
        ),
        actionLabel = "Convert Units"
    )

    val temperature = ToolDefinition(
        id = "util_temperature",
        name = "Temperature Converter",
        shortDescription = "Convert between Celsius, Fahrenheit and Kelvin accurately",
        category = ToolCategory.UTILITIES,
        tags = listOf("temperature", "celsius", "fahrenheit", "kelvin"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 26,
        sampleInput = "25",
        options = listOf(
            ToolOption.SelectOption("scale", "Input Scale", listOf("Celsius (°C)", "Fahrenheit (°F)", "Kelvin (K)"), "Celsius (°C)")
        ),
        actionLabel = "Convert Temperature"
    )

    val currency = ToolDefinition(
        id = "util_currency",
        name = "Currency Converter",
        shortDescription = "Convert currencies offline with editable/reference rates or optional live sync",
        category = ToolCategory.UTILITIES,
        tags = listOf("currency", "fx", "money", "exchange"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = false,
        requiresNetwork = true,
        popularRank = 22,
        sampleInput = "100",
        options = listOf(
            ToolOption.SelectOption("from", "From", listOf("USD", "EUR", "INR", "GBP", "JPY", "AUD", "CAD"), "USD"),
            ToolOption.SelectOption("to", "To", listOf("INR", "USD", "EUR", "GBP", "JPY", "AUD", "CAD"), "INR"),
            ToolOption.TextOption("customRate", "Manual Rate (blank = reference/live)", "", ""),
            ToolOption.ToggleOption("sendLive", "Fetch live FX rate (uses network)", false)
        ),
        actionLabel = "Convert Currency"
    )

    val percentage = ToolDefinition(
        id = "util_percent",
        name = "Percentage Calculator",
        shortDescription = "Compute X% of Y, % change and discount/markup calculations",
        category = ToolCategory.UTILITIES,
        tags = listOf("percentage", "discount", "math"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 30,
        options = listOf(
            ToolOption.TextOption("a", "Value A (or %)", "20", "20"),
            ToolOption.TextOption("b", "Value B (or Base)", "250", "250")
        ),
        actionLabel = "Calculate Percentages"
    )

    val age = ToolDefinition(
        id = "util_age",
        name = "Age Calculator",
        shortDescription = "Calculate exact age in years, months, days and next birthday countdown",
        category = ToolCategory.UTILITIES,
        tags = listOf("age", "birthday", "date"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 33,
        sampleInput = "1998-06-15",
        actionLabel = "Calculate Age"
    )

    val dateCalc = ToolDefinition(
        id = "util_date",
        name = "Date Calculator",
        shortDescription = "Find days between two ISO dates (YYYY-MM-DD) and add/subtract days",
        category = ToolCategory.UTILITIES,
        tags = listOf("date", "days", "difference"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 34,
        sampleInput = "2026-01-01",
        options = listOf(
            ToolOption.TextOption("endDate", "Second Date (YYYY-MM-DD)", "2026-12-31", "2026-12-31"),
            ToolOption.TextOption("offsetDays", "Add/Subtract Days from First Date", "30", "30")
        ),
        actionLabel = "Calculate Dates"
    )

    val stopwatchTimer = ToolDefinition(
        id = "util_stopwatch",
        name = "Stopwatch & Timer",
        shortDescription = "Precision lap stopwatch and configurable countdown timer",
        category = ToolCategory.UTILITIES,
        tags = listOf("stopwatch", "timer", "lap", "clock"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.NONE,
        popularRank = 18,
        specialUiKey = "stopwatch_timer",
        actionLabel = "Open Timer"
    )

    val qrScanner = ToolDefinition(
        id = "util_qr_scan",
        name = "QR Scanner",
        shortDescription = "Scan QR codes and barcodes offline using your device camera",
        category = ToolCategory.UTILITIES,
        tags = listOf("qr", "scanner", "camera", "barcode"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.NONE,
        popularRank = 10,
        specialUiKey = "qr_scanner",
        actionLabel = "Scan"
    )

    val calculator = ToolDefinition(
        id = "util_calculator",
        name = "Calculator",
        shortDescription = "Scientific expression calculator supporting trig, powers, roots and logs",
        category = ToolCategory.UTILITIES,
        tags = listOf("calculator", "math", "scientific"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.NONE,
        popularRank = 15,
        specialUiKey = "calculator",
        actionLabel = "Calculate"
    )

    val rng = ToolDefinition(
        id = "util_rng",
        name = "Random Number Generator",
        shortDescription = "Generate cryptographically unbiased random integers or floats in a range",
        category = ToolCategory.UTILITIES,
        tags = listOf("random", "rng", "dice", "numbers"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 28,
        options = listOf(
            ToolOption.TextOption("min", "Min", "1", "1"),
            ToolOption.TextOption("max", "Max", "100", "100"),
            ToolOption.SliderOption("count", "Count", 1f, 30f, 1f, 5f),
            ToolOption.ToggleOption("unique", "Unique values only", false)
        ),
        actionLabel = "Generate Numbers"
    )

    val all = listOf(unit, temperature, currency, percentage, age, dateCalc, stopwatchTimer, qrScanner, calculator, rng)
}

class UnitConverterTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.unit
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val value = request.textInput.trim().toDoubleOrNull()
            ?: return ToolExecutionResult.Error("Enter a numeric value")
        val cat = request.optionString("category", "Length (m/km/mi/ft)")
        val from = request.optionString("fromUnit", "Base (m/kg/kmh/MB)")
        val report = when {
            cat.startsWith("Length") -> {
                val meters = when {
                    from.startsWith("Secondary") -> value * 1000.0
                    from.startsWith("Tertiary") -> value * 1609.344
                    from.startsWith("Quaternary") -> value * 0.3048
                    else -> value
                }
                formatConversions(
                    "Meters (m)" to meters,
                    "Kilometers (km)" to meters / 1000.0,
                    "Miles (mi)" to meters / 1609.344,
                    "Feet (ft)" to meters / 0.3048,
                    "Inches (in)" to meters / 0.0254
                )
            }
            cat.startsWith("Weight") -> {
                val kg = when {
                    from.startsWith("Secondary") -> value * 0.45359237
                    from.startsWith("Tertiary") -> value / 1000.0
                    from.startsWith("Quaternary") -> value * 0.02834952
                    else -> value
                }
                formatConversions(
                    "Kilograms (kg)" to kg,
                    "Pounds (lb)" to kg / 0.45359237,
                    "Grams (g)" to kg * 1000.0,
                    "Ounces (oz)" to kg / 0.02834952
                )
            }
            cat.startsWith("Speed") -> {
                val kmh = when {
                    from.startsWith("Secondary") -> value * 1.609344
                    from.startsWith("Tertiary") -> value * 3.6
                    from.startsWith("Quaternary") -> value * 1.852
                    else -> value
                }
                formatConversions(
                    "km/h" to kmh,
                    "mph" to kmh / 1.609344,
                    "m/s" to kmh / 3.6,
                    "knots" to kmh / 1.852
                )
            }
            else -> {
                val bytes = when {
                    from.startsWith("Secondary") -> value * 1024.0 * 1024.0 * 1024.0
                    from.startsWith("Tertiary") -> value * 1024.0
                    from.startsWith("Quaternary") -> value
                    else -> value * 1024.0 * 1024.0
                }
                formatConversions(
                    "Bytes (B)" to bytes,
                    "KiB" to bytes / 1024.0,
                    "MiB" to bytes / (1024.0 * 1024.0),
                    "GiB" to bytes / (1024.0 * 1024.0 * 1024.0)
                )
            }
        }
        return ToolExecutionResult.TextOutput(text = report)
    }

    private fun formatConversions(vararg pairs: Pair<String, Double>): String =
        pairs.joinToString("\n") { (label, v) ->
            val fmt = String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
            "$label: $fmt"
        }
}

class TemperatureConverterTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.temperature
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val v = request.textInput.trim().toDoubleOrNull()
            ?: return ToolExecutionResult.Error("Enter a numeric temperature")
        val scale = request.optionString("scale", "Celsius (°C)")
        val c = when {
            scale.startsWith("Fahrenheit") -> (v - 32.0) * 5.0 / 9.0
            scale.startsWith("Kelvin") -> v - 273.15
            else -> v
        }
        val f = c * 9.0 / 5.0 + 32.0
        val k = c + 273.15
        return ToolExecutionResult.TextOutput(
            text = "Celsius: ${fmt(c)} °C\nFahrenheit: ${fmt(f)} °F\nKelvin: ${fmt(k)} K",
            stats = listOf(StatItem("°C", fmt(c)), StatItem("°F", fmt(f)), StatItem("K", fmt(k)))
        )
    }
    private fun fmt(d: Double) = String.format(Locale.US, "%.2f", d)
}

class CurrencyConverterTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.currency
    private val refUsdRates = mapOf(
        "USD" to 1.0, "EUR" to 0.92, "INR" to 84.5, "GBP" to 0.79,
        "JPY" to 150.0, "AUD" to 1.54, "CAD" to 1.40
    )
    private val client by lazy {
        OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).build()
    }

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val amount = request.textInput.trim().toDoubleOrNull()
            ?: return ToolExecutionResult.Error("Enter a numeric amount")
        val from = request.optionString("from", "USD")
        val to = request.optionString("to", "INR")
        val manual = request.optionString("customRate", "").trim().toDoubleOrNull()
        val live = request.optionBoolean("sendLive", false)

        var sourceLabel = "Offline reference rate"
        val rate = when {
            manual != null && manual > 0.0 -> {
                sourceLabel = "Manual rate"
                manual
            }
            live -> {
                val fetched = runCatching {
                    val req = Request.Builder().url("https://open.er-api.com/v6/latest/$from").build()
                    client.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        val root = Json.parseToJsonElement(body).jsonObject
                        root["rates"]?.jsonObject?.get(to)?.jsonPrimitive?.doubleOrNull
                    }
                }.getOrNull()
                if (fetched != null) {
                    sourceLabel = "Live FX sync"
                    fetched
                } else {
                    return ToolExecutionResult.Error("Live FX lookup failed. Disable live sync or enter a manual rate.")
                }
            }
            else -> {
                val rFrom = refUsdRates[from] ?: 1.0
                val rTo = refUsdRates[to] ?: 1.0
                rTo / rFrom
            }
        }
        val converted = amount * rate
        return ToolExecutionResult.TextOutput(
            text = "${String.format(Locale.US, "%.2f", amount)} $from = ${String.format(Locale.US, "%.2f", converted)} $to\nRate: 1 $from = ${String.format(Locale.US, "%.4f", rate)} $to\nSource: $sourceLabel",
            stats = listOf(StatItem("Result", "${String.format(Locale.US, "%.2f", converted)} $to"), StatItem("Source", sourceLabel))
        )
    }
}

class PercentageCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.percentage
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val a = request.optionString("a", "20").toDoubleOrNull() ?: return ToolExecutionResult.Error("Enter valid Value A")
        val b = request.optionString("b", "250").toDoubleOrNull() ?: return ToolExecutionResult.Error("Enter valid Value B")
        val pctOf = (a / 100.0) * b
        val isWhatPct = if (b != 0.0) (a / b) * 100.0 else Double.NaN
        val pctChange = if (a != 0.0) ((b - a) / a) * 100.0 else Double.NaN
        val aStr = fmt(a)
        val bStr = fmt(b)
        val out = buildString {
            appendLine("$aStr% of $bStr = ${fmt(pctOf)}")
            appendLine("$aStr is ${if (isWhatPct.isNaN()) "undefined" else "${fmt(isWhatPct)}%"} of $bStr")
            appendLine("% change ($aStr → $bStr) = ${if (pctChange.isNaN()) "undefined" else "${fmt(pctChange)}%"}")
            append("$bStr minus $aStr% = ${fmt(b - pctOf)} | plus $aStr% = ${fmt(b + pctOf)}")
        }
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("$aStr% of $bStr", fmt(pctOf))))
    }
    private fun fmt(v: Double) = String.format(Locale.US, "%.4f", v).trimEnd('0').trimEnd('.')
}

class AgeCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.age
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val birth = runCatching { LocalDate.parse(request.textInput.trim()) }.getOrElse {
            return ToolExecutionResult.Error("Enter birth date as YYYY-MM-DD (e.g. 1998-06-15)")
        }
        val today = LocalDate.now()
        if (birth.isAfter(today)) return ToolExecutionResult.Error("Birth date cannot be in the future")
        val period = Period.between(birth, today)
        val totalDays = ChronoUnit.DAYS.between(birth, today)
        var nextBday = birth.withYear(today.year)
        if (!nextBday.isAfter(today)) nextBday = nextBday.plusYears(1)
        val daysToNext = ChronoUnit.DAYS.between(today, nextBday)
        val out = buildString {
            appendLine("Age: ${period.years} years, ${period.months} months, ${period.days} days")
            appendLine("Total days lived: $totalDays")
            append("Next birthday in: $daysToNext days ($nextBday)")
        }
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Years", period.years.toString()), StatItem("Total Days", totalDays.toString())))
    }
}

class DateCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.dateCalc
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val d1 = runCatching { LocalDate.parse(request.textInput.trim()) }.getOrElse {
            return ToolExecutionResult.Error("Enter start date as YYYY-MM-DD")
        }
        val d2 = runCatching { LocalDate.parse(request.optionString("endDate", "").trim()) }.getOrElse {
            return ToolExecutionResult.Error("Enter valid second date as YYYY-MM-DD")
        }
        val offset = request.optionString("offsetDays", "0").toLongOrNull() ?: 0L
        val daysBetween = ChronoUnit.DAYS.between(d1, d2)
        val shifted = d1.plusDays(offset)
        val out = buildString {
            appendLine("Difference ($d1 → $d2): $daysBetween days (${kotlin.math.abs(daysBetween) / 7} weeks)")
            append("$d1 + ($offset days) = $shifted (${shifted.dayOfWeek})")
        }
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Days Between", daysBetween.toString()), StatItem("Shifted Date", shifted.toString())))
    }
}

class RandomNumberGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.rng
    private val rng = SecureRandom()
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val minVal = request.optionString("min", "1").toIntOrNull() ?: return ToolExecutionResult.Error("Invalid Min")
        val maxVal = request.optionString("max", "100").toIntOrNull() ?: return ToolExecutionResult.Error("Invalid Max")
        if (maxVal < minVal) return ToolExecutionResult.Error("Max must be >= Min")
        val count = request.optionInt("count", 5).coerceIn(1, 50)
        val unique = request.optionBoolean("unique", false)
        val span = (maxVal.toLong() - minVal.toLong() + 1L)
        if (unique && count > span) return ToolExecutionResult.Error("Range too small for $count unique numbers")
        val nums = if (unique) {
            val picked = LinkedHashSet<Int>()
            while (picked.size < count) {
                picked.add((minVal.toLong() + (rng.nextDouble() * span).toLong()).toInt())
            }
            picked.toList()
        } else {
            (1..count).map { (minVal.toLong() + (rng.nextDouble() * span).toLong()).toInt() }
        }
        return ToolExecutionResult.TextOutput(
            text = nums.joinToString("\n"),
            stats = listOf(StatItem("Generated", nums.size.toString()))
        )
    }
}

class InteractivePanelPlaceholderTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.stopwatchTimer
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult =
        ToolExecutionResult.TextOutput("Interactive panel active")
}

class CalculatorPlaceholderTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.calculator
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult =
        ToolExecutionResult.TextOutput("Calculator panel active")
}

class QrScannerPlaceholderTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.qrScanner
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult =
        ToolExecutionResult.TextOutput("QR Scanner panel active")
}

@Module
@InstallIn(SingletonComponent::class)
abstract class UtilityToolsBindModule {
    @Binds @IntoMap @StringKey("util_unit") abstract fun b1(t: UnitConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_temperature") abstract fun b2(t: TemperatureConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_currency") abstract fun b3(t: CurrencyConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_percent") abstract fun b4(t: PercentageCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_age") abstract fun b5(t: AgeCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_date") abstract fun b6(t: DateCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_stopwatch") abstract fun b7(t: InteractivePanelPlaceholderTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_calculator") abstract fun b8(t: CalculatorPlaceholderTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_qr_scan") abstract fun b9(t: QrScannerPlaceholderTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_rng") abstract fun b10(t: RandomNumberGeneratorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object UtilityDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = UtilityDescriptors.unit
    @Provides @IntoSet fun d2(): ToolDefinition = UtilityDescriptors.temperature
    @Provides @IntoSet fun d3(): ToolDefinition = UtilityDescriptors.currency
    @Provides @IntoSet fun d4(): ToolDefinition = UtilityDescriptors.percentage
    @Provides @IntoSet fun d5(): ToolDefinition = UtilityDescriptors.age
    @Provides @IntoSet fun d6(): ToolDefinition = UtilityDescriptors.dateCalc
    @Provides @IntoSet fun d7(): ToolDefinition = UtilityDescriptors.stopwatchTimer
    @Provides @IntoSet fun d8(): ToolDefinition = UtilityDescriptors.qrScanner
    @Provides @IntoSet fun d9(): ToolDefinition = UtilityDescriptors.calculator
    @Provides @IntoSet fun d10(): ToolDefinition = UtilityDescriptors.rng
}
