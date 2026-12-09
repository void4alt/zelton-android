package app.zelton.feature.tool

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.KeyValueTable
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.MonoBlock
import app.zelton.designsystem.OutputActions
import app.zelton.designsystem.SectionHeader
import app.zelton.domain.ToolSpec
import app.zelton.tools.engine.ColorEngine
import app.zelton.tools.engine.DiffEngine
import app.zelton.tools.engine.DiffType
import app.zelton.tools.engine.JwtEngine
import app.zelton.tools.engine.PasswordEngine
import app.zelton.tools.engine.RegexEngine
import io.noties.markwon.Markwon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TextCustomHost(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    when (toolId) {
        "regex-tester" -> RegexTesterScreen(spec, onBack, viewModel)
        "jwt-decode" -> JwtScreen(spec, onBack, viewModel)
        "color-convert" -> ColorScreen(spec, onBack, viewModel)
        "markdown-editor" -> MarkdownEditorScreen(spec, onBack, viewModel)
        "diff-checker", "text-diff" -> DiffScreen(spec, onBack, viewModel)
        "text-find-replace" -> FindReplaceScreen(spec, onBack, viewModel)
        "password-generate" -> PasswordScreen(spec, onBack, viewModel)
        "json-tree" -> JsonTreeScreen(spec, onBack, viewModel)
        "csv-viewer" -> CsvViewerScreen(spec, onBack, viewModel)
        "csv-merge" -> CsvMergeScreen(spec, onBack, viewModel)
        "csv-split" -> CsvSplitScreen(spec, onBack, viewModel)
        "http-request" -> HttpRequestScreen(spec, onBack, viewModel)
        else -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "Input") { input -> input }
    }
}

@Composable
private fun RegexTesterScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var pattern by remember { mutableStateOf("[a-z]+@[a-z]+\\.[a-z]{2,}") }
    var replacement by remember { mutableStateOf("") }
    var ignoreCase by remember { mutableStateOf(true) }
    var multiline by remember { mutableStateOf(true) }
    var dotAll by remember { mutableStateOf(false) }
    TextToolScaffold(
        spec = spec,
        onBack = onBack,
        toolViewModel = viewModel,
        inputLabel = "Test string",
        runLabel = "Run pattern",
        options = {
            LabeledField(value = pattern, onValueChange = { pattern = it }, label = "Pattern")
            Spacer(Modifier.height(6.dp))
            LabeledField(value = replacement, onValueChange = { replacement = it }, label = "Replacement (optional)")
            SwitchRow("Ignore case", ignoreCase) { ignoreCase = it }
            SwitchRow("Multiline", multiline) { multiline = it }
            SwitchRow("Dot matches newline", dotAll) { dotAll = it }
        }
    ) { input ->
        val result = RegexEngine.run(pattern, input, ignoreCase, multiline, dotAll, replacement.ifEmpty { null })
        if (result.error != null) error(result.error ?: "Invalid pattern")
        buildString {
            append("Matches: ").append(result.matches.size).append("\n\n")
            result.matches.take(100).forEachIndexed { index, match ->
                append("#").append(index + 1).append(" at line ").append(match.startLine)
                append(" [").append(match.range.first).append("-").append(match.range.last).append("]  ")
                append(match.value).append('\n')
                match.groups.forEachIndexed { gi, group ->
                    if (group != null) append("    group ").append(gi + 1).append(": ").append(group).append('\n')
                }
            }
            if (result.matches.isEmpty()) append("No matches.\n")
            if (result.replaced != null) {
                append("\nReplaced output:\n").append(result.replaced)
            }
        }
    }
}

