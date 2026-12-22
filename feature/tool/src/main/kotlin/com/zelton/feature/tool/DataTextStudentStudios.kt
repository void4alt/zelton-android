package com.zelton.feature.tool

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zelton.core.io.SafFileHelper
import com.zelton.core.smart.SmartPayloadParser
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

// =============================================================================
// 1. DATA STUDIO PRO (19 tools in tools/data)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DataStudioProPanel(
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
    val inputText = textFieldValue.text

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Quick tool-specific presets
        when (def.id) {
            "data_sql_insert" -> {
                StudioQuickPresetCard(
                    title = "SQL Table Preset",
                    choices = listOf("users", "orders", "products", "events", "invoices"),
                    selected = state.options["tableName"] ?: "users",
                    onSelect = { onOptionChanged("tableName", it) }
                )
            }
            "data_formula_helper" -> {
                StudioQuickPresetCard(
                    title = "Popular Formulas",
                    choices = listOf("XLOOKUP", "VLOOKUP", "INDEX", "SUMIFS", "COUNTIFS", "IFERROR", "UNIQUE"),
                    selected = inputText.trim().uppercase(Locale.ROOT),
                    onSelect = {
                        onTextFieldValueChange(TextFieldValue(it))
                        onRunNow()
                    }
                )
            }
            "data_anonymizer" -> {
                val piiCounts = remember(inputText) { detectLivePiiCounts(inputText) }
                if (piiCounts.isNotEmpty()) {
                    StatSummaryStrip(stats = piiCounts)
                }
            }
        }

        // Input section
        when (def.inputType) {
            ToolInputType.TEXT -> StudioTextInputCard(
                def = def,
                textFieldValue = textFieldValue,
                onTextFieldValueChange = onTextFieldValueChange,
                onPasteClick = onPasteClick,
                onOpenTextFileClick = onOpenTextFileClick,
                onLoadSampleClick = onLoadSampleClick,
                placeholder = when (def.id) {
                    "data_formula_helper" -> "Search formula name or keyword (e.g. XLOOKUP, SUMIFS)…"
                    "data_chart_gen" -> "Label, Value rows (e.g. Math, 92)…"
                    else -> "Paste CSV, TSV, or JSON data…"
                }
            )
            ToolInputType.FILE, ToolInputType.MULTI_FILE -> StudioFileInputCard(
                def = def,
                state = state,
                mimeFilters = arrayOf("*/*"),
                onPickSingleFile = onPickSingleFile,
                onPickMultiFiles = onPickMultiFiles,
                onRemoveFile = onRemoveFile
            )
            else -> Unit
        }

        // Options card
        if (def.options.isNotEmpty()) {
            StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
        }

        // Live Visual Previews before/alongside execution
        when (def.id) {
            "data_chart_gen" -> {
                val chartItems = remember(inputText) { parseChartPairs(inputText) }
                if (chartItems.isNotEmpty()) {
                    DataChartCanvasPreview(
                        items = chartItems,
                        chartType = state.options["chartType"] ?: "Bar Chart",
                        title = state.options["title"]?.ifBlank { "Data Visualization" } ?: "Data Visualization"
                    )
                }
            }
            "data_column_stats" -> {
                val rows = remember(inputText) { parseDelimitedRows(inputText, ',') }
                if (rows.size >= 2) {
                    DataColumnStatsVisualCard(rows = rows)
                }
            }
            "data_json_viewer", "data_validate" -> {
                val trimmed = inputText.trim()
                if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                    JsonTreeOutlineCard(raw = trimmed)
                }
            }
        }

        // Live Data Table Preview (from input or output)
        val delimiterChar = remember(def.id, state.options["delimiter"]) {
            when {
                def.id == "data_tsv_to_csv" -> '\t'
                else -> when (state.options["delimiter"]) {
                    "Semicolon" -> ';'
                    "Tab" -> '\t'
                    "Pipe" -> '|'
                    else -> ','
                }
            }
        }
        val outputText = (state.result as? ToolExecutionResult.TextOutput)?.text
        val tableSourceRows = remember(def.id, inputText, outputText, delimiterChar) {
            resolveTablePreviewRows(def.id, inputText, outputText, delimiterChar)
        }
        if (tableSourceRows.isNotEmpty()) {
            DataTablePreviewCard(
                title = if (!outputText.isNullOrBlank() && def.id in setOf("data_excel_to_csv", "data_excel_to_json", "data_random_dataset", "data_json_to_csv", "data_csv_cleaner", "data_csv_merge")) {
                    "Output Table Preview"
                } else {
                    "Data Table Preview"
                },
                rows = tableSourceRows
            )
        }

        // Primary run button + loading + output
        StudioRunButton(
            label = def.actionLabel,
            isRunning = state.isRunning,
            onRunNow = onRunNow
        )

        if (state.isRunning) {
            ZeltonLoadingIndicator(
                message = state.progressMessage.ifBlank { "Processing ${def.name}…" },
                progress = state.progress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        StudioResultSection(
            result = state.result,
            onCopyText = onCopyText,
            onExportText = onExportText,
            onShareText = onShareText,
            onSaveFile = onSaveFile,
            onShareFile = onShareFile,
            onViewFile = onViewFile
        )
    }
}

// =============================================================================
// 2. TEXT STUDIO PRO (13 tools in tools/text)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TextStudioProPanel(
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
    val input = textFieldValue.text

    val telemetry = remember(input, state.options["wpm"], state.options["readWpm"]) {
        val wpm = (state.options["readWpm"] ?: state.options["wpm"])?.toFloatOrNull()?.roundToInt()?.coerceAtLeast(1) ?: 238
        computeTextTelemetry(input, wpm)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Live telemetry strip on every keystroke for text input tools
        if (def.inputType == ToolInputType.TEXT) {
            TextTelemetryStrip(telemetry = telemetry)
        }

        // Input Card
        if (def.inputType == ToolInputType.TEXT) {
            StudioTextInputCard(
                def = def,
                textFieldValue = textFieldValue,
                onTextFieldValueChange = onTextFieldValueChange,
                onPasteClick = onPasteClick,
                onOpenTextFileClick = onOpenTextFileClick,
                onLoadSampleClick = onLoadSampleClick,
                title = if (def.id == "text_diff") "Original Text (A)" else "Input",
                placeholder = if (def.id == "text_diff") "Enter original text…" else "Enter or paste text…"
            )
        }

        // Tool-specific interactive controls & live previews
        when (def.id) {
            "text_case" -> {
                val selectedMode = state.options["mode"] ?: "Title Case"
                val liveConverted = remember(input, selectedMode) {
                    if (input.isEmpty()) "" else convertCaseLive(input, selectedMode)
                }
                StudioQuickPresetCard(
                    title = "Quick Case Transform",
                    choices = listOf("UPPERCASE", "lowercase", "Title Case", "Sentence case", "camelCase", "PascalCase", "snake_case", "kebab-case", "CONSTANT_CASE", "slug"),
                    selected = selectedMode,
                    onSelect = {
                        onOptionChanged("mode", it)
                    }
                )
                if (liveConverted.isNotEmpty()) {
                    LiveOutputPreviewCard(
                        title = "Live Preview · $selectedMode",
                        text = liveConverted,
                        onCopyText = onCopyText
                    )
                }
            }
            "text_word_count" -> {
                val target = state.options["targetWords"]?.trim()?.toIntOrNull()?.takeIf { it > 0 }
                if (target != null) {
                    val ratio = (telemetry.words.toFloat() / target).coerceIn(0f, 1f)
                    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Word Limit Progress", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                text = "${telemetry.words} / $target",
                                style = ZeltonMonoStyle,
                                color = if (telemetry.words > target) colors.error else colors.primaryAccent
                            )
                        }
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = if (telemetry.words > target) colors.error else colors.primaryAccent,
                            trackColor = colors.backgroundSecondary
                        )
                    }
                }
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
            }
            "text_extractor" -> {
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                val kind = state.options["kind"] ?: "URLs"
                val unique = state.options["unique"]?.toBooleanStrictOrNull() ?: true
                TextExtractorInteractiveCard(
                    sourceText = input,
                    kind = kind,
                    unique = unique,
                    onCopyText = onCopyText
                )
            }
            "text_diff" -> {
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                val targetText = state.options["compareTo"] ?: ""
                if (input.isNotEmpty() || targetText.isNotEmpty()) {
                    val diffLines = remember(input, targetText) {
                        val a = input.lines()
                        val b = targetText.lines()
                        if (a.size.toLong() * b.size.toLong() <= 60_000L) {
                            computeTextDiffLines(a, b)
                        } else emptyList()
                    }
                    if (diffLines.isNotEmpty()) {
                        TextDiffVisualCard(diffLines = diffLines, onCopyText = onCopyText)
                    }
                }
            }
            else -> {
                if (def.options.isNotEmpty()) {
                    StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                }
            }
        }

        StudioRunButton(
            label = def.actionLabel,
            isRunning = state.isRunning,
            onRunNow = onRunNow
        )

        if (state.isRunning) {
            ZeltonLoadingIndicator(
                message = state.progressMessage.ifBlank { "Processing…" },
                progress = state.progress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // For text_diff, avoid showing duplicate unstyled diff if TextOutput matches live card; still allow Export/Share via result card
        StudioResultSection(
            result = state.result,
            onCopyText = onCopyText,
            onExportText = onExportText,
            onShareText = onShareText,
            onSaveFile = onSaveFile,
            onShareFile = onShareFile,
            onViewFile = onViewFile
        )
    }
}

