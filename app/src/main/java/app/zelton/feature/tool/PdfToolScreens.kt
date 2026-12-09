package app.zelton.feature.tool

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.zelton.core.io.FileIo
import app.zelton.core.util.ZipUtil
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.GhostButton
import app.zelton.designsystem.KeyValueTable
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.MonoBlock
import app.zelton.designsystem.OutputActions
import app.zelton.designsystem.formatSize
import app.zelton.domain.ToolSpec
import app.zelton.tools.pdf.PdfEngine
import app.zelton.tools.pdf.PdfOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PdfToolHost(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    when (toolId) {
        "pdf-merge" -> PdfMergeTool(spec, onBack, viewModel)
        "images-to-pdf" -> ImagesToPdfTool(spec, onBack, viewModel)
        "pdf-split" -> PdfSplitTool(spec, onBack, viewModel)
        "pdf-to-images" -> PdfToImagesTool(spec, onBack, viewModel)
        "pdf-extract-text" -> PdfExtractTextTool(spec, onBack, viewModel)
        "pdf-metadata", "pdf-page-count" -> PdfMetadataTool(spec, onBack, viewModel)
        else -> PdfSingleTool(toolId, spec, onBack, viewModel)
    }
}

@Composable
private fun PdfMergeTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<List<Pair<String, ByteArray>>>(emptyList()) }
    var output by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            picked = picked + uris.map { uri ->
                val name = FileIo.displayName(context.contentResolver, uri)
                name to FileIo.readBytes(context.contentResolver, uri)
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(
            label = "Pick PDF files",
            hint = if (picked.isEmpty()) "Order is the selection order" else picked.size.toString() + " files selected",
            pickedName = null
        ) { picker.launch(arrayOf("application/pdf")) }
        Spacer(Modifier.height(8.dp))
        picked.forEachIndexed { index, entry ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (index + 1).toString() + ". " + entry.first,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                GhostButton("Remove") { picked = picked.filterIndexed { i, _ -> i != index } }
            }
        }
        Spacer(Modifier.height(8.dp))
        RunButton("Merge into one PDF", picked.size >= 2, running) {
            running = true
            scope.launch {
                try {
                    output = withContext(Dispatchers.IO) { PdfEngine.merge(picked.map { it.second }) }
                    error = null
                    viewModel.record(spec.id, true, "Merged " + picked.size + " PDFs")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Merge failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        output?.let { bytes ->
            Text("Merged PDF: " + formatSize(bytes.size.toLong()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save("merged.pdf", "application/pdf", bytes) },
                onShare = { exporter.share("merged.pdf", "application/pdf", bytes) },
                onReset = { output = null; picked = emptyList() }
            )
        }
    }
}

@Composable
private fun ImagesToPdfTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<List<ByteArray>>(emptyList()) }
    var names by remember { mutableStateOf<List<String>>(emptyList()) }
    var output by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val newNames = mutableListOf<String>()
            val newBytes = mutableListOf<ByteArray>()
            uris.forEach { uri ->
                runCatching {
                    newNames.add(FileIo.displayName(context.contentResolver, uri))
                    newBytes.add(FileIo.readBytes(context.contentResolver, uri))
                }
            }
            names = names + newNames
            picked = picked + newBytes
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(
            label = "Pick images",
            hint = if (picked.isEmpty()) "One page per image" else picked.size.toString() + " images queued",
            pickedName = null
        ) { picker.launch(arrayOf("image/*")) }
        Spacer(Modifier.height(8.dp))
        names.take(10).forEach { name ->
            Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        RunButton("Build PDF", picked.isNotEmpty(), running) {
            running = true
            scope.launch {
                try {
                    output = withContext(Dispatchers.IO) { PdfEngine.imagesToPdf(picked) }
                    error = null
                    viewModel.record(spec.id, true, "Built PDF from " + picked.size + " images")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "PDF build failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        output?.let { bytes ->
            Text("PDF: " + formatSize(bytes.size.toLong()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save("images.pdf", "application/pdf", bytes) },
                onShare = { exporter.share("images.pdf", "application/pdf", bytes) },
                onReset = { output = null; picked = emptyList(); names = emptyList() }
            )
        }
    }
}

@Composable
private fun PdfSplitTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var bytes by remember { mutableStateOf<ByteArray?>(null) }
    var rangesText by remember { mutableStateOf("") }
    var outputs by remember { mutableStateOf<List<PdfOutput>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    bytes = withContext(Dispatchers.IO) { FileIo.readBytes(context.contentResolver, uri) }
                    outputs = null
                    error = null
                } catch (e: Exception) {
                    error = e.message
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a PDF", hint = "Blank ranges splits every page", pickedName = name) {
            picker.launch(arrayOf("application/pdf"))
        }
        Spacer(Modifier.height(10.dp))
        LabeledField(value = rangesText, onValueChange = { rangesText = it }, label = "Ranges (e.g. 1-3;4;5-7)", placeholder = "Leave empty to split every page")
        Spacer(Modifier.height(8.dp))
        RunButton("Split PDF", bytes != null, running) {
            val input = bytes ?: return@RunButton
            running = true
            scope.launch {
                try {
                    outputs = withContext(Dispatchers.IO) { PdfEngine.split(input, rangesText) }
                    error = null
                    viewModel.record(spec.id, true, "Split into " + (outputs?.size ?: 0) + " files")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Split failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        outputs?.let { list ->
            Text(list.size.toString() + " output files", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            list.forEach { out ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        out.name + "  (" + formatSize(out.bytes.size.toLong()) + ")",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    GhostButton("Save") { exporter.save(out.name, "application/pdf", out.bytes) }
                }
            }
            Spacer(Modifier.height(8.dp))
            GhostButton("Save all as ZIP") {
                val zip = ZipUtil.zip(list.map { it.name to it.bytes })
                exporter.save("split-pdf.zip", "application/zip", zip)
            }
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                canSave = true,
                canShare = true,
                canReset = true,
                onSave = { exporter.save(list.first().name, "application/pdf", list.first().bytes) },
                onShare = { exporter.share(list.first().name, "application/pdf", list.first().bytes) },
                onReset = { outputs = null; bytes = null; name = null }
            )
        }
    }
}

@Composable
private fun PdfToImagesTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var bytes by remember { mutableStateOf<ByteArray?>(null) }
    var scale by remember { mutableStateOf("1.5") }
    var formatLabel by remember { mutableStateOf("PNG") }
    var outputs by remember { mutableStateOf<List<PdfOutput>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    bytes = withContext(Dispatchers.IO) { FileIo.readBytes(context.contentResolver, uri) }
                    outputs = null
                    error = null
                } catch (e: Exception) {
                    error = e.message
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a PDF", hint = "Rendered page by page", pickedName = name) {
            picker.launch(arrayOf("application/pdf"))
        }
        Spacer(Modifier.height(10.dp))
        ChipsRow(listOf("1", "1.5", "2", "3"), scale) { scale = it }
        ChipsRow(listOf("PNG", "JPEG"), formatLabel) { formatLabel = it }
        Spacer(Modifier.height(8.dp))
        RunButton("Render pages", bytes != null, running) {
            val input = bytes ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        PdfEngine.pdfToImages(context, input, scale.toFloatOrNull() ?: 1.5f, formatLabel)
                    }
                    outputs = result
                    error = null
                    viewModel.record(spec.id, true, "Rendered " + result.size + " pages")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Render failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        outputs?.let { list ->
            Text(list.size.toString() + " pages rendered", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            GhostButton("Save all as ZIP") {
                exporter.save("pdf-pages.zip", "application/zip", ZipUtil.zip(list.map { it.name to it.bytes }))
            }
            Spacer(Modifier.height(8.dp))
            list.take(20).forEach { out ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        out.name + "  (" + formatSize(out.bytes.size.toLong()) + ")",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    GhostButton("Save") {
                        exporter.save(out.name, if (out.name.endsWith("jpg")) "image/jpeg" else "image/png", out.bytes)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save(list.first().name, "image/png", list.first().bytes) },
                onShare = { exporter.share(list.first().name, "image/png", list.first().bytes) },
                onReset = { outputs = null; bytes = null; name = null }
            )
        }
    }
}

