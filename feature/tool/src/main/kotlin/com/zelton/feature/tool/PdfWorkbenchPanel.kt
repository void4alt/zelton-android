package com.zelton.feature.tool

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonFileItem
import com.zelton.designsystem.components.ZeltonFilePicker
import com.zelton.designsystem.components.ZeltonLoadingIndicator
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class PdfPageThumb(
    val pageNumber: Int,
    val bitmap: Bitmap
)

private data class PdfWorkbenchThumbs(
    val totalPages: Int,
    val thumbnails: List<PdfPageThumb>,
    val truncated: Boolean
)

@Composable
private fun rememberPdfWorkbenchThumbnails(uriString: String?): PdfWorkbenchThumbs? {
    val context = LocalContext.current
    return produceState<PdfWorkbenchThumbs?>(initialValue = null, uriString) {
        if (uriString.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            renderPdfThumbnails(context, uriString, maxRender = 24)
        }
    }.value
}

private fun renderPdfThumbnails(context: Context, uriString: String, maxRender: Int): PdfWorkbenchThumbs? =
    runCatching {
        val uri = Uri.parse(uriString)
        val pfd = if (uri.scheme == "file") {
            ParcelFileDescriptor.open(File(uri.path ?: ""), ParcelFileDescriptor.MODE_READ_ONLY)
        } else {
            context.contentResolver.openFileDescriptor(uri, "r")
        } ?: return@runCatching null

        pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                val count = renderer.pageCount
                val renderCount = count.coerceAtMost(maxRender)
                val list = ArrayList<PdfPageThumb>(renderCount)
                for (i in 0 until renderCount) {
                    renderer.openPage(i).use { page ->
                        val targetW = 240
                        val scale = (targetW.toFloat() / page.width.coerceAtLeast(1)).coerceAtMost(2f)
                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        list.add(PdfPageThumb(pageNumber = i + 1, bitmap = bmp))
                    }
                }
                PdfWorkbenchThumbs(
                    totalPages = count,
                    thumbnails = list,
                    truncated = count > maxRender
                )
            }
        }
    }.getOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfWorkbenchPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickPdf: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val selectedFile = state.selectedFiles.firstOrNull()
    val thumbs = rememberPdfWorkbenchThumbnails(selectedFile?.uriString)

    val optionKey = when (def.id) {
        "pdf_split" -> "range"
        "pdf_delete_pages" -> "pages"
        else -> "order"
    }

    var selectedPages by remember(selectedFile?.uriString, def.id) { mutableStateOf(setOf<Int>()) }
    var pageOrder by remember(selectedFile?.uriString, thumbs?.totalPages, def.id) {
        mutableStateOf((1..(thumbs?.totalPages ?: 0)).toList())
    }

    LaunchedEffect(thumbs?.totalPages, selectedFile?.uriString) {
        val count = thumbs?.totalPages ?: 0
        if (count > 0 && def.id == "pdf_reorder" && pageOrder.size != count) {
            pageOrder = (1..count).toList()
        }
    }

    val applySelectionToOption: (Set<Int>) -> Unit = { set ->
        selectedPages = set
        val formatted = compressPageRanges(set)
        if (formatted.isNotEmpty()) {
            onOptionChanged(optionKey, formatted)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        val pickerItems = state.selectedFiles.mapIndexed { idx, f ->
            val pagesSuffix = thumbs?.totalPages?.let { " · $it pages" }.orEmpty()
            val sz = if (f.sizeBytes >= 0) SafFileHelper.formatBytes(f.sizeBytes) else "Unknown size"
            ZeltonFileItem(
                id = "${idx}_${f.uriString}",
                displayName = f.displayName,
                metadataText = "$sz$pagesSuffix"
            )
        }

        ZeltonFilePicker(
            title = "PDF Document",
            files = pickerItems,
            isMulti = false,
            emptyHint = "Select a PDF document to inspect page thumbnails and pick or reorder pages visually.",
            onPickFiles = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPickPdf()
            },
            onRemoveFile = onRemoveFile,
            pickButtonLabel = if (selectedFile == null) "Choose PDF" else "Change PDF"
        )

        if (def.id == "pdf_split") {
            val mode = state.options["mode"] ?: "Extract Range"
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Text("Split Mode", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Spacer(Modifier.height(ZeltonSpacing.sm))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    listOf("Extract Range", "Every Page Separately").forEach { choice ->
                        ZeltonCategoryChip(
                            label = choice,
                            selected = mode == choice,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOptionChanged("mode", choice)
                            }
                        )
                    }
                }
            }
        }

        if (selectedFile != null) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (def.id) {
                            "pdf_delete_pages" -> "Tap Pages to Delete"
                            "pdf_reorder" -> "Reorder Pages Visually"
                            else -> "Tap Pages to Extract"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    if (thumbs != null) {
                        Text(
                            text = "${thumbs.totalPages} pages",
                            style = ZeltonMonoStyle,
                            color = colors.primaryAccent
                        )
                    }
                }

                Spacer(Modifier.height(ZeltonSpacing.sm))

                if (def.id == "pdf_reorder") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        ZeltonCategoryChip(
                            label = "Reverse Order",
                            selected = state.options[optionKey] == "reverse",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                pageOrder = pageOrder.reversed()
                                onOptionChanged(optionKey, "reverse")
                            },
                            leadingIcon = Icons.Rounded.SwapHoriz
                        )
                        ZeltonCategoryChip(
                            label = "Reset 1..N",
                            selected = false,
                            onClick = {
                                val count = thumbs?.totalPages ?: 0
                                val resetList = (1..count).toList()
                                pageOrder = resetList
                                if (resetList.isNotEmpty()) {
                                    onOptionChanged(optionKey, resetList.joinToString(","))
                                }
                            }
                        )
                    }
                } else if (thumbs != null && thumbs.totalPages > 0) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        ZeltonTextButton(
                            text = "Select Odd",
                            onClick = {
                                applySelectionToOption((1..thumbs.totalPages).filter { it % 2 == 1 }.toSet())
                            }
                        )
                        ZeltonTextButton(
                            text = "Select Even",
                            onClick = {
                                applySelectionToOption((1..thumbs.totalPages).filter { it % 2 == 0 }.toSet())
                            }
                        )
                        ZeltonTextButton(
                            text = "Select All",
                            onClick = {
                                applySelectionToOption((1..thumbs.totalPages).toSet())
                            }
                        )
                        if (selectedPages.isNotEmpty()) {
                            ZeltonTextButton(
                                text = "Clear",
                                onClick = {
                                    selectedPages = emptySet()
                                    onOptionChanged(optionKey, "")
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(ZeltonSpacing.sm))

                when {
                    thumbs == null -> ZeltonLoadingIndicator(message = "Rendering PDF page thumbnails…")
                    thumbs.thumbnails.isEmpty() -> Text(
                        text = "No pages could be rendered from this PDF.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    else -> {
                        val thumbByPage = remember(thumbs) { thumbs.thumbnails.associateBy { it.pageNumber } }
                        val orderedList = if (def.id == "pdf_reorder" && pageOrder.isNotEmpty()) {
                            pageOrder.mapNotNull { p -> thumbByPage[p] }
                        } else {
                            thumbs.thumbnails
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            maxItemsInEachRow = 3
                        ) {
                            orderedList.forEachIndexed { visualIdx, thumb ->
                                val isSelected = thumb.pageNumber in selectedPages
                                val accentBorder = when {
                                    def.id == "pdf_delete_pages" && isSelected -> colors.error
                                    isSelected -> colors.primaryAccent
                                    else -> colors.border
                                }
                                Surface(
                                    shape = ZeltonTheme.shapes.input,
                                    color = colors.surfaceElevated,
                                    border = BorderStroke(if (isSelected) 2.dp else ZeltonSpacing.borderWidth, accentBorder),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .width(104.dp)
                                        .clickable(enabled = def.id != "pdf_reorder") {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = if (isSelected) {
                                                selectedPages - thumb.pageNumber
                                            } else {
                                                selectedPages + thumb.pageNumber
                                            }
                                            applySelectionToOption(next)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(ZeltonSpacing.xs),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            Image(
                                                bitmap = thumb.bitmap.asImageBitmap(),
                                                contentDescription = "Page ${thumb.pageNumber}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(116.dp)
                                                    .clip(ZeltonTheme.shapes.small)
                                                    .background(colors.backgroundSecondary)
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = if (def.id == "pdf_delete_pages") Icons.Rounded.DeleteOutline else Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = if (def.id == "pdf_delete_pages") colors.error else colors.primaryAccent,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(20.dp)
                                                        .background(colors.backgroundPrimary.copy(alpha = 0.85f), CircleShape)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Page ${thumb.pageNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) accentBorder else colors.textPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                        if (def.id == "pdf_reorder") {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (visualIdx > 0) {
                                                            val mutable = pageOrder.toMutableList()
                                                            val item = mutable.removeAt(visualIdx)
                                                            mutable.add(visualIdx - 1, item)
                                                            pageOrder = mutable
                                                            onOptionChanged(optionKey, mutable.joinToString(","))
                                                        }
                                                    },
                                                    enabled = visualIdx > 0,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move earlier", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (visualIdx < orderedList.lastIndex) {
                                                            val mutable = pageOrder.toMutableList()
                                                            val item = mutable.removeAt(visualIdx)
                                                            mutable.add(visualIdx + 1, item)
                                                            pageOrder = mutable
                                                            onOptionChanged(optionKey, mutable.joinToString(","))
                                                        }
                                                    },
                                                    enabled = visualIdx < orderedList.lastIndex,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move later", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (thumbs.truncated) {
                            Spacer(Modifier.height(ZeltonSpacing.sm))
                            Text(
                                text = "Showing first 24 of ${thumbs.totalPages} pages. Type any page numbers below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(ZeltonSpacing.md))
                val fieldLabel = when (def.id) {
                    "pdf_split" -> "Page Range (e.g. 1-3,5)"
                    "pdf_delete_pages" -> "Pages to Delete (e.g. 2,4-5)"
                    else -> "Page Order (e.g. 3,1,2 or 'reverse')"
                }
                OutlinedTextField(
                    value = state.options[optionKey].orEmpty(),
                    onValueChange = { onOptionChanged(optionKey, it) },
                    label = { Text(fieldLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                    shape = ZeltonTheme.shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primaryAccent,
                        unfocusedBorderColor = colors.border,
                        cursorColor = colors.primaryAccent
                    )
                )
            }
        }

        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                focusManager.clearFocus()
                keyboard?.hide()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunNow()
            },
            enabled = !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.PictureAsPdf,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Processing PDF…",
                subtitle = state.progressMessage.ifBlank { "Writing PDF on-device" },
                progress = state.progress
            )
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(message = res.message, line = res.line, column = res.column)
            is ToolExecutionResult.FileOutput -> {
                if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Text(
                        text = res.message.ifBlank { "PDF Ready" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                        res.files.forEach { file ->
                            PdfOutputPreviewCard(file = file, onClick = { onViewFile(file) })
                            FileOutputActionRow(
                                file = file,
                                onSave = { onSaveFile(file) },
                                onShare = { onShareFile(file) },
                                onView = { onViewFile(file) }
                            )
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

private fun compressPageRanges(pages: Set<Int>): String {
    if (pages.isEmpty()) return ""
    val sorted = pages.sorted()
    val ranges = mutableListOf<String>()
    var start = sorted.first()
    var prev = start
    for (i in 1 until sorted.size) {
        val cur = sorted[i]
        if (cur == prev + 1) {
            prev = cur
        } else {
            ranges.add(if (start == prev) "$start" else "$start-$prev")
            start = cur
            prev = cur
        }
    }
    ranges.add(if (start == prev) "$start" else "$start-$prev")
    return ranges.joinToString(",")
}
