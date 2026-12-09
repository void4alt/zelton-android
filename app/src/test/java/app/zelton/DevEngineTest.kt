package app.zelton

import app.zelton.tools.engine.ColorEngine
import app.zelton.tools.engine.EncodeEngine
import app.zelton.tools.engine.HashEngine
import app.zelton.tools.engine.JwtEngine
import app.zelton.tools.engine.PasswordEngine
import app.zelton.tools.engine.RegexEngine
import app.zelton.tools.engine.SqlFormatter
import app.zelton.tools.engine.TimeEngine
import app.zelton.tools.engine.UuidEngine
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Base64
import kotlin.random.Random

class DevEngineTest {

    @Test
    fun base64RoundTrip() {
        val encoded = EncodeEngine.base64Encode("hello world")
        assertThat(encoded).isEqualTo("aGVsbG8gd29ybGQ=")
        assertThat(EncodeEngine.base64Decode(encoded).getOrThrow()).isEqualTo("hello world")
    }

    @Test
    fun base64UrlDecodeSupported() {
        val raw = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"a\":1}".toByteArray())
        assertThat(EncodeEngine.base64Decode(raw).getOrThrow()).isEqualTo("{\"a\":1}")
    }

    @Test
    fun urlEncodingRoundTrip() {
        val encoded = EncodeEngine.urlEncode("a b&c=d")
        assertThat(encoded).contains("a+b")
        assertThat(EncodeEngine.urlDecode(encoded).getOrThrow()).isEqualTo("a b&c=d")
    }

    @Test
    fun hashesKnownVectors() {
        assertThat(HashEngine.hash("abc", "MD5")).isEqualTo("900150983cd24fb0d6963f7d28e17f72")
        assertThat(HashEngine.hash("abc", "SHA-256")).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
        assertThat(HashEngine.hash("abc", "SHA-1")).isEqualTo("a9993e364706816aba3e25717850c26c9cd0d89d")
    }

    @Test
    fun decodesJwt() {
        val header = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".toByteArray())
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"sub\":\"1234\",\"exp\":9999999999,\"iat\":1000}".toByteArray())
        val token = header + "." + payload + ".signature"
        val decoded = JwtEngine.decode(token).getOrThrow()
        assertThat(decoded.header).contains("HS256")
        assertThat(decoded.expiresAt).isEqualTo(9999999999L)
        assertThat(decoded.subject).isEqualTo("1234")
    }

    @Test
    fun rejectsMalformedJwt() {
        assertThat(JwtEngine.decode("only.two").isFailure).isTrue()
    }

    @Test
    fun generatesUuidVariants() {
        val v4 = UuidEngine.v4()
        assertThat(v4).matches("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
        val v7 = UuidEngine.v7(Random(1), 1_700_000_000_000L)
        assertThat(v7).matches("[0-9a-f]{8}-[0-9a-f]{4}-7[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
        assertThat(UuidEngine.v4List(3)).hasSize(3)
    }

    @Test
    fun regexEngineReturnsMatchesAndGroups() {
        val result = RegexEngine.run("(\\w+)@(\\w+)", "a@b c@d", ignoreCase = false, multiline = false, dotAll = false, replacement = null)
        assertThat(result.error).isNull()
        assertThat(result.matches).hasSize(2)
        assertThat(result.matches[0].groups[0]).isEqualTo("a")
    }

    @Test
    fun regexEngineReportsBadPatterns() {
        val result = RegexEngine.run("(", "test", false, false, false, null)
        assertThat(result.error).isNotNull()
    }

    @Test
    fun parsesTimestamps() {
        val zone = ZoneId.of("UTC")
        val info = TimeEngine.parse("0", zone)!!
        assertThat(info.epochSeconds).isEqualTo(0)
        val iso = TimeEngine.parse("2024-01-01T00:00:00Z", zone)!!
        assertThat(iso.epochSeconds).isEqualTo(Instant.parse("2024-01-01T00:00:00Z").epochSecond)
    }

    @Test
    fun convertsColors() {
        val c = ColorEngine.parse("#8B5CF6")!!
        assertThat(c.red).isEqualTo(139)
        assertThat(c.hex).isEqualTo("#8B5CF6")
        assertThat(c.rgb).isEqualTo("rgb(139, 92, 246)")
        val short = ColorEngine.parse("#fff")!!
        assertThat(short.hex).isEqualTo("#FFFFFF")
    }

    @Test
    fun formatsSqlKeywords() {
        val formatted = SqlFormatter.format("select a, b from t where a = 1 order by b")
        assertThat(formatted).contains("SELECT")
        assertThat(formatted).contains("FROM")
        assertThat(formatted).contains("WHERE")
    }

    @Test
    fun generatesPasswordsWithExpectedLengthAndEntropy() {
        val result = PasswordEngine.generate(24, true, true, true, true, true, Random(7))
        assertThat(result.password).hasLength(24)
        assertThat(result.entropyBits).isGreaterThan(100.0)
        assertThat(result.password).doesNotContain("l")
        assertThat(PasswordEngine.strengthLabel(95.0)).isEqualTo("Excellent")
    }
}
