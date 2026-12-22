package com.zelton.tools.text

import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import java.util.Locale
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.math.max

object TextDescriptors {
    val wordCount = ToolDefinition(
        id = "text_word_count",
        name = "Word & Character Counter",
        shortDescription = "Count words, characters, sentences, paragraphs, bytes and readability",
        category = ToolCategory.TEXT,
        tags = listOf("word", "character", "count", "readability", "stats"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 5,
        sampleInput = "Zelton runs completely on your Android device.\nNo files leave your phone. Fast, private, offline.",
        options = listOf(
            ToolOption.SliderOption("wpm", "Reading speed (WPM)", 100f, 400f, 10f, 238f, " wpm"),
            ToolOption.TextOption("targetWords", "Assignment Word Limit Target (optional)", "500", "")
        ),
        actionLabel = "Analyze Text",
        specialUiKey = "text_studio_pro"
    )

    val caseConverter = ToolDefinition(
        id = "text_case",
        name = "Case Converter",
        shortDescription = "Convert text to UPPER, lower, Title, camelCase, snake_case, kebab-case or slug",
        category = ToolCategory.TEXT,
        tags = listOf("case", "camelCase", "snake_case", "slug", "uppercase"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 18,
        sampleInput = "hello world from zelton android",
        options = listOf(
            ToolOption.SelectOption(
                "mode",
                "Target Case",
                listOf("UPPERCASE", "lowercase", "Title Case", "Sentence case", "camelCase", "PascalCase", "snake_case", "kebab-case", "CONSTANT_CASE", "slug"),
                "Title Case"
            )
        ),
        actionLabel = "Convert Case",
        specialUiKey = "text_studio_pro"
    )

    val cleaner = ToolDefinition(
        id = "text_cleaner",
        name = "Text Cleaner",
        shortDescription = "Trim whitespace, collapse spaces, remove empty lines and straighten quotes",
        category = ToolCategory.TEXT,
        tags = listOf("clean", "trim", "whitespace", "quotes"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 25,
        sampleInput = "  “Hello”   world!  \n\n\n  Clean   this   text.  ",
        options = listOf(
            ToolOption.ToggleOption("trimLines", "Trim each line", true),
            ToolOption.ToggleOption("collapseSpaces", "Collapse extra spaces", true),
            ToolOption.ToggleOption("removeEmpty", "Remove empty lines", true),
            ToolOption.ToggleOption("straightQuotes", "Smart quotes to straight", true)
        ),
        actionLabel = "Clean Text",
        specialUiKey = "text_studio_pro"
    )

    val dedup = ToolDefinition(
        id = "text_dedup",
        name = "Duplicate Line Remover",
        shortDescription = "Remove duplicate lines while preserving original order",
        category = ToolCategory.TEXT,
        tags = listOf("duplicate", "unique", "lines", "dedup"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 28,
        sampleInput = "apple\nbanana\napple\ncherry\nBanana",
        options = listOf(
            ToolOption.ToggleOption("ignoreCase", "Ignore case", false),
            ToolOption.ToggleOption("trimBeforeCompare", "Trim lines", true)
        ),
        actionLabel = "Remove Duplicates",
        specialUiKey = "text_studio_pro"
    )

    val sort = ToolDefinition(
        id = "text_sort",
        name = "Text Sorter",
        shortDescription = "Sort lines alphabetically, numerically, by length or shuffle",
        category = ToolCategory.TEXT,
        tags = listOf("sort", "lines", "alphabetical", "shuffle"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 32,
        sampleInput = "zeta\nalpha\n10\n2\nbeta",
        options = listOf(
            ToolOption.SelectOption("order", "Sort Mode", listOf("A → Z", "Z → A", "Numeric", "Length", "Reverse", "Shuffle"), "A → Z"),
            ToolOption.ToggleOption("ignoreCase", "Case insensitive", true)
        ),
        actionLabel = "Sort Lines",
        specialUiKey = "text_studio_pro"
    )

    val reverse = ToolDefinition(
        id = "text_reverse",
        name = "Text Reverser",
        shortDescription = "Reverse characters, word order or line order",
        category = ToolCategory.TEXT,
        tags = listOf("reverse", "flip", "mirror"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 45,
        sampleInput = "Zelton Android Utility",
        options = listOf(
            ToolOption.SelectOption("mode", "Reverse", listOf("Characters", "Words", "Lines"), "Characters")
        ),
        actionLabel = "Reverse",
        specialUiKey = "text_studio_pro"
    )

    val readingTime = ToolDefinition(
        id = "text_reading_time",
        name = "Reading Time Calculator",
        shortDescription = "Estimate reading and speaking duration for articles or scripts",
        category = ToolCategory.TEXT,
        tags = listOf("reading", "speaking", "wpm", "duration"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 48,
        sampleInput = "Mobile engineering works best when operations stay local, fast, and deterministic.",
        options = listOf(
            ToolOption.SliderOption("readWpm", "Reading WPM", 100f, 400f, 10f, 238f, " wpm"),
            ToolOption.SliderOption("speakWpm", "Speaking WPM", 80f, 250f, 10f, 130f, " wpm")
        ),
        actionLabel = "Calculate Time",
        specialUiKey = "text_studio_pro"
    )

    val lorem = ToolDefinition(
        id = "text_lorem",
        name = "Lorem Ipsum Generator",
        shortDescription = "Generate placeholder paragraphs, sentences or words offline",
        category = ToolCategory.TEXT,
        tags = listOf("lorem", "ipsum", "placeholder", "dummy"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 42,
        options = listOf(
            ToolOption.SelectOption("unit", "Unit", listOf("Paragraphs", "Sentences", "Words"), "Paragraphs"),
            ToolOption.SliderOption("count", "Count", 1f, 20f, 1f, 3f)
        ),
        actionLabel = "Generate Lorem Ipsum",
        specialUiKey = "text_studio_pro"
    )

    val markdownConvert = ToolDefinition(
        id = "text_markdown_convert",
        name = "Markdown Converter",
        shortDescription = "Convert Markdown into clean HTML or plain text",
        category = ToolCategory.TEXT,
        tags = listOf("markdown", "html", "convert"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 35,
        sampleInput = "# Zelton\n\n**Local-first** utilities with `zero` uploads.\n\n- Fast\n- Private",
        options = listOf(
            ToolOption.SelectOption("target", "Output Format", listOf("HTML", "Plain Text"), "HTML")
        ),
        actionLabel = "Convert Markdown",
        specialUiKey = "text_studio_pro"
    )

    val htmlToText = ToolDefinition(
        id = "text_html_to_text",
        name = "HTML-to-Text",
        shortDescription = "Strip HTML tags, scripts and styles into clean readable text",
        category = ToolCategory.TEXT,
        tags = listOf("html", "strip", "extract", "text"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 37,
        sampleInput = "<html><body><h1>Zelton</h1><p>Hello &amp; welcome!</p><script>alert(1)</script></body></html>",
        actionLabel = "Strip HTML",
        specialUiKey = "text_studio_pro"
    )

    val extractor = ToolDefinition(
        id = "text_extractor",
        name = "Text Extractor",
        shortDescription = "Extract URLs, emails, hashtags, mentions or numbers from text",
        category = ToolCategory.TEXT,
        tags = listOf("extract", "urls", "emails", "hashtags", "numbers"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 30,
        sampleInput = "Contact support@zelton.app or visit https://zelton.app #android @zelton 42 100",
        options = listOf(
            ToolOption.SelectOption("kind", "Extract", listOf("URLs", "Emails", "Hashtags", "Mentions", "Numbers"), "URLs"),
            ToolOption.ToggleOption("unique", "Unique only", true)
        ),
        actionLabel = "Extract",
        specialUiKey = "text_studio_pro"
    )

    val findReplace = ToolDefinition(
        id = "text_find_replace",
        name = "Find and Replace",
        shortDescription = "Search and replace literal text or regular expressions",
        category = ToolCategory.TEXT,
        tags = listOf("find", "replace", "regex", "substitute"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 27,
        sampleInput = "foo bar foo baz FOO",
        options = listOf(
            ToolOption.TextOption("find", "Find", "Pattern or text", "foo"),
            ToolOption.TextOption("replace", "Replace with", "Replacement", "zelton"),
            ToolOption.ToggleOption("useRegex", "Use Regex", false),
            ToolOption.ToggleOption("caseSensitive", "Case sensitive", true)
        ),
        actionLabel = "Replace All",
        specialUiKey = "text_studio_pro"
    )

    val diff = ToolDefinition(
        id = "text_diff",
        name = "Text Diff",
        shortDescription = "Compare two text blocks line by line and highlight additions/deletions",
        category = ToolCategory.TEXT,
        tags = listOf("diff", "compare", "patch", "lines"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 26,
        sampleInput = "line one\nline two\nline three",
        options = listOf(
            ToolOption.TextOption("compareTo", "Compare with (Target)", "Second text", "line one\nline 2\nline three\nline four", multiline = true)
        ),
        actionLabel = "Compare Text",
        specialUiKey = "text_studio_pro"
    )

    val all = listOf(
        wordCount, caseConverter, cleaner, dedup, sort, reverse,
        readingTime, lorem, markdownConvert, htmlToText, extractor, findReplace, diff
    )
}

class WordCountTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.wordCount
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val text = request.textInput
        val wpm = request.optionInt("wpm", 238).coerceAtLeast(1)
        val wordsList = Regex("\\b[\\p{L}\\p{N}_']+\\b").findAll(text).map { it.value }.toList()
        val chars = text.length
        val charsNoSpaces = text.count { !it.isWhitespace() }
        val lines = if (text.isEmpty()) 0 else text.lines().size
        val paragraphs = if (text.isBlank()) 0 else text.trim().split(Regex("\\n\\s*\\n+")).size
        val sentences = if (text.isBlank()) 0 else Regex("[.!?]+(?:\\s|$)").findAll(text.trim()).count().coerceAtLeast(1)
        val uniqueWords = wordsList.map { it.lowercase(Locale.ROOT) }.toSet().size
        val bytes = text.toByteArray(Charsets.UTF_8).size
        val readSeconds = ceil((wordsList.size.toDouble() / wpm) * 60.0).toInt()
        val topWords = wordsList
            .map { it.lowercase(Locale.ROOT) }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString("\n") { "${it.key}: ${it.value}" }

        val targetWords = request.options["targetWords"]?.trim()?.toIntOrNull()?.takeIf { it > 0 }
        val report = buildString {
            appendLine("Words: ${wordsList.size}")
            if (targetWords != null) {
                val delta = targetWords - wordsList.size
                val pct = (wordsList.size * 100.0 / targetWords).toInt()
                val status = if (delta >= 0) "$delta words remaining ($pct% of $targetWords target)" else "${-delta} words OVER $targetWords limit ($pct%)"
                appendLine("Assignment Target: $status")
            }
            appendLine("Characters: $chars")
            appendLine("Characters (no spaces): $charsNoSpaces")
            appendLine("Sentences: $sentences")
            appendLine("Paragraphs: $paragraphs")
            appendLine("Lines: $lines")
            appendLine("Unique words: $uniqueWords")
            appendLine("UTF-8 bytes: $bytes")
            appendLine("Reading time (@ $wpm wpm): ${formatDurationSec(readSeconds)}")
            if (topWords.isNotBlank()) {
                appendLine()
                appendLine("Top words:")
                append(topWords)
            }
        }
        return ToolExecutionResult.TextOutput(
            text = report,
            extension = "txt",
            stats = listOf(
                StatItem("Words", wordsList.size.toString()),
                StatItem("Characters", chars.toString()),
                StatItem("Read Time", formatDurationSec(readSeconds))
            )
        )
    }
}

class CaseConverterTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.caseConverter
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val input = request.textInput
        val mode = request.optionString("mode", "Title Case")
        val out = convertCase(input, mode)
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("Mode", mode), StatItem("Length", out.length.toString()))
        )
    }

    companion object {
        fun convertCase(input: String, mode: String): String {
            val tokens = input.trim().split(Regex("[\\s_\\-]+|(?<=[a-z])(?=[A-Z])")).filter { it.isNotEmpty() }
            return when (mode) {
                "UPPERCASE" -> input.uppercase(Locale.ROOT)
                "lowercase" -> input.lowercase(Locale.ROOT)
                "Title Case" -> Regex("\\s+|\\S+").findAll(input).joinToString("") { m ->
                    val part = m.value
                    if (part.isBlank()) part else part.lowercase(Locale.ROOT)
                        .replaceFirstChar { it.titlecase(Locale.ROOT) }
                }
                "Sentence case" -> input.lowercase(Locale.ROOT)
                    .replace(Regex("(^|[.!?]\\s+)([a-z])")) { m ->
                        m.groupValues[1] + m.groupValues[2].uppercase(Locale.ROOT)
                    }
                "camelCase" -> tokens.mapIndexed { idx, s ->
                    val low = s.lowercase(Locale.ROOT)
                    if (idx == 0) low else low.replaceFirstChar { it.titlecase(Locale.ROOT) }
                }.joinToString("")
                "PascalCase" -> tokens.joinToString("") { s ->
                    s.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
                }
                "snake_case" -> tokens.joinToString("_") { it.lowercase(Locale.ROOT) }
                "kebab-case" -> tokens.joinToString("-") { it.lowercase(Locale.ROOT) }
                "CONSTANT_CASE" -> tokens.joinToString("_") { it.uppercase(Locale.ROOT) }
                "slug" -> tokens.joinToString("-") {
                    it.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")
                }.trim('-').replace(Regex("-+"), "-")
                else -> input
            }
        }
    }
}

class TextCleanerTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.cleaner
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        var text = request.textInput
        if (request.optionBoolean("straightQuotes", true)) {
            text = text.replace('“', '"').replace('”', '"')
                .replace('‘', '\'').replace('’', '\'')
        }
        var lines = text.lines()
        if (request.optionBoolean("trimLines", true)) {
            lines = lines.map { it.trim() }
        }
        if (request.optionBoolean("collapseSpaces", true)) {
            lines = lines.map { it.replace(Regex("[ \\t]+"), " ") }
        }
        if (request.optionBoolean("removeEmpty", true)) {
            lines = lines.filter { it.isNotBlank() }
        }
        val out = lines.joinToString("\n")
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(
                StatItem("Before", "${request.textInput.length} chars"),
                StatItem("After", "${out.length} chars")
            )
        )
    }
}

class DuplicateLineRemoverTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.dedup
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val ignoreCase = request.optionBoolean("ignoreCase", false)
        val trim = request.optionBoolean("trimBeforeCompare", true)
        val seen = LinkedHashSet<String>()
        val resultLines = mutableListOf<String>()
        val inputLines = request.textInput.lines()
        for (line in inputLines) {
            val normalized = (if (trim) line.trim() else line).let {
                if (ignoreCase) it.lowercase(Locale.ROOT) else it
            }
            if (seen.add(normalized)) {
                resultLines.add(if (trim) line.trim() else line)
            }
        }
        val removed = inputLines.size - resultLines.size
        return ToolExecutionResult.TextOutput(
            text = resultLines.joinToString("\n"),
            stats = listOf(
                StatItem("Unique", resultLines.size.toString()),
                StatItem("Removed", removed.toString())
            )
        )
    }
}

class TextSorterTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.sort
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val order = request.optionString("order", "A → Z")
        val ignoreCase = request.optionBoolean("ignoreCase", true)
        val lines = request.textInput.lines()
        val sorted = when (order) {
            "A → Z" -> lines.sortedWith { a, b -> if (ignoreCase) a.compareTo(b, true) else a.compareTo(b) }
            "Z → A" -> lines.sortedWith { a, b -> if (ignoreCase) b.compareTo(a, true) else b.compareTo(a) }
            "Numeric" -> lines.sortedWith(
                compareBy<String> {
                    val d = it.trim().toDoubleOrNull()
                    if (d != null && d.isFinite()) 0 else 1
                }.thenBy {
                    val d = it.trim().toDoubleOrNull()
                    if (d != null && d.isFinite()) d else 0.0
                }
            )
            "Length" -> lines.sortedBy { it.length }
            "Reverse" -> lines.reversed()
            "Shuffle" -> lines.shuffled()
            else -> lines
        }
        return ToolExecutionResult.TextOutput(
            text = sorted.joinToString("\n"),
            stats = listOf(StatItem("Lines", sorted.size.toString()), StatItem("Mode", order))
        )
    }
}

class TextReverserTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.reverse
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val mode = request.optionString("mode", "Characters")
        val out = when (mode) {
            "Characters" -> request.textInput.reversed()
            "Words" -> request.textInput.trim().split(Regex("\\s+")).reversed().joinToString(" ")
            "Lines" -> request.textInput.lines().reversed().joinToString("\n")
            else -> request.textInput.reversed()
        }
        return ToolExecutionResult.TextOutput(text = out)
    }
}

class ReadingTimeTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.readingTime
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val words = Regex("\\b[\\p{L}\\p{N}_']+\\b").findAll(request.textInput).count()
        val readWpm = request.optionInt("readWpm", 238).coerceAtLeast(1)
        val speakWpm = request.optionInt("speakWpm", 130).coerceAtLeast(1)
        val readSec = ceil(words * 60.0 / readWpm).toInt()
        val speakSec = ceil(words * 60.0 / speakWpm).toInt()
        val report = "Words: $words\nReading time ($readWpm wpm): ${formatDurationSec(readSec)}\nSpeaking time ($speakWpm wpm): ${formatDurationSec(speakSec)}"
        return ToolExecutionResult.TextOutput(
            text = report,
            stats = listOf(
                StatItem("Words", words.toString()),
                StatItem("Read", formatDurationSec(readSec)),
                StatItem("Speak", formatDurationSec(speakSec))
            )
        )
    }
}

class LoremIpsumTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.lorem
    private val sentences = listOf(
        "Lorem ipsum dolor sit amet, consectetur adipiscing elit.",
        "Integer nec odio praesent libero sed cursus ante dapibus diam.",
        "Sed nisi nulla quis sem at nibh elementum imperdiet.",
        "Duis sagittis ipsum praesent mauris fusce nec tellus sed augue semper porta.",
        "Mauris massa vestibulum lacinia arcu eget nulla.",
        "Class aptent taciti sociosqu ad litora torquent per conubia nostra.",
        "Curabitur sodales ligula in libero sed dignissim lacinia nunc.",
        "Nullam quis risus eget urna mollis ornare vel eu leo."
    )

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val unit = request.optionString("unit", "Paragraphs")
        val count = request.optionInt("count", 3).coerceIn(1, 50)
        val out = when (unit) {
            "Paragraphs" -> (0 until count).joinToString("\n\n") { p ->
                (0 until 4).joinToString(" ") { s -> sentences[(p * 3 + s) % sentences.size] }
            }
            "Sentences" -> (0 until count).joinToString(" ") { s -> sentences[s % sentences.size] }
            "Words" -> {
                val pool = sentences.joinToString(" ").split(" ")
                (0 until count).joinToString(" ") { w -> pool[w % pool.size] }
            }
            else -> ""
        }
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("Unit", unit), StatItem("Count", count.toString()))
        )
    }
}

class MarkdownConverterTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.markdownConvert
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val target = request.optionString("target", "HTML")
        val md = request.textInput
        return if (target == "HTML") {
            val html = markdownToHtml(md)
            ToolExecutionResult.TextOutput(text = html, extension = "html", mimeType = "text/html")
        } else {
            val plain = md
                .replace(Regex("```[\\s\\S]*?```")) { it.value.replace("```", "").trim() }
                .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
                .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
                .replace(Regex("__(.*?)__"), "$1")
                .replace(Regex("\\*(.*?)\\*"), "$1")
                .replace(Regex("`([^`]+)`"), "$1")
                .replace(Regex("\\[([^\\]]+)]\\(([^)]+)\\)"), "$1 ($2)")
            ToolExecutionResult.TextOutput(text = plain, extension = "txt")
        }
    }

    companion object {
        fun markdownToHtml(md: String): String {
            val lines = md.lines()
            val out = StringBuilder()
            var inCode = false
            var inList = false
            for (line in lines) {
                if (line.trim().startsWith("```")) {
                    if (inList) { out.appendLine("</ul>"); inList = false }
                    out.appendLine(if (!inCode) "<pre><code>" else "</code></pre>")
                    inCode = !inCode
                    continue
                }
                if (inCode) {
                    out.appendLine(escapeHtml(line))
                    continue
                }
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    if (inList) { out.appendLine("</ul>"); inList = false }
                    continue
                }
                if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                    if (!inList) { out.appendLine("<ul>"); inList = true }
                    out.appendLine("  <li>${inlineMd(trimmed.drop(2))}</li>")
                    continue
                }
                if (inList) { out.appendLine("</ul>"); inList = false }
                val heading = Regex("^(#{1,6})\\s+(.*)$").matchEntire(trimmed)
                when {
                    heading != null -> {
                        val level = heading.groupValues[1].length
                        out.appendLine("<h$level>${inlineMd(heading.groupValues[2])}</h$level>")
                    }
                    trimmed.startsWith("> ") -> {
                        out.appendLine("<blockquote>${inlineMd(trimmed.drop(2))}</blockquote>")
                    }
                    else -> out.appendLine("<p>${inlineMd(trimmed)}</p>")
                }
            }
            if (inList) out.appendLine("</ul>")
            if (inCode) out.appendLine("</code></pre>")
            return out.toString().trim()
        }

        private fun inlineMd(text: String): String {
            var s = escapeHtml(text)
            s = s.replace(Regex("\\*\\*(.+?)\\*\\*"), "<strong>$1</strong>")
            s = s.replace(Regex("\\*(.+?)\\*"), "<em>$1</em>")
            s = s.replace(Regex("`([^`]+)`"), "<code>$1</code>")
            s = s.replace(Regex("\\[([^\\]]+)]\\(([^)]+)\\)")) { m ->
                val href = m.groupValues[2].replace("\"", "&quot;")
                "<a href=\"$href\">${m.groupValues[1]}</a>"
            }
            return s
        }

        private fun escapeHtml(s: String): String =
            s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }
}

class HtmlToTextTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.htmlToText
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        var s = request.textInput
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(p|div|h[1-6]|li|tr)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
        s = s.lines().joinToString("\n") { it.trim() }.replace(Regex("\\n{3,}"), "\n\n").trim()
        return ToolExecutionResult.TextOutput(text = s)
    }
}

class TextExtractorTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.extractor
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val kind = request.optionString("kind", "URLs")
        val unique = request.optionBoolean("unique", true)
        val pattern = when (kind) {
            "URLs" -> Regex("https?://[^\\s<>\"']+")
            "Emails" -> Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
            "Hashtags" -> Regex("#[A-Za-z0-9_]+")
            "Mentions" -> Regex("(?<![A-Za-z0-9._%+-])@[A-Za-z0-9_]+")
            "Numbers" -> Regex("-?\\d+(?:\\.\\d+)?")
            else -> Regex("https?://[^\\s]+")
        }
        val raw = pattern.findAll(request.textInput).map { it.value }.toList()
        val items = if (unique) raw.distinct() else raw
        return ToolExecutionResult.TextOutput(
            text = items.joinToString("\n"),
            stats = listOf(StatItem("Matches", items.size.toString()), StatItem("Type", kind))
        )
    }
}

class RegexBudgetExceededException(message: String) : RuntimeException(message)

