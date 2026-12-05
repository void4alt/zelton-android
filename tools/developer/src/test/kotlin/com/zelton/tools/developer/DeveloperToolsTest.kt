package com.zelton.tools.developer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DeveloperToolsTest {
    @Test
    fun jsonXmlYamlSqlHtmlCssJsFormattersWork() = runTest {
        val bad = JsonFormatterTool().execute(ToolExecutionRequest("{\"a\": 1,\n\"bad\": }"))
        assertTrue(bad is ToolExecutionResult.Error)
        assertEquals(2, (bad as ToolExecutionResult.Error).line)
        assertNotNull(bad.column)

        val good = JsonFormatterTool().execute(
            ToolExecutionRequest("{\"b\":1,\"a\":2}", options = mapOf("indent" to "2 spaces", "sortKeys" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(good.text.indexOf("\"a\"") < good.text.indexOf("\"b\""))

        val valid = JsonValidatorTool().execute(ToolExecutionRequest("{\"ok\":true}")) as ToolExecutionResult.TextOutput
        assertTrue(valid.text.contains("Valid JSON"))

        val min = JsonMinifierTool().execute(ToolExecutionRequest("{\n  \"a\" : 1\n}")) as ToolExecutionResult.TextOutput
        assertEquals("{\"a\":1}", min.text)

        val xml = XmlFormatterTool().execute(ToolExecutionRequest("<root><a>1</a></root>")) as ToolExecutionResult.TextOutput
        assertTrue(xml.text.contains("<root>"))

        val yaml = YamlFormatterTool().execute(ToolExecutionRequest("app:\n    name: Zelton")) as ToolExecutionResult.TextOutput
        assertTrue(yaml.text.contains("  name: Zelton"))

        val sql = SqlFormatterTool().execute(ToolExecutionRequest("select id from tools where x = 1")) as ToolExecutionResult.TextOutput
        assertTrue(sql.text.contains("SELECT id"))

        val html = HtmlFormatterTool().execute(ToolExecutionRequest("<div><p>hi</p></div>")) as ToolExecutionResult.TextOutput
        assertTrue(html.text.contains("<div>"))

        val css = CssFormatterTool().execute(ToolExecutionRequest(".a{color:red;margin:0}")) as ToolExecutionResult.TextOutput
        assertTrue(css.text.contains("color:red;"))

        val js = JsFormatterTool().execute(ToolExecutionRequest("function f(){return 1;}")) as ToolExecutionResult.TextOutput
        assertTrue(js.text.contains("return 1;"))
    }

    @Test
    fun encodersJwtUuidRegexHashTimestampColorDiffHttpQrPasswordWork() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)

        val enc = Base64EncodeTool().execute(ToolExecutionRequest("Zelton")) as ToolExecutionResult.TextOutput
        val dec = Base64DecodeTool().execute(ToolExecutionRequest(enc.text)) as ToolExecutionResult.TextOutput
        assertEquals("Zelton", dec.text)

        val uEnc = UrlEncodeTool().execute(ToolExecutionRequest("a b&c")) as ToolExecutionResult.TextOutput
        val uDec = UrlDecodeTool().execute(ToolExecutionRequest(uEnc.text)) as ToolExecutionResult.TextOutput
        assertEquals("a b&c", uDec.text)

        val jwt = JwtDecoderTool().execute(ToolExecutionRequest(DevDescriptors.jwtDecode.sampleInput!!)) as ToolExecutionResult.TextOutput
        assertTrue(jwt.text.contains("\"name\": \"Zelton\""))

        val uuids = UuidGeneratorTool().execute(
            ToolExecutionRequest(options = mapOf("version" to "v7 (Time-ordered)", "count" to "3"))
        ) as ToolExecutionResult.TextOutput
        val lines = uuids.text.lines()
        assertEquals(3, lines.size)
        assertEquals('7', lines[0][14])

        val rx = RegexTesterTool().execute(
            ToolExecutionRequest("id=10 id=20", options = mapOf("pattern" to "id=(\\d+)"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(rx.text.contains("Match #2"))

        val hashes = HashGeneratorTool().execute(
            ToolExecutionRequest("abc", options = mapOf("algo" to "SHA-256"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(hashes.text.contains("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"))

        val ts = TimestampConverterTool().execute(ToolExecutionRequest("0")) as ToolExecutionResult.TextOutput
        assertTrue(ts.text.contains("1970-01-01T00:00:00Z"))

        val color = ColorConverterTool().execute(ToolExecutionRequest("#FFFFFF")) as ToolExecutionResult.TextOutput
        assertTrue(color.text.contains("rgb(255, 255, 255)"))
        assertTrue(color.text.contains("Contrast vs Black: 21.00:1"))

        val md = MarkdownEditorTool().execute(ToolExecutionRequest("# Hi")) as ToolExecutionResult.TextOutput
        assertTrue(md.text.contains("<h1>Hi</h1>"))

        val diff = DevDiffTool().execute(ToolExecutionRequest("a\nb", options = mapOf("compareTo" to "a\nc"))) as ToolExecutionResult.TextOutput
        assertTrue(diff.text.contains("+ c"))

        val curl = HttpRequestBuilderTool().execute(
            ToolExecutionRequest("{\"x\":1}", options = mapOf("method" to "POST", "url" to "https://example.com", "sendLive" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(curl.text.contains("curl -X POST"))

        val qr = QrGeneratorTool(saf).execute(ToolExecutionRequest("zelton")) as ToolExecutionResult.FileOutput
        assertTrue(File(qr.files.first().filePath).length() > 100)

        val pw = PasswordGeneratorTool().execute(
            ToolExecutionRequest(options = mapOf("length" to "24", "count" to "2"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(2, pw.text.lines().size)
        assertEquals(24, pw.text.lines().first().length)
    }
}
