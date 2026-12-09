package app.zelton.feature.tool

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import app.zelton.designsystem.LabeledField
import app.zelton.domain.ToolSpec
import app.zelton.tools.engine.CaseMode
import app.zelton.tools.engine.ColorEngine
import app.zelton.tools.engine.CsvEngine
import app.zelton.tools.engine.DataValidationEngine
import app.zelton.tools.engine.EncodeEngine
import app.zelton.tools.engine.ExtractKind
import app.zelton.tools.engine.HashEngine
import app.zelton.tools.engine.JsonEngine
import app.zelton.tools.engine.PasswordEngine
import app.zelton.tools.engine.ReverseMode
import app.zelton.tools.engine.SortMode
import app.zelton.tools.engine.SqlFormatter
import app.zelton.tools.engine.TextEngines
import app.zelton.tools.engine.TimeEngine
import app.zelton.tools.engine.UuidEngine
import app.zelton.tools.engine.YamlFormatter
import app.zelton.tools.engine.MarkupFormatter
import app.zelton.tools.engine.ShieldFormatter
import app.zelton.tools.engine.validateJson
import java.time.ZoneId

@Composable
fun TextToolHost(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    when (toolId) {
        "json-format", "json-viewer" -> {
            var indent by remember { mutableIntStateOf(2) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "JSON", placeholder = "{\"hello\": \"world\"}", options = {
                ChipsRow(listOf("2 spaces", "4 spaces", "Tab"), if (indent == 2) "2 spaces" else "4 spaces") { }
                LabeledField(value = indent.toString(), onValueChange = { indent = it.toIntOrNull()?.coerceIn(1, 8) ?: indent }, label = "Indent spaces", singleLine = true)
            }, outputFileName = "formatted.json") { input ->
                JsonEngine.format(input, indent)
            }
        }
        "json-validate" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "JSON", outputFileName = "validation.txt") { input ->
            val result = validateJson(input)
            if (result.valid) {
                "Valid JSON\n\n" + JsonEngine.format(input, 2)
            } else {
                "Invalid JSON\n" + result.message + "\n(line " + result.line + ", column " + result.column + ")"
            }
        }
        "json-minify" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "JSON", outputFileName = "minified.json") { input ->
            JsonEngine.minify(input)
        }
        "xml-format" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "XML", outputFileName = "formatted.xml") { input ->
            MarkupFormatter.formatXml(input)
        }
        "html-format" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "HTML", outputFileName = "formatted.html") { input ->
            MarkupFormatter.formatHtml(input)
        }
        "yaml-format" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "YAML", outputFileName = "formatted.yaml") { input ->
            YamlFormatter.format(input).getOrThrow()
        }
        "sql-format" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "SQL", outputFileName = "formatted.sql") { input ->
            SqlFormatter.format(input)
        }
        "css-format" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "CSS", outputFileName = "formatted.css") { input ->
            ShieldFormatter.formatCss(input)
        }
        "js-format" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "JavaScript", outputFileName = "formatted.js") { input ->
            ShieldFormatter.formatJs(input)
        }
        "base64-encode" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text to encode", outputFileName = "base64.txt") { input ->
            EncodeEngine.base64Encode(input)
        }
        "base64-decode" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "Base64", outputFileName = "decoded.txt") { input ->
            EncodeEngine.base64Decode(input).getOrThrow()
        }
        "url-encode" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text or URL part", outputFileName = "url-encoded.txt") { input ->
            EncodeEngine.urlEncode(input)
        }
        "url-decode" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "Encoded URL", outputFileName = "url-decoded.txt") { input ->
            EncodeEngine.urlDecode(input).getOrThrow()
        }
        "uuid-generate" -> {
            var count by remember { mutableIntStateOf(5) }
            TextToolScaffold(spec, onBack, viewModel, noInput = true, runLabel = "Generate UUID v4", outputFileName = "uuids.txt", options = {
                LabeledField(value = count.toString(), onValueChange = { count = it.toIntOrNull()?.coerceIn(1, 100) ?: count }, label = "How many")
            }) {
                UuidEngine.v4List(count).joinToString("\n")
            }
        }
        "uuid-v7" -> {
            var count by remember { mutableIntStateOf(5) }
            TextToolScaffold(spec, onBack, viewModel, noInput = true, runLabel = "Generate UUID v7", outputFileName = "uuids-v7.txt", options = {
                LabeledField(value = count.toString(), onValueChange = { count = it.toIntOrNull()?.coerceIn(1, 100) ?: count }, label = "How many")
            }) {
                UuidEngine.v7List(count).joinToString("\n")
            }
        }
        "hash-generate" -> {
            var algorithm by remember { mutableStateOf("SHA-256") }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text", outputFileName = "hash.txt", options = {
                ChipsRow(HashEngine.algorithms, algorithm) { algorithm = it }
            }) { input ->
                HashEngine.hash(input, algorithm)
            }
        }
        "timestamp-convert", "unix-time-convert" -> {
            var mode by remember { mutableStateOf("Auto") }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Timestamp or date", placeholder = "1700000000 or 2026-12-09T12:00:00Z", options = {
                ChipsRow(listOf("Auto", "Seconds", "Millis", "Micros"), mode) { mode = it }
            }, outputFileName = "timestamp.txt") { input ->
                val zone = ZoneId.systemDefault()
                val info = if (mode == "Auto") {
                    TimeEngine.parse(input, zone)
                } else {
                    val value = input.trim().toLongOrNull()
                    if (value == null) null else TimeEngine.fromEpoch(value, mode, zone)
                } ?: error("Could not parse that timestamp or date")
                buildString {
                    append("UTC ISO:      ").append(info.isoUtc).append('\n')
                    append("Local ISO:    ").append(info.isoLocal).append('\n')
                    append("Human:        ").append(info.humanLocal).append('\n')
                    append("Epoch (s):    ").append(info.epochSeconds).append('\n')
                    append("Epoch (ms):   ").append(info.epochMillis).append('\n')
                    append("Day:          ").append(info.dayOfWeek).append('\n')
                    append("Relative:     ").append(info.relative)
                }
            }
        }
        "text-word-count", "text-char-count", "text-reading-time" -> {
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text", outputFileName = "stats.txt", inputLines = 8) { input ->
                val stats = TextEngines.stats(input)
                if (toolId == "text-word-count") {
                    buildString {
                        append("Words:          ").append(stats.words).append('\n')
                        append("Unique words:   ").append(stats.uniqueWords).append('\n')
                        append("Sentences:      ").append(stats.sentences).append('\n')
                        append("Paragraphs:     ").append(stats.paragraphs).append('\n')
                        append("Lines:          ").append(stats.lines).append('\n')
                        append("Characters:     ").append(stats.characters)
                    }
                } else if (toolId == "text-char-count") {
                    buildString {
                        append("Characters:        ").append(stats.characters).append('\n')
                        append("Without spaces:    ").append(stats.charactersNoSpaces).append('\n')
                        append("Words:             ").append(stats.words).append('\n')
                        append("Lines:             ").append(stats.lines)
                    }
                } else {
                    val (reading, speaking) = TextEngines.readingTime(input)
                    "Reading time:  " + reading + " min\nSpeaking time: " + speaking + " min\nWords:         " + stats.words
                }
            }
        }
        "text-case" -> {
            var mode by remember { mutableStateOf(CaseMode.UPPER.name) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text", options = {
                ChipsRow(CaseMode.entries.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }, mode.lowercase().replaceFirstChar { c -> c.uppercase() }) { selected ->
                    mode = CaseMode.entries.first { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } == selected }.name
                }
            }) { input ->
                TextEngines.caseConvert(input, CaseMode.valueOf(mode))
            }
        }
        "text-clean" -> {
            var collapse by remember { mutableStateOf(true) }
            var trim by remember { mutableStateOf(true) }
            var dropEmpty by remember { mutableStateOf(false) }
            var invisible by remember { mutableStateOf(true) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Messy text", options = {
                SwitchRow("Collapse repeated spaces", collapse) { collapse = it }
                SwitchRow("Trim every line", trim) { trim = it }
                SwitchRow("Remove empty lines", dropEmpty) { dropEmpty = it }
                SwitchRow("Strip invisible characters", invisible) { invisible = it }
            }) { input ->
                TextEngines.clean(input, collapse, trim, dropEmpty, invisible)
            }
        }
        "text-dedupe-lines" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "Lines") { input ->
            TextEngines.dedupeLines(input)
        }
        "text-sort" -> {
            var mode by remember { mutableStateOf(SortMode.ALPHABETICAL.name) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Lines", options = {
                ChipsRow(SortMode.entries.map { it.name.lowercase().replace('_', ' ') }, mode.lowercase().replace('_', ' ')) { selected ->
                    mode = SortMode.entries.first { it.name.lowercase().replace('_', ' ') == selected }.name
                }
            }) { input ->
                TextEngines.sortLines(input, SortMode.valueOf(mode))
            }
        }
        "text-reverse" -> {
            var mode by remember { mutableStateOf(ReverseMode.CHARACTERS.name) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text", options = {
                ChipsRow(ReverseMode.entries.map { it.name.lowercase() }, mode.lowercase()) { selected ->
                    mode = ReverseMode.entries.first { it.name.lowercase() == selected }.name
                }
            }) { input ->
                TextEngines.reverse(input, ReverseMode.valueOf(mode))
            }
        }
        "text-lorem-ipsum" -> {
            var mode by remember { mutableStateOf("Paragraphs") }
            var count by remember { mutableIntStateOf(3) }
            TextToolScaffold(spec, onBack, viewModel, noInput = true, options = {
                ChipsRow(listOf("Words", "Sentences", "Paragraphs"), mode) { mode = it }
                LabeledField(value = count.toString(), onValueChange = { count = it.toIntOrNull()?.coerceIn(1, 100) ?: count }, label = "Count")
            }) {
                TextEngines.lorem(mode, count)
            }
        }
        "text-markdown-convert" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "Markdown", outputFileName = "converted.html") { input ->
            TextEngines.markdownToHtml(input)
        }
        "text-html-to-text" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "HTML") { input ->
            TextEngines.htmlToText(input)
        }
        "text-extract" -> {
            var kind by remember { mutableStateOf(ExtractKind.EMAILS.name) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Text", options = {
                ChipsRow(ExtractKind.entries.map { it.name.lowercase() }, kind.lowercase()) { selected ->
                    kind = ExtractKind.entries.first { it.name.lowercase() == selected }.name
                }
            }) { input ->
                TextEngines.extract(input, ExtractKind.valueOf(kind))
            }
        }
        "csv-to-json" -> {
            var pretty by remember { mutableStateOf(true) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "CSV", outputFileName = "data.json", options = {
                SwitchRow("Pretty-print JSON", pretty) { pretty = it }
            }) { input ->
                CsvEngine.csvToJson(input, pretty).getOrThrow()
            }
        }
        "json-to-csv" -> TextToolScaffold(spec, onBack, viewModel, inputLabel = "JSON array", outputFileName = "data.csv") { input ->
            CsvEngine.jsonToCsv(input).getOrThrow()
        }
        "csv-clean" -> {
            var trim by remember { mutableStateOf(true) }
            var dropEmpty by remember { mutableStateOf(true) }
            var dedupe by remember { mutableStateOf(false) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "CSV", outputFileName = "cleaned.csv", options = {
                SwitchRow("Trim cells", trim) { trim = it }
                SwitchRow("Drop empty rows", dropEmpty) { dropEmpty = it }
                SwitchRow("Remove duplicate rows", dedupe) { dedupe = it }
            }) { input ->
                CsvEngine.clean(input, trim, dropEmpty, dedupe)
            }
        }
        "data-validate" -> {
            var kind by remember { mutableStateOf("JSON") }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "Data", outputFileName = "validation.txt", options = {
                ChipsRow(listOf("JSON", "CSV"), kind) { kind = it }
            }) { input ->
                val report = if (kind == "JSON") DataValidationEngine.validateJsonText(input) else DataValidationEngine.validateCsv(input)
                buildString {
                    append(if (report.valid) "Valid " else "Invalid ").append(report.kind).append("\n\n")
                    report.details.forEach { append("- ").append(it).append('\n') }
                }
            }
        }
        "sql-insert" -> {
            var table by remember { mutableStateOf("data") }
            var create by remember { mutableStateOf(false) }
            TextToolScaffold(spec, onBack, viewModel, inputLabel = "CSV", outputFileName = "insert.sql", options = {
                LabeledField(value = table, onValueChange = { table = it }, label = "Table name")
                SwitchRow("Include CREATE TABLE statement", create) { create = it }
            }) { input ->
                CsvEngine.sqlInsert(input, table, create).getOrThrow()
            }
        }
        else -> TextCustomHost(toolId, spec, onBack, viewModel)
    }
}
