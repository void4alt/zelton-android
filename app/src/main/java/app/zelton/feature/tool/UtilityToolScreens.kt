package app.zelton.feature.tool

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.GhostButton
import app.zelton.designsystem.GradientButton
import app.zelton.designsystem.KeyValueTable
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.MonoBlock
import app.zelton.designsystem.OutputActions
import app.zelton.domain.ToolSpec
import app.zelton.tools.engine.AgeEngine
import app.zelton.tools.engine.CalculatorEngine
import app.zelton.tools.engine.DateCalcEngine
import app.zelton.tools.engine.JsonEngine
import app.zelton.tools.engine.JsonValue
import app.zelton.tools.engine.PercentageEngine
import app.zelton.tools.engine.QrEngine
import app.zelton.tools.engine.RandomEngine
import app.zelton.tools.engine.TemperatureEngine
import app.zelton.tools.engine.UnitCategory
import app.zelton.tools.engine.UnitEngine
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate
import java.util.Locale

@Composable
fun UtilityToolHost(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    when (toolId) {
        "unit-convert" -> UnitConverterTool(spec, onBack, viewModel, UnitCategory.LENGTH)
        "digital-storage" -> UnitConverterTool(spec, onBack, viewModel, UnitCategory.DATA)
        "temp-convert" -> TemperatureTool(spec, onBack, viewModel)
        "currency-convert" -> CurrencyTool(spec, onBack, viewModel)
        "percentage-calc" -> PercentageTool(spec, onBack, viewModel)
        "age-calc" -> AgeTool(spec, onBack, viewModel)
        "date-calc" -> DateTool(spec, onBack, viewModel)
        "stopwatch" -> StopwatchTool(spec, onBack, viewModel)
        "timer" -> TimerTool(spec, onBack, viewModel)
        "qr-scan" -> QrScanTool(spec, onBack, viewModel)
        "calculator" -> CalculatorTool(spec, onBack, viewModel)
        "random-number" -> RandomTool(spec, onBack, viewModel)
        "qr-generate" -> QrGenerateTool(spec, onBack, viewModel)
        else -> CalculatorTool(spec, onBack, viewModel)
    }
}

@Composable
private fun UnitConverterTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel, defaultCategory: UnitCategory) {
    var category by remember { mutableStateOf(defaultCategory) }
    val units = category.units.keys.toList()
    var from by remember { mutableStateOf(units.first()) }
    var to by remember { mutableStateOf(units.getOrElse(1) { units.first() }) }
    var value by remember { mutableStateOf("1") }
    var result by remember { mutableStateOf<String?>(null) }
    ToolPage(spec, onBack, viewModel) {
        if (spec.id == "unit-convert") {
            ChipsRow(UnitCategory.entries.map { it.label }, category.label) { label ->
                val next = UnitCategory.entries.first { it.label == label }
                category = next
                from = next.units.keys.first()
                to = next.units.keys.elementAtOrNull(1) ?: next.units.keys.first()
                result = null
            }
        }
        ChipsRow(category.units.keys.toList().take(6), from) { from = it }
        ChipsRow(category.units.keys.toList().drop(6).ifEmpty { category.units.keys.toList().take(6) }, to) { to = it }
        LabeledField(value = value, onValueChange = { value = it }, label = "Value in " + from)
        Spacer(Modifier.height(10.dp))
        RunButton("Convert", value.toDoubleOrNull() != null, false) {
            val input = value.toDoubleOrNull() ?: return@RunButton
            val converted = UnitEngine.convert(category, input, from, to).getOrNull()
            result = if (converted == null) null else UnitEngine.format(converted) + " " + to
            viewModel.record(spec.id, converted != null, "Converted " + from + " to " + to)
        }
        Spacer(Modifier.height(12.dp))
        result?.let {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(20.dp)
            ) {
                Text(it, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(8.dp))
            KeyValueTable(
                listOf(
                    "From" to (value + " " + from),
                    "To" to it,
                    "Category" to category.label
                )
            )
        }
    }
}

