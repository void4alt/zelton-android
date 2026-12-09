package com.zelton.tools.developer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.net.ServerSocket
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException
import javax.xml.transform.ErrorListener
import javax.xml.transform.Source
import javax.xml.transform.Templates
import javax.xml.transform.Transformer
import javax.xml.transform.TransformerConfigurationException
import javax.xml.transform.TransformerFactory
import javax.xml.transform.URIResolver
import kotlin.concurrent.thread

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

    @Test
    fun malformedJsonXmlYamlDiagnosticsAndEmptyInputsWork() = runTest {
        assertTrue(JsonFormatterTool().execute(ToolExecutionRequest("   \n  ")) is ToolExecutionResult.Error)
        assertTrue(XmlFormatterTool().execute(ToolExecutionRequest("   ")) is ToolExecutionResult.Error)
        assertTrue(YamlFormatterTool().execute(ToolExecutionRequest("  \n\t ")) is ToolExecutionResult.Error)
        assertTrue(SqlFormatterTool().execute(ToolExecutionRequest("   ")) is ToolExecutionResult.Error)
        assertTrue(HtmlFormatterTool().execute(ToolExecutionRequest("")) is ToolExecutionResult.Error)
        assertTrue(CssFormatterTool().execute(ToolExecutionRequest("")) is ToolExecutionResult.Error)
        assertTrue(JsFormatterTool().execute(ToolExecutionRequest("")) is ToolExecutionResult.Error)

        val trailingJson = JsonValidatorTool().execute(ToolExecutionRequest("{\"a\":1} {\"b\":2}")) as ToolExecutionResult.Error
        assertNotNull(trailingJson.line)
        assertNotNull(trailingJson.column)

        val deepInvalid = JsonFormatterTool().execute(
            ToolExecutionRequest("[".repeat(5000) + "]".repeat(5000))
        )
        assertTrue(deepInvalid is ToolExecutionResult.Error)

        val deepValidJson = "[".repeat(250) + "1" + "]".repeat(250)
        val deepMin = JsonMinifierTool().execute(ToolExecutionRequest(deepValidJson))
        assertTrue(deepMin is ToolExecutionResult.TextOutput)

        val badXml = XmlFormatterTool().execute(ToolExecutionRequest("<root>\n  <child></root>")) as ToolExecutionResult.Error
        assertEquals(2, badXml.line)
        assertNotNull(badXml.column)

        val xxeXml = XmlFormatterTool().execute(
            ToolExecutionRequest("<!DOCTYPE foo [<!ENTITY x \"bar\">]><root>&x;</root>")
        )
        assertTrue(xxeXml is ToolExecutionResult.Error)

        val yamlTabIndent = YamlFormatterTool().execute(ToolExecutionRequest("app:\n\tname: Zelton")) as ToolExecutionResult.Error
        assertEquals(2, yamlTabIndent.line)
        assertEquals(1, yamlTabIndent.column)

        val yamlQuotedTab = YamlFormatterTool().execute(ToolExecutionRequest("app:\n  msg: \"a\tb\"\n  url: https://zelton.app"))
        assertTrue(yamlQuotedTab is ToolExecutionResult.TextOutput)

        val yamlBadDedent = YamlFormatterTool().execute(
            ToolExecutionRequest("app:\n    name: Zelton\n  bad: indent")
        ) as ToolExecutionResult.Error
        assertEquals(3, yamlBadDedent.line)

        val yamlUnderScalar = YamlFormatterTool().execute(
            ToolExecutionRequest("app: Zelton\n  bad: indent")
        ) as ToolExecutionResult.Error
        assertEquals(2, yamlUnderScalar.line)

        val yamlDoubleColon = YamlFormatterTool().execute(
            ToolExecutionRequest("app: foo: bar")
        ) as ToolExecutionResult.Error
        assertEquals(1, yamlDoubleColon.line)

        val yamlUnclosedQuote = YamlFormatterTool().execute(
            ToolExecutionRequest("app: \"unclosed")
        ) as ToolExecutionResult.Error
        assertEquals(1, yamlUnclosedQuote.line)

        val yamlUnclosedBracket = YamlFormatterTool().execute(
            ToolExecutionRequest("items: [1, 2")
        ) as ToolExecutionResult.Error
        assertEquals(1, yamlUnclosedBracket.line)
    }

    @Test
    fun sqlJsCssLiteralsJwtPaddingRegexBoundsAndEdgeCasesWork() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val saf = SafFileHelper(ctx)

        val sql = SqlFormatterTool().execute(
            ToolExecutionRequest("select 'select and or' as txt from t where x = 1 and y = 2")
        ) as ToolExecutionResult.TextOutput
        assertTrue(sql.text.contains("'select and or'"))
        assertTrue(sql.text.contains("SELECT 'select and or' AS txt"))

        val jsMin = JsFormatterTool().execute(
            ToolExecutionRequest("const url = \"https://example.com\"; // comment\nconst s = \"a   b\";", options = mapOf("mode" to "Minify"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(jsMin.text.contains("\"https://example.com\""))
        assertTrue(jsMin.text.contains("\"a   b\""))

        // Unpadded Base64 and JWT (missing padding)
        val b64NoPad = Base64DecodeTool().execute(ToolExecutionRequest("SGVsbG8")) as ToolExecutionResult.TextOutput
        assertEquals("Hello", b64NoPad.text)
        assertTrue(Base64DecodeTool().execute(ToolExecutionRequest("ab=")) is ToolExecutionResult.Error)
        assertTrue(Base64DecodeTool().execute(ToolExecutionRequest("SGVsbG8===")) is ToolExecutionResult.Error)

        val jwtNoPad = JwtDecoderTool().execute(
            ToolExecutionRequest("eyJhbGciOiJub25lIn0.eyJzdWIiOiIxIn0.")
        ) as ToolExecutionResult.TextOutput
        assertTrue(jwtNoPad.text.contains("\"sub\": \"1\""))

        // Valid padded JWT header/payload
        val jwtWithValidPad = JwtDecoderTool().execute(
            ToolExecutionRequest("eyJhbGciOiJub25lIn0=.eyJzdWIiOiIxIn0=.")
        )
        // Note: "eyJhbGciOiJub25lIn0" is length 19 (19 % 4 == 3), so 1 '=' makes length 20
        assertTrue(jwtWithValidPad is ToolExecutionResult.TextOutput)

        // Invalid padding in JWT segments
        assertTrue(JwtDecoderTool().execute(ToolExecutionRequest("ab=.eyJzdWIiOiIxIn0.")) is ToolExecutionResult.Error)
        assertTrue(JwtDecoderTool().execute(ToolExecutionRequest("eyJhbGciOiJub25lIn0.ab===.")) is ToolExecutionResult.Error)
        assertTrue(JwtDecoderTool().execute(ToolExecutionRequest("a.eyJzdWIiOiIxIn0.")) is ToolExecutionResult.Error)
        assertTrue(JwtDecoderTool().execute(ToolExecutionRequest(".eyJzdWIiOiIxIn0.")) is ToolExecutionResult.Error)
        assertTrue(JwtDecoderTool().execute(ToolExecutionRequest("eyJhbGciOiJub25lIn0..sig===")) is ToolExecutionResult.Error)

        // Catastrophic regex and invalid regex
        assertTrue(
            RegexTesterTool().execute(ToolExecutionRequest("abc", options = mapOf("pattern" to "[unclosed"))) is ToolExecutionResult.Error
        )
        assertTrue(
            RegexTesterTool().execute(
                ToolExecutionRequest("aaaaaaaaaaaaaaaaaaaaaaaaaaaa!", options = mapOf("pattern" to "(.*a){25}b"))
            ) is ToolExecutionResult.Error
        )

        // Timestamp out-of-range and extreme ISO-8601
        assertTrue(
            TimestampConverterTool().execute(ToolExecutionRequest("99999999999999999999")) is ToolExecutionResult.Error
        )
        val extremeIso = TimestampConverterTool().execute(ToolExecutionRequest("+100000000-01-01T00:00:00Z"))
        assertTrue(extremeIso is ToolExecutionResult.TextOutput)

        // QR oversized content
        assertTrue(
            QrGeneratorTool(saf).execute(ToolExecutionRequest("x".repeat(5000))) is ToolExecutionResult.Error
        )

        // DevDiff large input
        val big = List(600) { "line $it" }.joinToString("\n")
        assertTrue(
            DevDiffTool().execute(ToolExecutionRequest(big, options = mapOf("compareTo" to big))) is ToolExecutionResult.Error
        )
    }

    @Test
    fun remainingDeveloperModesAndEdgeCasesWork() = runTest {
        // JsonFormatter indent variants
        val tabJson = JsonFormatterTool().execute(
            ToolExecutionRequest("{\"a\":[1]}", options = mapOf("indent" to "Tab"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(tabJson.text.contains("\t\"a\""))

        val minViaFmt = JsonFormatterTool().execute(
            ToolExecutionRequest("{\"a\": 1}", options = mapOf("indent" to "Minify"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("{\"a\":1}", minViaFmt.text)

        // XmlFormatter Minify
        val xmlMin = XmlFormatterTool().execute(
            ToolExecutionRequest("<root>\n  <a>1</a>\n</root>", options = mapOf("mode" to "Minify"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(xmlMin.text.contains("<a>1</a>"))
        assertFalse(xmlMin.text.contains(">\n"))

        // YamlFormatter block scalar
        val yamlBlock = YamlFormatterTool().execute(
            ToolExecutionRequest("desc: |\n    line one\n    line two\nnext: ok")
        ) as ToolExecutionResult.TextOutput
        assertTrue(yamlBlock.text.contains("  line one"))
        assertTrue(yamlBlock.text.contains("next: ok"))

        // SqlFormatter placeholder-like literal safety & lowercase option
        val sqlLiteral = SqlFormatterTool().execute(
            ToolExecutionRequest("select '\u0000P999\u0000' from t", options = mapOf("uppercase" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(sqlLiteral.text.contains("select"))
        assertTrue(sqlLiteral.text.contains("\u0000P999\u0000"))

        // HtmlFormatter Minify & void tags
        val htmlMin = HtmlFormatterTool().execute(
            ToolExecutionRequest("<div>\n  <br>\n  <p>hi</p>\n</div>", options = mapOf("mode" to "Minify"))
        ) as ToolExecutionResult.TextOutput
        assertEquals("<div><br><p>hi</p></div>", htmlMin.text)

        // CssFormatter Minify strips trailing semicolon before }
        val cssMin = CssFormatterTool().execute(
            ToolExecutionRequest(".card { color: red; /* note */ margin: 0; }", options = mapOf("mode" to "Minify"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(".card{color:red;margin:0}", cssMin.text)

        // Base64 URL-safe without padding
        val b64Url = Base64EncodeTool().execute(
            ToolExecutionRequest("subjects?_d", options = mapOf("urlSafe" to "true", "noPadding" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertFalse(b64Url.text.contains("="))
        val b64UrlDec = Base64DecodeTool().execute(ToolExecutionRequest(b64Url.text)) as ToolExecutionResult.TextOutput
        assertEquals("subjects?_d", b64UrlDec.text)

        // UrlDecode invalid percent escape
        assertTrue(UrlDecodeTool().execute(ToolExecutionRequest("%ZZ")) is ToolExecutionResult.Error)

        // Uuid v4 uppercase without hyphens
        val uuid4 = UuidGeneratorTool().execute(
            ToolExecutionRequest(options = mapOf("version" to "v4 (Random)", "count" to "2", "uppercase" to "true", "noHyphens" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertEquals(2, uuid4.text.lines().size)
        assertTrue(uuid4.text.lines().all { it.length == 32 && it == it.uppercase() && !it.contains("-") })

        // Regex match truncation (> 1000 matches)
        val manyMatches = RegexTesterTool().execute(
            ToolExecutionRequest("a ".repeat(1050), options = mapOf("pattern" to "a"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(manyMatches.text.contains("more matches omitted"))

        // HashGenerator all algorithms + uppercase + unsupported
        val allHashes = HashGeneratorTool().execute(
            ToolExecutionRequest("abc", options = mapOf("algo" to "All", "uppercase" to "true"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(allHashes.text.contains("MD5:"))
        assertTrue(allHashes.text.contains("SHA-1:"))
        assertTrue(allHashes.text.contains("SHA-256:"))
        assertTrue(allHashes.text.contains("SHA-512:"))
        assertTrue(
            HashGeneratorTool().execute(ToolExecutionRequest("abc", options = mapOf("algo" to "NOPE"))) is ToolExecutionResult.Error
        )

        // Timestamp empty (now) & invalid
        val nowTs = TimestampConverterTool().execute(ToolExecutionRequest("")) as ToolExecutionResult.TextOutput
        assertTrue(nowTs.text.contains("ISO-8601 (UTC):"))
        assertTrue(TimestampConverterTool().execute(ToolExecutionRequest("not-a-timestamp")) is ToolExecutionResult.Error)

        // ColorConverter rgb() and overflow rejection
        val rgbColor = ColorConverterTool().execute(ToolExecutionRequest("rgb(124, 92, 255)")) as ToolExecutionResult.TextOutput
        assertTrue(rgbColor.text.contains("HEX: #7C5CFF"))
        assertTrue(ColorConverterTool().execute(ToolExecutionRequest("rgb(999999999999, 0, 0)")) is ToolExecutionResult.Error)
        assertTrue(ColorConverterTool().execute(ToolExecutionRequest("not-a-color")) is ToolExecutionResult.Error)

        // PasswordGenerator all-disabled error and charset selection
        assertTrue(
            PasswordGeneratorTool().execute(
                ToolExecutionRequest(options = mapOf("upper" to "false", "lower" to "false", "digits" to "false", "symbols" to "false"))
            ) is ToolExecutionResult.Error
        )
        val digitsOnly = PasswordGeneratorTool().execute(
            ToolExecutionRequest(options = mapOf("length" to "12", "count" to "1", "upper" to "false", "lower" to "false", "digits" to "true", "symbols" to "false"))
        ) as ToolExecutionResult.TextOutput
        assertTrue(digitsOnly.text.all { it.isDigit() })
    }

    @Test
    fun httpRequestBuilderValidatesUrlsAndCapsLiveResponseBody() = runTest {
        val tool = HttpRequestBuilderTool()

        // Invalid URLs and non-HTTP schemes rejected in both offline & live modes
        for (badUrl in listOf("", "ftp://example.com", "file:///etc/passwd", "javascript:alert(1)", "https://bad host/a", "https://")) {
            val res = tool.execute(ToolExecutionRequest(options = mapOf("url" to badUrl, "sendLive" to "false")))
            assertTrue("Expected error for $badUrl", res is ToolExecutionResult.Error)
        }

        // Offline cURL with headers and escaped single quotes in body
        val curl = tool.execute(
            ToolExecutionRequest(
                textInput = "{'k':'v'}",
                options = mapOf("method" to "POST", "url" to "https://example.com/api", "headers" to "X-Test: 1\nAuthorization: Bearer tok", "sendLive" to "false")
            )
        ) as ToolExecutionResult.TextOutput
        assertTrue(curl.text.contains("-H \"X-Test: 1\""))
        assertTrue(curl.text.contains("-H \"Authorization: Bearer tok\""))

        // Live response within cap
        ServerSocket(0).use { server ->
            val port = server.localPort
            val worker = thread(start = true) {
                server.accept().use { sock ->
                    sock.getInputStream().bufferedReader().let { reader ->
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                    }
                    val body = "{\"ok\":true}".toByteArray()
                    val out = sock.getOutputStream()
                    out.write("HTTP/1.1 200 OK\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    out.write(body)
                    out.flush()
                }
            }
            val liveOk = tool.execute(
                ToolExecutionRequest(options = mapOf("method" to "GET", "url" to "http://127.0.0.1:$port/ok", "sendLive" to "true"))
            ) as ToolExecutionResult.TextOutput
            worker.join(3000)
            assertTrue(liveOk.text.contains("HTTP 200"))
            assertTrue(liveOk.text.contains("{\"ok\":true}"))
            assertFalse(liveOk.text.contains("truncated at 2 MB limit"))
        }

        // Live oversized response (> 2 MB) is safely capped & truncated
        ServerSocket(0).use { server ->
            val port = server.localPort
            val oversizedSize = HttpRequestBuilderTool.MAX_RESPONSE_BYTES + 65_536
            val worker = thread(start = true) {
                server.accept().use { sock ->
                    sock.getInputStream().bufferedReader().let { reader ->
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                    }
                    val out = sock.getOutputStream()
                    out.write("HTTP/1.1 200 OK\r\nContent-Length: $oversizedSize\r\nConnection: close\r\n\r\n".toByteArray())
                    val chunk = ByteArray(16_384) { 'A'.code.toByte() }
                    var remaining = oversizedSize
                    while (remaining > 0) {
                        val n = minOf(remaining, chunk.size)
                        runCatching { out.write(chunk, 0, n) }.onFailure { return@use }
                        remaining -= n
                    }
                    runCatching { out.flush() }
                }
            }
            val capped = tool.execute(
                ToolExecutionRequest(options = mapOf("method" to "GET", "url" to "http://127.0.0.1:$port/huge", "sendLive" to "true"))
            ) as ToolExecutionResult.TextOutput
            worker.join(5000)
            assertTrue(capped.text.contains("[Response body truncated at 2 MB limit]"))
            val bytesStat = capped.stats.first { it.label == "Bytes" }.value.toInt()
            assertEquals(HttpRequestBuilderTool.MAX_RESPONSE_BYTES, bytesStat)
            assertTrue(capped.stats.any { it.label == "Truncated" })
        }
    }

    @Test
    fun xmlFormatterHandlesUnsupportedHarmonyFeaturesWhileBlockingXxe() {
        val tool = XmlFormatterTool()
        val harmonyLikeDbf = {
            val delegate = DocumentBuilderFactory.newInstance()
            object : DocumentBuilderFactory() {
                override fun newDocumentBuilder(): DocumentBuilder = delegate.newDocumentBuilder()
                override fun setAttribute(name: String?, value: Any?) {
                    throw IllegalArgumentException("Unsupported attribute: $name")
                }
                override fun getAttribute(name: String?): Any = delegate.getAttribute(name)
                override fun setFeature(name: String?, value: Boolean) {
                    throw ParserConfigurationException("Unsupported feature: $name")
                }
                override fun getFeature(name: String?): Boolean = false
            }
        }
        val harmonyLikeTf = {
            val delegate = TransformerFactory.newInstance()
            object : TransformerFactory() {
                override fun newTransformer(source: Source?): Transformer = delegate.newTransformer(source)
                override fun newTransformer(): Transformer = delegate.newTransformer()
                override fun newTemplates(source: Source?): Templates = delegate.newTemplates(source)
                override fun getAssociatedStylesheet(source: Source?, media: String?, title: String?, charset: String?): Source =
                    delegate.getAssociatedStylesheet(source, media, title, charset)
                override fun setURIResolver(resolver: URIResolver?) { delegate.uriResolver = resolver }
                override fun getURIResolver(): URIResolver = delegate.uriResolver
                override fun setFeature(name: String?, value: Boolean) {
                    throw TransformerConfigurationException("Unsupported feature: $name")
                }
                override fun getFeature(name: String?): Boolean = false
                override fun setAttribute(name: String?, value: Any?) {
                    throw IllegalArgumentException("Unsupported attribute: $name")
                }
                override fun getAttribute(name: String?): Any = delegate.getAttribute(name)
                override fun setErrorListener(listener: ErrorListener?) { delegate.errorListener = listener }
                override fun getErrorListener(): ErrorListener = delegate.errorListener
            }
        }

        // Valid XML succeeds even when all Xerces/JAXP features throw
        val ok = tool.executeWithFactories(
            ToolExecutionRequest("<root><a>1</a></root>"),
            documentBuilderFactoryProvider = harmonyLikeDbf,
            transformerFactoryProvider = harmonyLikeTf
        ) as ToolExecutionResult.TextOutput
        assertTrue(ok.text.contains("<root>"))
        assertTrue(ok.text.contains("<a>1</a>"))

        // DOCTYPE and ENTITY declarations are rejected even without disallow-doctype-decl
        for (payload in listOf(
            "<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]><root>&xxe;</root>",
            "<!doctype root><root/>",
            "<!ENTITY foo \"bar\"><root/>"
        )) {
            val err = tool.executeWithFactories(
                ToolExecutionRequest(payload),
                documentBuilderFactoryProvider = harmonyLikeDbf,
                transformerFactoryProvider = harmonyLikeTf
            ) as ToolExecutionResult.Error
            assertEquals("DOCTYPE declarations are not allowed for security", err.message)
        }

        // Comments and CDATA containing literal <!DOCTYPE or <!ENTITY text are allowed
        val withCommentAndCdata = tool.executeWithFactories(
            ToolExecutionRequest("<root><!-- <!DOCTYPE ignored> --><msg><![CDATA[<!ENTITY safe>]]></msg></root>"),
            documentBuilderFactoryProvider = harmonyLikeDbf,
            transformerFactoryProvider = harmonyLikeTf
        )
        assertTrue(withCommentAndCdata is ToolExecutionResult.TextOutput)
    }
}
