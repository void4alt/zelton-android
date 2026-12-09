package app.zelton

import app.zelton.tools.engine.JsonEngine
import app.zelton.tools.engine.JsonParseException
import app.zelton.tools.engine.validateJson
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class JsonEngineTest {

    @Test
    fun formatsObjectWithIndent() {
        val input = "{\"a\":1,\"b\":[true,null]}"
        val output = JsonEngine.format(input, 2)
        assertThat(output).contains("\n  \"a\": 1")
        assertThat(JsonEngine.parse(output)).isInstanceOf(app.zelton.tools.engine.JsonValue.Obj::class.java)
    }

    @Test
    fun minifiesJson() {
        val input = "{\n  \"a\": 1,\n  \"b\": \"two\"\n}"
        assertThat(JsonEngine.minify(input)).isEqualTo("{\"a\":1,\"b\":\"two\"}")
    }

    @Test
    fun roundTripsStringsAndEscapes() {
        val raw = "{\"text\":\"line1\\nline2 \\u2603\"}"
        val parsed = JsonEngine.parse(raw)
        val out = JsonEngine.serialize(parsed, null)
        assertThat(out).contains("line1\\nline2")
        assertThat(out).contains("\\u2603")
    }

    @Test
    fun rejectsInvalidJsonWithPosition() {
        val result = validateJson("{\"a\": }")
        assertThat(result.valid).isFalse()
        assertThat(result.line).isAtLeast(1)
    }

    @Test
    fun reportsTrailingContent() {
        val result = validateJson("{}{}")
        assertThat(result.valid).isFalse()
    }

    @Test
    fun handlesNumbersAndExponents() {
        val parsed = JsonEngine.parse("[1, -2.5, 3e10, 0]")
        val out = JsonEngine.serialize(parsed, null)
        assertThat(out).isEqualTo("[1,-2.5,3e10,0]")
    }

    @Test
    fun throwsTypedException() {
        try {
            JsonEngine.parse("{")
            throw AssertionError("expected failure")
        } catch (e: JsonParseException) {
            assertThat(e.message).isNotEmpty()
        }
    }
}
