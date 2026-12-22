package com.zelton.feature.tool

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonLoadingIndicator
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.min

private data class TextInspectionPayload(
    val text: String,
    val totalBytes: Long,
    val truncated: Boolean
)

private data class ZipArchiveEntrySummary(
    val path: String,
    val uncompressedBytes: Long,
    val compressedBytes: Long,
    val inferredMime: String
)

private data class ZipInspectionSummary(
    val entries: List<ZipArchiveEntrySummary>,
    val totalUncompressed: Long,
    val truncatedCount: Boolean
)

private sealed interface ZipEntryPreviewContent {
    data class TextPreview(val text: String, val truncated: Boolean) : ZipEntryPreviewContent
    data class ImagePreview(val bitmap: Bitmap) : ZipEntryPreviewContent
    data class BinaryInfo(val message: String) : ZipEntryPreviewContent
}

private data class BinaryHexSummary(
    val sha256: String,
    val hexLines: List<String>
)

@Composable
internal fun OutputFileViewerDialog(
    file: GeneratedFile,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val colors = ZeltonTheme.colors
    val effectiveMime = remember(file) {
        val m = file.mimeType.lowercase(Locale.ROOT)
        if (m.isBlank() || m == "application/octet-stream") {
            SafFileHelper.inferMimeType(file.displayName)
        } else {
            m
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(ZeltonSpacing.md),
            shape = ZeltonTheme.shapes.large,
            color = colors.backgroundPrimary,
            border = BorderStroke(1.2.dp, colors.border)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.backgroundSecondary)
                        .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$effectiveMime · ${SafFileHelper.formatBytes(file.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onSave) {
                        Icon(Icons.Rounded.Download, contentDescription = "Save", tint = colors.primaryAccent)
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textPrimary)
                    }
                }
                HorizontalDivider(thickness = ZeltonSpacing.borderWidth, color = colors.borderSubtle)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(ZeltonSpacing.md)
                ) {
                    when {
                        effectiveMime.startsWith("image/") -> {
                            ImageViewerPane(file = file)
                        }
                        effectiveMime == "application/pdf" -> {
                            PdfViewerPane(file = file)
                        }
                        effectiveMime == "application/zip" || file.displayName.endsWith(".zip", ignoreCase = true) -> {
                            ZipArchiveViewerPane(file = file)
                        }
                        effectiveMime == "text/csv" || file.displayName.endsWith(".csv", ignoreCase = true) -> {
                            CsvFileViewerPane(file = file)
                        }
                        isTextLikeMime(effectiveMime, file.displayName) -> {
                            TextFileViewerPane(file = file, isJson = effectiveMime.contains("json"))
                        }
                        effectiveMime.startsWith("audio/") -> {
                            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                                AudioOutputPreviewCard(file = file)
                            }
                        }
                        effectiveMime.startsWith("video/") -> {
                            VideoViewerPane(file = file)
                        }
                        else -> {
                            BinaryHexViewerPane(file = file)
                        }
                    }
                }

                HorizontalDivider(thickness = ZeltonSpacing.borderWidth, color = colors.borderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.backgroundSecondary)
                        .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonOutlinedButton(
                        text = "Share",
                        onClick = onShare,
                        leadingIcon = Icons.Rounded.Share,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonPrimaryButton(
                        text = "Save File",
                        onClick = onSave,
                        leadingIcon = Icons.Rounded.Download,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageViewerPane(file: GeneratedFile) {
    val colors = ZeltonTheme.colors
    val context = LocalContext.current
    var zoomed by remember { mutableStateOf(false) }
    var playingGif by remember(file.filePath) { mutableStateOf(true) }
    var coilLoaded by remember(file.filePath) { mutableStateOf(false) }
    val isGif = remember(file) {
        file.mimeType.equals("image/gif", ignoreCase = true) ||
            file.displayName.endsWith(".gif", ignoreCase = true)
    }
    val dims by produceState<ImageMetadataInfo?>(initialValue = null, file.filePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(file.filePath)
                if (!target.exists()) return@runCatching null
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(target.absolutePath, opts)
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    ImageMetadataInfo(opts.outWidth, opts.outHeight)
                } else null
            }.getOrNull()
        }
    }
    val gifFrameCount by produceState<Int?>(initialValue = null, file.filePath, isGif) {
        if (!isGif) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            countGifFramesFast(File(file.filePath))
        }
    }
    val fallbackBitmap by produceState<Bitmap?>(initialValue = null, file.filePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(file.filePath)
                if (!target.exists()) return@runCatching null
                decodePreviewBitmap(context, Uri.fromFile(target).toString(), 1080)
            }.getOrNull()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
        ) {
            if (isGif) {
                Surface(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    shape = RoundedCornerShape(6.dp),
                    color = colors.primaryAccent
                ) {
                    val statusWord = if (playingGif) "PLAYING" else "PAUSED"
                    val frameSuffix = gifFrameCount?.let { " · ${it}f" }.orEmpty()
                    Text(
                        text = "ANIMATED GIF$frameSuffix · $statusWord",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = dims?.let { "${it.width} × ${it.height} px" } ?: "Image preview",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            if (isGif) {
                ZeltonTextButton(
                    text = if (playingGif) "Pause" else "Play",
                    onClick = { playingGif = !playingGif }
                )
            }
            ZeltonTextButton(
                text = if (zoomed) "Fit screen" else "Zoom 2x",
                onClick = { zoomed = !zoomed },
                leadingIcon = if (zoomed) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn
            )
        }

        val imageRequest = remember(file.filePath, context) {
            ImageRequest.Builder(context)
                .data(File(file.filePath))
                .allowHardware(false)
                .build()
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(ZeltonTheme.shapes.input)
                .background(colors.surfaceCard)
                .let { base ->
                    if (zoomed) {
                        base
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                    } else base
                },
            contentAlignment = Alignment.Center
        ) {
            val contentMod = if (zoomed) {
                Modifier
                    .width(maxWidth)
                    .height(720.dp)
                    .graphicsLayer {
                        scaleX = 1.75f
                        scaleY = 1.75f
                    }
                    .clickable { zoomed = false }
            } else {
                Modifier
                    .width(maxWidth)
                    .height(maxHeight)
                    .clickable { zoomed = true }
            }

            if ((isGif && !playingGif) || !coilLoaded) {
                fallbackBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = file.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = contentMod
                    )
                }
            }
            if (!isGif || playingGif) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = file.displayName,
                    contentScale = ContentScale.Fit,
                    onSuccess = { coilLoaded = true },
                    onError = { coilLoaded = false },
                    modifier = contentMod
                )
            }
        }
    }
}

