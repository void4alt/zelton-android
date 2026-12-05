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
}
