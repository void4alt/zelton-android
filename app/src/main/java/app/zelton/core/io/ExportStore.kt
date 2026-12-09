package app.zelton.core.io

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportStore @Inject constructor(@ApplicationContext private val context: Context) {

    val exportsDir: File = File(context.cacheDir, "exports").apply { mkdirs() }

    fun write(bytes: ByteArray, name: String): File {
        val safe = sanitize(name)
        val file = File(exportsDir, safe)
        file.writeBytes(bytes)
        return file
    }

    fun read(path: String): ByteArray = File(path).readBytes()

    fun prepareCacheDir(sub: String): File = File(context.cacheDir, sub).apply { mkdirs() }

    private fun sanitize(name: String): String {
        val base = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val candidate = File(exportsDir, base)
        if (!candidate.exists()) return base
        val dot = base.lastIndexOf('.')
        val stem = if (dot > 0) base.substring(0, dot) else base
        val ext = if (dot > 0) base.substring(dot) else ""
        var i = 2
        while (true) {
            val next = "${stem}_$i$ext"
            if (!File(exportsDir, next).exists()) return next
            i++
        }
    }
}
