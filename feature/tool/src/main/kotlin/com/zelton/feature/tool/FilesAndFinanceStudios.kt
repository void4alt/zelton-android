package com.zelton.feature.tool

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.BeeMascot
import com.zelton.designsystem.components.BeeState
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonFileItem
import com.zelton.designsystem.components.ZeltonFilePicker
import com.zelton.designsystem.components.ZeltonLoadingIndicator
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

// =============================================================================
// 1. FILES & SECURITY STUDIO PRO
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FilesSecurityStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onOpenTextFileClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveFile: (String) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // File Input when applicable
        if (def.inputType != ToolInputType.NONE && def.inputType != ToolInputType.TEXT) {
            val isZipExtract = def.id == "files_zip" && state.options["mode"] == "Extract ZIP"
            val isMulti = def.inputType == ToolInputType.MULTI_FILE ||
                (def.id == "files_zip" && !isZipExtract)
            val mimes = if (isZipExtract) arrayOf("application/zip", "application/octet-stream", "*/*") else arrayOf("*/*")
            val pickerItems = state.selectedFiles.mapIndexed { idx, file ->
                val sizeLabel = if (file.sizeBytes >= 0L) SafFileHelper.formatBytes(file.sizeBytes) else "Unknown size"
                ZeltonFileItem(
                    id = "${idx}_${file.uriString}",
                    displayName = file.displayName,
                    metadataText = "${file.mimeType} · $sizeLabel"
                )
            }
            ZeltonFilePicker(
                title = if (isZipExtract) "Select ZIP Archive" else "Input Files",
                files = pickerItems,
                isMulti = isMulti,
                emptyHint = "No file selected yet. Processing stays on-device.",
                onPickFiles = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (isMulti) onPickMultiFiles(mimes) else onPickSingleFile(mimes)
                },
                onRemoveFile = { idx ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    state.selectedFiles.getOrNull(idx)?.uriString?.let(onRemoveFile)
                }
            )
        }

        // Options & specialized controls
        when (def.id) {
            "files_sha256_verify" -> {
                val algo = state.options["algorithm"] ?: "SHA-256"
                val expected = state.options["expectedHash"].orEmpty()
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                        Text("Verification Settings", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Text("Digest Algorithm", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("SHA-256", "SHA-512", "SHA-1", "MD5").forEach { choice ->
                            ZeltonCategoryChip(
                                label = choice,
                                selected = algo == choice,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOptionChanged("algorithm", choice)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Expected Trusted Hash", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        ZeltonTextButton(
                            text = "Paste",
                            leadingIcon = Icons.Rounded.ContentPaste,
                            onClick = {
                                val clip = clipboard.getText()?.text?.trim().orEmpty()
                                if (clip.isNotEmpty()) onOptionChanged("expectedHash", clip)
                            }
                        )
                    }
                    OutlinedTextField(
                        value = expected,
                        onValueChange = { onOptionChanged("expectedHash", it) },
                        placeholder = { Text("Paste publisher checksum…", style = ZeltonMonoStyle, color = colors.textMuted) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        singleLine = false,
                        maxLines = 3,
                        shape = ZeltonTheme.shapes.input,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.border,
                            cursorColor = colors.primaryAccent
                        )
                    )
                }
            }
            "files_secure_token" -> {
                FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                val format = state.options["format"] ?: "Base64URL"
                val len = state.options["bytesOrLen"]?.toFloatOrNull()?.roundToInt() ?: 32
                TokenEntropyMeterCard(format = format, length = len)
            }
            else -> {
                if (def.options.isNotEmpty()) {
                    FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                }
            }
        }

        // Run button + loading
        FilesRunButton(label = def.actionLabel, isRunning = state.isRunning, onRunNow = onRunNow)

        if (state.isRunning) {
            ZeltonLoadingIndicator(
                message = state.progressMessage.ifBlank { "Working on-device…" },
                progress = state.progress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Specialized result presentations
        when (val res = state.result) {
            is ToolExecutionResult.Error -> {
                ZeltonErrorBanner(message = res.message, line = res.line, column = res.column, modifier = Modifier.fillMaxWidth())
            }
            is ToolExecutionResult.TextOutput -> {
                when (def.id) {
                    "files_sha256_verify" -> ShaVerifyResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                    "files_type_detector" -> FileMagicDetectorResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                    "files_duplicate_finder" -> DuplicateFilesResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                    "files_secure_token" -> SecureTokenResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                    "files_inspector" -> FileInspectorResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                    else -> FilesStandardTextResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                }
            }
            is ToolExecutionResult.FileOutput -> {
                if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(22.dp))
                        Text(
                            text = res.message.ifBlank { "${res.files.size} file(s) ready" },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                    }
                    if (res.files.size > 1) {
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Text(
                            text = "Archive Contents (${res.files.size} entries)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                res.files.forEach { file ->
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        FileOutputActionRow(
                            file = file,
                            onSave = { onSaveFile(file) },
                            onShare = { onShareFile(file) },
                            onView = { onViewFile(file) }
                        )
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun TokenEntropyMeterCard(format: String, length: Int) {
    val colors = ZeltonTheme.colors
    val entropyBits = remember(format, length) {
        when {
            format.startsWith("Base64") || format.startsWith("Hex") -> length * 8.0
            format.startsWith("Alpha") -> length * log2(62.0)
            else -> {
                val words = (length / 4).coerceIn(4, 12)
                words * log2(48.0)
            }
        }.roundToInt()
    }
    val strength = when {
        entropyBits >= 200 -> "Fortress"
        entropyBits >= 128 -> "Very Strong"
        entropyBits >= 80 -> "Strong"
        else -> "Moderate"
    }
    val fraction = (entropyBits / 256f).coerceIn(0.15f, 1f)
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp))
                Text("Estimated Entropy", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
            Text("~$entropyBits bits · $strength", style = MaterialTheme.typography.labelLarge, color = colors.success)
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = colors.success,
            trackColor = colors.backgroundSecondary
        )
    }
}

@Composable
private fun ShaVerifyResultCard(
    res: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val lines = remember(res.text) { parseKvLines(res.text) }
    val statusLine = lines["Result"].orEmpty()
    val digest = lines["Computed Digest"].orEmpty()
    val isMatch = statusLine.startsWith("MATCH")
    val isMismatch = statusLine.startsWith("MISMATCH")

    val bannerBg = when {
        isMatch -> colors.successContainer
        isMismatch -> colors.errorContainer
        else -> colors.surfaceElevated
    }
    val bannerFg = when {
        isMatch -> colors.success
        isMismatch -> colors.error
        else -> colors.primaryAccent
    }
    val bannerIcon = if (isMismatch) Icons.Rounded.Warning else Icons.Rounded.Shield

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
        Surface(
            shape = ZeltonTheme.shapes.card,
            color = bannerBg,
            border = BorderStroke(1.5.dp, bannerFg.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                Icon(bannerIcon, contentDescription = null, tint = bannerFg, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isMatch -> "CHECKSUM MATCH"
                            isMismatch -> "CHECKSUM MISMATCH"
                            else -> "DIGEST COMPUTED"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = bannerFg
                    )
                    Text(statusLine, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }
        }
        if (digest.isNotEmpty()) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Computed ${lines["Algorithm"] ?: "Digest"}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Row {
                        IconButton(onClick = { onCopyText(digest) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Digest", tint = colors.primaryAccent)
                        }
                        IconButton(onClick = { onExportText(res) }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                        }
                        IconButton(onClick = { onShareText(res) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                        }
                    }
                }
                Surface(
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                ) {
                    Text(digest, style = ZeltonMonoStyle.copy(color = colors.textPrimary), modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.md))
                }
            }
        }
    }
}

@Composable
private fun FileMagicDetectorResultCard(
    res: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val kv = remember(res.text) { parseKvLines(res.text) }
    val spoofWarning = res.text.contains("WARNING:")
    val hexHeader = kv["Header Bytes (Hex)"].orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
        Surface(
            shape = ZeltonTheme.shapes.card,
            color = if (spoofWarning) colors.errorContainer else colors.successContainer,
            border = BorderStroke(1.5.dp, if (spoofWarning) colors.error else colors.success),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                Icon(
                    imageVector = if (spoofWarning) Icons.Rounded.Warning else Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = if (spoofWarning) colors.error else colors.success,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = if (spoofWarning) "SPOOF / MISMATCH DETECTED" else "SIGNATURE CONSISTENT",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (spoofWarning) colors.error else colors.success
                    )
                    Text(
                        text = "True Type: ${kv["Detected True Type"] ?: "Unknown"} (${kv["True MIME"] ?: "n/a"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }
        }
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Magic-Byte Forensic Details", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Row {
                    IconButton(onClick = { onCopyText(res.text) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent) }
                    IconButton(onClick = { onExportText(res) }) { Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary) }
                    IconButton(onClick = { onShareText(res) }) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary) }
                }
            }
            kv.filterKeys { it != "Header Bytes (Hex)" }.forEach { (k, v) ->
                KeyValueRowCompact(k, v)
            }
            if (hexHeader.isNotEmpty()) {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Text("Hex Header", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                ) {
                    Text(hexHeader, style = ZeltonMonoStyle.copy(color = colors.primaryAccent), modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.sm))
                }
            }
        }
    }
}

