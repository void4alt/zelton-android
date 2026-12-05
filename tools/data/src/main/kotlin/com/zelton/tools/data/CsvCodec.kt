package com.zelton.tools.data

object CsvCodec {
    fun delimiterChar(name: String): Char = when (name) {
        "Semicolon" -> ';'
        "Tab" -> '\t'
        "Pipe" -> '|'
        else -> ','
    }

    fun parse(input: String, delimiter: Char = ','): List<List<String>> {
        if (input.isEmpty()) return emptyList()
        val rows = mutableListOf<MutableList<String>>()
        var currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    cell.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    delimiter -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    '\n' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    else -> cell.append(c)
                }
            }
            i++
        }
        if (inQuotes) {
            throw IllegalArgumentException("Unclosed quoted field in CSV")
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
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
