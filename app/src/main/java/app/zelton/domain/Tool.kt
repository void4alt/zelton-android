package app.zelton.domain

enum class ToolCategory(val displayName: String, val blurb: String) {
    IMAGE("Images", "Compress, convert, edit and inspect images"),
    PDF("PDF", "Merge, split, organize and convert PDFs"),
    DEVELOPER("Developer", "Formatters, encoders, generators and references"),
    TEXT("Text", "Count, clean, transform and compare text"),
    DATA("Data", "CSV and JSON conversion, viewing and validation"),
    AUDIO("Audio", "Trim, convert and inspect audio"),
    VIDEO("Video", "Trim, compress, convert and extract"),
    UTILITY("Utilities", "Converters and everyday calculators")
}

data class ToolSpec(
    val id: String,
    val title: String,
    val description: String,
    val category: ToolCategory,
    val keywords: List<String> = emptyList(),
    val offline: Boolean = true
)

object ToolRegistry {

    private val image = listOf(
        ToolSpec("image-compress", "Image Compressor", "Shrink images with a quality slider and live size comparison.", ToolCategory.IMAGE, listOf("compress", "optimize", "jpeg", "webp", "size")),
        ToolSpec("image-convert", "Image Converter", "Convert between PNG, JPEG and WebP.", ToolCategory.IMAGE, listOf("convert", "format", "png", "jpeg", "webp")),
        ToolSpec("image-resize", "Image Resizer", "Resize by pixels or percentage with aspect locking.", ToolCategory.IMAGE, listOf("resize", "scale", "dimensions")),
        ToolSpec("image-crop", "Image Cropper", "Crop to any region with an interactive selector.", ToolCategory.IMAGE, listOf("crop", "cut", "trim")),
        ToolSpec("image-rotate", "Image Rotator", "Rotate images in 90 degree steps or by any angle.", ToolCategory.IMAGE, listOf("rotate", "angle", "straighten")),
        ToolSpec("image-flip", "Image Flipper", "Mirror images horizontally or vertically.", ToolCategory.IMAGE, listOf("flip", "mirror")),
        ToolSpec("image-filters", "Image Filters", "Apply film-style looks and color grades.", ToolCategory.IMAGE, listOf("filter", "vintage", "warm", "cool", "contrast")),
        ToolSpec("image-grayscale", "Grayscale Converter", "Convert an image to black and white.", ToolCategory.IMAGE, listOf("grayscale", "mono", "black", "white")),
        ToolSpec("image-sepia", "Sepia Filter", "Give images a warm antique sepia tone.", ToolCategory.IMAGE, listOf("sepia", "vintage", "tone")),
        ToolSpec("image-watermark", "Image Watermark", "Stamp text across an image with position and opacity control.", ToolCategory.IMAGE, listOf("watermark", "stamp", "text")),
        ToolSpec("image-metadata", "Image Metadata", "Inspect EXIF, camera, GPS and dimension data.", ToolCategory.IMAGE, listOf("exif", "metadata", "info")),
        ToolSpec("image-color-extractor", "Color Extractor", "Pull the dominant colors out of an image.", ToolCategory.IMAGE, listOf("color", "palette", "dominant", "extract")),
        ToolSpec("image-palette", "Palette Generator", "Turn an image into a CSS-ready color palette.", ToolCategory.IMAGE, listOf("palette", "css", "color")),
        ToolSpec("image-pixelate", "Image Pixelator", "Pixelate an image with adjustable block size.", ToolCategory.IMAGE, listOf("pixelate", "mosaic", "redact")),
        ToolSpec("image-blur", "Image Blur", "Blur an image with a stack blur filter.", ToolCategory.IMAGE, listOf("blur", "soften", "redact")),
        ToolSpec("image-sharpen", "Image Sharpen", "Sharpen details with a convolution kernel.", ToolCategory.IMAGE, listOf("sharpen", "detail", "kernel")),
        ToolSpec("image-meme", "Meme Generator", "Add top and bottom captions to any image.", ToolCategory.IMAGE, listOf("meme", "caption", "text")),
        ToolSpec("image-stitch", "Screenshot Stitcher", "Join multiple images vertically or side by side.", ToolCategory.IMAGE, listOf("stitch", "join", "combine", "screenshot")),
        ToolSpec("image-contact-sheet", "Contact Sheet", "Lay out many images in a captioned grid.", ToolCategory.IMAGE, listOf("contact", "sheet", "grid", "thumbnails")),
        ToolSpec("image-to-pdf", "Image to PDF", "Wrap an image into a clean single-page PDF.", ToolCategory.IMAGE, listOf("pdf", "convert", "export")),
        ToolSpec("image-bg-remove", "Background Remover", "Remove solid backgrounds by flood-filling from the corners.", ToolCategory.IMAGE, listOf("background", "remove", "transparent", "solid"))
    )

