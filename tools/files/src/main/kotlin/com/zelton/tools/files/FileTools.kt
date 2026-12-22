package com.zelton.tools.files

import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import kotlinx.coroutines.CancellationException
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

object FileDescriptors {
    val zipTool = ToolDefinition(
        id = "files_zip",
        name = "ZIP Creator & Extractor",
        shortDescription = "Bundle multiple files into a ZIP archive or extract an existing ZIP",
        category = ToolCategory.FILES,
        tags = listOf("zip", "archive", "compress", "extract"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.FILE,
        popularRank = 7,
        supportedExtensions = listOf("zip"),
        options = listOf(
            ToolOption.SelectOption("mode", "Action", listOf("Create ZIP", "Extract ZIP"), "Create ZIP"),
            ToolOption.TextOption("folderName", "New Folder Name (on folder export)", "zelton_extracted", "zelton_extracted")
        ),
        actionLabel = "Run ZIP Tool",
        specialUiKey = "files_studio_pro"
    )

    val inspector = ToolDefinition(
        id = "files_inspector",
        name = "File Inspector & Checksum",
        shortDescription = "Inspect file MIME, extension, byte size, MD5 and SHA-256 checksums",
        category = ToolCategory.FILES,
        tags = listOf("file", "hash", "sha256", "md5", "inspect"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.TEXT,
        popularRank = 19,
        actionLabel = "Inspect File",
        specialUiKey = "files_studio_pro"
    )

    val sha256Verify = ToolDefinition(
        id = "files_sha256_verify",
        name = "SHA-256 File Verifier",
        shortDescription = "Verify file integrity against an official trusted SHA-256/SHA-512 checksum",
        category = ToolCategory.FILES,
        tags = listOf("sha256", "verify", "checksum", "integrity", "security"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.TEXT,
        popularRank = 14,
        addedOrder = 196,
        options = listOf(
            ToolOption.SelectOption("algorithm", "Digest Algorithm", listOf("SHA-256", "SHA-512", "MD5"), "SHA-256"),
            ToolOption.TextOption("expectedHash", "Expected Trusted Hash (paste from publisher)", "", "")
        ),
        actionLabel = "Verify Checksum",
        specialUiKey = "files_studio_pro"
    )

    val duplicateFinder = ToolDefinition(
        id = "files_duplicate_finder",
        name = "File Duplicate Finder",
        shortDescription = "Group byte-identical duplicate files across multiple selections via SHA-256",
        category = ToolCategory.FILES,
        tags = listOf("duplicate", "files", "hash", "dedup", "storage"),
        inputType = ToolInputType.MULTI_FILE,
        outputType = ToolOutputType.TEXT,
        popularRank = 20,
        addedOrder = 197,
        actionLabel = "Scan for Duplicates",
        specialUiKey = "files_studio_pro",
        supportsBatch = true
    )

    val typeDetector = ToolDefinition(
        id = "files_type_detector",
        name = "File Type Detector",
        shortDescription = "Detect true file format via magic-byte headers & spot spoofed extensions",
        category = ToolCategory.FILES,
        tags = listOf("magic bytes", "file type", "signature", "security", "mime"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.TEXT,
        popularRank = 18,
        addedOrder = 198,
        actionLabel = "Detect File Signature",
        specialUiKey = "files_studio_pro"
    )

    val qrReader = ToolDefinition(
        id = "files_qr_reader",
        name = "QR Code Reader from Image",
        shortDescription = "Batch decode QR codes and barcodes from one or more image files offline",
        category = ToolCategory.FILES,
        tags = listOf("qr", "barcode", "decode", "image", "batch"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.TEXT,
        popularRank = 15,
        addedOrder = 199,
        supportedExtensions = listOf("png", "jpg", "jpeg", "webp"),
        supportedFormatsLabel = "QR, Aztec, DataMatrix, PDF417, EAN-13/8, UPC-A/E, Code 128/39",
        specialUiKey = "qr_batch_reader_studio",
        actionLabel = "Decode QR Images",
        supportsBatch = true
    )

    val secureToken = ToolDefinition(
        id = "files_secure_token",
        name = "Secure Random Token Generator",
        shortDescription = "Generate cryptographic API tokens, Base64URL keys, hex secrets & passphrases",
        category = ToolCategory.FILES,
        tags = listOf("token", "secret", "api key", "crypto", "random", "security"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 16,
        addedOrder = 200,
        options = listOf(
            ToolOption.SelectOption("format", "Token Format", listOf("Base64URL", "Hexadecimal", "Alphanumeric", "Passphrase (Words)"), "Base64URL"),
            ToolOption.SliderOption("bytesOrLen", "Byte / Word Length", 16f, 64f, 4f, 32f),
            ToolOption.SliderOption("count", "Count", 1f, 15f, 1f, 5f)
        ),
        actionLabel = "Generate Tokens",
        specialUiKey = "files_studio_pro"
    )

    val all = listOf(zipTool, inspector, sha256Verify, duplicateFinder, typeDetector, qrReader, secureToken)
}

class ZipArchiveTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.zipTool

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.inputUris.isEmpty()) return ToolExecutionResult.Error("Select one or more files")
        val mode = request.optionString("mode", "Create ZIP")
        return if (mode == "Extract ZIP") {
            val uri = request.inputUris.first()
            val extractedFiles = mutableListOf<File>()
            val extracted = mutableListOf<GeneratedFile>()
            val usedNames = HashSet<String>()
            fun cleanupExtracted() {
                extractedFiles.forEach { it.delete() }
            }
            try {
                val stream = saf.openInputStream(uri)
                    ?: return ToolExecutionResult.Error("Cannot open ZIP file")
                stream.use { input ->
                    ZipInputStream(input).use { zis ->
                        var entryCount = 0
                        var totalBytes = 0L
                        val buf = ByteArray(8192)
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                entryCount++
                                if (entryCount > MAX_ZIP_ENTRIES) {
                                    throw IllegalArgumentException("ZIP exceeds maximum entry limit ($MAX_ZIP_ENTRIES)")
                                }
                                // Guard against zip slip traversal and duplicate filenames
                                val normalizedEntry = entry.name
                                    .replace('\\', '/')
                                    .split('/')
                                    .filter { seg -> seg.isNotBlank() && seg != "." && seg != ".." }
                                    .joinToString("/")
                                val baseName = File(normalizedEntry).name.ifBlank { "entry_$entryCount" }
                                var uniqueName = baseName
                                var dupIdx = 1
                                while (!usedNames.add(uniqueName)) {
                                    uniqueName = "${dupIdx++}_$baseName"
                                }
                                var out = saf.createOutputFile(uniqueName)
                                var fsIdx = 1
                                while (out.exists()) {
                                    out = saf.createOutputFile("${fsIdx++}_$uniqueName")
                                }
                                extractedFiles.add(out)

                                var entryBytes = 0L
                                out.outputStream().use { fos ->
                                    while (true) {
                                        val read = zis.read(buf)
                                        if (read <= 0) break
                                        entryBytes += read
                                        if (entryBytes > MAX_ENTRY_BYTES) {
                                            throw IllegalArgumentException("ZIP entry '$baseName' exceeds maximum size of 32 MB")
                                        }
                                        totalBytes += read
                                        if (totalBytes > MAX_TOTAL_EXTRACTED_BYTES) {
                                            throw IllegalArgumentException("ZIP total extracted size exceeds maximum of 128 MB")
                                        }
                                        fos.write(buf, 0, read)
                                    }
                                }
                                extracted.add(
                                    GeneratedFile(
                                        filePath = out.absolutePath,
                                        displayName = normalizedEntry.ifBlank { uniqueName },
                                        mimeType = SafFileHelper.inferMimeType(baseName),
                                        sizeBytes = out.length(),
                                        relativePath = normalizedEntry.ifBlank { uniqueName }
                                    )
                                )
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
                if (extracted.isEmpty()) {
                    cleanupExtracted()
                    ToolExecutionResult.Error("ZIP archive contained no files")
                } else {
                    ToolExecutionResult.FileOutput(
                        files = extracted,
                        stats = listOf(StatItem("Extracted", extracted.size.toString())),
                        message = "Extracted ${extracted.size} file(s)"
                    )
                }
            } catch (ce: CancellationException) {
                cleanupExtracted()
                throw ce
            } catch (e: Exception) {
                cleanupExtracted()
                ToolExecutionResult.Error("ZIP extraction failed: ${e.message}")
            }
        } else {
            var outZip = saf.createOutputFile("zelton_archive.zip")
            var fsIdx = 1
            while (outZip.exists()) {
                outZip = saf.createOutputFile("${fsIdx++}_zelton_archive.zip")
            }
            val usedNames = HashSet<String>()
            try {
                ZipOutputStream(outZip.outputStream()).use { zos ->
                    request.inputUris.forEachIndexed { idx, uri ->
                        val meta = saf.inspectUri(uri)
                        val baseName = meta.displayName.ifBlank { "file_${idx + 1}" }
                        var entryName = baseName
                        var dupIdx = 1
                        while (!usedNames.add(entryName)) {
                            entryName = "${dupIdx++}_$baseName"
                        }
                        val inputStream = saf.openInputStream(uri)
                            ?: throw IllegalStateException("Cannot open input file")
                        inputStream.use {
                            zos.putNextEntry(ZipEntry(entryName))
                            it.copyTo(zos)
                            zos.closeEntry()
                        }
                    }
                }
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(outZip.absolutePath, outZip.name, "application/zip", outZip.length())),
                    stats = listOf(
                        StatItem("Files", request.inputUris.size.toString()),
                        StatItem("Archive Size", SafFileHelper.formatBytes(outZip.length()))
                    ),
                    message = "Created ZIP with ${request.inputUris.size} file(s)"
                )
            } catch (ce: CancellationException) {
                outZip.delete()
                throw ce
            } catch (e: Exception) {
                outZip.delete()
                ToolExecutionResult.Error("ZIP creation failed: ${e.message}")
            }
        }
    }

    companion object {
        const val MAX_ZIP_ENTRIES = 500
        const val MAX_ENTRY_BYTES = 32L * 1024L * 1024L
        const val MAX_TOTAL_EXTRACTED_BYTES = 128L * 1024L * 1024L
    }
}

class FileInspectorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = FileDescriptors.inspector
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a file to inspect")
        return try {
            val meta = saf.inspectUri(uri)
            val md5 = MessageDigest.getInstance("MD5")
            val sha256 = MessageDigest.getInstance("SHA-256")
            var countedBytes = 0L
            val stream = saf.openInputStream(uri)
                ?: return ToolExecutionResult.Error("Cannot read selected file")
            stream.use { s ->
                val buf = ByteArray(8192)
                while (true) {
                    val read = s.read(buf)
                    if (read <= 0) break
                    countedBytes += read
                    md5.update(buf, 0, read)
                    sha256.update(buf, 0, read)
                }
            }
            val md5Hex = md5.digest().joinToString("") { "%02x".format(it) }
            val shaHex = sha256.digest().joinToString("") { "%02x".format(it) }
            val report = buildString {
                appendLine("Name: ${meta.displayName}")
                appendLine("Extension: ${meta.extension.ifBlank { "-" }}")
                appendLine("MIME: ${meta.mimeType}")
                appendLine("Size: ${SafFileHelper.formatBytes(countedBytes)} ($countedBytes bytes)")
                appendLine("MD5: $md5Hex")
                append("SHA-256: $shaHex")
            }
            ToolExecutionResult.TextOutput(
                text = report,
                stats = listOf(StatItem("Size", SafFileHelper.formatBytes(countedBytes)), StatItem("MIME", meta.mimeType))
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("Cannot inspect file: ${e.message}")
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class FileToolsBindModule {
    @Binds @IntoMap @StringKey("files_zip") abstract fun b1(t: ZipArchiveTool): ZeltonTool
    @Binds @IntoMap @StringKey("files_inspector") abstract fun b2(t: FileInspectorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object FileDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = FileDescriptors.zipTool
    @Provides @IntoSet fun d2(): ToolDefinition = FileDescriptors.inspector
}
