package app.zelton.feature.tool

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.zelton.core.io.FileIo
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.GhostButton
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.LoadingRow
import app.zelton.designsystem.MonoBlock
import app.zelton.designsystem.OutputActions
import app.zelton.domain.ToolSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TextToolScaffold(
    spec: ToolSpec,
    onBack: () -> Unit,
    toolViewModel: ToolViewModel,
    inputLabel: String = "Input",
    placeholder: String? = null,
    inputLines: Int = 6,
    noInput: Boolean = false,
    runLabel: String = "Run",
    outputFileName: String = "zelton-output.txt",
    allowLoadFile: Boolean = true,
    options: (@Composable () -> Unit)? = null,
    transform: (String) -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exporter = rememberExporter(spec.id, toolViewModel)
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }

    val loadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                input = FileIo.readText(context.contentResolver, uri)
                error = null
            } catch (e: Exception) {
                error = e.message ?: "Could not read file"
            }
        }
    }

    fun run() {
        running = true
        error = null
        output = null
        scope.launch {
            try {
                val result = withContext(Dispatchers.Default) { transform(input) }
                output = result
                toolViewModel.record(spec.id, true, summarize(result))
            } catch (e: Exception) {
                error = e.message ?: "Processing failed"
                toolViewModel.record(spec.id, false, e.message ?: "Processing failed")
            } finally {
                running = false
            }
        }
    }

    ToolPage(spec = spec, onBack = onBack, toolViewModel = toolViewModel) {
        if (!noInput) {
            LabeledField(
                value = input,
                onValueChange = { input = it },
                label = inputLabel,
                placeholder = placeholder,
                singleLine = false,
                minLines = inputLines
            )
            if (allowLoadFile) {
                Row(Modifier.padding(top = 6.dp)) {
                    GhostButton("Load text file") {
                        loadLauncher.launch(arrayOf("text/*", "application/json", "application/xml", "text/csv", "*/*"))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        options?.invoke()
        if (options != null) Spacer(Modifier.height(8.dp))
        RunButton(label = runLabel, enabled = noInput || input.isNotBlank(), running = running, onClick = { run() })
        Spacer(Modifier.height(14.dp))
        if (running) {
            LoadingRow("Processing on device")
            Spacer(Modifier.height(10.dp))
        }
        error?.let {
            ErrorBanner(message = it, onRetry = { run() })
            Spacer(Modifier.height(10.dp))
        }
        output?.let { result ->
            SectionTitle("Output")
            MonoBlock(result)
            Spacer(Modifier.height(10.dp))
            OutputActions(
                canCopy = true,
                canSave = true,
                canShare = true,
                canReset = true,
                onCopy = { exporter.copy(result) },
                onSave = { exporter.saveText(outputFileName, result) },
                onShare = { exporter.share(outputFileName, "text/plain", result.toByteArray()) },
                onReset = {
                    output = null
                    error = null
                    input = ""
                }
            )
        }
    }
}

fun summarize(text: String): String {
    val flat = text.replace(Regex("[\\r\\n\\t ]+"), " ").trim()
    return if (flat.length <= 160) flat else flat.take(157) + "..."
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ChipsRow(labels: List<String>, selected: String, onSelected: (String) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(labels.size) { index ->
            val label = labels[index]
            val isSelected = label == selected
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .clickable { onSelected(label) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
