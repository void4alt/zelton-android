package com.zelton.tools.files

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import com.zelton.core.io.SafFileHelper
import com.zelton.core.rust.ZeltonNativeBridge
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

class Sha256FileVerifierTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.sha256Verify
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a file to verify")
        val algo = request.optionString("algorithm", "SHA-256")
        val expected = request.optionString("expectedHash", "").trim().lowercase(Locale.ROOT).replace(" ", "")
        val meta = saf.inspectUri(uri)
        var bytesCount = 0L
        val maxNativeBytes = 16L * 1024L * 1024L
        var actual: String? = null
        if (ZeltonNativeBridge.isLoaded && meta.sizeBytes in 0L..maxNativeBytes) {
            val bytes = saf.readBytes(uri, maxBytes = maxNativeBytes)
            val nativeDigest = ZeltonNativeBridge.computeDigests(bytes, algo)
            if (nativeDigest != null && !nativeDigest.startsWith("Unsupported")) {
                bytesCount = bytes.size.toLong()
                actual = nativeDigest.lowercase(Locale.ROOT)
            }
        }
        if (actual == null) {
            val digest = MessageDigest.getInstance(algo)
            val stream = saf.openInputStream(uri) ?: return ToolExecutionResult.Error("Cannot open selected file")
            stream.use { s ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val r = s.read(buf)
                    if (r <= 0) break
                    digest.update(buf, 0, r)
                    bytesCount += r
                }
            }
            actual = digest.digest().joinToString("") { "%02x".format(it) }
        }
        val status = when {
            expected.isEmpty() -> "Computed ($algo). Paste an official trusted hash in Options to verify authenticity."
            MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray()) -> "MATCH — File digest matches the provided expected $algo hash."
            else -> "MISMATCH — File digest does NOT match the expected $algo hash!"
        }
        val out = buildString {
            appendLine("File: ${meta.displayName} (${SafFileHelper.formatBytes(bytesCount)})")
            appendLine("Algorithm: $algo")
            appendLine("Computed Digest: $actual")
            if (expected.isNotEmpty()) appendLine("Expected Digest: $expected")
            appendLine("Result: $status")
            appendLine()
            appendLine("Security Note: Verification guarantees integrity only when the expected hash comes from a trusted out-of-band source.")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(
                StatItem("Algorithm", algo),
                StatItem("Status", if (expected.isEmpty()) "Computed" else if (actual == expected) "MATCH" else "MISMATCH")
            )
        )
    }
}

class FileDuplicateFinderTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.duplicateFinder
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.inputUris.size < 2) return ToolExecutionResult.Error("Select 2 or more files to compare for duplicates")
        val groups = LinkedHashMap<String, MutableList<Pair<String, Long>>>()
        request.inputUris.forEachIndexed { idx, uri ->
            onProgress(idx.toFloat() / request.inputUris.size, "Hashing ${idx + 1}/${request.inputUris.size}…")
            val meta = saf.inspectUri(uri)
            val md = MessageDigest.getInstance("SHA-256")
            var sz = 0L
            val stream = saf.openInputStream(uri) ?: return ToolExecutionResult.Error("Cannot read ${meta.displayName}")
            stream.use { s ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val r = s.read(buf)
                    if (r <= 0) break
                    md.update(buf, 0, r)
                    sz += r
                }
            }
            val hex = md.digest().joinToString("") { "%02x".format(it) }
            groups.getOrPut(hex) { mutableListOf() }.add(meta.displayName to sz)
        }
        val dupGroups = groups.filterValues { it.size > 1 }
        val reclaimable = dupGroups.values.sumOf { list -> (list.size - 1) * list.first().second }
        val out = buildString {
            appendLine("Scanned Files: ${request.inputUris.size}")
            appendLine("Unique Content Hashes: ${groups.size}")
            appendLine("Duplicate Groups: ${dupGroups.size}")
            appendLine("Reclaimable Bytes: ${SafFileHelper.formatBytes(reclaimable)}")
            appendLine()
            if (dupGroups.isEmpty()) {
                appendLine("No byte-identical duplicate files found.")
            } else {
                dupGroups.entries.forEachIndexed { i, (hash, list) ->
                    appendLine("Group ${i + 1} (${SafFileHelper.formatBytes(list.first().second)} · SHA256 ${hash.take(12)}…):")
                    list.forEach { (name, _) -> appendLine("  • $name") }
                }
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("Dup Groups", dupGroups.size.toString()), StatItem("Reclaimable", SafFileHelper.formatBytes(reclaimable)))
        )
    }
}

class FileTypeDetectorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.typeDetector
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a file to analyze")
        val meta = saf.inspectUri(uri)
        val temp = saf.copyUriToTempFile(uri, "magic_")
        return try {
            val sig = SafFileHelper.inspectMagicHeader(temp)
            val extLower = meta.extension.lowercase(Locale.ROOT)
            val mismatch = extLower.isNotEmpty() && sig.expectedExtensions.isNotEmpty() && extLower !in sig.expectedExtensions
            val out = buildString {
                appendLine("Filename: ${meta.displayName}")
                appendLine("Reported Extension: ${extLower.ifBlank { "(none)" }}")
                appendLine("Detected True Type: ${sig.detectedType}")
                appendLine("Expected Extensions: ${sig.expectedExtensions.joinToString(", ").ifBlank { "N/A" }}")
                appendLine("True MIME: ${sig.mimeType}")
                appendLine("Header Bytes (Hex): ${sig.hexHeader}")
                if (mismatch) {
                    appendLine()
                    appendLine("WARNING: File extension '.$extLower' does not match magic signature (${sig.detectedType}). Possible misnamed or spoofed file!")
                }
            }.trimEnd()
            ToolExecutionResult.TextOutput(
                text = out,
                stats = listOf(StatItem("Detected", sig.detectedType), StatItem("Spoof Check", if (mismatch) "Mismatch" else "Consistent"))
            )
        } finally {
            temp.delete()
        }
    }
}

class BatchQrImageReaderTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.qrReader
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.inputUris.isEmpty()) return ToolExecutionResult.Error("Select one or more images containing QR/barcodes")
        val reader = MultiFormatReader()
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.ALSO_INVERTED to true
        )
        val results = mutableListOf<String>()
        val structured = JSONArray()
        var decodedCount = 0
        val total = request.inputUris.size.coerceAtLeast(1)

        request.inputUris.forEachIndexed { idx, uri ->
            val meta = saf.inspectUri(uri)
            onProgress(idx.toFloat() / total.toFloat(), "Decoding ${meta.displayName}…")
            var bmp: Bitmap? = null
            try {
                val bytes = saf.readBytes(uri, maxBytes = 48L * 1024L * 1024L)
                if (bytes.isEmpty()) {
                    val errMsg = "Image file is empty (0 bytes)"
                    results.add("[${idx + 1}] ${meta.displayName}: $errMsg")
                    structured.put(buildBatchEntry(idx + 1, uri, meta.displayName, null, 0, errMsg))
                    return@forEachIndexed
                }
                bmp = decodeSampledBitmap(bytes)
                if (bmp == null || bmp.width <= 0 || bmp.height <= 0) {
                    val errMsg = "Unable to decode image"
                    results.add("[${idx + 1}] ${meta.displayName}: $errMsg")
                    structured.put(buildBatchEntry(idx + 1, uri, meta.displayName, null, 0, errMsg))
                    return@forEachIndexed
                }
                val width = bmp.width
                val height = bmp.height
                val pixels = IntArray(width * height)
                bmp.getPixels(pixels, 0, width, 0, 0, width, height)
                val decoded = decodeWithRotationFallback(reader, pixels, width, height, hints)
                if (decoded != null) {
                    val (res, rotationDeg) = decoded
                    decodedCount++
                    val rotNote = if (rotationDeg != 0) ", ${rotationDeg}°" else ""
                    results.add("[${idx + 1}] ${meta.displayName} (${res.barcodeFormat}$rotNote):\n  ${res.text}")
                    structured.put(buildBatchEntry(idx + 1, uri, meta.displayName, res, rotationDeg, null))
                } else {
                    val errMsg = "No QR/barcode found"
                    results.add("[${idx + 1}] ${meta.displayName}: $errMsg")
                    structured.put(buildBatchEntry(idx + 1, uri, meta.displayName, null, 0, errMsg))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val errMsg = e.message ?: "Unable to decode image"
                results.add("[${idx + 1}] ${meta.displayName}: $errMsg")
                structured.put(buildBatchEntry(idx + 1, uri, meta.displayName, null, 0, errMsg))
            } finally {
                reader.reset()
                bmp?.let { if (!it.isRecycled) it.recycle() }
            }
        }
        onProgress(1f, "Decoded $decodedCount/${request.inputUris.size} image(s)")
        if (decodedCount == 0 && request.inputUris.size == 1) {
            return ToolExecutionResult.Error("No QR code or barcode detected in image")
        }
        return ToolExecutionResult.TextOutput(
            text = results.joinToString("\n\n"),
            stats = listOf(
                StatItem("Decoded", "$decodedCount/${request.inputUris.size}"),
                StatItem("Failed", "${request.inputUris.size - decodedCount}")
            ),
            secondaryPreview = structured.toString()
        )
    }

    private fun decodeSampledBitmap(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val maxDim = 2048
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        for (attempt in 0..1) {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            try {
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            } catch (_: OutOfMemoryError) {
                sample *= 2
            }
        }
        return null
    }

    private fun decodeWithRotationFallback(
        reader: MultiFormatReader,
        pixels: IntArray,
        width: Int,
        height: Int,
        hints: Map<DecodeHintType, Any>
    ): Pair<Result, Int>? {
        val rotations = intArrayOf(0, 90, 180, 270)
        for (deg in rotations) {
            val (rotPixels, rotW, rotH) = rotatePixels(pixels, width, height, deg)
            val source = RGBLuminanceSource(rotW, rotH, rotPixels)
            val hybrid = BinaryBitmap(HybridBinarizer(source))
            val decodedHybrid = try {
                reader.decode(hybrid, hints)
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
            if (decodedHybrid != null) return decodedHybrid to deg

            val global = BinaryBitmap(GlobalHistogramBinarizer(source))
            val decodedGlobal = try {
                reader.decode(global, hints)
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
            if (decodedGlobal != null) return decodedGlobal to deg
        }
        return null
    }

    private fun rotatePixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        degrees: Int
    ): Triple<IntArray, Int, Int> {
        return when (degrees) {
            90 -> {
                val out = IntArray(pixels.size)
                for (y in 0 until height) {
                    val rowOffset = y * width
                    val destCol = height - 1 - y
                    for (x in 0 until width) {
                        out[x * height + destCol] = pixels[rowOffset + x]
                    }
                }
                Triple(out, height, width)
            }
            180 -> {
                val out = IntArray(pixels.size)
                val last = pixels.size - 1
                for (i in pixels.indices) {
                    out[last - i] = pixels[i]
                }
                Triple(out, width, height)
            }
            270 -> {
                val out = IntArray(pixels.size)
                for (y in 0 until height) {
                    val rowOffset = y * width
                    for (x in 0 until width) {
                        val destRow = width - 1 - x
                        out[destRow * height + y] = pixels[rowOffset + x]
                    }
                }
                Triple(out, height, width)
            }
            else -> Triple(pixels, width, height)
        }
    }

    private fun buildBatchEntry(
        index: Int,
        uri: String,
        displayName: String,
        result: Result?,
        rotationDeg: Int,
        error: String?
    ): JSONObject = JSONObject().apply {
        put("index", index)
        put("uri", uri)
        put("displayName", displayName)
        put("success", result != null)
        put("format", result?.barcodeFormat?.name ?: "")
        put("text", result?.text ?: "")
        put("rotationDeg", rotationDeg)
        put("error", error ?: "")
    }
}

class SecureTokenGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = FileDescriptors.secureToken
    private val rng = SecureRandom()
    private val alphaNum = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    private val words = listOf(
        "amber", "beacon", "cipher", "delta", "ember", "falcon", "granite", "honey",
        "indigo", "jasper", "kernel", "lantern", "matrix", "nebula", "obsidian", "prism",
        "quartz", "raven", "saffron", "timber", "umbra", "vertex", "willow", "zenith"
    )

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val fmt = request.optionString("format", "Base64URL")
        val len = request.optionInt("bytesOrLen", 32).coerceIn(8, 128)
        val count = request.optionInt("count", 5).coerceIn(1, 25)
        val encoder = Base64.getUrlEncoder().withoutPadding()
        var entropyBits = 0
        val tokens = (1..count).map {
            when {
                fmt.startsWith("Hex") -> {
                    val b = ByteArray(len / 2); rng.nextBytes(b)
                    entropyBits = b.size * 8
                    b.joinToString("") { "%02x".format(it) }
                }
                fmt.startsWith("Alpha") -> {
                    entropyBits = (len * kotlin.math.log2(alphaNum.length.toDouble())).roundToInt()
                    buildString(len) { repeat(len) { append(alphaNum[rng.nextInt(alphaNum.length)]) } }
                }
                fmt.startsWith("Passphrase") -> {
                    val wordCount = (len / 4).coerceIn(4, 12)
                    entropyBits = (wordCount * kotlin.math.log2(words.size.toDouble())).roundToInt()
                    (1..wordCount).joinToString("-") { words[rng.nextInt(words.size)] }
                }
                else -> {
                    val b = ByteArray(len); rng.nextBytes(b)
                    entropyBits = len * 8
                    encoder.encodeToString(b)
                }
            }
        }
        return ToolExecutionResult.TextOutput(
            text = tokens.joinToString("\n"),
            stats = listOf(StatItem("Format", fmt), StatItem("Entropy", "$entropyBits bits"))
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class FileExtraToolsBindModule {
    @Binds @IntoMap @StringKey("files_sha256_verify") abstract fun b3(t: Sha256FileVerifierTool): ZeltonTool
    @Binds @IntoMap @StringKey("files_duplicate_finder") abstract fun b4(t: FileDuplicateFinderTool): ZeltonTool
    @Binds @IntoMap @StringKey("files_type_detector") abstract fun b5(t: FileTypeDetectorTool): ZeltonTool
    @Binds @IntoMap @StringKey("files_qr_reader") abstract fun b6(t: BatchQrImageReaderTool): ZeltonTool
    @Binds @IntoMap @StringKey("files_secure_token") abstract fun b7(t: SecureTokenGeneratorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object FileExtraDescriptorsModule {
    @Provides @IntoSet fun d3(): ToolDefinition = FileDescriptors.sha256Verify
    @Provides @IntoSet fun d4(): ToolDefinition = FileDescriptors.duplicateFinder
    @Provides @IntoSet fun d5(): ToolDefinition = FileDescriptors.typeDetector
    @Provides @IntoSet fun d6(): ToolDefinition = FileDescriptors.qrReader
    @Provides @IntoSet fun d7(): ToolDefinition = FileDescriptors.secureToken
}
