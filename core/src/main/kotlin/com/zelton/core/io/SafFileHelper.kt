package com.zelton.core.io

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.zelton.domain.model.GeneratedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class MagicFileSignature(
    val detectedType: String,
    val expectedExtensions: List<String>,
    val mimeType: String,
    val hexHeader: String
)

data class UriFileMetadata(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long
)

data class BatchFolderExportResult(
    val folderName: String,
    val savedCount: Int
)

@Singleton
class SafFileHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun workspaceTempDir(): File =
        File(context.cacheDir, "zelton_work").apply { mkdirs() }

    fun outputExportDir(): File =
        File(context.cacheDir, "zelton_exports").apply { mkdirs() }

    fun createTempFile(prefix: String, extension: String): File {
        val ext = extension.trimStart('.').ifBlank { "bin" }
        return File.createTempFile(prefix, ".$ext", workspaceTempDir())
    }

    fun createOutputFile(displayName: String): File {
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(outputExportDir(), "${System.currentTimeMillis()}_$safeName")
        file.parentFile?.mkdirs()
        return file
    }

    fun inspectUri(uriString: String): UriFileMetadata {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            val ext = file.extension.lowercase(Locale.ROOT)
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
            return UriFileMetadata(
                uriString = uriString,
                displayName = file.name.ifBlank { "file" },
                mimeType = mime,
                extension = ext,
                sizeBytes = file.length()
            )
        }

        val resolver = context.contentResolver
        var displayName = "document"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            .ifBlank { MimeTypeMap.getSingleton().getExtensionFromMimeType(mime).orEmpty() }
        return UriFileMetadata(
            uriString = uriString,
            displayName = displayName,
            mimeType = mime,
            extension = ext,
            sizeBytes = size
        )
    }

    fun openInputStream(uriString: String): InputStream? {
        val uri = Uri.parse(uriString)
        return if (uri.scheme == "file") {
            File(uri.path ?: return null).inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }

    fun readBytes(uriString: String, maxBytes: Long = 32L * 1024L * 1024L): ByteArray {
        require(maxBytes >= 0L) { "maxBytes must be non-negative" }
        openInputStream(uriString)?.use { input ->
            val output = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var totalBytes = 0L
            while (true) {
                val read = input.read(chunk)
                if (read < 0) break
                totalBytes += read
                if (totalBytes > maxBytes) {
                    throw IllegalArgumentException("File exceeds maximum in-memory limit of ${formatBytes(maxBytes)}")
                }
                output.write(chunk, 0, read)
            }
            return output.toByteArray()
        }
        throw IllegalStateException("Unable to open input stream for $uriString")
    }

    fun readText(uriString: String): String = readBytes(uriString).toString(Charsets.UTF_8)

    fun copyUriToTempFile(uriString: String, prefix: String = "in_"): File {
        val meta = inspectUri(uriString)
        val ext = meta.extension.ifBlank { "bin" }
        val target = createTempFile(prefix, ext)
        openInputStream(uriString)?.use { input ->
            target.outputStream().use { out -> input.copyTo(out) }
        } ?: throw IllegalStateException("Cannot read selected file")
        return target
    }

    fun writeToSafUri(sourceFile: File, targetUriString: String) {
        val targetUri = Uri.parse(targetUriString)
        val out: OutputStream = context.contentResolver.openOutputStream(targetUri)
            ?: throw IllegalStateException("Unable to open destination for writing")
        out.use { stream ->
            sourceFile.inputStream().use { input -> input.copyTo(stream) }
        }
    }

    fun writeTextToSafUri(text: String, targetUriString: String) {
        val targetUri = Uri.parse(targetUriString)
        val out: OutputStream = context.contentResolver.openOutputStream(targetUri)
            ?: throw IllegalStateException("Unable to open destination for writing")
        out.use { stream ->
            stream.write(text.toByteArray(Charsets.UTF_8))
        }
    }

    /**
     * Creates a new subfolder under the user-chosen SAF directory tree and writes every generated file into it,
     * preserving relative ZIP subdirectories where provided.
     */
    fun saveFilesToNewFolder(
        parentTreeUriString: String,
        requestedFolderName: String,
        files: List<GeneratedFile>
    ): BatchFolderExportResult {
        require(files.isNotEmpty()) { "No files to save" }
        val resolver = context.contentResolver
        val treeUri = Uri.parse(parentTreeUriString)
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

        val safeBaseFolder = sanitizeSegment(requestedFolderName).ifBlank { "zelton_extracted" }
        val existingRootNames = listChildNames(treeUri, rootDocId)
        val finalFolderName = disambiguateName(safeBaseFolder, existingRootNames)
        val newFolderUri = DocumentsContract.createDocument(
            resolver,
            rootDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            finalFolderName
        ) ?: throw IllegalStateException("Unable to create folder '$finalFolderName'")

        val dirCache = HashMap<String, Uri>()
        dirCache[""] = newFolderUri
        var saved = 0

        for (file in files) {
            val source = File(file.filePath)
            if (!source.exists() || !source.isFile) continue
            val relSegments = file.relativePath
                ?.replace('\\', '/')
                ?.split('/')
                ?.mapNotNull { seg -> sanitizeSegment(seg).takeIf { it.isNotBlank() && it != "." && it != ".." } }
                .orEmpty()

            var currentDirUri = newFolderUri
            if (relSegments.size > 1) {
                val pathBuilder = StringBuilder()
                for (i in 0 until relSegments.lastIndex) {
                    val seg = relSegments[i]
                    if (pathBuilder.isNotEmpty()) pathBuilder.append('/')
                    pathBuilder.append(seg)
                    val key = pathBuilder.toString()
                    currentDirUri = dirCache[key] ?: run {
                        val created = DocumentsContract.createDocument(
                            resolver,
                            currentDirUri,
                            DocumentsContract.Document.MIME_TYPE_DIR,
                            seg
                        ) ?: throw IllegalStateException("Unable to create subfolder '$seg'")
                        dirCache[key] = created
                        created
                    }
                }
            }

            val leafName = sanitizeSegment(relSegments.lastOrNull() ?: file.displayName).ifBlank { "file_$saved" }
            val mime = file.mimeType.ifBlank { inferMimeType(leafName) }
            val docUri = DocumentsContract.createDocument(resolver, currentDirUri, mime, leafName)
                ?: throw IllegalStateException("Unable to create file '$leafName'")
            val out = resolver.openOutputStream(docUri)
                ?: throw IllegalStateException("Unable to write '$leafName'")
            out.use { dest ->
                source.inputStream().use { input -> input.copyTo(dest) }
            }
            saved++
        }

        return BatchFolderExportResult(folderName = finalFolderName, savedCount = saved)
    }

    private fun listChildNames(treeUri: Uri, parentDocId: String): Set<String> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val names = HashSet<String>()
        runCatching {
            context.contentResolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                if (idx >= 0) {
                    while (cursor.moveToNext()) {
                        cursor.getString(idx)?.let { names.add(it.lowercase(Locale.ROOT)) }
                    }
                }
            }
        }
        return names
    }

    private fun disambiguateName(base: String, existingLower: Set<String>): String {
        if (base.lowercase(Locale.ROOT) !in existingLower) return base
        var idx = 1
        while ("$base ($idx)".lowercase(Locale.ROOT) in existingLower) {
            idx++
        }
        return "$base ($idx)"
    }

    private fun sanitizeSegment(segment: String): String =
        segment.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_").trim()

    fun createZipArchiveFromGeneratedFiles(
        files: List<GeneratedFile>,
        zipName: String = "zelton_bundle.zip"
    ): GeneratedFile {
        require(files.isNotEmpty()) { "No files to bundle into ZIP" }
        val cleanZipName = sanitizeSegment(zipName.ifBlank { "zelton_bundle.zip" }).let {
            if (it.lowercase(Locale.ROOT).endsWith(".zip")) it else "$it.zip"
        }
        val outZip = createOutputFile(cleanZipName)
        val usedEntryNames = HashSet<String>()
        var added = 0
        try {
            ZipOutputStream(outZip.outputStream()).use { zos ->
                for (gf in files) {
                    val src = File(gf.filePath)
                    if (!src.exists() || !src.isFile) continue
                    val rawRel = (gf.relativePath ?: gf.displayName)
                        .replace('\\', '/')
                        .split('/')
                        .mapNotNull { seg -> sanitizeSegment(seg).takeIf { it.isNotBlank() && it != "." && it != ".." } }
                        .joinToString("/")
                        .ifBlank { "file_${added + 1}" }
                    var entryName = rawRel
                    var dup = 1
                    while (!usedEntryNames.add(entryName.lowercase(Locale.ROOT))) {
                        val dot = rawRel.lastIndexOf('.')
                        entryName = if (dot > 0) {
                            "${rawRel.substring(0, dot)}_${dup++}${rawRel.substring(dot)}"
                        } else {
                            "${rawRel}_${dup++}"
                        }
                    }
                    zos.putNextEntry(ZipEntry(entryName))
                    src.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                    added++
                }
            }
            if (added == 0) {
                outZip.delete()
                throw IllegalStateException("No readable output files remained to zip")
            }
            return GeneratedFile(
                filePath = outZip.absolutePath,
                displayName = cleanZipName,
                mimeType = "application/zip",
                sizeBytes = outZip.length()
            )
        } catch (t: Throwable) {
            outZip.delete()
            throw t
        }
    }

    fun cacheUsageBytes(): Long {
        val work = dirSize(workspaceTempDir())
        val exports = dirSize(outputExportDir())
        return work + exports
    }

    fun clearWorkTempFiles() {
        clearDirectoryContents(workspaceTempDir())
    }

    fun clearAllCachedFiles() {
        clearDirectoryContents(workspaceTempDir())
        clearDirectoryContents(outputExportDir())
    }

    private fun clearDirectoryContents(dir: File) {
        if (!dir.exists()) {
            dir.mkdirs()
            return
        }
        dir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.isDirectory) return 0L
        val entries = dir.listFiles() ?: return 0L
        var total = 0L
        for (entry in entries) {
            total += if (entry.isDirectory) {
                dirSize(entry)
            } else if (entry.isFile) {
                entry.length()
            } else {
                0L
            }
        }
        return total
    }

    companion object {
        fun inferMimeType(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            return when (ext) {
                "json" -> "application/json"
                "csv" -> "text/csv"
                "tsv" -> "text/tab-separated-values"
                "xml" -> "text/xml"
                "svg" -> "image/svg+xml"
                "html", "htm" -> "text/html"
                "css" -> "text/css"
                "js", "mjs" -> "application/javascript"
                "md", "markdown" -> "text/markdown"
                "yaml", "yml" -> "text/yaml"
                "sql" -> "application/sql"
                "srt", "vtt", "txt", "log", "ini", "cfg", "conf", "kt", "java", "py", "sh" -> "text/plain"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "webp" -> "image/webp"
                "gif" -> "image/gif"
                "bmp" -> "image/bmp"
                "ico" -> "image/x-icon"
                "pdf" -> "application/pdf"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "zip" -> "application/zip"
                "mp3" -> "audio/mpeg"
                "wav" -> "audio/wav"
                "m4a", "aac" -> "audio/mp4"
                "mp4" -> "video/mp4"
                "webm" -> "video/webm"
                else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
            }
        }

        fun inspectMagicHeader(file: File): MagicFileSignature {
            val head = ByteArray(64)
            val read = file.inputStream().use { it.read(head) }.coerceAtLeast(0)
            val slice = head.copyOf(read)
            val basic = inspectMagicHeader(slice)
            if (basic.detectedType == "ZIP Archive" && file.length() <= 64L * 1024L * 1024L) {
                val zipKind = runCatching {
                    ZipInputStream(file.inputStream()).use { zis ->
                        val names = HashSet<String>()
                        var e = zis.nextEntry
                        var guard = 0
                        while (e != null && guard++ < 64) {
                            names.add(e.name)
                            e = zis.nextEntry
                        }
                        when {
                            names.any { it.startsWith("word/") } ->
                                MagicFileSignature("Word Document (DOCX)", listOf("docx"), inferMimeType("a.docx"), basic.hexHeader)
                            names.any { it.startsWith("xl/") } ->
                                MagicFileSignature("Excel Workbook (XLSX)", listOf("xlsx"), inferMimeType("a.xlsx"), basic.hexHeader)
                            names.any { it == "AndroidManifest.xml" } ->
                                MagicFileSignature("Android Package (APK)", listOf("apk"), "application/vnd.android.package-archive", basic.hexHeader)
                            else -> basic
                        }
                    }
                }.getOrDefault(basic)
                return zipKind
            }
            return basic
        }

        fun inspectMagicHeader(bytes: ByteArray): MagicFileSignature {
            val hex = bytes.take(16).joinToString(" ") { String.format(Locale.US, "%02X", it.toInt() and 0xFF) }
            fun hasPrefix(vararg vals: Int): Boolean =
                bytes.size >= vals.size && vals.indices.all { (bytes[it].toInt() and 0xFF) == vals[it] }

            return when {
                hasPrefix(0x25, 0x50, 0x44, 0x46) ->
                    MagicFileSignature("PDF Document", listOf("pdf"), "application/pdf", hex)
                hasPrefix(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) ->
                    MagicFileSignature("PNG Image", listOf("png"), "image/png", hex)
                hasPrefix(0xFF, 0xD8, 0xFF) ->
                    MagicFileSignature("JPEG Image", listOf("jpg", "jpeg"), "image/jpeg", hex)
                hasPrefix(0x47, 0x49, 0x46, 0x38) ->
                    MagicFileSignature("GIF Image", listOf("gif"), "image/gif", hex)
                bytes.size >= 12 && hasPrefix(0x52, 0x49, 0x46, 0x46) &&
                    bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
                    bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte() ->
                    MagicFileSignature("WebP Image", listOf("webp"), "image/webp", hex)
                bytes.size >= 12 && hasPrefix(0x52, 0x49, 0x46, 0x46) &&
                    bytes[8] == 'W'.code.toByte() && bytes[9] == 'A'.code.toByte() &&
                    bytes[10] == 'V'.code.toByte() && bytes[11] == 'E'.code.toByte() ->
                    MagicFileSignature("WAV Audio", listOf("wav"), "audio/wav", hex)
                hasPrefix(0x42, 0x4D) ->
                    MagicFileSignature("BMP Image", listOf("bmp"), "image/bmp", hex)
                hasPrefix(0x00, 0x00, 0x01, 0x00) ->
                    MagicFileSignature("Windows Icon (ICO)", listOf("ico"), "image/x-icon", hex)
                hasPrefix(0x50, 0x4B, 0x03, 0x04) || hasPrefix(0x50, 0x4B, 0x05, 0x06) ->
                    MagicFileSignature("ZIP Archive", listOf("zip"), "application/zip", hex)
                hasPrefix(0x1F, 0x8B) ->
                    MagicFileSignature("GZIP Archive", listOf("gz"), "application/gzip", hex)
                hasPrefix(0x49, 0x44, 0x33) || hasPrefix(0xFF, 0xFB) || hasPrefix(0xFF, 0xF3) ->
                    MagicFileSignature("MP3 Audio", listOf("mp3"), "audio/mpeg", hex)
                hasPrefix(0x4F, 0x67, 0x67, 0x53) ->
                    MagicFileSignature("OGG Audio/Media", listOf("ogg", "oga"), "audio/ogg", hex)
                hasPrefix(0x66, 0x4C, 0x61, 0x43) ->
                    MagicFileSignature("FLAC Audio", listOf("flac"), "audio/flac", hex)
                bytes.size >= 12 && bytes[4] == 'f'.code.toByte() && bytes[5] == 't'.code.toByte() &&
                    bytes[6] == 'y'.code.toByte() && bytes[7] == 'p'.code.toByte() ->
                    MagicFileSignature("ISO Base Media (MP4 / M4A)", listOf("mp4", "m4a", "mov"), "video/mp4", hex)
                hasPrefix(0x1A, 0x45, 0xDF, 0xA3) ->
                    MagicFileSignature("Matroska / WebM Video", listOf("mkv", "webm"), "video/webm", hex)
                hasPrefix(0x53, 0x51, 0x4C, 0x69, 0x74, 0x65) ->
                    MagicFileSignature("SQLite 3 Database", listOf("db", "sqlite"), "application/x-sqlite3", hex)
                hasPrefix(0x7F, 0x45, 0x4C, 0x46) ->
                    MagicFileSignature("ELF Executable / Shared Lib", listOf("so", "elf"), "application/x-elf", hex)
                else -> {
                    val sampleText = bytes.toString(Charsets.UTF_8).trimStart()
                    when {
                        sampleText.startsWith("<svg", ignoreCase = true) ->
                            MagicFileSignature("SVG Vector Image", listOf("svg"), "image/svg+xml", hex)
                        sampleText.startsWith("<!DOCTYPE html", ignoreCase = true) || sampleText.startsWith("<html", ignoreCase = true) ->
                            MagicFileSignature("HTML Document", listOf("html", "htm"), "text/html", hex)
                        sampleText.startsWith("<?xml", ignoreCase = true) ->
                            MagicFileSignature("XML Document", listOf("xml"), "text/xml", hex)
                        sampleText.startsWith("{") || sampleText.startsWith("[") ->
                            MagicFileSignature("JSON / Text Data", listOf("json", "txt"), "application/json", hex)
                        bytes.isNotEmpty() && bytes.all { b ->
                            val u = b.toInt() and 0xFF
                            u == 9 || u == 10 || u == 13 || u >= 32
                        } -> MagicFileSignature("Plain Text (ASCII/UTF-8)", listOf("txt", "csv", "md"), "text/plain", hex)
                        else -> MagicFileSignature("Unknown Binary", emptyList(), "application/octet-stream", hex)
                    }
                }
            }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes < 0) return "Unknown"
            if (bytes < 1024) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
            return String.format(Locale.US, "%.2f GB", mb / 1024.0)
        }
    }
}