class BoundedCharSequence(
    private val delegate: CharSequence,
    private val maxSteps: Long = 2_000_000L,
    private val timeoutMs: Long = 1_500L
) : CharSequence {
    private var steps = 0L
    private val deadlineNanos = System.nanoTime() + timeoutMs * 1_000_000L

    override val length: Int get() = delegate.length

    override fun get(index: Int): Char {
        val s = ++steps
        if (s > maxSteps) {
            throw RegexBudgetExceededException("Regex evaluation aborted: pattern exceeded complexity budget")
        }
        if ((s and 0xFFF) == 0L && System.nanoTime() > deadlineNanos) {
            throw RegexBudgetExceededException("Regex evaluation timed out")
        }
        return delegate[index]
    }

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence =
        delegate.subSequence(startIndex, endIndex)

    override fun toString(): String = delegate.toString()
}

class FindReplaceTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.findReplace
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val find = request.optionString("find", "")
        if (find.isEmpty()) {
            return ToolExecutionResult.Error("Enter a Find query in Options.")
        }
        if (request.textInput.length > 2_000_000) {
            return ToolExecutionResult.Error("Input exceeds maximum supported size (2M characters).")
        }
        val replace = request.optionString("replace", "")
        val useRegex = request.optionBoolean("useRegex", false)
        val caseSensitive = request.optionBoolean("caseSensitive", true)
        if (!useRegex) {
            var count = 0
            var idx = 0
            while (idx <= request.textInput.length) {
                val found = request.textInput.indexOf(find, idx, ignoreCase = !caseSensitive)
                if (found < 0) break
                count++
                idx = found + find.length
            }
            val out = request.textInput.replace(find, replace, ignoreCase = !caseSensitive)
            return ToolExecutionResult.TextOutput(
                text = out,
                stats = listOf(StatItem("Replaced", count.toString()))
            )
        }
        return try {
            val flags = if (caseSensitive) 0 else java.util.regex.Pattern.CASE_INSENSITIVE
            val pattern = java.util.regex.Pattern.compile(find, flags)
            val matcher = pattern.matcher(BoundedCharSequence(request.textInput))
            val sb = StringBuffer()
            var matches = 0
            while (matcher.find()) {
                matches++
                try {
                    matcher.appendReplacement(sb, replace)
                } catch (e: IllegalArgumentException) {
                    return ToolExecutionResult.Error("Invalid replacement pattern: ${e.message}")
                } catch (e: IndexOutOfBoundsException) {
                    return ToolExecutionResult.Error("Invalid replacement group reference: ${e.message}")
                }
            }
            matcher.appendTail(sb)
            ToolExecutionResult.TextOutput(
                text = sb.toString(),
                stats = listOf(StatItem("Replaced", matches.toString()))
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

class TextDiffTool @Inject constructor() : ZeltonTool {
    override val definition = TextDescriptors.diff
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val a = request.textInput.lines()
        val b = request.optionString("compareTo", "").lines()
        if (a.size.toLong() * b.size.toLong() > 250_000L) {
            return ToolExecutionResult.Error("Input too large for full LCS matrix diff (max ~500x500 lines).")
        }
        val diffLines = computeLineDiff(a, b)
        val added = diffLines.count { it.startsWith("+ ") }
        val removed = diffLines.count { it.startsWith("- ") }
        return ToolExecutionResult.TextOutput(
            text = diffLines.joinToString("\n"),
            extension = "diff",
            stats = listOf(
                StatItem("Added", "+$added"),
                StatItem("Removed", "-$removed")
            )
        )
    }

    companion object {
        fun computeLineDiff(a: List<String>, b: List<String>): List<String> {
            val n = a.size
            val m = b.size
            if (n.toLong() * m.toLong() > 250_000L) {
                return listOf("Input too large for full LCS matrix diff (max ~500x500 lines).")
            }
            val dp = Array(n + 1) { IntArray(m + 1) }
            for (i in n - 1 downTo 0) {
                for (j in m - 1 downTo 0) {
                    dp[i][j] = if (a[i] == b[j]) 1 + dp[i + 1][j + 1]
                    else max(dp[i + 1][j], dp[i][j + 1])
                }
            }
            val out = mutableListOf<String>()
            var i = 0
            var j = 0
            while (i < n && j < m) {
                if (a[i] == b[j]) {
                    out.add("  ${a[i]}")
                    i++
                    j++
                } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                    out.add("- ${a[i]}")
                    i++
                } else {
                    out.add("+ ${b[j]}")
                    j++
                }
            }
            while (i < n) out.add("- ${a[i++]}")
            while (j < m) out.add("+ ${b[j++]}")
            return out
        }
    }
}