    private val pdf = listOf(
        ToolSpec("pdf-merge", "Merge PDF", "Combine multiple PDFs in any order.", ToolCategory.PDF, listOf("merge", "combine", "join")),
        ToolSpec("pdf-split", "Split PDF", "Split a PDF by page ranges into separate files.", ToolCategory.PDF, listOf("split", "extract", "pages", "range")),
        ToolSpec("pdf-rotate", "Rotate PDF", "Rotate pages by 90, 180 or 270 degrees.", ToolCategory.PDF, listOf("rotate", "orientation")),
        ToolSpec("pdf-compress", "Compress PDF", "Rebuild a PDF with rasterized pages at lower resolution.", ToolCategory.PDF, listOf("compress", "shrink", "optimize")),
        ToolSpec("pdf-to-images", "PDF to Images", "Render every page to PNG images in a ZIP.", ToolCategory.PDF, listOf("images", "render", "png", "convert")),
        ToolSpec("images-to-pdf", "Images to PDF", "Combine multiple images into a single PDF.", ToolCategory.PDF, listOf("images", "combine", "convert")),
        ToolSpec("pdf-extract-text", "Extract PDF Text", "Pull the text layer out of a PDF.", ToolCategory.PDF, listOf("text", "extract", "copy")),
        ToolSpec("pdf-metadata", "PDF Metadata", "Inspect document information, page size and producers.", ToolCategory.PDF, listOf("metadata", "info", "properties")),
        ToolSpec("pdf-reorder", "Reorder PDF Pages", "Rearrange pages with an order sequence.", ToolCategory.PDF, listOf("reorder", "organize", "move", "pages")),
        ToolSpec("pdf-delete-pages", "Delete PDF Pages", "Remove selected pages from a PDF.", ToolCategory.PDF, listOf("delete", "remove", "pages")),
        ToolSpec("pdf-watermark", "PDF Watermark", "Stamp watermark text across every page.", ToolCategory.PDF, listOf("watermark", "stamp", "brand")),
        ToolSpec("pdf-page-count", "PDF Page Counter", "Count pages in one or many PDFs.", ToolCategory.PDF, listOf("count", "pages", "info"))
    )

