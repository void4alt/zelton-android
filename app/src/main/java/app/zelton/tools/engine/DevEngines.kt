package app.zelton.tools.engine

import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.random.Random

object EncodeEngine {

    fun base64Encode(text: String): String = Base64.getEncoder().encodeToString(text.toByteArray())

    fun base64Decode(input: String): Result<String> = runCatching {
        val cleaned = input.filterNot { it.isWhitespace() }.trimEnd('=')
            .replace('-', '+').replace('_', '/')
        String(Base64.getDecoder().decode(cleaned.padEnd((cleaned.length + 3) / 4 * 4, '=')))
    }

    fun urlEncode(input: String): String = URLEncoder.encode(input, "UTF-8")

    fun urlDecode(input: String): Result<String> = runCatching { URLDecoder.decode(input, "UTF-8") }
}

data class JwtDecoded(
    val header: String,
    val payload: String,
    val signature: String,
    val expiresAt: Long?,
    val issuedAt: Long?,
    val issuer: String?,
    val subject: String?
)

object JwtEngine {

    fun decode(token: String): Result<JwtDecoded> = runCatching {
        val trimmed = token.trim()
        val parts = trimmed.split('.')
        require(parts.size == 3) { "A JWT must have three dot-separated parts" }
        val decoder = Base64.getUrlDecoder()
        val headerJson = String(decoder.decode(parts[0].padEnd((parts[0].length + 3) / 4 * 4, '=')))
        val payloadJson = String(decoder.decode(parts[1].padEnd((parts[1].length + 3) / 4 * 4, '=')))
        val payload = JsonEngine.parse(payloadJson)
        val claims = payload as? JsonValue.Obj
        fun claim(name: String): String? {
            val v = claims?.entries?.firstOrNull { it.first == name }?.second ?: return null
            return when (v) {
                is JsonValue.Str -> v.value
                is JsonValue.Num -> v.raw
                else -> null
            }
        }
        JwtDecoded(
            header = JsonEngine.format(headerJson, 2),
            payload = JsonEngine.format(payloadJson, 2),
            signature = parts[2],
            expiresAt = claim("exp")?.toDoubleOrNull()?.toLong(),
            issuedAt = claim("iat")?.toDoubleOrNull()?.toLong(),
            issuer = claim("iss"),
            subject = claim("sub")
        )
    }
}

object UuidEngine {

    fun v4(): String = UUID.randomUUID().toString()

    fun v4List(count: Int): List<String> = List(count.coerceIn(1, 1000)) { v4() }

    fun v7List(count: Int, random: Random = Random.Default): List<String> =
        List(count.coerceIn(1, 1000)) { v7(random, System.currentTimeMillis()) }

    fun v7(random: Random, timestampMs: Long): String {
        val bytes = ByteArray(16)
        var ts = timestampMs
        for (i in 5 downTo 0) {
            bytes[i] = (ts and 0xFF).toByte()
            ts = ts ushr 8
        }
        for (i in 6..15) bytes[i] = random.nextInt(256).toByte()
        bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x70).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}"
    }
}

data class RegexMatch(val range: IntRange, val value: String, val groups: List<String?>, val startLine: Int)

data class RegexResult(
    val matches: List<RegexMatch>,
    val replaced: String?,
    val error: String?
)

object RegexEngine {

    fun run(pattern: String, input: String, ignoreCase: Boolean, multiline: Boolean, dotAll: Boolean, replacement: String?): RegexResult {
        if (pattern.isEmpty()) return RegexResult(emptyList(), null, "Pattern is empty")
        val options = buildSet {
            if (ignoreCase) add(RegexOption.IGNORE_CASE)
            if (multiline) add(RegexOption.MULTILINE)
            if (dotAll) add(RegexOption.DOT_MATCHES_ALL)
        }
        return try {
            val regex = Regex(pattern, options)
            val matches = regex.findAll(input).take(500).map { m ->
                val line = input.take(m.range.first).count { it == '\n' } + 1
                RegexMatch(m.range, m.value, m.groupValues.drop(1).map { it.ifEmpty { null } }, line)
            }.toList()
            val replaced = replacement?.let { regex.replace(input, it) }
            RegexResult(matches, replaced, null)
        } catch (e: Exception) {
            RegexResult(emptyList(), null, e.message ?: "Invalid pattern")
        }
    }
}

object HashEngine {