@Composable
private fun TemperatureTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var from by remember { mutableStateOf("Celsius") }
    var to by remember { mutableStateOf("Fahrenheit") }
    var value by remember { mutableStateOf("25") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    ToolPage(spec, onBack, viewModel) {
        ChipsRow(TemperatureEngine.units, from) { from = it }
        ChipsRow(TemperatureEngine.units, to) { to = it }
        LabeledField(value = value, onValueChange = { value = it }, label = "Temperature")
        Spacer(Modifier.height(10.dp))
        RunButton("Convert", value.toDoubleOrNull() != null, false) {
            val input = value.toDoubleOrNull() ?: return@RunButton
            if (!TemperatureEngine.isValid(input, from)) {
                error = "That value is below absolute zero for " + from
                result = null
            } else {
                val converted = TemperatureEngine.convert(input, from, to)
                result = String.format(Locale.US, "%.2f", converted) + " \u00b0" + if (to == "Celsius") "C" else if (to == "Fahrenheit") "F" else "K"
                error = null
                viewModel.record(spec.id, true, "Converted temperature")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        result?.let {
            Text(it, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CurrencyTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val defaults = mapOf(
        "USD" to 1.0, "EUR" to 0.92, "GBP" to 0.79, "JPY" to 149.0, "INR" to 83.3,
        "CAD" to 1.36, "AUD" to 1.52, "CHF" to 0.88, "CNY" to 7.24, "BRL" to 5.0,
        "MXN" to 17.1, "SEK" to 10.5, "PLN" to 4.0, "SGD" to 1.34, "KRW" to 1380.0,
        "ZAR" to 18.7, "AED" to 3.67, "TRY" to 34.5
    )
    var rates by remember { mutableStateOf(defaults) }
    var from by remember { mutableStateOf("USD") }
    var to by remember { mutableStateOf("EUR") }
    var amount by remember { mutableStateOf("100") }
    var result by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Built-in offline rates") }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val client = remember { OkHttpClient() }
    ToolPage(spec, onBack, viewModel) {
        Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        ChipsRow(rates.keys.toList(), from) { from = it }
        ChipsRow(rates.keys.toList(), to) { to = it }
        LabeledField(value = amount, onValueChange = { amount = it }, label = "Amount")
        Spacer(Modifier.height(8.dp))
        RunButton("Convert", amount.toDoubleOrNull() != null, false) {
            val value = amount.toDoubleOrNull() ?: return@RunButton
            val fromRate = rates[from] ?: return@RunButton
            val toRate = rates[to] ?: return@RunButton
            val converted = value / fromRate * toRate
            result = String.format(Locale.US, "%,.2f %s", converted, to)
            viewModel.record(spec.id, true, "Converted " + from + " to " + to)
        }
        Spacer(Modifier.height(8.dp))
        GhostButton(if (refreshing) "Refreshing..." else "Refresh live rates") {
            if (refreshing) return@GhostButton
            refreshing = true
            scope.launch {
                try {
                    val fetched = withContext(Dispatchers.IO) {
                        val request = Request.Builder().url("https://api.frankfurter.app/latest?from=USD").build()
                        client.newCall(request).execute().use { response ->
                            val body = response.body?.string() ?: error("Empty response")
                            val parsed = JsonEngine.parse(body) as? JsonValue.Obj ?: error("Unexpected response")
                            val ratesObj = parsed.entries.firstOrNull { it.first == "rates" }?.second as? JsonValue.Obj
                                ?: error("No rates in response")
                            val fresh = mutableMapOf("USD" to 1.0)
                            ratesObj.entries.forEach { entry ->
                                val num = entry.second as? JsonValue.Num
                                if (num != null) fresh[entry.first] = num.raw.toDoubleOrNull() ?: 1.0
                            }
                            fresh
                        }
                    }
                    rates = rates + fetched
                    status = "Live ECB rates loaded (frankfurter.app)"
                    error = null
                } catch (e: Exception) {
                    error = "Live refresh failed, offline rates still active: " + (e.message ?: "network error")
                } finally {
                    refreshing = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        result?.let {
            Text(it, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            KeyValueTable(listOf("From" to (amount + " " + from), "To" to it))
        }
    }
}

@Composable
private fun PercentageTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var mode by remember { mutableStateOf("Percent of value") }
    var a by remember { mutableStateOf("15") }
    var b by remember { mutableStateOf("200") }
    var result by remember { mutableStateOf<String?>(null) }
    ToolPage(spec, onBack, viewModel) {
        ChipsRow(listOf("Percent of value", "What percent", "Percent change"), mode) { mode = it; result = null }
        LabeledField(value = a, onValueChange = { a = it }, label = if (mode == "Percent change") "Old value" else "Value A")
        LabeledField(value = b, onValueChange = { b = it }, label = if (mode == "Percent change") "New value" else "Value B")
        Spacer(Modifier.height(10.dp))
        RunButton("Calculate", true, false) {
            val x = a.toDoubleOrNull()
            val y = b.toDoubleOrNull()
            if (x == null || y == null) {
                result = "Enter valid numbers"
                return@RunButton
            }
            result = when (mode) {
                "Percent of value" -> String.format(Locale.US, "%.2f", PercentageEngine.percentOf(x, y))
                "What percent" -> String.format(Locale.US, "%.2f%%", PercentageEngine.whatPercent(x, y))
                else -> {
                    val change = PercentageEngine.change(x, y)
                    if (change.isNaN()) "Cannot compute change from zero" else String.format(Locale.US, "%.2f%%", change)
                }
            }
            viewModel.record(spec.id, true, "Computed percentage")
        }
        Spacer(Modifier.height(12.dp))
        result?.let {
            Text(it, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AgeTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var year by remember { mutableStateOf("2000") }
    var month by remember { mutableStateOf("1") }
    var day by remember { mutableStateOf("1") }
    var rows by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    ToolPage(spec, onBack, viewModel) {
        Row {
            Box(Modifier.weight(1f)) { LabeledField(value = year, onValueChange = { year = it }, label = "Year") }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { LabeledField(value = month, onValueChange = { month = it }, label = "Month") }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { LabeledField(value = day, onValueChange = { day = it }, label = "Day") }
        }
        Spacer(Modifier.height(10.dp))
        RunButton("Calculate age", true, false) {
            try {
                val birth = LocalDate.of(year.toInt(), month.toInt(), day.toInt())
                val age = AgeEngine.calculate(birth)
                rows = listOf(
                    "Age" to (age.years.toString() + " years, " + age.months + " months, " + age.days + " days"),
                    "Total days" to age.totalDays.toString(),
                    "Total weeks" to age.totalWeeks.toString(),
                    "Total hours" to age.totalHours.toString(),
                    "Next birthday" to (age.nextBirthdayDays.toString() + " days (" + age.nextBirthdayDate + ")")
                )
                error = null
                viewModel.record(spec.id, true, "Calculated age")
            } catch (e: Exception) {
                error = "Enter a valid date"
                viewModel.record(spec.id, false, "Invalid date")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        rows?.let { KeyValueTable(it) }
    }
}

@Composable
private fun DateTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var mode by remember { mutableStateOf("Add / subtract") }
    var start by remember { mutableStateOf(LocalDate.now().toString()) }
    var end by remember { mutableStateOf(LocalDate.now().plusDays(30).toString()) }
    var amount by remember { mutableStateOf("30") }
    var unit by remember { mutableStateOf("Days") }
    var rows by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    ToolPage(spec, onBack, viewModel) {
        ChipsRow(listOf("Add / subtract", "Difference"), mode) { mode = it; rows = null }
        if (mode == "Add / subtract") {
            LabeledField(value = start, onValueChange = { start = it }, label = "Start date (YYYY-MM-DD)")
            LabeledField(value = amount, onValueChange = { amount = it }, label = "Amount (negative to subtract)")
            ChipsRow(listOf("Days", "Weeks", "Months", "Years"), unit) { unit = it }
        } else {
            LabeledField(value = start, onValueChange = { start = it }, label = "From date (YYYY-MM-DD)")
            LabeledField(value = end, onValueChange = { end = it }, label = "To date (YYYY-MM-DD)")
        }
        Spacer(Modifier.height(10.dp))
        RunButton("Calculate", true, false) {
            try {
                val startDate = LocalDate.parse(start.trim())
                if (mode == "Add / subtract") {
                    val result = DateCalcEngine.add(startDate, amount.toLongOrNull() ?: 0L, unit)
                    rows = listOf("Result" to result.toString(), "Input" to (start + " " + amount + " " + unit))
                } else {
                    val endDate = LocalDate.parse(end.trim())
                    val diff = DateCalcEngine.difference(startDate, endDate)
                    rows = diff.map { it.key to it.value.toString() }
                }
                error = null
                viewModel.record(spec.id, true, "Date calculation")
            } catch (e: Exception) {
                error = "Enter valid dates in YYYY-MM-DD format"
                viewModel.record(spec.id, false, "Invalid date")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        rows?.let { KeyValueTable(it) }
    }
}

@Composable
private fun StopwatchTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var running by remember { mutableStateOf(false) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var lastLap by remember { mutableLongStateOf(0L) }
    var laps by remember { mutableStateOf(listOf<Long>()) }
    LaunchedEffect(running) {
        if (running) {
            val startAt = System.currentTimeMillis() - elapsed
            while (running) {
                elapsed = System.currentTimeMillis() - startAt
                delay(31)
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                formatElapsed(elapsed),
                fontFamily = FontFamily.Monospace,
                fontSize = 42.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientButton(if (running) "Stop" else "Start", modifier = Modifier.weight(1f)) {
                running = !running
                viewModel.record(spec.id, true, if (running) "Stopwatch started" else "Stopwatch stopped")
            }
            GhostButton("Lap", modifier = Modifier.weight(1f)) {
                if (running) {
                    laps = laps + (elapsed - lastLap)
                    lastLap = elapsed
                }
            }
            GhostButton("Reset", modifier = Modifier.weight(1f)) {
                running = false
                elapsed = 0
                lastLap = 0
                laps = emptyList()
            }
        }
        if (laps.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            laps.forEachIndexed { index, lap ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text("Lap " + (index + 1), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(formatElapsed(lap), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun formatElapsed(ms: Long): String {
    val minutes = ms / 60000
    val seconds = (ms / 1000) % 60
    val centis = (ms % 1000) / 10
    return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
}

@Composable
private fun TimerTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var minutesText by remember { mutableStateOf("5") }
    var secondsText by remember { mutableStateOf("0") }
    var remaining by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(running) {
        if (running) {
            while (running && remaining > 0) {
                delay(200)
                remaining = (remaining - 200).coerceAtLeast(0)
            }
            if (remaining <= 0 && running) {
                running = false
                Toast.makeText(context, "Timer finished", Toast.LENGTH_LONG).show()
                viewModel.record(spec.id, true, "Timer finished")
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                formatCountdown(remaining),
                fontFamily = FontFamily.Monospace,
                fontSize = 42.sp,
                color = if (remaining <= 5000 && running) Color(0xFFF87171) else MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(12.dp))
        if (!armed) {
            Row {
                Box(Modifier.weight(1f)) { LabeledField(value = minutesText, onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } }, label = "Minutes") }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) { LabeledField(value = secondsText, onValueChange = { secondsText = it.filter { ch -> ch.isDigit() } }, label = "Seconds") }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientButton(if (running) "Pause" else "Start", modifier = Modifier.weight(1f)) {
                if (!armed) {
                    val total = (minutesText.toLongOrNull() ?: 0) * 60000 + (secondsText.toLongOrNull() ?: 0) * 1000
                    if (total > 0) {
                        remaining = total
                        armed = true
                        running = true
                    }
                } else {
                    running = !running
                }
            }
            GhostButton("Reset", modifier = Modifier.weight(1f)) {
                running = false
                armed = false
                remaining = 0
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Timer runs while the app is open. For background alerts use your device clock app.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatCountdown(ms: Long): String {
    val totalSeconds = (ms + 999) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@Composable
private fun QrScanTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var result by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val launcher = rememberLauncherForActivityResult(ScanContract()) { scanResult ->
        if (scanResult.contents != null) {
            result = scanResult.contents
            viewModel.record(spec.id, true, "Scanned QR content")
        }
    }
    ToolPage(spec, onBack, viewModel) {
        GradientButton("Open camera scanner", modifier = Modifier.fillMaxWidth()) {
            launcher.launch(ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("Scan a QR code")
                setBeepEnabled(false)
                setOrientationLocked(false)
            })
        }
        Spacer(Modifier.height(12.dp))
        result?.let { content ->
            KeyValueTable(listOf("Scanned content" to content))
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(content) },
                onSave = { exporter.saveText("qr-content.txt", content) },
                onShare = { exporter.share("qr-content.txt", "text/plain", content.toByteArray()) },
                onReset = { result = null }
            )
        }
    }
}

@Composable
private fun CalculatorTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var history by remember { mutableStateOf(listOf<String>()) }
    val exporter = rememberExporter(spec.id, viewModel)
    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = expression, onValueChange = { expression = it }, label = "Expression", placeholder = "2 + 3 * sqrt(16) ^ 2")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("+", "-", "*", "/", "^", "%", "(", ")").forEach { symbol ->
                GhostButton(symbol) { expression += symbol }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("sqrt(", "sin(", "cos(", "tan(", "log(", "ln(", "abs(").forEach { fn ->
                GhostButton(fn.removeSuffix("(")) { expression += fn }
            }
        }
        Spacer(Modifier.height(10.dp))
        RunButton("Evaluate", expression.isNotBlank(), false) {
            try {
                val value = CalculatorEngine.evaluate(expression)
                val formatted = if (value == Math.floor(value) && !value.isInfinite()) value.toLong().toString() else String.format(Locale.US, "%.10f", value).trimEnd('0').trimEnd('.')
                result = formatted
                history = (listOf(expression + " = " + formatted) + history).take(20)
                error = null
                viewModel.record(spec.id, true, "Evaluated expression")
            } catch (e: Exception) {
                error = e.message ?: "Invalid expression"
                viewModel.record(spec.id, false, e.message ?: "Invalid expression")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        result?.let {
            Text(it, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            OutputActions(
                onCopy = { exporter.copy(it) },
                onSave = { exporter.saveText("calculation.txt", it) },
                onShare = { exporter.share("calculation.txt", "text/plain", it.toByteArray()) },
                onReset = { expression = ""; result = null; error = null }
            )
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("History", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            history.forEach { entry ->
                Text(entry, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

@Composable
private fun RandomTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var minText by remember { mutableStateOf("1") }
    var maxText by remember { mutableStateOf("100") }
    var countText by remember { mutableStateOf("5") }
    var decimalsText by remember { mutableStateOf("0") }
    var unique by remember { mutableStateOf(true) }
    var values by remember { mutableStateOf<List<String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    ToolPage(spec, onBack, viewModel) {
        Row {
            Box(Modifier.weight(1f)) { LabeledField(value = minText, onValueChange = { minText = it }, label = "Min") }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { LabeledField(value = maxText, onValueChange = { maxText = it }, label = "Max") }
        }
        Row {
            Box(Modifier.weight(1f)) { LabeledField(value = countText, onValueChange = { countText = it }, label = "Count") }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { LabeledField(value = decimalsText, onValueChange = { decimalsText = it }, label = "Decimals (0-6)") }
        }
        SwitchRow("Unique values", unique) { unique = it }
        Spacer(Modifier.height(8.dp))
        RunButton("Generate", true, false) {
            val result = RandomEngine.generate(
                minText.toDoubleOrNull() ?: 0.0,
                maxText.toDoubleOrNull() ?: 100.0,
                countText.toIntOrNull() ?: 5,
                (decimalsText.toIntOrNull() ?: 0).coerceIn(0, 6),
                unique
            )
            values = result.values
            error = result.error
            viewModel.record(spec.id, result.error == null, result.error ?: "Generated random numbers")
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        values?.let { list ->
            MonoBlock(list.joinToString("\n"))
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(list.joinToString("\n")) },
                onSave = { exporter.saveText("random.txt", list.joinToString("\n")) },
                onShare = { exporter.share("random.txt", "text/plain", list.joinToString("\n").toByteArray()) },
                onReset = { values = null; error = null }
            )
        }
    }
}

@Composable
private fun QrGenerateTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var typeLabel by remember { mutableStateOf("Text") }
    var field1 by remember { mutableStateOf("") }
    var field2 by remember { mutableStateOf("") }
    var field3 by remember { mutableStateOf("") }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pngBytes by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    ToolPage(spec, onBack, viewModel) {
        ChipsRow(QrEngine.PayloadType.entries.map { it.label }, typeLabel) { typeLabel = it; bitmap = null; pngBytes = null }
        val type = QrEngine.PayloadType.entries.first { it.label == typeLabel }
        when (type) {
            QrEngine.PayloadType.TEXT, QrEngine.PayloadType.URL -> LabeledField(value = field1, onValueChange = { field1 = it }, label = if (type == QrEngine.PayloadType.URL) "URL" else "Text", singleLine = false, minLines = 3)
            QrEngine.PayloadType.WIFI -> {
                LabeledField(value = field1, onValueChange = { field1 = it }, label = "Wi-Fi name (SSID)")
                LabeledField(value = field2, onValueChange = { field2 = it }, label = "Password")
                ChipsRow(listOf("WPA", "WEP", "nopass"), if (field3.isEmpty()) "WPA" else field3) { field3 = it }
            }
            QrEngine.PayloadType.EMAIL -> {
                LabeledField(value = field1, onValueChange = { field1 = it }, label = "To")
                LabeledField(value = field2, onValueChange = { field2 = it }, label = "Subject")
                LabeledField(value = field3, onValueChange = { field3 = it }, label = "Body", singleLine = false, minLines = 2)
            }
            QrEngine.PayloadType.PHONE -> LabeledField(value = field1, onValueChange = { field1 = it }, label = "Phone number")
            QrEngine.PayloadType.SMS -> {
                LabeledField(value = field1, onValueChange = { field1 = it }, label = "Phone number")
                LabeledField(value = field2, onValueChange = { field2 = it }, label = "Message")
            }
            QrEngine.PayloadType.VCARD -> {
                LabeledField(value = field1, onValueChange = { field1 = it }, label = "Full name")
                LabeledField(value = field2, onValueChange = { field2 = it }, label = "Phone")
                LabeledField(value = field3, onValueChange = { field3 = it }, label = "Email")
            }
        }
        Spacer(Modifier.height(10.dp))
        RunButton("Generate QR code", true, false) {
            try {
                val payload = when (type) {
                    QrEngine.PayloadType.TEXT, QrEngine.PayloadType.URL -> QrEngine.buildPayload(type, mapOf("value" to field1))
                    QrEngine.PayloadType.WIFI -> QrEngine.buildPayload(type, mapOf("ssid" to field1, "password" to field2, "security" to field3.ifEmpty { "WPA" }))
                    QrEngine.PayloadType.EMAIL -> QrEngine.buildPayload(type, mapOf("to" to field1, "subject" to field2, "body" to field3))
                    QrEngine.PayloadType.PHONE -> QrEngine.buildPayload(type, mapOf("phone" to field1))
                    QrEngine.PayloadType.SMS -> QrEngine.buildPayload(type, mapOf("phone" to field1, "message" to field2))
                    QrEngine.PayloadType.VCARD -> QrEngine.buildPayload(type, mapOf("name" to field1, "phone" to field2, "email" to field3))
                }
                require(payload.isNotBlank()) { "Fill in at least one field" }
                val generated = QrEngine.generate(payload)
                bitmap = generated
                val stream = java.io.ByteArrayOutputStream()
                generated.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                pngBytes = stream.toByteArray()
                error = null
                viewModel.record(spec.id, true, "Generated QR code")
            } catch (e: Exception) {
                error = e.message
                viewModel.record(spec.id, false, e.message ?: "QR generation failed")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "QR code",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(12.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { pngBytes?.let { exporter.save("qr-code.png", "image/png", it) } },
                onShare = { pngBytes?.let { exporter.share("qr-code.png", "image/png", it) } },
                onReset = { bitmap = null; pngBytes = null }
            )
        }
    }
}
