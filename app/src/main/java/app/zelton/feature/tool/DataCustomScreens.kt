package app.zelton.feature.tool

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.zelton.core.io.FileIo
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.GhostButton
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.MonoBlock
import app.zelton.designsystem.OutputActions
import app.zelton.domain.ToolSpec
import app.zelton.tools.engine.CsvEngine
import app.zelton.tools.engine.JsonEngine
import app.zelton.tools.engine.JsonValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

private data class TreeRow(val depth: Int, val label: String, val preview: String, val expandable: Boolean, val path: String)

private fun flattenJson(value: JsonValue, expanded: Set<String>, path: String, depth: Int, label: String, out: MutableList<TreeRow>) {
    when (value) {
        is JsonValue.Obj -> {
            out.add(TreeRow(depth, label, "{" + value.entries.size + " keys}", value.entries.isNotEmpty(), path))
            if (path in expanded) {
                value.entries.forEach { entry ->
                    flattenJson(entry.second, expanded, path + "/" + entry.first, depth + 1, entry.first, out)
                }
            }
        }
        is JsonValue.Arr -> {
            out.add(TreeRow(depth, label, "[" + value.items.size + " items]", value.items.isNotEmpty(), path))
            if (path in expanded) {
                value.items.forEachIndexed { index, child ->
                    flattenJson(child, expanded, path + "/" + index.toString(), depth + 1, index.toString(), out)
                }
            }
        }
        is JsonValue.Str -> out.add(TreeRow(depth, label, "\"" + value.value.take(80) + "\"", false, path))
        is JsonValue.Num -> out.add(TreeRow(depth, label, value.raw, false, path))
        is JsonValue.Bool -> out.add(TreeRow(depth, label, value.value.toString(), false, path))
        JsonValue.Null -> out.add(TreeRow(depth, label, "null", false, path))
    }
}