    val algorithms = listOf("MD5", "SHA-1", "SHA-256", "SHA-512")

    fun hash(text: String, algorithm: String): String =
        MessageDigest.getInstance(algorithm).digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }

    fun hashAll(text: String): List<Pair<String, String>> = algorithms.map { it to hash(text, it) }
}

data class TimestampInfo(
    val isoUtc: String,
    val isoLocal: String,
    val epochSeconds: Long,
    val epochMillis: Long,
    val humanLocal: String,
    val dayOfWeek: String,
    val relative: String
)

object TimeEngine {

    fun fromEpoch(value: Long, unit: String, zone: ZoneId = ZoneId.systemDefault()): TimestampInfo {
        val millis = when (unit) {
            "Seconds" -> value * 1000
            "Millis" -> value
            "Micros" -> value / 1000
            else -> value
        }
        val instant = Instant.ofEpochMilli(millis)
        val zoned = instant.atZone(zone)
        return TimestampInfo(
            isoUtc = DateTimeFormatter.ISO_INSTANT.format(instant),
            isoLocal = zoned.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            epochSeconds = instant.epochSecond,
            epochMillis = instant.toEpochMilli(),
            humanLocal = zoned.format(DateTimeFormatter.ofPattern("EEE, MMM d yyyy HH:mm:ss")),
            dayOfWeek = zoned.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH),
            relative = relative(instant)
        )
    }

    fun parse(text: String, zone: ZoneId = ZoneId.systemDefault()): TimestampInfo? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val numeric = trimmed.toLongOrNull()
        if (numeric != null) {
            val unit = when {
                abs(numeric) > 100_000_000_000_000L -> "Micros"
                abs(numeric) > 10_000_000_000L -> "Millis"
                else -> "Seconds"
            }
            return fromEpoch(numeric, unit, zone)
        }
        return try {
            val instant = Instant.parse(trimmed)
            fromEpoch(instant.toEpochMilli(), "Millis", zone)
        } catch (_: Exception) {
            try {
                val zoned = ZonedDateTime.parse(trimmed)
                fromEpoch(zoned.toInstant().toEpochMilli(), "Millis", zone)
            } catch (_: Exception) {
                try {
                    val local = LocalDateTime.parse(trimmed.replace(' ', 'T'))
                    fromEpoch(local.atZone(zone).toInstant().toEpochMilli(), "Millis", zone)
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    private fun relative(instant: Instant): String {
        val delta = System.currentTimeMillis() - instant.toEpochMilli()
        val prefix = if (delta >= 0) "ago" else "from now"
        val abs = abs(delta)
        val text = when {
            abs < 60_000 -> "${abs / 1000} seconds"
            abs < 3_600_000 -> "${abs / 60_000} minutes"
            abs < 86_400_000 -> "${abs / 3_600_000} hours"
            abs < 2_592_000_000 -> "${abs / 86_400_000} days"
            abs < 31_536_000_000 -> "${abs / 2_592_000_000} months"
            else -> "${abs / 31_536_000_000} years"
        }
        return "$text $prefix"
    }
}

data class ColorInfo(
    val hex: String,
    val rgb: String,
    val hsl: String,
    val hsv: String,
    val css: String,
    val red: Int,
    val green: Int,
    val blue: Int
)

object ColorEngine {

    fun parse(input: String): ColorInfo? {
        val text = input.trim().lowercase()
        if (text.isEmpty()) return null
        val hexCandidate = text.removePrefix("#")
        if (hexCandidate.matches(Regex("[0-9a-f]{3}")) || hexCandidate.matches(Regex("[0-9a-f]{6}"))) {
            val full = if (hexCandidate.length == 3) hexCandidate.map { "$it$it" }.joinToString("") else hexCandidate
            val r = full.substring(0, 2).toInt(16)
            val g = full.substring(2, 4).toInt(16)
            val b = full.substring(4, 6).toInt(16)
            return fromRgb(r, g, b)
        }
        Regex("rgba?\\(([^)]+)\\)").find(text)?.let { m ->
            val parts = m.groupValues[1].split(',').map { it.trim() }
            if (parts.size >= 3) {
                val r = parts[0].toIntOrNull() ?: return null
                val g = parts[1].toIntOrNull() ?: return null
                val b = parts[2].toIntOrNull() ?: return null
                return fromRgb(r, g, b)
            }
        }
        Regex("hsla?\\(([^)]+)\\)").find(text)?.let { m ->
            val parts = m.groupValues[1].split(',').map { it.trim().replace("%", "") }
            if (parts.size >= 3) {
                val h = parts[0].toFloatOrNull() ?: return null
                val s = (parts[1].toFloatOrNull() ?: return null) / 100f
                val l = (parts[2].toFloatOrNull() ?: return null) / 100f
                val (r, g, b) = hslToRgb(h, s, l)
                return fromRgb(r, g, b)
            }
        }
        val named = mapOf(
            "black" to 0x000000, "white" to 0xffffff, "red" to 0xff0000, "green" to 0x008000,
            "blue" to 0x0000ff, "yellow" to 0xffff00, "orange" to 0xffa500, "purple" to 0x800080,
            "pink" to 0xffc0cb, "gray" to 0x808080, "grey" to 0x808080, "cyan" to 0x00ffff,
            "magenta" to 0xff00ff, "lime" to 0x00ff00, "navy" to 0x000080, "teal" to 0x008080,
            "olive" to 0x808000, "maroon" to 0x800000, "gold" to 0xffd700, "violet" to 0xee82ee
        )
        named[text]?.let { v ->
            return fromRgb((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
        }
        return null
    }

    private fun fromRgb(r: Int, g: Int, b: Int): ColorInfo {
        val red = r.coerceIn(0, 255)
        val green = g.coerceIn(0, 255)
        val blue = b.coerceIn(0, 255)
        val (h, s, v) = rgbToHsv(red, green, blue)
        val (h2, s2, l) = rgbToHsl(red, green, blue)
        val hex = "#%02X%02X%02X".format(red, green, blue)
        return ColorInfo(
            hex = hex,
            rgb = "rgb($red, $green, $blue)",
            hsl = "hsl(${h2.roundToLong()}, ${(s2 * 100).roundToLong()}%, ${(l * 100).roundToLong()}%)",
            hsv = "hsv(${h.roundToLong()}, ${(s * 100).roundToLong()}%, ${(v * 100).roundToLong()}%)",
            css = hex.lowercase(),
            red = red, green = green, blue = blue
        )
    }

    fun rgbToHsv(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val delta = max - min
        val h = when {
            delta == 0f -> 0f
            max == rf -> 60f * (((gf - bf) / delta) % 6f)
            max == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }
        val s = if (max == 0f) 0f else delta / max
        return Triple(if (h < 0) h + 360f else h, s, max)
    }

    fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val l = (max + min) / 2f
        if (max == min) return Triple(0f, 0f, l)
        val d = max - min
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        val h = when (max) {
            rf -> ((gf - bf) / d + if (gf < bf) 6f else 0f) * 60f
            gf -> ((bf - rf) / d + 2f) * 60f
            else -> ((rf - gf) / d + 4f) * 60f
        }
        return Triple(h, s, l)
    }

    fun hslToRgb(h: Float, s: Float, l: Float): Triple<Int, Int, Int> {
        val c = (1f - abs(2f * l - 1f)) * s
        val hp = ((h % 360f) + 360f) % 360f / 60f
        val x = c * (1f - abs(hp % 2f - 1f))
        val (r1, g1, b1) = when {
            hp < 1f -> Triple(c, x, 0f)
            hp < 2f -> Triple(x, c, 0f)
            hp < 3f -> Triple(0f, c, x)
            hp < 4f -> Triple(0f, x, c)
            hp < 5f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val m = l - c / 2f
        return Triple(((r1 + m) * 255).roundToLong().toInt(), ((g1 + m) * 255).roundToLong().toInt(), ((b1 + m) * 255).roundToLong().toInt())
    }
}

data class PasswordResult(val password: String, val entropyBits: Double)

object PasswordEngine {

    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val DIGITS = "0123456789"
    private const val SYMBOLS = "!@#\$%^&*()_+-=[]{};:,.<>?/~"
    private const val AMBIGUOUS = "Il1O0o"

    fun generate(
        length: Int,
        lower: Boolean,
        upper: Boolean,
        digits: Boolean,
        symbols: Boolean,
        excludeAmbiguous: Boolean,
        random: Random = Random.Default
    ): PasswordResult {
        var pool = buildString {
            if (lower) append(LOWER)
            if (upper) append(UPPER)
            if (digits) append(DIGITS)
            if (symbols) append(SYMBOLS)
        }
        if (pool.isEmpty()) pool = LOWER
        if (excludeAmbiguous) pool = pool.filterNot { it in AMBIGUOUS }
        val n = length.coerceIn(4, 128)
        val password = buildString {
            repeat(n) { append(pool[random.nextInt(pool.length)]) }
        }
        val entropy = n * log2(pool.length.toDouble())
        return PasswordResult(password, entropy)
    }

    fun strengthLabel(entropy: Double): String = when {
        entropy < 40 -> "Weak"
        entropy < 60 -> "Fair"
        entropy < 80 -> "Strong"
        else -> "Excellent"
    }
}

object SqlFormatter {

    private val keywords = listOf(
        "SELECT", "FROM", "WHERE", "GROUP BY", "ORDER BY", "HAVING", "LIMIT", "OFFSET",
        "INNER JOIN", "LEFT JOIN", "RIGHT JOIN", "FULL JOIN", "CROSS JOIN", "JOIN",
        "UNION ALL", "UNION", "VALUES", "SET", "INSERT INTO", "UPDATE", "DELETE FROM",
        "CREATE TABLE", "ALTER TABLE", "DROP TABLE", "ON", "AND", "OR"
    )

    fun format(sql: String): String {
        val tokens = tokenize(sql)
        val sb = StringBuilder()
        var indent = 0
        tokens.forEachIndexed { _, raw ->
            val token = raw.trim()
            if (token.isEmpty()) return@forEachIndexed
            val upper = token.uppercase()
            when {
                upper == ";" -> { sb.append(";\n\n"); indent = 0 }
                upper == "(" -> { sb.append(" ("); indent++ }
                upper == ")" -> { indent = (indent - 1).coerceAtLeast(0); sb.append(")") }
                token == "," -> sb.append(",\n").append("    ".repeat(indent.coerceAtLeast(1)))
                keywords.any { upper == it || upper.startsWith("$it ") } -> {
                    if (sb.isNotEmpty()) sb.append('\n')
                    sb.append("    ".repeat(indent)).append(upper).append(' ')
                }
                else -> {
                    if (sb.isNotEmpty() && sb.last() != '\n') sb.append(' ')
                    sb.append(token)
                }
            }
        }
        return sb.toString().replace(Regex("[ \\t]+\n"), "\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private fun tokenize(sql: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        fun flush() {
            if (current.isNotEmpty()) { out.add(current.toString()); current.clear() }
        }
        while (i < sql.length) {
            val c = sql[i]
            when {
                c == '\'' || c == '"' -> {
                    flush()
                    val quote = c
                    val sb = StringBuilder().append(quote)
                    i++
                    while (i < sql.length) {
                        sb.append(sql[i])
                        if (sql[i] == quote) {
                            if (i + 1 < sql.length && sql[i + 1] == quote) { sb.append(sql[i + 1]); i += 2; continue }
                            i++; break
                        }
                        i++
                    }
                    out.add(sb.toString())
                    continue
                }
                c == '-' && i + 1 < sql.length && sql[i + 1] == '-' -> {
                    flush()
                    val end = sql.indexOf('\n', i).let { if (it < 0) sql.length else it }
                    out.add(sql.substring(i, end))
                    i = end
                    continue
                }
                c.isWhitespace() -> { flush(); i++ }
                c == '(' || c == ')' || c == ',' || c == ';' -> { flush(); out.add(c.toString()); i++ }
                else -> { current.append(c); i++ }
            }
        }
        flush()
        return mergeKeywords(out)
    }

    private fun mergeKeywords(tokens: List<String>): List<String> {
        val result = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            var matched: String? = null
            for (kw in keywords.sortedByDescending { it.length }) {
                val parts = kw.split(' ')
                if (i + parts.size <= tokens.size && parts.indices.all { p -> tokens[i + p].uppercase() == parts[p] }) {
                    matched = kw
                    result.add(kw)
                    i += parts.size
                    break
                }
            }
            if (matched == null) { result.add(tokens[i]); i++ }
        }
        return result
    }
}

object MarkupFormatter {

    private val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr")

    fun formatXml(xml: String, indentSize: Int = 2): String = formatMarkup(xml, indentSize, false)

    fun formatHtml(html: String, indentSize: Int = 2): String = formatMarkup(html, indentSize, true)

    private fun formatMarkup(input: String, indentSize: Int, html: Boolean): String {
        val out = StringBuilder()
        var depth = 0
        var i = 0
        val pad = { " ".repeat((depth * indentSize).coerceAtLeast(0)) }
        fun line(text: String) {
            if (out.isNotEmpty()) out.append('\n')
            out.append(pad()).append(text)
        }
        while (i < input.length) {
            if (input[i] == '<') {
                val end = findTagEnd(input, i)
                if (end < 0) { line(input.substring(i).trim()); break }
                val tag = input.substring(i, end + 1)
                val lower = tag.lowercase()
                when {
                    lower.startsWith("</") -> {
                        depth = (depth - 1).coerceAtLeast(0)
                        line(tag.trim())
                    }
                    lower.startsWith("<!--") || lower.startsWith("<![cdata[") || lower.startsWith("<?") || lower.startsWith("<!doctype") -> line(tag.trim())
                    tag.endsWith("/>") -> line(tag.trim())
                    else -> {
                        val name = tag.removePrefix("<").trimStart().takeWhile { it.isLetterOrDigit() || it == '-' || it == ':' }.lowercase()
                        line(tag.trim())
                        if (!(html && name in voidTags)) depth++
                    }
                }
                i = end + 1
            } else {
                val next = input.indexOf('<', i).let { if (it < 0) input.length else it }
                val text = input.substring(i, next).trim()
                if (text.isNotEmpty()) line(text)
                i = next
            }
        }
        return out.toString()
    }

    private fun findTagEnd(input: String, start: Int): Int {
        var quote: Char? = null
        var i = start + 1
        while (i < input.length) {
            val c = input[i]
            if (quote != null) {
                if (c == quote) quote = null
            } else if (c == '"' || c == '\'') quote = c
            else if (c == '>') return i
            i++
        }
        return -1
    }
}

object ShieldFormatter {

    fun formatCss(css: String, indentSize: Int = 2): String = formatBraces(css, indentSize, semicolonBreak = true)

    fun formatJs(js: String, indentSize: Int = 2): String = formatBraces(js, indentSize, semicolonBreak = true)

    private fun formatBraces(input: String, indentSize: Int, semicolonBreak: Boolean): String {
        val out = StringBuilder()
        var depth = 0
        var i = 0
        var inString: Char? = null
        var inLineComment = false
        var inBlockComment = false
        fun newline() {
            out.append('\n')
            repeat((depth * indentSize).coerceAtLeast(0)) { out.append(' ') }
        }
        while (i < input.length) {
            val c = input[i]
            val next = if (i + 1 < input.length) input[i + 1] else '\u0000'
            when {
                inLineComment -> {
                    out.append(c)
                    if (c == '\n') { inLineComment = false; repeat((depth * indentSize).coerceAtLeast(0)) { out.append(' ') } }
                }
                inBlockComment -> {
                    out.append(c)
                    if (c == '*' && next == '/') { out.append('/'); i++; inBlockComment = false }
                }
                inString != null -> {
                    out.append(c)
                    if (c == '\\' && i + 1 < input.length) { out.append(input[i + 1]); i++ }
                    else if (c == inString) inString = null
                }
                c == '/' && next == '/' -> { inLineComment = true; out.append(c) }
                c == '/' && next == '*' -> { inBlockComment = true; out.append(c); out.append('*'); i++ }
                c == '"' || c == '\'' || c == '`' -> { inString = c; out.append(c) }
                c == '{' -> {
                    out.append(" {")
                    depth++
                    newline()
                }
                c == '}' -> {
                    depth = (depth - 1).coerceAtLeast(0)
                    if (out.isNotEmpty() && out.last() != '\n') newline()
                    out.append('}')
                    if (next != ';' && next != ',' && next != ')' && next != '}' && next != '\u0000') newline()
                }
                c == ';' && semicolonBreak -> { out.append(';'); newline() }
                c == '\n' || c == '\r' -> { if (out.isNotEmpty() && out.last() != ' ' && out.last() != '\n') out.append(' ') }
                else -> out.append(c)
            }
            i++
        }
        return out.toString()
            .lines()
            .joinToString("\n") { it.trimEnd() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}

object YamlFormatter {

    fun format(yaml: String): Result<String> = runCatching {
        val loaderOptions = LoaderOptions()
        val yamlParser = Yaml(SafeConstructor(loaderOptions))
        val data = yamlParser.load<Any?>(yaml)
        Yaml().dump(data).trimEnd()
    }
}
