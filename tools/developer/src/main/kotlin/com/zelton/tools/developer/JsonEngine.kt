package com.zelton.tools.developer

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class JsonStats(
    val depth: Int,
    val keys: Int,
    val objects: Int,
    val arrays: Int,
    val values: Int
)

sealed interface JsonParseOutcome {
    data class Valid(val element: JsonElement, val stats: JsonStats) : JsonParseOutcome
    data class Invalid(val message: String, val line: Int, val column: Int) : JsonParseOutcome
}

object JsonEngine {
    private const val MAX_JSON_CHARS = 5_000_000
    private val strictJson = Json { isLenient = false }

    fun parse(input: String): JsonParseOutcome {
        if (input.isBlank()) return JsonParseOutcome.Invalid("JSON input is empty", 1, 1)
        if (input.length > MAX_JSON_CHARS) {
            return JsonParseOutcome.Invalid("JSON input exceeds maximum supported size (5 MB)", 1, 1)
        }
        return try {
            val el = strictJson.parseToJsonElement(input)
            JsonParseOutcome.Valid(el, computeStats(el))
        } catch (e: StackOverflowError) {
            JsonParseOutcome.Invalid("JSON nesting depth exceeds supported limit", 1, 1)
        } catch (e: Exception) {
            val (line, col, cleanMsg) = extractLocation(e.message.orEmpty(), input)
            JsonParseOutcome.Invalid(cleanMsg, line, col)
        }
    }

    fun format(element: JsonElement, indent: String = "  ", sortKeys: Boolean = false): String {
        val sb = StringBuilder()
        writeFormatted(element, sb, indent, sortKeys, pretty = true)
        return sb.toString()
    }

    fun minify(element: JsonElement, sortKeys: Boolean = false): String {
        val sb = StringBuilder()
        writeFormatted(element, sb, "", sortKeys, pretty = false)
        return sb.toString()
    }

    private sealed interface WriteTask {
        data class Node(val element: JsonElement, val depth: Int) : WriteTask
        data class Literal(val text: String) : WriteTask
    }

    private fun writeFormatted(
        root: JsonElement,
        sb: StringBuilder,
        indent: String,
        sortKeys: Boolean,
        pretty: Boolean
    ) {
        val stack = ArrayDeque<WriteTask>()
        stack.addLast(WriteTask.Node(root, 0))
        while (stack.isNotEmpty()) {
            when (val task = stack.removeLast()) {
                is WriteTask.Literal -> sb.append(task.text)
                is WriteTask.Node -> when (val el = task.element) {
                    is JsonPrimitive -> sb.append(el.toString())
                    is JsonObject -> {
                        if (el.isEmpty()) {
                            sb.append("{}")
                            continue
                        }
                        val entries = if (sortKeys) el.entries.sortedBy { it.key } else el.entries.toList()
                        val depth = task.depth
                        sb.append(if (pretty) "{\n" else "{")
                        stack.addLast(WriteTask.Literal(if (pretty) indent.repeat(depth) + "}" else "}"))
                        for (idx in entries.lastIndex downTo 0) {
                            val (k, v) = entries[idx]
                            val suffix = if (idx < entries.lastIndex) {
                                if (pretty) ",\n" else ","
                            } else {
                                if (pretty) "\n" else ""
                            }
                            if (suffix.isNotEmpty()) stack.addLast(WriteTask.Literal(suffix))
                            stack.addLast(WriteTask.Node(v, depth + 1))
                            val prefix = if (pretty) {
                                indent.repeat(depth + 1) + JsonPrimitive(k).toString() + ": "
                            } else {
                                JsonPrimitive(k).toString() + ":"
                            }
                            stack.addLast(WriteTask.Literal(prefix))
                        }
                    }
                    is JsonArray -> {
                        if (el.isEmpty()) {
                            sb.append("[]")
                            continue
                        }
                        val depth = task.depth
                        sb.append(if (pretty) "[\n" else "[")
                        stack.addLast(WriteTask.Literal(if (pretty) indent.repeat(depth) + "]" else "]"))
                        for (idx in el.lastIndex downTo 0) {
                            val suffix = if (idx < el.lastIndex) {
                                if (pretty) ",\n" else ","
                            } else {
                                if (pretty) "\n" else ""
                            }
                            if (suffix.isNotEmpty()) stack.addLast(WriteTask.Literal(suffix))
                            stack.addLast(WriteTask.Node(el[idx], depth + 1))
                            if (pretty) stack.addLast(WriteTask.Literal(indent.repeat(depth + 1)))
                        }
                    }
                }
            }
        }
    }

    private fun computeStats(el: JsonElement): JsonStats {
        var maxDepth = 0
        var keys = 0
        var objects = 0
        var arrays = 0
        var values = 0
        val stack = ArrayDeque<Pair<JsonElement, Int>>()
        stack.addLast(el to 1)
        while (stack.isNotEmpty()) {
            val (node, d) = stack.removeLast()
            if (d > maxDepth) maxDepth = d
            when (node) {
                is JsonObject -> {
                    objects++
                    keys += node.size
                    node.values.forEach { stack.addLast(it to d + 1) }
                }
                is JsonArray -> {
                    arrays++
                    node.forEach { stack.addLast(it to d + 1) }
                }
                is JsonPrimitive -> values++
            }
        }
        return JsonStats(maxDepth, keys, objects, arrays, values)
    }

    private fun extractLocation(raw: String, input: String): Triple<Int, Int, String> {
        val offsetMatch = Regex("offset (\\d+)").find(raw)
        if (offsetMatch != null) {
            val offset = offsetMatch.groupValues[1].toIntOrNull()?.coerceIn(0, input.length) ?: 0
            val (line, col) = offsetToLineCol(input, offset)
            val msg = raw.substringBefore("\nJSON input:").trim()
            return Triple(line, col, msg.ifBlank { "Invalid JSON syntax" })
        }
        return Triple(1, 1, raw.lineSequence().firstOrNull().orEmpty().ifBlank { "Invalid JSON syntax" })
    }

    private fun offsetToLineCol(text: String, offset: Int): Pair<Int, Int> {
        var line = 1
        var col = 1
        for (i in 0 until offset.coerceAtMost(text.length)) {
            if (text[i] == '\n') {
                line++
                col = 1
            } else {
                col++
            }
        }
        return line to col
    }
}
