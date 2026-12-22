package com.zelton.core.smart

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object SmartPayloadParser {

    sealed interface ParsedPayload {
        data class Url(
            val url: String,
            val normalizedUrl: String,
            val scheme: String,
            val host: String,
            val isHttps: Boolean,
            val pathAndQuery: String
        ) : ParsedPayload

        data class Wifi(
            val ssid: String,
            val password: String,
            val security: String,
            val hidden: Boolean,
            val raw: String
        ) : ParsedPayload

        data class Email(
            val address: String,
            val subject: String,
            val body: String,
            val raw: String
        ) : ParsedPayload

        data class Phone(
            val number: String,
            val raw: String
        ) : ParsedPayload

        data class Sms(
            val number: String,
            val message: String,
            val raw: String
        ) : ParsedPayload

        data class Geo(
            val latitude: Double,
            val longitude: Double,
            val label: String,
            val raw: String
        ) : ParsedPayload

        data class Upi(
            val vpa: String,
            val payeeName: String,
            val amount: String,
            val currency: String,
            val note: String,
            val raw: String
        ) : ParsedPayload

        data class VCard(
            val fullName: String,
            val org: String,
            val phone: String,
            val email: String,
            val url: String,
            val raw: String
        ) : ParsedPayload

        data class JsonPayload(
            val prettyPreview: String,
            val itemCountSummary: String,
            val raw: String
        ) : ParsedPayload

        data class PlainText(
            val text: String,
            val charCount: Int,
            val lineCount: Int
        ) : ParsedPayload
    }

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_FORMAT_REGEX = Regex("^\\+?[\\d(][\\d\\s\\-().]*\\d$")
    private val URL_EXTRACT_REGEX = Regex(
        "(?i)(?:https?://|(?<![A-Za-z0-9@._/:-])www\\.)[^\\s<>\"'`]+"
    )
    private val GEO_LABEL_COORDS_REGEX = Regex("^-?\\d+(?:\\.\\d+)?,-?\\d+(?:\\.\\d+)?\\((.+)\\)$")

    fun parse(raw: String): ParsedPayload {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ParsedPayload.PlainText(text = "", charCount = 0, lineCount = 0)
        }

        parseWifi(trimmed)?.let { return it }
        parseVCard(trimmed)?.let { return it }
        parseUpi(trimmed)?.let { return it }
        parseGeo(trimmed)?.let { return it }
        parseSms(trimmed)?.let { return it }
        parseMailto(trimmed)?.let { return it }
        parseTel(trimmed)?.let { return it }

        if (!trimmed.any { it.isWhitespace() }) {
            parseUrl(trimmed)?.let { return it }
        }

        if (EMAIL_REGEX.matches(trimmed)) {
            return ParsedPayload.Email(
                address = trimmed,
                subject = "",
                body = "",
                raw = trimmed
            )
        }

        parsePlainPhone(trimmed)?.let { return it }
        parseJson(trimmed)?.let { return it }

        return ParsedPayload.PlainText(
            text = trimmed,
            charCount = trimmed.length,
            lineCount = trimmed.lines().size
        )
    }

    fun extractUrls(text: String): List<ParsedPayload.Url> {
        if (text.isBlank()) return emptyList()
        val seen = LinkedHashMap<String, ParsedPayload.Url>()
        for (match in URL_EXTRACT_REGEX.findAll(text)) {
            val cleaned = stripTrailingUrlPunctuation(match.value)
            val parsed = parseUrl(cleaned) ?: continue
            seen.putIfAbsent(parsed.normalizedUrl, parsed)
        }
        return seen.values.toList()
    }

    private fun stripTrailingUrlPunctuation(candidate: String): String {
        var end = candidate.length
        while (end > 0) {
            val ch = candidate[end - 1]
            val shouldStrip = when (ch) {
                '.', ',', ';', ':', '!', '?', '\'', '"', '>' -> true
                ')' -> countChar(candidate, end, ')') > countChar(candidate, end, '(')
                ']' -> countChar(candidate, end, ']') > countChar(candidate, end, '[')
                else -> false
            }
            if (!shouldStrip) break
            end--
        }
        return candidate.substring(0, end)
    }

    private fun countChar(value: String, endExclusive: Int, target: Char): Int {
        var count = 0
        for (i in 0 until endExclusive) {
            if (value[i] == target) count++
        }
        return count
    }

    private fun parseUrl(candidate: String): ParsedPayload.Url? {
        val lower = candidate.lowercase()
        val hasScheme = lower.startsWith("https://") || lower.startsWith("http://")
        val isBareWww = lower.startsWith("www.")
        if (!hasScheme && !isBareWww) return null

        val withScheme = if (isBareWww) "https://$candidate" else candidate
        val schemeEnd = withScheme.indexOf("://")
        val rawScheme = withScheme.substring(0, schemeEnd).lowercase()
        val afterScheme = withScheme.substring(schemeEnd + 3)
        if (afterScheme.isEmpty()) return null

        val (host, pathAndQuery, normalizedUrl) = try {
            val uri = URI(withScheme)
            val parsedHost = (uri.host ?: extractAuthorityHost(afterScheme)).lowercase()
            if (!isValidHost(parsedHost)) return null
            val path = uri.rawPath.orEmpty()
            val query = uri.rawQuery?.let { "?$it" }.orEmpty()
            val fragment = uri.rawFragment?.let { "#$it" }.orEmpty()
            val pq = "$path$query$fragment"
            val norm = buildNormalizedUrl(rawScheme, uri.rawUserInfo, parsedHost, uri.port, pq)
            Triple(parsedHost, pq, norm)
        } catch (_: Exception) {
            val slashIdx = afterScheme.indexOfAny(charArrayOf('/', '?', '#'))
            val authority = if (slashIdx >= 0) afterScheme.substring(0, slashIdx) else afterScheme
            val pq = if (slashIdx >= 0) afterScheme.substring(slashIdx) else ""
            val hostOnly = extractAuthorityHost(authority).lowercase()
            if (!isValidHost(hostOnly)) return null
            val portSuffix = authority.substringAfter('@', authority)
                .substringAfter(':', "")
                .takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
                ?.let { ":$it" }
                .orEmpty()
            val norm = "$rawScheme://$hostOnly$portSuffix$pq"
            Triple(hostOnly, pq, norm)
        }

        return ParsedPayload.Url(
            url = candidate,
            normalizedUrl = normalizedUrl,
            scheme = rawScheme,
            host = host,
            isHttps = rawScheme == "https",
            pathAndQuery = pathAndQuery
        )
    }

    private fun extractAuthorityHost(authorityOrAfterScheme: String): String {
        val authority = authorityOrAfterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val withoutUser = authority.substringAfter('@', authority)
        return if (withoutUser.startsWith("[")) {
            withoutUser.substringBefore(']') + "]"
        } else {
            withoutUser.substringBefore(':')
        }
    }

    private fun buildNormalizedUrl(
        scheme: String,
        userInfo: String?,
        host: String,
        port: Int,
        pathAndQuery: String
    ): String {
        val userPart = if (!userInfo.isNullOrEmpty()) "$userInfo@" else ""
        val portPart = if (port > 0) ":$port" else ""
        return "$scheme://$userPart$host$portPart$pathAndQuery"
    }

    private fun isValidHost(host: String): Boolean {
        if (host.isBlank()) return false
        if (host.startsWith(".") || host.endsWith(".")) return false
        if (host == "localhost") return true
        if (host.startsWith("[") && host.endsWith("]")) return host.length > 2
        val parts = host.split('.')
        return parts.size >= 2 && parts.all { it.isNotEmpty() && !it.any(Char::isWhitespace) }
    }

    private fun parseWifi(input: String): ParsedPayload.Wifi? {
        if (!input.startsWith("WIFI:", ignoreCase = true)) return null
        val fields = LinkedHashMap<String, String>()
        var i = 5
        val len = input.length

        while (i < len) {
            val keyStart = i
            while (i < len && input[i] != ':' && input[i] != ';') {
                i++
            }
            if (i >= len) break
            if (input[i] == ';') {
                i++
                continue
            }
            val key = input.substring(keyStart, i).trim().uppercase()
            i++ // skip ':'

            val value = StringBuilder()
            var escaped = false
            while (i < len) {
                val c = input[i]
                if (escaped) {
                    value.append(c)
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == ';') {
                    i++
                    break
                } else {
                    value.append(c)
                }
                i++
            }
            if (escaped) {
                value.append('\\')
            }
            if (key.isNotEmpty() && !fields.containsKey(key)) {
                fields[key] = value.toString()
            }
        }

        if (fields.isEmpty()) return null
        val ssid = fields["S"].orEmpty()
        val password = fields["P"].orEmpty()
        val security = fields["T"]?.takeIf { it.isNotBlank() }
            ?: if (password.isEmpty()) "nopass" else "WPA"
        val hidden = fields["H"]?.equals("true", ignoreCase = true) == true

        return ParsedPayload.Wifi(
            ssid = ssid,
            password = password,
            security = security,
            hidden = hidden,
            raw = input
        )
    }

    private fun parseVCard(input: String): ParsedPayload.VCard? {
        if (!input.startsWith("BEGIN:VCARD", ignoreCase = true)) return null
        val unfolded = input.replace(Regex("\r?\n[ \t]"), "")
        val lines = unfolded.split(Regex("\r?\n"))

        var fullName = ""
        var structuredName = ""
        var org = ""
        var phone = ""
        var email = ""
        var url = ""

        for (line in lines) {
            val colonIdx = line.indexOf(':')
            if (colonIdx <= 0) continue
            val propPart = line.substring(0, colonIdx)
            val propName = propPart.substringBefore(';').trim().uppercase()
            val rawValue = line.substring(colonIdx + 1).trim()
            val value = unescapeVCardValue(rawValue)

            when (propName) {
                "FN" -> if (fullName.isEmpty() && value.isNotEmpty()) fullName = value
                "N" -> if (structuredName.isEmpty() && rawValue.isNotEmpty()) {
                    val parts = rawValue.split(';').map { unescapeVCardValue(it).trim() }
                    val last = parts.getOrNull(0).orEmpty()
                    val first = parts.getOrNull(1).orEmpty()
                    val middle = parts.getOrNull(2).orEmpty()
                    val prefix = parts.getOrNull(3).orEmpty()
                    val suffix = parts.getOrNull(4).orEmpty()
                    structuredName = listOf(prefix, first, middle, last, suffix)
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                }
                "ORG" -> if (org.isEmpty() && rawValue.isNotEmpty()) {
                    org = rawValue.split(';')
                        .map { unescapeVCardValue(it).trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(", ")
                }
                "TEL" -> if (phone.isEmpty() && value.isNotEmpty()) phone = value
                "EMAIL" -> if (email.isEmpty() && value.isNotEmpty()) email = value
                "URL" -> if (url.isEmpty() && value.isNotEmpty()) url = value
            }
        }

        return ParsedPayload.VCard(
            fullName = fullName.ifEmpty { structuredName },
            org = org,
            phone = phone,
            email = email,
            url = url,
            raw = input
        )
    }

    private fun unescapeVCardValue(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                when (val next = value[i + 1]) {
                    'n', 'N' -> sb.append('\n')
                    '\\', ',', ';', ':' -> sb.append(next)
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun parseUpi(input: String): ParsedPayload.Upi? {
        if (!input.startsWith("upi://pay", ignoreCase = true)) return null
        val query = input.substringAfter('?', "")
        if (query.isEmpty()) return null
        val params = parseQueryParams(query)
        val vpa = params["pa"].orEmpty()
        if (vpa.isBlank() && params.isEmpty()) return null

        return ParsedPayload.Upi(
            vpa = vpa,
            payeeName = params["pn"].orEmpty(),
            amount = params["am"].orEmpty(),
            currency = params["cu"].orEmpty(),
            note = params["tn"].orEmpty(),
            raw = input
        )
    }

    private fun parseGeo(input: String): ParsedPayload.Geo? {
        if (!input.startsWith("geo:", ignoreCase = true)) return null
        val afterPrefix = input.substring(4)
        val coordsPart = afterPrefix.substringBefore('?').substringBefore(';')
        val queryPart = afterPrefix.substringAfter('?', "")
        val parts = coordsPart.split(',')
        if (parts.size < 2) return null

        val lat = parts[0].trim().toDoubleOrNull() ?: return null
        val lon = parts[1].trim().toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null

        val params = if (queryPart.isNotEmpty()) parseQueryParams(queryPart) else emptyMap()
        val rawQueryLabel = params["q"].orEmpty().trim()
        val labelMatch = GEO_LABEL_COORDS_REGEX.matchEntire(rawQueryLabel)
        val label = labelMatch?.groupValues?.get(1)?.trim() ?: rawQueryLabel

        return ParsedPayload.Geo(
            latitude = lat,
            longitude = lon,
            label = label,
            raw = input
        )
    }

    private fun parseSms(input: String): ParsedPayload.Sms? {
        val lower = input.lowercase()
        val (rest, isSmsto) = when {
            lower.startsWith("smsto:") -> input.substring(6) to true
            lower.startsWith("sms:") -> input.substring(4).removePrefix("//") to false
            else -> return null
        }
        if (rest.isBlank()) return null

        val (number, message) = if (!isSmsto && rest.contains('?')) {
            val num = rest.substringBefore('?').trim()
            val params = parseQueryParams(rest.substringAfter('?'))
            num to (params["body"] ?: "")
        } else if (rest.contains(':')) {
            val colonIdx = rest.indexOf(':')
            rest.substring(0, colonIdx).trim() to rest.substring(colonIdx + 1)
        } else {
            rest.trim() to ""
        }

        if (number.isBlank()) return null
        return ParsedPayload.Sms(
            number = number,
            message = message,
            raw = input
        )
    }

    private fun parseMailto(input: String): ParsedPayload.Email? {
        if (!input.startsWith("mailto:", ignoreCase = true)) return null
        val rest = input.substring(7)
        val address = decodeUrlComponent(rest.substringBefore('?')).trim()
        if (address.isBlank()) return null
        val query = rest.substringAfter('?', "")
        val params = if (query.isNotEmpty()) parseQueryParams(query) else emptyMap()

        return ParsedPayload.Email(
            address = address,
            subject = params["subject"].orEmpty(),
            body = params["body"].orEmpty(),
            raw = input
        )
    }

    private fun parseTel(input: String): ParsedPayload.Phone? {
        if (!input.startsWith("tel:", ignoreCase = true)) return null
        val number = input.substring(4).trim()
        val digitCount = number.count(Char::isDigit)
        if (digitCount < 3) return null
        return ParsedPayload.Phone(number = number, raw = input)
    }

    private fun parsePlainPhone(input: String): ParsedPayload.Phone? {
        if (!PHONE_FORMAT_REGEX.matches(input)) return null
        if (input.contains("..")) return null
        val digits = input.count(Char::isDigit)
        val validLength = if (input.startsWith("+")) digits in 7..15 else digits in 10..15
        if (!validLength) return null
        // Reject plain decimal numbers like 12345.67890 or IP-like dot sequences
        if (!input.startsWith("+") && input.count { it == '.' } == 1 && !input.any { it == '-' || it == ' ' || it == '(' }) {
            return null
        }
        return ParsedPayload.Phone(number = input, raw = input)
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val eqIdx = pair.indexOf('=')
            val key = decodeUrlComponent(if (eqIdx >= 0) pair.substring(0, eqIdx) else pair).lowercase()
            val value = if (eqIdx >= 0) decodeUrlComponent(pair.substring(eqIdx + 1)) else ""
            if (key.isNotEmpty() && !map.containsKey(key)) {
                map[key] = value
            }
        }
        return map
    }

    private fun decodeUrlComponent(value: String): String {
        return try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }
    }

    private fun parseJson(input: String): ParsedPayload.JsonPayload? {
        if (!input.startsWith("{") && !input.startsWith("[")) return null
        val parser = JsonReader(input)
        val parsed = parser.parseRoot() ?: return null
        val summary = when (parsed) {
            is JsonValue.Obj -> {
                val n = parsed.entries.size
                if (n == 1) "1 key" else "$n keys"
            }
            is JsonValue.Arr -> {
                val n = parsed.items.size
                if (n == 1) "1 item" else "$n items"
            }
            else -> return null
        }
        val pretty = formatJson(parsed, indent = 0)
        return ParsedPayload.JsonPayload(
            prettyPreview = pretty,
            itemCountSummary = summary,
            raw = input
        )
    }

    private sealed interface JsonValue {
        data class Obj(val entries: List<Pair<String, JsonValue>>) : JsonValue
        data class Arr(val items: List<JsonValue>) : JsonValue
        data class Str(val value: String) : JsonValue
        data class Num(val raw: String) : JsonValue
        data class Bool(val value: Boolean) : JsonValue
        data object Null : JsonValue
    }

    private class JsonReader(private val src: String) {
        private var pos = 0

        fun parseRoot(): JsonValue? {
            skipWs()
            val value = when (peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                else -> return null
            } ?: return null
            skipWs()
            return if (pos == src.length) value else null
        }

        private fun parseValue(): JsonValue? {
            skipWs()
            return when (val c = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()?.let { JsonValue.Str(it) }
                't' -> parseLiteral("true", JsonValue.Bool(true))
                'f' -> parseLiteral("false", JsonValue.Bool(false))
                'n' -> parseLiteral("null", JsonValue.Null)
                '-', in '0'..'9' -> parseNumber()
                else -> null
            }
        }

        private fun parseObject(): JsonValue.Obj? {
            if (!consume('{')) return null
            skipWs()
            val entries = ArrayList<Pair<String, JsonValue>>()
            if (peek() == '}') {
                pos++
                return JsonValue.Obj(entries)
            }
            while (true) {
                skipWs()
                val key = parseString() ?: return null
                skipWs()
                if (!consume(':')) return null
                val value = parseValue() ?: return null
                entries.add(key to value)
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return JsonValue.Obj(entries)
                    }
                    else -> return null
                }
            }
        }

        private fun parseArray(): JsonValue.Arr? {
            if (!consume('[')) return null
            skipWs()
            val items = ArrayList<JsonValue>()
            if (peek() == ']') {
                pos++
                return JsonValue.Arr(items)
            }
            while (true) {
                val value = parseValue() ?: return null
                items.add(value)
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return JsonValue.Arr(items)
                    }
                    else -> return null
                }
            }
        }

        private fun parseString(): String? {
            if (!consume('"')) return null
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when {
                    c == '"' -> return sb.toString()
                    c < ' ' -> return null
                    c == '\\' -> {
                        if (pos >= src.length) return null
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) return null
                                val hex = src.substring(pos, pos + 4)
                                val code = hex.toIntOrNull(16) ?: return null
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> return null
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return null
        }

        private fun parseLiteral(expected: String, result: JsonValue): JsonValue? {
            if (!src.startsWith(expected, pos)) return null
            pos += expected.length
            return result
        }

        private fun parseNumber(): JsonValue.Num? {
            val start = pos
            if (peek() == '-') pos++
            when (peek()) {
                '0' -> pos++
                in '1'..'9' -> while (peek() in '0'..'9') pos++
                else -> return null
            }
            if (peek() == '.') {
                pos++
                if (peek() !in '0'..'9') return null
                while (peek() in '0'..'9') pos++
            }
            if (peek() == 'e' || peek() == 'E') {
                pos++
                if (peek() == '+' || peek() == '-') pos++
                if (peek() !in '0'..'9') return null
                while (peek() in '0'..'9') pos++
            }
            return JsonValue.Num(src.substring(start, pos))
        }

        private fun skipWs() {
            while (pos < src.length) {
                val c = src[pos]
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                    pos++
                } else {
                    break
                }
            }
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'

        private fun consume(expected: Char): Boolean {
            if (pos < src.length && src[pos] == expected) {
                pos++
                return true
            }
            return false
        }
    }

    private fun formatJson(value: JsonValue, indent: Int): String {
        val pad = "  ".repeat(indent)
        val childPad = "  ".repeat(indent + 1)
        return when (value) {
            is JsonValue.Obj -> {
                if (value.entries.isEmpty()) "{}"
                else value.entries.joinToString(
                    separator = ",\n",
                    prefix = "{\n",
                    postfix = "\n$pad}"
                ) { (k, v) ->
                    "$childPad\"${escapeJsonString(k)}\": ${formatJson(v, indent + 1)}"
                }
            }
            is JsonValue.Arr -> {
                if (value.items.isEmpty()) "[]"
                else value.items.joinToString(
                    separator = ",\n",
                    prefix = "[\n",
                    postfix = "\n$pad]"
                ) { item ->
                    "$childPad${formatJson(item, indent + 1)}"
                }
            }
            is JsonValue.Str -> "\"${escapeJsonString(value.value)}\""
            is JsonValue.Num -> value.raw
            is JsonValue.Bool -> value.value.toString()
            JsonValue.Null -> "null"
        }
    }

    private fun escapeJsonString(value: String): String {
        val sb = StringBuilder(value.length)
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') {
                    sb.append(String.format("\\u%04x", c.code))
                } else {
                    sb.append(c)
                }
            }
        }
        return sb.toString()
    }
}
