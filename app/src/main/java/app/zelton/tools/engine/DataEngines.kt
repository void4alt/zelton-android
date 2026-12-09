package app.zelton.tools.engine

object CsvEngine {

    private val candidates = listOf(',', ';', '\t', '|')

    fun detectDelimiter(text: String): Char {
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return ','
        var best = ','
        var bestCount = -1
        for (candidate in candidates) {
            var count = 0
            var inQuotes = false
            for (c in firstLine) {
                when {
                    c == '"' -> inQuotes = !inQuotes
                    !inQuotes && c == candidate -> count++
                }
            }
            if (count > bestCount) {
                bestCount = count
                best = candidate
            }
        }
        return best
    }

    fun parse(text: String, delimiter: Char = detectDelimiter(text)): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        val src = text.removePrefix("\uFEFF")
        while (i < src.length) {
            val c = src[i]
            when {
                inQuotes -> when {
                    c == '"' && i + 1 < src.length && src[i + 1] == '"' -> { cell.append('"'); i++ }
                    c == '"' -> inQuotes = false
                    else -> cell.append(c)
                }
                c == '"' && cell.isEmpty() -> inQuotes = true
                c == delimiter -> { row.add(cell.toString()); cell.clear() }
                c == '\r' -> {
                    if (i + 1 < src.length && src[i + 1] == '\n') i++
                    row.add(cell.toString()); cell.clear(); rows.add(row); row = mutableListOf()
                }
                c == '\n' -> { row.add(cell.toString()); cell.clear(); rows.add(row); row = mutableListOf() }
                else -> cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            rows.add(row)
        }
        return rows.filterNot { r -> r.size == 1 && r[0].isBlank() }
    }

    fun serialize(rows: List<List<String>>, delimiter: Char = ','): String {
        val sb = StringBuilder()
        rows.forEachIndexed { index, row ->
            if (index > 0) sb.append('\n')
            row.forEachIndexed { cellIndex, cell ->
                if (cellIndex > 0) sb.append(delimiter)
                sb.append(escape(cell, delimiter))
            }
        }
        return sb.toString()
    }