    private val developer = listOf(
        ToolSpec("json-format", "JSON Formatter", "Beautify JSON with configurable indentation.", ToolCategory.DEVELOPER, listOf("json", "format", "beautify", "pretty")),
        ToolSpec("json-validate", "JSON Validator", "Check JSON syntax with exact error positions.", ToolCategory.DEVELOPER, listOf("json", "validate", "lint", "error")),
        ToolSpec("json-minify", "JSON Minifier", "Strip all whitespace from JSON.", ToolCategory.DEVELOPER, listOf("json", "minify", "compact")),
        ToolSpec("xml-format", "XML Formatter", "Indent and beautify XML documents.", ToolCategory.DEVELOPER, listOf("xml", "format", "pretty")),
        ToolSpec("yaml-format", "YAML Formatter", "Normalize YAML indentation and structure.", ToolCategory.DEVELOPER, listOf("yaml", "format", "indent")),
        ToolSpec("sql-format", "SQL Formatter", "Format SQL queries with keyword line breaks.", ToolCategory.DEVELOPER, listOf("sql", "format", "query")),
        ToolSpec("html-format", "HTML Formatter", "Indent HTML markup with clean nesting.", ToolCategory.DEVELOPER, listOf("html", "format", "indent")),
        ToolSpec("css-format", "CSS Formatter", "Format CSS with consistent rules and indentation.", ToolCategory.DEVELOPER, listOf("css", "format", "style")),
        ToolSpec("js-format", "JavaScript Formatter", "Basic brace-based JavaScript formatting.", ToolCategory.DEVELOPER, listOf("javascript", "format", "js")),
        ToolSpec("base64-encode", "Base64 Encoder", "Encode text or bytes as Base64.", ToolCategory.DEVELOPER, listOf("base64", "encode")),
        ToolSpec("base64-decode", "Base64 Decoder", "Decode Base64 back to text or hex.", ToolCategory.DEVELOPER, listOf("base64", "decode")),
        ToolSpec("url-encode", "URL Encoder", "Percent-encode text for URLs and query strings.", ToolCategory.DEVELOPER, listOf("url", "encode", "percent")),
        ToolSpec("url-decode", "URL Decoder", "Decode percent-encoded URLs and query strings.", ToolCategory.DEVELOPER, listOf("url", "decode")),
        ToolSpec("jwt-decode", "JWT Decoder", "Decode header, payload and claims of a JSON Web Token.", ToolCategory.DEVELOPER, listOf("jwt", "token", "auth", "decode")),
        ToolSpec("uuid-generate", "UUID Generator", "Generate random UUID v4 values in bulk.", ToolCategory.DEVELOPER, listOf("uuid", "guid", "generate", "random")),
        ToolSpec("uuid-v7", "UUID v7 Generator", "Generate time-ordered UUID v7 identifiers.", ToolCategory.DEVELOPER, listOf("uuid", "v7", "time", "sortable")),
        ToolSpec("regex-tester", "Regex Tester", "Test patterns with live matches, groups and replace.", ToolCategory.DEVELOPER, listOf("regex", "pattern", "match", "replace")),
        ToolSpec("hash-generate", "Hash Generator", "Compute MD5, SHA-1, SHA-256 and SHA-512 digests.", ToolCategory.DEVELOPER, listOf("hash", "md5", "sha", "digest")),
        ToolSpec("timestamp-convert", "Timestamp Converter", "Convert between Unix epochs and human dates.", ToolCategory.DEVELOPER, listOf("timestamp", "epoch", "date", "convert")),
        ToolSpec("unix-time-convert", "Unix Time Converter", "Convert epoch seconds, milliseconds and micros.", ToolCategory.DEVELOPER, listOf("unix", "time", "epoch", "millis")),
        ToolSpec("color-convert", "Color Converter", "Convert between HEX, RGB, HSL, HSV and CSS.", ToolCategory.DEVELOPER, listOf("color", "hex", "rgb", "hsl", "convert")),
        ToolSpec("markdown-editor", "Markdown Editor", "Write Markdown with a live rendered preview.", ToolCategory.DEVELOPER, listOf("markdown", "editor", "preview", "write")),
        ToolSpec("diff-checker", "Diff Checker", "Compare two texts line by line with highlighting.", ToolCategory.DEVELOPER, listOf("diff", "compare", "changes")),
        ToolSpec("http-request", "HTTP Request Builder", "Send HTTP requests and inspect status, headers and body.", ToolCategory.DEVELOPER, listOf("http", "api", "request", "rest"), offline = false),
        ToolSpec("qr-generate", "QR Code Generator", "Create QR codes for text, links, Wi-Fi and contacts.", ToolCategory.DEVELOPER, listOf("qr", "barcode", "generate")),
        ToolSpec("password-generate", "Password Generator", "Strong random passwords with entropy estimates.", ToolCategory.DEVELOPER, listOf("password", "random", "secure", "entropy"))
    )

