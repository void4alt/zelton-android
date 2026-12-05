package com.zelton.tools.developer

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.TreeMap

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
    private val strictJson = Json { isLenient = false; allowTrailingComma = false }

    fun parse(input: String): JsonParseOutcome {
        if (input.isBlank()) return JsonParseOutcome.Invalid("JSON input is empty", 1, 1)
        return try {
            val el = strictJson.parseToJsonElement(input)
            JsonParseOutcome.Valid(el, computeStats(el))
        } catch (e: Exception) {
            val (line, col, cleanMsg) = extractLocation(e.message.orEmpty(), input)
            JsonParseOutcome.Invalid(cleanMsg, line, col)
        }
    }

    fun format(element: JsonElement, indent: String = "  ", sortKeys: Boolean = false): String {
        val sb = StringBuilder()
        writeElement(element, sb, indent, 0, sortKeys)
        return sb.toString()
    }

    fun minify(element: JsonElement, sortKeys: Boolean = false): String {
        val sorted = if (sortKeys) sortElement(element) else element
        return sorted.toString()
    }

    private fun sortElement(el: JsonElement): JsonElement = when (el) {
        is JsonObject -> JsonObject(TreeMap(el.mapValues { sortElement(it.value) }))
        is JsonArray -> JsonArray(el.map { sortElement(it) })
        else -> el
    }

    private fun writeElement(
        el: JsonElement,
        sb: StringBuilder,
        indent: String,
        depth: Int,
        sortKeys: Boolean
    ) {
        when (el) {
            is JsonPrimitive -> sb.append(el.toString())
            is JsonObject -> {
                if (el.isEmpty()) {
                    sb.append("{}")
                    return
                }
                val entries = if (sortKeys) el.entries.sortedBy { it.key } else el.entries.toList()
                sb.append("{\n")
                entries.forEachIndexed { idx, (k, v) ->
                    sb.append(indent.repeat(depth + 1))
                    sb.append(JsonPrimitive(k).toString())
                    sb.append(": ")
                    writeElement(v, sb, indent, depth + 1, sortKeys)
                    if (idx < entries.lastIndex) sb.append(',')
                    sb.append('\n')
                }
                sb.append(indent.repeat(depth)).append('}')
            }
            is JsonArray -> {
                if (el.isEmpty()) {
                    sb.append("[]")
                    return
                }
                sb.append("[\n")
                el.forEachIndexed { idx, item ->
                    sb.append(indent.repeat(depth + 1))
                    writeElement(item, sb, indent, depth + 1, sortKeys)
                    if (idx < el.lastIndex) sb.append(',')
                    sb.append('\n')
                }
                sb.append(indent.repeat(depth)).append(']')
            }
        }
    }

    private fun computeStats(el: JsonElement): JsonStats {
        var maxDepth = 0
        var keys = 0
        var objects = 0
        var arrays = 0
        var values = 0
        fun walk(node: JsonElement, d: Int) {
            if (d > maxDepth) maxDepth = d
            when (node) {
                is JsonObject -> {
                    objects++
                    keys += node.size
                    node.values.forEach { walk(it, d + 1) }
                }
                is JsonArray -> {
                    arrays++
                    node.forEach { walk(it, d + 1) }
                }
                is JsonPrimitive -> values++
            }
        }
        walk(el, 1)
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
