package com.zelton.tools.developer

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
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
import com.zelton.tools.text.MarkdownConverterTool
import com.zelton.tools.text.TextDiffTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xml.sax.InputSource
import org.xml.sax.SAXParseException
import java.io.StringReader
import java.io.StringWriter
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object DevDescriptors {
    val jsonFormat = ToolDefinition(
        id = "dev_json_format",
        name = "JSON Formatter",
        shortDescription = "Validate, format, sort keys or minify JSON with exact error line/column",
        category = ToolCategory.DEVELOPER,
        tags = listOf("json", "format", "beautify", "validate", "minify"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 3,
        supportedExtensions = listOf("json"),
        sampleInput = "{\"app\":\"Zelton\",\"offline\":true,\"features\":[\"image\",\"pdf\",\"dev\"],\"version\":1}",
        options = listOf(
            ToolOption.SelectOption("indent", "Indentation", listOf("2 spaces", "4 spaces", "Tab", "Minify"), "2 spaces"),
            ToolOption.ToggleOption("sortKeys", "Sort keys alphabetically", false)
        ),
        actionLabel = "Format JSON"
    )

    val jsonValidate = ToolDefinition(
        id = "dev_json_validate",
        name = "JSON Validator",
        shortDescription = "Strict RFC 8259 JSON syntax validator with exact line & column location",
        category = ToolCategory.DEVELOPER,
        tags = listOf("json", "validate", "lint", "syntax"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 14,
        supportedExtensions = listOf("json"),
        sampleInput = "{\"valid\": true, \"count\": 42}",
        actionLabel = "Validate JSON"
    )

    val jsonMinify = ToolDefinition(
        id = "dev_json_minify",
        name = "JSON Minifier",
        shortDescription = "Strip whitespace from JSON and measure byte savings",
        category = ToolCategory.DEVELOPER,
        tags = listOf("json", "minify", "compact"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 20,
        supportedExtensions = listOf("json"),
        sampleInput = "{\n  \"name\": \"Zelton\",\n  \"local\": true\n}",
        actionLabel = "Minify JSON"
    )

    val xmlFormat = ToolDefinition(
        id = "dev_xml_format",
        name = "XML Formatter",
        shortDescription = "Validate and pretty-print or minify XML documents",
        category = ToolCategory.DEVELOPER,
        tags = listOf("xml", "format", "pretty"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 29,
        supportedExtensions = listOf("xml"),
        sampleInput = "<zelton><module name=\"core\"><offline>true</offline></module></zelton>",
        options = listOf(
            ToolOption.SelectOption("mode", "Mode", listOf("Pretty", "Minify"), "Pretty"),
            ToolOption.SliderOption("indent", "Indent Spaces", 2f, 8f, 2f, 2f)
        ),
        actionLabel = "Format XML"
    )

    val yamlFormat = ToolDefinition(
        id = "dev_yaml_format",
        name = "YAML Formatter",
        shortDescription = "Normalize YAML indentation and validate block structure",
        category = ToolCategory.DEVELOPER,
        tags = listOf("yaml", "yml", "format"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 33,
        supportedExtensions = listOf("yaml", "yml"),
        sampleInput = "app:\n    name: Zelton\n    offline:   true\n    tags:\n      - local\n      - android",
        options = listOf(
            ToolOption.SliderOption("indent", "Indent Spaces", 2f, 4f, 2f, 2f)
        ),
        actionLabel = "Format YAML"
    )

    val sqlFormat = ToolDefinition(
        id = "dev_sql_format",
        name = "SQL Formatter",
        shortDescription = "Format SQL queries with uppercase keywords and structured clauses",
        category = ToolCategory.DEVELOPER,
        tags = listOf("sql", "query", "format"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 31,
        supportedExtensions = listOf("sql"),
        sampleInput = "select id, name, category from tools where offline = 1 order by popular_rank asc limit 10;",
        options = listOf(
            ToolOption.ToggleOption("uppercase", "Uppercase keywords", true)
        ),
        actionLabel = "Format SQL"
    )

    val htmlFormat = ToolDefinition(
        id = "dev_html_format",
        name = "HTML Formatter",
        shortDescription = "Indent or minify HTML markup cleanly",
        category = ToolCategory.DEVELOPER,
        tags = listOf("html", "format", "minify"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 34,
        supportedExtensions = listOf("html", "htm"),
        sampleInput = "<div class=\"card\"><h1>Zelton</h1><p>Local tools</p></div>",
        options = listOf(
            ToolOption.SelectOption("mode", "Mode", listOf("Beautify", "Minify"), "Beautify")
        ),
        actionLabel = "Format HTML"
    )

    val cssFormat = ToolDefinition(
        id = "dev_css_format",
        name = "CSS Formatter",
        shortDescription = "Beautify or minify CSS stylesheets",
        category = ToolCategory.DEVELOPER,
        tags = listOf("css", "style", "format", "minify"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 36,
        supportedExtensions = listOf("css"),
        sampleInput = ".card{background:#131720;color:#fff;border-radius:16px;padding:16px}",
        options = listOf(
            ToolOption.SelectOption("mode", "Mode", listOf("Beautify", "Minify"), "Beautify")
        ),
        actionLabel = "Format CSS"
    )

    val jsFormat = ToolDefinition(
        id = "dev_js_format",
        name = "JavaScript Formatter",
        shortDescription = "Beautify or compact JavaScript snippets",
        category = ToolCategory.DEVELOPER,
        tags = listOf("javascript", "js", "format", "minify"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 38,
        supportedExtensions = listOf("js"),
        sampleInput = "function greet(name){const msg=`Hello ${'$'}{name}`;return msg;}",
        options = listOf(
            ToolOption.SelectOption("mode", "Mode", listOf("Beautify", "Minify"), "Beautify")
        ),
        actionLabel = "Format JS"
    )

    val base64Encode = ToolDefinition(
        id = "dev_base64_encode",
        name = "Base64 Encoder",
        shortDescription = "Encode UTF-8 text into standard or URL-safe Base64",
        category = ToolCategory.DEVELOPER,
        tags = listOf("base64", "encode"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 16,
        sampleInput = "Zelton local-first Android tools",
        options = listOf(
            ToolOption.ToggleOption("urlSafe", "URL-safe Base64", false),
            ToolOption.ToggleOption("noPadding", "Omit '=' padding", false)
        ),
        actionLabel = "Encode Base64"
    )

    val base64Decode = ToolDefinition(
        id = "dev_base64_decode",
        name = "Base64 Decoder",
        shortDescription = "Decode standard or URL-safe Base64 strings back to UTF-8 text",
        category = ToolCategory.DEVELOPER,
        tags = listOf("base64", "decode"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 17,
        sampleInput = "WmVsdG9uIGxvY2FsLWZpcnN0IEFuZHJvaWQgdG9vbHM=",
        actionLabel = "Decode Base64"
    )

    val urlEncode = ToolDefinition(
        id = "dev_url_encode",
        name = "URL Encoder",
        shortDescription = "Percent-encode query parameters and URLs safely",
        category = ToolCategory.DEVELOPER,
        tags = listOf("url", "percent", "encode"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 21,
        sampleInput = "https://zelton.app/search?q=hello world&tag=android+pdf",
        actionLabel = "Encode URL"
    )

    val urlDecode = ToolDefinition(
        id = "dev_url_decode",
        name = "URL Decoder",
        shortDescription = "Decode percent-encoded URLs and query strings",
        category = ToolCategory.DEVELOPER,
        tags = listOf("url", "decode"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 22,
        sampleInput = "hello%20world%26android%3Dtrue",
        actionLabel = "Decode URL"
    )

    val jwtDecode = ToolDefinition(
        id = "dev_jwt_decode",
        name = "JWT Decoder",
        shortDescription = "Inspect JWT header, payload claims and expiration timestamps locally",
        category = ToolCategory.DEVELOPER,
        tags = listOf("jwt", "token", "decode", "auth"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 12,
        sampleInput = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IlplbHRvbiIsImlhdCI6MTUxNjIzOTAyMn0.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c",
        actionLabel = "Decode JWT"
    )

    val uuid = ToolDefinition(
        id = "dev_uuid",
        name = "UUID v4/v7 Generator",
        shortDescription = "Generate RFC 4122 v4 or time-ordered RFC 9562 v7 UUIDs",
        category = ToolCategory.DEVELOPER,
        tags = listOf("uuid", "guid", "v4", "v7", "id"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 15,
        options = listOf(
            ToolOption.SelectOption("version", "Version", listOf("v4 (Random)", "v7 (Time-ordered)"), "v4 (Random)"),
            ToolOption.SliderOption("count", "Quantity", 1f, 50f, 1f, 5f),
            ToolOption.ToggleOption("uppercase", "Uppercase", false),
            ToolOption.ToggleOption("noHyphens", "Strip hyphens", false)
        ),
        actionLabel = "Generate UUIDs"
    )

    val regex = ToolDefinition(
        id = "dev_regex",
        name = "Regex Tester",
        shortDescription = "Test regular expressions against sample text and inspect capture groups",
        category = ToolCategory.DEVELOPER,
        tags = listOf("regex", "pattern", "match"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 13,
        sampleInput = "Order #1024 shipped on 2026-12-05\nOrder #2048 shipped on 2026-12-06",
        options = listOf(
            ToolOption.TextOption("pattern", "Regex Pattern", "e.g. Order #(\\d+)", "Order #(\\d+)"),
            ToolOption.ToggleOption("ignoreCase", "Ignore case (i)", false),
            ToolOption.ToggleOption("multiline", "Multiline (m)", true)
        ),
        actionLabel = "Test Regex"
    )

    val hash = ToolDefinition(
        id = "dev_hash",
        name = "Hash Generator",
        shortDescription = "Compute MD5, SHA-1, SHA-256 and SHA-512 cryptographic digests",
        category = ToolCategory.DEVELOPER,
        tags = listOf("hash", "sha256", "md5", "digest"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 11,
        sampleInput = "zelton-local-hash",
        options = listOf(
            ToolOption.SelectOption("algo", "Algorithm", listOf("All", "SHA-256", "SHA-512", "MD5", "SHA-1"), "All"),
            ToolOption.ToggleOption("uppercase", "Uppercase hex", false)
        ),
        actionLabel = "Compute Hash"
    )

    val timestamp = ToolDefinition(
        id = "dev_timestamp",
        name = "Timestamp / Unix Converter",
        shortDescription = "Convert Unix epoch seconds/millis to ISO-8601 UTC & local dates or vice versa",
        category = ToolCategory.DEVELOPER,
        tags = listOf("unix", "epoch", "timestamp", "iso8601", "date"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 19,
        sampleInput = "1764920000",
        actionLabel = "Convert Timestamp"
    )

    val colorConvert = ToolDefinition(
        id = "dev_color_convert",
        name = "Color Converter",
        shortDescription = "Convert HEX, RGB and HSL values and check WCAG contrast ratios",
        category = ToolCategory.DEVELOPER,
        tags = listOf("color", "hex", "rgb", "hsl", "contrast"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 23,
        sampleInput = "#7C5CFF",
        actionLabel = "Convert Color"
    )

    val markdownEditor = ToolDefinition(
        id = "dev_markdown_editor",
        name = "Markdown Editor",
        shortDescription = "Author Markdown with live HTML rendering and document statistics",
        category = ToolCategory.DEVELOPER,
        tags = listOf("markdown", "editor", "html", "preview"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 24,
        supportedExtensions = listOf("md", "markdown"),
        sampleInput = "# Zelton Docs\n\nWrite **clean** docs offline.",
        actionLabel = "Render Markdown"
    )

    val diff = ToolDefinition(
        id = "dev_diff",
        name = "Diff Checker",
        shortDescription = "Compare two code or config blocks line by line",
        category = ToolCategory.DEVELOPER,
        tags = listOf("diff", "compare", "code"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 26,
        sampleInput = "val minSdk = 24\nval targetSdk = 34",
        options = listOf(
            ToolOption.TextOption("compareTo", "Target Text", "Paste modified version", "val minSdk = 26\nval targetSdk = 35", multiline = true)
        ),
        actionLabel = "Run Diff"
    )

    val httpBuilder = ToolDefinition(
        id = "dev_http_builder",
        name = "HTTP Request Builder",
        shortDescription = "Construct cURL commands offline or send live HTTP requests when online",
        category = ToolCategory.DEVELOPER,
        tags = listOf("http", "api", "curl", "rest"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = false,
        requiresNetwork = true,
        popularRank = 29,
        sampleInput = "{\"hello\":\"zelton\"}",
        options = listOf(
            ToolOption.SelectOption("method", "HTTP Method", listOf("GET", "POST", "PUT", "PATCH", "DELETE"), "GET"),
            ToolOption.TextOption("url", "URL", "https://httpbin.org/get", "https://httpbin.org/get"),
            ToolOption.TextOption("headers", "Headers (Key: Value per line)", "Accept: application/json", "Accept: application/json", multiline = true),
            ToolOption.ToggleOption("sendLive", "Send live request (uses network)", false)
        ),
        actionLabel = "Build / Send Request"
    )

    val qrGen = ToolDefinition(
        id = "dev_qr_gen",
        name = "QR Generator",
        shortDescription = "Generate crisp high-contrast QR code PNGs completely offline",
        category = ToolCategory.DEVELOPER,
        tags = listOf("qr", "barcode", "png"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.IMAGE,
        supportsLivePreview = false,
        popularRank = 7,
        sampleInput = "https://github.com/void4alt/zelton-android",
        options = listOf(
            ToolOption.SliderOption("sizePx", "Size (px)", 256f, 1024f, 64f, 512f, " px")
        ),
        actionLabel = "Generate QR Code"
    )

    val password = ToolDefinition(
        id = "dev_password",
        name = "Password Generator",
        shortDescription = "Generate cryptographically secure passwords via SecureRandom",
        category = ToolCategory.DEVELOPER,
        tags = listOf("password", "security", "random", "entropy"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 8,
        options = listOf(
            ToolOption.SliderOption("length", "Length", 8f, 64f, 1f, 20f, " chars"),
            ToolOption.SliderOption("count", "Count", 1f, 15f, 1f, 5f),
            ToolOption.ToggleOption("upper", "Uppercase (A-Z)", true),
            ToolOption.ToggleOption("lower", "Lowercase (a-z)", true),
            ToolOption.ToggleOption("digits", "Digits (0-9)", true),
            ToolOption.ToggleOption("symbols", "Symbols (!@#$...)", true)
        ),
        actionLabel = "Generate Passwords"
    )

    val all = listOf(
        jsonFormat, jsonValidate, jsonMinify, xmlFormat, yamlFormat, sqlFormat,
        htmlFormat, cssFormat, jsFormat, base64Encode, base64Decode, urlEncode, urlDecode,
        jwtDecode, uuid, regex, hash, timestamp, colorConvert, markdownEditor, diff,
        httpBuilder, qrGen, password
    )
}

class JsonFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.jsonFormat
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        return when (val parsed = JsonEngine.parse(request.textInput)) {
            is JsonParseOutcome.Invalid -> ToolExecutionResult.Error(parsed.message, parsed.line, parsed.column)
            is JsonParseOutcome.Valid -> {
                val indentMode = request.optionString("indent", "2 spaces")
                val sortKeys = request.optionBoolean("sortKeys", false)
                val formatted = when (indentMode) {
                    "Minify" -> JsonEngine.minify(parsed.element, sortKeys)
                    "4 spaces" -> JsonEngine.format(parsed.element, "    ", sortKeys)
                    "Tab" -> JsonEngine.format(parsed.element, "\t", sortKeys)
                    else -> JsonEngine.format(parsed.element, "  ", sortKeys)
                }
                ToolExecutionResult.TextOutput(
                    text = formatted,
                    extension = "json",
                    mimeType = "application/json",
                    stats = listOf(
                        StatItem("Bytes", formatted.toByteArray().size.toString()),
                        StatItem("Depth", parsed.stats.depth.toString()),
                        StatItem("Keys", parsed.stats.keys.toString())
                    )
                )
            }
        }
    }
}

class JsonValidatorTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.jsonValidate
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        return when (val parsed = JsonEngine.parse(request.textInput)) {
            is JsonParseOutcome.Invalid -> ToolExecutionResult.Error(parsed.message, parsed.line, parsed.column)
            is JsonParseOutcome.Valid -> ToolExecutionResult.TextOutput(
                text = "Valid JSON\nObjects: ${parsed.stats.objects}\nArrays: ${parsed.stats.arrays}\nKeys: ${parsed.stats.keys}\nPrimitives: ${parsed.stats.values}\nMax Depth: ${parsed.stats.depth}",
                stats = listOf(
                    StatItem("Status", "Valid"),
                    StatItem("Depth", parsed.stats.depth.toString()),
                    StatItem("Keys", parsed.stats.keys.toString())
                )
            )
        }
    }
}

class JsonMinifierTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.jsonMinify
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        return when (val parsed = JsonEngine.parse(request.textInput)) {
            is JsonParseOutcome.Invalid -> ToolExecutionResult.Error(parsed.message, parsed.line, parsed.column)
            is JsonParseOutcome.Valid -> {
                val min = JsonEngine.minify(parsed.element)
                val before = request.textInput.toByteArray().size
                val after = min.toByteArray().size
                ToolExecutionResult.TextOutput(
                    text = min,
                    extension = "json",
                    mimeType = "application/json",
                    stats = listOf(StatItem("Before", "$before B"), StatItem("After", "$after B"))
                )
            }
        }
    }
}

class XmlFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.xmlFormat
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("XML input is empty", 1, 1)
        return try {
            val factory = DocumentBuilderFactory.newInstance().apply {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(InputSource(StringReader(raw)))
            val tf = TransformerFactory.newInstance().newTransformer()
            val mode = request.optionString("mode", "Pretty")
            if (mode == "Pretty") {
                val indent = request.optionInt("indent", 2)
                tf.setOutputProperty(OutputKeys.INDENT, "yes")
                tf.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", indent.toString())
            } else {
                tf.setOutputProperty(OutputKeys.INDENT, "no")
            }
            val writer = StringWriter()
            tf.transform(DOMSource(doc), StreamResult(writer))
            val out = if (mode == "Minify") {
                writer.toString().replace(Regex(">\\s+<"), "><").trim()
            } else writer.toString().trim()
            ToolExecutionResult.TextOutput(text = out, extension = "xml", mimeType = "application/xml")
        } catch (e: SAXParseException) {
            ToolExecutionResult.Error(e.message ?: "XML parse error", e.lineNumber, e.columnNumber)
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "Invalid XML")
        }
    }
}

class YamlFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.yamlFormat
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val input = request.textInput
        if (input.isBlank()) return ToolExecutionResult.Error("YAML input is empty", 1, 1)
        val targetStep = request.optionInt("indent", 2).coerceIn(2, 4)
        val indentStack = ArrayDeque<Int>()
        val formatted = mutableListOf<String>()
        input.lines().forEachIndexed { idx, line ->
            val trimmedEnd = line.trimEnd()
            if (trimmedEnd.isBlank() || trimmedEnd.trimStart().startsWith("#")) {
                formatted.add(trimmedEnd)
                return@forEachIndexed
            }
            if (trimmedEnd.contains('\t')) {
                return ToolExecutionResult.Error("YAML forbids tabs in indentation", idx + 1, trimmedEnd.indexOf('\t') + 1)
            }
            val spaces = trimmedEnd.takeWhile { it == ' ' }.length
            while (indentStack.isNotEmpty() && indentStack.last() > spaces) {
                indentStack.removeLast()
            }
            if (indentStack.isEmpty() || indentStack.last() < spaces) {
                if (spaces > 0) indentStack.addLast(spaces)
            }
            val depth = indentStack.size
            val content = trimmedEnd.trimStart()
                .replace(Regex("^([^:#]+):\\s{2,}"), "$1: ")
            formatted.add(" ".repeat(depth * targetStep) + content)
        }
        return ToolExecutionResult.TextOutput(
            text = formatted.joinToString("\n"),
            extension = "yaml",
            mimeType = "text/yaml"
        )
    }
}

class SqlFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.sqlFormat
    private val majorClauses = listOf(
        "SELECT", "FROM", "WHERE", "GROUP BY", "HAVING", "ORDER BY",
        "LEFT JOIN", "RIGHT JOIN", "INNER JOIN", "JOIN", "ON", "LIMIT",
        "OFFSET", "INSERT INTO", "VALUES", "UPDATE", "SET", "DELETE FROM", "UNION"
    )
    private val keywords = setOf(
        "select", "from", "where", "and", "or", "not", "in", "is", "null", "as",
        "join", "inner", "left", "right", "on", "group", "by", "having", "order",
        "asc", "desc", "limit", "offset", "insert", "into", "values", "update",
        "set", "delete", "create", "table", "drop", "alter", "distinct", "union"
    )

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        var sql = request.textInput.trim().replace(Regex("\\s+"), " ")
        if (sql.isEmpty()) return ToolExecutionResult.Error("SQL input is empty")
        if (request.optionBoolean("uppercase", true)) {
            keywords.forEach { kw ->
                sql = sql.replace(Regex("\\b$kw\\b", RegexOption.IGNORE_CASE), kw.uppercase(Locale.ROOT))
            }
        }
        majorClauses.sortedByDescending { it.length }.forEach { clause ->
            sql = sql.replace(Regex("\\s+\\b${Regex.escape(clause)}\\b", RegexOption.IGNORE_CASE)) { m ->
                "\n${m.value.trim()}"
            }
        }
        sql = sql.replace(Regex("\\s+(AND|OR)\\s+", RegexOption.IGNORE_CASE)) { m ->
            "\n  ${m.groupValues[1].uppercase(Locale.ROOT)} "
        }
        return ToolExecutionResult.TextOutput(text = sql.trim(), extension = "sql")
    }
}

class HtmlFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.htmlFormat
    private val voidTags = setOf("br", "hr", "img", "input", "meta", "link", "source")

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("HTML input is empty")
        if (request.optionString("mode", "Beautify") == "Minify") {
            val min = raw.replace(Regex(">\\s+<"), "><").replace(Regex("\\s+"), " ").trim()
            return ToolExecutionResult.TextOutput(text = min, extension = "html", mimeType = "text/html")
        }
        val tokens = Regex("<[^>]+>|[^<]+").findAll(raw).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()
        val sb = StringBuilder()
        var depth = 0
        for (tok in tokens) {
            if (tok.startsWith("</")) {
                depth = (depth - 1).coerceAtLeast(0)
                sb.append("  ".repeat(depth)).appendLine(tok)
            } else if (tok.startsWith("<")) {
                val tag = tok.removePrefix("<").substringBefore(" ").substringBefore(">").trimEnd('/').lowercase(Locale.ROOT)
                sb.append("  ".repeat(depth)).appendLine(tok)
                if (!tok.endsWith("/>") && !tok.startsWith("<!") && tag !in voidTags) {
                    depth++
                }
            } else {
                sb.append("  ".repeat(depth)).appendLine(tok)
            }
        }
        return ToolExecutionResult.TextOutput(text = sb.toString().trim(), extension = "html", mimeType = "text/html")
    }
}

class CssFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.cssFormat
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("CSS input is empty")
        if (request.optionString("mode", "Beautify") == "Minify") {
            val min = raw.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                .replace(Regex("\\s+"), " ")
                .replace(Regex("\\s*([{}:;,])\\s*"), "$1")
                .replace(";}", "}")
                .trim()
            return ToolExecutionResult.TextOutput(text = min, extension = "css", mimeType = "text/css")
        }
        val out = formatBraceLanguage(raw)
        return ToolExecutionResult.TextOutput(text = out, extension = "css", mimeType = "text/css")
    }
}

class JsFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.jsFormat
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("JavaScript input is empty")
        if (request.optionString("mode", "Beautify") == "Minify") {
            val min = raw.replace(Regex("//.*"), "")
                .replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
                .replace(Regex("\\s+"), " ")
                .replace(Regex("\\s*([{}();,:])\\s*"), "$1")
                .trim()
            return ToolExecutionResult.TextOutput(text = min, extension = "js")
        }
        return ToolExecutionResult.TextOutput(text = formatBraceLanguage(raw), extension = "js")
    }
}

private fun formatBraceLanguage(raw: String): String {
    val sb = StringBuilder()
    var depth = 0
    var inQuote: Char? = null
    var escaped = false
    var needIndent = false

    fun appendIndent() {
        sb.append("  ".repeat(depth))
        needIndent = false
    }

    for (ch in raw.replace(Regex("\\s+"), " ").trim()) {
        if (inQuote != null) {
            sb.append(ch)
            if (escaped) escaped = false
            else if (ch == '\\') escaped = true
            else if (ch == inQuote) inQuote = null
            continue
        }
        if (ch == '"' || ch == '\'' || ch == '`') {
            if (needIndent) appendIndent()
            inQuote = ch
            sb.append(ch)
            continue
        }
        when (ch) {
            '{' -> {
                if (sb.isNotEmpty() && sb.last() != ' ') sb.append(' ')
                sb.append("{\n")
                depth++
                needIndent = true
            }
            '}' -> {
                depth = (depth - 1).coerceAtLeast(0)
                if (!needIndent && sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                appendIndent()
                sb.append("}\n")
                needIndent = true
            }
            ';' -> {
                sb.append(";\n")
                needIndent = true
            }
            ' ' -> if (!needIndent && sb.isNotEmpty() && sb.last() != ' ') sb.append(' ')
            else -> {
                if (needIndent) appendIndent()
                sb.append(ch)
            }
        }
    }
    return sb.toString().trim()
}

class Base64EncodeTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.base64Encode
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val urlSafe = request.optionBoolean("urlSafe", false)
        val noPadding = request.optionBoolean("noPadding", false)
        var encoder = if (urlSafe) Base64.getUrlEncoder() else Base64.getEncoder()
        if (noPadding) encoder = encoder.withoutPadding()
        val encoded = encoder.encodeToString(request.textInput.toByteArray(Charsets.UTF_8))
        return ToolExecutionResult.TextOutput(
            text = encoded,
            stats = listOf(StatItem("Input B", request.textInput.toByteArray().size.toString()), StatItem("Base64 B", encoded.length.toString()))
        )
    }
}

class Base64DecodeTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.base64Decode
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val clean = request.textInput.trim().replace("\\s".toRegex(), "")
        if (clean.isEmpty()) return ToolExecutionResult.Error("Enter a Base64 string")
        return try {
            val bytes = if (clean.contains('-') || clean.contains('_')) {
                Base64.getUrlDecoder().decode(clean)
            } else {
                Base64.getDecoder().decode(clean)
            }
            ToolExecutionResult.TextOutput(text = bytes.toString(Charsets.UTF_8))
        } catch (e: IllegalArgumentException) {
            ToolExecutionResult.Error("Invalid Base64 input: ${e.message}")
        }
    }
}

class UrlEncodeTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.urlEncode
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val out = URLEncoder.encode(request.textInput, Charsets.UTF_8.name())
        return ToolExecutionResult.TextOutput(text = out)
    }
}

class UrlDecodeTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.urlDecode
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        return try {
            ToolExecutionResult.TextOutput(text = URLDecoder.decode(request.textInput, Charsets.UTF_8.name()))
        } catch (e: Exception) {
            ToolExecutionResult.Error("Invalid URL-encoded input: ${e.message}")
        }
    }
}

class JwtDecoderTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.jwtDecode
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val token = request.textInput.trim()
        val parts = token.split('.')
        if (parts.size < 2 || parts.size > 3) {
            return ToolExecutionResult.Error("JWT must have 2 or 3 dot-separated segments")
        }
        return try {
            val headerJson = decodeBase64UrlUtf8(parts[0])
            val payloadJson = decodeBase64UrlUtf8(parts[1])
            val headerFmt = (JsonEngine.parse(headerJson) as? JsonParseOutcome.Valid)?.let {
                JsonEngine.format(it.element)
            } ?: headerJson
            val payloadFmt = (JsonEngine.parse(payloadJson) as? JsonParseOutcome.Valid)?.let {
                JsonEngine.format(it.element)
            } ?: payloadJson
            val out = buildString {
                appendLine("=== HEADER ===")
                appendLine(headerFmt)
                appendLine()
                appendLine("=== PAYLOAD ===")
                appendLine(payloadFmt)
                if (parts.size == 3) {
                    appendLine()
                    appendLine("=== SIGNATURE (Base64URL) ===")
                    append(parts[2])
                }
            }
            ToolExecutionResult.TextOutput(text = out, extension = "txt")
        } catch (e: Exception) {
            ToolExecutionResult.Error("Failed to decode JWT: ${e.message}")
        }
    }

    private fun decodeBase64UrlUtf8(segment: String): String {
        val padded = segment + "=".repeat((4 - segment.length % 4) % 4)
        return Base64.getUrlDecoder().decode(padded).toString(Charsets.UTF_8)
    }
}

class UuidGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.uuid
    private val rng = SecureRandom()

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val ver = request.optionString("version", "v4 (Random)")
        val count = request.optionInt("count", 5).coerceIn(1, 100)
        val upper = request.optionBoolean("uppercase", false)
        val noHyphens = request.optionBoolean("noHyphens", false)
        val list = (1..count).map {
            var id = if (ver.startsWith("v7")) generateUuidV7() else UUID.randomUUID().toString()
            if (noHyphens) id = id.replace("-", "")
            if (upper) id = id.uppercase(Locale.ROOT)
            id
        }
        return ToolExecutionResult.TextOutput(
            text = list.joinToString("\n"),
            stats = listOf(StatItem("Version", if (ver.startsWith("v7")) "UUIDv7" else "UUIDv4"), StatItem("Count", count.toString()))
        )
    }

    private fun generateUuidV7(): String {
        val bytes = ByteArray(16)
        rng.nextBytes(bytes)
        val ts = System.currentTimeMillis()
        bytes[0] = ((ts ushr 40) and 0xFF).toByte()
        bytes[1] = ((ts ushr 32) and 0xFF).toByte()
        bytes[2] = ((ts ushr 24) and 0xFF).toByte()
        bytes[3] = ((ts ushr 16) and 0xFF).toByte()
        bytes[4] = ((ts ushr 8) and 0xFF).toByte()
        bytes[5] = (ts and 0xFF).toByte()
        bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x70).toByte() // version 7
        bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte() // variant 10
        val bb = ByteBuffer.wrap(bytes)
        return UUID(bb.long, bb.long).toString()
    }
}

class RegexTesterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.regex
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val pat = request.optionString("pattern", "")
        if (pat.isEmpty()) return ToolExecutionResult.Error("Enter a regex pattern in Options")
        val opts = buildSet {
            if (request.optionBoolean("ignoreCase", false)) add(RegexOption.IGNORE_CASE)
            if (request.optionBoolean("multiline", true)) add(RegexOption.MULTILINE)
        }
        return try {
            val regex = Regex(pat, opts)
            val matches = regex.findAll(request.textInput).toList()
            val out = if (matches.isEmpty()) {
                "No matches found."
            } else {
                matches.mapIndexed { idx, m ->
                    val groups = (1 until m.groups.size).mapNotNull { g ->
                        m.groups[g]?.let { "  Group $g: \"${it.value}\"" }
                    }
                    buildString {
                        append("Match #${idx + 1} [${m.range.first}..${m.range.last}]: \"${m.value}\"")
                        if (groups.isNotEmpty()) {
                            append('\n')
                            append(groups.joinToString("\n"))
                        }
                    }
                }.joinToString("\n\n")
            }
            ToolExecutionResult.TextOutput(
                text = out,
                stats = listOf(StatItem("Matches", matches.size.toString()))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Invalid regex: ${e.message}")
        }
    }
}

class HashGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.hash
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val algo = request.optionString("algo", "All")
        val upper = request.optionBoolean("uppercase", false)
        val bytes = request.textInput.toByteArray(Charsets.UTF_8)
        val algos = if (algo == "All") listOf("MD5", "SHA-1", "SHA-256", "SHA-512") else listOf(algo)
        val out = algos.joinToString("\n") { a ->
            val digest = MessageDigest.getInstance(a).digest(bytes).joinToString("") { "%02x".format(it) }
            val hex = if (upper) digest.uppercase(Locale.ROOT) else digest
            "$a: $hex"
        }
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("Input", "${bytes.size} B"), StatItem("Mode", algo))
        )
    }
}

class TimestampConverterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.timestamp
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) {
            val now = Instant.now()
            return formatInstantReport(now)
        }
        val num = raw.toLongOrNull()
        val instant = if (num != null) {
            if (kotlin.math.abs(num) >= 1_000_000_000_000L) Instant.ofEpochMilli(num)
            else Instant.ofEpochSecond(num)
        } else {
            runCatching { Instant.parse(raw) }.getOrElse {
                return ToolExecutionResult.Error("Enter Unix epoch seconds/millis or ISO-8601 UTC (e.g. 2026-12-05T10:00:00Z)")
            }
        }
        return formatInstantReport(instant)
    }

    private fun formatInstantReport(instant: Instant): ToolExecutionResult {
        val utc = DateTimeFormatter.ISO_INSTANT.format(instant)
        val local = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
            .withZone(ZoneId.systemDefault()).format(instant)
        val out = buildString {
            appendLine("Unix (seconds): ${instant.epochSecond}")
            appendLine("Unix (millis): ${instant.toEpochMilli()}")
            appendLine("ISO-8601 (UTC): $utc")
            append("Local: $local")
        }
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("Seconds", instant.epochSecond.toString()))
        )
    }
}

class ColorConverterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.colorConvert
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        val rgb = parseColor(raw) ?: return ToolExecutionResult.Error("Use HEX (#7C5CFF) or rgb(124, 92, 255)")
        val (r, g, b) = rgb
        val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
        val (h, s, l) = rgbToHsl(r, g, b)
        val lum = relativeLuminance(r, g, b)
        val contrastWhite = (1.0 + 0.05) / (lum + 0.05)
        val contrastBlack = (lum + 0.05) / (0.0 + 0.05)
        val out = buildString {
            appendLine("HEX: $hex")
            appendLine("RGB: rgb($r, $g, $b)")
            appendLine("HSL: hsl(${h.roundToInt()}, ${s.roundToInt()}%, ${l.roundToInt()}%)")
            appendLine("Contrast vs White: ${String.format(Locale.US, "%.2f", contrastWhite)}:1")
            append("Contrast vs Black: ${String.format(Locale.US, "%.2f", contrastBlack)}:1")
        }
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("HEX", hex), StatItem("vs White", "${String.format(Locale.US, "%.1f", contrastWhite)}:1"))
        )
    }

    private fun parseColor(input: String): Triple<Int, Int, Int>? {
        val hexClean = input.removePrefix("#")
        if (hexClean.matches(Regex("[0-9A-Fa-f]{6}"))) {
            val r = hexClean.substring(0, 2).toInt(16)
            val g = hexClean.substring(2, 4).toInt(16)
            val b = hexClean.substring(4, 6).toInt(16)
            return Triple(r, g, b)
        }
        val rgbMatch = Regex("rgb\\((\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\)", RegexOption.IGNORE_CASE).matchEntire(input)
        if (rgbMatch != null) {
            val r = rgbMatch.groupValues[1].toInt().coerceIn(0, 255)
            val g = rgbMatch.groupValues[2].toInt().coerceIn(0, 255)
            val b = rgbMatch.groupValues[3].toInt().coerceIn(0, 255)
            return Triple(r, g, b)
        }
        return null
    }

    private fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
        val rf = r / 255.0
        val gf = g / 255.0
        val bf = b / 255.0
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val l = (maxC + minC) / 2.0
        if (maxC == minC) return Triple(0.0, 0.0, l * 100.0)
        val d = maxC - minC
        val s = if (l > 0.5) d / (2.0 - maxC - minC) else d / (maxC + minC)
        val h = when (maxC) {
            rf -> ((gf - bf) / d + (if (gf < bf) 6 else 0)) * 60.0
            gf -> ((bf - rf) / d + 2) * 60.0
            else -> ((rf - gf) / d + 4) * 60.0
        }
        return Triple(h, s * 100.0, l * 100.0)
    }

    private fun relativeLuminance(r: Int, g: Int, b: Int): Double {
        fun lin(c: Int): Double {
            val v = c / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }
}

class MarkdownEditorTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.markdownEditor
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val html = MarkdownConverterTool.markdownToHtml(request.textInput)
        val words = Regex("\\b\\w+\\b").findAll(request.textInput).count()
        return ToolExecutionResult.TextOutput(
            text = html,
            extension = "html",
            mimeType = "text/html",
            stats = listOf(StatItem("Words", words.toString()), StatItem("HTML B", html.toByteArray().size.toString()))
        )
    }
}

class DevDiffTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.diff
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val diff = TextDiffTool.computeLineDiff(
            request.textInput.lines(),
            request.optionString("compareTo", "").lines()
        )
        return ToolExecutionResult.TextOutput(
            text = diff.joinToString("\n"),
            extension = "diff",
            stats = listOf(
                StatItem("Added", "+${diff.count { it.startsWith("+ ") }}"),
                StatItem("Removed", "-${diff.count { it.startsWith("- ") }}")
            )
        )
    }
}

class HttpRequestBuilderTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.httpBuilder
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val method = request.optionString("method", "GET")
        val url = request.optionString("url", "").trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return ToolExecutionResult.Error("Enter a valid http:// or https:// URL in Options")
        }
        val headerLines = request.optionString("headers", "")
            .lines()
            .mapNotNull { line ->
                val idx = line.indexOf(':')
                if (idx > 0) line.substring(0, idx).trim() to line.substring(idx + 1).trim() else null
            }
        val bodyText = request.textInput
        val curl = buildString {
            append("curl -X $method \"$url\"")
            headerLines.forEach { (k, v) -> append(" \\\n  -H \"$k: $v\"") }
            if (method != "GET" && bodyText.isNotBlank()) {
                append(" \\\n  -d '${bodyText.replace("'", "'\\''")}'")
            }
        }
        val sendLive = request.optionBoolean("sendLive", false)
        if (!sendLive) {
            return ToolExecutionResult.TextOutput(
                text = curl,
                extension = "sh",
                stats = listOf(StatItem("Mode", "Offline cURL"), StatItem("Method", method))
            )
        }
        return try {
            onProgress(0.3f, "Sending $method request…")
            val reqBuilder = Request.Builder().url(url)
            headerLines.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
            val reqBody = if (method in listOf("POST", "PUT", "PATCH")) {
                bodyText.toRequestBody("application/json".toMediaTypeOrNull())
            } else null
            reqBuilder.method(method, reqBody)
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val respBody = resp.body?.string().orEmpty()
                val out = buildString {
                    appendLine("HTTP ${resp.code} ${resp.message}")
                    appendLine()
                    appendLine("=== CURL ===")
                    appendLine(curl)
                    appendLine()
                    appendLine("=== RESPONSE BODY ===")
                    append(respBody)
                }
                ToolExecutionResult.TextOutput(
                    text = out,
                    stats = listOf(StatItem("Status", resp.code.toString()), StatItem("Bytes", respBody.toByteArray().size.toString()))
                )
            }
        } catch (e: Exception) {
            ToolExecutionResult.Error("Request failed: ${e.message}")
        }
    }
}