    private val text = listOf(
        ToolSpec("text-word-count", "Word Counter", "Count words, characters, lines and paragraphs.", ToolCategory.TEXT, listOf("words", "count", "statistics")),
        ToolSpec("text-char-count", "Character Counter", "Count characters with and without spaces.", ToolCategory.TEXT, listOf("characters", "count", "letters")),
        ToolSpec("text-case", "Case Converter", "Switch between upper, lower, title, sentence and camel case.", ToolCategory.TEXT, listOf("case", "upper", "lower", "title", "camel")),
        ToolSpec("text-clean", "Text Cleaner", "Trim, collapse spaces and strip invisible characters.", ToolCategory.TEXT, listOf("clean", "whitespace", "trim")),
        ToolSpec("text-dedupe-lines", "Duplicate Line Remover", "Remove repeated lines while keeping order.", ToolCategory.TEXT, listOf("dedupe", "duplicate", "lines", "unique")),
        ToolSpec("text-sort", "Text Sorter", "Sort lines alphabetically, numerically or by length.", ToolCategory.TEXT, listOf("sort", "lines", "alphabetical")),
        ToolSpec("text-reverse", "Text Reverser", "Reverse characters, words or line order.", ToolCategory.TEXT, listOf("reverse", "flip", "mirror")),
        ToolSpec("text-reading-time", "Reading Time", "Estimate reading and speaking time.", ToolCategory.TEXT, listOf("reading", "time", "estimate")),
        ToolSpec("text-lorem-ipsum", "Lorem Ipsum", "Generate placeholder paragraphs, sentences or words.", ToolCategory.TEXT, listOf("lorem", "ipsum", "placeholder", "dummy")),
        ToolSpec("text-markdown-convert", "Markdown to HTML", "Render Markdown into clean HTML.", ToolCategory.TEXT, listOf("markdown", "html", "convert")),
        ToolSpec("text-html-to-text", "HTML to Text", "Strip tags and decode entities to plain text.", ToolCategory.TEXT, listOf("html", "text", "strip")),
        ToolSpec("text-extract", "Text Extractor", "Extract emails, URLs, numbers or custom patterns.", ToolCategory.TEXT, listOf("extract", "emails", "links", "patterns")),
        ToolSpec("text-find-replace", "Find and Replace", "Replace text with regex and case options.", ToolCategory.TEXT, listOf("find", "replace", "substitute")),
        ToolSpec("text-diff", "Text Diff", "Highlight insertions and deletions between texts.", ToolCategory.TEXT, listOf("diff", "compare", "changes"))
    )

    private val data = listOf(
        ToolSpec("csv-to-json", "CSV to JSON", "Convert CSV rows into a JSON array of objects.", ToolCategory.DATA, listOf("csv", "json", "convert")),
        ToolSpec("json-to-csv", "JSON to CSV", "Flatten a JSON array into CSV rows.", ToolCategory.DATA, listOf("json", "csv", "convert")),
        ToolSpec("csv-viewer", "CSV Viewer", "Inspect tabular data with a paginated table.", ToolCategory.DATA, listOf("csv", "view", "table", "grid")),
        ToolSpec("csv-clean", "CSV Cleaner", "Trim fields, drop empty rows and normalize headers.", ToolCategory.DATA, listOf("csv", "clean", "trim")),
        ToolSpec("csv-merge", "CSV Merger", "Merge multiple CSV files with matching headers.", ToolCategory.DATA, listOf("csv", "merge", "combine")),
        ToolSpec("csv-split", "CSV Splitter", "Split a CSV into chunks by row count.", ToolCategory.DATA, listOf("csv", "split", "chunks")),
        ToolSpec("json-viewer", "JSON Viewer", "Pretty-print and explore JSON documents.", ToolCategory.DATA, listOf("json", "view", "explore")),
        ToolSpec("json-tree", "JSON Tree Explorer", "Navigate JSON as a collapsible tree.", ToolCategory.DATA, listOf("json", "tree", "grid", "explore")),
        ToolSpec("data-validate", "Data Validator", "Validate JSON or CSV structure and report issues.", ToolCategory.DATA, listOf("validate", "data", "json", "csv")),
        ToolSpec("sql-insert", "SQL INSERT Generator", "Generate INSERT statements from CSV or JSON.", ToolCategory.DATA, listOf("sql", "insert", "database", "generate"))
    )

    private val audio = listOf(
        ToolSpec("audio-trim", "Audio Trimmer", "Cut an audio clip to a time range without re-encoding.", ToolCategory.AUDIO, listOf("trim", "cut", "audio")),
        ToolSpec("audio-convert", "Audio Converter", "Convert audio to WAV or AAC (M4A).", ToolCategory.AUDIO, listOf("convert", "wav", "aac", "m4a")),
        ToolSpec("audio-metadata", "Audio Metadata", "Inspect codec, duration, bitrate, sample rate and tags.", ToolCategory.AUDIO, listOf("metadata", "info", "tags")),
        ToolSpec("audio-speed", "Audio Speed", "Speed up or slow down audio (tape-style pitch shift).", ToolCategory.AUDIO, listOf("speed", "tempo", "rate")),
        ToolSpec("audio-volume", "Audio Volume", "Boost or attenuate volume with clipping protection.", ToolCategory.AUDIO, listOf("volume", "gain", "amplify", "normalize")),
        ToolSpec("audio-waveform", "Audio Waveform", "Render a waveform image of an audio file.", ToolCategory.AUDIO, listOf("waveform", "visualize", "peaks"))
    )

