package com.zelton.feature.tool

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.zelton.core.io.SafFileHelper
import com.zelton.designsystem.components.LocalStatusBadge
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonLoadingIndicator
import com.zelton.designsystem.components.ZeltonSurfaceCard
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ToolScreen(
    onBack: () -> Unit,
    viewModel: ToolViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val def = state.definition
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val inputFocusRequester = remember { FocusRequester() }

    if (def == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Tool not found")
        }
        return
    }

    var textFieldValue by remember(def.id) { mutableStateOf(TextFieldValue(state.textInput)) }
    LaunchedEffect(state.textInput) {
        if (state.textInput != textFieldValue.text) {
            textFieldValue = TextFieldValue(
                text = state.textInput,
                selection = TextRange(state.textInput.length)
            )
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val textFileImporter = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.loadTextFromUri(uri.toString())
        }
    }

    val singleFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.addInputUris(listOf(uri.toString()), replaceExisting = true)
        }
    }

    val multiFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            viewModel.addInputUris(uris.map { it.toString() }, replaceExisting = false)
        }
    }

    val createExportDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { targetUri ->
        viewModel.completePendingExport(targetUri?.toString())
    }

    val launchShareIntent: (Intent, String) -> Unit = { intent, title ->
        runCatching {
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }.onFailure {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("No app available to share this output")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = def.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            def.category.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleFavorite) {
                        Icon(
                            imageVector = if (state.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (state.isFavorite) "Remove favorite" else "Favorite",
                            tint = if (state.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        viewModel.reset()
                        textFieldValue = TextFieldValue("")
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LocalStatusBadge(requiresNetwork = def.requiresNetwork)
                    Text(
                        text = def.shortDescription,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (def.specialUiKey != null) {
                item {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                    ) {
                        when (def.specialUiKey) {
                            "stopwatch_timer" -> StopwatchTimerPanel()
                            "calculator" -> CalculatorPanel(
                                onShowMessage = { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                            "qr_scanner" -> QrScannerPanel(
                                onShowMessage = { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }
                    }
                }
            } else {
                // Input Section
                if (def.inputType == ToolInputType.TEXT) {
                    item {
                        ZeltonSurfaceCard(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Input", style = MaterialTheme.typography.titleMedium)
                                Row {
                                    TextButton(onClick = {
                                        val clip = clipboard.getText()?.text
                                        if (!clip.isNullOrEmpty()) {
                                            viewModel.onTextInputChanged(clip)
                                        } else {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Clipboard is empty")
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Rounded.ContentPaste, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Paste")
                                    }
                                    TextButton(onClick = { textFileImporter.launch(arrayOf("text/*", "application/json", "*/*")) }) {
                                        Icon(Icons.Rounded.FileOpen, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("File")
                                    }
                                    if (def.sampleInput != null) {
                                        TextButton(onClick = viewModel::loadSample) { Text("Sample") }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = textFieldValue,
                                onValueChange = { next ->
                                    textFieldValue = next
                                    viewModel.onTextInputChanged(next.text)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .focusRequester(inputFocusRequester),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                placeholder = { Text("Enter or paste input…") }
                            )
                        }
                    }
                } else if (def.inputType != ToolInputType.NONE) {
                    item {
                        val mimeFilters = when (def.inputType) {
                            ToolInputType.IMAGE, ToolInputType.MULTI_IMAGE -> arrayOf("image/*")
                            ToolInputType.PDF, ToolInputType.MULTI_PDF -> arrayOf("application/pdf")
                            ToolInputType.AUDIO -> arrayOf("audio/*")
                            ToolInputType.VIDEO -> arrayOf("video/*")
                            else -> arrayOf("*/*")
                        }
                        val isMulti = def.inputType == ToolInputType.MULTI_IMAGE ||
                            def.inputType == ToolInputType.MULTI_PDF ||
                            def.inputType == ToolInputType.FILE

                        ZeltonSurfaceCard(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Input Files", style = MaterialTheme.typography.titleMedium)
                                Button(onClick = {
                                    if (isMulti) multiFilePicker.launch(mimeFilters)
                                    else singleFilePicker.launch(mimeFilters)
                                }) {
                                    Icon(Icons.Rounded.FileOpen, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isMulti) "Add Files" else "Choose File")
                                }
                            }
                            if (state.selectedFiles.isEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "No file selected yet. Files stay on this device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.selectedFiles.forEachIndexed { idx, file ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    file.displayName,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${file.mimeType} · ${SafFileHelper.formatBytes(file.sizeBytes)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isMulti && state.selectedFiles.size > 1) {
                                                IconButton(
                                                    onClick = { viewModel.moveInputFile(idx, idx - 1) },
                                                    enabled = idx > 0
                                                ) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                                }
                                                IconButton(
                                                    onClick = { viewModel.moveInputFile(idx, idx + 1) },
                                                    enabled = idx < state.selectedFiles.lastIndex
                                                ) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                                }
                                            }
                                            IconButton(onClick = { viewModel.removeInputFile(idx) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Options Section
                if (def.options.isNotEmpty()) {
                    item {
                        ZeltonSurfaceCard(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                        ) {
                            Text("Options", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                def.options.forEach { opt ->
                                    when (opt) {
                                        is ToolOption.SelectOption -> {
                                            val current = state.options[opt.key] ?: opt.defaultValue
                                            Column {
                                                Text(opt.label, style = MaterialTheme.typography.labelMedium)
                                                Spacer(Modifier.height(4.dp))
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    opt.choices.forEach { choice ->
                                                        FilterChip(
                                                            selected = current == choice,
                                                            onClick = { viewModel.onOptionChanged(opt.key, choice) },
                                                            label = { Text(choice) }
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
                                                    .toggleable(
                                                        value = checked,
                                                        role = Role.Switch,
                                                        onValueChange = { viewModel.onOptionChanged(opt.key, it.toString()) }
                                                    )
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    opt.label,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Switch(
                                                    checked = checked,
                                                    onCheckedChange = null
                                                )
                                            }
                                        }
                                        is ToolOption.SliderOption -> {
                                            val value = state.options[opt.key]?.toFloatOrNull() ?: opt.defaultValue
                                            Column {
                                                val displayVal = when {
                                                    opt.step >= 1f -> value.roundToInt().toString()
                                                    opt.step < 0.1f -> String.format(Locale.US, "%.2f", value)
                                                    else -> String.format(Locale.US, "%.1f", value)
                                                }
                                                Text(
                                                    "${opt.label}: $displayVal${opt.unit}",
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                                Slider(
                                                    value = value.coerceIn(opt.min, opt.max),
                                                    onValueChange = { raw ->
                                                        val snapped = if (opt.step > 0f) {
                                                            val steps = ((raw - opt.min) / opt.step).roundToInt()
                                                            (opt.min + steps * opt.step).coerceIn(opt.min, opt.max)
                                                        } else {
                                                            raw.coerceIn(opt.min, opt.max)
                                                        }
                                                        viewModel.onOptionChanged(opt.key, snapped.toString())
                                                    },
                                                    valueRange = opt.min..opt.max
                                                )
                                            }
                                        }
                                        is ToolOption.TextOption -> {
                                            val value = state.options[opt.key] ?: opt.defaultValue
                                            OutlinedTextField(
                                                value = value,
                                                onValueChange = { viewModel.onOptionChanged(opt.key, it) },
                                                label = { Text(opt.label) },
                                                placeholder = { Text(opt.placeholder) },
                                                modifier = Modifier.fillMaxWidth(),
                                                singleLine = !opt.multiline
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Action Bar
                item {
                    Button(
                        onClick = viewModel::runNow,
                        enabled = !state.isRunning,
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(def.actionLabel)
                    }
                }

                if (state.isRunning) {
                    item {
                        ZeltonLoadingIndicator(
                            message = state.progressMessage.ifBlank { "Processing…" },
                            progress = state.progress,
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxWidth()
                        )
                    }
                }

                // Output / Error Display
                when (val res = state.result) {
                    is ToolExecutionResult.Error -> {
                        item {
                            ZeltonErrorBanner(
                                message = res.message,
                                line = res.line,
                                column = res.column,
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxWidth(),
                                onJumpToError = if (res.line != null && def.inputType == ToolInputType.TEXT) {
                                    {
                                        val offset = computeOffset(textFieldValue.text, res.line!!, res.column ?: 1)
                                        textFieldValue = textFieldValue.copy(selection = TextRange(offset))
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(1)
                                            runCatching { inputFocusRequester.requestFocus() }
                                        }
                                    }
                                } else null
                            )
                        }
                    }

                    is ToolExecutionResult.TextOutput -> {
                        if (res.stats.isNotEmpty()) {
                            item {
                                FlowRow(
                                    modifier = Modifier
                                        .widthIn(max = 840.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    res.stats.forEach { stat ->
                                        ZeltonSurfaceCard {
                                            Text(stat.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(stat.value, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            ZeltonSurfaceCard(
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Output", style = MaterialTheme.typography.titleMedium)
                                    Row {
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(res.text))
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Copied output to clipboard")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy")
                                        }
                                        IconButton(onClick = {
                                            viewModel.prepareTextExport(res)
                                            createExportDoc.launch("zelton_${def.id}.${res.extension}")
                                        }) {
                                            Icon(Icons.Rounded.Download, contentDescription = "Export")
                                        }
                                        IconButton(onClick = {
                                            viewModel.shareTextOutput(res, def.id) { intent ->
                                                launchShareIntent(intent, "Share Output")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share")
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = res.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                )
                            }
                        }
                    }

                    is ToolExecutionResult.FileOutput -> {
                        if (res.stats.isNotEmpty()) {
                            item {
                                FlowRow(
                                    modifier = Modifier
                                        .widthIn(max = 840.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    res.stats.forEach { stat ->
                                        ZeltonSurfaceCard {
                                            Text(stat.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(stat.value, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            ZeltonSurfaceCard(
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxWidth()
                            ) {
                                Text(
                                    res.message.ifBlank { "Output ready" },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    res.files.forEach { file ->
                                        if (file.mimeType.startsWith("image/")) {
                                            AsyncImage(
                                                model = File(file.filePath),
                                                contentDescription = file.displayName,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(220.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    file.displayName,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${file.mimeType} · ${SafFileHelper.formatBytes(file.sizeBytes)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            OutlinedButton(onClick = {
                                                viewModel.prepareFileExport(file)
                                                createExportDoc.launch(file.displayName)
                                            }) {
                                                Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Save")
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            IconButton(onClick = {
                                                val intent = viewModel.buildShareFileIntent(file)
                                                if (intent != null) {
                                                    launchShareIntent(intent, "Share ${file.displayName}")
                                                } else {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar("File is no longer available to share")
                                                    }
                                                }
                                            }) {
                                                Icon(Icons.Rounded.Share, contentDescription = "Share")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    null -> Unit
                }
            }
        }
    }
}

private fun computeOffset(text: String, targetLine: Int, targetCol: Int): Int {
    var line = 1
    var idx = 0
    while (idx < text.length && line < targetLine) {
        if (text[idx] == '\n') line++
        idx++
    }
    return (idx + (targetCol - 1).coerceAtLeast(0)).coerceIn(0, text.length)
}
