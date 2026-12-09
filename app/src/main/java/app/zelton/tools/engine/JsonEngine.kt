package app.zelton.tools.engine

sealed interface JsonValue {
    data class Obj(val entries: List<Pair<String, JsonValue>>) : JsonValue
    data class Arr(val items: List<JsonValue>) : JsonValue
    data class Str(val value: String) : JsonValue
    data class Num(val raw: String) : JsonValue
    data class Bool(val value: Boolean) : JsonValue
    data object Null : JsonValue
}

class JsonParseException(message: String, val line: Int, val column: Int) :
    Exception("$message (line $line, column $column)")

object JsonEngine {

    fun parse(text: String): JsonValue {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.atEnd()) parser.fail("Unexpected trailing content")
        return value
    }

    fun format(text: String, indent: Int = 2): String = serialize(parse(text), indent)

    fun minify(text: String): String = serialize(parse(text), null)

    fun serialize(value: JsonValue, indent: Int?): String {
        val sb = StringBuilder()
        write(value, sb, indent, 0)
        return sb.toString()
    }

    private fun write(value: JsonValue, sb: StringBuilder, indent: Int?, depth: Int) {
        when (value) {
            is JsonValue.Obj -> {
                if (value.entries.isEmpty()) { sb.append("{}"); return }
                sb.append('{')
                value.entries.forEachIndexed { i, (k, v) ->
                    if (i > 0) sb.append(',')
                    newline(sb, indent, depth + 1)
                    writeString(k, sb)
                    sb.append(if (indent == null) ":" else ": ")
                    write(v, sb, indent, depth + 1)
                }
                newline(sb, indent, depth)
                sb.append('}')
            }
            is JsonValue.Arr -> {
                if (value.items.isEmpty()) { sb.append("[]"); return }
                sb.append('[')
                value.items.forEachIndexed { i, v ->
                    if (i > 0) sb.append(',')
                    newline(sb, indent, depth + 1)
                    write(v, sb, indent, depth + 1)
                }
                newline(sb, indent, depth)
                sb.append(']')
            }
            is JsonValue.Str -> writeString(value.value, sb)
            is JsonValue.Num -> sb.append(value.raw)
            is JsonValue.Bool -> sb.append(if (value.value) "true" else "false")
            JsonValue.Null -> sb.append("null")
        }
    }

    private fun newline(sb: StringBuilder, indent: Int?, depth: Int) {
        if (indent == null) return
        sb.append('\n')
        repeat(depth * indent) { sb.append(' ') }
    }

    private fun writeString(s: String, sb: StringBuilder) {
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\u000C")
                else -> if (c < ' ' || c.code > 0x7E) sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
    }

    private class Parser(val text: String) {
        var pos = 0
        var line = 1
        var col = 1

        fun atEnd() = pos >= text.length

        fun fail(message: String): Nothing = throw JsonParseException(message, line, col)

        fun advance(): Char {
            val c = text[pos++]
            if (c == '\n') { line++; col = 1 } else col++
            return c
        }

        fun skipWhitespace() {
            while (!atEnd()) {
                when (text[pos]) {
                    ' ', '\t', '\r', '\n' -> advance()
                    else -> return
                }
            }
        }

        fun parseValue(): JsonValue {
            skipWhitespace()
            if (atEnd()) fail("Expected a value but reached end of input")
            return when (val c = text[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonValue.Str(parseString())
                't' -> { expectWord("true"); JsonValue.Bool(true) }
                'f' -> { expectWord("false"); JsonValue.Bool(false) }
                'n' -> { expectWord("null"); JsonValue.Null }
                else -> if (c == '-' || c.isDigit()) parseNumber() else fail("Unexpected character '$c'")
            }
        }

        private fun expectWord(word: String) {
            for (expected in word) {
                if (atEnd() || text[pos] != expected) fail("Expected '$word'")
                advance()
            }
        }

        private fun parseObject(): JsonValue.Obj {
            advance()
            val entries = mutableListOf<Pair<String, JsonValue>>()
            skipWhitespace()
            if (!atEnd() && text[pos] == '}') { advance(); return JsonValue.Obj(entries) }
            while (true) {
                skipWhitespace()
                if (atEnd() || text[pos] != '"') fail("Expected a quoted key")
                val key = parseString()
                skipWhitespace()
                if (atEnd() || text[pos] != ':') fail("Expected ':' after key")
                advance()
                val value = parseValue()
                entries.add(key to value)
                skipWhitespace()
                if (atEnd()) fail("Unterminated object")
                when (text[pos]) {
                    ',' -> advance()
                    '}' -> { advance(); return JsonValue.Obj(entries) }
                    else -> fail("Expected ',' or '}'")
                }
            }
        }

        private fun parseArray(): JsonValue.Arr {
            advance()
            val items = mutableListOf<JsonValue>()
            skipWhitespace()
            if (!atEnd() && text[pos] == ']') { advance(); return JsonValue.Arr(items) }
            while (true) {
                items.add(parseValue())
                skipWhitespace()
                if (atEnd()) fail("Unterminated array")
                when (text[pos]) {
                    ',' -> advance()
                    ']' -> { advance(); return JsonValue.Arr(items) }
                    else -> fail("Expected ',' or ']'")
                }
            }
        }

        fun parseString(): String {
            advance()
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) fail("Unterminated string")
                when (val c = advance()) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (atEnd()) fail("Unterminated escape")
                        when (val esc = advance()) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > text.length) fail("Invalid unicode escape")
                                val hex = text.substring(pos, pos + 4)
                                if (!hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) fail("Invalid unicode escape")
                                repeat(4) { advance() }
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> fail("Invalid escape character '\u0000$esc'".replace("\u0000", "\\"))
                        }
                    }
                    else -> {
                        if (c < ' ') fail("Control character in string")
                        sb.append(c)
                    }
                }
            }
        }

        private fun parseNumber(): JsonValue.Num {
            val start = pos
            if (!atEnd() && text[pos] == '-') advance()
            if (atEnd() || !text[pos].isDigit()) fail("Invalid number")
            if (text[pos] == '0') advance()
            else while (!atEnd() && text[pos].isDigit()) advance()
            if (!atEnd() && text[pos] == '.') {
                advance()
                if (atEnd() || !text[pos].isDigit()) fail("Invalid number fraction")
                while (!atEnd() && text[pos].isDigit()) advance()
            }
            if (!atEnd() && (text[pos] == 'e' || text[pos] == 'E')) {
                advance()
                if (!atEnd() && (text[pos] == '+' || text[pos] == '-')) advance()
                if (atEnd() || !text[pos].isDigit()) fail("Invalid number exponent")
                while (!atEnd() && text[pos].isDigit()) advance()
            }
            return JsonValue.Num(text.substring(start, pos))
        }
    }
}

data class JsonValidateResult(val valid: Boolean, val message: String, val line: Int = 0, val column: Int = 0)

fun validateJson(text: String): JsonValidateResult = try {
    JsonEngine.parse(text)
    JsonValidateResult(true, "Valid JSON")
} catch (e: JsonParseException) {
    JsonValidateResult(false, e.message ?: "Invalid JSON", e.line, e.column)
} catch (e: Exception) {
    JsonValidateResult(false, e.message ?: "Invalid JSON")
}