@Composable
private fun PdfExtractTextTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var bytes by remember { mutableStateOf<ByteArray?>(null) }
    var text by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    bytes = withContext(Dispatchers.IO) { FileIo.readBytes(context.contentResolver, uri) }
                    text = null
                    error = null
                } catch (e: Exception) {
                    error = e.message
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a PDF", hint = "Reads the embedded text layer", pickedName = name) {
            picker.launch(arrayOf("application/pdf"))
        }
        Spacer(Modifier.height(10.dp))
        RunButton("Extract text", bytes != null, running) {
            val input = bytes ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) { PdfEngine.extractText(input) }
                    text = if (result.isBlank()) "No embedded text layer found (the PDF may be scanned images)." else result
                    error = null
                    viewModel.record(spec.id, true, "Extracted text (" + result.length + " chars)")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Extraction failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        text?.let { output ->
            MonoBlock(output, maxHeight = 380)
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(output) },
                onSave = { exporter.saveText("extracted.txt", output) },
                onShare = { exporter.share("extracted.txt", "text/plain", output.toByteArray()) },
                onReset = { text = null; bytes = null; name = null }
            )
        }
    }
}

@Composable
private fun PdfMetadataTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    val bytes = withContext(Dispatchers.IO) { FileIo.readBytes(context.contentResolver, uri) }
                    pickedBytes = bytes
                    rows = withContext(Dispatchers.IO) {
                        if (spec.id == "pdf-page-count") {
                            listOf("File" to (name ?: ""), "Pages" to PdfEngine.pageCount(bytes).toString())
                        } else {
                            PdfEngine.metadata(bytes)
                        }
                    }
                    error = null
                    viewModel.record(spec.id, true, "Read PDF metadata")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Metadata failed")
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a PDF", hint = "Read locally", pickedName = name) {
            picker.launch(arrayOf("application/pdf"))
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        rows?.let { list ->
            KeyValueTable(list)
            Spacer(Modifier.height(10.dp))
            val text = list.joinToString("\n") { it.first + ": " + it.second }
            OutputActions(
                onCopy = { exporter.copy(text) },
                onSave = { exporter.saveText("pdf-metadata.txt", text) },
                onShare = { exporter.share("pdf-metadata.txt", "text/plain", text.toByteArray()) },
                onReset = { rows = null; name = null; pickedBytes = null }
            )
        }
    }
}

