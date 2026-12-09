package app.zelton.tools.media

data class GifFrame(val pixels: IntArray, val width: Int, val height: Int, val delayCentis: Int = 8)

object GifEncoder {

    private const val PALETTE_SIZE = 256
    private const val COLOR_STEPS = 6
    private val levels = IntArray(COLOR_STEPS) { (it * 255 / (COLOR_STEPS - 1)) }

    fun encode(frames: List<GifFrame>, loop: Boolean = true): ByteArray {
        require(frames.isNotEmpty()) { "No frames" }
        val width = frames.first().width
        val height = frames.first().height
        val out = java.io.ByteArrayOutputStream()
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(out, width)
        writeShort(out, height)
        out.write(0xF7)
        out.write(0)
        out.write(0)
        buildPalette().forEach { out.write(it.toInt()) }
        if (loop) {
            out.write(0x21); out.write(0xFF); out.write(0x0B)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(0x03); out.write(0x01)
            writeShort(out, 0)
            out.write(0)
        }
        frames.forEach { frame ->
            out.write(0x21); out.write(0xF9); out.write(0x04)
            out.write(0x04)
            writeShort(out, frame.delayCentis.coerceIn(2, 1000))
            out.write(0); out.write(0)
            out.write(0x2C)
            writeShort(out, 0); writeShort(out, 0)
            writeShort(out, frame.width); writeShort(out, frame.height)
            out.write(0)
            val indices = ByteArray(frame.width * frame.height) { i -> quantize(frame.pixels.getOrElse(i) { 0 }).toByte() }
            out.write(8)
            lzwCompress(indices).let { blocks ->
                var offset = 0
                while (offset < blocks.size) {
                    val len = (blocks.size - offset).coerceAtMost(255)
                    out.write(len)
                    out.write(blocks, offset, len)
                    offset += len
                }
                out.write(0)
            }
        }
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun buildPalette(): ByteArray {
        val palette = ByteArray(PALETTE_SIZE * 3)
        var index = 0
        for (r in 0 until COLOR_STEPS) {
            for (g in 0 until COLOR_STEPS) {
                for (b in 0 until COLOR_STEPS) {
                    palette[index * 3] = levels[r].toByte()
                    palette[index * 3 + 1] = levels[g].toByte()
                    palette[index * 3 + 2] = levels[b].toByte()
                    index++
                }
            }
        }
        while (index < PALETTE_SIZE) {
            palette[index * 3] = 0
            palette[index * 3 + 1] = 0
            palette[index * 3 + 2] = 0
            index++
        }
        return palette
    }

    fun quantize(color: Int): Int {
        val r = ((color shr 16) and 0xFF) * (COLOR_STEPS - 1) / 255
        val g = ((color shr 8) and 0xFF) * (COLOR_STEPS - 1) / 255
        val b = (color and 0xFF) * (COLOR_STEPS - 1) / 255
        return r * COLOR_STEPS * COLOR_STEPS + g * COLOR_STEPS + b
    }

    private fun lzwCompress(indices: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        var bitBuffer = 0
        var bitCount = 0
        var codeWidth = 9
        val clearCode = 1 shl 8
        val endCode = clearCode + 1
        var nextCode = endCode + 1
        var dict = HashMap<Int, Int>(4096)

        fun emit(code: Int) {
            bitBuffer = bitBuffer or (code shl bitCount)
            bitCount += codeWidth
            while (bitCount >= 8) {
                out.write(bitBuffer and 0xFF)
                bitBuffer = bitBuffer ushr 8
                bitCount -= 8
            }
        }

        fun resetDict() {
            dict = HashMap(4096)
            nextCode = endCode + 1
            codeWidth = 9
        }

        emit(clearCode)
        if (indices.isNotEmpty()) {
            var prefix = indices[0].toInt() and 0xFF
            for (i in 1 until indices.size) {
                val next = indices[i].toInt() and 0xFF
                val key = (prefix shl 8) or next
                val existing = dict[key]
                if (existing != null) {
                    prefix = existing
                } else {
                    emit(prefix)
                    if (nextCode < 4096) {
                        dict[key] = nextCode
                        nextCode++
                        if (nextCode > (1 shl codeWidth) && codeWidth < 12) codeWidth++
                    } else {
                        emit(clearCode)
                        resetDict()
                    }
                    prefix = next
                }
            }
            emit(prefix)
        }
        emit(endCode)
        if (bitCount > 0) out.write(bitBuffer and 0xFF)
        return out.toByteArray()
    }

    private fun writeShort(out: java.io.ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }
}
