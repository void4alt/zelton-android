package com.zelton.core.rust

/**
 * JNI bridge to the Rust `zelton_native` shared library.
 *
 * Safely attempts to load `libzelton_native.so` on initialization. When running on
 * a host JVM (such as Robolectric/JUnit unit tests) where the Android native
 * library is unavailable, [isLoaded] is `false` and all wrapper methods return
 * `null` so callers seamlessly fall back to their pure-Kotlin implementations.
 */
object ZeltonNativeBridge {

    val isLoaded: Boolean

    val engineLabel: String

    init {
        isLoaded = runCatching {
            System.loadLibrary("zelton_native")
            true
        }.getOrDefault(false)

        engineLabel = if (isLoaded) {
            runCatching { nativeVersion().takeIf { it.isNotBlank() } }.getOrNull()
                ?: "zelton_native (rust)"
        } else {
            "JVM Fallback (Pure Kotlin)"
        }
    }

    @JvmStatic
    private external fun nativeVersion(): String

    @JvmStatic
    private external fun nativeQuantizeAndDitherFrame(
        argb: IntArray,
        width: Int,
        height: Int,
        paletteSize: Int,
        dither: Boolean
    ): ByteArray

    @JvmStatic
    private external fun nativeApplyPixelFilter(
        argb: IntArray,
        width: Int,
        height: Int,
        mode: Int,
        param: Float
    ): IntArray

    @JvmStatic
    private external fun nativeExtractDominantColors(
        argb: IntArray,
        maxColors: Int
    ): IntArray

    @JvmStatic
    private external fun nativeComputeDigests(
        data: ByteArray,
        algo: String
    ): String

    @JvmStatic
    private external fun nativeLineDiff(
        textA: String,
        textB: String
    ): String

    @JvmStatic
    private external fun nativeColumnStats(
        csvText: String,
        delimiter: Char
    ): String

    /**
     * Quantizes an ARGB frame to [paletteSize] colors with optional Floyd-Steinberg dithering.
     *
     * @return `[768-byte RGB palette (256 * 3) || width * height indexed pixels]`, or `null` on fallback.
     */
    fun quantizeAndDitherFrame(
        argb: IntArray,
        width: Int,
        height: Int,
        paletteSize: Int = 256,
        dither: Boolean = true
    ): ByteArray? {
        if (!isLoaded || width <= 0 || height <= 0) return null
        val pixelCount = width.toLong() * height.toLong()
        if (pixelCount <= 0L || pixelCount > argb.size.toLong()) return null
        val expectedLen = 768 + pixelCount.toInt()
        return runCatching {
            nativeQuantizeAndDitherFrame(argb, width, height, paletteSize.coerceIn(2, 256), dither)
                .takeIf { it.size == expectedLen }
        }.getOrNull()
    }

    /**
     * Applies a pixel filter in Rust:
     * 0 = grayscale, 1 = sepia, 2 = pixelate, 3 = box blur, 4 = sharpen, 5 = corner bg removal.
     */
    fun applyPixelFilter(
        argb: IntArray,
        width: Int,
        height: Int,
        mode: Int,
        param: Float = 0f
    ): IntArray? {
        if (!isLoaded || width <= 0 || height <= 0) return null
        val pixelCount = width.toLong() * height.toLong()
        if (pixelCount <= 0L || pixelCount > argb.size.toLong()) return null
        return runCatching {
            nativeApplyPixelFilter(argb, width, height, mode, param)
                .takeIf { it.size == pixelCount.toInt() }
        }.getOrNull()
    }

    /**
     * Extracts up to [maxColors] dominant ARGB colors sorted by frequency.
     */
    fun extractDominantColors(
        argb: IntArray,
        maxColors: Int = 5
    ): IntArray? {
        if (!isLoaded || argb.isEmpty() || maxColors <= 0) return null
        return runCatching {
            nativeExtractDominantColors(argb, maxColors).takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    /**
     * Computes cryptographic digests (`SHA-256`, `SHA-512`, `SHA-1`, `MD5`, or `All`).
     */
    fun computeDigests(
        data: ByteArray,
        algo: String
    ): String? {
        if (!isLoaded || algo.isBlank()) return null
        return runCatching {
            nativeComputeDigests(data, algo).takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    /**
     * Computes a line-by-line diff between [textA] and [textB].
     */
    fun lineDiff(
        textA: String,
        textB: String
    ): String? {
        if (!isLoaded) return null
        return runCatching {
            nativeLineDiff(textA, textB).takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    /**
     * Computes per-column summary statistics for CSV/TSV text.
     */
    fun columnStats(
        csvText: String,
        delimiter: Char = ','
    ): String? {
        if (!isLoaded || csvText.isBlank()) return null
        return runCatching {
            nativeColumnStats(csvText, delimiter).takeIf { it.isNotEmpty() }
        }.getOrNull()
    }
}
