package app.zelton.feature.tool

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.zelton.designsystem.GardenFooter
import app.zelton.designsystem.GradientButton
import app.zelton.designsystem.LocalSnackbarHost
import app.zelton.designsystem.OfflinePill
import app.zelton.designsystem.OutputActions
import app.zelton.designsystem.ZeltonAmber
import app.zelton.designsystem.ZeltonBrushSoft
import app.zelton.designsystem.formatSize
import app.zelton.domain.ToolSpec
import kotlinx.coroutines.launch

private data class PendingSave(val name: String, val mime: String, val bytes: ByteArray)

class Exporter(
    private val context: Context,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val viewModel: ToolViewModel,
    private val toolId: String,
    private val snackbar: suspend (String) -> Unit,
    private val launchSave: (String, String, ByteArray) -> Unit
) {
    fun copy(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Zelton", text))
        scope.launch { snackbar("Copied to clipboard") }
    }

    fun save(name: String, mime: String, bytes: ByteArray) = launchSave(name, mime, bytes)

    fun saveText(name: String, text: String) = launchSave(name, "text/plain", text.toByteArray())

    fun share(name: String, mime: String, bytes: ByteArray) {
        scope.launch {
            val result = viewModel.stageExport(toolId, name, mime, bytes)
            result.onSuccess { file ->
                try {
                    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, "Share " + name))
                } catch (e: Exception) {
                    snackbar("Share failed: " + (e.message ?: "unknown"))
                }
            }.onFailure {
                snackbar("Share failed: " + (it.message ?: "unknown"))
            }
        }
    }
}

@Composable
fun rememberExporter(toolId: String, viewModel: ToolViewModel): Exporter {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHost = LocalSnackbarHost.current
    var pending by remember { mutableStateOf<PendingSave?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val request = pending
        pending = null
        if (uri != null && request != null) {
            scope.launch {
                viewModel.saveToUri(toolId, request.name, request.mime, request.bytes, uri)
                    .onSuccess { snackbarHost.showSnackbar("Saved " + it) }
                    .onFailure { snackbarHost.showSnackbar("Save failed: " + (it.message ?: "unknown")) }
            }
        }
    }
    return remember(toolId, viewModel) {
        Exporter(
            context = context,
            scope = scope,
            viewModel = viewModel,
            toolId = toolId,
            snackbar = { message -> snackbarHost.showSnackbar(message) },
            launchSave = { name, mime, bytes ->
                pending = PendingSave(name, mime, bytes)
                launcher.launch(name)
            }
        )
    }
}

@Composable
fun ToolPage(
    spec: ToolSpec,
    onBack: () -> Unit,
    toolViewModel: ToolViewModel =
        androidx.hilt.navigation.compose.hiltViewModel(),
    content: @Composable ColumnScope.() -> Unit
) {
    val favorite by toolViewModel.isFavorite(spec.id).collectAsStateWithLifecycle(initialValue = false)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text(
                    spec.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { toolViewModel.toggleFavorite(spec.id, !favorite) }) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = "Favorite",
                    tint = if (favorite) ZeltonAmber else MaterialTheme.colorScheme.outline
                )
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OfflinePill(spec.offline)
                Spacer(Modifier.width(8.dp))
                Text(
                    spec.category.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                spec.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            content()
            Spacer(Modifier.height(32.dp))
        }
        GardenFooter(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        )
    }
}

@Composable
fun PickerCard(
    label: String,
    hint: String,
    pickedName: String?,
    modifier: Modifier = Modifier,
    onPick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onPick)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ZeltonBrushSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        Text(if (pickedName != null) pickedName else label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun RunButton(label: String, enabled: Boolean, running: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier = modifier.fillMaxWidth()) {
        GradientButton(
            text = if (running) "Working..." else label,
            enabled = enabled && !running,
            icon = if (running) null else Icons.Rounded.PlayArrow,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (!running) onClick()
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun rememberExporterForTextActions(
    toolId: String,
    toolViewModel: ToolViewModel,
    output: String?,
    onReset: () -> Unit,
    fileName: String
) {
    val exporter = rememberExporter(toolId, toolViewModel)
    OutputActions(
        canCopy = !output.isNullOrEmpty(),
        canSave = !output.isNullOrEmpty(),
        canShare = !output.isNullOrEmpty(),
        canReset = output != null,
        onCopy = { output?.let { exporter.copy(it) } },
        onSave = { output?.let { exporter.saveText(fileName, it) } },
        onShare = { output?.let { exporter.share(fileName, "text/plain", it.toByteArray()) } },
        onReset = onReset
    )
}
