package com.zelton.tools.utilities

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.zelton.core.io.SafFileHelper
import com.zelton.core.math.MathExpressionEvaluator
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
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.SecureRandom
import java.time.DateTimeException
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.math.roundToLong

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
        actionLabel = "Calculate Percentages",
        specialUiKey = "util_finance_clock_studio"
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
        actionLabel = "Calculate Age",
        specialUiKey = "util_finance_clock_studio"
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
        actionLabel = "Calculate Dates",
        specialUiKey = "util_finance_clock_studio"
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
        shortDescription = "Scan QR codes and barcodes offline via live camera or gallery image with smart actions",
        category = ToolCategory.UTILITIES,
        tags = listOf("qr", "scanner", "camera", "barcode", "wifi", "url"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.TEXT,
        popularRank = 10,
        supportedExtensions = listOf("png", "jpg", "jpeg", "webp"),
        supportedFormatsLabel = "QR, Aztec, DataMatrix, PDF417, EAN-13/8, UPC-A/E, Code 128/39",
        specialUiKey = "qr_scanner",
        actionLabel = "Scan Image"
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
        actionLabel = "Generate Numbers",
        specialUiKey = "util_finance_clock_studio"
    )

    val worldClock = ToolDefinition(
        id = "util_world_clock",
        name = "World Clock",
        shortDescription = "View current local times across major global cities and UTC offsets offline",
        category = ToolCategory.UTILITIES,
        tags = listOf("world clock", "time", "timezone", "utc", "cities"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 19,
        addedOrder = 191,
        sampleInput = "",
        options = listOf(
            ToolOption.SelectOption("format24", "Clock Format", listOf("24-Hour", "12-Hour"), "24-Hour")
        ),
        actionLabel = "Show World Clock",
        specialUiKey = "util_finance_clock_studio"
    )

    val timeZoneConvert = ToolDefinition(
        id = "util_timezone_convert",
        name = "Time Zone Converter",
        shortDescription = "Convert dates and times accurately between any two IANA time zones (DST-aware)",
        category = ToolCategory.UTILITIES,
        tags = listOf("timezone", "convert", "utc", "ist", "est", "pst"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 21,
        addedOrder = 192,
        sampleInput = "2026-12-21 14:30",
        options = listOf(
            ToolOption.SelectOption("fromZone", "From Time Zone", listOf("UTC", "Asia/Kolkata", "America/New_York", "America/Los_Angeles", "Europe/London", "Europe/Berlin", "Asia/Tokyo", "Asia/Dubai", "Australia/Sydney"), "Asia/Kolkata"),
            ToolOption.SelectOption("toZone", "To Time Zone", listOf("UTC", "America/New_York", "America/Los_Angeles", "Europe/London", "Europe/Berlin", "Asia/Kolkata", "Asia/Tokyo", "Asia/Dubai", "Australia/Sydney"), "America/New_York")
        ),
        actionLabel = "Convert Time Zone",
        specialUiKey = "util_finance_clock_studio"
    )

    val loanEmi = ToolDefinition(
        id = "util_loan_emi",
        name = "Loan EMI Calculator",
        shortDescription = "Calculate monthly EMI, total interest payable and amortization schedule",
        category = ToolCategory.UTILITIES,
        tags = listOf("loan", "emi", "mortgage", "interest", "finance"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 16,
        addedOrder = 193,
        options = listOf(
            ToolOption.TextOption("principal", "Loan Principal", "500000", "500000"),
            ToolOption.TextOption("annualRate", "Annual Interest Rate (%)", "8.5", "8.5"),
            ToolOption.TextOption("tenureMonths", "Tenure (Months)", "60", "60")
        ),
        actionLabel = "Calculate EMI",
        specialUiKey = "util_finance_clock_studio"
    )

    val simpleInterest = ToolDefinition(
        id = "util_simple_interest",
        name = "Simple Interest Calculator",
        shortDescription = "Calculate simple interest, total maturity amount & annual interest breakdown",
        category = ToolCategory.UTILITIES,
        tags = listOf("simple interest", "finance", "rate", "principal"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 31,
        addedOrder = 194,
        options = listOf(
            ToolOption.TextOption("principal", "Principal Amount", "10000", "10000"),
            ToolOption.TextOption("rate", "Annual Rate (%)", "7.5", "7.5"),
            ToolOption.TextOption("years", "Time (Years)", "3", "3")
        ),
        actionLabel = "Calculate Simple Interest",
        specialUiKey = "util_finance_clock_studio"
    )

    val compoundInterest = ToolDefinition(
        id = "util_compound_interest",
        name = "Compound Interest Calculator",
        shortDescription = "Compute compound interest with configurable compounding frequency & yearly growth",
        category = ToolCategory.UTILITIES,
        tags = listOf("compound interest", "investment", "apy", "finance"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 20,
        addedOrder = 195,
        options = listOf(
            ToolOption.TextOption("principal", "Principal Amount", "10000", "10000"),
            ToolOption.TextOption("rate", "Annual Rate (%)", "8.0", "8.0"),
            ToolOption.TextOption("years", "Time (Years)", "5", "5"),
            ToolOption.SelectOption("frequency", "Compounding", listOf("Yearly (1)", "Half-Yearly (2)", "Quarterly (4)", "Monthly (12)", "Daily (365)"), "Monthly (12)")
        ),
        actionLabel = "Calculate Compound Interest",
        specialUiKey = "util_finance_clock_studio"
    )

    val all = listOf(
        unit, temperature, currency, percentage, age, dateCalc, stopwatchTimer, qrScanner, calculator, rng,
        worldClock, timeZoneConvert, loanEmi, simpleInterest, compoundInterest
    )
}

class UnitConverterTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.unit
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val value = request.textInput.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return ToolExecutionResult.Error("Enter a valid finite numeric value")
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
            val fmt = if (!v.isFinite()) "overflow" else String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
            "$label: $fmt"
        }
}

class TemperatureConverterTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.temperature
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val v = request.textInput.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return ToolExecutionResult.Error("Enter a valid finite numeric temperature")
        val scale = request.optionString("scale", "Celsius (°C)")
        val cRaw = when {
            scale.startsWith("Fahrenheit") -> (v - 32.0) * 5.0 / 9.0
            scale.startsWith("Kelvin") -> v - 273.15
            else -> v
        }
        val kRaw = cRaw + 273.15
        if (!kRaw.isFinite() || kRaw < -1e-6) {
            return ToolExecutionResult.Error("Temperature cannot be below absolute zero (0 K / -273.15 °C)")
        }
        val k = if (kRaw < 0.0) 0.0 else kRaw
        val c = k - 273.15
        val f = c * 9.0 / 5.0 + 32.0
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
        val amount = request.textInput.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return ToolExecutionResult.Error("Enter a valid finite numeric amount")
        val from = request.optionString("from", "USD")
        val to = request.optionString("to", "INR")
        val customRateRaw = request.optionString("customRate", "").trim()
        val manual = if (customRateRaw.isEmpty()) {
            null
        } else {
            customRateRaw.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                ?: return ToolExecutionResult.Error("Enter a valid positive manual exchange rate")
        }
        val live = request.optionBoolean("sendLive", false)

        var sourceLabel = "Offline reference rate"
        val rate = when {
            manual != null -> {
                sourceLabel = "Manual rate"
                manual
            }
            live -> {
                val fetched = try {
                    val req = Request.Builder().url("https://open.er-api.com/v6/latest/$from").build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else {
                            val body = resp.body?.string().orEmpty()
                            val root = Json.parseToJsonElement(body).jsonObject
                            root["rates"]?.jsonObject?.get(to)?.jsonPrimitive?.doubleOrNull
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    null
                }
                if (fetched != null && fetched.isFinite() && fetched > 0.0) {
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
        if (!converted.isFinite()) {
            return ToolExecutionResult.Error("Converted amount overflows numeric bounds")
        }
        return ToolExecutionResult.TextOutput(
            text = "${String.format(Locale.US, "%.2f", amount)} $from = ${String.format(Locale.US, "%.2f", converted)} $to\nRate: 1 $from = ${String.format(Locale.US, "%.4f", rate)} $to\nSource: $sourceLabel",
            stats = listOf(StatItem("Result", "${String.format(Locale.US, "%.2f", converted)} $to"), StatItem("Source", sourceLabel))
        )
    }
}

class PercentageCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.percentage
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val a = request.optionString("a", "20").trim().toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return ToolExecutionResult.Error("Enter valid Value A")
        val b = request.optionString("b", "250").trim().toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return ToolExecutionResult.Error("Enter valid Value B")
        val pctOf = (a / 100.0) * b
        if (!pctOf.isFinite() || !(b - pctOf).isFinite() || !(b + pctOf).isFinite()) {
            return ToolExecutionResult.Error("Percentage result overflows numeric bounds")
        }
        val isWhatPct = if (b != 0.0) ((a / b) * 100.0).takeIf { it.isFinite() } else null
        val pctChange = if (a != 0.0) (((b - a) / a) * 100.0).takeIf { it.isFinite() } else null
        val aStr = fmt(a)
        val bStr = fmt(b)
        val out = buildString {
            appendLine("$aStr% of $bStr = ${fmt(pctOf)}")
            appendLine("$aStr is ${if (isWhatPct == null) "undefined" else "${fmt(isWhatPct)}%"} of $bStr")
            appendLine("% change ($aStr → $bStr) = ${if (pctChange == null) "undefined" else "${fmt(pctChange)}%"}")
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
        val offsetRaw = request.optionString("offsetDays", "0").trim()
        val offset = if (offsetRaw.isEmpty()) 0L else offsetRaw.toLongOrNull()
            ?: return ToolExecutionResult.Error("Enter a valid integer number of offset days")
        val daysBetween = try {
            ChronoUnit.DAYS.between(d1, d2)
        } catch (_: Exception) {
            return ToolExecutionResult.Error("Date difference is out of supported bounds")
        }
        val shifted = try {
            d1.plusDays(offset)
        } catch (_: DateTimeException) {
            return ToolExecutionResult.Error("Resulting date is out of supported bounds")
        } catch (_: ArithmeticException) {
            return ToolExecutionResult.Error("Offset days value is out of supported bounds")
        }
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

    private fun nextUnbiasedInt(minVal: Int, maxVal: Int): Int {
        val span = maxVal.toLong() - minVal.toLong() + 1L
        if (span <= Int.MAX_VALUE.toLong()) {
            return (minVal.toLong() + rng.nextInt(span.toInt()).toLong()).toInt()
        }
        while (true) {
            val u = rng.nextInt().toLong() and 0xFFFF_FFFFL
            if (span == 0x1_0000_0000L) {
                return (minVal.toLong() + u).toInt()
            }
            val limit = (0x1_0000_0000L / span) * span
            if (u < limit) {
                return (minVal.toLong() + (u % span)).toInt()
            }
        }
    }

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val minVal = request.optionString("min", "1").trim().toIntOrNull() ?: return ToolExecutionResult.Error("Invalid Min")
        val maxVal = request.optionString("max", "100").trim().toIntOrNull() ?: return ToolExecutionResult.Error("Invalid Max")
        if (maxVal < minVal) return ToolExecutionResult.Error("Max must be >= Min")
        val count = request.optionInt("count", 5).coerceIn(1, 50)
        val unique = request.optionBoolean("unique", false)
        val span = maxVal.toLong() - minVal.toLong() + 1L
        if (unique && count > span) return ToolExecutionResult.Error("Range too small for $count unique numbers")
        val nums = if (unique) {
            val picked = LinkedHashSet<Int>()
            while (picked.size < count) {
                picked.add(nextUnbiasedInt(minVal, maxVal))
            }
            picked.toList()
        } else {
            List(count) { nextUnbiasedInt(minVal, maxVal) }
        }
        return ToolExecutionResult.TextOutput(
            text = nums.joinToString("\n"),
            stats = listOf(StatItem("Generated", nums.size.toString()))
        )
    }
}

class StopwatchTimerTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.stopwatchTimer

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val minutesRaw = request.options["minutes"]?.trim()
        val secondsRaw = request.options["seconds"]?.trim()
        val textRaw = request.textInput.trim()

        val hasMinutesOpt = !minutesRaw.isNullOrEmpty()
        val hasSecondsOpt = !secondsRaw.isNullOrEmpty()

        val minutes = if (hasMinutesOpt) {
            minutesRaw!!.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                ?: return ToolExecutionResult.Error("Enter valid non-negative minutes")
        } else null

        val seconds = if (hasSecondsOpt) {
            secondsRaw!!.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                ?: return ToolExecutionResult.Error("Enter valid non-negative seconds")
        } else null

        val totalSeconds = when {
            textRaw.isNotEmpty() -> {
                if (textRaw.contains(':')) {
                    val parts = textRaw.split(':')
                    if (parts.size != 2) {
                        return ToolExecutionResult.Error("Enter duration as MM:SS or seconds")
                    }
                    val m = parts[0].trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                        ?: return ToolExecutionResult.Error("Invalid minutes in MM:SS")
                    val s = parts[1].trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                        ?: return ToolExecutionResult.Error("Invalid seconds in MM:SS")
                    m * 60.0 + s
                } else {
                    textRaw.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
                        ?: return ToolExecutionResult.Error("Enter a valid non-negative duration in seconds")
                }
            }
            minutes != null || seconds != null -> (minutes ?: 0.0) * 60.0 + (seconds ?: 0.0)
            else -> 300.0
        }

        if (!totalSeconds.isFinite() || totalSeconds > 3_600_000.0) {
            return ToolExecutionResult.Error("Timer duration is out of supported bounds")
        }

        val totalMs = (totalSeconds * 1000.0).roundToLong()
        val formattedTimer = formatMillis(totalMs)
        val wholeSec = totalMs / 1000L
        val dispMin = wholeSec / 60L
        val dispSec = wholeSec % 60L

        return ToolExecutionResult.TextOutput(
            text = "Countdown Timer: $formattedTimer (${dispMin}m ${dispSec}s)\nStopwatch Baseline: 00:00.0",
            stats = listOf(
                StatItem("Timer", formattedTimer),
                StatItem("Stopwatch", "00:00.0")
            )
        )
    }

    private fun formatMillis(ms: Long): String {
        val totalSec = ms / 1000L
        val min = totalSec / 60L
        val sec = totalSec % 60L
        val tenths = (ms % 1000L) / 100L
        return String.format(Locale.US, "%02d:%02d.%d", min, sec, tenths)
    }
}

class CalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.calculator

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val expr = request.textInput.trim()
        if (expr.isEmpty()) {
            return ToolExecutionResult.Error("Enter a math expression (e.g. 2 + 2 * 3, sqrt(16), sin(30))")
        }
        return when (val eval = MathExpressionEvaluator.evaluateDetailed(expr)) {
            is MathExpressionEvaluator.EvalResult.Success -> ToolExecutionResult.TextOutput(
                text = eval.formatted,
                stats = listOf(
                    StatItem("Expression", expr),
                    StatItem("Result", eval.formatted)
                )
            )
            is MathExpressionEvaluator.EvalResult.Failure -> ToolExecutionResult.Error(eval.reason)
        }
    }
}

