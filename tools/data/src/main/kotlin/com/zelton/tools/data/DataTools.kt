package com.zelton.tools.data

import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import java.io.File
import javax.inject.Inject

object DataDescriptors {
    val csvToJson = ToolDefinition(
        id = "data_csv_to_json",
        name = "CSV to JSON",
        shortDescription = "Parse CSV with quoted fields, custom delimiters & convert to JSON",
        category = ToolCategory.DATA,
        tags = listOf("csv", "json", "convert", "table"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 4,
        supportedExtensions = listOf("csv", "tsv"),
        sampleInput = "name,age,active,address.city\nAda,32,true,\"Bengaluru, IN\"\n\"Bob \"\"B\"\"\",28,false,Pune",
        options = listOf(
            ToolOption.SelectOption("delimiter", "Delimiter", listOf("Comma", "Semicolon", "Tab", "Pipe"), "Comma"),
            ToolOption.ToggleOption("hasHeader", "First row is header", true),
            ToolOption.ToggleOption("detectTypes", "Detect numbers & booleans", true),
            ToolOption.ToggleOption("nestDotted", "Nest dotted headers (a.b)", false)
        ),
        actionLabel = "Convert to JSON",
        specialUiKey = "data_studio_pro"
    )

    val jsonToCsv = ToolDefinition(
        id = "data_json_to_csv",
        name = "JSON to CSV",
        shortDescription = "Flatten JSON object arrays into RFC-4180 compliant CSV",
        category = ToolCategory.DATA,
        tags = listOf("json", "csv", "export"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 10,
        supportedExtensions = listOf("json"),
        sampleInput = "[{\"name\":\"Ada\",\"age\":32,\"meta\":{\"city\":\"Bengaluru\"}},{\"name\":\"Bob\",\"age\":28,\"meta\":{\"city\":\"Pune\"}}]",
        options = listOf(
            ToolOption.SelectOption("delimiter", "Delimiter", listOf("Comma", "Semicolon", "Tab", "Pipe"), "Comma")
        ),
        actionLabel = "Convert to CSV",
        specialUiKey = "data_studio_pro"
    )

    val csvViewer = ToolDefinition(
        id = "data_csv_viewer",
        name = "CSV Viewer",
        shortDescription = "Inspect CSV rows, columns, null cells and formatted preview",
        category = ToolCategory.DATA,
        tags = listOf("csv", "viewer", "table"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 39,
        supportedExtensions = listOf("csv", "tsv"),
        sampleInput = "id,item,qty,price\n1,Notebook,3,12.50\n2,Pen,10,1.25",
        options = listOf(
            ToolOption.SelectOption("delimiter", "Delimiter", listOf("Comma", "Semicolon", "Tab", "Pipe"), "Comma")
        ),
        actionLabel = "Inspect CSV",
        specialUiKey = "data_studio_pro"
    )

    val csvCleaner = ToolDefinition(
        id = "data_csv_cleaner",
        name = "CSV Cleaner",
        shortDescription = "Trim whitespace from cells, drop blank rows and deduplicate records",
        category = ToolCategory.DATA,
        tags = listOf("csv", "clean", "dedup"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 41,
        supportedExtensions = listOf("csv"),
        sampleInput = "name , city\nAda , Pune\n , \nAda , Pune\nLin , Delhi",
        options = listOf(
            ToolOption.ToggleOption("trim", "Trim cells", true),
            ToolOption.ToggleOption("dropEmpty", "Drop blank rows", true),
            ToolOption.ToggleOption("dedup", "Deduplicate rows", true)
        ),
        actionLabel = "Clean CSV",
        specialUiKey = "data_studio_pro"
    )

    val csvMerger = ToolDefinition(
        id = "data_csv_merge",
        name = "CSV Merger",
        shortDescription = "Merge two CSV datasets while aligning header columns",
        category = ToolCategory.DATA,
        tags = listOf("csv", "merge", "join"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 44,
        supportedExtensions = listOf("csv"),
        sampleInput = "id,name\n1,Ada",
        options = listOf(
            ToolOption.TextOption("secondCsv", "Second CSV", "id,name\n2,Bob", "id,name\n2,Bob", multiline = true)
        ),
        actionLabel = "Merge CSVs",
        specialUiKey = "data_studio_pro"
    )

    val csvSplitter = ToolDefinition(
        id = "data_csv_split",
        name = "CSV Splitter",
        shortDescription = "Split a large CSV into smaller chunk files preserving header rows",
        category = ToolCategory.DATA,
        tags = listOf("csv", "split", "chunks"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.FILE,
        supportsLivePreview = false,
        popularRank = 46,
        supportedExtensions = listOf("csv"),
        sampleInput = "id,name\n1,A\n2,B\n3,C\n4,D\n5,E",
        options = listOf(
            ToolOption.SliderOption("rowsPerFile", "Data rows per file", 1f, 500f, 1f, 2f)
        ),
        actionLabel = "Split CSV",
        specialUiKey = "data_studio_pro"
    )

    val jsonViewer = ToolDefinition(
        id = "data_json_viewer",
        name = "JSON Tree Explorer",
        shortDescription = "Inspect JSON paths, node types and array counts in an outline view",
        category = ToolCategory.DATA,
        tags = listOf("json", "tree", "explorer"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 28,
        supportedExtensions = listOf("json"),
        sampleInput = "{\"user\":{\"id\":7,\"roles\":[\"admin\",\"dev\"]},\"active\":true}",
        actionLabel = "Explore Tree",
        specialUiKey = "data_studio_pro"
    )

    val dataValidate = ToolDefinition(
        id = "data_validate",
        name = "Data Validation",
        shortDescription = "Validate JSON syntax or check CSV row column-count consistency",
        category = ToolCategory.DATA,
        tags = listOf("validate", "csv", "json", "lint"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 36,
        sampleInput = "id,name,score\n1,Ada,98\n2,Bob,92",
        options = listOf(
            ToolOption.SelectOption("format", "Format", listOf("Auto", "CSV", "JSON"), "Auto")
        ),
        actionLabel = "Validate Data",
        specialUiKey = "data_studio_pro"
    )

    val sqlInsert = ToolDefinition(
        id = "data_sql_insert",
        name = "SQL INSERT Generator",
        shortDescription = "Generate SQL INSERT statements from CSV rows or JSON object arrays",
        category = ToolCategory.DATA,
        tags = listOf("sql", "insert", "csv", "json"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 33,
        sampleInput = "id,name,active\n1,Ada,true\n2,O'Brien,false",
        options = listOf(
            ToolOption.TextOption("tableName", "Table Name", "users", "users")
        ),
        actionLabel = "Generate SQL",
        specialUiKey = "data_studio_pro"
    )

    val excelToJson = ToolDefinition(
        id = "data_excel_to_json",
        name = "Excel (XLSX) to JSON",
        shortDescription = "Parse .xlsx Excel spreadsheets offline and export structured JSON arrays",
        category = ToolCategory.DATA,
        tags = listOf("excel", "xlsx", "json", "spreadsheet"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.TEXT,
        popularRank = 11,
        addedOrder = 167,
        supportedExtensions = listOf("xlsx"),
        options = listOf(
            ToolOption.SliderOption("sheetIndex", "Sheet Number", 1f, 5f, 1f, 1f),
            ToolOption.ToggleOption("hasHeader", "First row is header", true)
        ),
        actionLabel = "Convert XLSX to JSON",
        specialUiKey = "data_studio_pro"
    )

    val jsonToExcel = ToolDefinition(
        id = "data_json_to_excel",
        name = "JSON to Excel (XLSX)",
        shortDescription = "Convert a JSON array of objects into a real .xlsx Excel workbook",
        category = ToolCategory.DATA,
        tags = listOf("json", "excel", "xlsx", "export"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.FILE,
        popularRank = 12,
        addedOrder = 168,
        supportedExtensions = listOf("json"),
        sampleInput = "[{\"id\":1,\"name\":\"Ada\",\"score\":98},{\"id\":2,\"name\":\"Ravi\",\"score\":91}]",
        options = listOf(
            ToolOption.TextOption("sheetName", "Sheet Name", "Data", "Data")
        ),
        actionLabel = "Export to XLSX",
        specialUiKey = "data_studio_pro"
    )

    val excelToCsv = ToolDefinition(
        id = "data_excel_to_csv",
        name = "Excel (XLSX) to CSV",
        shortDescription = "Extract worksheet rows from .xlsx files into RFC-4180 CSV",
        category = ToolCategory.DATA,
        tags = listOf("excel", "xlsx", "csv", "spreadsheet"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.TEXT,
        popularRank = 15,
        addedOrder = 169,
        supportedExtensions = listOf("xlsx"),
        options = listOf(
            ToolOption.SliderOption("sheetIndex", "Sheet Number", 1f, 5f, 1f, 1f)
        ),
        actionLabel = "Convert XLSX to CSV",
        specialUiKey = "data_studio_pro"
    )

    val tsvToCsv = ToolDefinition(
        id = "data_tsv_to_csv",
        name = "TSV to CSV Converter",
        shortDescription = "Convert Tab-Separated Values (TSV) into cleanly quoted CSV",
        category = ToolCategory.DATA,
        tags = listOf("tsv", "csv", "tab", "convert"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 31,
        addedOrder = 170,
        supportedExtensions = listOf("tsv"),
        sampleInput = "id\tname\tcity\n1\tAda\tPune, IN\n2\tBob\tDelhi",
        actionLabel = "Convert TSV to CSV",
        specialUiKey = "data_studio_pro"
    )

    val formulaHelper = ToolDefinition(
        id = "data_formula_helper",
        name = "Spreadsheet Formula Helper",
        shortDescription = "Search Excel & Google Sheets formulas with syntax, examples & edge-case tips",
        category = ToolCategory.DATA,
        tags = listOf("excel", "sheets", "formula", "vlookup", "xlookup", "sumifs"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 26,
        addedOrder = 171,
        sampleInput = "LOOKUP",
        actionLabel = "Search Formulas",
        specialUiKey = "data_studio_pro"
    )

    val duplicateFinder = ToolDefinition(
        id = "data_duplicate_finder",
        name = "Duplicate Data Finder",
        shortDescription = "Detect duplicate rows or repeated key column values in CSV datasets",
        category = ToolCategory.DATA,
        tags = listOf("duplicate", "csv", "dedup", "data quality"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 29,
        addedOrder = 172,
        sampleInput = "id,email,role\n1,ada@zelton.app,admin\n2,bob@zelton.app,user\n3,ada@zelton.app,admin\n4,lin@zelton.app,user",
        options = listOf(
            ToolOption.TextOption("keyColumn", "Key Column Name (blank = full row)", "email", "email")
        ),
        actionLabel = "Find Duplicates",
        specialUiKey = "data_studio_pro"
    )

    val anonymizer = ToolDefinition(
        id = "data_anonymizer",
        name = "PII Data Anonymizer",
        shortDescription = "Mask or redact emails, phone numbers, Aadhaar, PAN, SSN & cards locally",
        category = ToolCategory.DATA,
        tags = listOf("anonymize", "pii", "mask", "privacy", "redact", "gdpr"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 18,
        addedOrder = 173,
        sampleInput = "User Ada Lovelace | Email: ada@example.com | Phone: +91-9876543210 | Card: 4111-2222-3333-4444",
        options = listOf(
            ToolOption.SelectOption("mode", "Masking Mode", listOf("Partial Mask (a***@***.com)", "Full Redact ([REDACTED])"), "Partial Mask (a***@***.com)")
        ),
        actionLabel = "Anonymize PII",
        specialUiKey = "data_studio_pro"
    )

    val randomDataset = ToolDefinition(
        id = "data_random_dataset",
        name = "Random Dataset Generator",
        shortDescription = "Generate realistic synthetic CSV or JSON datasets for testing & mockups",
        category = ToolCategory.DATA,
        tags = listOf("random", "mock", "dataset", "csv", "json", "synthetic"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        popularRank = 23,
        addedOrder = 174,
        options = listOf(
            ToolOption.SliderOption("rows", "Row Count", 5f, 100f, 5f, 15f),
            ToolOption.SelectOption("format", "Output Format", listOf("CSV", "JSON"), "CSV")
        ),
        actionLabel = "Generate Dataset",
        specialUiKey = "data_studio_pro"
    )

    val columnStats = ToolDefinition(
        id = "data_column_stats",
        name = "Column Statistics Calculator",
        shortDescription = "Compute count, nulls, unique values, min, max, mean & std dev per CSV column",
        category = ToolCategory.DATA,
        tags = listOf("statistics", "csv", "profiling", "mean", "median"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 24,
        addedOrder = 175,
        sampleInput = "student,score,hours\nAda,95,8\nBob,82,5\nMaya,91,7\nLeo,76,4",
        actionLabel = "Analyze Columns",
        specialUiKey = "data_studio_pro"
    )

    val chartGen = ToolDefinition(
        id = "data_chart_gen",
        name = "Data Visualization Generator",
        shortDescription = "Render Bar, Line or Pie charts from CSV label/value rows to crisp PNG",
        category = ToolCategory.DATA,
        tags = listOf("chart", "graph", "bar", "line", "pie", "visualization"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.IMAGE,
        popularRank = 16,
        addedOrder = 176,
        sampleInput = "Subject, Score\nMath, 92\nPhysics, 86\nChemistry, 81\nCS, 97\nEnglish, 88",
        options = listOf(
            ToolOption.SelectOption("chartType", "Chart Type", listOf("Bar Chart", "Line Chart", "Pie Chart"), "Bar Chart"),
            ToolOption.TextOption("title", "Chart Title", "Performance Breakdown", "Performance Breakdown")
        ),
        actionLabel = "Render Chart PNG",
        specialUiKey = "data_studio_pro"
    )

    val all = listOf(
        csvToJson, jsonToCsv, csvViewer, csvCleaner, csvMerger,
        csvSplitter, jsonViewer, dataValidate, sqlInsert,
        excelToJson, jsonToExcel, excelToCsv, tsvToCsv, formulaHelper,
        duplicateFinder, anonymizer, randomDataset, columnStats, chartGen
    )
}

class CsvToJsonTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.csvToJson
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter CSV input")
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val hasHeader = request.optionBoolean("hasHeader", true)
        val detectTypes = request.optionBoolean("detectTypes", true)
        val nestDotted = request.optionBoolean("nestDotted", false)
        return try {
            val rows = CsvCodec.parse(request.textInput, delim)
            if (rows.isEmpty()) return ToolExecutionResult.Error("No rows parsed")
            val array = if (!hasHeader) {
                JsonArray(rows.map { r -> JsonArray(r.map { toJsonValue(it, detectTypes) }) })
            } else {
                val headers = rows.first()
                val dataRows = rows.drop(1)
                JsonArray(dataRows.map { row ->
                    val root = LinkedHashMap<String, Any?>()
                    headers.forEachIndexed { idx, key ->
                        val raw = row.getOrElse(idx) { "" }
                        val typed = toJsonValue(raw, detectTypes)
                        if (nestDotted && key.contains('.')) {
                            insertNested(root, key.split('.'), typed)
                        } else {
                            root[key] = typed
                        }
                    }
                    mapToJsonObject(root)
                })
            }
            val formatted = JsonEngine.format(array)
            ToolExecutionResult.TextOutput(
                text = formatted,
                extension = "json",
                mimeType = "application/json",
                stats = listOf(StatItem("Rows", (if (hasHeader) rows.size - 1 else rows.size).coerceAtLeast(0).toString()))
            )
        } catch (e: CsvParseException) {
            ToolExecutionResult.Error(e.message ?: "CSV parse error", e.line, e.column)
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "CSV parse error")
        }
    }

    private fun toJsonValue(raw: String, detect: Boolean): JsonElement {
        if (!detect) return JsonPrimitive(raw)
        val trimmed = raw.trim()
        if (trimmed.equals("null", true)) return JsonNull
        if (trimmed.equals("true", true)) return JsonPrimitive(true)
        if (trimmed.equals("false", true)) return JsonPrimitive(false)
        trimmed.toLongOrNull()?.let { return JsonPrimitive(it) }
        trimmed.toDoubleOrNull()?.let { if (it.isFinite()) return JsonPrimitive(it) }
        return JsonPrimitive(raw)
    }

    @Suppress("UNCHECKED_CAST")
    private fun insertNested(root: MutableMap<String, Any?>, path: List<String>, value: JsonElement) {
        var cur = root
        for (i in 0 until path.lastIndex) {
            val part = path[i]
            val existing = cur[part] as? MutableMap<String, Any?> ?: LinkedHashMap<String, Any?>().also { cur[part] = it }
            cur = existing
        }
        cur[path.last()] = value
    }

    @Suppress("UNCHECKED_CAST")
    private fun mapToJsonObject(map: Map<String, Any?>): JsonObject {
        val converted = map.mapValues { (_, v) ->
            when (v) {
                is JsonElement -> v
                is Map<*, *> -> mapToJsonObject(v as Map<String, Any?>)
                else -> JsonNull
            }
        }
        return JsonObject(converted)
    }
}

class JsonToCsvTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.jsonToCsv
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val parsed = when (val p = JsonEngine.parse(request.textInput)) {
            is JsonParseOutcome.Invalid -> return ToolExecutionResult.Error(p.message, p.line, p.column)
            is JsonParseOutcome.Valid -> p.element
        }
        val items = (parsed as? JsonArray)?.mapNotNull { it as? JsonObject }
            ?: return ToolExecutionResult.Error("Expected a JSON array of objects")
        if (items.isEmpty()) return ToolExecutionResult.Error("JSON array is empty")

        val flattened = items.map { obj ->
            val out = LinkedHashMap<String, String>()
            flatten("", obj, out)
            out
        }
        val headers = LinkedHashSet<String>()
        flattened.forEach { headers.addAll(it.keys) }
        val headerList = headers.toList()
        val rows = mutableListOf(headerList)
        flattened.forEach { rowMap ->
            rows.add(headerList.map { h -> rowMap[h].orEmpty() })
        }
        val csv = CsvCodec.format(rows, delim)
        return ToolExecutionResult.TextOutput(
            text = csv,
            extension = "csv",
            mimeType = "text/csv",
            stats = listOf(StatItem("Rows", items.size.toString()), StatItem("Columns", headerList.size.toString()))
        )
    }

    private fun flatten(prefix: String, el: JsonElement, out: MutableMap<String, String>) {
        when (el) {
            is JsonObject -> el.forEach { (k, v) ->
                val p = if (prefix.isEmpty()) k else "$prefix.$k"
                flatten(p, v, out)
            }
            is JsonArray -> out[prefix] = el.toString()
            is JsonNull -> out[prefix] = ""
            is JsonPrimitive -> out[prefix] = el.contentOrNull ?: ""
        }
    }
}

class CsvViewerTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.csvViewer
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter CSV input")
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val rows = try {
            CsvCodec.parse(request.textInput, delim)
        } catch (e: CsvParseException) {
            return ToolExecutionResult.Error(e.message ?: "Invalid CSV", e.line, e.column)
        } catch (e: Exception) {
            return ToolExecutionResult.Error(e.message ?: "Invalid CSV")
        }
        if (rows.isEmpty()) return ToolExecutionResult.Error("No CSV rows found")
        val normalizedRows = rows.map { row ->
            row.map { cell -> cell.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ') }
        }
        val colCount = normalizedRows.maxOf { it.size }
        val widths = IntArray(colCount) { c ->
            normalizedRows.maxOf { r -> r.getOrElse(c) { "" }.length }.coerceIn(3, 28)
        }
        val preview = buildString {
            normalizedRows.take(100).forEachIndexed { rIdx, row ->
                val line = (0 until colCount).joinToString(" | ") { c ->
                    val valStr = row.getOrElse(c) { "" }.take(28)
                    valStr.padEnd(widths[c])
                }
                appendLine(line)
                if (rIdx == 0) {
                    appendLine(widths.joinToString("-+-") { "-".repeat(it) })
                }
            }
            if (normalizedRows.size > 100) append("… (${normalizedRows.size - 100} more rows)")
        }
        val emptyCells = normalizedRows.drop(1).sumOf { r -> r.count { it.isBlank() } }
        return ToolExecutionResult.TextOutput(
            text = preview.trimEnd(),
            stats = listOf(
                StatItem("Rows", (normalizedRows.size - 1).coerceAtLeast(0).toString()),
                StatItem("Columns", colCount.toString()),
                StatItem("Empty Cells", emptyCells.toString())
            )
        )
    }
}

class CsvCleanerTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.csvCleaner
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter CSV input")
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val trim = request.optionBoolean("trim", true)
        val dropEmpty = request.optionBoolean("dropEmpty", true)
        val dedup = request.optionBoolean("dedup", true)
        val rows = try {
            CsvCodec.parse(request.textInput, delim)
        } catch (e: CsvParseException) {
            return ToolExecutionResult.Error(e.message ?: "Invalid CSV", e.line, e.column)
        } catch (e: Exception) {
            return ToolExecutionResult.Error(e.message ?: "Invalid CSV")
        }
        var cleaned = rows.map { r -> if (trim) r.map { it.trim() } else r }
        if (dropEmpty) cleaned = cleaned.filter { r -> r.any { it.isNotBlank() } }
        if (dedup && cleaned.isNotEmpty()) {
            val header = cleaned.first()
            val body = cleaned.drop(1).distinct()
            cleaned = listOf(header) + body
        }
        return ToolExecutionResult.TextOutput(
            text = CsvCodec.format(cleaned, delim),
            extension = "csv",
            mimeType = "text/csv",
            stats = listOf(StatItem("Before", "${rows.size} rows"), StatItem("After", "${cleaned.size} rows"))
        )
    }
}

class CsvMergerTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.csvMerger
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Primary CSV is empty")
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val second = request.optionString("secondCsv", "")
        val r1 = try {
            CsvCodec.parse(request.textInput, delim)
        } catch (e: CsvParseException) {
            return ToolExecutionResult.Error("Primary CSV error: ${e.message}", e.line, e.column)
        } catch (e: Exception) {
            return ToolExecutionResult.Error("Primary CSV error: ${e.message}")
        }
        val r2 = try {
            CsvCodec.parse(second, delim)
        } catch (e: CsvParseException) {
            return ToolExecutionResult.Error("Second CSV error: ${e.message}", e.line, e.column)
        } catch (e: Exception) {
            return ToolExecutionResult.Error("Second CSV error: ${e.message}")
        }
        if (r1.isEmpty()) return ToolExecutionResult.Error("Primary CSV is empty")
        if (r2.isEmpty()) return ToolExecutionResult.TextOutput(CsvCodec.format(r1, delim), "csv", "text/csv")

        val h1 = r1.first()
        val h2 = r2.first()
        val allHeaders = (h1 + h2).distinct()
        val merged = mutableListOf(allHeaders)
        fun project(row: List<String>, headers: List<String>): List<String> {
            val map = headers.mapIndexed { idx, h -> h to row.getOrElse(idx) { "" } }.toMap()
            return allHeaders.map { map[it].orEmpty() }
        }
        r1.drop(1).forEach { merged.add(project(it, h1)) }
        r2.drop(1).forEach { merged.add(project(it, h2)) }
        return ToolExecutionResult.TextOutput(
            text = CsvCodec.format(merged, delim),
            extension = "csv",
            mimeType = "text/csv",
            stats = listOf(StatItem("Merged Rows", (merged.size - 1).toString()), StatItem("Columns", allHeaders.size.toString()))
        )
    }
}

class CsvSplitterTool @Inject constructor(
    private val safFileHelper: SafFileHelper
) : ZeltonTool {
    override val definition = DataDescriptors.csvSplitter
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter CSV input")
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val rows = try {
            CsvCodec.parse(request.textInput, delim)
        } catch (e: CsvParseException) {
            return ToolExecutionResult.Error("Invalid CSV: ${e.message}", e.line, e.column)
        } catch (e: Exception) {
            return ToolExecutionResult.Error("Invalid CSV: ${e.message}")
        }
        if (rows.size <= 1) return ToolExecutionResult.Error("Need header + at least 1 data row")
        val chunkSize = request.optionInt("rowsPerFile", 100).coerceAtLeast(1)
        val header = rows.first()
        val chunks = rows.drop(1).chunked(chunkSize)
        if (chunks.size > 500) {
            return ToolExecutionResult.Error("Too many output chunks (${chunks.size}); increase rowsPerFile (max 500 files)")
        }
        val createdFiles = mutableListOf<File>()
        val outFiles = try {
            chunks.mapIndexed { idx, part ->
                currentCoroutineContext().ensureActive()
                onProgress((idx + 1).toFloat() / chunks.size, "Writing part ${idx + 1}/${chunks.size}…")
                val file = safFileHelper.createOutputFile("split_part_${idx + 1}.csv")
                createdFiles.add(file)
                file.writeText(CsvCodec.format(listOf(header) + part, delim))
                GeneratedFile(file.absolutePath, file.name, "text/csv", file.length())
            }
        } catch (e: CancellationException) {
            createdFiles.forEach { it.delete() }
            throw e
        } catch (e: Exception) {
            createdFiles.forEach { it.delete() }
            return ToolExecutionResult.Error("Failed to write split CSV files: ${e.message ?: "I/O error"}")
        }
        return ToolExecutionResult.FileOutput(
            files = outFiles,
            stats = listOf(StatItem("Parts", outFiles.size.toString())),
            message = "Split into ${outFiles.size} CSV file(s)"
        )
    }
}

class JsonTreeViewerTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.jsonViewer
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val parsed = when (val p = JsonEngine.parse(request.textInput)) {
            is JsonParseOutcome.Invalid -> return ToolExecutionResult.Error(p.message, p.line, p.column)
            is JsonParseOutcome.Valid -> p
        }
        val lines = mutableListOf<String>()
        val stack = ArrayDeque<Triple<String, JsonElement, Int>>()
        stack.addLast(Triple("$", parsed.element, 0))
        while (stack.isNotEmpty()) {
            val (name, el, depth) = stack.removeLast()
            val indent = "  ".repeat(depth)
            when (el) {
                is JsonObject -> {
                    lines.add("$indent$name {${el.size} keys}")
                    val entries = el.entries.toList()
                    for (idx in entries.lastIndex downTo 0) {
                        val (k, v) = entries[idx]
                        stack.addLast(Triple(k, v, depth + 1))
                    }
                }
                is JsonArray -> {
                    lines.add("$indent$name [${el.size} items]")
                    for (idx in el.lastIndex downTo 0) {
                        stack.addLast(Triple("[$idx]", el[idx], depth + 1))
                    }
                }
                is JsonPrimitive -> lines.add("$indent$name: ${el.toString()}")
            }
        }
        return ToolExecutionResult.TextOutput(
            text = lines.joinToString("\n"),
            stats = listOf(StatItem("Keys", parsed.stats.keys.toString()), StatItem("Depth", parsed.stats.depth.toString()))
        )
    }
}

class DataValidationTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.dataValidate
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val format = request.optionString("format", "Auto")
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val trimmed = request.textInput.trim()
        if (trimmed.isEmpty()) return ToolExecutionResult.Error("Enter CSV or JSON data")
        val isJson = format == "JSON" || (format == "Auto" && (trimmed.startsWith("{") || trimmed.startsWith("[")))
        return if (isJson) {
            when (val p = JsonEngine.parse(trimmed)) {
                is JsonParseOutcome.Invalid -> ToolExecutionResult.Error(p.message, p.line, p.column)
                is JsonParseOutcome.Valid -> ToolExecutionResult.TextOutput(
                    text = "Valid JSON (${p.stats.objects} objects, ${p.stats.arrays} arrays, ${p.stats.keys} keys)",
                    stats = listOf(StatItem("Format", "JSON"), StatItem("Status", "Valid"))
                )
            }
        } else {
            val rows = try {
                CsvCodec.parse(trimmed, delim)
            } catch (e: CsvParseException) {
                return ToolExecutionResult.Error("CSV parse error: ${e.message}", e.line, e.column)
            } catch (e: Exception) {
                return ToolExecutionResult.Error("CSV parse error: ${e.message}")
            }
            if (rows.isEmpty()) return ToolExecutionResult.Error("Empty CSV")
            val expectedCols = rows.first().size
            val mismatches = rows.mapIndexedNotNull { idx, row ->
                if (row.size != expectedCols) "Row ${idx + 1}: expected $expectedCols columns, found ${row.size}" else null
            }
            if (mismatches.isNotEmpty()) {
                ToolExecutionResult.Error(mismatches.first(), line = mismatches.first().substringAfter("Row ").substringBefore(":").toIntOrNull())
            } else {
                ToolExecutionResult.TextOutput(
                    text = "Valid CSV: ${rows.size} rows, $expectedCols consistent columns.",
                    stats = listOf(StatItem("Format", "CSV"), StatItem("Status", "Valid"))
                )
            }
        }
    }
}

class SqlInsertGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.sqlInsert
    private val sqlNumberRegex = Regex("-?(?:0|[1-9]\\d*)(?:\\.\\d+)?(?:[eE][+-]?\\d+)?")

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val table = sanitizeIdentifier(request.optionString("tableName", "items"), "items")
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val trimmed = request.textInput.trim()
        if (trimmed.isEmpty()) return ToolExecutionResult.Error("Enter CSV or JSON array")

        val statements = if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val parsed = when (val p = JsonEngine.parse(trimmed)) {
                is JsonParseOutcome.Invalid -> return ToolExecutionResult.Error(p.message, p.line, p.column)
                is JsonParseOutcome.Valid -> p.element
            }
            val el = parsed as? JsonArray
                ?: return ToolExecutionResult.Error("Expected a JSON array of objects")
            val objects = el.mapNotNull { it as? JsonObject }
            if (objects.isEmpty()) return ToolExecutionResult.Error("JSON array contains no objects")
            val rawKeys = objects.flatMap { it.keys }.distinct()
            val sanitizedCols = rawKeys.mapIndexed { idx, k -> sanitizeIdentifier(k, "col_${idx + 1}") }
            objects.map { obj ->
                val vals = rawKeys.joinToString(", ") { k -> formatSqlJsonValue(obj[k]) }
                "INSERT INTO $table (${sanitizedCols.joinToString(", ")}) VALUES ($vals);"
            }
        } else {
            val rows = try {
                CsvCodec.parse(trimmed, delim)
            } catch (e: CsvParseException) {
                return ToolExecutionResult.Error("Invalid CSV: ${e.message}", e.line, e.column)
            } catch (e: Exception) {
                return ToolExecutionResult.Error("Invalid CSV: ${e.message}")
            }
            if (rows.size < 2) return ToolExecutionResult.Error("Need CSV header + at least one row")
            val cols = rows.first().mapIndexed { idx, h -> sanitizeIdentifier(h, "col_${idx + 1}") }
            rows.drop(1).map { row ->
                val vals = cols.indices.joinToString(", ") { idx -> formatSqlLiteral(row.getOrElse(idx) { "" }) }
                "INSERT INTO $table (${cols.joinToString(", ")}) VALUES ($vals);"
            }
        }

        return ToolExecutionResult.TextOutput(
            text = statements.joinToString("\n"),
            extension = "sql",
            stats = listOf(StatItem("Statements", statements.size.toString()))
        )
    }

    private fun sanitizeIdentifier(raw: String, fallback: String): String {
        val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9_]"), "_")
        return if (cleaned.isEmpty() || cleaned.all { it == '_' }) fallback else cleaned
    }