    private val video = listOf(
        ToolSpec("video-compress", "Video Compressor", "Re-encode video at lower bitrate or resolution.", ToolCategory.VIDEO, listOf("compress", "shrink", "bitrate")),
        ToolSpec("video-trim", "Video Trimmer", "Cut a video to a time range.", ToolCategory.VIDEO, listOf("trim", "cut", "clip")),
        ToolSpec("video-convert", "Video Converter", "Convert video to H.264 MP4.", ToolCategory.VIDEO, listOf("convert", "mp4", "h264")),
        ToolSpec("video-metadata", "Video Metadata", "Inspect duration, resolution, codecs and bitrates.", ToolCategory.VIDEO, listOf("metadata", "info", "codec")),
        ToolSpec("video-thumbnail", "Video Thumbnail", "Extract a frame from any point as an image.", ToolCategory.VIDEO, listOf("thumbnail", "frame", "screenshot")),
        ToolSpec("video-gif", "GIF Creator", "Turn a video clip into an animated GIF.", ToolCategory.VIDEO, listOf("gif", "animate", "convert")),
        ToolSpec("gif-frames", "GIF Frame Extractor", "Split an animated GIF into PNG frames.", ToolCategory.VIDEO, listOf("gif", "frames", "extract", "split"))
    )

    private val utility = listOf(
        ToolSpec("unit-convert", "Unit Converter", "Convert length, mass, volume, area, speed, data and time.", ToolCategory.UTILITY, listOf("unit", "convert", "length", "mass", "volume")),
        ToolSpec("temp-convert", "Temperature Converter", "Convert Celsius, Fahrenheit and Kelvin.", ToolCategory.UTILITY, listOf("temperature", "celsius", "fahrenheit", "kelvin")),
        ToolSpec("currency-convert", "Currency Converter", "Convert currencies with offline rates plus optional live refresh.", ToolCategory.UTILITY, listOf("currency", "forex", "exchange", "rates"), offline = false),
        ToolSpec("percentage-calc", "Percentage Calculator", "Percent of a value, percentage change and ratios.", ToolCategory.UTILITY, listOf("percentage", "percent", "calc")),
        ToolSpec("age-calc", "Age Calculator", "Exact age in years, months, days and next birthday.", ToolCategory.UTILITY, listOf("age", "birthday", "date")),
        ToolSpec("date-calc", "Date Calculator", "Add or subtract time and measure date differences.", ToolCategory.UTILITY, listOf("date", "days", "difference", "add")),
        ToolSpec("stopwatch", "Stopwatch", "Precise stopwatch with lap splits.", ToolCategory.UTILITY, listOf("stopwatch", "timer", "laps")),
        ToolSpec("timer", "Timer", "Countdown timer with presets and alerts.", ToolCategory.UTILITY, listOf("timer", "countdown", "alarm")),
        ToolSpec("qr-scan", "QR Scanner", "Scan QR codes with the camera.", ToolCategory.UTILITY, listOf("qr", "scan", "camera", "barcode")),
        ToolSpec("calculator", "Calculator", "Full expression calculator with functions.", ToolCategory.UTILITY, listOf("calculator", "math", "expression")),
        ToolSpec("random-number", "Random Number", "Generate random numbers with optional uniqueness.", ToolCategory.UTILITY, listOf("random", "number", "generate")),
        ToolSpec("digital-storage", "Storage Calculator", "Convert between bytes, KB, MB, GB and TB.", ToolCategory.UTILITY, listOf("storage", "bytes", "size"))
    )

    val all: List<ToolSpec> = image + pdf + developer + text + data + audio + video + utility

    val byId: Map<String, ToolSpec> = all.associateBy { it.id }

    fun byCategory(category: ToolCategory): List<ToolSpec> = all.filter { it.category == category }

    val popularIds: List<String> = listOf(
        "image-compress", "pdf-merge", "json-format", "password-generate", "qr-generate",
        "image-convert", "csv-to-json", "text-word-count", "base64-encode", "pdf-to-images",
        "calculator", "image-to-pdf"
    )

    val popular: List<ToolSpec> = popularIds.mapNotNull { byId[it] }

    val count: Int get() = all.size

    fun search(query: String): List<ToolSpec> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter { spec ->
            spec.title.lowercase().contains(q) ||
                spec.description.lowercase().contains(q) ||
                spec.category.displayName.lowercase().contains(q) ||
                spec.keywords.any { it.contains(q) }
        }
    }
}
