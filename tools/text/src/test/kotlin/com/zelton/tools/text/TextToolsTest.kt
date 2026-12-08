package com.zelton.tools.text

import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextToolsTest {
    @Test
    fun allTextToolsProduceExpectedResults() = runTest {
        val wc = WordCountTool().execute(ToolExecutionRequest("Hello world.\nHello Zelton!")) as ToolExecutionResult.TextOutput
        assertTrue(wc.text.contains("Words: 4"))
        assertTrue(wc.text.contains("Unique words: 3"))

        assertEquals("helloWorldTest", CaseConverterTool.convertCase("hello world_test", "camelCase"))
        assertEquals("Hello World Test", CaseConverterTool.convertCase("hello world test", "Title Case"))
        assertEquals("hello-world-test", CaseConverterTool.convertCase("Hello World Test!", "slug"))

        val cleaned = TextCleanerTool().execute(ToolExecutionRequest("  “Hi”   there \n\n  ok  ")) as ToolExecutionResult.TextOutput
        assertEquals("\"Hi\" there\nok", cleaned.text)

        val dedup = DuplicateLineRemoverTool().execute(
            ToolExecutionRequest("a\nb\nA\nc", options = mapOf("ignoreCase" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("a\nb\nc", dedup.text)

        val sorted = TextSorterTool().execute(
            ToolExecutionRequest("b\na\nc", options = mapOf("order" to "Z → A"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("c\nb\na", sorted.text)

        val rev = TextReverserTool().execute(
            ToolExecutionRequest("abc", options = mapOf("mode" to "Characters"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("cba", rev.text)

        val rt = ReadingTimeTool().execute(ToolExecutionRequest("one two three four five")) as ToolExecutionResult.TextOutput
        assertTrue(rt.text.contains("Words: 5"))

        val lorem = LoremIpsumTool().execute(
            ToolExecutionRequest(options = mapOf("unit" to "Words", "count" to "4"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(4, lorem.text.split(" ").size)

        val md = MarkdownConverterTool().execute(
            ToolExecutionRequest("# Title\n\n**bold** item", options = mapOf("target" to "HTML"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(md.text.contains("<h1>Title</h1>"))
        assertTrue(md.text.contains("<strong>bold</strong>"))

        val stripped = HtmlToTextTool().execute(
            ToolExecutionRequest("<div><p>Hello &amp; world</p><script>bad()</script></div>")
        ) as ToolExecutionResult.TextOutput
        assertEquals("Hello & world", stripped.text)

        val urls = TextExtractorTool().execute(
            ToolExecutionRequest("Go to https://zelton.app and https://kotlinlang.org #android", options = mapOf("kind" to "URLs"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("https://zelton.app\nhttps://kotlinlang.org", urls.text)

        val replaced = FindReplaceTool().execute(
            ToolExecutionRequest("foo bar foo", options = mapOf("find" to "foo", "replace" to "baz"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("baz bar baz", replaced.text)

        val diff = TextDiffTool().execute(
            ToolExecutionRequest("a\nb", options = mapOf("compareTo" to "a\nc"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(diff.text.contains("- b"))
        assertTrue(diff.text.contains("+ c"))
    }

    @Test
    fun emptyWhitespaceAndEdgeCasesAreHandledSafely() = runTest {
        val emptyWc = WordCountTool().execute(ToolExecutionRequest("   \n\t ")) as ToolExecutionResult.TextOutput
        assertTrue(emptyWc.text.contains("Words: 0"))
        assertTrue(emptyWc.text.contains("Sentences: 0"))
        assertTrue(emptyWc.text.contains("Paragraphs: 0"))

        assertEquals("", CaseConverterTool.convertCase("", "camelCase"))
        assertEquals("   ", CaseConverterTool.convertCase("   ", "Title Case"))

        val cleanedEmpty = TextCleanerTool().execute(ToolExecutionRequest("   \n  ")) as ToolExecutionResult.TextOutput
        assertEquals("", cleanedEmpty.text)

        val reversedEmptyWords = TextReverserTool().execute(
            ToolExecutionRequest("   ", options = mapOf("mode" to "Words"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("", reversedEmptyWords.text)

        val numericSort = TextSorterTool().execute(
            ToolExecutionRequest(
                "10\nNaN\n2\nInfinity\n-5\napple\n3.5",
                options = mapOf("order" to "Numeric")
            )
        ) as ToolExecutionResult.TextOutput
        val sortedLines = numericSort.text.lines()
        assertEquals(listOf("-5", "2", "3.5", "10"), sortedLines.take(4))

        val emptyFind = FindReplaceTool().execute(
            ToolExecutionRequest("abc", options = mapOf("find" to "", "replace" to "x"))
        )
        assertTrue(emptyFind is ToolExecutionResult.Error)

        val literalSpecial = FindReplaceTool().execute(
            ToolExecutionRequest("a[1] $2 a[1]", options = mapOf("find" to "a[1]", "replace" to "$9", "useRegex" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("$9 $2 $9", literalSpecial.text)

        val badRegex = FindReplaceTool().execute(
            ToolExecutionRequest("abc", options = mapOf("find" to "(unclosed", "replace" to "x", "useRegex" to "true"))
        )
        assertTrue(badRegex is ToolExecutionResult.Error)

        val badGroupRef = FindReplaceTool().execute(
            ToolExecutionRequest("abc", options = mapOf("find" to "(a)", "replace" to "$9", "useRegex" to "true"))
        ) as ToolExecutionResult.Error
        assertTrue(badGroupRef.message.contains("replacement", ignoreCase = true))

        val redos = FindReplaceTool().execute(
            ToolExecutionRequest(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaa!",
                options = mapOf("find" to "(.*a){25}b", "replace" to "x", "useRegex" to "true")
            )
        )
        assertTrue(redos is ToolExecutionResult.Error)

        val big = List(600) { "line $it" }.joinToString("\n")
        val bigDiff = TextDiffTool().execute(
            ToolExecutionRequest(big, options = mapOf("compareTo" to big))
        )
        assertTrue(bigDiff is ToolExecutionResult.Error)

        val overflowGuard = TextDiffTool.computeLineDiff(List(65_536) { "a" }, List(65_536) { "b" })
        assertEquals(1, overflowGuard.size)
        assertTrue(overflowGuard.first().contains("too large"))
    }

    @Test
    fun additionalTextModesExtractorsAndConvertersWork() = runTest {
        // CaseConverter remaining modes
        assertEquals("HELLO", CaseConverterTool.convertCase("hello", "UPPERCASE"))
        assertEquals("hello", CaseConverterTool.convertCase("HELLO", "lowercase"))
        assertEquals("Hello world. Next one!", CaseConverterTool.convertCase("hello world. next one!", "Sentence case"))
        assertEquals("HelloWorld", CaseConverterTool.convertCase("hello_world", "PascalCase"))
        assertEquals("hello_world", CaseConverterTool.convertCase("helloWorld", "snake_case"))
        assertEquals("hello-world", CaseConverterTool.convertCase("helloWorld", "kebab-case"))
        assertEquals("HELLO_WORLD", CaseConverterTool.convertCase("helloWorld", "CONSTANT_CASE"))

        // DuplicateLineRemover preserving case & non-trimmed
        val dedupStrict = DuplicateLineRemoverTool().execute(
            ToolExecutionRequest("a\nA\n a", options = mapOf("ignoreCase" to "false", "trimBeforeCompare" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("a\nA\n a", dedupStrict.text)

        // TextSorter Length & Reverse
        val byLen = TextSorterTool().execute(
            ToolExecutionRequest("ccc\na\nbb", options = mapOf("order" to "Length"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("a\nbb\nccc", byLen.text)

        val revOrder = TextSorterTool().execute(
            ToolExecutionRequest("1\n2\n3", options = mapOf("order" to "Reverse"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("3\n2\n1", revOrder.text)

        // TextReverser Words & Lines
        val revWords = TextReverserTool().execute(
            ToolExecutionRequest("one two three", options = mapOf("mode" to "Words"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("three two one", revWords.text)

        val revLines = TextReverserTool().execute(
            ToolExecutionRequest("first\nsecond", options = mapOf("mode" to "Lines"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("second\nfirst", revLines.text)

        // LoremIpsum Paragraphs & Sentences
        val loremPara = LoremIpsumTool().execute(
            ToolExecutionRequest(options = mapOf("unit" to "Paragraphs", "count" to "2"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(2, loremPara.text.split("\n\n").size)

        // MarkdownConverter Plain Text & code blocks/links
        val mdHtml = MarkdownConverterTool().execute(
            ToolExecutionRequest("> quote\n\n- item\n\n```kt\nval x = 1\n```\n[site](https://zelton.app)", options = mapOf("target" to "HTML"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(mdHtml.text.contains("<blockquote>quote</blockquote>"))
        assertTrue(mdHtml.text.contains("<li>item</li>"))
        assertTrue(mdHtml.text.contains("<pre><code>"))
        assertTrue(mdHtml.text.contains("<a href=\"https://zelton.app\">site</a>"))

        val mdPlain = MarkdownConverterTool().execute(
            ToolExecutionRequest("# Heading\n**bold** [link](https://zelton.app)", options = mapOf("target" to "Plain Text"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(mdPlain.text.contains("Heading"))
        assertTrue(mdPlain.text.contains("bold"))
        assertTrue(mdPlain.text.contains("link (https://zelton.app)"))

        // TextExtractor Emails, Hashtags, Mentions, Numbers
        val sample = "Mail a@b.com #dev @zelton 42 -3.5 a@b.com"
        val emails = TextExtractorTool().execute(ToolExecutionRequest(sample, options = mapOf("kind" to "Emails", "unique" to "true"))) as ToolExecutionResult.TextOutput
        assertEquals("a@b.com", emails.text)
        val emailsDup = TextExtractorTool().execute(ToolExecutionRequest(sample, options = mapOf("kind" to "Emails", "unique" to "false"))) as ToolExecutionResult.TextOutput
        assertEquals("a@b.com\na@b.com", emailsDup.text)
        val tags = TextExtractorTool().execute(ToolExecutionRequest(sample, options = mapOf("kind" to "Hashtags"))) as ToolExecutionResult.TextOutput
        assertEquals("#dev", tags.text)
        val mentions = TextExtractorTool().execute(ToolExecutionRequest(sample, options = mapOf("kind" to "Mentions"))) as ToolExecutionResult.TextOutput
        assertEquals("@zelton", mentions.text)
        val numbers = TextExtractorTool().execute(ToolExecutionRequest(sample, options = mapOf("kind" to "Numbers"))) as ToolExecutionResult.TextOutput
        assertEquals("42\n-3.5", numbers.text)

        // FindReplace case-insensitive literal
        val ciReplace = FindReplaceTool().execute(
            ToolExecutionRequest("Foo fOO", options = mapOf("find" to "foo", "replace" to "bar", "caseSensitive" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("bar bar", ciReplace.text)
    }
}