@Composable
private fun PdfViewerPane(file: GeneratedFile) {
    val colors = ZeltonTheme.colors
    var currentPage by remember(file.filePath) { mutableIntStateOf(0) }
    var pageCount by remember(file.filePath) { mutableIntStateOf(0) }
    var renderedBitmap by remember(file.filePath) { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember(file.filePath) { mutableStateOf<String?>(null) }

    LaunchedEffect(file.filePath, currentPage) {
        withContext(Dispatchers.IO) {
            runCatching {
                val target = File(file.filePath)
                ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount
                        val safePage = currentPage.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                        if (renderer.pageCount > 0) {
                            renderer.openPage(safePage).use { page ->
                                val targetW = 1080
                                val scale = (targetW.toFloat() / page.width.coerceAtLeast(1)).coerceIn(1f, 3f)
                                val bmpW = (page.width * scale).toInt().coerceAtLeast(1)
                                val bmpH = (page.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                renderedBitmap = bmp
                            }
                        }
                    }
                }
            }.onFailure { errMsg ->
                errorMsg = errMsg.message
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZeltonOutlinedButton(
                text = "Prev",
                onClick = { if (currentPage > 0) currentPage-- },
                enabled = currentPage > 0,
                leadingIcon = Icons.AutoMirrored.Rounded.NavigateBefore
            )
            Text(
                text = if (pageCount > 0) "Page ${currentPage + 1} / $pageCount" else "Loading PDF…",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary
            )
            ZeltonOutlinedButton(
                text = "Next",
                onClick = { if (currentPage + 1 < pageCount) currentPage++ },
                enabled = currentPage + 1 < pageCount,
                leadingIcon = Icons.AutoMirrored.Rounded.NavigateNext
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(ZeltonTheme.shapes.input)
                .background(colors.surfaceElevated)
                .verticalScroll(rememberScrollState())
                .padding(ZeltonSpacing.sm),
            contentAlignment = Alignment.Center
        ) {
            when {
                errorMsg != null -> Text(
                    text = "Unable to render PDF: $errorMsg",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.error
                )
                renderedBitmap != null -> Image(
                    bitmap = renderedBitmap!!.asImageBitmap(),
                    contentDescription = "PDF page ${currentPage + 1}",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                )
                else -> ZeltonLoadingIndicator(message = "Rendering PDF page…")
            }
        }
    }
}

@Composable
private fun ZipArchiveViewerPane(file: GeneratedFile) {
    val colors = ZeltonTheme.colors
    var selectedEntry by remember(file.filePath) { mutableStateOf<ZipArchiveEntrySummary?>(null) }

    val summary by produceState<ZipInspectionSummary?>(initialValue = null, file.filePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val entries = mutableListOf<ZipArchiveEntrySummary>()
                var totalUncomp = 0L
                var truncated = false
                ZipInputStream(File(file.filePath).inputStream()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            if (entries.size >= 500) {
                                truncated = true
                                break
                            }
                            var size = entry.size
                            if (size < 0L) {
                                val buf = ByteArray(8192)
                                var counted = 0L
                                while (true) {
                                    val r = zis.read(buf)
                                    if (r <= 0) break
                                    counted += r
                                }
                                size = counted
                            }
                            totalUncomp += size
                            val name = entry.name.replace('\\', '/')
                            entries.add(
                                ZipArchiveEntrySummary(
                                    path = name,
                                    uncompressedBytes = size,
                                    compressedBytes = entry.compressedSize.coerceAtLeast(0L),
                                    inferredMime = SafFileHelper.inferMimeType(name)
                                )
                            )
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                ZipInspectionSummary(entries, totalUncomp, truncated)
            }.getOrNull()
        }
    }

    val entryPreview by produceState<ZipEntryPreviewContent?>(initialValue = null, file.filePath, selectedEntry) {
        val target = selectedEntry
        if (target == null) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                ZipInputStream(File(file.filePath).inputStream()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name.replace('\\', '/') == target.path) {
                            val out = ByteArrayOutputStream()
                            val buf = ByteArray(8192)
                            var total = 0L
                            var capped = false
                            while (true) {
                                val r = zis.read(buf)
                                if (r <= 0) break
                                if (total + r > 1024 * 1024) {
                                    capped = true
                                    break
                                }
                                out.write(buf, 0, r)
                                total += r
                            }
                            val bytes = out.toByteArray()
                            return@use when {
                                target.inferredMime.startsWith("image/") -> {
                                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    if (bmp != null) ZipEntryPreviewContent.ImagePreview(bmp)
                                    else ZipEntryPreviewContent.BinaryInfo("Unable to decode image bytes (${SafFileHelper.formatBytes(total)})")
                                }
                                isTextLikeMime(target.inferredMime, target.path) -> {
                                    ZipEntryPreviewContent.TextPreview(
                                        text = bytes.toString(Charsets.UTF_8),
                                        truncated = capped
                                    )
                                }
                                else -> {
                                    ZipEntryPreviewContent.BinaryInfo(
                                        "Binary entry (${target.inferredMime}, ${SafFileHelper.formatBytes(target.uncompressedBytes)}). Run Extract ZIP to export into a folder."
                                    )
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                    ZipEntryPreviewContent.BinaryInfo("Entry not found")
                }
            }.getOrElse { ZipEntryPreviewContent.BinaryInfo("Preview failed: ${it.message}") }
        }
    }

    val data = summary
    if (data == null) {
        ZeltonLoadingIndicator(message = "Reading ZIP contents…")
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        StatSummaryStrip(
            stats = listOf(
                StatItem("Files", data.entries.size.toString() + if (data.truncatedCount) "+" else ""),
                StatItem("Uncompressed", SafFileHelper.formatBytes(data.totalUncompressed)),
                StatItem("ZIP Size", SafFileHelper.formatBytes(file.sizeBytes))
            )
        )

        if (selectedEntry != null) {
            ZeltonCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedEntry!!.path,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.primaryAccent,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ZeltonTextButton(text = "Back to list", onClick = { selectedEntry = null })
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                when (val preview = entryPreview) {
                    null -> ZeltonLoadingIndicator(message = "Loading entry preview…")
                    is ZipEntryPreviewContent.ImagePreview -> Image(
                        bitmap = preview.bitmap.asImageBitmap(),
                        contentDescription = selectedEntry!!.path,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(ZeltonTheme.shapes.input)
                            .background(colors.backgroundSecondary)
                    )
                    is ZipEntryPreviewContent.TextPreview -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(ZeltonTheme.shapes.input)
                            .background(colors.backgroundSecondary)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(ZeltonSpacing.sm)
                    ) {
                        Text(
                            text = preview.text + if (preview.truncated) "\n…(truncated preview)" else "",
                            style = ZeltonMonoStyle.copy(color = colors.textPrimary)
                        )
                    }
                    is ZipEntryPreviewContent.BinaryInfo -> Text(
                        text = preview.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        Text(
            text = "Tap an archive entry to inspect its contents:",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
        ) {
            items(data.entries, key = { it.path }) { item ->
                Surface(
                    onClick = { selectedEntry = item },
                    shape = ZeltonTheme.shapes.input,
                    color = colors.surfaceCard,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        Icon(
                            imageVector = when {
                                item.inferredMime.startsWith("image/") -> Icons.Rounded.Image
                                item.inferredMime == "application/zip" -> Icons.Rounded.FolderZip
                                else -> Icons.Rounded.Description
                            },
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.path,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.inferredMime} · ${SafFileHelper.formatBytes(item.uncompressedBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CsvFileViewerPane(file: GeneratedFile) {
    val colors = ZeltonTheme.colors
    var tableMode by remember { mutableStateOf(true) }
    val payload by produceState<TextInspectionPayload?>(initialValue = null, file.filePath) {
        value = withContext(Dispatchers.IO) { readTextPreviewSafe(file.filePath) }
    }
    val data = payload ?: run {
        ZeltonLoadingIndicator(message = "Loading CSV preview…")
        return
    }
    val rows = remember(data.text) {
        data.text.lineSequence()
            .filter { it.isNotBlank() }
            .take(150)
            .map { parseCsvRowSimple(it) }
            .toList()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZeltonCategoryChip(label = "Table", selected = tableMode, onClick = { tableMode = true })
            ZeltonCategoryChip(label = "Raw Text", selected = !tableMode, onClick = { tableMode = false })
        }

        if (!tableMode || rows.isEmpty()) {
            LineNumberedCodeBlock(text = data.text, truncated = data.truncated, modifier = Modifier.weight(1f))
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(ZeltonTheme.shapes.input)
                    .background(colors.surfaceCard)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rows.forEachIndexed { rIdx, cols ->
                    Row(
                        modifier = Modifier
                            .background(if (rIdx == 0) colors.surfaceElevated else Color.Transparent)
                            .padding(vertical = 4.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        cols.forEach { cell ->
                            Text(
                                text = cell,
                                style = ZeltonMonoStyle.copy(
                                    fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (rIdx == 0) colors.primaryAccent else colors.textPrimary
                                ),
                                modifier = Modifier.width(128.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (rIdx == 0) {
                        HorizontalDivider(color = colors.border)
                    }
                }
            }
        }
    }
}

@Composable
private fun TextFileViewerPane(file: GeneratedFile, isJson: Boolean) {
    val clipboard = LocalClipboardManager.current
    val payload by produceState<TextInspectionPayload?>(initialValue = null, file.filePath) {
        value = withContext(Dispatchers.IO) { readTextPreviewSafe(file.filePath) }
    }
    val data = payload ?: run {
        ZeltonLoadingIndicator(message = "Loading text preview…")
        return
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isJson) "JSON Preview" else "Text / Code Preview",
                style = MaterialTheme.typography.titleSmall,
                color = ZeltonTheme.colors.textSecondary
            )
            ZeltonTextButton(
                text = "Copy",
                onClick = { clipboard.setText(AnnotatedString(data.text)) },
                leadingIcon = Icons.Rounded.ContentCopy
            )
        }
        LineNumberedCodeBlock(
            text = data.text,
            truncated = data.truncated,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LineNumberedCodeBlock(
    text: String,
    truncated: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ZeltonTheme.colors
    val lines = remember(text) { text.lines().take(1200) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ZeltonTheme.shapes.input)
            .background(colors.surfaceCard)
            .verticalScroll(rememberScrollState())
            .horizontalScroll(rememberScrollState())
            .padding(ZeltonSpacing.md)
    ) {
        lines.forEachIndexed { idx, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                Text(
                    text = (idx + 1).toString().padStart(3, ' '),
                    style = ZeltonMonoStyle.copy(color = colors.textMuted)
                )
                Text(
                    text = line,
                    style = ZeltonMonoStyle.copy(color = colors.textPrimary)
                )
            }
        }
        if (truncated) {
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Text(
                text = "…Preview capped at first 128 KB",
                style = MaterialTheme.typography.labelSmall,
                color = colors.warning
            )
        }
    }
}

@Composable
private fun VideoViewerPane(file: GeneratedFile) {
    val colors = ZeltonTheme.colors
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        Text(
            text = "Video Player Preview",
            style = MaterialTheme.typography.titleSmall,
            color = colors.textSecondary
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(ZeltonTheme.shapes.input)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(Uri.fromFile(File(file.filePath)))
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun BinaryHexViewerPane(file: GeneratedFile) {
    val colors = ZeltonTheme.colors
    val summary by produceState<BinaryHexSummary?>(initialValue = null, file.filePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(file.filePath)
                val digest = MessageDigest.getInstance("SHA-256")
                val headBuf = ByteArray(512)
                var headLen = 0
                target.inputStream().use { input ->
                    val chunk = ByteArray(8192)
                    while (true) {
                        val r = input.read(chunk)
                        if (r <= 0) break
                        digest.update(chunk, 0, r)
                        if (headLen < headBuf.size) {
                            val toCopy = min(r, headBuf.size - headLen)
                            System.arraycopy(chunk, 0, headBuf, headLen, toCopy)
                            headLen += toCopy
                        }
                    }
                }
                val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
                val hexLines = buildList {
                    var offset = 0
                    while (offset < headLen) {
                        val end = min(offset + 8, headLen)
                        val slice = headBuf.copyOfRange(offset, end)
                        val hexPart = slice.joinToString(" ") { "%02X".format(it) }.padEnd(23, ' ')
                        val asciiPart = slice.map { b ->
                            val c = b.toInt() and 0xFF
                            if (c in 32..126) c.toChar() else '.'
                        }.joinToString("")
                        add("%04X: %s | %s".format(offset, hexPart, asciiPart))
                        offset += 8
                    }
                }
                BinaryHexSummary(sha256 = shaHex, hexLines = hexLines)
            }.getOrNull()
        }
    }

    val data = summary ?: run {
        ZeltonLoadingIndicator(message = "Inspecting binary payload…")
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        ZeltonCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "SHA-256 Checksum",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = data.sha256,
                style = ZeltonMonoStyle.copy(color = colors.primaryAccent)
            )
        }
        Text(
            text = "Header Hex Dump (first 512 bytes)",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(ZeltonTheme.shapes.input)
                .background(colors.surfaceCard)
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(ZeltonSpacing.md)
        ) {
            data.hexLines.forEach { line ->
                Text(text = line, style = ZeltonMonoStyle.copy(color = colors.textPrimary))
            }
        }
    }
}

private fun isTextLikeMime(mime: String, name: String): Boolean {
    if (mime.startsWith("text/") || mime.contains("json") || mime.contains("xml") ||
        mime.contains("javascript") || mime.contains("sql") || mime.contains("yaml")
    ) {
        return true
    }
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return ext in setOf("txt", "log", "json", "csv", "xml", "html", "htm", "css", "js", "md", "yaml", "yml", "sql", "kt", "java", "py", "sh", "ini", "cfg")
}

private fun readTextPreviewSafe(path: String): TextInspectionPayload {
    val target = File(path)
    if (!target.exists() || !target.isFile) {
        return TextInspectionPayload("File unavailable", 0L, false)
    }
    val maxBytes = 128 * 1024
    val len = target.length()
    val bytes = ByteArray(min(len.toInt().coerceAtLeast(0), maxBytes))
    target.inputStream().use { input ->
        var read = 0
        while (read < bytes.size) {
            val r = input.read(bytes, read, bytes.size - read)
            if (r <= 0) break
            read += r
        }
    }
    return TextInspectionPayload(
        text = bytes.toString(Charsets.UTF_8),
        totalBytes = len,
        truncated = len > maxBytes
    )
}

private fun parseCsvRowSimple(line: String): List<String> {
    val cells = mutableListOf<String>()
    val cur = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
        val c = line[i]
        when {
            c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                cur.append('"')
                i++
            }
            c == '"' -> inQuotes = !inQuotes
            c == ',' && !inQuotes -> {
                cells.add(cur.toString())
                cur.clear()
            }
            else -> cur.append(c)
        }
        i++
    }
    cells.add(cur.toString())
    return cells
}

private fun countGifFramesFast(file: File): Int? = runCatching {
    val bytes = file.readBytes()
    if (bytes.size < 13) return null
    val packed = bytes[10].toInt() and 0xFF
    var pos = 13
    if ((packed and 0x80) != 0) {
        pos += 3 * (1 shl ((packed and 0x07) + 1))
    }
    var frames = 0
    while (pos < bytes.size) {
        when (bytes[pos].toInt() and 0xFF) {
            0x2C -> {
                frames++
                if (pos + 10 > bytes.size) break
                val lPacked = bytes[pos + 9].toInt() and 0xFF
                pos += 10
                if ((lPacked and 0x80) != 0) {
                    pos += 3 * (1 shl ((lPacked and 0x07) + 1))
                }
                if (pos >= bytes.size) break
                pos++
                while (pos < bytes.size) {
                    val subLen = bytes[pos].toInt() and 0xFF
                    pos++
                    if (subLen == 0) break
                    pos += subLen
                }
            }
            0x21 -> {
                pos += 2
                while (pos < bytes.size) {
                    val subLen = bytes[pos].toInt() and 0xFF
                    pos++
                    if (subLen == 0) break
                    pos += subLen
                }
            }
            0x3B -> break
            else -> pos++
        }
    }
    frames.takeIf { it > 0 }
}.getOrNull()
