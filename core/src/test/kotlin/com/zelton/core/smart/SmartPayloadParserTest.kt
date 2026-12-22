package com.zelton.core.smart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPayloadParserTest {

    @Test
    fun parsesHttpsAndHttpUrlsWithTrimAndCaseNormalization() {
        val httpsResult = SmartPayloadParser.parse("  HTTPS://Docs.Example.COM/v1/guide?ref=qr#top  ")
        assertTrue(httpsResult is SmartPayloadParser.ParsedPayload.Url)
        val url = httpsResult as SmartPayloadParser.ParsedPayload.Url
        assertEquals("HTTPS://Docs.Example.COM/v1/guide?ref=qr#top", url.url)
        assertEquals("https://docs.example.com/v1/guide?ref=qr#top", url.normalizedUrl)
        assertEquals("https", url.scheme)
        assertEquals("docs.example.com", url.host)
        assertTrue(url.isHttps)
        assertEquals("/v1/guide?ref=qr#top", url.pathAndQuery)

        val httpResult = SmartPayloadParser.parse("http://localhost:8080/health")
        assertTrue(httpResult is SmartPayloadParser.ParsedPayload.Url)
        val httpUrl = httpResult as SmartPayloadParser.ParsedPayload.Url
        assertEquals("http", httpUrl.scheme)
        assertEquals("localhost", httpUrl.host)
        assertFalse(httpUrl.isHttps)
        assertEquals("/health", httpUrl.pathAndQuery)
        assertEquals("http://localhost:8080/health", httpUrl.normalizedUrl)
    }

    @Test
    fun parsesBareWwwUrlAndNormalizesToHttps() {
        val result = SmartPayloadParser.parse("www.zelton.dev/tools?tab=smart")
        assertTrue(result is SmartPayloadParser.ParsedPayload.Url)
        val url = result as SmartPayloadParser.ParsedPayload.Url
        assertEquals("www.zelton.dev/tools?tab=smart", url.url)
        assertEquals("https://www.zelton.dev/tools?tab=smart", url.normalizedUrl)
        assertEquals("https", url.scheme)
        assertEquals("www.zelton.dev", url.host)
        assertTrue(url.isHttps)
        assertEquals("/tools?tab=smart", url.pathAndQuery)
    }

    @Test
    fun parsesWifiPayloadWithEscapedSemicolonsColonsAndBackslashes() {
        val raw = """WIFI:T:WPA;S:Lab\;Net\:1\\;P:sec\;ret\:pass\\123;H:true;;"""
        val result = SmartPayloadParser.parse(raw)
        assertTrue(result is SmartPayloadParser.ParsedPayload.Wifi)
        val wifi = result as SmartPayloadParser.ParsedPayload.Wifi
        assertEquals("Lab;Net:1\\", wifi.ssid)
        assertEquals("sec;ret:pass\\123", wifi.password)
        assertEquals("WPA", wifi.security)
        assertTrue(wifi.hidden)
        assertEquals(raw, wifi.raw)

        val openWifi = SmartPayloadParser.parse("WIFI:T:nopass;S:GuestCafe;;")
        assertTrue(openWifi is SmartPayloadParser.ParsedPayload.Wifi)
        val open = openWifi as SmartPayloadParser.ParsedPayload.Wifi
        assertEquals("GuestCafe", open.ssid)
        assertEquals("", open.password)
        assertEquals("nopass", open.security)
        assertFalse(open.hidden)
    }

    @Test
    fun parsesMailtoAndPlainEmailPayloads() {
        val mailtoRaw = "mailto:support@zelton.dev?subject=Bug%20Report&body=Steps%20to%20reproduce"
        val mailtoResult = SmartPayloadParser.parse(mailtoRaw)
        assertTrue(mailtoResult is SmartPayloadParser.ParsedPayload.Email)
        val mailto = mailtoResult as SmartPayloadParser.ParsedPayload.Email
        assertEquals("support@zelton.dev", mailto.address)
        assertEquals("Bug Report", mailto.subject)
        assertEquals("Steps to reproduce", mailto.body)
        assertEquals(mailtoRaw, mailto.raw)

        val plainResult = SmartPayloadParser.parse("  alice.smith+work@example.co.uk  ")
        assertTrue(plainResult is SmartPayloadParser.ParsedPayload.Email)
        val plain = plainResult as SmartPayloadParser.ParsedPayload.Email
        assertEquals("alice.smith+work@example.co.uk", plain.address)
        assertEquals("", plain.subject)
        assertEquals("", plain.body)
    }

    @Test
    fun parsesTelAndPlainE164OrTenDigitPhoneNumbers() {
        val telResult = SmartPayloadParser.parse("tel:+1-555-867-5309")
        assertTrue(telResult is SmartPayloadParser.ParsedPayload.Phone)
        val tel = telResult as SmartPayloadParser.ParsedPayload.Phone
        assertEquals("+1-555-867-5309", tel.number)
        assertEquals("tel:+1-555-867-5309", tel.raw)

        val e164Result = SmartPayloadParser.parse("+919876543210")
        assertTrue(e164Result is SmartPayloadParser.ParsedPayload.Phone)
        assertEquals("+919876543210", (e164Result as SmartPayloadParser.ParsedPayload.Phone).number)

        val formattedResult = SmartPayloadParser.parse("(555) 234-5678")
        assertTrue(formattedResult is SmartPayloadParser.ParsedPayload.Phone)
        assertEquals("(555) 234-5678", (formattedResult as SmartPayloadParser.ParsedPayload.Phone).number)

        val shortDigits = SmartPayloadParser.parse("12345")
        assertTrue(shortDigits is SmartPayloadParser.ParsedPayload.PlainText)
    }

    @Test
    fun parsesSmstoAndSmsPayloads() {
        val smstoResult = SmartPayloadParser.parse("SMSTO:+15550001111:Meet at 5:30 PM")
        assertTrue(smstoResult is SmartPayloadParser.ParsedPayload.Sms)
        val smsto = smstoResult as SmartPayloadParser.ParsedPayload.Sms
        assertEquals("+15550001111", smsto.number)
        assertEquals("Meet at 5:30 PM", smsto.message)

        val lowerSmsto = SmartPayloadParser.parse("smsto:5551234567")
        assertTrue(lowerSmsto is SmartPayloadParser.ParsedPayload.Sms)
        assertEquals("5551234567", (lowerSmsto as SmartPayloadParser.ParsedPayload.Sms).number)
        assertEquals("", lowerSmsto.message)

        val smsUriResult = SmartPayloadParser.parse("sms:+15559998888?body=Hello%20World")
        assertTrue(smsUriResult is SmartPayloadParser.ParsedPayload.Sms)
        val smsUri = smsUriResult as SmartPayloadParser.ParsedPayload.Sms
        assertEquals("+15559998888", smsUri.number)
        assertEquals("Hello World", smsUri.message)
    }

    @Test
    fun parsesGeoPayloadsWithAndWithoutLabel() {
        val geoWithLabel = SmartPayloadParser.parse("geo:37.7749,-122.4194?q=San%20Francisco%20HQ")
        assertTrue(geoWithLabel is SmartPayloadParser.ParsedPayload.Geo)
        val geo1 = geoWithLabel as SmartPayloadParser.ParsedPayload.Geo
        assertEquals(37.7749, geo1.latitude, 0.0001)
        assertEquals(-122.4194, geo1.longitude, 0.0001)
        assertEquals("San Francisco HQ", geo1.label)

        val geoPlain = SmartPayloadParser.parse("geo:-33.8688,151.2093")
        assertTrue(geoPlain is SmartPayloadParser.ParsedPayload.Geo)
        val geo2 = geoPlain as SmartPayloadParser.ParsedPayload.Geo
        assertEquals(-33.8688, geo2.latitude, 0.0001)
        assertEquals(151.2093, geo2.longitude, 0.0001)
        assertEquals("", geo2.label)

        val invalidGeo = SmartPayloadParser.parse("geo:999.0,10.0")
        assertTrue(invalidGeo is SmartPayloadParser.ParsedPayload.PlainText)
    }

    @Test
    fun parsesUpiPayloadWithQueryDecoding() {
        val raw = "upi://pay?pa=merchant%40okicici&pn=Zelton%20Tools%20LLP&am=499.50&cu=INR&tn=Pro%20Upgrade%20%2B%20Tax"
        val result = SmartPayloadParser.parse(raw)
        assertTrue(result is SmartPayloadParser.ParsedPayload.Upi)
        val upi = result as SmartPayloadParser.ParsedPayload.Upi
        assertEquals("merchant@okicici", upi.vpa)
        assertEquals("Zelton Tools LLP", upi.payeeName)
        assertEquals("499.50", upi.amount)
        assertEquals("INR", upi.currency)
        assertEquals("Pro Upgrade + Tax", upi.note)
        assertEquals(raw, upi.raw)
    }

    @Test
    fun parsesVCardPayloadIncludingFoldedLinesAndEscapes() {
        val raw = """
            BEGIN:VCARD
            VERSION:3.0
            FN:Ada Lovelace
            ORG:Analytical Engines\, Ltd;Research
            TEL;TYPE=CELL:+44 20 7946 0958
            EMAIL;TYPE=WORK:ada@engines.example
            URL:https://engines.example/ada
            END:VCARD
        """.trimIndent()
        val result = SmartPayloadParser.parse(raw)
        assertTrue(result is SmartPayloadParser.ParsedPayload.VCard)
        val card = result as SmartPayloadParser.ParsedPayload.VCard
        assertEquals("Ada Lovelace", card.fullName)
        assertEquals("Analytical Engines, Ltd, Research", card.org)
        assertEquals("+44 20 7946 0958", card.phone)
        assertEquals("ada@engines.example", card.email)
        assertEquals("https://engines.example/ada", card.url)
        assertEquals(raw, card.raw)
    }

    @Test
    fun parsesValidJsonObjectAndArrayWithPrettyFormattingAndFallsBackOnInvalidJson() {
        val objRaw = """{"app":"Zelton","count":2,"tags":["qr","smart"]}"""
        val objResult = SmartPayloadParser.parse(objRaw)
        assertTrue(objResult is SmartPayloadParser.ParsedPayload.JsonPayload)
        val jsonObj = objResult as SmartPayloadParser.ParsedPayload.JsonPayload
        assertEquals("3 keys", jsonObj.itemCountSummary)
        assertEquals(
            """
            {
              "app": "Zelton",
              "count": 2,
              "tags": [
                "qr",
                "smart"
              ]
            }
            """.trimIndent(),
            jsonObj.prettyPreview
        )

        val arrResult = SmartPayloadParser.parse("""[1, true, null, {"ok": false}]""")
        assertTrue(arrResult is SmartPayloadParser.ParsedPayload.JsonPayload)
        assertEquals("4 items", (arrResult as SmartPayloadParser.ParsedPayload.JsonPayload).itemCountSummary)

        val invalidResult = SmartPayloadParser.parse("""{"broken": [1, 2,}""")
        assertTrue(invalidResult is SmartPayloadParser.ParsedPayload.PlainText)
    }

    @Test
    fun parsesPlainTextWithAccurateCharAndLineCounts() {
        val result = SmartPayloadParser.parse("  line one\nline two\nline three  ")
        assertTrue(result is SmartPayloadParser.ParsedPayload.PlainText)
        val plain = result as SmartPayloadParser.ParsedPayload.PlainText
        assertEquals("line one\nline two\nline three", plain.text)
        assertEquals(28, plain.charCount)
        assertEquals(3, plain.lineCount)

        val empty = SmartPayloadParser.parse("   ")
        assertTrue(empty is SmartPayloadParser.ParsedPayload.PlainText)
        val emptyPlain = empty as SmartPayloadParser.ParsedPayload.PlainText
        assertEquals("", emptyPlain.text)
        assertEquals(0, emptyPlain.charCount)
        assertEquals(0, emptyPlain.lineCount)
    }

    @Test
    fun extractUrlsFindsDistinctCleanUrlsFromMultiLineToolOutput() {
        val output = """
            Fetched endpoints:
            - Primary: https://api.zelton.dev/v1/status?ok=true,
            - Mirror: (http://mirror.zelton.dev/builds).
            - Docs: www.zelton.dev/docs!
            - Wiki: (https://en.wikipedia.org/wiki/Kotlin_(programming_language)).
            - Duplicate normalized: HTTPS://API.ZELTON.DEV/v1/status?ok=true;
            - Email should not match www: admin@www.zelton.dev
        """.trimIndent()

        val urls = SmartPayloadParser.extractUrls(output)
        assertEquals(4, urls.size)
        assertEquals("https://api.zelton.dev/v1/status?ok=true", urls[0].normalizedUrl)
        assertEquals("http://mirror.zelton.dev/builds", urls[1].normalizedUrl)
        assertEquals("https://www.zelton.dev/docs", urls[2].normalizedUrl)
        assertEquals("https://en.wikipedia.org/wiki/Kotlin_(programming_language)", urls[3].normalizedUrl)
    }
}
