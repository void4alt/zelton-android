package com.zelton.tools.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.zelton.core.io.SafFileHelper
import com.zelton.core.rust.ZeltonNativeBridge
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ZeltonTool
import com.zelton.tools.developer.JsonEngine
import com.zelton.tools.developer.JsonParseOutcome
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.security.SecureRandom
import java.util.Locale
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

class ExcelToJsonTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = DataDescriptors.excelToJson
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an .xlsx Excel file")
        val sheetIdx = request.optionInt("sheetIndex", 1).coerceAtLeast(1)
        val hasHeader = request.optionBoolean("hasHeader", true)
        return try {
            val rows = saf.openInputStream(uri)?.use { OoxmlXlsxCodec.readSheetRows(it, sheetIdx) }
                ?: return ToolExecutionResult.Error("Unable to open Excel file")
            if (rows.isEmpty()) return ToolExecutionResult.Error("Worksheet is empty")
            val jsonArray = if (!hasHeader) {
                JsonArray(rows.map { r -> JsonArray(r.map { toJsonCell(it) }) })
            } else {
                val headers = rows.first().mapIndexed { i, h -> h.ifBlank { "col_${i + 1}" } }
                JsonArray(rows.drop(1).map { r ->
                    JsonObject(headers.mapIndexed { i, h -> h to toJsonCell(r.getOrElse(i) { "" }) }.toMap())
                })
            }
            val formatted = JsonEngine.format(jsonArray)
            ToolExecutionResult.TextOutput(
                text = formatted,
                extension = "json",
                mimeType = "application/json",
                stats = listOf(StatItem("Rows", (if (hasHeader) rows.size - 1 else rows.size).coerceAtLeast(0).toString()))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("XLSX to JSON failed: ${e.message}")
        }
    }

    private fun toJsonCell(raw: String): kotlinx.serialization.json.JsonElement {
        val t = raw.trim()
        if (t.isEmpty() || t.equals("null", true)) return JsonNull
        if (t.equals("true", true)) return JsonPrimitive(true)
        if (t.equals("false", true)) return JsonPrimitive(false)
        val unsigned = t.trimStart('-', '+')
        val hasLeadingZeroCode = unsigned.length > 1 && unsigned[0] == '0' && unsigned[1] != '.'
        if (!hasLeadingZeroCode) {
            t.toLongOrNull()?.let { return JsonPrimitive(it) }
            t.toDoubleOrNull()?.takeIf { it.isFinite() }?.let { return JsonPrimitive(it) }
        }
        return JsonPrimitive(raw)
    }
}

class JsonToExcelTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = DataDescriptors.jsonToExcel
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val parsed = JsonEngine.parse(request.textInput)
        if (parsed is JsonParseOutcome.Invalid) return ToolExecutionResult.Error(parsed.message, parsed.line, parsed.column)
        val el = (parsed as JsonParseOutcome.Valid).element
        if (el !is JsonArray || el.isEmpty()) return ToolExecutionResult.Error("Provide a non-empty JSON array of objects")
        val objects = el.filterIsInstance<JsonObject>()
        if (objects.isEmpty()) return ToolExecutionResult.Error("JSON array must contain objects")
        val headers = LinkedHashSet<String>()
        objects.forEach { headers.addAll(it.keys) }
        val headerList = headers.toList()
        val rows = buildList {
            add(headerList)
            objects.forEach { obj ->
                add(headerList.map { k ->
                    when (val v = obj[k]) {
                        null, is JsonNull -> ""
                        is JsonPrimitive -> v.content
                        else -> v.toString()
                    }
                })
            }
        }
        val sheetName = request.optionString("sheetName", "Data")
        val out = saf.createOutputFile("zelton_export.xlsx")
        OoxmlXlsxCodec.writeWorkbook(rows, out, sheetName)
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(out.absolutePath, out.name, SafFileHelper.inferMimeType("a.xlsx"), out.length())),
            stats = listOf(StatItem("Rows", objects.size.toString()), StatItem("Cols", headerList.size.toString())),
            message = "Exported ${objects.size} row(s) to XLSX"
        )
    }
}

class ExcelToCsvTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = DataDescriptors.excelToCsv
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select an .xlsx Excel file")
        val sheetIdx = request.optionInt("sheetIndex", 1).coerceAtLeast(1)
        return try {
            val rows = saf.openInputStream(uri)?.use { OoxmlXlsxCodec.readSheetRows(it, sheetIdx) }
                ?: return ToolExecutionResult.Error("Unable to open Excel file")
            if (rows.isEmpty()) return ToolExecutionResult.Error("Worksheet is empty")
            val csv = CsvCodec.format(rows)
            ToolExecutionResult.TextOutput(
                text = csv,
                extension = "csv",
                mimeType = "text/csv",
                stats = listOf(StatItem("Rows", rows.size.toString()))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("XLSX to CSV failed: ${e.message}")
        }
    }
}

class TsvToCsvTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.tsvToCsv
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter TSV data")
        return try {
            val rows = CsvCodec.parse(request.textInput, '\t')
            if (rows.isEmpty()) return ToolExecutionResult.Error("No rows found")
            val csv = CsvCodec.format(rows, ',')
            ToolExecutionResult.TextOutput(csv, extension = "csv", mimeType = "text/csv", stats = listOf(StatItem("Rows", rows.size.toString())))
        } catch (e: Exception) {
            ToolExecutionResult.Error("TSV parse failed: ${e.message}")
        }
    }
}

class SpreadsheetFormulaHelperTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.formulaHelper
    private val catalog = listOf(
        Triple("XLOOKUP", "=XLOOKUP(lookup_val, lookup_arr, return_arr, [if_not_found])", "Modern replacement for VLOOKUP/HLOOKUP; works left or right without column index."),
        Triple("VLOOKUP", "=VLOOKUP(key, range, col_index, FALSE)", "Vertical lookup in leftmost column; always pass FALSE for exact match."),
        Triple("INDEX / MATCH", "=INDEX(return_range, MATCH(key, lookup_range, 0))", "Flexible two-way lookup resilient to inserted columns."),
        Triple("SUMIFS", "=SUMIFS(sum_range, crit_range1, crit1, ...)", "Conditional sum across multiple AND criteria."),
        Triple("COUNTIFS", "=COUNTIFS(range1, crit1, range2, crit2)", "Count rows matching multiple conditions."),
        Triple("IFERROR", "=IFERROR(value, fallback)", "Catch #N/A, #DIV/0!, #VALUE! cleanly with a fallback value."),
        Triple("TEXT", "=TEXT(value, \"yyyy-mm-dd\")", "Format numbers or dates into custom string patterns."),
        Triple("UNIQUE & FILTER", "=UNIQUE(FILTER(A2:B100, B2:B100>50))", "Dynamic array extraction in Excel 365 & Google Sheets.")
    )

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val q = request.textInput.trim().lowercase(Locale.ROOT)
        val matches = if (q.isEmpty()) catalog else catalog.filter { (name, syn, desc) ->
            name.lowercase(Locale.ROOT).contains(q) || syn.lowercase(Locale.ROOT).contains(q) || desc.lowercase(Locale.ROOT).contains(q)
        }
        if (matches.isEmpty()) return ToolExecutionResult.Error("No spreadsheet formula matched '$q'")
        val out = matches.joinToString("\n\n") { (n, s, d) -> "$n\n  Syntax: $s\n  Notes: $d" }
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Formulas", matches.size.toString())))
    }
}

class DuplicateDataFinderTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.duplicateFinder
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter CSV data")
        if (ZeltonNativeBridge.isLoaded) {
            val nativeStats = ZeltonNativeBridge.columnStats(request.textInput, ',')
            if (nativeStats != null && !nativeStats.startsWith("Empty dataset")) {
                val headerMatch = Regex("""Rows:\s*(\d+)\s*\|\s*Columns:\s*(\d+)""").find(nativeStats)
                val rowCount = headerMatch?.groupValues?.getOrNull(1) ?: "0"
                val colCount = headerMatch?.groupValues?.getOrNull(2) ?: "0"
                return ToolExecutionResult.TextOutput(
                    nativeStats,
                    stats = listOf(StatItem("Columns", colCount), StatItem("Rows", rowCount))
                )
            }
        }
        val rows = CsvCodec.parse(request.textInput, ',')
        if (rows.size < 2) return ToolExecutionResult.Error("Provide header and at least one data row")
        val header = rows.first()
        val keyCol = request.optionString("keyColumn", "").trim()
        val colIdx = if (keyCol.isEmpty()) -1 else header.indexOfFirst { it.equals(keyCol, ignoreCase = true) }
        if (keyCol.isNotEmpty() && colIdx < 0) {
            return ToolExecutionResult.Error("Column '$keyCol' not found in header (${header.joinToString(", ")})")
        }
        val counts = LinkedHashMap<String, Int>()
        val firstRow = LinkedHashMap<String, List<String>>()
        rows.drop(1).forEach { r ->
            val key = if (colIdx >= 0) r.getOrElse(colIdx) { "" } else r.joinToString("|")
            counts[key] = (counts[key] ?: 0) + 1
            firstRow.putIfAbsent(key, r)
        }
        val dups = counts.filterValues { it > 1 }
        val dedupedCsv = CsvCodec.format(listOf(header) + firstRow.values)
        val report = buildString {
            appendLine("Total Data Rows: ${rows.size - 1}")
            appendLine("Unique Keys: ${counts.size}")
            appendLine("Duplicate Keys Found: ${dups.size}")
            if (dups.isNotEmpty()) {
                appendLine()
                appendLine("Duplicates:")
                dups.forEach { (k, c) -> appendLine("• \"$k\" appears $c times") }
            }
            appendLine()
            appendLine("--- Deduplicated CSV ---")
            appendLine(dedupedCsv)
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = report,
            extension = "txt",
            stats = listOf(StatItem("Duplicates", dups.size.toString()), StatItem("Unique", counts.size.toString()))
        )
    }
}

class PiiAnonymizerTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.anonymizer
    private val emailRegex = Regex("\\b([A-Za-z0-9._%+-])[A-Za-z0-9._%+-]*@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})\\b")
    private val phoneRegex = Regex("(\\+?\\d{1,3}[-\\s.]?)?\\(?\\d{3,5}\\)?[-\\s.]?\\d{3,4}[-\\s.]?\\d{3,4}")
    private val cardRegex = Regex("\\b(?:\\d[ -]*?){13,16}\\b")
    private val panRegex = Regex("\\b[A-Z]{5}\\d{4}[A-Z]\\b")
    private val ssnRegex = Regex("\\b\\d{3}-\\d{2}-\\d{4}\\b")

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter text, CSV or JSON to anonymize")
        val fullRedact = request.optionString("mode", "").startsWith("Full")
        var hits = 0
        var text = request.textInput
        text = emailRegex.replace(text) { m ->
            hits++
            if (fullRedact) "[EMAIL_REDACTED]" else "${m.groupValues[1]}***@${m.groupValues[2]}"
        }
        text = cardRegex.replace(text) { m ->
            hits++
            val digits = m.value.filter(Char::isDigit)
            if (fullRedact || digits.length < 4) "[CARD_REDACTED]" else "****-****-****-${digits.takeLast(4)}"
        }
        text = ssnRegex.replace(text) { m ->
            hits++
            if (fullRedact) "[SSN_REDACTED]" else "***-**-${m.value.takeLast(4)}"
        }
        text = panRegex.replace(text) { m ->
            hits++
            if (fullRedact) "[PAN_REDACTED]" else "*****${m.value.substring(5)}"
        }
        text = phoneRegex.replace(text) { m ->
            val digits = m.value.filter(Char::isDigit)
            if (digits.length in 7..15) {
                hits++
                if (fullRedact) "[PHONE_REDACTED]" else "***-***-${digits.takeLast(4)}"
            } else m.value
        }
        return ToolExecutionResult.TextOutput(text, stats = listOf(StatItem("PII Masked", hits.toString())))
    }
}

class RandomDatasetGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.randomDataset
    private val rng = SecureRandom()
    private val names = listOf("Ada", "Ravi", "Maya", "Leo", "Zara", "Kiran", "Noah", "Priya", "Liam", "Diya")
    private val cities = listOf("Pune", "Bengaluru", "Mumbai", "Seattle", "London", "Tokyo", "Berlin", "Toronto")

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val count = request.optionInt("rows", 15).coerceIn(1, 500)
        val isJson = request.optionString("format", "CSV") == "JSON"
        val rows = (1..count).map { id ->
            val n = names[rng.nextInt(names.size)]
            val c = cities[rng.nextInt(cities.size)]
            val score = 55 + rng.nextInt(46)
            listOf(id.toString(), n, "${n.lowercase(Locale.ROOT)}$id@example.org", c, score.toString())
        }
        val out = if (isJson) {
            val arr = JsonArray(rows.map { r ->
                JsonObject(
                    mapOf(
                        "id" to JsonPrimitive(r[0].toInt()),
                        "name" to JsonPrimitive(r[1]),
                        "email" to JsonPrimitive(r[2]),
                        "city" to JsonPrimitive(r[3]),
                        "score" to JsonPrimitive(r[4].toInt())
                    )
                )
            })
            JsonEngine.format(arr)
        } else {
            CsvCodec.format(listOf(listOf("id", "name", "email", "city", "score")) + rows)
        }
        return ToolExecutionResult.TextOutput(
            text = out,
            extension = if (isJson) "json" else "csv",
            mimeType = if (isJson) "application/json" else "text/csv",
            stats = listOf(StatItem("Rows", count.toString()))
        )
    }
}

class ColumnStatisticsTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.columnStats
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter CSV data")
        if (ZeltonNativeBridge.isLoaded) {
            val nativeStats = ZeltonNativeBridge.columnStats(request.textInput, ',')
            if (nativeStats != null && !nativeStats.startsWith("Empty dataset")) {
                val headerMatch = Regex("""Rows:\s*(\d+)\s*\|\s*Columns:\s*(\d+)""").find(nativeStats)
                val rowCount = headerMatch?.groupValues?.getOrNull(1) ?: "0"
                val colCount = headerMatch?.groupValues?.getOrNull(2) ?: "0"
                return ToolExecutionResult.TextOutput(
                    nativeStats,
                    stats = listOf(StatItem("Columns", colCount), StatItem("Rows", rowCount))
                )
            }
        }
        val rows = CsvCodec.parse(request.textInput, ',')
        if (rows.size < 2) return ToolExecutionResult.Error("CSV must contain header and data rows")
        val header = rows.first()
        val data = rows.drop(1)
        val out = buildString {
            appendLine("Column Statistics (${data.size} rows, ${header.size} columns)")
            appendLine()
            header.forEachIndexed { colIdx, colName ->
                val rawVals = data.map { it.getOrElse(colIdx) { "" }.trim() }
                val nonEmpty = rawVals.filter { it.isNotEmpty() }
                val nulls = rawVals.size - nonEmpty.size
                val unique = nonEmpty.toSet().size
                val nums = nonEmpty.mapNotNull { it.toDoubleOrNull()?.takeIf { d -> d.isFinite() } }.sorted()
                appendLine("[$colName]")
                appendLine("  Non-null: ${nonEmpty.size} · Nulls: $nulls · Unique: $unique")
                if (nums.size == nonEmpty.size && nums.isNotEmpty()) {
                    val mean = nums.average()
                    val median = if (nums.size % 2 == 1) nums[nums.size / 2] else (nums[nums.size / 2 - 1] + nums[nums.size / 2]) / 2.0
                    val stdDev = sqrt(nums.sumOf { (it - mean).pow(2) } / nums.size)
                    appendLine("  Numeric -> Min: ${fmt(nums.first())} | Max: ${fmt(nums.last())} | Mean: ${fmt(mean)} | Median: ${fmt(median)} | StdDev: ${fmt(stdDev)}")
                } else {
                    appendLine("  Type -> Text/Categorical (Sample: ${nonEmpty.take(3).joinToString(", ")})")
                }
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Columns", header.size.toString()), StatItem("Rows", data.size.toString())))
    }

    private fun fmt(v: Double): String = String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
}

class DataChartGeneratorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = DataDescriptors.chartGen
    private val palette = listOf(
        Color.rgb(245, 158, 11),
        Color.rgb(59, 130, 246),
        Color.rgb(16, 185, 129),
        Color.rgb(239, 68, 68),
        Color.rgb(168, 85, 247),
        Color.rgb(236, 72, 153)
    )

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter CSV rows as: Label, Value")
        val rows = CsvCodec.parse(request.textInput, ',').filter { it.size >= 2 }
        val dataRows = rows.filter { it[1].trim().toDoubleOrNull() != null }
        if (dataRows.isEmpty()) return ToolExecutionResult.Error("No numeric Label, Value rows found")
        val items = dataRows.map { it[0].trim() to (it[1].trim().toDoubleOrNull() ?: 0.0) }
        val chartType = request.optionString("chartType", "Bar Chart")
        val title = request.optionString("title", "Data Visualization")

        val w = 1200; val h = 800
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(19, 23, 32))

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 42f; textAlign = Paint.Align.CENTER; isFakeBoldText = true
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225); textSize = 24f; textAlign = Paint.Align.CENTER
        }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139); strokeWidth = 3f
        }
        c.drawText(title, w / 2f, 64f, titlePaint)

        val padL = 110f; val padR = 70f; val padT = 120f; val padB = 110f
        val plotW = w - padL - padR
        val plotH = h - padT - padB
        val maxVal = max(items.maxOf { it.second }, 1.0)

        when {
            chartType.startsWith("Pie") -> {
                val sum = items.sumOf { it.second.coerceAtLeast(0.0) }.takeIf { it > 0 } ?: 1.0
                val size = min(plotW, plotH) * 0.78f
                val cx = w * 0.36f; val cy = h * 0.54f
                val oval = RectF(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2)
                var startAngle = -90f
                val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG)
                val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 24f }
                items.forEachIndexed { idx, (lbl, valNum) ->
                    val sweep = ((valNum.coerceAtLeast(0.0) / sum) * 360.0).toFloat()
                    val color = palette[idx % palette.size]
                    slicePaint.color = color
                    c.drawArc(oval, startAngle, sweep, true, slicePaint)
                    startAngle += sweep
                    val ly = 180f + idx * 44f
                    if (ly < h - 40f) {
                        c.drawRect(w * 0.68f, ly - 20f, w * 0.68f + 24f, ly + 4f, slicePaint)
                        c.drawText("$lbl (${String.format(Locale.US, "%.1f%%", valNum * 100.0 / sum)})", w * 0.68f + 36f, ly, legendPaint)
                    }
                }
            }
            chartType.startsWith("Line") -> {
                c.drawLine(padL, padT, padL, padT + plotH, axisPaint)
                c.drawLine(padL, padT + plotH, padL + plotW, padT + plotH, axisPaint)
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette[0]; strokeWidth = 6f; style = Paint.Style.STROKE
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val path = Path()
                items.forEachIndexed { i, (lbl, v) ->
                    val x = padL + if (items.size == 1) plotW / 2f else (i.toFloat() / (items.size - 1)) * plotW
                    val y = padT + plotH - ((v / maxVal).toFloat() * plotH)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    c.drawText(lbl.take(10), x, padT + plotH + 38f, labelPaint)
                    c.drawText(String.format(Locale.US, "%.0f", v), x, y - 16f, labelPaint)
                }
                c.drawPath(path, linePaint)
                items.forEachIndexed { i, (_, v) ->
                    val x = padL + if (items.size == 1) plotW / 2f else (i.toFloat() / (items.size - 1)) * plotW
                    val y = padT + plotH - ((v / maxVal).toFloat() * plotH)
                    c.drawCircle(x, y, 8f, dotPaint)
                }
            }
            else -> {
                c.drawLine(padL, padT, padL, padT + plotH, axisPaint)
                c.drawLine(padL, padT + plotH, padL + plotW, padT + plotH, axisPaint)
                val slotW = plotW / items.size
                val barW = slotW * 0.62f
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                items.forEachIndexed { i, (lbl, v) ->
                    val barH = ((v.coerceAtLeast(0.0) / maxVal) * plotH).toFloat()
                    val left = padL + i * slotW + (slotW - barW) / 2f
                    val top = padT + plotH - barH
                    barPaint.color = palette[i % palette.size]
                    c.drawRoundRect(RectF(left, top, left + barW, padT + plotH), 10f, 10f, barPaint)
                    c.drawText(lbl.take(10), left + barW / 2f, padT + plotH + 36f, labelPaint)
                    c.drawText(String.format(Locale.US, "%.0f", v), left + barW / 2f, top - 14f, labelPaint)
                }
            }
        }

        val out = saf.createOutputFile("chart.png")
        try {
            out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            bmp.recycle()
        }
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(out.absolutePath, out.name, "image/png", out.length())),
            stats = listOf(StatItem("Points", items.size.toString()), StatItem("Type", chartType)),
            message = "Generated $chartType PNG"
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataExtraToolsBindModule {
    @Binds @IntoMap @StringKey("data_excel_to_json") abstract fun b10(t: ExcelToJsonTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_json_to_excel") abstract fun b11(t: JsonToExcelTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_excel_to_csv") abstract fun b12(t: ExcelToCsvTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_tsv_to_csv") abstract fun b13(t: TsvToCsvTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_formula_helper") abstract fun b14(t: SpreadsheetFormulaHelperTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_duplicate_finder") abstract fun b15(t: DuplicateDataFinderTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_anonymizer") abstract fun b16(t: PiiAnonymizerTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_random_dataset") abstract fun b17(t: RandomDatasetGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_column_stats") abstract fun b18(t: ColumnStatisticsTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_chart_gen") abstract fun b19(t: DataChartGeneratorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object DataExtraDescriptorsModule {
    @Provides @IntoSet fun d10(): ToolDefinition = DataDescriptors.excelToJson
    @Provides @IntoSet fun d11(): ToolDefinition = DataDescriptors.jsonToExcel
    @Provides @IntoSet fun d12(): ToolDefinition = DataDescriptors.excelToCsv
    @Provides @IntoSet fun d13(): ToolDefinition = DataDescriptors.tsvToCsv
    @Provides @IntoSet fun d14(): ToolDefinition = DataDescriptors.formulaHelper
    @Provides @IntoSet fun d15(): ToolDefinition = DataDescriptors.duplicateFinder
    @Provides @IntoSet fun d16(): ToolDefinition = DataDescriptors.anonymizer
    @Provides @IntoSet fun d17(): ToolDefinition = DataDescriptors.randomDataset
    @Provides @IntoSet fun d18(): ToolDefinition = DataDescriptors.columnStats
    @Provides @IntoSet fun d19(): ToolDefinition = DataDescriptors.chartGen
}