// =============================================================================
// 3. STUDENT STUDIO PRO (23 remaining tools in tools/student)
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudentStudioProPanel(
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
            "student_periodic_table" -> {
                PeriodicTableInteractiveStudio(
                    searchText = input,
                    onSearchChange = { onTextFieldValueChange(TextFieldValue(it)) },
                    selectedCategory = state.options["categoryFilter"] ?: "All",
                    onCategoryChange = { onOptionChanged("categoryFilter", it) },
                    onCopyText = onCopyText
                )
            }
            "student_attendance" -> {
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                AttendanceVisualCard(
                    attended = state.options["attended"]?.trim()?.toIntOrNull(),
                    total = state.options["total"]?.trim()?.toIntOrNull(),
                    preset = state.options["preset"] ?: "75% Standard",
                    customPct = state.options["customPct"]?.trim()?.toDoubleOrNull()
                )
            }
            "student_req_attendance" -> {
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                RequiredAttendanceVisualCard(
                    attended = state.options["attended"]?.trim()?.toIntOrNull(),
                    conducted = state.options["conducted"]?.trim()?.toIntOrNull(),
                    remaining = state.options["remaining"]?.trim()?.toIntOrNull(),
                    targetPct = state.options["targetPct"]?.toDoubleOrNull() ?: 75.0
                )
            }
            "student_quadratic" -> {
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                QuadraticVisualStudioCard(
                    a = state.options["a"]?.trim()?.toDoubleOrNull(),
                    b = state.options["b"]?.trim()?.toDoubleOrNull(),
                    c = state.options["c"]?.trim()?.toDoubleOrNull()
                )
            }
            "student_formula_sheet" -> {
                val selectedPack = state.options["subject"] ?: "Calculus & Algebra"
                StudioQuickPresetCard(
                    title = "STEM Formula Pack",
                    choices = listOf("Calculus & Algebra", "Physics Mechanics & EM", "Chemistry Physical", "Computer Science & DSA", "Custom Input Only"),
                    selected = selectedPack,
                    onSelect = { onOptionChanged("subject", it) }
                )
                FormulaSheetVisualCards(subject = selectedPack, customNotes = input, onCopyText = onCopyText)
                StudioTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onOpenTextFileClick = onOpenTextFileClick,
                    onLoadSampleClick = onLoadSampleClick,
                    title = "Custom Notes / Extra Formulas",
                    placeholder = "Add custom notes to include on your sheet…"
                )
            }
            "student_exam_countdown" -> {
                StudioTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onOpenTextFileClick = onOpenTextFileClick,
                    onLoadSampleClick = onLoadSampleClick
                )
                if (def.options.isNotEmpty()) {
                    StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                }
                ExamCountdownCardsPreview(
                    raw = input,
                    refDateStr = state.options["refDate"].orEmpty()
                )
            }
            "student_assignment_tracker" -> {
                StudioTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onOpenTextFileClick = onOpenTextFileClick,
                    onLoadSampleClick = onLoadSampleClick
                )
                if (def.options.isNotEmpty()) {
                    StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                }
                AssignmentDeadlineCardsPreview(
                    raw = input,
                    refDateStr = state.options["refDate"].orEmpty()
                )
            }
            "student_matrix_calc" -> {
                StudioTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onOpenTextFileClick = onOpenTextFileClick,
                    onLoadSampleClick = onLoadSampleClick,
                    title = "Matrix A"
                )
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                MatrixLiveGridPreview(raw = input, label = "Matrix A Preview")
            }
            "student_sci_calc" -> {
                StudioQuickPresetCard(
                    title = "Quick Symbols",
                    choices = listOf("sin(", "cos(", "tan(", "sqrt(", "log10(", "ln(", "pi", "^2", "!"),
                    selected = "",
                    onSelect = { sym ->
                        onTextFieldValueChange(TextFieldValue(input + sym))
                    }
                )
                StudioTextInputCard(
                    def = def,
                    textFieldValue = textFieldValue,
                    onTextFieldValueChange = onTextFieldValueChange,
                    onPasteClick = onPasteClick,
                    onOpenTextFileClick = onOpenTextFileClick,
                    onLoadSampleClick = onLoadSampleClick,
                    title = "Expression / Value"
                )
                StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
            }
            else -> {
                // GPA, CGPA, SGPA, Pct<->CGPA, Marks%, Exam Grade, Timetable, Planner, Flashcard Creator, MCQ, RandomQ, Equation, Physics, Chemistry
                if (def.inputType == ToolInputType.TEXT) {
                    StudioTextInputCard(
                        def = def,
                        textFieldValue = textFieldValue,
                        onTextFieldValueChange = onTextFieldValueChange,
                        onPasteClick = onPasteClick,
                        onOpenTextFileClick = onOpenTextFileClick,
                        onLoadSampleClick = onLoadSampleClick
                    )
                }
                if (def.options.isNotEmpty()) {
                    StudioOptionsCard(def = def, state = state, onOptionChanged = onOptionChanged)
                }
                if (def.id in setOf("student_gpa", "student_cgpa", "student_sgpa", "student_pct_to_cgpa")) {
                    StudentScaleSummaryBadge(def.id, input, state.options)
                }
            }
        }

        StudioRunButton(
            label = def.actionLabel,
            isRunning = state.isRunning,
            onRunNow = onRunNow
        )

        if (state.isRunning) {
            ZeltonLoadingIndicator(
                message = state.progressMessage.ifBlank { "Calculating…" },
                progress = state.progress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        StudioResultSection(
            result = state.result,
            onCopyText = onCopyText,
            onExportText = onExportText,
            onShareText = onShareText,
            onSaveFile = onSaveFile,
            onShareFile = onShareFile,
            onViewFile = onViewFile
        )
    }
}

// =============================================================================
// SHARED STUDIO UI BUILDING BLOCKS
// =============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioQuickPresetCard(
    title: String,
    choices: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        Spacer(Modifier.height(ZeltonSpacing.sm))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            choices.forEach { choice ->
                ZeltonCategoryChip(
                    label = choice,
                    selected = selected == choice,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(choice)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioTextInputCard(
    def: ToolDefinition,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onOpenTextFileClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    title: String = "Input",
    placeholder: String = "Enter or paste input…"
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                ZeltonTextButton(
                    text = "Paste",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPasteClick()
                    },
                    leadingIcon = Icons.Rounded.ContentPaste
                )
                ZeltonTextButton(
                    text = "File",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenTextFileClick()
                    },
                    leadingIcon = Icons.Rounded.FileOpen
                )
                if (def.sampleInput != null) {
                    ZeltonTextButton(
                        text = "Sample",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onLoadSampleClick()
                        }
                    )
                }
                if (textFieldValue.text.isNotEmpty()) {
                    IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))
        OutlinedTextField(
            value = textFieldValue,
            onValueChange = onTextFieldValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
            placeholder = {
                Text(placeholder, style = ZeltonMonoStyle, color = colors.textMuted)
            },
            shape = ZeltonTheme.shapes.input,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primaryAccent,
                unfocusedBorderColor = colors.border,
                cursorColor = colors.primaryAccent
            )
        )
    }
}

@Composable
private fun StudioFileInputCard(
    def: ToolDefinition,
    state: ToolScreenState,
    mimeFilters: Array<String>,
    onPickSingleFile: (Array<String>) -> Unit,
    onPickMultiFiles: (Array<String>) -> Unit,
    onRemoveFile: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val isMulti = def.inputType == ToolInputType.MULTI_FILE || def.inputType == ToolInputType.MULTI_IMAGE
    val pickerItems = state.selectedFiles.mapIndexed { idx, file ->
        val sizeLabel = if (file.sizeBytes >= 0L) SafFileHelper.formatBytes(file.sizeBytes) else "Unknown size"
        ZeltonFileItem(
            id = "${idx}_${file.uriString}",
            displayName = file.displayName,
            metadataText = "${file.mimeType} · $sizeLabel"
        )
    }
    ZeltonFilePicker(
        title = "Input Files",
        files = pickerItems,
        isMulti = isMulti,
        emptyHint = "No file selected yet. Processing stays on-device.",
        onPickFiles = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (isMulti) onPickMultiFiles(mimeFilters) else onPickSingleFile(mimeFilters)
        },
        onRemoveFile = { idx ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            state.selectedFiles.getOrNull(idx)?.uriString?.let(onRemoveFile)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioOptionsCard(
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
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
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
private fun StudioRunButton(
    label: String,
    isRunning: Boolean,
    onRunNow: () -> Unit
) {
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
private fun StudioResultSection(
    result: ToolExecutionResult?,
    onCopyText: (String) -> Unit,
    onExportText: (ToolExecutionResult.TextOutput) -> Unit,
    onShareText: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current

    when (result) {
        is ToolExecutionResult.Error -> {
            ZeltonErrorBanner(
                message = result.message,
                line = result.line,
                column = result.column,
                modifier = Modifier.fillMaxWidth()
            )
        }
        is ToolExecutionResult.TextOutput -> {
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                if (result.stats.isNotEmpty()) {
                    StatSummaryStrip(stats = result.stats)
                }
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
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopyText(result.text)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                            }
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExportText(result)
                            }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                            }
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onShareText(result)
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                    ) {
                        Text(
                            text = result.text,
                            style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                            modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.md)
                        )
                    }
                }
            }
        }
        is ToolExecutionResult.FileOutput -> {
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                if (result.stats.isNotEmpty()) {
                    StatSummaryStrip(stats = result.stats)
                }
                result.files.forEach { file ->
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BeeMascot(state = BeeState.SUCCESS, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(ZeltonSpacing.xs))
                                Text(
                                    text = result.message.ifBlank { file.displayName },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                            }
                            if (file.mimeType.startsWith("image/")) {
                                AsyncImage(
                                    model = File(file.filePath),
                                    contentDescription = file.displayName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(ZeltonTheme.shapes.input)
                                        .background(colors.backgroundSecondary)
                                        .clickable { onViewFile(file) }
                                )
                            }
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
        }
        null -> Unit
    }
}

