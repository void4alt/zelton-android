package com.zelton.core.io

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class UriFileMetadata(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long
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