@Composable
private fun DuplicateFilesResultCard(
    res: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
        FilesStandardTextResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
    }
}

@Composable
private fun FileInspectorResultCard(
    res: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val kv = remember(res.text) { parseKvLines(res.text) }
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("File Metadata & Checksums", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row {
                    IconButton(onClick = { onCopyText(res.text) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent) }
                    IconButton(onClick = { onExportText(res) }) { Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary) }
                    IconButton(onClick = { onShareText(res) }) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary) }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            kv.forEach { (k, v) ->
                Surface(
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onCopyText(v) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(k, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            Text(v, style = ZeltonMonoStyle.copy(color = colors.textPrimary))
                        }
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $k", tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SecureTokenResultCard(
    res: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val tokens = remember(res.text) {
        res.text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Generated Tokens (${tokens.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row {
                    IconButton(onClick = { onCopyText(res.text) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy All", tint = colors.primaryAccent) }
                    IconButton(onClick = { onExportText(res) }) { Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary) }
                    IconButton(onClick = { onShareText(res) }) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary) }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                tokens.forEach { tok ->
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
                        modifier = Modifier.fillMaxWidth().clickable { onCopyText(tok) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tok, style = ZeltonMonoStyle.copy(color = colors.textPrimary), modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Token", tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesStandardTextResultCard(
    res: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BeeMascot(state = BeeState.SUCCESS, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(ZeltonSpacing.xs))
                Text("Output", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            Row {
                IconButton(onClick = { onCopyText(res.text) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent) }
                IconButton(onClick = { onExportText(res) }) { Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary) }
                IconButton(onClick = { onShareText(res) }) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary) }
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.backgroundSecondary,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
        ) {
            Text(res.text, style = ZeltonMonoStyle.copy(color = colors.textPrimary), modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.md))
        }
    }
}

// =============================================================================
// 2. UTILITY FINANCE & CLOCK STUDIO PRO
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UtilityFinanceClockStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onOpenTextFileClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveFile: (String) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val input = textFieldValue.text

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        when (def.id) {
            "util_loan_emi", "util_simple_interest", "util_compound_interest" -> {
                FinanceQuickPresetsCard(toolId = def.id, onOptionChanged = onOptionChanged)
                FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                FinanceLiveKpiAndChartCard(toolId = def.id, options = state.options)
            }
            "util_world_clock" -> {
                val is24h = (state.options["format24"] ?: "24-Hour") == "24-Hour"
                FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                UtilityTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onLoadSampleClick = onLoadSampleClick,
                    title = "Filter Cities / Time Zones",
                    placeholder = "Filter by city or zone (e.g. Tokyo, IST, UTC)…",
                    heightDp = 72
                )
                WorldClockLiveCards(filter = input, is24h = is24h)
            }
            "util_timezone_convert" -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Source Date & Time", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Row {
                            ZeltonTextButton(
                                text = "Use Now",
                                onClick = {
                                    val fromZone = runCatching { ZoneId.of(state.options["fromZone"] ?: "Asia/Kolkata") }.getOrElse { ZoneId.systemDefault() }
                                    val nowStr = ZonedDateTime.now(fromZone).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US))
                                    onTextFieldValueChange(TextFieldValue(nowStr))
                                }
                            )
                            ZeltonTextButton(
                                text = "Swap Zones",
                                leadingIcon = Icons.Rounded.SwapHoriz,
                                onClick = {
                                    val fromZ = state.options["fromZone"] ?: "Asia/Kolkata"
                                    val toZ = state.options["toZone"] ?: "America/New_York"
                                    onOptionChanged("fromZone", toZ)
                                    onOptionChanged("toZone", fromZ)
                                }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = textFieldValue,
                        onValueChange = onTextFieldValueChange,
                        placeholder = { Text("YYYY-MM-DD HH:mm", style = ZeltonMonoStyle, color = colors.textMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        shape = ZeltonTheme.shapes.input,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.border,
                            cursorColor = colors.primaryAccent
                        )
                    )
                }
                FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                TimeZoneLiveConvertCard(
                    raw = input,
                    fromZoneId = state.options["fromZone"] ?: "Asia/Kolkata",
                    toZoneId = state.options["toZone"] ?: "America/New_York",
                    onCopyText = onCopyText
                )
            }
            "util_percent" -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Quick Presets", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf("10% of 200" to ("10" to "200"), "18% GST on 1000" to ("18" to "1000"), "25% off 80" to ("25" to "80")).forEach { (label, pair) ->
                            ZeltonCategoryChip(
                                label = label,
                                selected = state.options["a"] == pair.first && state.options["b"] == pair.second,
                                onClick = {
                                    onOptionChanged("a", pair.first)
                                    onOptionChanged("b", pair.second)
                                }
                            )
                        }
                    }
                }
                FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                PercentageLiveGridCard(
                    a = state.options["a"]?.trim()?.toDoubleOrNull(),
                    b = state.options["b"]?.trim()?.toDoubleOrNull()
                )
            }
            "util_age" -> {
                UtilityTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onLoadSampleClick = onLoadSampleClick,
                    title = "Birth Date (YYYY-MM-DD)",
                    placeholder = "1998-06-15",
                    heightDp = 72
                )
                AgeLiveCard(birthStr = input)
            }
            "util_date" -> {
                UtilityTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onLoadSampleClick = onLoadSampleClick,
                    title = "Start Date (YYYY-MM-DD)",
                    placeholder = "2026-01-01",
                    heightDp = 72
                )
                FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                DateDifferenceLiveCard(
                    startStr = input,
                    endStr = state.options["endDate"].orEmpty(),
                    offsetStr = state.options["offsetDays"].orEmpty()
                )
            }
            "util_rng" -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Dice & Range Presets", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        listOf(
                            Triple("Coin (0-1)", "0", "1"),
                            Triple("D6 (1-6)", "1", "6"),
                            Triple("D20 (1-20)", "1", "20"),
                            Triple("1-100", "1", "100")
                        ).forEach { (label, mn, mx) ->
                            ZeltonCategoryChip(
                                label = label,
                                selected = state.options["min"] == mn && state.options["max"] == mx,
                                onClick = {
                                    onOptionChanged("min", mn)
                                    onOptionChanged("max", mx)
                                }
                            )
                        }
                    }
                }
                FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
            }
            else -> {
                if (def.inputType == ToolInputType.TEXT) {
                    UtilityTextInputCard(
                        def = def,
                        textFieldValue = textFieldValue,
                        onTextFieldValueChange = onTextFieldValueChange,
                        onPasteClick = onPasteClick,
                        onLoadSampleClick = onLoadSampleClick
                    )
                }
                if (def.options.isNotEmpty()) FilesOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
            }
        }

        FilesRunButton(label = def.actionLabel, isRunning = state.isRunning, onRunNow = onRunNow)

        if (state.isRunning) {
            ZeltonLoadingIndicator(
                message = state.progressMessage.ifBlank { "Calculating…" },
                progress = state.progress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> {
                ZeltonErrorBanner(message = res.message, line = res.line, column = res.column, modifier = Modifier.fillMaxWidth())
            }
            is ToolExecutionResult.TextOutput -> {
                if (def.id == "util_rng") {
                    RngRollChipsCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                } else {
                    if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                    FilesStandardTextResultCard(res = res, onCopyText = onCopyText, onExportText = onExportText, onShareText = onShareText)
                }
            }
            else -> Unit
        }
    }
}

