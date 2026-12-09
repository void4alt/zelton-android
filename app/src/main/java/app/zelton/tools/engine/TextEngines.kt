package app.zelton.tools.engine

import kotlin.random.Random

data class TextStats(
    val words: Int,
    val characters: Int,
    val charactersNoSpaces: Int,
    val lines: Int,
    val sentences: Int,
    val paragraphs: Int,
    val uniqueWords: Int
)

enum class CaseMode { UPPER, LOWER, TITLE, SENTENCE, CAMEL, SNAKE, KEBAB, CONSTANT }

enum class SortMode { ALPHABETICAL, ALPHABETICAL_DESC, NUMERICAL, LENGTH, LENGTH_DESC, REVERSE }

enum class ReverseMode { CHARACTERS, WORDS, LINES }

enum class ExtractKind { EMAILS, URLS, NUMBERS, HASHTAGS, MENTIONS }

object TextEngines {

    private val whitespace = Regex("\\s+")
    private val sentenceEnd = Regex("[.!?]+(\\s|$)")
    private val paragraphSplit = Regex("\\n\\s*\\n")
    private val invisible = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u200B-\\u200D\\uFEFF\\u00AD]")
    private val horizontalSpace = Regex("[ \\t]+")
    private val camelBreak = Regex("([a-z0-9])([A-Z])")
    private val separators = Regex("[_\\-.]+")
    private val newlines3 = Regex("\\n{3,}")

    fun stats(text: String): TextStats {
        val words = text.split(whitespace).filter { it.isNotBlank() }
        val sentences = sentenceEnd.findAll(text.trim()).count().coerceAtLeast(if (text.isBlank()) 0 else 1)
        val paragraphs = text.split(paragraphSplit).count { it.isNotBlank() }
        return TextStats(
            words = words.size,
            characters = text.length,
            charactersNoSpaces = text.count { !it.isWhitespace() },
            lines = if (text.isEmpty()) 0 else text.lines().size,
            sentences = sentences,
            paragraphs = paragraphs,
            uniqueWords = words.map { it.lowercase() }.distinct().size
        )
    }

    fun caseConvert(text: String, mode: CaseMode): String = when (mode) {
        CaseMode.UPPER -> text.uppercase()
        CaseMode.LOWER -> text.lowercase()
        CaseMode.TITLE -> Regex("\\S+").replace(text) { m ->
            val w = m.value
            w[0].uppercase() + w.substring(1).lowercase()
        }
        CaseMode.SENTENCE -> text.split(Regex("(?<=[.!?])\\s+")).joinToString(" ") { s ->
            if (s.isEmpty()) s else s[0].uppercase() + s.substring(1)
        }
        CaseMode.CAMEL -> wordsOf(text).mapIndexed { i, w ->
            if (i == 0) w.lowercase() else w.lowercase().replaceFirstChar { it.uppercase() }
        }.joinToString("")
        CaseMode.SNAKE -> wordsOf(text).joinToString("_") { it.lowercase() }
        CaseMode.KEBAB -> wordsOf(text).joinToString("-") { it.lowercase() }
        CaseMode.CONSTANT -> wordsOf(text).joinToString("_") { it.uppercase() }
    }

    private fun wordsOf(text: String): List<String> =
        text.replace(camelBreak, "$1 $2")
            .replace(separators, " ")
            .split(whitespace)
            .filter { it.isNotBlank() }

    fun clean(
        text: String,
        collapseSpaces: Boolean = true,
        trimLines: Boolean = true,
        removeEmptyLines: Boolean = false,
        stripInvisible: Boolean = true
    ): String {
        var result = text
        if (stripInvisible) result = result.replace(invisible, "")
        if (collapseSpaces) result = result.replace(horizontalSpace, " ")
        var lines = result.lines()
        if (trimLines) lines = lines.map { it.trim() }
        if (removeEmptyLines) lines = lines.filter { it.isNotEmpty() }
        return lines.joinToString("\n").trim()
    }

    fun dedupeLines(text: String): String {
        val seen = LinkedHashSet<String>()
        text.lines().forEach { seen.add(it) }
        return seen.joinToString("\n")
    }

    fun sortLines(text: String, mode: SortMode): String {
        val lines = text.lines()
        val sorted = when (mode) {
            SortMode.ALPHABETICAL -> lines.sortedBy { it.lowercase() }
            SortMode.ALPHABETICAL_DESC -> lines.sortedByDescending { it.lowercase() }
            SortMode.NUMERICAL -> lines.sortedBy { it.trim().toDoubleOrNull() ?: Double.MAX_VALUE }
            SortMode.LENGTH -> lines.sortedBy { it.length }
            SortMode.LENGTH_DESC -> lines.sortedByDescending { it.length }
            SortMode.REVERSE -> lines.reversed()
        }
        return sorted.joinToString("\n")
    }

    fun reverse(text: String, mode: ReverseMode): String = when (mode) {
        ReverseMode.CHARACTERS -> text.reversed()
        ReverseMode.WORDS -> text.trim().split(Regex("\\s+")).reversed().joinToString(" ")
        ReverseMode.LINES -> text.lines().reversed().joinToString("\n")
    }

    fun readingTime(text: String): Pair<Int, Int> {
        val words = stats(text).words
        fun minutes(divisor: Double): Int {
            if (words == 0) return 0
            val raw = words / divisor
            return if (raw < 1.0) 1 else Math.round(raw).toInt()
        }
        return minutes(220.0) to minutes(140.0)
    }

    private val LOREM_WORDS = listOf(
        "lorem", "ipsum", "dolor", "sit", "amet", "consectetur", "adipiscing", "elit", "sed", "do",
        "eiusmod", "tempor", "incididunt", "ut", "labore", "et", "dolore", "magna", "aliqua", "enim",
        "ad", "minim", "veniam", "quis", "nostrud", "exercitation", "ullamco", "laboris", "nisi", "aliquip",
        "ex", "ea", "commodo", "consequat", "duis", "aute", "irure", "in", "reprehenderit", "voluptate",
        "velit", "esse", "cillum", "eu", "fugiat", "nulla", "pariatur", "excepteur", "sint", "occaecat",
        "cupidatat", "non", "proident", "sunt", "culpa", "qui", "officia", "deserunt", "mollit", "anim",
        "id", "est", "laborum"
    )

    fun lorem(mode: String, count: Int, random: Random = Random.Default): String {
        val n = count.coerceIn(1, 1000)
        return when (mode) {
            "Words" -> List(n) { LOREM_WORDS[random.nextInt(LOREM_WORDS.size)] }
                .joinToString(" ").replaceFirstChar { it.uppercase() }
            "Sentences" -> List(n) { sentence(random) }.joinToString(" ")
            else -> List(n) { paragraph(random) }.joinToString("\n\n")
        }
    }

    private fun sentence(random: Random): String {
        val len = 8 + random.nextInt(10)
        val words = List(len) { LOREM_WORDS[random.nextInt(LOREM_WORDS.size)] }.toMutableList()
        words[0] = words[0].replaceFirstChar { it.uppercase() }
        return words.joinToString(" ") + "."
    }

    private fun paragraph(random: Random): String =
        List(3 + random.nextInt(3)) { sentence(random) }.joinToString(" ")

    fun htmlToText(html: String): String {
        var text = html
        text = text.replace(Regex("(?is)<script.*?</script>"), "")
        text = text.replace(Regex("(?is)<style.*?</style>"), "")
        text = text.replace(Regex("(?i)<br\\s*/?>"), "\n")
        text = text.replace(Regex("(?i)</(p|div|h[1-6]|li|tr)>\\s*"), "\n")
        text = text.replace(Regex("(?i)<li[^>]*>"), "\u2022 ")
        text = text.replace(Regex("(?s)<[^>]+>"), "")
        text = decodeEntities(text)
        return text.replace(newlines3, "\n\n")
            .lines()
            .joinToString("\n") { it.trim() }
            .trim()
    }

    private fun decodeEntities(text: String): String {
        val named = mapOf(
            "&amp;" to "&", "&lt;" to "<", "&gt;" to ">", "&quot;" to "\"", "&#39;" to "'",
            "&apos;" to "'", "&nbsp;" to " ", "&mdash;" to "\u2014", "&ndash;" to "\u2013",
            "&hellip;" to "\u2026", "&copy;" to "\u00a9", "&reg;" to "\u00ae", "&trade;" to "\u2122",
            "&rsquo;" to "\u2019", "&lsquo;" to "\u2018", "&ldquo;" to "\u201c", "&rdquo;" to "\u201d"
        )
        var result = text
        named.forEach { (k, v) -> result = result.replace(k, v) }
        result = Regex("&#(\\d+);").replace(result) { m ->
            m.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value
        }
        result = Regex("&#[xX]([0-9a-fA-F]+);").replace(result) { m ->
            m.groupValues[1].toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value
        }
        return result
    }

    fun extract(text: String, kind: ExtractKind): String {
        val pattern = when (kind) {
            ExtractKind.EMAILS -> Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
            ExtractKind.URLS -> Regex("https?://[^\\s<>\"']+")
            ExtractKind.NUMBERS -> Regex("-?\\d+(?:\\.\\d+)?")
            ExtractKind.HASHTAGS -> Regex("#[\\w]+")
            ExtractKind.MENTIONS -> Regex("@[\\w.]+")
        }
        return pattern.findAll(text).joinToString("\n") { it.value }
    }

    fun findReplace(text: String, find: String, replace: String, useRegex: Boolean, caseSensitive: Boolean): String {
        if (find.isEmpty()) return text
        return if (useRegex) {
            val options = if (caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            Regex(find, options).replace(text, replace)
        } else {
            if (caseSensitive) text.replace(find, replace)
            else text.replace(find, replace, ignoreCase = true)
        }
    }

    fun markdownToHtml(markdown: String): String {
        val lines = markdown.lines()
        val out = StringBuilder()
        var inCode = false
        var inList = false
        fun closeList() {
            if (inList) {
                out.append("</ul>\n")
                inList = false
            }
        }
        for (line in lines) {
            if (line.trimStart().startsWith("```")) {
                if (inCode) {
                    out.append("</code></pre>\n")
                    inCode = false
                } else {
                    closeList()
                    out.append("<pre><code>")
                    inCode = true
                }
                continue
            }
            if (inCode) {
                out.append(escapeHtml(line)).append('\n')
                continue
            }
            when {
                line.matches(Regex("#{1,6}\\s+.*")) -> {
                    closeList()
                    val level = line.takeWhile { it == '#' }.length
                    out.append("<h$level>").append(inline(line.drop(level).trim())).append("</h$level>\n")
                }
                line.trimStart().startsWith("> ") -> {
                    closeList()
                    out.append("<blockquote>").append(inline(line.trimStart().removePrefix("> "))).append("</blockquote>\n")
                }
                line.matches(Regex("[-*+]\\s+.*")) -> {
                    if (!inList) {
                        out.append("<ul>\n")
                        inList = true
                    }
                    out.append("<li>").append(inline(line.trim().drop(2))).append("</li>\n")
                }
                line.matches(Regex("\\d+\\.\\s+.*")) -> {
                    if (!inList) {
                        out.append("<ul>\n")
                        inList = true
                    }
                    out.append("<li>").append(inline(line.trim().substringAfter(". "))).append("</li>\n")
                }
                line.matches(Regex("(\\*\\*\\*|---|___)\\s*")) -> {
                    closeList()
                    out.append("<hr/>\n")
                }
                line.isBlank() -> closeList()
                else -> {
                    closeList()
                    out.append("<p>").append(inline(line)).append("</p>\n")
                }
            }
        }
        closeList()
        if (inCode) out.append("</code></pre>\n")
        return out.toString().trim()
    }

    private fun inline(text: String): String {
        var s = escapeHtml(text)
        s = s.replace(Regex("!\\[([^\\]]*)]\\(([^)]+)\\)"), "<img alt=\"$1\" src=\"$2\"/>")
        s = s.replace(Regex("\\[([^\\]]*)]\\(([^)]+)\\)"), "<a href=\"$2\">$1</a>")
        s = s.replace(Regex("\\*\\*([^*]+)\\*\\*"), "<strong>$1</strong>")
        s = s.replace(Regex("__([^_]+)__"), "<strong>$1</strong>")
        s = s.replace(Regex("(?<!\\*)\\*([^*]+)\\*(?!\\*)"), "<em>$1</em>")
        s = s.replace(Regex("`([^`]+)`"), "<code>$1</code>")
        return s
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