@Composable
fun JsonTreeScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var input by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<JsonValue?>(null) }
    var expanded by remember { mutableStateOf(setOf("root")) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val context = LocalContext.current
    val loadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                input = FileIo.readText(context.contentResolver, uri)
            } catch (e: Exception) {
                error = e.message
            }
        }
    }

    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = input, onValueChange = { input = it }, label = "JSON", singleLine = false, minLines = 6)
        Spacer(Modifier.height(6.dp))
        GhostButton("Load JSON file") { loadLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }
        Spacer(Modifier.height(10.dp))
        RunButton("Build tree", input.isNotBlank(), false) {
            try {
                val root = JsonEngine.parse(input)
                parsed = root
                expanded = setOf("root")
                error = null
                viewModel.record(spec.id, true, "Parsed JSON tree")
            } catch (e: Exception) {
                error = e.message
                parsed = null
                viewModel.record(spec.id, false, e.message ?: "Parse error")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        val current = parsed
        if (current != null) {
            val rows = mutableListOf<TreeRow>()
            flattenJson(current, expanded, "root", 0, "root", rows)
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                LazyColumn(Modifier.heightIn(max = 400.dp).padding(8.dp)) {
                    items(rows.size) { index ->
                        val row = rows[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = row.expandable) {
                                    expanded = if (row.path in expanded) expanded - row.path else expanded + row.path
                                }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width((row.depth * 14).dp))
                            Text(
                                if (row.expandable) (if (row.path in expanded) "v " else "> ") + row.label else row.label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = if (row.expandable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                row.preview,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val pretty = JsonEngine.serialize(current, 2)
            OutputActions(
                onCopy = { exporter.copy(pretty) },
                onSave = { exporter.saveText("data.json", pretty) },
                onShare = { exporter.share("data.json", "application/json", pretty.toByteArray()) },
                onReset = { parsed = null; input = "" }
            )
        }
    }
}

@Composable
fun CsvViewerScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var input by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<List<String>>?>(null) }
    var delimiter by remember { mutableStateOf(',') }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val loadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                input = FileIo.readText(context.contentResolver, uri)
            } catch (e: Exception) {
                error = e.message
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = input, onValueChange = { input = it }, label = "CSV", singleLine = false, minLines = 6)
        Spacer(Modifier.height(6.dp))
        GhostButton("Load CSV file") { loadLauncher.launch(arrayOf("text/*", "text/csv", "*/*")) }
        Spacer(Modifier.height(10.dp))
        RunButton("Parse CSV", input.isNotBlank(), false) {
            try {
                delimiter = CsvEngine.detectDelimiter(input)
                rows = CsvEngine.parse(input, delimiter)
                error = null
                viewModel.record(spec.id, true, "Parsed CSV")
            } catch (e: Exception) {
                error = e.message
                viewModel.record(spec.id, false, e.message ?: "Parse error")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        rows?.let { table ->
            Text(
                table.size.toString() + " rows, delimiter '" + delimiter + "'",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .horizontalScroll(rememberScrollState())
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(table.size) { rowIndex ->
                        val row = table[rowIndex]
                        Row(
                            modifier = Modifier
                                .background(if (rowIndex == 0) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            row.forEach { cell ->
                                Text(
                                    cell,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(150.dp),
                                    color = if (rowIndex == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            val exporter = rememberExporter(spec.id, viewModel)
            OutputActions(
                onCopy = { exporter.copy(CsvEngine.serialize(table, delimiter)) },
                onSave = { exporter.save("data.csv", "text/csv", CsvEngine.serialize(table, delimiter).toByteArray()) },
                onShare = { exporter.share("data.csv", "text/csv", CsvEngine.serialize(table, delimiter).toByteArray()) },
                onReset = { rows = null; input = "" }
            )
        }
    }
}

@Composable
fun CsvMergeScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<List<Pair<String, ByteArray>>>(emptyList()) }
    var merged by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var requireHeaders by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            picked = picked + uris.map { uri ->
                FileIo.displayName(context.contentResolver, uri) to FileIo.readBytes(context.contentResolver, uri)
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(
            label = "Pick CSV files",
            hint = if (picked.isEmpty()) "Two or more files" else picked.size.toString() + " files selected",
            pickedName = null
        ) { picker.launch(arrayOf("text/*", "text/csv", "*/*")) }
        Spacer(Modifier.height(10.dp))
        picked.forEach { entry ->
            Text(entry.first, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SwitchRow("Require matching headers", requireHeaders) { requireHeaders = it }
        Spacer(Modifier.height(8.dp))
        RunButton("Merge CSVs", picked.size >= 2, running) {
            running = true
            scope.launch {
                try {
                    val texts = picked.map { String(it.second) }
                    merged = withContext(Dispatchers.Default) { CsvEngine.merge(texts, requireHeaders).getOrThrow() }
                    error = null
                    viewModel.record(spec.id, true, "Merged " + texts.size + " CSV files")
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
        merged?.let { output ->
            MonoBlock(output)
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(output) },
                onSave = { exporter.save("merged.csv", "text/csv", output.toByteArray()) },
                onShare = { exporter.share("merged.csv", "text/csv", output.toByteArray()) },
                onReset = { merged = null; picked = emptyList() }
            )
        }
    }
}

@Composable
fun CsvSplitScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var input by remember { mutableStateOf("") }
    var chunk by remember { mutableIntStateOf(500) }
    var repeatHeader by remember { mutableStateOf(true) }
    var chunks by remember { mutableStateOf<List<String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val context = LocalContext.current
    val loadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                input = FileIo.readText(context.contentResolver, uri)
            } catch (e: Exception) {
                error = e.message
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = input, onValueChange = { input = it }, label = "CSV", singleLine = false, minLines = 6)
        Spacer(Modifier.height(6.dp))
        GhostButton("Load CSV file") { loadLauncher.launch(arrayOf("text/*", "text/csv", "*/*")) }
        Spacer(Modifier.height(8.dp))
        LabeledField(value = chunk.toString(), onValueChange = { chunk = it.toIntOrNull()?.coerceIn(1, 100000) ?: chunk }, label = "Rows per chunk")
        SwitchRow("Repeat header row in every chunk", repeatHeader) { repeatHeader = it }
        Spacer(Modifier.height(8.dp))
        RunButton("Split CSV", input.isNotBlank(), false) {
            try {
                val parts = CsvEngine.split(input, chunk, repeatHeader)
                chunks = parts
                error = if (parts.isEmpty()) "Nothing to split" else null
                viewModel.record(spec.id, true, "Split into " + parts.size + " chunks")
            } catch (e: Exception) {
                error = e.message
                viewModel.record(spec.id, false, e.message ?: "Split failed")
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        chunks?.let { parts ->
            Text(
                parts.size.toString() + " chunks",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            parts.forEachIndexed { index, part ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "chunk-" + (index + 1) + ".csv  (" + part.lines().size + " lines)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    GhostButton("Save") {
                        exporter.save("chunk-" + (index + 1) + ".csv", "text/csv", part.toByteArray())
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutputActions(
                onCopy = { exporter.copy(parts.first()) },
                onSave = { exporter.save("chunk-1.csv", "text/csv", parts.first().toByteArray()) },
                onShare = { exporter.share("chunk-1.csv", "text/csv", parts.first().toByteArray()) },
                onReset = { chunks = null; input = "" }
            )
        }
    }
}

@Composable
fun HttpRequestScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var method by remember { mutableStateOf("GET") }
    var url by remember { mutableStateOf("https://httpbin.org/get") }
    var headersText by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var response by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val exporter = rememberExporter(spec.id, viewModel)
    val client = remember {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
    ToolPage(spec, onBack, viewModel) {
        ChipsRow(listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD"), method) { method = it }
        Spacer(Modifier.height(8.dp))
        LabeledField(value = url, onValueChange = { url = it }, label = "URL", placeholder = "https://example.com/api")
        Spacer(Modifier.height(8.dp))
        LabeledField(value = headersText, onValueChange = { headersText = it }, label = "Headers (one per line, Name: value)", singleLine = false, minLines = 3)
        Spacer(Modifier.height(8.dp))
        if (method != "GET" && method != "HEAD") {
            LabeledField(value = body, onValueChange = { body = it }, label = "Request body", singleLine = false, minLines = 4)
            Spacer(Modifier.height(8.dp))
        }
        RunButton("Send request", url.isNotBlank(), running) {
            running = true
            error = null
            response = null
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        val headerBuilder = Headers.Builder()
                        headersText.lines().forEach { line ->
                            val idx = line.indexOf(':')
                            if (idx > 0) headerBuilder.add(line.substring(0, idx).trim(), line.substring(idx + 1).trim())
                        }
                        val contentType = headersText.lines()
                            .firstOrNull { it.trim().lowercase().startsWith("content-type:") }
                            ?.substringAfter(":")?.trim() ?: "text/plain"
                        val requestBody = if (method == "GET" || method == "HEAD") null
                        else body.toRequestBody(contentType.toMediaTypeOrNull())
                        val request = Request.Builder()
                            .url(url.trim())
                            .headers(headerBuilder.build())
                            .method(method, requestBody)
                            .build()
                        client.newCall(request).execute().use { resp ->
                            val bodyString = resp.body?.string()?.take(200_000) ?: ""
                            buildString {
                                append("HTTP ").append(resp.code).append(' ').append(resp.message).append("\n\n")
                                resp.headers.forEach { (name, value) ->
                                    append(name).append(": ").append(value).append('\n')
                                }
                                append("\n").append(bodyString)
                            }
                        }
                    }
                    response = result
                    viewModel.record(spec.id, true, "HTTP " + method + " request completed")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Request failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        response?.let { output ->
            MonoBlock(output, maxHeight = 480)
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(output) },
                onSave = { exporter.saveText("http-response.txt", output) },
                onShare = { exporter.share("http-response.txt", "text/plain", output.toByteArray()) },
                onReset = { response = null; error = null }
            )
        }
    }
}