    private fun escapeSqlString(s: String): String =
        s.replace("\u0000", "").replace("'", "''")

    private fun formatSqlJsonValue(el: JsonElement?): String {
        if (el == null || el is JsonNull) return "NULL"
        if (el is JsonPrimitive) {
            if (el.isString) return "'${escapeSqlString(el.content)}'"
            el.booleanOrNull?.let { return if (it) "TRUE" else "FALSE" }
            if (sqlNumberRegex.matches(el.content)) return el.content
            return "'${escapeSqlString(el.content)}'"
        }
        return "'${escapeSqlString(el.toString())}'"
    }

    private fun formatSqlLiteral(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty() || t.equals("null", true)) return "NULL"
        if (t.equals("true", true)) return "TRUE"
        if (t.equals("false", true)) return "FALSE"
        if (sqlNumberRegex.matches(t)) return t
        return "'${escapeSqlString(raw)}'"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataToolsBindModule {
    @Binds @IntoMap @StringKey("data_csv_to_json") abstract fun b1(t: CsvToJsonTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_json_to_csv") abstract fun b2(t: JsonToCsvTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_csv_viewer") abstract fun b3(t: CsvViewerTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_csv_cleaner") abstract fun b4(t: CsvCleanerTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_csv_merge") abstract fun b5(t: CsvMergerTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_csv_split") abstract fun b6(t: CsvSplitterTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_json_viewer") abstract fun b7(t: JsonTreeViewerTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_validate") abstract fun b8(t: DataValidationTool): ZeltonTool
    @Binds @IntoMap @StringKey("data_sql_insert") abstract fun b9(t: SqlInsertGeneratorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object DataDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = DataDescriptors.csvToJson
    @Provides @IntoSet fun d2(): ToolDefinition = DataDescriptors.jsonToCsv
    @Provides @IntoSet fun d3(): ToolDefinition = DataDescriptors.csvViewer
    @Provides @IntoSet fun d4(): ToolDefinition = DataDescriptors.csvCleaner
    @Provides @IntoSet fun d5(): ToolDefinition = DataDescriptors.csvMerger
    @Provides @IntoSet fun d6(): ToolDefinition = DataDescriptors.csvSplitter
    @Provides @IntoSet fun d7(): ToolDefinition = DataDescriptors.jsonViewer
    @Provides @IntoSet fun d8(): ToolDefinition = DataDescriptors.dataValidate
    @Provides @IntoSet fun d9(): ToolDefinition = DataDescriptors.sqlInsert
}
