package app.zelton.tools.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrEngine {

    fun generate(content: String, sizePx: Int = 1024, foreground: Int = Color.BLACK, background: Int = Color.WHITE): Bitmap {
        require(content.isNotBlank()) { "Content is empty" }
        val size = sizePx.coerceIn(128, 2048)
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix.get(x, y)) foreground else background
            }
        }
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return bitmap
    }

    enum class PayloadType(val label: String) {
        TEXT("Text"), URL("URL"), WIFI("Wi-Fi"), EMAIL("Email"), PHONE("Phone"), SMS("SMS"), VCARD("Contact")
    }

    fun buildPayload(type: PayloadType, fields: Map<String, String>): String = when (type) {
        PayloadType.TEXT, PayloadType.URL -> fields["value"] ?: ""
        PayloadType.WIFI -> {
            val ssid = escape(fields["ssid"] ?: "")
            val password = escape(fields["password"] ?: "")
            val security = fields["security"] ?: "WPA"
            "WIFI:T:$security;S:$ssid;" + (if (password.isEmpty()) "" else "P:$password;") + ";"
        }
        PayloadType.EMAIL -> {
            val to = fields["to"] ?: ""
            val subject = fields["subject"] ?: ""
            val body = fields["body"] ?: ""
            "mailto:$to?subject=${urlEncode(subject)}&body=${urlEncode(body)}"
        }
        PayloadType.PHONE -> "tel:${fields["phone"] ?: ""}"
        PayloadType.SMS -> {
            val number = fields["phone"] ?: ""
            val message = fields["message"] ?: ""
            "smsto:$number:$message"
        }
        PayloadType.VCARD -> {
            val name = fields["name"] ?: ""
            val phone = fields["phone"] ?: ""
            val email = fields["email"] ?: ""
            val org = fields["org"] ?: ""
            buildString {
                append("BEGIN:VCARD\nVERSION:3.0\n")
                append("FN:$name\n")
                if (phone.isNotBlank()) append("TEL:$phone\n")
                if (email.isNotBlank()) append("EMAIL:$email\n")
                if (org.isNotBlank()) append("ORG:$org\n")
                append("END:VCARD")
            }
        }
    }

    private fun escape(value: String): String = value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")

    private fun urlEncode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")
}