private fun formatDurationSec(seconds: Int): String {
    if (seconds < 60) return "${seconds}s"
    val m = seconds / 60
    val s = seconds % 60
    return if (s == 0) "${m}m" else "${m}m ${s}s"
}

@Module
@InstallIn(SingletonComponent::class)
abstract class TextToolsBindModule {
    @Binds @IntoMap @StringKey("text_word_count") abstract fun bindWordCount(t: WordCountTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_case") abstract fun bindCase(t: CaseConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_cleaner") abstract fun bindCleaner(t: TextCleanerTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_dedup") abstract fun bindDedup(t: DuplicateLineRemoverTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_sort") abstract fun bindSort(t: TextSorterTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_reverse") abstract fun bindReverse(t: TextReverserTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_reading_time") abstract fun bindReadingTime(t: ReadingTimeTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_lorem") abstract fun bindLorem(t: LoremIpsumTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_markdown_convert") abstract fun bindMd(t: MarkdownConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_html_to_text") abstract fun bindHtml(t: HtmlToTextTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_extractor") abstract fun bindExtract(t: TextExtractorTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_find_replace") abstract fun bindFindReplace(t: FindReplaceTool): ZeltonTool
    @Binds @IntoMap @StringKey("text_diff") abstract fun bindDiff(t: TextDiffTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object TextDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = TextDescriptors.wordCount
    @Provides @IntoSet fun d2(): ToolDefinition = TextDescriptors.caseConverter
    @Provides @IntoSet fun d3(): ToolDefinition = TextDescriptors.cleaner
    @Provides @IntoSet fun d4(): ToolDefinition = TextDescriptors.dedup
    @Provides @IntoSet fun d5(): ToolDefinition = TextDescriptors.sort
    @Provides @IntoSet fun d6(): ToolDefinition = TextDescriptors.reverse
    @Provides @IntoSet fun d7(): ToolDefinition = TextDescriptors.readingTime
    @Provides @IntoSet fun d8(): ToolDefinition = TextDescriptors.lorem
    @Provides @IntoSet fun d9(): ToolDefinition = TextDescriptors.markdownConvert
    @Provides @IntoSet fun d10(): ToolDefinition = TextDescriptors.htmlToText
    @Provides @IntoSet fun d11(): ToolDefinition = TextDescriptors.extractor
    @Provides @IntoSet fun d12(): ToolDefinition = TextDescriptors.findReplace
    @Provides @IntoSet fun d13(): ToolDefinition = TextDescriptors.diff
}
