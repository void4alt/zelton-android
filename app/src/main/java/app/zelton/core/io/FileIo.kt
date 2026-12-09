package app.zelton.core.io

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream

object FileIo {

    const val MAX_BYTES = 256L * 1024 * 1024

    fun readBytes(resolver: ContentResolver, uri: Uri, maxBytes: Long = MAX_BYTES): ByteArray {
        val declared = sizeOf(resolver, uri)
        require(declared == null || declared <= maxBytes) { "File is larger than the " + (maxBytes / (1024 * 1024)) + " MB limit" }
        val input = resolver.openInputStream(uri) ?: error("Could not open the selected file")
        input.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) error("File exceeds the size limit")
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }
    }

    fun readText(resolver: ContentResolver, uri: Uri): String {
        resolver.openInputStream(uri)?.use { input ->
            val bytes = input.readBytes()
            return String(bytes)
        }
        error("Could not read the selected file")
    }

    fun displayName(resolver: ContentResolver, uri: Uri): String {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    }

    fun sizeOf(resolver: ContentResolver, uri: Uri): Long? {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && !cursor.isNull(index)) return cursor.getLong(index)
            }
        }
        return null
    }
}
