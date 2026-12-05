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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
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
        actionLabel = "Convert to JSON"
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
        actionLabel = "Convert to CSV"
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
        actionLabel = "Inspect CSV"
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
        actionLabel = "Clean CSV"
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
        actionLabel = "Merge CSVs"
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
        actionLabel = "Split CSV"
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
        actionLabel = "Explore Tree"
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
        actionLabel = "Validate Data"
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
        actionLabel = "Generate SQL"
    )

    val all = listOf(
        csvToJson, jsonToCsv, csvViewer, csvCleaner, csvMerger,
        csvSplitter, jsonViewer, dataValidate, sqlInsert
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
        val delim = CsvCodec.delimiterChar(request.optionString("delimiter", "Comma"))
        val rows = try {
            CsvCodec.parse(request.textInput, delim)
        } catch (e: Exception) {
            return ToolExecutionResult.Error(e.message ?: "Invalid CSV")
        }
        if (rows.isEmpty()) return ToolExecutionResult.Error("No CSV rows found")
        val colCount = rows.maxOf { it.size }
        val widths = IntArray(colCount) { c ->
            rows.maxOf { r -> r.getOrElse(c) { "" }.length }.coerceIn(3, 28)
        }
        val preview = buildString {
            rows.take(100).forEachIndexed { rIdx, row ->
                val line = (0 until colCount).joinToString(" | ") { c ->
                    val valStr = row.getOrElse(c) { "" }.take(28)
                    valStr.padEnd(widths[c])
                }
                appendLine(line)
                if (rIdx == 0) {
                    appendLine(widths.joinToString("-+-") { "-".repeat(it) })
                }
            }
            if (rows.size > 100) append("… (${rows.size - 100} more rows)")
        }
        val emptyCells = rows.drop(1).sumOf { r -> r.count { it.isBlank() } }
        return ToolExecutionResult.TextOutput(
            text = preview.trimEnd(),
            stats = listOf(
                StatItem("Rows", (rows.size - 1).coerceAtLeast(0).toString()),
                StatItem("Columns", colCount.toString()),
                StatItem("Empty Cells", emptyCells.toString())
            )
        )
    }
}

class CsvCleanerTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.csvCleaner
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val trim = request.optionBoolean("trim", true)
        val dropEmpty = request.optionBoolean("dropEmpty", true)
        val dedup = request.optionBoolean("dedup", true)
        val rows = try {
            CsvCodec.parse(request.textInput)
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
            text = CsvCodec.format(cleaned),
            extension = "csv",
            mimeType = "text/csv",
            stats = listOf(StatItem("Before", "${rows.size} rows"), StatItem("After", "${cleaned.size} rows"))
        )
    }
}

class CsvMergerTool @Inject constructor() : ZeltonTool {
    override val definition = DataDescriptors.csvMerger
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val second = request.optionString("secondCsv", "")
        val r1 = runCatching { CsvCodec.parse(request.textInput) }.getOrElse {
            return ToolExecutionResult.Error("Primary CSV error: ${it.message}")
        }
        val r2 = runCatching { CsvCodec.parse(second) }.getOrElse {
            return ToolExecutionResult.Error("Second CSV error: ${it.message}")
        }
        if (r1.isEmpty()) return ToolExecutionResult.Error("Primary CSV is empty")
        if (r2.isEmpty()) return ToolExecutionResult.TextOutput(CsvCodec.format(r1), "csv", "text/csv")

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
            text = CsvCodec.format(merged),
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
        val rows = runCatching { CsvCodec.parse(request.textInput) }.getOrElse {
            return ToolExecutionResult.Error("Invalid CSV: ${it.message}")
        }
        if (rows.size <= 1) return ToolExecutionResult.Error("Need header + at least 1 data row")
        val chunkSize = request.optionInt("rowsPerFile", 100).coerceAtLeast(1)
        val header = rows.first()
        val chunks = rows.drop(1).chunked(chunkSize)
        val outFiles = chunks.mapIndexed { idx, part ->
            val file = safFileHelper.createOutputFile("split_part_${idx + 1}.csv")
            file.writeText(CsvCodec.format(listOf(header) + part))
            GeneratedFile(file.absolutePath, file.name, "text/csv", file.length())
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
        fun walk(name: String, el: JsonElement, depth: Int) {
            val indent = "  ".repeat(depth)
            when (el) {
                is JsonObject -> {
                    lines.add("$indent$name {${el.size} keys}")
                    el.forEach { (k, v) -> walk(k, v, depth + 1) }
                }
                is JsonArray -> {
                    lines.add("$indent$name [${el.size} items]")
                    el.forEachIndexed { i, v -> walk("[$i]", v, depth + 1) }
                }
                is JsonPrimitive -> lines.add("$indent$name: ${el.toString()}")
            }
        }
        walk("$", parsed.element, 0)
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
            val rows = runCatching { CsvCodec.parse(trimmed) }.getOrElse {
                return ToolExecutionResult.Error("CSV parse error: ${it.message}")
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val table = request.optionString("tableName", "items").ifBlank { "items" }
            .replace(Regex("[^A-Za-z0-9_]"), "_")
        val trimmed = request.textInput.trim()
        if (trimmed.isEmpty()) return ToolExecutionResult.Error("Enter CSV or JSON array")

        val statements = if (trimmed.startsWith("[")) {
            val el = (JsonEngine.parse(trimmed) as? JsonParseOutcome.Valid)?.element as? JsonArray
                ?: return ToolExecutionResult.Error("Invalid JSON array")
            val objects = el.mapNotNull { it as? JsonObject }
            if (objects.isEmpty()) return ToolExecutionResult.Error("JSON array contains no objects")
            val cols = objects.flatMap { it.keys }.distinct()
            objects.map { obj ->
                val vals = cols.joinToString(", ") { c -> formatSqlJsonValue(obj[c]) }
                "INSERT INTO $table (${cols.joinToString(", ")}) VALUES ($vals);"
            }
        } else {
            val rows = runCatching { CsvCodec.parse(trimmed) }.getOrElse {
                return ToolExecutionResult.Error("Invalid CSV: ${it.message}")
            }
            if (rows.size < 2) return ToolExecutionResult.Error("Need CSV header + at least one row")
            val cols = rows.first().map { it.trim().replace(Regex("[^A-Za-z0-9_]"), "_") }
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

    private fun formatSqlJsonValue(el: JsonElement?): String {
        if (el == null || el is JsonNull) return "NULL"
        if (el is JsonPrimitive) {
            if (el.isString) return "'${el.content.replace("'", "''")}'"
            el.booleanOrNull?.let { return if (it) "TRUE" else "FALSE" }
            return el.content
        }
        return "'${el.toString().replace("'", "''")}'"
    }

    private fun formatSqlLiteral(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty() || t.equals("null", true)) return "NULL"
        if (t.equals("true", true)) return "TRUE"
        if (t.equals("false", true)) return "FALSE"
        if (t.toDoubleOrNull() != null && !t.startsWith("0") || t == "0") return t
        return "'${raw.replace("'", "''")}'"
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
