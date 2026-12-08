package com.zelton.tools.data

class CsvParseException(
    message: String,
    val line: Int,
    val column: Int
) : IllegalArgumentException(message)

object CsvCodec {
    private const val MAX_CSV_CHARS = 10_000_000

    fun delimiterChar(name: String): Char = when (name) {
        "Semicolon", ";" -> ';'
        "Tab", "\t" -> '\t'
        "Pipe", "|" -> '|'
        else -> ','
    }

    fun parse(input: String, delimiter: Char = ','): List<List<String>> {
        val clean = input.removePrefix("\uFEFF")
        if (clean.isEmpty()) return emptyList()
        if (clean.length > MAX_CSV_CHARS) {
            throw CsvParseException("CSV input exceeds maximum supported size (10 MB)", 1, 1)
        }
        val rows = mutableListOf<MutableList<String>>()
        var currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var justClosedQuote = false
        var fieldStarted = false
        var line = 1
        var col = 1
        var quoteStartLine = 1
        var quoteStartCol = 1
        var i = 0
        while (i < clean.length) {
            val c = clean[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < clean.length && clean[i + 1] == '"') {
                        cell.append('"')
                        i++
                        col++
                    } else {
                        inQuotes = false
                        justClosedQuote = true
                    }
                } else {
                    cell.append(c)
                    if (c == '\n' || (c == '\r' && (i + 1 >= clean.length || clean[i + 1] != '\n'))) {
                        line++
                        col = 0
                    }
                }
            } else {
                if (justClosedQuote && c != delimiter && c != '\r' && c != '\n') {
                    throw CsvParseException(
                        "Unexpected character '$c' after closing quote at line $line, column $col",
                        line,
                        col
                    )
                }
                when (c) {
                    '"' -> {
                        if (cell.isNotEmpty() || fieldStarted) {
                            throw CsvParseException(
                                "Unexpected quote in unquoted CSV field at line $line, column $col",
                                line,
                                col
                            )
                        }
                        inQuotes = true
                        fieldStarted = true
                        quoteStartLine = line
                        quoteStartCol = col
                    }
                    delimiter -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        justClosedQuote = false
                        fieldStarted = false
                    }
                    '\r' -> {
                        if (i + 1 < clean.length && clean[i + 1] == '\n') i++
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        justClosedQuote = false
                        fieldStarted = false
                        line++
                        col = 0
                    }
                    '\n' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                        justClosedQuote = false
                        fieldStarted = false
                        line++
                        col = 0
                    }
                    else -> {
                        cell.append(c)
                        fieldStarted = true
                    }
                }
            }
            i++
            col++
        }
        if (inQuotes) {
            throw CsvParseException(
                "Unclosed quoted field in CSV (opened at line $quoteStartLine, column $quoteStartCol)",
                quoteStartLine,
                quoteStartCol
            )
        }
        if (fieldStarted || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            rows.add(currentRow)
        }
        return rows
    }

    fun format(rows: List<List<String>>, delimiter: Char = ','): String {
        return rows.joinToString("\n") { row ->
            row.joinToString(delimiter.toString()) { value ->
                val needsQuotes = value.contains(delimiter) || value.contains('"') ||
                    value.contains('\n') || value.contains('\r')
                if (!needsQuotes) value
                else "\"" + value.replace("\"", "\"\"") + "\""
            }
        }
    }
}
