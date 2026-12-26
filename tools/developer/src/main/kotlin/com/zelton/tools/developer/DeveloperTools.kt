package com.zelton.tools.developer

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.zelton.core.io.SafFileHelper
import com.zelton.core.rust.ZeltonNativeBridge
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
import com.zelton.tools.text.BoundedCharSequence
import com.zelton.tools.text.MarkdownConverterTool
import com.zelton.tools.text.RegexBudgetExceededException
import com.zelton.tools.text.TextDiffTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.Buffer
import org.xml.sax.ErrorHandler
import org.xml.sax.InputSource
import org.xml.sax.SAXParseException
import java.io.File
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
import java.util.regex.Pattern
import javax.inject.Inject
import javax.xml.XMLConstants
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
        specialUiKey = "dev_network_crypto_studio",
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
        specialUiKey = "dev_network_crypto_studio",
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
        specialUiKey = "dev_pro_studio",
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
        specialUiKey = "dev_network_crypto_studio",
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
        specialUiKey = "dev_network_crypto_studio",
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
        specialUiKey = "dev_pro_studio",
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
        specialUiKey = "dev_pro_studio",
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
        specialUiKey = "dev_network_crypto_studio",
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
        specialUiKey = "qr_generator_studio",
        sampleInput = "https://github.com/void4alt/zelton-android",
        options = listOf(
            ToolOption.SelectOption("eccLevel", "Error Correction", listOf("L (7%)", "M (15%)", "Q (25%)", "H (30%)"), "M (15%)"),
            ToolOption.SelectOption("fgColor", "Foreground", listOf("#000000", "#24170F", "#1E3A8A", "#7C2D12", "#065F46"), "#000000"),
            ToolOption.SelectOption("bgColor", "Background", listOf("#FFFFFF", "#FFF5DF", "#F8FAFC", "#FEF3C7"), "#FFFFFF"),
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
        specialUiKey = "dev_network_crypto_studio",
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

    val htmlPreview = ToolDefinition(
        id = "dev_html_preview",
        name = "HTML Preview Editor",
        shortDescription = "Write HTML & CSS and inspect live rendered output in a sandboxed WebView",
        category = ToolCategory.DEVELOPER,
        tags = listOf("html", "css", "preview", "editor", "web"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.FILE,
        popularRank = 10,
        addedOrder = 142,
        supportedExtensions = listOf("html", "htm"),
        specialUiKey = "html_preview",
        sampleInput = "<!doctype html><html><body style='font-family:sans-serif;padding:16px;background:#131720;color:#fff'><h2>Zelton HTML Preview</h2><p>Rendered locally in sandbox.</p></body></html>",
        actionLabel = "Export HTML"
    )

    val cssGradient = ToolDefinition(
        id = "dev_css_gradient",
        name = "CSS Gradient Generator",
        shortDescription = "Build linear, radial & conic CSS gradients with multi-stop colors",
        category = ToolCategory.DEVELOPER,
        tags = listOf("css", "gradient", "linear", "radial"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 24,
        addedOrder = 143,
        specialUiKey = "dev_network_crypto_studio",
        options = listOf(
            ToolOption.SelectOption("type", "Gradient Type", listOf("Linear", "Radial", "Conic"), "Linear"),
            ToolOption.SliderOption("angle", "Angle (deg)", 0f, 360f, 15f, 135f, "°"),
            ToolOption.TextOption("color1", "Start Color", "#F59E0B", "#F59E0B"),
            ToolOption.TextOption("color2", "End Color", "#EA580C", "#EA580C"),
            ToolOption.TextOption("color3", "Third Stop (optional)", "", "")
        ),
        actionLabel = "Generate CSS"
    )

    val cssShadow = ToolDefinition(
        id = "dev_css_shadow",
        name = "CSS Box Shadow Generator",
        shortDescription = "Generate layered box-shadow CSS rules with blur, spread, opacity & inset",
        category = ToolCategory.DEVELOPER,
        tags = listOf("css", "box-shadow", "shadow", "ui"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 26,
        addedOrder = 144,
        specialUiKey = "dev_network_crypto_studio",
        options = listOf(
            ToolOption.SliderOption("offsetX", "Offset X", -40f, 40f, 2f, 0f, " px"),
            ToolOption.SliderOption("offsetY", "Offset Y", -40f, 40f, 2f, 12f, " px"),
            ToolOption.SliderOption("blur", "Blur Radius", 0f, 80f, 2f, 28f, " px"),
            ToolOption.SliderOption("spread", "Spread", -20f, 30f, 1f, -4f, " px"),
            ToolOption.SliderOption("opacity", "Shadow Opacity", 0.05f, 1f, 0.05f, 0.25f),
            ToolOption.ToggleOption("inset", "Inset shadow", false)
        ),
        actionLabel = "Generate Shadow"
    )

    val cssFlexbox = ToolDefinition(
        id = "dev_css_flexbox",
        name = "CSS Flexbox Generator",
        shortDescription = "Configure display:flex direction, justify, align, wrap & gap CSS",
        category = ToolCategory.DEVELOPER,
        tags = listOf("css", "flexbox", "layout", "align"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 27,
        addedOrder = 145,
        specialUiKey = "dev_network_crypto_studio",
        options = listOf(
            ToolOption.SelectOption("direction", "flex-direction", listOf("row", "column", "row-reverse", "column-reverse"), "row"),
            ToolOption.SelectOption("justify", "justify-content", listOf("flex-start", "center", "flex-end", "space-between", "space-around", "space-evenly"), "space-between"),
            ToolOption.SelectOption("align", "align-items", listOf("stretch", "center", "flex-start", "flex-end", "baseline"), "center"),
            ToolOption.SelectOption("wrap", "flex-wrap", listOf("nowrap", "wrap", "wrap-reverse"), "wrap"),
            ToolOption.SliderOption("gap", "Gap (px)", 0f, 48f, 4f, 16f, " px")
        ),
        actionLabel = "Generate Flexbox CSS"
    )

    val cssGrid = ToolDefinition(
        id = "dev_css_grid",
        name = "CSS Grid Generator",
        shortDescription = "Generate CSS Grid templates with columns, rows, responsive auto-fit & gaps",
        category = ToolCategory.DEVELOPER,
        tags = listOf("css", "grid", "layout", "responsive"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 28,
        addedOrder = 146,
        specialUiKey = "dev_network_crypto_studio",
        options = listOf(
            ToolOption.SliderOption("columns", "Columns", 1f, 12f, 1f, 3f),
            ToolOption.SliderOption("rows", "Rows", 1f, 8f, 1f, 2f),
            ToolOption.SliderOption("gap", "Gap (px)", 0f, 48f, 4f, 16f, " px"),
            ToolOption.ToggleOption("responsive", "Responsive auto-fit minmax", false)
        ),
        actionLabel = "Generate Grid CSS"
    )

    val svgOptimizer = ToolDefinition(
        id = "dev_svg_optimizer",
        name = "SVG Optimizer",
        shortDescription = "Minify SVG markup & strip unsafe <script> / inline event XSS vectors",
        category = ToolCategory.DEVELOPER,
        tags = listOf("svg", "optimize", "minify", "sanitize"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 22,
        addedOrder = 147,
        specialUiKey = "dev_network_crypto_studio",
        supportedExtensions = listOf("svg"),
        sampleInput = "<svg viewBox=\"0 0 100 100\" xmlns=\"http://www.w3.org/2000/svg\">\n  <!-- comment -->\n  <circle cx=\"50\" cy=\"50\" r=\"40\" fill=\"#F59E0B\" />\n</svg>",
        options = listOf(
            ToolOption.ToggleOption("stripScripts", "Strip <script> & on* handlers", true)
        ),
        actionLabel = "Optimize SVG"
    )

    val svgToPng = ToolDefinition(
        id = "dev_svg_to_png",
        name = "SVG to PNG Converter",
        shortDescription = "Rasterize SVG paths & shapes cleanly onto a high-res PNG offline",
        category = ToolCategory.DEVELOPER,
        tags = listOf("svg", "png", "rasterize", "vector"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.IMAGE,
        popularRank = 21,
        addedOrder = 148,
        specialUiKey = "dev_network_crypto_studio",
        supportedExtensions = listOf("svg"),
        sampleInput = "<svg viewBox=\"0 0 120 120\" xmlns=\"http://www.w3.org/2000/svg\"><rect x=\"10\" y=\"10\" width=\"100\" height=\"100\" rx=\"20\" fill=\"#F59E0B\"/><circle cx=\"60\" cy=\"60\" r=\"28\" fill=\"#1E293B\"/></svg>",
        options = listOf(
            ToolOption.SliderOption("sizePx", "Output Size (px)", 128f, 1024f, 64f, 512f, " px"),
            ToolOption.SelectOption("background", "Background", listOf("Transparent", "White", "Dark"), "Transparent")
        ),
        actionLabel = "Convert SVG to PNG"
    )

    val jsPlayground = ToolDefinition(
        id = "dev_js_playground",
        name = "JavaScript Playground",
        shortDescription = "Run JavaScript snippets in an isolated sandboxed WebView with console capture",
        category = ToolCategory.DEVELOPER,
        tags = listOf("javascript", "js", "playground", "sandbox", "console"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 11,
        addedOrder = 149,
        specialUiKey = "js_playground",
        sampleInput = "const nums = [1, 2, 3, 4, 5];\nconsole.log('Sum:', nums.reduce((a, b) => a + b, 0));\nnums.map(n => n * n);",
        actionLabel = "Run JS"
    )

    val pythonPlayground = ToolDefinition(
        id = "dev_python_playground",
        name = "Python Playground",
        shortDescription = "Run Python 3 scripts offline (loops, functions, recursion, lists, dicts, math)",
        category = ToolCategory.DEVELOPER,
        tags = listOf("python", "playground", "interpreter", "offline"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 9,
        addedOrder = 150,
        sampleInput = "def fib(n):\n    if n <= 1:\n        return n\n    return fib(n - 1) + fib(n - 2)\n\nsquares = [x * x for x in range(1, 7)]\nprint('Squares:', squares)\nprint('fib(8) =', fib(8))",
        actionLabel = "Run Python Offline",
        usageGuide = "Pure-Kotlin offline Python 3 subset interpreter with a 50,000-step infinite-loop guard. Supports functions, recursion, list comprehensions, dicts, slicing, and math.*."
    )

    val sqlPlayground = ToolDefinition(
        id = "dev_sql_playground",
        name = "SQL Query Playground",
        shortDescription = "Execute real SQLite queries offline with preloaded students & orders tables",
        category = ToolCategory.DEVELOPER,
        tags = listOf("sql", "sqlite", "query", "database", "playground"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 12,
        addedOrder = 151,
        specialUiKey = "sql_playground",
        sampleInput = "SELECT s.name, s.major, s.gpa, COALESCE(SUM(o.amount), 0) AS spent\nFROM students s LEFT JOIN orders o ON s.id = o.student_id\nGROUP BY s.id\nORDER BY s.gpa DESC;",
        actionLabel = "Run SQL Query"
    )

    val cronGen = ToolDefinition(
        id = "dev_cron_gen",
        name = "Cron Expression Generator",
        shortDescription = "Validate 5-field UNIX cron expressions and preview next scheduled run times",
        category = ToolCategory.DEVELOPER,
        tags = listOf("cron", "schedule", "devops", "timer"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 25,
        addedOrder = 152,
        specialUiKey = "dev_network_crypto_studio",
        sampleInput = "*/15 * * * *",
        options = listOf(
            ToolOption.SelectOption("preset", "Preset (used if input blank)", listOf("Every 15 Minutes", "Every Minute", "Hourly at :00", "Daily at 09:00", "Weekdays at 08:30"), "Every 15 Minutes")
        ),
        actionLabel = "Evaluate Cron"
    )

    val ipInfo = ToolDefinition(
        id = "dev_ip_info",
        name = "IP Address Info",
        shortDescription = "Classify IPv4/IPv6 addresses (private, loopback, link-local), binary & PTR",
        category = ToolCategory.DEVELOPER,
        tags = listOf("ip", "ipv4", "ipv6", "network", "cidr"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 30,
        addedOrder = 153,
        specialUiKey = "dev_network_crypto_studio",
        sampleInput = "192.168.1.42",
        actionLabel = "Inspect IP"
    )

    val ipv4Subnet = ToolDefinition(
        id = "dev_ipv4_subnet",
        name = "IPv4 Subnet Calculator",
        shortDescription = "Calculate network, broadcast, netmask, wildcard and usable host range from CIDR",
        category = ToolCategory.DEVELOPER,
        tags = listOf("subnet", "cidr", "ipv4", "netmask", "network"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 29,
        addedOrder = 154,
        specialUiKey = "dev_network_crypto_studio",
        sampleInput = "10.0.14.55/22",
        actionLabel = "Calculate Subnet"
    )

    val portRef = ToolDefinition(
        id = "dev_port_ref",
        name = "Network Port Reference",
        shortDescription = "Search common TCP/UDP port numbers and protocols offline",
        category = ToolCategory.DEVELOPER,
        tags = listOf("port", "tcp", "udp", "network", "reference"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 35,
        addedOrder = 155,
        specialUiKey = "dev_network_crypto_studio",
        sampleInput = "5432",
        actionLabel = "Search Ports"
    )

    val markdownTable = ToolDefinition(
        id = "dev_markdown_table",
        name = "Markdown Table Generator",
        shortDescription = "Convert CSV, TSV or pipe rows into neatly padded Markdown tables",
        category = ToolCategory.DEVELOPER,
        tags = listOf("markdown", "table", "gfm", "format"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 32,
        addedOrder = 156,
        sampleInput = "Tool, Category, Offline\nPython VM, Developer, Yes\nGPS Studio, GPS, Yes\nXLSX Parser, Data, Yes",
        options = listOf(
            ToolOption.SelectOption("align", "Column Alignment", listOf("Left", "Center", "Right"), "Left")
        ),
        actionLabel = "Build Table"
    )

    val all = listOf(
        jsonFormat, jsonValidate, jsonMinify, xmlFormat, yamlFormat, sqlFormat,
        htmlFormat, cssFormat, jsFormat, base64Encode, base64Decode, urlEncode, urlDecode,
        jwtDecode, uuid, regex, hash, timestamp, colorConvert, markdownEditor, diff,
        httpBuilder, qrGen, password,
        htmlPreview, cssGradient, cssShadow, cssFlexbox, cssGrid, svgOptimizer, svgToPng,
        jsPlayground, pythonPlayground, sqlPlayground, cronGen, ipInfo, ipv4Subnet, portRef, markdownTable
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult =
        executeWithFactories(request)

    internal fun executeWithFactories(
        request: ToolExecutionRequest,
        documentBuilderFactoryProvider: () -> DocumentBuilderFactory = { DocumentBuilderFactory.newInstance() },
        transformerFactoryProvider: () -> TransformerFactory = { TransformerFactory.newInstance() }
    ): ToolExecutionResult {
        val raw = request.textInput.removePrefix("\uFEFF").trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("XML input is empty", 1, 1)
        if (raw.length > 5_000_000) {
            return ToolExecutionResult.Error("XML input exceeds maximum supported size (5 MB)", 1, 1)
        }
        return try {
            val factory = documentBuilderFactoryProvider()
            val disallowDoctypeSupported = runCatching {
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            }.isSuccess
            runCatching { factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
            runCatching { factory.setAttribute("http://javax.xml.XMLConstants/property/accessExternalDTD", "") }
            runCatching { factory.setAttribute("http://javax.xml.XMLConstants/property/accessExternalSchema", "") }
            factory.isExpandEntityReferences = false
            runCatching { factory.isXIncludeAware = false }

            if (!disallowDoctypeSupported && containsXmlDoctypeOrEntity(raw)) {
                return ToolExecutionResult.Error("DOCTYPE declarations are not allowed for security", 1, 1)
            }

            val builder = factory.newDocumentBuilder().apply {
                setEntityResolver { _, _ -> InputSource(StringReader("")) }
                setErrorHandler(object : ErrorHandler {
                    override fun warning(exception: SAXParseException) {}
                    override fun error(exception: SAXParseException) { throw exception }
                    override fun fatalError(exception: SAXParseException) { throw exception }
                })
            }
            val doc = builder.parse(InputSource(StringReader(raw)))
            val tfFactory = transformerFactoryProvider().apply {
                runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
                runCatching { setAttribute("http://javax.xml.XMLConstants/property/accessExternalDTD", "") }
                runCatching { setAttribute("http://javax.xml.XMLConstants/property/accessExternalStylesheet", "") }
            }
            val tf = tfFactory.newTransformer()
            val mode = request.optionString("mode", "Pretty")
            if (mode == "Pretty") {
                val indent = request.optionInt("indent", 2)
                tf.setOutputProperty(OutputKeys.INDENT, "yes")
                runCatching {
                    tf.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", indent.toString())
                }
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
            ToolExecutionResult.Error(
                message = e.message ?: "XML parse error",
                line = e.lineNumber.takeIf { it > 0 },
                column = e.columnNumber.takeIf { it > 0 }
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "Invalid XML")
        }
    }
}

internal fun containsXmlDoctypeOrEntity(xml: String): Boolean {
    var i = 0
    val n = xml.length
    while (i < n) {
        when {
            xml.startsWith("<!--", i) -> {
                val end = xml.indexOf("-->", i + 4)
                if (end == -1) return false
                i = end + 3
            }
            xml.startsWith("<![CDATA[", i) -> {
                val end = xml.indexOf("]]>", i + 9)
                if (end == -1) return false
                i = end + 3
            }
            xml.startsWith("<?", i) -> {
                val end = xml.indexOf("?>", i + 2)
                if (end == -1) return false
                i = end + 2
            }
            xml[i] == '<' && i + 1 < n && xml[i + 1] == '!' -> {
                val isDoctype = xml.regionMatches(i, "<!DOCTYPE", 0, 9, ignoreCase = true) &&
                    (i + 9 == n || !xml[i + 9].isLetterOrDigit())
                val isEntity = xml.regionMatches(i, "<!ENTITY", 0, 8, ignoreCase = true) &&
                    (i + 8 == n || !xml[i + 8].isLetterOrDigit())
                if (isDoctype || isEntity) return true
                i++
            }
            else -> i++
        }
    }
    return false
}

class YamlFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.yamlFormat
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val input = request.textInput.removePrefix("\uFEFF")
        if (input.isBlank()) return ToolExecutionResult.Error("YAML input is empty", 1, 1)
        if (input.length > 5_000_000) {
            return ToolExecutionResult.Error("YAML input exceeds maximum supported size (5 MB)", 1, 1)
        }
        val targetStep = request.optionInt("indent", 2).coerceIn(2, 4)
        val indentStack = ArrayDeque<Int>()
        val formatted = mutableListOf<String>()

        var activeQuote: Char? = null
        var quoteOpenLine = 1
        var quoteOpenCol = 1
        val bracketStack = ArrayDeque<Triple<Char, Int, Int>>()
        var blockScalarIndent: Int? = null
        var prevSpaces = 0
        var prevWasScalarValue = false

        val lines = input.lines()
        for (idx in lines.indices) {
            val lineNum = idx + 1
            val line = lines[idx]
            val trimmedEnd = line.trimEnd()

            if (activeQuote != null) {
                val err = scanYamlQuotesAndBrackets(
                    line = trimmedEnd,
                    startIndex = 0,
                    lineNum = lineNum,
                    initialQuote = activeQuote,
                    initialQuoteLine = quoteOpenLine,
                    initialQuoteCol = quoteOpenCol,
                    bracketStack = bracketStack
                )
                if (err.error != null) return err.error
                activeQuote = err.quote
                quoteOpenLine = err.quoteLine
                quoteOpenCol = err.quoteCol
                formatted.add(trimmedEnd)
                continue
            }

            if (trimmedEnd.isBlank() || trimmedEnd.trimStart().startsWith("#")) {
                formatted.add(trimmedEnd)
                continue
            }

            val leading = trimmedEnd.takeWhile { it == ' ' || it == '\t' }
            if (leading.contains('\t')) {
                return ToolExecutionResult.Error("YAML forbids tabs in indentation", lineNum, leading.indexOf('\t') + 1)
            }
            val spaces = leading.length
            val trimmed = trimmedEnd.substring(spaces)

            if (blockScalarIndent != null) {
                if (spaces > blockScalarIndent) {
                    formatted.add(" ".repeat((indentStack.size + 1) * targetStep) + trimmed)
                    continue
                } else {
                    blockScalarIndent = null
                }
            }

            if (bracketStack.isEmpty()) {
                var popped = false
                while (indentStack.isNotEmpty() && indentStack.last() > spaces) {
                    indentStack.removeLast()
                    popped = true
                }
                if (popped && spaces > 0 && indentStack.lastOrNull() != spaces) {
                    return ToolExecutionResult.Error(
                        "Inconsistent YAML indentation",
                        lineNum,
                        spaces + 1
                    )
                }
                val isMappingOrSeq = trimmed.startsWith("- ") || trimmed == "-" || findMappingColon(trimmed) >= 0
                if (spaces > prevSpaces && prevWasScalarValue && isMappingOrSeq) {
                    return ToolExecutionResult.Error(
                        "Unexpected indentation under scalar value",
                        lineNum,
                        spaces + 1
                    )
                }
                if (indentStack.isEmpty() || indentStack.last() < spaces) {
                    if (spaces > 0) indentStack.addLast(spaces)
                }
            }

            if (trimmed.startsWith(":")) {
                return ToolExecutionResult.Error("Missing key before ':'", lineNum, spaces + 1)
            }
            if (trimmed.startsWith("-\t")) {
                return ToolExecutionResult.Error("YAML forbids tabs after '-' list indicator", lineNum, spaces + 2)
            }

            if (bracketStack.isEmpty()) {
                val colonIdx = findMappingColon(trimmed)
                if (colonIdx >= 0) {
                    val valuePart = trimmed.substring(colonIdx + 1)
                    val extraColon = findMappingColon(valuePart.trimStart())
                    if (extraColon >= 0) {
                        val valueOffset = valuePart.length - valuePart.trimStart().length
                        return ToolExecutionResult.Error(
                            "Mapping values are not allowed in this context",
                            lineNum,
                            spaces + colonIdx + 1 + valueOffset + extraColon + 1
                        )
                    }
                }
            }

            val scan = scanYamlQuotesAndBrackets(
                line = trimmedEnd,
                startIndex = spaces,
                lineNum = lineNum,
                initialQuote = null,
                initialQuoteLine = 1,
                initialQuoteCol = 1,
                bracketStack = bracketStack
            )
            if (scan.error != null) return scan.error
            activeQuote = scan.quote
            quoteOpenLine = scan.quoteLine
            quoteOpenCol = scan.quoteCol

            val depth = indentStack.size
            val content = trimmed.replace(Regex("^([^:#]+):\\s{2,}"), "$1: ")
            formatted.add(" ".repeat(depth * targetStep) + content)

            if (bracketStack.isEmpty()) {
                val noComment = stripYamlComment(trimmed).trimEnd()
                val colonIdx = findMappingColon(noComment)
                if (colonIdx >= 0) {
                    val rhs = noComment.substring(colonIdx + 1).trim()
                    if (rhs == "|" || rhs == "|-" || rhs == "|+" || rhs == ">" || rhs == ">-" || rhs == ">+") {
                        blockScalarIndent = spaces
                        prevWasScalarValue = false
                    } else {
                        prevWasScalarValue = rhs.isNotEmpty()
                    }
                } else {
                    prevWasScalarValue = false
                }
                prevSpaces = spaces
            }
        }

        if (activeQuote != null) {
            return ToolExecutionResult.Error("Unclosed quote in YAML", quoteOpenLine, quoteOpenCol)
        }
        if (bracketStack.isNotEmpty()) {
            val (ch, bLine, bCol) = bracketStack.last()
            return ToolExecutionResult.Error("Unclosed '$ch' in YAML", bLine, bCol)
        }

        return ToolExecutionResult.TextOutput(
            text = formatted.joinToString("\n"),
            extension = "yaml",
            mimeType = "text/yaml"
        )
    }

    private data class YamlScanResult(
        val quote: Char?,
        val quoteLine: Int,
        val quoteCol: Int,
        val error: ToolExecutionResult.Error? = null
    )

    private fun scanYamlQuotesAndBrackets(
        line: String,
        startIndex: Int,
        lineNum: Int,
        initialQuote: Char?,
        initialQuoteLine: Int,
        initialQuoteCol: Int,
        bracketStack: ArrayDeque<Triple<Char, Int, Int>>
    ): YamlScanResult {
        var quote = initialQuote
        var qLine = initialQuoteLine
        var qCol = initialQuoteCol
        var i = startIndex
        while (i < line.length) {
            val c = line[i]
            if (quote == '"') {
                if (c == '\\') {
                    i += 2
                    continue
                }
                if (c == '"') quote = null
            } else if (quote == '\'') {
                if (c == '\'' && i + 1 < line.length && line[i + 1] == '\'') {
                    i += 2
                    continue
                }
                if (c == '\'') quote = null
            } else {
                if (c == '#' && (i == 0 || line[i - 1].isWhitespace())) break
                when (c) {
                    '"', '\'' -> {
                        quote = c
                        qLine = lineNum
                        qCol = i + 1
                    }
                    '[', '{' -> bracketStack.addLast(Triple(c, lineNum, i + 1))
                    ']', '}' -> {
                        val expected = if (c == ']') '[' else '{'
                        if (bracketStack.isEmpty() || bracketStack.last().first != expected) {
                            return YamlScanResult(quote, qLine, qCol, ToolExecutionResult.Error("Unexpected '$c' in YAML", lineNum, i + 1))
                        }
                        bracketStack.removeLast()
                    }
                }
            }
            i++
        }
        return YamlScanResult(quote, qLine, qCol)
    }

    private fun findMappingColon(text: String): Int {
        var quote: Char? = null
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (quote == '"') {
                if (c == '\\') { i += 2; continue }
                if (c == '"') quote = null
            } else if (quote == '\'') {
                if (c == '\'' && i + 1 < text.length && text[i + 1] == '\'') { i += 2; continue }
                if (c == '\'') quote = null
            } else {
                if (c == '#' && (i == 0 || text[i - 1].isWhitespace())) return -1
                if (c == '"' || c == '\'') quote = c
                else if (c == '[' || c == '{') return -1
                else if (c == ':' && (i + 1 == text.length || text[i + 1] == ' ' || text[i + 1] == '\t')) {
                    return i
                }
            }
            i++
        }
        return -1
    }

    private fun stripYamlComment(text: String): String {
        var quote: Char? = null
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (quote == '"') {
                if (c == '\\') { i += 2; continue }
                if (c == '"') quote = null
            } else if (quote == '\'') {
                if (c == '\'' && i + 1 < text.length && text[i + 1] == '\'') { i += 2; continue }
                if (c == '\'') quote = null
            } else {
                if (c == '#' && (i == 0 || text[i - 1].isWhitespace())) return text.substring(0, i)
                if (c == '"' || c == '\'') quote = c
            }
            i++
        }
        return text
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
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("SQL input is empty")
        if (raw.length > 2_000_000) {
            return ToolExecutionResult.Error("SQL input exceeds maximum supported size (2 MB)")
        }
        val uppercase = request.optionBoolean("uppercase", true)
        val normalized = normalizeSqlPreservingLiterals(raw, uppercase)
        var out = applyClauseLineBreaksOutsideLiterals(normalized)
        return ToolExecutionResult.TextOutput(text = out.trim(), extension = "sql")
    }

    private fun normalizeSqlPreservingLiterals(sql: String, uppercase: Boolean): String {
        val sb = StringBuilder()
        var i = 0
        var lastWasSpace = false
        while (i < sql.length) {
            val c = sql[i]
            if (c == '\'' || c == '"') {
                val start = i++
                while (i < sql.length) {
                    if (sql[i] == c) {
                        if (i + 1 < sql.length && sql[i + 1] == c) i += 2
                        else { i++; break }
                    } else i++
                }
                sb.append(sql, start, i)
                lastWasSpace = false
            } else if (c == '-' && i + 1 < sql.length && sql[i + 1] == '-') {
                val end = sql.indexOf('\n', i).let { if (it < 0) sql.length else it }
                sb.append(sql, i, end)
                i = end
                lastWasSpace = false
            } else if (c == '/' && i + 1 < sql.length && sql[i + 1] == '*') {
                val end = sql.indexOf("*/", i + 2).let { if (it < 0) sql.length else it + 2 }
                sb.append(sql, i, end)
                i = end
                lastWasSpace = false
            } else if (c.isWhitespace()) {
                if (!lastWasSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    lastWasSpace = true
                }
                i++
            } else if (c.isLetterOrDigit() || c == '_') {
                val start = i
                while (i < sql.length && (sql[i].isLetterOrDigit() || sql[i] == '_')) i++
                val word = sql.substring(start, i)
                val outWord = if (uppercase && word.lowercase(Locale.ROOT) in keywords) {
                    word.uppercase(Locale.ROOT)
                } else word
                sb.append(outWord)
                lastWasSpace = false
            } else {
                sb.append(c)
                i++
                lastWasSpace = false
            }
        }
        return sb.toString().trim()
    }

    private fun applyClauseLineBreaksOutsideLiterals(sql: String): String {
        val protected = mutableListOf<String>()
        val masked = StringBuilder()
        var i = 0
        while (i < sql.length) {
            val c = sql[i]
            if (c == '\'' || c == '"') {
                val start = i++
                while (i < sql.length) {
                    if (sql[i] == c) {
                        if (i + 1 < sql.length && sql[i + 1] == c) i += 2
                        else { i++; break }
                    } else i++
                }
                val tokenIdx = protected.size
                protected.add(sql.substring(start, i))
                masked.append("\u0000P").append(tokenIdx).append("\u0000")
            } else if (c == '-' && i + 1 < sql.length && sql[i + 1] == '-') {
                val end = sql.indexOf('\n', i).let { if (it < 0) sql.length else it }
                val tokenIdx = protected.size
                protected.add(sql.substring(i, end))
                masked.append("\u0000P").append(tokenIdx).append("\u0000")
                i = end
            } else if (c == '/' && i + 1 < sql.length && sql[i + 1] == '*') {
                val end = sql.indexOf("*/", i + 2).let { if (it < 0) sql.length else it + 2 }
                val tokenIdx = protected.size
                protected.add(sql.substring(i, end))
                masked.append("\u0000P").append(tokenIdx).append("\u0000")
                i = end
            } else {
                masked.append(c)
                i++
            }
        }
        var formatted = masked.toString()
        majorClauses.sortedByDescending { it.length }.forEach { clause ->
            formatted = formatted.replace(Regex("\\s+\\b${Regex.escape(clause)}\\b", RegexOption.IGNORE_CASE)) { m ->
                "\n${m.value.trim()}"
            }
        }
        formatted = formatted.replace(Regex("\\s+(AND|OR)\\s+", RegexOption.IGNORE_CASE)) { m ->
            "\n  ${m.groupValues[1].uppercase(Locale.ROOT)} "
        }
        return formatted.replace(Regex("\u0000P(\\d+)\u0000")) { m ->
            val idx = m.groupValues[1].toIntOrNull() ?: -1
            protected.getOrElse(idx) { m.value }
        }
    }
}

class HtmlFormatterTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.htmlFormat
    private val voidTags = setOf("br", "hr", "img", "input", "meta", "link", "source")

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("HTML input is empty")
        if (raw.length > 2_000_000) {
            return ToolExecutionResult.Error("HTML input exceeds maximum supported size (2 MB)")
        }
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
        if (raw.length > 2_000_000) {
            return ToolExecutionResult.Error("CSS input exceeds maximum supported size (2 MB)")
        }
        if (request.optionString("mode", "Beautify") == "Minify") {
            val min = minifyBraceCode(raw, stripLineComments = false, collapseTrailingSemicolon = true)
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
        if (raw.length > 2_000_000) {
            return ToolExecutionResult.Error("JavaScript input exceeds maximum supported size (2 MB)")
        }
        if (request.optionString("mode", "Beautify") == "Minify") {
            val min = minifyBraceCode(raw, stripLineComments = true, collapseTrailingSemicolon = false)
            return ToolExecutionResult.TextOutput(text = min, extension = "js")
        }
        return ToolExecutionResult.TextOutput(text = formatBraceLanguage(raw), extension = "js")
    }
}

private fun minifyBraceCode(raw: String, stripLineComments: Boolean, collapseTrailingSemicolon: Boolean): String {
    val sb = StringBuilder()
    var i = 0
    var pendingSpace = false
    val punct = if (collapseTrailingSemicolon) setOf('{', '}', ':', ';', ',') else setOf('{', '}', '(', ')', ';', ',', ':')
    while (i < raw.length) {
        val ch = raw[i]
        if (ch == '"' || ch == '\'' || ch == '`') {
            if (pendingSpace && sb.isNotEmpty() && sb.last() !in punct) sb.append(' ')
            pendingSpace = false
            val q = ch
            sb.append(ch)
            i++
            var escaped = false
            while (i < raw.length) {
                val sc = raw[i]
                sb.append(sc)
                i++
                if (escaped) escaped = false
                else if (sc == '\\') escaped = true
                else if (sc == q) break
            }
            continue
        }
        if (stripLineComments && ch == '/' && i + 1 < raw.length && raw[i + 1] == '/') {
            val nl = raw.indexOf('\n', i + 2)
            i = if (nl < 0) raw.length else nl + 1
            pendingSpace = true
            continue
        }
        if (ch == '/' && i + 1 < raw.length && raw[i + 1] == '*') {
            val end = raw.indexOf("*/", i + 2)
            i = if (end < 0) raw.length else end + 2
            pendingSpace = true
            continue
        }
        if (ch.isWhitespace()) {
            pendingSpace = true
            i++
            continue
        }
        if (ch in punct) {
            if (collapseTrailingSemicolon && ch == '}' && sb.isNotEmpty() && sb.last() == ';') {
                sb.setLength(sb.length - 1)
            }
            pendingSpace = false
            sb.append(ch)
        } else {
            if (pendingSpace && sb.isNotEmpty() && sb.last() !in punct) sb.append(' ')
            pendingSpace = false
            sb.append(ch)
        }
        i++
    }
    return sb.toString().trim()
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

    for (ch in raw.trim()) {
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
        when {
            ch == '{' -> {
                if (sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '\n') sb.append(' ')
                if (needIndent) appendIndent()
                sb.append("{\n")
                depth++
                needIndent = true
            }
            ch == '}' -> {
                depth = (depth - 1).coerceAtLeast(0)
                if (!needIndent && sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                appendIndent()
                sb.append("}\n")
                needIndent = true
            }
            ch == ';' -> {
                sb.append(";\n")
                needIndent = true
            }
            ch.isWhitespace() -> if (!needIndent && sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '\n') sb.append(' ')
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
        if (token.isEmpty()) {
            return ToolExecutionResult.Error("Enter a JWT token")
        }
        val parts = token.split('.')
        if (parts.size < 2 || parts.size > 3) {
            return ToolExecutionResult.Error("JWT must have 2 or 3 dot-separated segments")
        }
        if (parts[0].isEmpty()) {
            return ToolExecutionResult.Error("JWT header segment is empty")
        }
        if (parts[1].isEmpty()) {
            return ToolExecutionResult.Error("JWT payload segment is empty")
        }
        if (parts.size == 3 && parts[2].isNotEmpty()) {
            if (parts[2].any { it.isWhitespace() }) {
                return ToolExecutionResult.Error("JWT signature contains whitespace")
            }
            if (parts[2].contains('=')) {
                try {
                    validateAndNormalizeBase64Url("signature", parts[2])
                } catch (e: IllegalArgumentException) {
                    return ToolExecutionResult.Error("Failed to decode JWT: ${e.message}")
                }
            }
        }
        return try {
            val headerJson = decodeBase64UrlUtf8("header", parts[0])
            val payloadJson = decodeBase64UrlUtf8("payload", parts[1])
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

    private fun validateAndNormalizeBase64Url(segmentName: String, segment: String): String {
        if (segment.any { it.isWhitespace() }) {
            throw IllegalArgumentException("Whitespace is not allowed in JWT $segmentName")
        }
        val eqIdx = segment.indexOf('=')
        if (eqIdx >= 0) {
            if (segment.substring(eqIdx).any { it != '=' }) {
                throw IllegalArgumentException("Invalid Base64URL padding in JWT $segmentName")
            }
            val eqCount = segment.length - eqIdx
            if (eqCount > 2 || segment.length % 4 != 0) {
                throw IllegalArgumentException("Invalid Base64URL padding in JWT $segmentName")
            }
            val expectedPad = (4 - eqIdx % 4) % 4
            if (eqIdx % 4 == 1 || eqCount != expectedPad) {
                throw IllegalArgumentException("Invalid Base64URL padding in JWT $segmentName")
            }
            return segment
        }
        if (segment.length % 4 == 1) {
            throw IllegalArgumentException("Invalid Base64URL length in JWT $segmentName")
        }
        return segment + "=".repeat((4 - segment.length % 4) % 4)
    }

    private fun decodeBase64UrlUtf8(segmentName: String, segment: String): String {
        val padded = validateAndNormalizeBase64Url(segmentName, segment)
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
        if (request.textInput.length > 2_000_000) {
            return ToolExecutionResult.Error("Input exceeds maximum supported size (2M characters)")
        }
        var flags = 0
        if (request.optionBoolean("ignoreCase", false)) flags = flags or Pattern.CASE_INSENSITIVE
        if (request.optionBoolean("multiline", true)) flags = flags or Pattern.MULTILINE
        return try {
            val compiled = Pattern.compile(pat, flags)
            val matcher = compiled.matcher(BoundedCharSequence(request.textInput))
            val maxFormatted = 1000
            val formattedMatches = mutableListOf<String>()
            var totalMatches = 0
            while (matcher.find()) {
                totalMatches++
                if (formattedMatches.size < maxFormatted) {
                    val groups = (1..matcher.groupCount()).mapNotNull { g ->
                        matcher.group(g)?.let { "  Group $g: \"$it\"" }
                    }
                    val start = matcher.start()
                    val endInclusive = if (matcher.end() > start) matcher.end() - 1 else start - 1
                    formattedMatches.add(
                        buildString {
                            append("Match #$totalMatches [$start..$endInclusive]: \"${matcher.group()}\"")
                            if (groups.isNotEmpty()) {
                                append('\n')
                                append(groups.joinToString("\n"))
                            }
                        }
                    )
                }
            }
            val out = if (totalMatches == 0) {
                "No matches found."
            } else {
                buildString {
                    append(formattedMatches.joinToString("\n\n"))
                    if (totalMatches > maxFormatted) {
                        append("\n\n… (${totalMatches - maxFormatted} more matches omitted)")
                    }
                }
            }
            ToolExecutionResult.TextOutput(
                text = out,
                stats = listOf(StatItem("Matches", totalMatches.toString()))
            )
        } catch (e: RegexBudgetExceededException) {
            ToolExecutionResult.Error(e.message ?: "Regex evaluation aborted")
        } catch (e: StackOverflowError) {
            ToolExecutionResult.Error("Regex pattern caused stack overflow on this input")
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
        if (ZeltonNativeBridge.isLoaded) {
            val nativeOut = ZeltonNativeBridge.computeDigests(bytes, algo)
            if (nativeOut != null && !nativeOut.startsWith("Unsupported")) {
                val formatted = if (algo == "All") {
                    if (upper) nativeOut.uppercase(Locale.ROOT) else nativeOut
                } else {
                    val hex = if (upper) nativeOut.uppercase(Locale.ROOT) else nativeOut
                    "$algo: $hex"
                }
                return ToolExecutionResult.TextOutput(
                    text = formatted,
                    stats = listOf(StatItem("Input", "${bytes.size} B"), StatItem("Mode", algo))
                )
            }
        }
        val algos = if (algo == "All") listOf("MD5", "SHA-1", "SHA-256", "SHA-512") else listOf(algo)
        return try {
            val out = algos.joinToString("\n") { a ->
                val digest = MessageDigest.getInstance(a).digest(bytes).joinToString("") { "%02x".format(it) }
                val hex = if (upper) digest.uppercase(Locale.ROOT) else digest
                "$a: $hex"
            }
            ToolExecutionResult.TextOutput(
                text = out,
                stats = listOf(StatItem("Input", "${bytes.size} B"), StatItem("Mode", algo))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Unsupported hash algorithm: $algo")
        }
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
            runCatching {
                if (kotlin.math.abs(num) >= 1_000_000_000_000L) Instant.ofEpochMilli(num)
                else Instant.ofEpochSecond(num)
            }.getOrElse {
                return ToolExecutionResult.Error("Timestamp out of supported range")
            }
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
        val millisText = runCatching { instant.toEpochMilli().toString() }
            .getOrElse { "Out of 64-bit range" }
        val out = buildString {
            appendLine("Unix (seconds): ${instant.epochSecond}")
            appendLine("Unix (millis): $millisText")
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
            val r = rgbMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 255) ?: return null
            val g = rgbMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 255) ?: return null
            val b = rgbMatch.groupValues[3].toIntOrNull()?.coerceIn(0, 255) ?: return null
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
        val compareTo = request.optionString("compareTo", "")
        if (ZeltonNativeBridge.isLoaded) {
            val nativeDiff = ZeltonNativeBridge.lineDiff(request.textInput, compareTo)
            if (nativeDiff != null) {
                val diffLines = nativeDiff.lines()
                return ToolExecutionResult.TextOutput(
                    text = nativeDiff,
                    extension = "diff",
                    stats = listOf(
                        StatItem("Added", "+${diffLines.count { it.startsWith("+ ") }}"),
                        StatItem("Removed", "-${diffLines.count { it.startsWith("- ") }}")
                    )
                )
            }
        }
        val a = request.textInput.lines()
        val b = compareTo.lines()
        if (a.size.toLong() * b.size.toLong() > 250_000L) {
            return ToolExecutionResult.Error("Input too large for full LCS matrix diff (max ~500x500 lines).")
        }
        val diff = TextDiffTool.computeLineDiff(a, b)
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
        val parsedUrl = url.toHttpUrlOrNull()
        if (parsedUrl == null || (parsedUrl.scheme != "http" && parsedUrl.scheme != "https")) {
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
            val reqBuilder = Request.Builder().url(parsedUrl)
            headerLines.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
            val reqBody = if (method in listOf("POST", "PUT", "PATCH")) {
                bodyText.toRequestBody("application/json".toMediaTypeOrNull())
            } else null
            reqBuilder.method(method, reqBody)
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body
                var truncated = false
                val rawBytes = if (body == null) {
                    ByteArray(0)
                } else {
                    val source = body.source()
                    val buffer = Buffer()
                    val limit = MAX_RESPONSE_BYTES.toLong()
                    var totalRead = 0L
                    while (totalRead <= limit) {
                        currentCoroutineContext().ensureActive()
                        val chunk = (limit + 1L - totalRead).coerceAtMost(8192L)
                        val read = source.read(buffer, chunk)
                        if (read == -1L) break
                        totalRead += read
                    }
                    truncated = totalRead > limit
                    buffer.readByteArray(minOf(totalRead, limit))
                }
                val charset = body?.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
                val respBody = String(rawBytes, charset)
                val out = buildString {
                    appendLine("HTTP ${resp.code} ${resp.message}")
                    appendLine()
                    appendLine("=== CURL ===")
                    appendLine(curl)
                    appendLine()
                    appendLine("=== RESPONSE BODY ===")
                    append(respBody)
                    if (truncated) {
                        append("\n\n[Response body truncated at 2 MB limit]")
                    }
                }
                val stats = buildList {
                    add(StatItem("Status", resp.code.toString()))
                    add(StatItem("Bytes", rawBytes.size.toString()))
                    if (truncated) add(StatItem("Truncated", "2 MB limit"))
                }
                ToolExecutionResult.TextOutput(
                    text = out,
                    stats = stats
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ToolExecutionResult.Error("Request failed: ${e.message}")
        }
    }

    companion object {
        const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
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
        val eccLabel = request.optionString("eccLevel", "M (15%)")
        val eccLevel = when {
            eccLabel.startsWith("L", ignoreCase = true) -> ErrorCorrectionLevel.L
            eccLabel.startsWith("Q", ignoreCase = true) -> ErrorCorrectionLevel.Q
            eccLabel.startsWith("H", ignoreCase = true) -> ErrorCorrectionLevel.H
            else -> ErrorCorrectionLevel.M
        }
        val fgColor = parseHexColor(request.optionString("fgColor", "#000000"), Color.BLACK)
        val bgColor = parseHexColor(request.optionString("bgColor", "#FFFFFF"), Color.WHITE)
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.ERROR_CORRECTION to eccLevel
        )
        val matrix = try {
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        } catch (e: Exception) {
            return ToolExecutionResult.Error("Could not encode QR code: ${e.message ?: "content too large"}")
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        var outFile: File? = null
        return try {
            val pixels = IntArray(size * size)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    pixels[y * size + x] = if (matrix.get(x, y)) fgColor else bgColor
                }
            }
            bmp.setPixels(pixels, 0, size, 0, 0, size, size)
            outFile = safFileHelper.createOutputFile("zelton_qr_${size}.png")
            outFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "image/png", outFile.length())),
                stats = listOf(
                    StatItem("Resolution", "${size}×${size}"),
                    StatItem("ECC", eccLevel.name),
                    StatItem("Size", SafFileHelper.formatBytes(outFile.length()))
                ),
                message = "QR code generated"
            )
        } catch (e: Exception) {
            outFile?.delete()
            ToolExecutionResult.Error("Failed to generate QR code: ${e.message}")
        } finally {
            bmp.recycle()
        }
    }

    private fun parseHexColor(raw: String, fallback: Int): Int {
        val clean = raw.trim()
        if (clean.isEmpty()) return fallback
        val normalized = if (clean.startsWith("#")) clean else "#$clean"
        return runCatching { Color.parseColor(normalized) }.getOrDefault(fallback)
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
