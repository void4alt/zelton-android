package com.zelton.feature.tool

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import java.util.Locale
import java.util.regex.Pattern
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
internal fun DevProStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    when (def.id) {
        "dev_regex" -> RegexStudioPanel(
            def = def,
            state = state,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onLoadSampleClick = onLoadSampleClick,
            onOptionChanged = onOptionChanged,
            onRunNow = onRunNow,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_diff" -> DiffStudioPanel(
            def = def,
            state = state,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onLoadSampleClick = onLoadSampleClick,
            onOptionChanged = onOptionChanged,
            onRunNow = onRunNow,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        else -> ColorStudioPanel(
            def = def,
            state = state,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onLoadSampleClick = onLoadSampleClick,
            onRunNow = onRunNow,
            onCopyOutput = onCopyOutput
        )
    }
}

private data class LiveRegexMatchInfo(
    val start: Int,
    val end: Int,
    val text: String,
    val groups: List<String>
)

@Composable
private fun RegexStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val pattern = state.options["pattern"] ?: "Order #(\\d+)"
    val ignoreCase = state.options["ignoreCase"]?.toBooleanStrictOrNull() ?: false
    val multiline = state.options["multiline"]?.toBooleanStrictOrNull() ?: true

    val liveMatches = remember(textFieldValue.text, pattern, ignoreCase, multiline) {
        if (pattern.isEmpty() || textFieldValue.text.length > 50_000) emptyList()
        else runCatching {
            var flags = 0
            if (ignoreCase) flags = flags or Pattern.CASE_INSENSITIVE
            if (multiline) flags = flags or Pattern.MULTILINE
            val m = Pattern.compile(pattern, flags).matcher(textFieldValue.text)
            val list = mutableListOf<LiveRegexMatchInfo>()
            while (m.find() && list.size < 200) {
                val groups = (1..m.groupCount()).mapNotNull { g -> m.group(g) }
                list.add(LiveRegexMatchInfo(m.start(), m.end(), m.group(), groups))
            }
            list
        }.getOrElse { emptyList() }
    }

    val highlightTransform = remember(liveMatches, colors) {
        RegexHighlightVisualTransformation(
            matches = liveMatches,
            matchBg = colors.primaryAccent.copy(alpha = 0.28f),
            matchFg = colors.primaryAccent
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                Text("Regular Expression", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = pattern,
                onValueChange = { onOptionChanged("pattern", it) },
                label = { Text("Pattern") },
                placeholder = { Text("e.g. Order #(\\d+)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = ZeltonMonoStyle.copy(color = colors.primaryAccent),
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Switch) { onOptionChanged("ignoreCase", (!ignoreCase).toString()) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ignore case (i)", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Switch(
                        checked = ignoreCase,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onPrimaryAccent, checkedTrackColor = colors.primaryAccent)
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Switch) { onOptionChanged("multiline", (!multiline).toString()) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Multiline (m)", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Switch(
                        checked = multiline,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onPrimaryAccent, checkedTrackColor = colors.primaryAccent)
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
                Text(
                    text = "Test String (${liveMatches.size} match${if (liveMatches.size == 1) "" else "es"})",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
                    if (def.sampleInput != null) {
                        ZeltonTextButton(text = "Sample", onClick = onLoadSampleClick)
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
                visualTransformation = highlightTransform,
                placeholder = { Text("Enter text to test against regex…", style = ZeltonMonoStyle, color = colors.textMuted) },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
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
                leadingIcon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (liveMatches.isNotEmpty()) {
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Text("Live Match Inspector", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                    liveMatches.take(25).forEachIndexed { idx, m ->
                        Surface(
                            shape = ZeltonTheme.shapes.small,
                            color = colors.backgroundSecondary,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Match #${idx + 1} [${m.start}..${m.end}]", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Text("\"${m.text}\"", style = ZeltonMonoStyle, color = colors.primaryAccent)
                                }
                                if (m.groups.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    m.groups.forEachIndexed { gIdx, gVal ->
                                        Text(
                                            text = "Group ${gIdx + 1}: \"$gVal\"",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.success
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(message = res.message, line = res.line, column = res.column)
            is ToolExecutionResult.TextOutput -> DevTextOutputActionsCard(
                output = res,
                onCopyOutput = onCopyOutput,
                onExportOutput = onExportOutput,
                onShareOutput = onShareOutput
            )
            else -> Unit
        }
    }
}

private class RegexHighlightVisualTransformation(
    private val matches: List<LiveRegexMatchInfo>,
    private val matchBg: Color,
    private val matchFg: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = buildAnnotatedString {
            append(text.text)
            matches.forEach { m ->
                val s = m.start.coerceIn(0, text.text.length)
                val e = m.end.coerceIn(s, text.text.length)
                if (e > s) {
                    addStyle(
                        SpanStyle(
                            background = matchBg,
                            color = matchFg,
                            fontWeight = FontWeight.Bold
                        ),
                        start = s,
                        end = e
                    )
                }
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}

@Composable
private fun DiffStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val compareTo = state.options["compareTo"].orEmpty()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Original (A)",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
                    if (def.sampleInput != null) {
                        ZeltonTextButton(text = "Sample", onClick = onLoadSampleClick)
                    }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier.fillMaxWidth().height(130.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("Paste original text or config…", style = ZeltonMonoStyle, color = colors.textMuted) },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )

            Spacer(Modifier.height(ZeltonSpacing.md))
            Text("Modified Text (B)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = compareTo,
                onValueChange = { onOptionChanged("compareTo", it) },
                modifier = Modifier.fillMaxWidth().height(130.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("Paste modified version…", style = ZeltonMonoStyle, color = colors.textMuted) },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )

            Spacer(Modifier.height(ZeltonSpacing.md))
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
                leadingIcon = Icons.Rounded.Compare,
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(message = res.message, line = res.line, column = res.column)
            is ToolExecutionResult.TextOutput -> {
                if (res.stats.isNotEmpty()) StatSummaryStrip(stats = res.stats)
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Unified Diff", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Row {
                            IconButton(onClick = { onCopyOutput(res.text) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                            }
                            IconButton(onClick = { onExportOutput(res) }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onShareOutput(res) }) {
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
                        Column(modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.sm)) {
                            res.text.lines().forEach { line ->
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
            else -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onLoadSampleClick: () -> Unit,
    onRunNow: () -> Unit,
    onCopyOutput: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val parsedRgb = remember(textFieldValue.text) { parseStudioColor(textFieldValue.text.trim()) ?: Triple(245, 184, 46) }
    val (r, g, b) = parsedRgb
    val previewColor = Color(r, g, b)
    val hex = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
    val (h, s, l) = remember(r, g, b) { studioRgbToHsl(r, g, b) }
    val lum = remember(r, g, b) { studioRelativeLuminance(r, g, b) }
    val contrastWhite = (1.0 + 0.05) / (lum + 0.05)
    val contrastBlack = (lum + 0.05) / 0.05

    val updateRgb: (Int, Int, Int) -> Unit = { nr, ng, nb ->
        val nextHex = String.format(Locale.US, "#%02X%02X%02X", nr.coerceIn(0, 255), ng.coerceIn(0, 255), nb.coerceIn(0, 255))
        onTextFieldValueChange(TextFieldValue(nextHex))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                    Text("Live Color Studio", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                if (def.sampleInput != null) {
                    ZeltonTextButton(text = "Sample", onClick = onLoadSampleClick)
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))

            // Large Swatch + HEX/HSL readouts
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(ZeltonTheme.shapes.input)
                    .background(previewColor)
                    .padding(ZeltonSpacing.md)
            ) {
                val ink = if (contrastBlack >= contrastWhite) Color(0xFF111827) else Color.White
                Column(modifier = Modifier.align(Alignment.BottomStart)) {
                    Text(
                        text = hex,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ZeltonMonoStyle.fontFamily),
                        fontWeight = FontWeight.Bold,
                        color = ink
                    )
                    Text(
                        text = "rgb($r, $g, $b) · hsl(${h.roundToInt()}, ${s.roundToInt()}%, ${l.roundToInt()}%)",
                        style = ZeltonMonoStyle,
                        color = ink.copy(alpha = 0.85f)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCopyOutput(hex)
                    },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy HEX", tint = ink)
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))

            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                label = { Text("HEX (#F5B82E) or rgb(r, g, b)") },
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

            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Red",
                value = r.toFloat(),
                onValueChange = { updateRgb(it.roundToInt(), g, b) },
                valueRange = 0f..255f,
                step = 1f
            )
            ZeltonSlider(
                label = "Green",
                value = g.toFloat(),
                onValueChange = { updateRgb(r, it.roundToInt(), b) },
                valueRange = 0f..255f,
                step = 1f
            )
            ZeltonSlider(
                label = "Blue",
                value = b.toFloat(),
                onValueChange = { updateRgb(r, g, it.roundToInt()) },
                valueRange = 0f..255f,
                step = 1f
            )

            Spacer(Modifier.height(ZeltonSpacing.sm))
            Text("WCAG Contrast Ratios", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ContrastBadge(label = "vs White", ratio = contrastWhite)
                ContrastBadge(label = "vs Black", ratio = contrastBlack)
            }

            Spacer(Modifier.height(ZeltonSpacing.md))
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
                leadingIcon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.result is ToolExecutionResult.Error) {
            val err = state.result as ToolExecutionResult.Error
            ZeltonErrorBanner(message = err.message, line = err.line, column = err.column)
        }
    }
}

@Composable
private fun ContrastBadge(label: String, ratio: Double) {
    val colors = ZeltonTheme.colors
    val level = when {
        ratio >= 7.0 -> "AAA"
        ratio >= 4.5 -> "AA"
        ratio >= 3.0 -> "AA Large"
        else -> "Low"
    }
    val pass = ratio >= 4.5
    Surface(
        shape = ZeltonTheme.shapes.small,
        color = if (pass) colors.successContainer else colors.warningContainer,
        border = BorderStroke(ZeltonSpacing.borderWidth, if (pass) colors.success.copy(alpha = 0.4f) else colors.warning.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
        ) {
            if (pass) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(14.dp))
            }
            Text(
                text = "$label: ${String.format(Locale.US, "%.2f", ratio)}:1 ($level)",
                style = MaterialTheme.typography.labelMedium,
                color = if (pass) colors.success else colors.warning
            )
        }
    }
}

@Composable
internal fun DevTextOutputActionsCard(
    output: ToolExecutionResult.TextOutput,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Output", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Row {
                IconButton(onClick = { onCopyOutput(output.text) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                }
                IconButton(onClick = { onExportOutput(output) }) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                }
                IconButton(onClick = { onShareOutput(output) }) {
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
                text = output.text,
                style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                modifier = Modifier.fillMaxWidth().padding(ZeltonSpacing.md)
            )
        }
    }
}

private fun parseStudioColor(input: String): Triple<Int, Int, Int>? {
    val hexClean = input.removePrefix("#")
    if (hexClean.matches(Regex("[0-9A-Fa-f]{6}"))) {
        return Triple(
            hexClean.substring(0, 2).toInt(16),
            hexClean.substring(2, 4).toInt(16),
            hexClean.substring(4, 6).toInt(16)
        )
    }
    val rgbMatch = Regex("rgb\\((\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\)", RegexOption.IGNORE_CASE).matchEntire(input)
    if (rgbMatch != null) {
        val r = rgbMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val g = rgbMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val b = rgbMatch.groupValues[3].toIntOrNull()?.coerceIn(0, 255) ?: return null
        return Triple(r, g, b)
    }
    return null
}

private fun studioRgbToHsl(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
    val rf = r / 255.0
    val gf = g / 255.0
    val bf = b / 255.0
    val maxC = max(rf, max(gf, bf))
    val minC = min(rf, min(gf, bf))
    val l = (maxC + minC) / 2.0
    if (maxC == minC) return Triple(0.0, 0.0, l * 100.0)
    val d = maxC - minC
    val s = if (l > 0.5) d / (2.0 - maxC - minC) else d / (maxC + minC)
    val h = when (maxC) {
        rf -> ((gf - bf) / d + (if (gf < bf) 6 else 0)) * 60.0
        gf -> ((bf - rf) / d + 2) * 60.0
        else -> ((rf - gf) / d + 4) * 60.0
    }
    return Triple(h, s * 100.0, l * 100.0)
}

private fun studioRelativeLuminance(r: Int, g: Int, b: Int): Double {
    fun lin(c: Int): Double {
        val v = c / 255.0
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
}