class QrGeneratorTool @Inject constructor(
    private val safFileHelper: SafFileHelper
) : ZeltonTool {
    override val definition = DevDescriptors.qrGen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val content = request.textInput.trim()
        if (content.isEmpty()) return ToolExecutionResult.Error("Enter text or a URL to encode")
        val size = request.optionInt("sizePx", 512).coerceIn(128, 2048)
        val hints = mapOf(EncodeHintType.MARGIN to 2)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        val outFile = safFileHelper.createOutputFile("zelton_qr_${size}.png")
        outFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "image/png", outFile.length())),
            stats = listOf(StatItem("Resolution", "${size}×${size}"), StatItem("Size", SafFileHelper.formatBytes(outFile.length()))),
            message = "QR code generated"
        )
    }
}

class PasswordGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.password
    private val rng = SecureRandom()

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val len = request.optionInt("length", 20).coerceIn(4, 128)
        val count = request.optionInt("count", 5).coerceIn(1, 30)
        val pool = buildString {
            if (request.optionBoolean("upper", true)) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (request.optionBoolean("lower", true)) append("abcdefghijklmnopqrstuvwxyz")
            if (request.optionBoolean("digits", true)) append("0123456789")
            if (request.optionBoolean("symbols", true)) append("!@#\$%^&*()-_=+[]{};:,.?")
        }
        if (pool.isEmpty()) return ToolExecutionResult.Error("Enable at least one character set")
        val passwords = (1..count).map {
            buildString(len) {
                repeat(len) { append(pool[rng.nextInt(pool.length)]) }
            }
        }
        val entropyBits = (len * kotlin.math.log2(pool.length.toDouble())).roundToInt()
        return ToolExecutionResult.TextOutput(
            text = passwords.joinToString("\n"),
            stats = listOf(StatItem("Length", len.toString()), StatItem("Entropy", "$entropyBits bits"))
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DevToolsBindModule {
    @Binds @IntoMap @StringKey("dev_json_format") abstract fun b1(t: JsonFormatterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_json_validate") abstract fun b2(t: JsonValidatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_json_minify") abstract fun b3(t: JsonMinifierTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_xml_format") abstract fun b4(t: XmlFormatterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_yaml_format") abstract fun b5(t: YamlFormatterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_sql_format") abstract fun b6(t: SqlFormatterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_html_format") abstract fun b7(t: HtmlFormatterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_css_format") abstract fun b8(t: CssFormatterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_js_format") abstract fun b9(t: JsFormatterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_base64_encode") abstract fun b10(t: Base64EncodeTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_base64_decode") abstract fun b11(t: Base64DecodeTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_url_encode") abstract fun b12(t: UrlEncodeTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_url_decode") abstract fun b13(t: UrlDecodeTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_jwt_decode") abstract fun b14(t: JwtDecoderTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_uuid") abstract fun b15(t: UuidGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_regex") abstract fun b16(t: RegexTesterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_hash") abstract fun b17(t: HashGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_timestamp") abstract fun b18(t: TimestampConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_color_convert") abstract fun b19(t: ColorConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_markdown_editor") abstract fun b20(t: MarkdownEditorTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_diff") abstract fun b21(t: DevDiffTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_http_builder") abstract fun b22(t: HttpRequestBuilderTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_qr_gen") abstract fun b23(t: QrGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_password") abstract fun b24(t: PasswordGeneratorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object DevDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = DevDescriptors.jsonFormat
    @Provides @IntoSet fun d2(): ToolDefinition = DevDescriptors.jsonValidate
    @Provides @IntoSet fun d3(): ToolDefinition = DevDescriptors.jsonMinify
    @Provides @IntoSet fun d4(): ToolDefinition = DevDescriptors.xmlFormat
    @Provides @IntoSet fun d5(): ToolDefinition = DevDescriptors.yamlFormat
    @Provides @IntoSet fun d6(): ToolDefinition = DevDescriptors.sqlFormat
    @Provides @IntoSet fun d7(): ToolDefinition = DevDescriptors.htmlFormat
    @Provides @IntoSet fun d8(): ToolDefinition = DevDescriptors.cssFormat
    @Provides @IntoSet fun d9(): ToolDefinition = DevDescriptors.jsFormat
    @Provides @IntoSet fun d10(): ToolDefinition = DevDescriptors.base64Encode
    @Provides @IntoSet fun d11(): ToolDefinition = DevDescriptors.base64Decode
    @Provides @IntoSet fun d12(): ToolDefinition = DevDescriptors.urlEncode
    @Provides @IntoSet fun d13(): ToolDefinition = DevDescriptors.urlDecode
    @Provides @IntoSet fun d14(): ToolDefinition = DevDescriptors.jwtDecode
    @Provides @IntoSet fun d15(): ToolDefinition = DevDescriptors.uuid
    @Provides @IntoSet fun d16(): ToolDefinition = DevDescriptors.regex
    @Provides @IntoSet fun d17(): ToolDefinition = DevDescriptors.hash
    @Provides @IntoSet fun d18(): ToolDefinition = DevDescriptors.timestamp
    @Provides @IntoSet fun d19(): ToolDefinition = DevDescriptors.colorConvert
    @Provides @IntoSet fun d20(): ToolDefinition = DevDescriptors.markdownEditor
    @Provides @IntoSet fun d21(): ToolDefinition = DevDescriptors.diff
    @Provides @IntoSet fun d22(): ToolDefinition = DevDescriptors.httpBuilder
    @Provides @IntoSet fun d23(): ToolDefinition = DevDescriptors.qrGen
    @Provides @IntoSet fun d24(): ToolDefinition = DevDescriptors.password
}
