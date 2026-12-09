package app.zelton

import app.zelton.tools.engine.CaseMode
import app.zelton.tools.engine.DiffEngine
import app.zelton.tools.engine.DiffType
import app.zelton.tools.engine.ExtractKind
import app.zelton.tools.engine.ReverseMode
import app.zelton.tools.engine.SortMode
import app.zelton.tools.engine.TextEngines
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TextEnginesTest {

    @Test
    fun countsWordsCharsLines() {
        val stats = TextEngines.stats("Hello world.\nSecond line!")
        assertThat(stats.words).isEqualTo(4)
        assertThat(stats.lines).isEqualTo(2)
        assertThat(stats.sentences).isEqualTo(2)
        assertThat(stats.charactersNoSpaces).isEqualTo(22)
    }

    @Test
    fun convertsCases() {
        assertThat(TextEngines.caseConvert("hello world", CaseMode.TITLE)).isEqualTo("Hello World")
        assertThat(TextEngines.caseConvert("HelloWorld", CaseMode.SNAKE)).isEqualTo("hello_world")
        assertThat(TextEngines.caseConvert("hello-world", CaseMode.CAMEL)).isEqualTo("helloWorld")
        assertThat(TextEngines.caseConvert("abc", CaseMode.UPPER)).isEqualTo("ABC")
    }

    @Test
    fun cleansWhitespaceAndInvisibleChars() {
        val dirty = "  a   b  \n\n  c \u0000\u200b"
        val cleaned = TextEngines.clean(dirty, collapseSpaces = true, trimLines = true, removeEmptyLines = true, stripInvisible = true)
        assertThat(cleaned).isEqualTo("a b\nc")
    }

    @Test
    fun dedupesAndSortsLines() {
        assertThat(TextEngines.dedupeLines("b\na\nb")).isEqualTo("b\na")
        assertThat(TextEngines.sortLines("b\nc\na", SortMode.ALPHABETICAL)).isEqualTo("a\nb\nc")
        assertThat(TextEngines.sortLines("10\n2\n1", SortMode.NUMERICAL)).isEqualTo("1\n2\n10")
    }

    @Test
    fun reversesText() {
        assertThat(TextEngines.reverse("abc", ReverseMode.CHARACTERS)).isEqualTo("cba")
        assertThat(TextEngines.reverse("one two", ReverseMode.WORDS)).isEqualTo("two one")
        assertThat(TextEngines.reverse("a\nb", ReverseMode.LINES)).isEqualTo("b\na")
    }

    @Test
    fun readsTimeBuckets() {
        val words = (1..440).joinToString(" ") { "word" }
        val (reading, speaking) = TextEngines.readingTime(words)
        assertThat(reading).isEqualTo(2)
        assertThat(speaking).isEqualTo(3)
    }

    @Test
    fun generatesLoremInRequestedCount() {
        val words = TextEngines.lorem("Words", 5)
        assertThat(words.split(" ")).hasSize(5)
        val sentences = TextEngines.lorem("Sentences", 2)
        assertThat(sentences.count { it == '.' }).isEqualTo(2)
    }

    @Test
    fun stripsHtml() {
        val text = TextEngines.htmlToText("<p>Hello &amp; <b>world</b></p><script>bad()</script>")
        assertThat(text).isEqualTo("Hello & world")
    }

    @Test
    fun extractsPatterns() {
        val text = "Mail a@b.com and c@d.org or visit https://x.dev"
        assertThat(TextEngines.extract(text, ExtractKind.EMAILS).lines()).hasSize(2)
        assertThat(TextEngines.extract(text, ExtractKind.URLS)).isEqualTo("https://x.dev")
    }

    @Test
    fun findReplaceHandlesRegexAndFlags() {
        assertThat(TextEngines.findReplace("a1 b2", "\\d", "#", true, true)).isEqualTo("a# b#")
        assertThat(TextEngines.findReplace("Cat cat", "cat", "dog", false, false)).isEqualTo("dog dog")
    }

    @Test
    fun convertsMarkdownBasics() {
        val html = TextEngines.markdownToHtml("# Title\n\n**bold** and [link](https://x.dev)")
        assertThat(html).contains("<h1>Title</h1>")
        assertThat(html).contains("<strong>bold</strong>")
        assertThat(html).contains("<a href=\"https://x.dev\">link</a>")
    }

    @Test
    fun diffsLines() {
        val result = DiffEngine.diff("a\nb\nc", "a\nc\nd")
        assertThat(result.added).isEqualTo(1)
        assertThat(result.removed).isEqualTo(1)
        assertThat(result.lines.first { it.type == DiffType.ADDED }.text).isEqualTo("d")
    }
}