class QrScannerTool @Inject constructor(
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = UtilityDescriptors.qrScanner

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull()
            ?: return ToolExecutionResult.Error("Select an image or use the live camera scanner")
        var bitmap: Bitmap? = null
        val reader = MultiFormatReader()
        return try {
            val bytes = saf.readBytes(uri, maxBytes = 48L * 1024L * 1024L)
            if (bytes.isEmpty()) {
                return ToolExecutionResult.Error("Image file is empty (0 bytes)")
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return ToolExecutionResult.Error("Unsupported or corrupted image file")
            }
            val maxDim = 2048
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            var decoded: Bitmap? = null
            var lastOom: OutOfMemoryError? = null
            for (attempt in 0..1) {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                try {
                    decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    break
                } catch (oom: OutOfMemoryError) {
                    lastOom = oom
                    sample *= 2
                }
            }
            if (decoded == null && lastOom != null) {
                return ToolExecutionResult.Error("Image is too large to decode into memory")
            }
            bitmap = decoded
            val bmp = bitmap ?: return ToolExecutionResult.Error("Unable to decode image file")
            if (bmp.width <= 0 || bmp.height <= 0) {
                return ToolExecutionResult.Error("Unsupported or corrupted image file")
            }

            val width = bmp.width
            val height = bmp.height
            val pixels = IntArray(width * height)
            bmp.getPixels(pixels, 0, width, 0, 0, width, height)
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.ALSO_INVERTED to true
            )
            val (result, rotationDeg) = decodeWithRotationFallback(reader, pixels, width, height, hints)
                ?: return ToolExecutionResult.Error("No QR code or barcode detected in image")
            ToolExecutionResult.TextOutput(
                text = result.text,
                stats = listOf(
                    StatItem("Format", result.barcodeFormat.name),
                    StatItem("Length", "${result.text.length} chars"),
                    StatItem("Rotation", "${rotationDeg}°")
                ),
                secondaryPreview = result.barcodeFormat.name
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: ReaderException) {
            ToolExecutionResult.Error("No QR code or barcode detected in image")
        } catch (e: Exception) {
            ToolExecutionResult.Error("QR scan failed: ${e.message}")
        } finally {
            reader.reset()
            bitmap?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun decodeWithRotationFallback(
        reader: MultiFormatReader,
        pixels: IntArray,
        width: Int,
        height: Int,
        hints: Map<DecodeHintType, Any>
    ): Pair<Result, Int>? {
        val rotations = intArrayOf(0, 90, 180, 270)
        for (deg in rotations) {
            val (rotPixels, rotW, rotH) = rotatePixels(pixels, width, height, deg)
            val source = RGBLuminanceSource(rotW, rotH, rotPixels)
            val hybrid = BinaryBitmap(HybridBinarizer(source))
            val decodedHybrid = try {
                reader.decode(hybrid, hints)
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
            if (decodedHybrid != null) return decodedHybrid to deg

            val global = BinaryBitmap(GlobalHistogramBinarizer(source))
            val decodedGlobal = try {
                reader.decode(global, hints)
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
            if (decodedGlobal != null) return decodedGlobal to deg
        }
        return null
    }

    private fun rotatePixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        degrees: Int
    ): Triple<IntArray, Int, Int> {
        return when (degrees) {
            90 -> {
                val out = IntArray(pixels.size)
                for (y in 0 until height) {
                    val rowOffset = y * width
                    val destCol = height - 1 - y
                    for (x in 0 until width) {
                        out[x * height + destCol] = pixels[rowOffset + x]
                    }
                }
                Triple(out, height, width)
            }
            180 -> {
                val out = IntArray(pixels.size)
                val last = pixels.size - 1
                for (i in pixels.indices) {
                    out[last - i] = pixels[i]
                }
                Triple(out, width, height)
            }
            270 -> {
                val out = IntArray(pixels.size)
                for (y in 0 until height) {
                    val rowOffset = y * width
                    for (x in 0 until width) {
                        val destRow = width - 1 - x
                        out[destRow * height + y] = pixels[rowOffset + x]
                    }
                }
                Triple(out, height, width)
            }
            else -> Triple(pixels, width, height)
        }
    }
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
    @Binds @IntoMap @StringKey("util_stopwatch") abstract fun b7(t: StopwatchTimerTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_calculator") abstract fun b8(t: CalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_qr_scan") abstract fun b9(t: QrScannerTool): ZeltonTool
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