@Composable
private fun LiveOutputPreviewCard(
    title: String,
    text: String,
    onCopyText: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
            IconButton(onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCopyText(text)
            }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
            }
        }
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.backgroundSecondary,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
        ) {
            Text(
                text = text,
                style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.md)
            )
        }
    }
}

// =============================================================================
// DATA STUDIO HELPERS & VISUALS
// =============================================================================

@Composable
private fun DataTablePreviewCard(
    title: String,
    rows: List<List<String>>
) {
    val colors = ZeltonTheme.colors
    val header = rows.firstOrNull().orEmpty()
    val dataRows = rows.drop(1)
    val maxCols = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
    val visibleRows = dataRows.take(50)

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
            Surface(
                shape = ZeltonTheme.shapes.pill,
                color = colors.primaryAccent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = "$maxCols cols · ${dataRows.size} rows",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primaryAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))

        val hScroll = rememberScrollState()
        Surface(
            shape = ZeltonTheme.shapes.input,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
            color = colors.backgroundSecondary
        ) {
            Column(modifier = Modifier.horizontalScroll(hScroll)) {
                // Header row highlighted in Honey Gold
                if (header.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .background(colors.primaryAccent.copy(alpha = 0.22f))
                            .border(0.5.dp, colors.border)
                    ) {
                        for (c in 0 until maxCols) {
                            val cell = header.getOrElse(c) { "col_${c + 1}" }
                            Text(
                                text = cell.ifBlank { "col_${c + 1}" },
                                style = ZeltonMonoStyle.copy(fontWeight = FontWeight.Bold, color = colors.textPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .width(128.dp)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                // Alternating rows
                visibleRows.forEachIndexed { rIdx, row ->
                    val bg = if (rIdx % 2 == 0) colors.surfaceCard else colors.backgroundSecondary
                    Row(modifier = Modifier.background(bg)) {
                        for (c in 0 until maxCols) {
                            Text(
                                text = row.getOrElse(c) { "" },
                                style = ZeltonMonoStyle.copy(color = colors.textSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .width(128.dp)
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
        if (dataRows.size > 50) {
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Text(
                text = "Showing first 50 of ${dataRows.size} rows",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun DataChartCanvasPreview(
    items: List<Pair<String, Double>>,
    chartType: String,
    title: String
) {
    val colors = ZeltonTheme.colors
    val palette = remember {
        listOf(
            Color(0xFFFFC83D),
            Color(0xFF3B82F6),
            Color(0xFF10B981),
            Color(0xFFEF4444),
            Color(0xFFA855F7),
            Color(0xFFEC4899)
        )
    }

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Live Chart Preview · $title", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(chartType, style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
        }
        Spacer(Modifier.height(ZeltonSpacing.sm))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(ZeltonTheme.shapes.input)
                .background(colors.backgroundSecondary)
                .padding(16.dp)
        ) {
            val w = size.width
            val h = size.height
            val maxVal = items.maxOf { abs(it.second) }.coerceAtLeast(1.0)
            val axisColor = colors.border

            when {
                chartType.startsWith("Pie") -> {
                    val sum = items.sumOf { it.second.coerceAtLeast(0.0) }.takeIf { it > 0.0 } ?: 1.0
                    val diameter = min(w, h) * 0.85f
                    val topLeft = Offset((w - diameter) / 2f, (h - diameter) / 2f)
                    var start = -90f
                    items.forEachIndexed { idx, (_, v) ->
                        val sweep = ((v.coerceAtLeast(0.0) / sum) * 360.0).toFloat()
                        drawArc(
                            color = palette[idx % palette.size],
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = topLeft,
                            size = Size(diameter, diameter)
                        )
                        start += sweep
                    }
                }
                chartType.startsWith("Line") -> {
                    drawLine(axisColor, Offset(0f, 0f), Offset(0f, h), strokeWidth = 2f)
                    drawLine(axisColor, Offset(0f, h), Offset(w, h), strokeWidth = 2f)
                    val path = Path()
                    val pts = items.mapIndexed { idx, (_, v) ->
                        val x = if (items.size == 1) w / 2f else (idx.toFloat() / (items.size - 1)) * w
                        val y = h - ((v.coerceAtLeast(0.0) / maxVal).toFloat() * (h * 0.9f))
                        Offset(x, y)
                    }
                    pts.forEachIndexed { idx, pt ->
                        if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    drawPath(path = path, color = palette[0], style = Stroke(width = 5f, cap = StrokeCap.Round))
                    pts.forEach { pt ->
                        drawCircle(color = colors.textPrimary, radius = 6f, center = pt)
                        drawCircle(color = palette[0], radius = 3.5f, center = pt)
                    }
                }
                else -> {
                    drawLine(axisColor, Offset(0f, h), Offset(w, h), strokeWidth = 2f)
                    val slotW = w / items.size.coerceAtLeast(1)
                    val barW = slotW * 0.62f
                    items.forEachIndexed { idx, (_, v) ->
                        val barH = ((v.coerceAtLeast(0.0) / maxVal).toFloat() * (h * 0.9f)).coerceAtLeast(4f)
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = palette[idx % palette.size],
                            topLeft = Offset(left, h - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            items.forEachIndexed { idx, (label, value) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(palette[idx % palette.size]))
                    Text(
                        text = "$label: ${formatCompactNum(value)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DataColumnStatsVisualCard(rows: List<List<String>>) {
    val colors = ZeltonTheme.colors
    val header = rows.first()
    val data = rows.drop(1)
    data class ColSummary(val name: String, val nonNull: Int, val unique: Int, val mean: Double?, val minVal: Double?, val maxVal: Double?)
    val summaries = remember(rows) {
        header.mapIndexed { idx, name ->
            val vals = data.map { it.getOrElse(idx) { "" }.trim() }.filter { it.isNotEmpty() }
            val nums = vals.mapNotNull { it.toDoubleOrNull()?.takeIf(Double::isFinite) }
            if (nums.size == vals.size && nums.isNotEmpty()) {
                ColSummary(name, vals.size, vals.toSet().size, nums.average(), nums.min(), nums.max())
            } else {
                ColSummary(name, vals.size, vals.toSet().size, null, null, null)
            }
        }
    }
    val numericCols = summaries.filter { it.mean != null }.map { it.name to (it.mean ?: 0.0) }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        if (numericCols.isNotEmpty()) {
            DataChartCanvasPreview(items = numericCols, chartType = "Bar Chart", title = "Numeric Column Means")
        }
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Column Profile (${data.size} rows)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                summaries.forEach { col ->
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(col.name, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                Text(
                                    text = "Non-null ${col.nonNull} · Unique ${col.unique}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                            if (col.mean != null && col.minVal != null && col.maxVal != null) {
                                Text(
                                    text = "μ=${formatCompactNum(col.mean)} [${formatCompactNum(col.minVal)}..${formatCompactNum(col.maxVal)}]",
                                    style = ZeltonMonoStyle.copy(color = colors.primaryAccent)
                                )
                            } else {
                                Text("Categorical", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JsonTreeOutlineCard(raw: String) {
    val colors = ZeltonTheme.colors
    val parsed = remember(raw) { runCatching { Json.parseToJsonElement(raw) } }
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        val el = parsed.getOrNull()
        if (el == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                Text("JSON Syntax Check:", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(
                    text = parsed.exceptionOrNull()?.message?.lineSequence()?.firstOrNull() ?: "Invalid JSON",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            val outline = remember(el) { buildJsonOutline(el).take(30) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(16.dp))
                    Text("Valid JSON Tree", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                }
                val rootSummary = when (el) {
                    is JsonObject -> "Object · ${el.size} keys"
                    is JsonArray -> "Array · ${el.size} items"
                    else -> "Primitive"
                }
                Text(rootSummary, style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Surface(
                shape = ZeltonTheme.shapes.input,
                color = colors.backgroundSecondary,
                border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.sm)) {
                    outline.forEach { (path, typeDesc) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(path, style = ZeltonMonoStyle.copy(color = colors.textPrimary), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(typeDesc, style = ZeltonMonoStyle.copy(color = colors.textMuted))
                        }
                    }
                }
            }
        }
    }
}

private fun resolveTablePreviewRows(
    toolId: String,
    inputText: String,
    outputText: String?,
    delimiter: Char
): List<List<String>> {
    val csvLikeTools = setOf(
        "data_csv_viewer", "data_csv_to_json", "data_csv_cleaner",
        "data_csv_merge", "data_tsv_to_csv", "data_duplicate_finder", "data_validate"
    )
    if (!outputText.isNullOrBlank()) {
        if (toolId in setOf("data_json_to_csv", "data_excel_to_csv", "data_csv_cleaner", "data_csv_merge", "data_tsv_to_csv", "data_random_dataset")) {
            val outTrim = outputText.trim()
            if (outTrim.startsWith("[")) {
                parseJsonArrayToTable(outTrim).takeIf { it.isNotEmpty() }?.let { return it }
            }
            parseDelimitedRows(outputText, ',').takeIf { it.isNotEmpty() }?.let { return it }
        }
        if (toolId == "data_excel_to_json") {
            parseJsonArrayToTable(outputText.trim()).takeIf { it.isNotEmpty() }?.let { return it }
        }
    }
    if (toolId == "data_json_to_csv" || toolId == "data_json_to_excel") {
        val jsonRows = parseJsonArrayToTable(inputText.trim())
        if (jsonRows.isNotEmpty()) return jsonRows
    }
    if (toolId in csvLikeTools && inputText.isNotBlank()) {
        return parseDelimitedRows(inputText, delimiter)
    }
    return emptyList()
}

private fun parseDelimitedRows(input: String, delimiter: Char): List<List<String>> {
    if (input.isBlank() || input.length > 500_000) return emptyList()
    val rows = mutableListOf<MutableList<String>>()
    var row = mutableListOf<String>()
    val cell = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < input.length) {
        val c = input[i]
        if (inQuotes) {
            if (c == '"') {
                if (i + 1 < input.length && input[i + 1] == '"') {
                    cell.append('"')
                    i++
                } else {
                    inQuotes = false
                }
            } else {
                cell.append(c)
            }
        } else {
            when (c) {
                '"' -> inQuotes = true
                delimiter -> {
                    row.add(cell.toString().trim())
                    cell.setLength(0)
                }
                '\r' -> {
                    if (i + 1 < input.length && input[i + 1] == '\n') i++
                    row.add(cell.toString().trim())
                    cell.setLength(0)
                    rows.add(row)
                    row = mutableListOf()
                }
                '\n' -> {
                    row.add(cell.toString().trim())
                    cell.setLength(0)
                    rows.add(row)
                    row = mutableListOf()
                }
                else -> cell.append(c)
            }
        }
        i++
    }
    if (cell.isNotEmpty() || row.isNotEmpty()) {
        row.add(cell.toString().trim())
        rows.add(row)
    }
    return rows.filter { r -> r.any { it.isNotEmpty() } }
}

private fun parseJsonArrayToTable(raw: String): List<List<String>> {
    if (!raw.startsWith("[")) return emptyList()
    val el = runCatching { Json.parseToJsonElement(raw) }.getOrNull() as? JsonArray ?: return emptyList()
    val objs = el.filterIsInstance<JsonObject>()
    if (objs.isEmpty()) return emptyList()
    val headers = LinkedHashSet<String>()
    objs.take(60).forEach { headers.addAll(it.keys) }
    val cols = headers.toList()
    val out = mutableListOf<List<String>>()
    out.add(cols)
    objs.take(50).forEach { obj ->
        out.add(cols.map { k ->
            when (val v = obj[k]) {
                null, is JsonNull -> ""
                is JsonPrimitive -> v.content
                else -> v.toString()
            }
        })
    }
    return out
}

private fun parseChartPairs(raw: String): List<Pair<String, Double>> {
    return parseDelimitedRows(raw, ',')
        .filter { it.size >= 2 }
        .mapNotNull { row ->
            val num = row[1].trim().toDoubleOrNull()?.takeIf(Double::isFinite) ?: return@mapNotNull null
            row[0].trim().ifBlank { "Item" } to num
        }
}

private fun detectLivePiiCounts(input: String): List<StatItem> {
    if (input.isBlank()) return emptyList()
    val emails = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").findAll(input).count()
    val cards = Regex("\\b(?:\\d[ -]*?){13,16}\\b").findAll(input).count()
    val phones = Regex("(\\+?\\d{1,3}[-\\s.]?)?\\(?\\d{3,5}\\)?[-\\s.]?\\d{3,4}[-\\s.]?\\d{3,4}")
        .findAll(input).count { it.value.count(Char::isDigit) in 7..15 }
    val total = emails + cards + phones
    return if (total == 0) emptyList() else listOf(
        StatItem("Detected PII", total.toString()),
        StatItem("Emails", emails.toString()),
        StatItem("Phones/Cards", (phones + cards).toString())
    )
}

private fun buildJsonOutline(el: JsonElement, prefix: String = "$", out: MutableList<Pair<String, String>> = mutableListOf()): List<Pair<String, String>> {
    when (el) {
        is JsonObject -> {
            if (prefix != "$") out.add(prefix to "Object (${el.size})")
            el.entries.take(20).forEach { (k, v) ->
                buildJsonOutline(v, "$prefix.$k", out)
            }
        }
        is JsonArray -> {
            out.add(prefix to "Array [${el.size}]")
            el.firstOrNull()?.let { first ->
                buildJsonOutline(first, "$prefix[0]", out)
            }
        }
        is JsonPrimitive -> {
            val kind = when {
                el is JsonNull -> "null"
                el.isString -> "\"${el.content.take(24)}\""
                else -> el.content
            }
            out.add(prefix to kind)
        }
    }
    return out
}

// =============================================================================
// TEXT STUDIO HELPERS & VISUALS
// =============================================================================

private data class LiveTextTelemetry(
    val words: Int,
    val chars: Int,
    val charsNoSpace: Int,
    val sentences: Int,
    val paragraphs: Int,
    val readLabel: String
)

private fun computeTextTelemetry(text: String, wpm: Int): LiveTextTelemetry {
    val words = Regex("\\b[\\p{L}\\p{N}_']+\\b").findAll(text).count()
    val chars = text.length
    val noSpace = text.count { !it.isWhitespace() }
    val sentences = if (text.isBlank()) 0 else Regex("[.!?]+(?:\\s|$)").findAll(text.trim()).count().coerceAtLeast(1)
    val paragraphs = if (text.isBlank()) 0 else text.trim().split(Regex("\\n\\s*\\n+")).size
    val sec = ceil((words.toDouble() / wpm.coerceAtLeast(1)) * 60.0).toInt()
    val readLabel = when {
        sec == 0 -> "0s"
        sec < 60 -> "${sec}s"
        else -> "${sec / 60}m ${sec % 60}s"
    }
    return LiveTextTelemetry(words, chars, noSpace, sentences, paragraphs, readLabel)
}

@Composable
private fun TextTelemetryStrip(telemetry: LiveTextTelemetry) {
    StatSummaryStrip(
        stats = listOf(
            StatItem("Words", telemetry.words.toString()),
            StatItem("Chars", telemetry.chars.toString()),
            StatItem("No Space", telemetry.charsNoSpace.toString()),
            StatItem("Sentences", telemetry.sentences.toString()),
            StatItem("Paras", telemetry.paragraphs.toString()),
            StatItem("Read", telemetry.readLabel)
        )
    )
}

private fun convertCaseLive(input: String, mode: String): String {
    val tokens = input.trim().split(Regex("[\\s_\\-]+|(?<=[a-z])(?=[A-Z])")).filter { it.isNotEmpty() }
    return when (mode) {
        "UPPERCASE" -> input.uppercase(Locale.ROOT)
        "lowercase" -> input.lowercase(Locale.ROOT)
        "Title Case" -> Regex("\\s+|\\S+").findAll(input).joinToString("") { m ->
            val part = m.value
            if (part.isBlank()) part else part.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
        "Sentence case" -> input.lowercase(Locale.ROOT).replace(Regex("(^|[.!?]\\s+)([a-z])")) { m ->
            m.groupValues[1] + m.groupValues[2].uppercase(Locale.ROOT)
        }
        "camelCase" -> tokens.mapIndexed { idx, s ->
            val low = s.lowercase(Locale.ROOT)
            if (idx == 0) low else low.replaceFirstChar { it.titlecase(Locale.ROOT) }
        }.joinToString("")
        "PascalCase" -> tokens.joinToString("") { s ->
            s.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
        "snake_case" -> tokens.joinToString("_") { it.lowercase(Locale.ROOT) }
        "kebab-case" -> tokens.joinToString("-") { it.lowercase(Locale.ROOT) }
        "CONSTANT_CASE" -> tokens.joinToString("_") { it.uppercase(Locale.ROOT) }
        "slug" -> tokens.joinToString("-") {
            it.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "")
        }.trim('-').replace(Regex("-+"), "-")
        else -> input
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextExtractorInteractiveCard(
    sourceText: String,
    kind: String,
    unique: Boolean,
    onCopyText: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val uriHandler = LocalUriHandler.current
    var pendingUrl by remember { mutableStateOf<SmartPayloadParser.ParsedPayload.Url?>(null) }

    val extractedUrls = remember(sourceText, kind, unique) {
        if (kind == "URLs") SmartPayloadParser.extractUrls(sourceText) else emptyList()
    }
    val extractedTokens = remember(sourceText, kind, unique) {
        if (kind == "URLs") {
            extractedUrls.map { it.normalizedUrl }
        } else {
            val regex = when (kind) {
                "Emails" -> Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
                "Hashtags" -> Regex("#[A-Za-z0-9_]+")
                "Mentions" -> Regex("(?<![A-Za-z0-9._%+-])@[A-Za-z0-9_]+")
                "Numbers" -> Regex("-?\\d+(?:\\.\\d+)?")
                else -> Regex("\\S+")
            }
            val all = regex.findAll(sourceText).map { it.value }.toList()
            if (unique) all.distinct() else all
        }
    }

    if (extractedTokens.isNotEmpty()) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Extracted $kind (${extractedTokens.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                ZeltonTextButton(text = "Copy All", onClick = { onCopyText(extractedTokens.joinToString("\n")) })
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            if (kind == "URLs") {
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                    extractedUrls.forEach { url ->
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = colors.backgroundSecondary,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
                            modifier = Modifier.fillMaxWidth().clickable { pendingUrl = url }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(url.host, style = MaterialTheme.typography.labelSmall, color = colors.primaryAccent)
                                    Text(url.normalizedUrl, style = ZeltonMonoStyle.copy(color = colors.textPrimary), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onCopyText(url.normalizedUrl) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy URL", tint = colors.primaryAccent)
                                }
                                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    extractedTokens.forEach { token ->
                        ZeltonCategoryChip(
                            label = token,
                            selected = false,
                            onClick = { onCopyText(token) }
                        )
                    }
                }
            }
        }
    }

    pendingUrl?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingUrl = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Open Website?", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                    Text("Domain: ${target.host}", style = MaterialTheme.typography.labelLarge, color = colors.primaryAccent)
                    if (!target.isHttps) {
                        Text("Warning: This link uses unencrypted HTTP.", style = MaterialTheme.typography.bodySmall, color = colors.warning)
                    }
                    Text(target.normalizedUrl, style = ZeltonMonoStyle.copy(color = colors.textSecondary))
                }
            },
            confirmButton = {
                ZeltonTextButton(
                    text = "Open in Browser",
                    onClick = {
                        pendingUrl = null
                        runCatching { uriHandler.openUri(target.normalizedUrl) }
                    }
                )
            },
            dismissButton = {
                ZeltonTextButton(
                    text = "Copy",
                    onClick = {
                        onCopyText(target.normalizedUrl)
                        pendingUrl = null
                    }
                )
            }
        )
    }
}

@Composable
private fun TextDiffVisualCard(
    diffLines: List<String>,
    onCopyText: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val added = diffLines.count { it.startsWith("+ ") }
    val removed = diffLines.count { it.startsWith("- ") }
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Live Diff Preview (+$added / -$removed)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            IconButton(onClick = { onCopyText(diffLines.joinToString("\n")) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Diff", tint = colors.primaryAccent)
            }
        }
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.backgroundSecondary,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.sm)) {
                diffLines.take(120).forEach { line ->
                    val bg = when {
                        line.startsWith("+ ") -> colors.successContainer
                        line.startsWith("- ") -> colors.errorContainer
                        else -> Color.Transparent
                    }
                    val fg = when {
                        line.startsWith("+ ") -> colors.success
                        line.startsWith("- ") -> colors.error
                        else -> colors.textSecondary
                    }
                    Text(
                        text = line,
                        style = ZeltonMonoStyle.copy(color = fg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg)
                            .padding(horizontal = ZeltonSpacing.sm, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

private fun computeTextDiffLines(a: List<String>, b: List<String>): List<String> {
    val n = a.size
    val m = b.size
    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in n - 1 downTo 0) {
        for (j in m - 1 downTo 0) {
            dp[i][j] = if (a[i] == b[j]) 1 + dp[i + 1][j + 1] else max(dp[i + 1][j], dp[i][j + 1])
        }
    }
    val out = mutableListOf<String>()
    var i = 0
    var j = 0
    while (i < n && j < m) {
        when {
            a[i] == b[j] -> { out.add("  ${a[i]}"); i++; j++ }
            dp[i + 1][j] >= dp[i][j + 1] -> { out.add("- ${a[i]}"); i++ }
            else -> { out.add("+ ${b[j]}"); j++ }
        }
    }
    while (i < n) out.add("- ${a[i++]}")
    while (j < m) out.add("+ ${b[j++]}")
    return out
}

// =============================================================================
// STUDENT STUDIO HELPERS & VISUALS
// =============================================================================

@Composable
private fun AttendanceVisualCard(
    attended: Int?,
    total: Int?,
    preset: String,
    customPct: Double?
) {
    if (attended == null || total == null || total <= 0 || attended < 0 || attended > total) return
    val target = when {
        preset.startsWith("75") -> 75.0
        preset.startsWith("80") -> 80.0
        preset.startsWith("85") -> 85.0
        else -> customPct?.takeIf { it in 1.0..99.9 } ?: 75.0
    }
    val currentPct = (attended.toDouble() / total) * 100.0
    val tFrac = target / 100.0
    val isSafe = currentPct >= target
    val headline = if (isSafe) {
        val canSkip = floor((attended / tFrac) - total).toInt().coerceAtLeast(0)
        "Safe — can skip up to $canSkip class(es)"
    } else {
        val need = ceil((tFrac * total - attended) / (1.0 - tFrac)).toInt().coerceAtLeast(1)
        "Shortfall — attend next $need consecutive class(es)"
    }

    AttendanceRingCard(
        pct = currentPct,
        targetPct = target,
        subtitle = "$attended / $total classes",
        advice = headline,
        isSafe = isSafe
    )
}

@Composable
private fun RequiredAttendanceVisualCard(
    attended: Int?,
    conducted: Int?,
    remaining: Int?,
    targetPct: Double
) {
    if (attended == null || conducted == null || remaining == null || conducted < attended || attended < 0 || remaining < 0) return
    val finalTotal = conducted + remaining
    if (finalTotal <= 0) return
    val currentPct = if (conducted > 0) (attended.toDouble() / conducted) * 100.0 else 0.0
    val neededFinal = ceil(finalTotal * (targetPct / 100.0)).toInt()
    val mustAttend = (neededFinal - attended).coerceAtLeast(0)
    val isReachable = mustAttend <= remaining
    val advice = if (isReachable) {
        "Attend $mustAttend of $remaining remaining · Allowed absences: ${remaining - mustAttend}"
    } else {
        "Unreachable (${String.format(Locale.US, "%.1f%%", ((attended + remaining).toDouble() / finalTotal) * 100.0)} max)"
    }

    AttendanceRingCard(
        pct = currentPct,
        targetPct = targetPct,
        subtitle = "$attended/$conducted so far · $remaining left",
        advice = advice,
        isSafe = currentPct >= targetPct && isReachable
    )
}

@Composable
private fun AttendanceRingCard(
    pct: Double,
    targetPct: Double,
    subtitle: String,
    advice: String,
    isSafe: Boolean
) {
    val colors = ZeltonTheme.colors
    val ringColor = if (isSafe) colors.success else colors.warning
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.lg)
        ) {
            Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(96.dp)) {
                    val stroke = 10.dp.toPx()
                    drawArc(
                        color = colors.backgroundSecondary,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = ((pct.coerceIn(0.0, 100.0) / 100.0) * 360.0).toFloat(),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%.1f%%", pct),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ringColor
                    )
                    Text(
                        text = "Goal ${targetPct.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(subtitle, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Text(advice, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun QuadraticVisualStudioCard(a: Double?, b: Double?, c: Double?) {
    if (a == null || b == null || c == null || abs(a) < 1e-12) return
    val colors = ZeltonTheme.colors
    val d = b * b - 4 * a * c
    val vx = -b / (2 * a)
    val vy = a * vx * vx + b * vx + c
    val rootText = when {
        d > 1e-12 -> {
            val r1 = (-b + sqrt(d)) / (2 * a)
            val r2 = (-b - sqrt(d)) / (2 * a)
            "x₁ = ${formatCompactNum(r1)}, x₂ = ${formatCompactNum(r2)}"
        }
        abs(d) <= 1e-12 -> "x = ${formatCompactNum(-b / (2 * a))} (repeated)"
        else -> {
            val re = -b / (2 * a)
            val im = abs(sqrt(-d) / (2 * a))
            "${formatCompactNum(re)} ± ${formatCompactNum(im)}i"
        }
    }

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Functions, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                Text("Live Parabola & Roots", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
            Text("Δ = ${formatCompactNum(d)}", style = ZeltonMonoStyle.copy(color = colors.primaryAccent))
        }
        Spacer(Modifier.height(ZeltonSpacing.xs))
        Text("Roots: $rootText", style = ZeltonMonoStyle.copy(color = colors.textPrimary))
        Text("Vertex: (${formatCompactNum(vx)}, ${formatCompactNum(vy)})", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(ZeltonTheme.shapes.input)
                .background(colors.backgroundSecondary)
                .padding(12.dp)
        ) {
            val span = 6.0
            val xMin = vx - span
            val xMax = vx + span
            val ys = (0..40).map { i ->
                val x = xMin + (i / 40.0) * (xMax - xMin)
                a * x * x + b * x + c
            }
            val yMin = min(ys.min(), 0.0)
            val yMax = max(ys.max(), 0.0).let { if (abs(it - yMin) < 1e-6) yMin + 1.0 else it }

            fun toScreen(x: Double, y: Double): Offset {
                val sx = ((x - xMin) / (xMax - xMin)).toFloat() * size.width
                val sy = size.height - ((y - yMin) / (yMax - yMin)).toFloat() * size.height
                return Offset(sx, sy)
            }

            // x-axis at y=0
            val yZero = toScreen(xMin, 0.0).y
            drawLine(colors.border, Offset(0f, yZero), Offset(size.width, yZero), strokeWidth = 2f)

            val path = Path()
            (0..40).forEach { i ->
                val x = xMin + (i / 40.0) * (xMax - xMin)
                val y = a * x * x + b * x + c
                val pt = toScreen(x, y)
                if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(path, color = colors.primaryAccent, style = Stroke(width = 4f, cap = StrokeCap.Round))
            drawCircle(color = colors.secondaryAccent, radius = 6f, center = toScreen(vx, vy))
        }
    }
}

private data class PeriodicElementEntry(
    val number: Int,
    val symbol: String,
    val name: String,
    val mass: String,
    val category: String,
    val group: String,
    val period: String,
    val config: String,
    val en: String
)

private val COMPACT_PERIODIC_ELEMENTS by lazy {
    listOf(
        "1|H|Hydrogen|1.008|Nonmetal|1|1|1s1|2.20",
        "2|He|Helium|4.0026|Noble Gas|18|1|1s2|—",
        "3|Li|Lithium|6.94|Alkali Metal|1|2|[He] 2s1|0.98",
        "4|Be|Beryllium|9.0122|Alkaline Earth Metal|2|2|[He] 2s2|1.57",
        "5|B|Boron|10.81|Metalloid|13|2|[He] 2s2 2p1|2.04",
        "6|C|Carbon|12.011|Nonmetal|14|2|[He] 2s2 2p2|2.55",
        "7|N|Nitrogen|14.007|Nonmetal|15|2|[He] 2s2 2p3|3.04",
        "8|O|Oxygen|15.999|Nonmetal|16|2|[He] 2s2 2p4|3.44",
        "9|F|Fluorine|18.998|Halogen|17|2|[He] 2s2 2p5|3.98",
        "10|Ne|Neon|20.180|Noble Gas|18|2|[He] 2s2 2p6|—",
        "11|Na|Sodium|22.990|Alkali Metal|1|3|[Ne] 3s1|0.93",
        "12|Mg|Magnesium|24.305|Alkaline Earth Metal|2|3|[Ne] 3s2|1.31",
        "13|Al|Aluminium|26.982|Post-Transition Metal|13|3|[Ne] 3s2 3p1|1.61",
        "14|Si|Silicon|28.085|Metalloid|14|3|[Ne] 3s2 3p2|1.90",
        "15|P|Phosphorus|30.974|Nonmetal|15|3|[Ne] 3s2 3p3|2.19",
        "16|S|Sulfur|32.06|Nonmetal|16|3|[Ne] 3s2 3p4|2.58",
        "17|Cl|Chlorine|35.45|Halogen|17|3|[Ne] 3s2 3p5|3.16",
        "18|Ar|Argon|39.948|Noble Gas|18|3|[Ne] 3s2 3p6|—",
        "19|K|Potassium|39.098|Alkali Metal|1|4|[Ar] 4s1|0.82",
        "20|Ca|Calcium|40.078|Alkaline Earth Metal|2|4|[Ar] 4s2|1.00",
        "21|Sc|Scandium|44.956|Transition Metal|3|4|[Ar] 3d1 4s2|1.36",
        "22|Ti|Titanium|47.867|Transition Metal|4|4|[Ar] 3d2 4s2|1.54",
        "23|V|Vanadium|50.942|Transition Metal|5|4|[Ar] 3d3 4s2|1.63",
        "24|Cr|Chromium|51.996|Transition Metal|6|4|[Ar] 3d5 4s1|1.66",
        "25|Mn|Manganese|54.938|Transition Metal|7|4|[Ar] 3d5 4s2|1.55",
        "26|Fe|Iron|55.845|Transition Metal|8|4|[Ar] 3d6 4s2|1.83",
        "27|Co|Cobalt|58.933|Transition Metal|9|4|[Ar] 3d7 4s2|1.88",
        "28|Ni|Nickel|58.693|Transition Metal|10|4|[Ar] 3d8 4s2|1.91",
        "29|Cu|Copper|63.546|Transition Metal|11|4|[Ar] 3d10 4s1|1.90",
        "30|Zn|Zinc|65.38|Transition Metal|12|4|[Ar] 3d10 4s2|1.65",
        "31|Ga|Gallium|69.723|Post-Transition Metal|13|4|[Ar] 3d10 4s2 4p1|1.81",
        "32|Ge|Germanium|72.630|Metalloid|14|4|[Ar] 3d10 4s2 4p2|2.01",
        "33|As|Arsenic|74.922|Metalloid|15|4|[Ar] 3d10 4s2 4p3|2.18",
        "34|Se|Selenium|78.971|Nonmetal|16|4|[Ar] 3d10 4s2 4p4|2.55",
        "35|Br|Bromine|79.904|Halogen|17|4|[Ar] 3d10 4s2 4p5|2.96",
        "36|Kr|Krypton|83.798|Noble Gas|18|4|[Ar] 3d10 4s2 4p6|3.00",
        "37|Rb|Rubidium|85.468|Alkali Metal|1|5|[Kr] 5s1|0.82",
        "38|Sr|Strontium|87.62|Alkaline Earth Metal|2|5|[Kr] 5s2|0.95",
        "39|Y|Yttrium|88.906|Transition Metal|3|5|[Kr] 4d1 5s2|1.22",
        "40|Zr|Zirconium|91.224|Transition Metal|4|5|[Kr] 4d2 5s2|1.33",
        "41|Nb|Niobium|92.906|Transition Metal|5|5|[Kr] 4d4 5s1|1.60",
        "42|Mo|Molybdenum|95.95|Transition Metal|6|5|[Kr] 4d5 5s1|2.16",
        "43|Tc|Technetium|98|Transition Metal|7|5|[Kr] 4d5 5s2|1.90",
        "44|Ru|Ruthenium|101.07|Transition Metal|8|5|[Kr] 4d7 5s1|2.20",
        "45|Rh|Rhodium|102.91|Transition Metal|9|5|[Kr] 4d8 5s1|2.28",
        "46|Pd|Palladium|106.42|Transition Metal|10|5|[Kr] 4d10|2.20",
        "47|Ag|Silver|107.87|Transition Metal|11|5|[Kr] 4d10 5s1|1.93",
        "48|Cd|Cadmium|112.41|Transition Metal|12|5|[Kr] 4d10 5s2|1.69",
        "49|In|Indium|114.82|Post-Transition Metal|13|5|[Kr] 4d10 5s2 5p1|1.78",
        "50|Sn|Tin|118.71|Post-Transition Metal|14|5|[Kr] 4d10 5s2 5p2|1.96",
        "51|Sb|Antimony|121.76|Metalloid|15|5|[Kr] 4d10 5s2 5p3|2.05",
        "52|Te|Tellurium|127.60|Metalloid|16|5|[Kr] 4d10 5s2 5p4|2.10",
        "53|I|Iodine|126.90|Halogen|17|5|[Kr] 4d10 5s2 5p5|2.66",
        "54|Xe|Xenon|131.29|Noble Gas|18|5|[Kr] 4d10 5s2 5p6|2.60",
        "55|Cs|Cesium|132.91|Alkali Metal|1|6|[Xe] 6s1|0.79",
        "56|Ba|Barium|137.33|Alkaline Earth Metal|2|6|[Xe] 6s2|0.89",
        "57|La|Lanthanum|138.91|Lanthanide|f-block|6|[Xe] 5d1 6s2|1.10",
        "58|Ce|Cerium|140.12|Lanthanide|f-block|6|[Xe] 4f1 5d1 6s2|1.12",
        "59|Pr|Praseodymium|140.91|Lanthanide|f-block|6|[Xe] 4f3 6s2|1.13",
        "60|Nd|Neodymium|144.24|Lanthanide|f-block|6|[Xe] 4f4 6s2|1.14",
        "61|Pm|Promethium|145|Lanthanide|f-block|6|[Xe] 4f5 6s2|1.13",
        "62|Sm|Samarium|150.36|Lanthanide|f-block|6|[Xe] 4f6 6s2|1.17",
        "63|Eu|Europium|151.96|Lanthanide|f-block|6|[Xe] 4f7 6s2|1.20",
        "64|Gd|Gadolinium|157.25|Lanthanide|f-block|6|[Xe] 4f7 5d1 6s2|1.20",
        "65|Tb|Terbium|158.93|Lanthanide|f-block|6|[Xe] 4f9 6s2|1.20",
        "66|Dy|Dysprosium|162.50|Lanthanide|f-block|6|[Xe] 4f10 6s2|1.22",
        "67|Ho|Holmium|164.93|Lanthanide|f-block|6|[Xe] 4f11 6s2|1.23",
        "68|Er|Erbium|167.26|Lanthanide|f-block|6|[Xe] 4f12 6s2|1.24",
        "69|Tm|Thulium|168.93|Lanthanide|f-block|6|[Xe] 4f13 6s2|1.25",
        "70|Yb|Ytterbium|173.05|Lanthanide|f-block|6|[Xe] 4f14 6s2|1.10",
        "71|Lu|Lutetium|174.97|Lanthanide|3|6|[Xe] 4f14 5d1 6s2|1.27",
        "72|Hf|Hafnium|178.49|Transition Metal|4|6|[Xe] 4f14 5d2 6s2|1.30",
        "73|Ta|Tantalum|180.95|Transition Metal|5|6|[Xe] 4f14 5d3 6s2|1.50",
        "74|W|Tungsten|183.84|Transition Metal|6|6|[Xe] 4f14 5d4 6s2|2.36",
        "75|Re|Rhenium|186.21|Transition Metal|7|6|[Xe] 4f14 5d5 6s2|1.90",
        "76|Os|Osmium|190.23|Transition Metal|8|6|[Xe] 4f14 5d6 6s2|2.20",
        "77|Ir|Iridium|192.22|Transition Metal|9|6|[Xe] 4f14 5d7 6s2|2.20",
        "78|Pt|Platinum|195.08|Transition Metal|10|6|[Xe] 4f14 5d9 6s1|2.28",
        "79|Au|Gold|196.97|Transition Metal|11|6|[Xe] 4f14 5d10 6s1|2.54",
        "80|Hg|Mercury|200.59|Transition Metal|12|6|[Xe] 4f14 5d10 6s2|2.00",
        "81|Tl|Thallium|204.38|Post-Transition Metal|13|6|[Xe] 4f14 5d10 6s2 6p1|1.62",
        "82|Pb|Lead|207.2|Post-Transition Metal|14|6|[Xe] 4f14 5d10 6s2 6p2|2.33",
        "83|Bi|Bismuth|208.98|Post-Transition Metal|15|6|[Xe] 4f14 5d10 6s2 6p3|2.02",
        "84|Po|Polonium|209|Post-Transition Metal|16|6|[Xe] 4f14 5d10 6s2 6p4|2.00",
        "85|At|Astatine|210|Metalloid|17|6|[Xe] 4f14 5d10 6s2 6p5|2.20",
        "86|Rn|Radon|222|Noble Gas|18|6|[Xe] 4f14 5d10 6s2 6p6|2.20",
        "87|Fr|Francium|223|Alkali Metal|1|7|[Rn] 7s1|0.70",
        "88|Ra|Radium|226|Alkaline Earth Metal|2|7|[Rn] 7s2|0.90",
        "89|Ac|Actinium|227|Actinide|f-block|7|[Rn] 6d1 7s2|1.10",
        "90|Th|Thorium|232.04|Actinide|f-block|7|[Rn] 6d2 7s2|1.30",
        "91|Pa|Protactinium|231.04|Actinide|f-block|7|[Rn] 5f2 6d1 7s2|1.50",
        "92|U|Uranium|238.03|Actinide|f-block|7|[Rn] 5f3 6d1 7s2|1.38",
        "93|Np|Neptunium|237|Actinide|f-block|7|[Rn] 5f4 6d1 7s2|1.36",
        "94|Pu|Plutonium|244|Actinide|f-block|7|[Rn] 5f6 7s2|1.28",
        "95|Am|Americium|243|Actinide|f-block|7|[Rn] 5f7 7s2|1.30",
        "96|Cm|Curium|247|Actinide|f-block|7|[Rn] 5f7 6d1 7s2|1.30",
        "97|Bk|Berkelium|247|Actinide|f-block|7|[Rn] 5f9 7s2|1.30",
        "98|Cf|Californium|251|Actinide|f-block|7|[Rn] 5f10 7s2|1.30",
        "99|Es|Einsteinium|252|Actinide|f-block|7|[Rn] 5f11 7s2|1.30",
        "100|Fm|Fermium|257|Actinide|f-block|7|[Rn] 5f12 7s2|1.30",
        "101|Md|Mendelevium|258|Actinide|f-block|7|[Rn] 5f13 7s2|1.30",
        "102|No|Nobelium|259|Actinide|f-block|7|[Rn] 5f14 7s2|1.30",
        "103|Lr|Lawrencium|266|Actinide|3|7|[Rn] 5f14 7s2 7p1|1.30",
        "104|Rf|Rutherfordium|267|Transition Metal|4|7|[Rn] 5f14 6d2 7s2|—",
        "105|Db|Dubnium|268|Transition Metal|5|7|[Rn] 5f14 6d3 7s2|—",
        "106|Sg|Seaborgium|269|Transition Metal|6|7|[Rn] 5f14 6d4 7s2|—",
        "107|Bh|Bohrium|270|Transition Metal|7|7|[Rn] 5f14 6d5 7s2|—",
        "108|Hs|Hassium|277|Transition Metal|8|7|[Rn] 5f14 6d6 7s2|—",
        "109|Mt|Meitnerium|278|Transition Metal|9|7|[Rn] 5f14 6d7 7s2|—",
        "110|Ds|Darmstadtium|281|Transition Metal|10|7|[Rn] 5f14 6d8 7s2|—",
        "111|Rg|Roentgenium|282|Transition Metal|11|7|[Rn] 5f14 6d9 7s2|—",
        "112|Cn|Copernicium|285|Transition Metal|12|7|[Rn] 5f14 6d10 7s2|—",
        "113|Nh|Nihonium|286|Post-Transition Metal|13|7|[Rn] 5f14 6d10 7s2 7p1|—",
        "114|Fl|Flerovium|289|Post-Transition Metal|14|7|[Rn] 5f14 6d10 7s2 7p2|—",
        "115|Mc|Moscovium|290|Post-Transition Metal|15|7|[Rn] 5f14 6d10 7s2 7p3|—",
        "116|Lv|Livermorium|293|Post-Transition Metal|16|7|[Rn] 5f14 6d10 7s2 7p4|—",
        "117|Ts|Tennessine|294|Halogen|17|7|[Rn] 5f14 6d10 7s2 7p5|—",
        "118|Og|Oganesson|294|Noble Gas|18|7|[Rn] 5f14 6d10 7s2 7p6|—"
    ).map { line ->
        val p = line.split('|')
        PeriodicElementEntry(p[0].toInt(), p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8])
    }
}

private fun periodicCategoryAccent(category: String): Color = when (category) {
    "Nonmetal" -> Color(0xFF10B981)
    "Noble Gas" -> Color(0xFFA855F7)
    "Alkali Metal" -> Color(0xFFEF4444)
    "Alkaline Earth Metal" -> Color(0xFFF59E0B)
    "Transition Metal" -> Color(0xFF3B82F6)
    "Post-Transition Metal" -> Color(0xFF06B6D4)
    "Metalloid" -> Color(0xFF84CC16)
    "Halogen" -> Color(0xFFEC4899)
    "Lanthanide" -> Color(0xFFF97316)
    "Actinide" -> Color(0xFF8B5CF6)
    else -> Color(0xFFFFC83D)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodicTableInteractiveStudio(
    searchText: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    onCopyText: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val categories = listOf(
        "All", "Nonmetal", "Noble Gas", "Alkali Metal", "Alkaline Earth Metal",
        "Transition Metal", "Metalloid", "Halogen", "Lanthanide", "Actinide"
    )
    val q = searchText.trim().lowercase(Locale.ROOT)
    val matches = remember(q, selectedCategory) {
        COMPACT_PERIODIC_ELEMENTS.filter { el ->
            val catOk = selectedCategory == "All" || el.category.equals(selectedCategory, ignoreCase = true)
            val qOk = q.isEmpty() || el.name.lowercase(Locale.ROOT).contains(q) ||
                el.symbol.lowercase(Locale.ROOT) == q ||
                el.number.toString() == q ||
                el.category.lowercase(Locale.ROOT).contains(q)
            catOk && qOk
        }
    }
    var inspected by remember { mutableStateOf<PeriodicElementEntry?>(COMPACT_PERIODIC_ELEMENTS[5]) }
    val active = inspected?.takeIf { el -> matches.any { it.number == el.number } } ?: matches.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Science, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                Text("Periodic Table Explorer (${matches.size}/118)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = searchText,
                onValueChange = onSearchChange,
                label = { Text("Search name, symbol (Fe), or atomic #") },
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
            Spacer(Modifier.height(ZeltonSpacing.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                categories.forEach { cat ->
                    ZeltonCategoryChip(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { onCategoryChange(cat) }
                    )
                }
            }
        }

        // Element Inspector Card
        active?.let { el ->
            val accent = periodicCategoryAccent(el.category)
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = accent.copy(alpha = 0.2f),
                            border = BorderStroke(1.5.dp, accent),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("${el.number}", style = MaterialTheme.typography.labelSmall, color = accent)
                                Text(el.symbol, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            }
                        }
                        Column {
                            Text(el.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(el.category, style = MaterialTheme.typography.labelMedium, color = accent)
                            Text("Mass: ${el.mass} u · Group ${el.group} · Period ${el.period}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    IconButton(onClick = {
                        onCopyText("${el.number}. ${el.name} (${el.symbol}) — Mass: ${el.mass} u, Config: ${el.config}")
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Element", tint = colors.primaryAccent)
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Text("Electron Config: ${el.config} · Electronegativity: ${el.en}", style = ZeltonMonoStyle.copy(color = colors.textSecondary))
            }
        }

        // Interactive Element Tile Grid
        if (matches.isNotEmpty()) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matches.take(36).forEach { el ->
                        val accent = periodicCategoryAccent(el.category)
                        val isSelected = active?.number == el.number
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = if (isSelected) accent.copy(alpha = 0.28f) else colors.backgroundSecondary,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accent else colors.borderSubtle),
                            modifier = Modifier
                                .width(68.dp)
                                .clickable { inspected = el }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("${el.number}", style = MaterialTheme.typography.labelSmall, color = accent)
                                Text(el.symbol, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text(el.name, style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (matches.size > 36) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Text("Showing first 36 matches — narrow search or filter to inspect any element.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                }
            }
        }
    }
}

@Composable
private fun FormulaSheetVisualCards(
    subject: String,
    customNotes: String,
    onCopyText: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val formulas = remember(subject) {
        when {
            subject.startsWith("Calculus") -> listOf(
                "Quadratic Roots" to "x = (-b ± √(b² - 4ac)) / (2a)",
                "Power Rule" to "d/dx(xⁿ) = n·xⁿ⁻¹",
                "Product & Chain Rule" to "(u·v)' = u'v + uv' | d/dx f(g(x)) = f'(g(x))·g'(x)",
                "Common Integrals" to "∫xⁿdx = xⁿ⁺¹/(n+1)+C | ∫eˣdx = eˣ+C | ∫(1/x)dx = ln|x|+C",
                "Trig Identities" to "sin²θ + cos²θ = 1 | sin(2θ) = 2sinθcosθ"
            )
            subject.startsWith("Physics") -> listOf(
                "Kinematics" to "v = u + at | s = ut + ½at² | v² = u² + 2as",
                "Newton & Momentum" to "F = m·a | p = m·v",
                "Work & Energy" to "W = F·d·cosθ | KE = ½mv² | PE = mgh",
                "Gravitation" to "F = G·m₁m₂ / r² (G = 6.674×10⁻¹¹)",
                "Ohm's Law & Power" to "V = I·R | P = V·I = I²R = V²/R"
            )
            subject.startsWith("Chemistry") -> listOf(
                "Molarity" to "M = moles of solute / liters of solution",
                "Dilution" to "M₁V₁ = M₂V₂",
                "Ideal Gas Law" to "PV = nRT (R = 8.314 J/mol·K)",
                "pH & pOH" to "pH = -log₁₀[H⁺] | pH + pOH = 14"
            )
            subject.startsWith("Computer") -> listOf(
                "Big-O Order" to "O(1) < O(log n) < O(n) < O(n log n) < O(n²)",
                "Binary Search" to "Time O(log n) · Space O(1) iterative",
                "Merge / Quick Sort" to "Merge O(n log n) stable | Quick O(n log n) avg",
                "Master Theorem" to "T(n) = aT(n/b) + f(n)"
            )
            else -> emptyList()
        }
    }
    if (formulas.isNotEmpty() || customNotes.isNotBlank()) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text(subject, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                formulas.forEach { (title, expr) ->
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth().clickable { onCopyText("$title: $expr") }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.labelLarge, color = colors.primaryAccent)
                                Text(expr, style = ZeltonMonoStyle.copy(color = colors.textPrimary))
                            }
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Formula", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamCountdownCardsPreview(raw: String, refDateStr: String) {
    val colors = ZeltonTheme.colors
    val today = remember(refDateStr) {
        if (refDateStr.isBlank()) LocalDate.now() else runCatching { LocalDate.parse(refDateStr.trim()) }.getOrNull() ?: LocalDate.now()
    }
    val entries = remember(raw, today) {
        raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { line ->
            val p = line.split(',').map { it.trim() }
            if (p.size < 2) null else runCatching {
                val dt = LocalDate.parse(p[1])
                Triple(p[0], dt, ChronoUnit.DAYS.between(today, dt))
            }.getOrNull()
        }.sortedBy { it.third }
    }
    if (entries.isNotEmpty()) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Countdown Cards", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                entries.forEach { (name, dt, days) ->
                    val badgeColor = when {
                        days < 0 -> colors.textMuted
                        days <= 3 -> colors.error
                        days <= 14 -> colors.warning
                        else -> colors.success
                    }
                    val badgeText = when {
                        days > 0 -> "${days}d left"
                        days == 0L -> "TODAY"
                        else -> "${abs(days)}d ago"
                    }
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                Text(dt.toString(), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                            Surface(shape = ZeltonTheme.shapes.small, color = badgeColor.copy(alpha = 0.16f)) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignmentDeadlineCardsPreview(raw: String, refDateStr: String) {
    val colors = ZeltonTheme.colors
    val today = remember(refDateStr) {
        if (refDateStr.isBlank()) LocalDate.now() else runCatching { LocalDate.parse(refDateStr.trim()) }.getOrNull() ?: LocalDate.now()
    }
    data class TaskItem(val title: String, val date: LocalDate, val days: Long, val priority: String, val status: String)
    val items = remember(raw, today) {
        raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { line ->
            val p = line.split('|').map { it.trim() }
            if (p.size < 2) null else runCatching {
                val dt = LocalDate.parse(p[1])
                TaskItem(p[0], dt, ChronoUnit.DAYS.between(today, dt), p.getOrElse(2) { "Medium" }, p.getOrElse(3) { "Pending" })
            }.getOrNull()
        }.sortedBy { it.days }
    }
    if (items.isNotEmpty()) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Deadlines (${items.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                items.forEach { t ->
                    val isDone = t.status.equals("Done", ignoreCase = true)
                    val tone = if (isDone) colors.success else if (t.days <= 2) colors.error else colors.primaryAccent
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                Text("${t.date} · ${t.priority} · ${t.status}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                            Text(
                                text = if (isDone) "DONE" else if (t.days >= 0) "${t.days}d" else "${abs(t.days)}d late",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tone
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatrixLiveGridPreview(raw: String, label: String) {
    val colors = ZeltonTheme.colors
    val rows = remember(raw) {
        raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            line.split(Regex("[,\\s]+")).filter { it.isNotEmpty() }
        }
    }
    if (rows.isEmpty()) return
    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text("${rows.size} × ${rows.maxOf { it.size }}", style = ZeltonMonoStyle.copy(color = colors.primaryAccent))
        }
        Spacer(Modifier.height(ZeltonSpacing.xs))
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.backgroundSecondary,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.sm), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.take(8).forEach { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        r.take(8).forEach { cell ->
                            Surface(
                                shape = ZeltonTheme.shapes.pill,
                                color = colors.surfaceCard,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = cell,
                                    style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentScaleSummaryBadge(toolId: String, input: String, options: Map<String, String>) {
    val colors = ZeltonTheme.colors
    val label = when (toolId) {
        "student_gpa" -> "Scale: ${options["scale"] ?: "US 4.0"}"
        "student_cgpa" -> "Formula: ${options["formula"] ?: "× 9.5 (CBSE)"}"
        "student_sgpa" -> "System: ${options["system"] ?: "10-Point"}"
        "student_pct_to_cgpa" -> "${options["direction"] ?: "Percentage → CGPA"} · ${options["formula"] ?: "× 9.5 (CBSE)"}"
        else -> ""
    }
    if (label.isNotBlank() && input.isNotBlank()) {
        Surface(
            shape = ZeltonTheme.shapes.small,
            color = colors.primaryAccent.copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "$label · ${input.lines().count { it.isNotBlank() }} line(s)",
                style = MaterialTheme.typography.labelMedium,
                color = colors.primaryAccent,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

private fun formatCompactNum(v: Double): String =
    String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