@Composable
private fun JwtScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var decoded by remember { mutableStateOf<app.zelton.tools.engine.JwtDecoded?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var token by remember { mutableStateOf("") }
    val exporter = rememberExporter(spec.id, viewModel)
    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = token, onValueChange = { token = it }, label = "JWT", singleLine = false, minLines = 4)
        Spacer(Modifier.height(10.dp))
        RunButton("Decode token", token.isNotBlank(), false) {
            JwtEngine.decode(token)
                .onSuccess { decoded = it; error = null }
                .onFailure { error = it.message; decoded = null }
        }
        Spacer(Modifier.height(14.dp))
        error?.let { ErrorBanner(it) }
        decoded?.let { jwt ->
            SectionHeader("Header")
            MonoBlock(jwt.header)
            Spacer(Modifier.height(10.dp))
            SectionHeader("Payload")
            MonoBlock(jwt.payload)
            Spacer(Modifier.height(10.dp))
            val dateFormat = SimpleDateFormat("MMM d yyyy HH:mm:ss", Locale.US)
            SectionHeader("Claims summary")
            val rows = mutableListOf<Pair<String, String>>()
            jwt.issuer?.let { rows.add("Issuer" to it) }
            jwt.subject?.let { rows.add("Subject" to it) }
            jwt.issuedAt?.let { rows.add("Issued at" to dateFormat.format(Date(it * 1000))) }
            jwt.expiresAt?.let { rows.add("Expires" to dateFormat.format(Date(it * 1000))) }
            val now = System.currentTimeMillis() / 1000
            jwt.expiresAt?.let { rows.add("Status" to if (it > now) "Not expired" else "Expired") }
            rows.add("Signature" to "Present, not verified (decoder is offline)")
            KeyValueTable(rows)
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = {
                    exporter.copy("HEADER\n" + jwt.header + "\n\nPAYLOAD\n" + jwt.payload)
                },
                onSave = {
                    exporter.saveText("decoded-jwt.txt", "HEADER\n" + jwt.header + "\n\nPAYLOAD\n" + jwt.payload)
                },
                onShare = {
                    exporter.share("decoded-jwt.txt", "text/plain", ("HEADER\n" + jwt.header + "\n\nPAYLOAD\n" + jwt.payload).toByteArray())
                },
                onReset = { token = ""; decoded = null; error = null }
            )
        }
    }
}

@Composable
private fun ColorScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var input by remember { mutableStateOf("#8B5CF6") }
    var color by remember { mutableStateOf(ColorEngine.parse("#8B5CF6")) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = input, onValueChange = { input = it }, label = "Color", placeholder = "#8B5CF6, rgb(139,92,246), hsl(259,80%,70%)")
        Spacer(Modifier.height(10.dp))
        RunButton("Convert color", input.isNotBlank(), false) {
            val parsed = ColorEngine.parse(input)
            if (parsed == null) {
                error = "Could not parse that color"
                color = null
            } else {
                color = parsed
                error = null
            }
        }
        Spacer(Modifier.height(14.dp))
        error?.let { ErrorBanner(it) }
        color?.let { info ->
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF000000.toInt() or info.red.shl(16) or info.green.shl(8) or info.blue))
            )
            Spacer(Modifier.height(10.dp))
            KeyValueTable(
                listOf(
                    "HEX" to info.hex,
                    "RGB" to info.rgb,
                    "HSL" to info.hsl,
                    "HSV" to info.hsv,
                    "CSS" to info.css
                )
            )
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(info.hex) },
                onSave = { exporter.saveText("color.txt", info.hex) },
                onShare = { exporter.share("color.txt", "text/plain", info.hex.toByteArray()) },
                onReset = { input = ""; color = null; error = null }
            )
        }
    }
}

@Composable
private fun MarkdownEditorScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var input by remember { mutableStateOf("# Zelton\n\nWrite **Markdown** here.") }
    var preview by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val exporter = rememberExporter(spec.id, viewModel)
    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = input, onValueChange = { input = it }, label = "Markdown", singleLine = false, minLines = 10)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            app.zelton.designsystem.GhostButton(if (preview) "Back to editor" else "Preview") { preview = !preview }
        }
        Spacer(Modifier.height(12.dp))
        if (preview) {
            val markwon = remember { Markwon.create(context) }
            AndroidView(
                factory = { ctx -> android.widget.TextView(ctx) },
                update = { textView ->
                    markwon.setMarkdown(textView, input)
                    textView.setTextColor(0xFFECEDF2.toInt())
                    textView.setPadding(16, 16, 16, 16)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
        } else {
            MonoBlock(input)
        }
        Spacer(Modifier.height(10.dp))
        OutputActions(
            onCopy = { exporter.copy(input) },
            onSave = { exporter.saveText("notes.md", input) },
            onShare = { exporter.share("notes.md", "text/plain", input.toByteArray()) },
            onReset = { input = "" }
        )
    }
}

