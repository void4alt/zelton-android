package com.zelton.core.media

import android.graphics.Bitmap
import android.graphics.Color
import com.zelton.core.rust.ZeltonNativeBridge
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * Self-contained GIF89a animated encoder and frame decoder supporting API 26+
 * with Floyd-Steinberg error-diffusion dithering, configurable looping,
 * boomerang sequencing, and disposal method 2.
 */
object GifCodec {
    private const val MAX_GIF_DIMENSION = 4096
    private const val MAX_GIF_PIXELS = 16_777_216L
    private const val MAX_TOTAL_DECODED_PIXELS = 32_000_000L

    /**
     * Builds a smooth forward-then-reverse frame list without duplicating
     * the first or last turning frames when [frames] has 3 or more entries.
     */
    fun buildBoomerangFrames(frames: List<Bitmap>): List<Bitmap> =
        if (frames.size <= 2) frames else frames + frames.drop(1).dropLast(1).reversed()

    /**
     * Encodes [frames] as an animated GIF89a stream.
     *
     * @param loopCount 0 = infinite loop, 1 = play once (omits Netscape loop extension), N > 1 = N total plays.
     */
    @JvmOverloads
    fun encodeAnimatedGif(
        frames: List<Bitmap>,
        delayCentiseconds: Int,
        out: OutputStream,
        dither: Boolean = true,
        loopCount: Int = 0
    ) {
        if (frames.isEmpty()) throw IllegalArgumentException("No frames to encode")
        val w = frames.first().width
        val h = frames.first().height
        require(w in 1..65535 && h in 1..65535) { "Invalid GIF dimensions: ${w}x${h}" }
        require(w.toLong() * h.toLong() <= MAX_GIF_PIXELS) { "GIF dimensions exceed maximum pixel limit: ${w}x${h}" }

        // Header
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShortLE(out, w)
        writeShortLE(out, h)
        // Global Color Table Flag=1, Color Res=7, Sort=0, GCT Size=7 (256 colors)
        out.write(0xF7)
        out.write(0) // bg index
        out.write(0) // pixel aspect ratio

        // 256-color palette: 216 (6x6x6 RGB cube) + 40 grayscale
        val palette = IntArray(256)
        var pIdx = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    palette[pIdx++] = Color.rgb(r * 51, g * 51, b * 51)
                }
            }
        }
        for (i in 0 until 40) {
            val v = (i * 255) / 39
            palette[pIdx++] = Color.rgb(v, v, v)
        }
        for (c in palette) {
            out.write(Color.red(c))
            out.write(Color.green(c))
            out.write(Color.blue(c))
        }

        // Netscape 2.0 looping extension (omitted for play-once loopCount == 1)
        if (loopCount != 1) {
            val repeatValue = if (loopCount <= 0) 0 else (loopCount - 1).coerceAtMost(65535)
            out.write(0x21)
            out.write(0xFF)
            out.write(11)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(3)
            out.write(1)
            writeShortLE(out, repeatValue)
            out.write(0)
        }

        val pixels = IntArray(w * h)
        for (rawFrame in frames) {
            val frame = if (rawFrame.width == w && rawFrame.height == h) rawFrame
            else Bitmap.createScaledBitmap(rawFrame, w, h, true)

            val nativeQuantized = try {
                frame.getPixels(pixels, 0, w, 0, 0, w, h)
                ZeltonNativeBridge.quantizeAndDitherFrame(pixels, w, h, 256, dither)
            } finally {
                if (frame !== rawFrame && !frame.isRecycled) frame.recycle()
            }

            // Graphic Control Extension (disposal method 2 = 0x08 restore to background)
            out.write(0x21)
            out.write(0xF9)
            out.write(4)
            out.write(0x08)
            writeShortLE(out, delayCentiseconds.coerceIn(2, 500))
            out.write(0) // transparent index
            out.write(0)

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0)
            writeShortLE(out, 0)
            writeShortLE(out, w)
            writeShortLE(out, h)

            if (nativeQuantized != null && nativeQuantized.size == 768 + w * h) {
                out.write(0x87) // Local Color Table Flag=1, Size=7 (256 colors)
                out.write(nativeQuantized, 0, 768)
                writeLzwData(out, nativeQuantized.copyOfRange(768, nativeQuantized.size), 8)
            } else {
                out.write(0) // use global color table
                val indices = if (dither) quantizeFloydSteinberg(pixels, w, h) else quantizeNearest(pixels)
                writeLzwData(out, indices, 8)
            }
        }

        out.write(0x3B) // Trailer
    }

    private fun quantizeNearest(pixels: IntArray): ByteArray =
        ByteArray(pixels.size) { idx ->
            val c = pixels[idx]
            val r = (Color.red(c) + 25) / 51
            val g = (Color.green(c) + 25) / 51
            val b = (Color.blue(c) + 25) / 51
            (r.coerceIn(0, 5) * 36 + g.coerceIn(0, 5) * 6 + b.coerceIn(0, 5)).toByte()
        }

    private fun quantizeFloydSteinberg(pixels: IntArray, w: Int, h: Int): ByteArray {
        val out = ByteArray(pixels.size)
        var curErrR = FloatArray(w + 2)
        var curErrG = FloatArray(w + 2)
        var curErrB = FloatArray(w + 2)
        var nextErrR = FloatArray(w + 2)
        var nextErrG = FloatArray(w + 2)
        var nextErrB = FloatArray(w + 2)

        for (y in 0 until h) {
            nextErrR.fill(0f)
            nextErrG.fill(0f)
            nextErrB.fill(0f)
            val rowOffset = y * w
            for (x in 0 until w) {
                val c = pixels[rowOffset + x]
                val r = (Color.red(c) + curErrR[x + 1]).roundToInt().coerceIn(0, 255)
                val g = (Color.green(c) + curErrG[x + 1]).roundToInt().coerceIn(0, 255)
                val b = (Color.blue(c) + curErrB[x + 1]).roundToInt().coerceIn(0, 255)

                val ri = ((r + 25) / 51).coerceIn(0, 5)
                val gi = ((g + 25) / 51).coerceIn(0, 5)
                val bi = ((b + 25) / 51).coerceIn(0, 5)
                out[rowOffset + x] = (ri * 36 + gi * 6 + bi).toByte()

                val er = (r - ri * 51).toFloat()
                val eg = (g - gi * 51).toFloat()
                val eb = (b - bi * 51).toFloat()

                curErrR[x + 2] += er * (7f / 16f)
                curErrG[x + 2] += eg * (7f / 16f)
                curErrB[x + 2] += eb * (7f / 16f)

                nextErrR[x] += er * (3f / 16f)
                nextErrG[x] += eg * (3f / 16f)
                nextErrB[x] += eb * (3f / 16f)

                nextErrR[x + 1] += er * (5f / 16f)
                nextErrG[x + 1] += eg * (5f / 16f)
                nextErrB[x + 1] += eb * (5f / 16f)

                nextErrR[x + 2] += er * (1f / 16f)
                nextErrG[x + 2] += eg * (1f / 16f)
                nextErrB[x + 2] += eb * (1f / 16f)
            }
            val tmpR = curErrR; curErrR = nextErrR; nextErrR = tmpR
            val tmpG = curErrG; curErrG = nextErrG; nextErrG = tmpG
            val tmpB = curErrB; curErrB = nextErrB; nextErrB = tmpB
        }
        return out
    }

    private fun writeLzwData(out: OutputStream, indices: ByteArray, minCodeSize: Int) {
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1

        val bitStream = BitWriter()
        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        val dict = HashMap<Long, Int>(4096)

        fun resetDict() {
            dict.clear()
            codeSize = minCodeSize + 1
            nextCode = eoiCode + 1
        }

        bitStream.write(clearCode, codeSize)
        resetDict()

        if (indices.isNotEmpty()) {
            var prefix = indices[0].toInt() and 0xFF
            for (i in 1 until indices.size) {
                val k = indices[i].toInt() and 0xFF
                val key = (prefix.toLong() shl 8) or k.toLong()
                val existing = dict[key]
                if (existing != null) {
                    prefix = existing
                } else {
                    bitStream.write(prefix, codeSize)
                    if (nextCode < 4096) {
                        dict[key] = nextCode++
                        if (nextCode > (1 shl codeSize) && codeSize < 12) {
                            codeSize++
                        }
                    } else {
                        bitStream.write(clearCode, codeSize)
                        resetDict()
                    }
                    prefix = k
                }
            }
            bitStream.write(prefix, codeSize)
        }
        bitStream.write(eoiCode, codeSize)
        val lzwBytes = bitStream.finish()

        var offset = 0
        while (offset < lzwBytes.size) {
            val chunk = minOf(255, lzwBytes.size - offset)
            out.write(chunk)
            out.write(lzwBytes, offset, chunk)
            offset += chunk
        }
        out.write(0)
    }

    private class BitWriter {
        private val bytes = ByteArrayOutputStream()
        private var acc = 0
        private var bits = 0

        fun write(code: Int, width: Int) {
            acc = acc or (code shl bits)
            bits += width
            while (bits >= 8) {
                bytes.write(acc and 0xFF)
                acc = acc ushr 8
                bits -= 8
            }
        }

        fun finish(): ByteArray {
            if (bits > 0) bytes.write(acc and 0xFF)
            return bytes.toByteArray()
        }
    }

    private fun writeShortLE(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    private fun requireAvailable(data: ByteArray, pos: Int, needed: Int, context: String) {
        if (needed < 0 || pos < 0 || pos > data.size - needed) {
            throw IllegalArgumentException("Truncated GIF while reading $context")
        }
    }

    // --- GIF89a Frame Decoder ---
    fun decodeGifFrames(data: ByteArray, maxFrames: Int = 30): List<Bitmap> {
        if (maxFrames <= 0) return emptyList()
        if (data.size < 14) throw IllegalArgumentException("Not a valid GIF file")
        val header = String(data, 0, 6, Charsets.US_ASCII)
        if (!header.startsWith("GIF8")) throw IllegalArgumentException("Invalid GIF header")
        var pos = 6
        requireAvailable(data, pos, 7, "logical screen descriptor")
        val screenW = readShortLE(data, pos); pos += 2
        val screenH = readShortLE(data, pos); pos += 2
        if (screenW !in 1..MAX_GIF_DIMENSION || screenH !in 1..MAX_GIF_DIMENSION ||
            screenW.toLong() * screenH.toLong() > MAX_GIF_PIXELS
        ) {
            throw IllegalArgumentException("GIF canvas dimensions out of bounds: ${screenW}x${screenH}")
        }
        val packed = data[pos++].toInt() and 0xFF
        pos += 2 // bg + aspect
        val hasGct = (packed and 0x80) != 0
        val gctSize = 1 shl ((packed and 0x07) + 1)
        val gct = if (hasGct) {
            requireAvailable(data, pos, gctSize * 3, "global color table")
            IntArray(gctSize) {
                val r = data[pos++].toInt() and 0xFF
                val g = data[pos++].toInt() and 0xFF
                val b = data[pos++].toInt() and 0xFF
                Color.rgb(r, g, b)
            }
        } else IntArray(0)

        val frames = mutableListOf<Bitmap>()
        val canvasPixels = IntArray(screenW * screenH)
        var totalDecodedPixels = 0L
        val framePixels = screenW.toLong() * screenH.toLong()
        var transparentIdx = -1
        var disposalMethod = 0

        try {
            while (pos < data.size && frames.size < maxFrames) {
                when (data[pos++].toInt() and 0xFF) {
                    0x3B -> break // Trailer
                    0x21 -> {
                        requireAvailable(data, pos, 1, "extension label")
                        val label = data[pos++].toInt() and 0xFF
                        if (label == 0xF9) {
                            requireAvailable(data, pos, 1, "graphic control extension size")
                            val blockSize = data[pos++].toInt() and 0xFF
                            requireAvailable(data, pos, blockSize, "graphic control extension")
                            if (blockSize == 4) {
                                val gcePacked = data[pos].toInt() and 0xFF
                                disposalMethod = (gcePacked ushr 2) and 0x07
                                val hasTrans = (gcePacked and 0x01) != 0
                                transparentIdx = if (hasTrans) (data[pos + 3].toInt() and 0xFF) else -1
                            }
                            pos += blockSize
                            while (pos < data.size) {
                                val sz = data[pos++].toInt() and 0xFF
                                if (sz == 0) break
                                requireAvailable(data, pos, sz, "graphic control sub-block")
                                pos += sz
                            }
                        } else {
                            while (pos < data.size) {
                                val sz = data[pos++].toInt() and 0xFF
                                if (sz == 0) break
                                requireAvailable(data, pos, sz, "extension sub-block")
                                pos += sz
                            }
                        }
                    }
                    0x2C -> {
                        if (frames.isNotEmpty() && totalDecodedPixels + framePixels > MAX_TOTAL_DECODED_PIXELS) {
                            throw IllegalArgumentException("GIF total decoded frame pixel budget exceeded")
                        }
                        requireAvailable(data, pos, 9, "image descriptor")
                        val ix = readShortLE(data, pos); pos += 2
                        val iy = readShortLE(data, pos); pos += 2
                        val iw = readShortLE(data, pos); pos += 2
                        val ih = readShortLE(data, pos); pos += 2
                        if (iw !in 1..MAX_GIF_DIMENSION || ih !in 1..MAX_GIF_DIMENSION ||
                            iw.toLong() * ih.toLong() > MAX_GIF_PIXELS
                        ) {
                            throw IllegalArgumentException("GIF frame dimensions out of bounds: ${iw}x${ih}")
                        }
                        val ipacked = data[pos++].toInt() and 0xFF
                        val hasLct = (ipacked and 0x80) != 0
                        val interlace = (ipacked and 0x40) != 0
                        val lct = if (hasLct) {
                            val sz = 1 shl ((ipacked and 0x07) + 1)
                            requireAvailable(data, pos, sz * 3, "local color table")
                            IntArray(sz) {
                                val r = data[pos++].toInt() and 0xFF
                                val g = data[pos++].toInt() and 0xFF
                                val b = data[pos++].toInt() and 0xFF
                                Color.rgb(r, g, b)
                            }
                        } else gct

                        requireAvailable(data, pos, 1, "LZW minimum code size")
                        val minCodeSize = data[pos++].toInt() and 0xFF
                        if (minCodeSize !in 2..11) {
                            throw IllegalArgumentException("Invalid GIF LZW minimum code size: $minCodeSize")
                        }
                        val compressed = ByteArrayOutputStream()
                        while (true) {
                            requireAvailable(data, pos, 1, "image data sub-block size")
                            val sz = data[pos++].toInt() and 0xFF
                            if (sz == 0) break
                            requireAvailable(data, pos, sz, "image data sub-block")
                            compressed.write(data, pos, sz)
                            pos += sz
                        }
                        val indices = decodeLzw(compressed.toByteArray(), minCodeSize, iw * ih)
                        val destRows = buildRowOrder(ih, interlace)
                        var srcIdx = 0
                        for (row in 0 until ih) {
                            val targetY = iy + destRows[row]
                            if (targetY !in 0 until screenH) {
                                srcIdx += iw
                                continue
                            }
                            for (col in 0 until iw) {
                                val cIdx = indices.getOrElse(srcIdx++) { 0 }
                                if (cIdx != transparentIdx && cIdx in lct.indices) {
                                    val targetX = ix + col
                                    if (targetX in 0 until screenW) {
                                        canvasPixels[targetY * screenW + targetX] = lct[cIdx]
                                    }
                                }
                            }
                        }
                        frames.add(Bitmap.createBitmap(canvasPixels, screenW, screenH, Bitmap.Config.ARGB_8888))
                        totalDecodedPixels += framePixels
                        if (disposalMethod == 2) {
                            for (row in 0 until ih) {
                                val targetY = iy + row
                                if (targetY in 0 until screenH) {
                                    for (col in 0 until iw) {
                                        val targetX = ix + col
                                        if (targetX in 0 until screenW) {
                                            canvasPixels[targetY * screenW + targetX] = 0
                                        }
                                    }
                                }
                            }
                        }
                        transparentIdx = -1
                        disposalMethod = 0
                    }
                    else -> break
                }
            }
        } catch (t: Throwable) {
            frames.forEach { if (!it.isRecycled) it.recycle() }
            throw t
        }
        return frames
    }

    private fun buildRowOrder(height: Int, interlace: Boolean): IntArray {
        val rows = IntArray(height)
        if (!interlace) {
            for (r in 0 until height) rows[r] = r
            return rows
        }
        val passStarts = intArrayOf(0, 4, 2, 1)
        val passSteps = intArrayOf(8, 8, 4, 2)
        var srcRow = 0
        for (pass in 0..3) {
            var y = passStarts[pass]
            while (y < height && srcRow < height) {
                rows[srcRow++] = y
                y += passSteps[pass]
            }
        }
        return rows
    }

    private fun decodeLzw(data: ByteArray, minCodeSize: Int, expectedPixels: Int): IntArray {
        require(minCodeSize in 2..11) { "Invalid GIF LZW minimum code size: $minCodeSize" }
        val out = IntArray(expectedPixels)
        var outPos = 0
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        var codeMask = (1 shl codeSize) - 1

        val prefix = IntArray(4096)
        val suffix = IntArray(4096)
        val stack = IntArray(4097)
        for (i in 0 until clearCode) suffix[i] = i

        var bytePos = 0
        var bitBuf = 0
        var bitCount = 0
        fun nextCode(): Int {
            while (bitCount < codeSize && bytePos < data.size) {
                bitBuf = bitBuf or ((data[bytePos++].toInt() and 0xFF) shl bitCount)
                bitCount += 8
            }
            if (bitCount < codeSize) return eoiCode
            val code = bitBuf and codeMask
            bitBuf = bitBuf ushr codeSize
            bitCount -= codeSize
            return code
        }

        var oldCode = -1
        var first = 0
        while (outPos < expectedPixels) {
            val code = nextCode()
            if (code == eoiCode) break
            if (code == clearCode) {
                codeSize = minCodeSize + 1
                codeMask = (1 shl codeSize) - 1
                nextCode = eoiCode + 1
                oldCode = -1
                continue
            }
            if (oldCode == -1) {
                if (code >= clearCode) continue
                out[outPos++] = suffix[code]
                oldCode = code
                first = code
                continue
            }
            if (code > nextCode || oldCode !in 0 until 4096) break
            val inCode = code
            var top = 0
            var cur = code
            if (cur == nextCode) {
                if (top >= stack.size - 1) break
                stack[top++] = first
                cur = oldCode
            }
            while (cur >= clearCode) {
                if (cur !in 0 until 4096 || top >= stack.size - 1) break
                stack[top++] = suffix[cur]
                cur = prefix[cur]
            }
            if (cur !in 0 until clearCode || top >= stack.size) break
            first = suffix[cur]
            stack[top++] = first
            if (nextCode < 4096) {
                prefix[nextCode] = oldCode
                suffix[nextCode] = first
                nextCode++
                if (nextCode == (1 shl codeSize) && codeSize < 12) {
                    codeSize++
                    codeMask = (1 shl codeSize) - 1
                }
            }
            oldCode = inCode
            while (top > 0 && outPos < expectedPixels) {
                out[outPos++] = stack[--top]
            }
        }
        return out
    }

    private fun readShortLE(b: ByteArray, offset: Int): Int =
        (b[offset].toInt() and 0xFF) or ((b[offset + 1].toInt() and 0xFF) shl 8)
}