private data class FinancePreset(val label: String, val a: String, val b: String, val c: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinanceQuickPresetsCard(toolId: String, onOptionChanged: (String, String) -> Unit) {
    val colors = ZeltonTheme.colors
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
            Text("Quick Scenarios", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        }
        Spacer(Modifier.height(ZeltonSpacing.xs))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            if (toolId == "util_loan_emi") {
                listOf(
                    FinancePreset("Home 8.5% · 20y", "3000000", "8.5", "240"),
                    FinancePreset("Car 9.5% · 5y", "800000", "9.5", "60"),
                    FinancePreset("Personal 12% · 3y", "200000", "12.0", "36")
                ).forEach { (lbl, p, r, m) ->
                    ZeltonCategoryChip(
                        label = lbl,
                        selected = false,
                        onClick = {
                            onOptionChanged("principal", p)
                            onOptionChanged("annualRate", r)
                            onOptionChanged("tenureMonths", m)
                        }
                    )
                }
            } else {
                listOf(
                    FinancePreset("10k @ 6% · 3y", "10000", "6.0", "3"),
                    FinancePreset("50k @ 8% · 5y", "50000", "8.0", "5"),
                    FinancePreset("100k @ 10% · 10y", "100000", "10.0", "10")
                ).forEach { (lbl, p, r, y) ->
                    ZeltonCategoryChip(
                        label = lbl,
                        selected = false,
                        onClick = {
                            onOptionChanged("principal", p)
                            onOptionChanged("rate", r)
                            onOptionChanged("years", y)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FinanceLiveKpiAndChartCard(toolId: String, options: Map<String, String>) {
    val colors = ZeltonTheme.colors
    val metrics = remember(toolId, options) {
        when (toolId) {
            "util_loan_emi" -> {
                val p = options["principal"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@remember null
                val rAnn = options["annualRate"]?.toDoubleOrNull()?.takeIf { it >= 0 } ?: return@remember null
                val n = options["tenureMonths"]?.toIntOrNull()?.takeIf { it > 0 } ?: return@remember null
                val r = rAnn / 12.0 / 100.0
                val emi = if (r == 0.0) p / n else (p * r * (1 + r).pow(n)) / ((1 + r).pow(n) - 1)
                val totalPay = emi * n
                val interest = (totalPay - p).coerceAtLeast(0.0)
                listOf(
                    StatItem("Monthly EMI", fmtMoney(emi)),
                    StatItem("Total Interest", fmtMoney(interest)),
                    StatItem("Total Payable", fmtMoney(totalPay))
                ) to (p to interest)
            }
            "util_simple_interest" -> {
                val p = options["principal"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@remember null
                val r = options["rate"]?.toDoubleOrNull()?.takeIf { it >= 0 } ?: return@remember null
                val t = options["years"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@remember null
                val interest = p * r * t / 100.0
                val total = p + interest
                listOf(
                    StatItem("Interest", fmtMoney(interest)),
                    StatItem("Principal", fmtMoney(p)),
                    StatItem("Maturity", fmtMoney(total))
                ) to (p to interest)
            }
            else -> {
                val p = options["principal"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@remember null
                val r = options["rate"]?.toDoubleOrNull()?.takeIf { it >= 0 } ?: return@remember null
                val t = options["years"]?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@remember null
                val freqStr = options["frequency"] ?: "Monthly (12)"
                val n = Regex("\\((\\d+)\\)").find(freqStr)?.groupValues?.get(1)?.toIntOrNull() ?: 12
                val amount = p * (1.0 + (r / 100.0) / n).pow(n * t)
                val interest = (amount - p).coerceAtLeast(0.0)
                listOf(
                    StatItem("Interest", fmtMoney(interest)),
                    StatItem("Principal", fmtMoney(p)),
                    StatItem("Maturity", fmtMoney(amount))
                ) to (p to interest)
            }
        }
    } ?: return

    val (stats, breakdown) = metrics
    val (principalVal, interestVal) = breakdown
    val totalVal = (principalVal + interestVal).coerceAtLeast(1.0)
    val principalFrac = (principalVal / totalVal).toFloat().coerceIn(0f, 1f)
    val interestFrac = (interestVal / totalVal).toFloat().coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        StatSummaryStrip(stats = stats)
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Principal vs Interest Split", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(ZeltonTheme.shapes.input)
                    .background(colors.backgroundSecondary)
            ) {
                val pW = size.width * principalFrac
                val iW = size.width * interestFrac
                drawRoundRect(
                    color = colors.primaryAccent,
                    topLeft = Offset.Zero,
                    size = Size(pW, size.height),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                if (iW > 0f) {
                    drawRect(
                        color = colors.secondaryAccent.copy(alpha = 0.72f),
                        topLeft = Offset(pW, 0f),
                        size = Size(iW, size.height)
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(colors.primaryAccent))
                    Text("Principal ${(principalFrac * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(colors.secondaryAccent.copy(alpha = 0.72f)))
                    Text("Interest ${(interestFrac * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun WorldClockLiveCards(filter: String, is24h: Boolean) {
    val colors = ZeltonTheme.colors
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val cities = remember {
        listOf(
            "UTC" to "UTC",
            "Mumbai (IST)" to "Asia/Kolkata",
            "London (GMT/BST)" to "Europe/London",
            "New York (ET)" to "America/New_York",
            "Tokyo (JST)" to "Asia/Tokyo",
            "Dubai (GST)" to "Asia/Dubai",
            "Sydney (AET)" to "Australia/Sydney"
        )
    }
    val q = filter.trim().lowercase(Locale.ROOT)
    val visible = cities.filter { (lbl, zid) ->
        q.isEmpty() || lbl.lowercase(Locale.ROOT).contains(q) || zid.lowercase(Locale.ROOT).contains(q)
    }
    val timeFmt = remember(is24h) {
        DateTimeFormatter.ofPattern(if (is24h) "HH:mm:ss" else "hh:mm:ss a", Locale.US)
    }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.US) }
    val instant = Instant.ofEpochMilli(nowMillis)

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
            Text("Live World Clocks", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
            visible.forEach { (label, zoneName) ->
                val zdt = instant.atZone(ZoneId.of(zoneName))
                val isDay = zdt.hour in 6..18
                Surface(
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (isDay) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDay) "Daytime" else "Night",
                                tint = if (isDay) colors.primaryAccent else colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                Text("${zdt.format(dateFmt)} · UTC${zdt.offset}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                        }
                        Text(
                            text = zdt.format(timeFmt),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = ZeltonMonoStyle.fontFamily),
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryAccent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeZoneLiveConvertCard(
    raw: String,
    fromZoneId: String,
    toZoneId: String,
    onCopyText: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val converted = remember(raw, fromZoneId, toZoneId) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return@remember null
        runCatching {
            val ldt = LocalDateTime.parse(cleaned.replace('T', ' '), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US))
            val srcZdt = ldt.atZone(ZoneId.of(fromZoneId))
            val dstZdt = srcZdt.withZoneSameInstant(ZoneId.of(toZoneId))
            srcZdt to dstZdt
        }.getOrNull()
    } ?: return

    val (src, dst) = converted
    val fmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm (zzz)", Locale.US) }
    val dstStr = dst.format(fmt)

    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Live Converted Time", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            IconButton(onClick = { onCopyText(dstStr) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
            }
        }
        Text("${src.zone} -> ${dst.zone}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        Spacer(Modifier.height(4.dp))
        Text(dstStr, style = MaterialTheme.typography.titleMedium.copy(fontFamily = ZeltonMonoStyle.fontFamily), color = colors.primaryAccent)
    }
}

@Composable
private fun PercentageLiveGridCard(a: Double?, b: Double?) {
    if (a == null || b == null || !a.isFinite() || !b.isFinite()) return
    val pctOf = (a / 100.0) * b
    val isWhatPct = if (b != 0.0) (a / b) * 100.0 else null
    val pctChange = if (a != 0.0) ((b - a) / a) * 100.0 else null
    StatSummaryStrip(
        stats = listOf(
            StatItem("${fmtCompact(a)}% of ${fmtCompact(b)}", fmtCompact(pctOf)),
            StatItem("${fmtCompact(a)} / ${fmtCompact(b)}", isWhatPct?.let { "${fmtCompact(it)}%" } ?: "n/a"),
            StatItem("% Change", pctChange?.let { "${fmtCompact(it)}%" } ?: "n/a"),
            StatItem("± ${fmtCompact(a)}%", "${fmtCompact(b - pctOf)} / ${fmtCompact(b + pctOf)}")
        )
    )
}

@Composable
private fun AgeLiveCard(birthStr: String) {
    val colors = ZeltonTheme.colors
    val ageInfo = remember(birthStr) {
        val birth = runCatching { LocalDate.parse(birthStr.trim()) }.getOrNull() ?: return@remember null
        val today = LocalDate.now()
        if (birth.isAfter(today)) return@remember null
        val period = Period.between(birth, today)
        val totalDays = ChronoUnit.DAYS.between(birth, today)
        var next = birth.withYear(today.year)
        if (!next.isAfter(today)) next = next.plusYears(1)
        val daysToNext = ChronoUnit.DAYS.between(today, next)
        Triple(period, totalDays, daysToNext to next)
    } ?: return

    val (period, totalDays, nextPair) = ageInfo
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Cake, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(20.dp))
            Text("${period.years} yrs, ${period.months} mos, ${period.days} days", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        StatSummaryStrip(
            stats = listOf(
                StatItem("Days Lived", totalDays.toString()),
                StatItem("Next Birthday", "${nextPair.first}d (${nextPair.second})")
            )
        )
    }
}

@Composable
private fun DateDifferenceLiveCard(startStr: String, endStr: String, offsetStr: String) {
    val info = remember(startStr, endStr, offsetStr) {
        val d1 = runCatching { LocalDate.parse(startStr.trim()) }.getOrNull() ?: return@remember null
        val d2 = runCatching { LocalDate.parse(endStr.trim()) }.getOrNull()
        val off = offsetStr.trim().toLongOrNull() ?: 0L
        val diff = d2?.let { runCatching { ChronoUnit.DAYS.between(d1, it) }.getOrNull() }
        val shifted = runCatching { d1.plusDays(off) }.getOrNull()
        diff to shifted
    } ?: return

    val stats = buildList {
        info.first?.let { d -> add(StatItem("Difference", "$d days (${abs(d) / 7}w)")) }
        info.second?.let { s -> add(StatItem("Shifted Date", "$s (${s.dayOfWeek.name.take(3)})")) }
    }
    if (stats.isNotEmpty()) StatSummaryStrip(stats = stats)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RngRollChipsCard(
    res: ToolExecutionResult.TextOutput,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val nums = remember(res.text) { res.text.lines().map { it.trim() }.filter { it.isNotEmpty() } }
    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Casino, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(20.dp))
                Text("Rolled Values (${nums.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            Row {
                IconButton(onClick = { onCopyText(nums.joinToString(", ")) }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent) }
                IconButton(onClick = { onExportText(res) }) { Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary) }
                IconButton(onClick = { onShareText(res) }) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary) }
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            nums.forEach { n ->
                Surface(
                    shape = ZeltonTheme.shapes.small,
                    color = colors.primaryAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable { onCopyText(n) }
                ) {
                    Text(
                        text = n,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ZeltonMonoStyle.fontFamily),
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

// =============================================================================
// SHARED LOCAL HELPERS (FILES & UTILITIES)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UtilityTextInputCard(
    def: ToolDefinition,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    title: String = "Input",
    placeholder: String = "Enter input…",
    heightDp: Int = 120
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.align(Alignment.CenterVertically))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
                if (!def.sampleInput.isNullOrEmpty()) {
                    ZeltonTextButton(text = "Sample", onClick = onLoadSampleClick)
                }
                if (textFieldValue.text.isNotEmpty()) {
                    IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.xs))
        OutlinedTextField(
            value = textFieldValue,
            onValueChange = onTextFieldValueChange,
            placeholder = { Text(placeholder, style = ZeltonMonoStyle, color = colors.textMuted) },
            modifier = Modifier.fillMaxWidth().height(heightDp.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilesOptionsCard(
    def: ToolDefinition,
    state: ToolScreenState,
    onOptionChanged: (String, String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Text("Options", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(Modifier.height(ZeltonSpacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
            def.options.forEach { opt ->
                when (opt) {
                    is ToolOption.SelectOption -> {
                        val current = state.options[opt.key] ?: opt.defaultValue
                        Column {
                            Text(opt.label, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                            Spacer(Modifier.height(ZeltonSpacing.sm))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                            ) {
                                opt.choices.forEach { choice ->
                                    ZeltonCategoryChip(
                                        label = choice,
                                        selected = current == choice,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOptionChanged(opt.key, choice)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    is ToolOption.ToggleOption -> {
                        val checked = state.options[opt.key]?.toBooleanStrictOrNull() ?: opt.defaultValue
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOptionChanged(opt.key, (!checked).toString())
                                }
                                .padding(vertical = ZeltonSpacing.xs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(opt.label, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(ZeltonSpacing.md))
                            Switch(
                                checked = checked,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onPrimaryAccent,
                                    checkedTrackColor = colors.primaryAccent
                                )
                            )
                        }
                    }
                    is ToolOption.SliderOption -> {
                        val value = state.options[opt.key]?.toFloatOrNull() ?: opt.defaultValue
                        ZeltonSlider(
                            label = opt.label,
                            value = value,
                            onValueChange = { next ->
                                val formatted = if (opt.step >= 1f) next.roundToInt().toString() else next.toString()
                                onOptionChanged(opt.key, formatted)
                            },
                            valueRange = opt.min..opt.max,
                            step = opt.step,
                            unit = opt.unit
                        )
                    }
                    is ToolOption.TextOption -> {
                        val value = state.options[opt.key] ?: opt.defaultValue
                        OutlinedTextField(
                            value = value,
                            onValueChange = { onOptionChanged(opt.key, it) },
                            label = { Text(opt.label) },
                            placeholder = { Text(opt.placeholder) },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                            singleLine = !opt.multiline,
                            minLines = if (opt.multiline) 3 else 1,
                            maxLines = if (opt.multiline) 6 else 1,
                            shape = ZeltonTheme.shapes.input,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primaryAccent,
                                unfocusedBorderColor = colors.border,
                                cursorColor = colors.primaryAccent
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesRunButton(label: String, isRunning: Boolean, onRunNow: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    ZeltonPrimaryButton(
        text = label,
        onClick = {
            focusManager.clearFocus()
            keyboard?.hide()
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onRunNow()
        },
        enabled = !isRunning,
        isLoading = isRunning,
        leadingIcon = Icons.Rounded.PlayArrow,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun KeyValueRowCompact(key: String, value: String) {
    val colors = ZeltonTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, modifier = Modifier.weight(0.42f))
        Text(value, style = ZeltonMonoStyle.copy(color = colors.textPrimary), modifier = Modifier.weight(0.58f), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun parseKvLines(text: String): LinkedHashMap<String, String> {
    val map = LinkedHashMap<String, String>()
    text.lines().forEach { line ->
        val idx = line.indexOf(':')
        if (idx > 0) {
            val k = line.substring(0, idx).trim()
            val v = line.substring(idx + 1).trim()
            if (k.isNotEmpty() && !map.containsKey(k)) {
                map[k] = v
            }
        }
    }
    return map
}

private fun fmtMoney(v: Double): String =
    String.format(Locale.US, "%,.2f", v)

private fun fmtCompact(v: Double): String =
    String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