@Composable
private fun DiffScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var left by remember { mutableStateOf("") }
    var right by remember { mutableStateOf("") }
    var ignoreWhitespace by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<app.zelton.tools.engine.DiffResult?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    ToolPage(spec, onBack, viewModel) {
        LabeledField(value = left, onValueChange = { left = it }, label = "Original", singleLine = false, minLines = 5)
        Spacer(Modifier.height(8.dp))
        LabeledField(value = right, onValueChange = { right = it }, label = "Changed", singleLine = false, minLines = 5)
        SwitchRow("Ignore whitespace changes", ignoreWhitespace) { ignoreWhitespace = it }
        Spacer(Modifier.height(8.dp))
        RunButton("Compare", left.isNotBlank() || right.isNotBlank(), false) {
            result = DiffEngine.diff(left, right, ignoreWhitespace)
        }
        Spacer(Modifier.height(12.dp))
        result?.let { diff ->
            Text(
                "Added: " + diff.added + "   Removed: " + diff.removed + "   Lines: " + diff.lines.size,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(10.dp)
            ) {
                androidx.compose.foundation.lazy.LazyColumn { 
                    items(diff.lines.size) { index ->
                        val line = diff.lines[index]
                        val prefix = when (line.type) {
                            DiffType.ADDED -> "+ "
                            DiffType.REMOVED -> "- "
                            DiffType.SAME -> "  "
                        }
                        val color = when (line.type) {
                            DiffType.ADDED -> Color(0xFF34D399)
                            DiffType.REMOVED -> Color(0xFFF87171)
                            DiffType.SAME -> Color(0xFF9AA0B4)
                        }
                        Text(
                            prefix + line.text,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = color,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(diff.unified()) },
                onSave = { exporter.saveText("diff.txt", diff.unified()) },
                onShare = { exporter.share("diff.txt", "text/plain", diff.unified().toByteArray()) },
                onReset = { left = ""; right = ""; result = null }
            )
        }
    }
}

@Composable
private fun FindReplaceScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    var useRegex by remember { mutableStateOf(false) }
    var caseSensitive by remember { mutableStateOf(true) }
    TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text", options = {
        LabeledField(value = find, onValueChange = { find = it }, label = "Find")
        Spacer(Modifier.height(6.dp))
        LabeledField(value = replace, onValueChange = { replace = it }, label = "Replace with")
        SwitchRow("Treat find as regular expression", useRegex) { useRegex = it }
        SwitchRow("Case sensitive", caseSensitive) { caseSensitive = it }
    }) { input ->
        app.zelton.tools.engine.TextEngines.findReplace(input, find, replace, useRegex, caseSensitive)
    }
}

@Composable
private fun PasswordScreen(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var length by remember { mutableIntStateOf(20) }
    var lower by remember { mutableStateOf(true) }
    var upper by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(true) }
    var noAmbiguous by remember { mutableStateOf(true) }
    TextToolScaffold(spec, onBack, viewModel, noInput = true, runLabel = "Generate password", outputFileName = "password.txt", options = {
        LabeledField(value = length.toString(), onValueChange = { length = it.toIntOrNull()?.coerceIn(4, 128) ?: length }, label = "Length")
        SwitchRow("Lowercase", lower) { lower = it }
        SwitchRow("Uppercase", upper) { upper = it }
        SwitchRow("Digits", digits) { digits = it }
        SwitchRow("Symbols", symbols) { symbols = it }
        SwitchRow("Exclude look-alikes (Il1O0o)", noAmbiguous) { noAmbiguous = it }
    }) {
        val result = PasswordEngine.generate(length, lower, upper, digits, symbols, noAmbiguous)
        result.password + "\n\nEntropy: " + String.format(Locale.US, "%.1f", result.entropyBits) + " bits (" + PasswordEngine.strengthLabel(result.entropyBits) + ")"
    }
}