@Composable
private fun PdfSingleTool(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var bytes by remember { mutableStateOf<ByteArray?>(null) }
    var param1 by remember { mutableStateOf("") }
    var param2 by remember { mutableStateOf("0.25") }
    var param3 by remember { mutableStateOf("8") }
    var option by remember { mutableStateOf("90") }
    var output by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    bytes = withContext(Dispatchers.IO) { FileIo.readBytes(context.contentResolver, uri) }
                    output = null
                    error = null
                } catch (e: Exception) {
                    error = e.message
                }
            }
        }
    }

    val optionContent: @Composable () -> Unit = {
        when (toolId) {
            "pdf-rotate" -> {
                ChipsRow(listOf("90", "180", "270"), option) { option = it }
                LabeledField(value = param1, onValueChange = { param1 = it }, label = "Pages (blank = all)", placeholder = "1-3,5")
            }
            "pdf-delete-pages" -> LabeledField(value = param1, onValueChange = { param1 = it }, label = "Pages to delete", placeholder = "2,5-7")
            "pdf-reorder" -> LabeledField(value = param1, onValueChange = { param1 = it }, label = "New page order", placeholder = "3,1,2,4")
            "pdf-watermark" -> {
                LabeledField(value = param1, onValueChange = { param1 = it }, label = "Watermark text")
                LabeledField(value = param2, onValueChange = { param2 = it }, label = "Opacity (0-1)")
                LabeledField(value = param3, onValueChange = { param3 = it }, label = "Size percent")
            }
            "pdf-compress" -> {
                ChipsRow(listOf("1.0", "0.75", "0.5"), option) { option = it }
                LabeledField(value = param2, onValueChange = { param2 = it }, label = "JPEG quality (20-95)")
                Text(
                    "Compression rasterizes each page at the chosen scale, then rebuilds the PDF with JPEG pages. Text becomes non-selectable in the compressed copy.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    ToolPage(spec, onBack, viewModel) {
        PickerCard(
            label = "Pick a PDF",
            hint = "Processed entirely on device",
            pickedName = name
        ) { picker.launch(arrayOf("application/pdf")) }
        Spacer(Modifier.height(10.dp))
        optionContent()
        Spacer(Modifier.height(8.dp))
        RunButton("Process PDF", bytes != null, running) {
            val input = bytes ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        when (toolId) {
                            "pdf-rotate" -> PdfEngine.rotate(input, option.toIntOrNull() ?: 90, param1)
                            "pdf-delete-pages" -> PdfEngine.deletePages(input, param1)
                            "pdf-reorder" -> PdfEngine.reorder(input, param1)
                            "pdf-watermark" -> PdfEngine.watermark(
                                input,
                                param1.ifBlank { "ZELTON" },
                                param2.toFloatOrNull() ?: 0.25f,
                                param3.toIntOrNull() ?: 8
                            )
                            "pdf-compress" -> PdfEngine.compress(
                                context,
                                input,
                                option.toFloatOrNull() ?: 1f,
                                param2.toIntOrNull() ?: 70
                            )
                            else -> error("Unsupported PDF tool")
                        }
                    }
                    output = result
                    error = null
                    viewModel.record(spec.id, true, "Processed PDF (" + formatSize(result.size.toLong()) + ")")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "PDF processing failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        output?.let { result ->
            Text("Output: " + formatSize(result.size.toLong()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save("processed.pdf", "application/pdf", result) },
                onShare = { exporter.share("processed.pdf", "application/pdf", result) },
                onReset = { output = null; bytes = null; name = null }
            )
        }
    }
}