    private fun escape(value: String, delimiter: Char): String {
        val needsQuote = value.contains(delimiter) || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuote) "\"$escaped\"" else escaped
    }

    fun csvToJson(text: String, pretty: Boolean = true): Result<String> = runCatching {
        val delimiter = detectDelimiter(text)
        val rows = parse(text, delimiter)
        require(rows.isNotEmpty()) { "CSV contains no rows" }
        val header = dedupeHeader(rows.first())
        val objects = rows.drop(1).filter { r -> r.any { it.isNotBlank() } }.map { row ->
            JsonValue.Obj(header.mapIndexed { index, key ->
                key to (row.getOrNull(index)?.let { JsonValue.Str(it) } ?: JsonValue.Null)
            })
        }
        JsonEngine.serialize(JsonValue.Arr(objects), if (pretty) 2 else null)
    }

    private fun dedupeHeader(header: List<String>): List<String> {
        val seen = mutableMapOf<String, Int>()
        return header.mapIndexed { index, raw ->
            val name = raw.trim().ifEmpty { "column_${index + 1}" }
            val count = seen.getOrDefault(name, 0)
            seen[name] = count + 1
            if (count == 0) name else "${name}_${count + 1}"
        }
    }

    fun jsonToCsv(text: String): Result<String> = runCatching {
        val root = JsonEngine.parse(text)
        val items = when (root) {
            is JsonValue.Arr -> root.items
            is JsonValue.Obj -> listOf(root)
            else -> error("Expected a JSON array of objects")
        }
        require(items.isNotEmpty()) { "JSON array is empty" }
        val columns = LinkedHashSet<String>()
        items.forEach { item ->
            if (item is JsonValue.Obj) item.entries.forEach { columns.add(it.first) }
        }
        val header = if (columns.isEmpty()) listOf("value") else columns.toList()
        val rows = mutableListOf<List<String>>()
        rows.add(header)
        items.forEach { item ->
            rows.add(header.map { col ->
                when (item) {
                    is JsonValue.Obj -> scalar(item.entries.firstOrNull { it.first == col }?.second)
                    else -> scalar(item)
                }
            })
        }
        serialize(rows)
    }

    private fun scalar(value: JsonValue?): String = when (value) {
        null, JsonValue.Null -> ""
        is JsonValue.Str -> value.value
        is JsonValue.Num -> value.raw
        is JsonValue.Bool -> value.value.toString()
        is JsonValue.Arr -> JsonEngine.serialize(value, null)
        is JsonValue.Obj -> JsonEngine.serialize(value, null)
    }

    fun clean(text: String, trimCells: Boolean, dropEmptyRows: Boolean, dedupeRows: Boolean): String {
        val delimiter = detectDelimiter(text)
        var rows = parse(text, delimiter)
        if (trimCells) rows = rows.map { row -> row.map { it.trim() } }
        if (dropEmptyRows) rows = rows.filter { row -> row.any { it.isNotBlank() } }
        if (dedupeRows) rows = rows.distinct()
        return serialize(rows, delimiter)
    }

    fun merge(documents: List<String>, requireMatchingHeaders: Boolean): Result<String> = runCatching {
        require(documents.isNotEmpty()) { "No documents to merge" }
        val parsed = documents.map { parse(it) }
        val header = parsed.first().firstOrNull() ?: error("First document is empty")
        val merged = mutableListOf<List<String>>()
        merged.add(header)
        parsed.forEachIndexed { index, rows ->
            if (index == 0) {
                merged.addAll(rows.drop(1))
            } else {
                val docHeader = rows.firstOrNull() ?: return@forEachIndexed
                if (requireMatchingHeaders && docHeader != header) {
                    error("Document ${index + 1} headers do not match the first document")
                }
                val start = if (requireMatchingHeaders) 1 else 1
                merged.addAll(rows.drop(start))
            }
        }
        serialize(merged)
    }

    fun split(text: String, chunkSize: Int, repeatHeader: Boolean): List<String> {
        val delimiter = detectDelimiter(text)
        val rows = parse(text, delimiter)
        if (rows.isEmpty()) return emptyList()
        val header = rows.first()
        val body = rows.drop(1)
        if (body.isEmpty()) return emptyList()
        return body.chunked(chunkSize.coerceAtLeast(1)).map { chunk ->
            val out = mutableListOf<List<String>>()
            if (repeatHeader) out.add(header)
            out.addAll(chunk)
            serialize(out, delimiter)
        }
    }

    fun sqlInsert(text: String, table: String, includeCreate: Boolean): Result<String> = runCatching {
        val delimiter = detectDelimiter(text)
        val rows = parse(text, delimiter)
        require(rows.size >= 2) { "CSV needs a header row and at least one data row" }
        val header = dedupeHeader(rows.first()).map { it.filter { ch -> ch.isLetterOrDigit() || ch == '_' } }
        val safeTable = table.trim().ifEmpty { "data" }.filter { it.isLetterOrDigit() || it == '_' }
        val sb = StringBuilder()
        if (includeCreate) {
            sb.append("CREATE TABLE $safeTable (\n")
            header.forEachIndexed { i, col ->
                sb.append("  $col TEXT")
                if (i < header.size - 1) sb.append(',')
                sb.append('\n')
            }
            sb.append(");\n\n")
        }
        rows.drop(1).forEach { row ->
            val values = header.indices.map { index ->
                val raw = row.getOrNull(index)?.trim() ?: ""
                when {
                    raw.isEmpty() -> "NULL"
                    raw.toDoubleOrNull() != null -> raw
                    else -> "'" + raw.replace("'", "''") + "'"
                }
            }
            sb.append("INSERT INTO $safeTable (").append(header.joinToString(", ")).append(") VALUES (")
            sb.append(values.joinToString(", ")).append(");\n")
        }
        sb.toString().trimEnd()
    }
}

data class DataValidationReport(val valid: Boolean, val kind: String, val details: List<String>)

object DataValidationEngine {

    fun validateJsonText(text: String): DataValidationReport {
        val result = validateJson(text)
        val details = mutableListOf<String>()
        if (result.valid) {
            val parsed = runCatching { JsonEngine.parse(text) }.getOrNull()
            when (parsed) {
                is JsonValue.Obj -> details.add("Root: object with ${parsed.entries.size} keys")
                is JsonValue.Arr -> details.add("Root: array with ${parsed.items.size} items")
                is JsonValue.Str -> details.add("Root: string")
                is JsonValue.Num -> details.add("Root: number")
                is JsonValue.Bool -> details.add("Root: boolean")
                JsonValue.Null -> details.add("Root: null")
                null -> details.add("Parsed successfully")
            }
            details.add("Syntax: valid")
        } else {
            details.add(result.message)
        }
        return DataValidationReport(result.valid, "JSON", details)
    }

    fun validateCsv(text: String): DataValidationReport {
        val details = mutableListOf<String>()
        return try {
            val delimiter = CsvEngine.detectDelimiter(text)
            val rows = CsvEngine.parse(text, delimiter)
            if (rows.isEmpty()) {
                DataValidationReport(false, "CSV", listOf("CSV contains no rows"))
            } else {
                val expected = rows.first().size
                details.add("Delimiter: '$delimiter'")
                details.add("Rows: ${rows.size} (1 header + ${rows.size - 1} data)")
                details.add("Columns: $expected")
                val ragged = rows.drop(1).count { it.size != expected }
                if (ragged > 0) details.add("Warning: $ragged rows have a different column count")
                else details.add("All rows have consistent column counts")
                DataValidationReport(true, "CSV", details)
            }
        } catch (e: Exception) {
            DataValidationReport(false, "CSV", listOf(e.message ?: "Failed to parse CSV"))
        }
    }
}
