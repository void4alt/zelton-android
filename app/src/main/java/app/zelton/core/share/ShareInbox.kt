package app.zelton.core.share

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Holds a single file handed to Zelton from another app (share sheet or VIEW).
 * Consumed once by the UI, which turns the mime type into tool suggestions.
 */
object ShareInbox {

    data class SharedFile(val uri: Uri, val mime: String)

    private val _incoming = MutableStateFlow<SharedFile?>(null)
    val incoming: StateFlow<SharedFile?> = _incoming

    fun receive(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_SEND -> @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
            Intent.ACTION_VIEW -> intent.data
            else -> null
        }
        if (uri == null) return
        val mime = intent.type ?: "application/octet-stream"
        _incoming.value = SharedFile(uri, mime)
    }

    fun consume() {
        _incoming.value = null
    }
}
