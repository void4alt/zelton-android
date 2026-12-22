package com.zelton.feature.tool

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import com.zelton.designsystem.components.OfflineModeBanner
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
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
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun DevNetworkCryptoStudioPanel(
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
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    when (def.id) {
        "dev_jwt_decode" -> JwtDecoderStudioPanel(
            def = def,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onLoadSampleClick = onLoadSampleClick,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_password" -> PasswordGeneratorStudioPanel(
            state = state,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_uuid" -> UuidGeneratorStudioPanel(
            state = state,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_hash" -> HashGeneratorStudioPanel(
            def = def,
            state = state,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onLoadSampleClick = onLoadSampleClick,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_timestamp" -> TimestampStudioPanel(
            def = def,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onLoadSampleClick = onLoadSampleClick,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_css_gradient" -> CssGradientStudioPanel(
            state = state,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_css_shadow" -> CssShadowStudioPanel(
            state = state,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_css_flexbox" -> CssFlexboxStudioPanel(
            state = state,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_css_grid" -> CssGridStudioPanel(
            state = state,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_svg_optimizer" -> SvgOptimizerStudioPanel(
            state = state,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onOptionChanged = onOptionChanged,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_svg_to_png" -> SvgToPngStudioPanel(
            def = def,
            state = state,
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onOptionChanged = onOptionChanged,
            onRunNow = onRunNow,
            onSaveFile = onSaveFile,
            onShareFile = onShareFile,
            onViewFile = onViewFile
        )
        "dev_cron_gen" -> CronGeneratorStudioPanel(
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_ip_info" -> IpInfoStudioPanel(
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_ipv4_subnet" -> Ipv4SubnetStudioPanel(
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onPasteClick = onPasteClick,
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
        "dev_port_ref" -> PortReferenceStudioPanel(
            textFieldValue = textFieldValue,
            onTextFieldValueChange = onTextFieldValueChange,
            onCopyOutput = onCopyOutput
        )
        "dev_http_builder" -> HttpBuilderStudioPanel(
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
    }
}

// ============================================================================
// Shared Studio Primitives
// ============================================================================

@Composable
private fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { next ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                }
            )
            .padding(vertical = ZeltonSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(ZeltonSpacing.sm))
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioChipGroup(
    label: String,
    choices: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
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

@Composable
private fun StudioKeyValueCard(
    label: String,
    value: String,
    onCopy: (String) -> Unit,
    accentValue: Boolean = false,
    badge: String? = null
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCopy(value)
        },
        shape = ZeltonTheme.shapes.input,
        color = colors.backgroundSecondary,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    if (!badge.isNullOrBlank()) {
                        Surface(
                            shape = ZeltonTheme.shapes.small,
                            color = colors.surfaceElevated
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value,
                    style = ZeltonMonoStyle.copy(
                        color = if (accentValue) colors.primaryAccent else colors.textPrimary,
                        fontWeight = if (accentValue) FontWeight.SemiBold else FontWeight.Medium
                    )
                )
            }
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCopy(value)
                }
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun StudioCodeOutputCard(
    title: String,
    code: String,
    extension: String,
    mimeType: String,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val textOut = remember(code, extension, mimeType) {
        ToolExecutionResult.TextOutput(text = code, extension = extension, mimeType = mimeType)
    }
    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Row {
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCopyOutput(code)
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                }
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onExportOutput(textOut)
                }) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                }
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShareOutput(textOut)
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(ZeltonSpacing.md)
            ) {
                Text(
                    text = code,
                    style = ZeltonMonoStyle.copy(color = colors.textPrimary)
                )
            }
        }
    }
}

@Composable
private fun StudioStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = ZeltonTheme.shapes.pill,
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

private val studioPrettyJson = Json {
    prettyPrint = true
    prettyPrintIndent = "  "
}

private val studioStrictJson = Json { isLenient = false }

// ============================================================================
// 1. JWT Decoder Studio (dev_jwt_decode)
// ============================================================================

private data class DecodedJwtData(
    val headerPretty: String,
    val headerClaims: List<Pair<String, String>>,
    val payloadPretty: String,
    val payloadClaims: List<Pair<String, String>>,
    val signatureB64: String,
    val signatureHex: String,
    val alg: String?,
    val typ: String?,
    val expEpochSec: Long?
)

private sealed interface JwtDecodeOutcome {
    data object Empty : JwtDecodeOutcome
    data class Valid(val data: DecodedJwtData) : JwtDecodeOutcome
    data class Invalid(val message: String) : JwtDecodeOutcome
}

private class JwtSegmentVisualTransformation(
    private val headerColor: Color,
    private val payloadColor: Color,
    private val signatureColor: Color,
    private val dotColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val firstDot = raw.indexOf('.')
        val secondDot = if (firstDot >= 0) raw.indexOf('.', firstDot + 1) else -1
        val colored = buildAnnotatedString {
            append(raw)
            if (firstDot < 0) {
                addStyle(SpanStyle(color = headerColor), 0, raw.length)
            } else {
                addStyle(SpanStyle(color = headerColor), 0, firstDot)
                addStyle(SpanStyle(color = dotColor, fontWeight = FontWeight.Bold), firstDot, firstDot + 1)
                if (secondDot < 0) {
                    addStyle(SpanStyle(color = payloadColor), firstDot + 1, raw.length)
                } else {
                    addStyle(SpanStyle(color = payloadColor), firstDot + 1, secondDot)
                    addStyle(SpanStyle(color = dotColor, fontWeight = FontWeight.Bold), secondDot, secondDot + 1)
                    addStyle(SpanStyle(color = signatureColor), secondDot + 1, raw.length)
                }
            }
        }
        return TransformedText(colored, OffsetMapping.Identity)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JwtDecoderStudioPanel(
    def: ToolDefinition,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val outcome = remember(textFieldValue.text) { decodeJwtLive(textFieldValue.text) }
    val jwtTransform = remember(colors) {
        JwtSegmentVisualTransformation(
            headerColor = colors.primaryAccent,
            payloadColor = colors.success,
            signatureColor = colors.secondaryAccent,
            dotColor = colors.textMuted
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Explicit security notice
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.warningContainer,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.warning.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                Text(
                    text = "Offline decode only — signature not verified",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.warning
                )
            }
        }

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Encoded JWT", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row {
                    ZeltonTextButton(text = "Paste", onClick = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        onPasteClick()
                    }, leadingIcon = Icons.Rounded.ContentPaste)
                    ZeltonTextButton(text = "Sample Token", onClick = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        onLoadSampleClick()
                    })
                    if (textFieldValue.text.isNotEmpty()) {
                        IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.md),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                JwtLegendDot("Header", colors.primaryAccent)
                JwtLegendDot("Payload", colors.success)
                JwtLegendDot("Signature", colors.secondaryAccent)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp),
                textStyle = ZeltonMonoStyle,
                visualTransformation = jwtTransform,
                placeholder = {
                    Text(
                        text = "Paste header.payload.signature or tap Sample Token…",
                        style = ZeltonMonoStyle,
                        color = colors.textMuted
                    )
                },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
        }

        when (outcome) {
            JwtDecodeOutcome.Empty -> {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Paste any JWT above or tap Sample Token to inspect its Header, Payload claims, Expiration status, and Signature live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
            is JwtDecodeOutcome.Invalid -> {
                ZeltonErrorBanner(message = outcome.message)
            }
            is JwtDecodeOutcome.Valid -> {
                val jwt = outcome.data
                val nowSec = remember(textFieldValue.text) { Instant.now().epochSecond }
                val expStatus = when {
                    jwt.expEpochSec == null -> Triple("No exp", colors.surfaceElevated, colors.textSecondary)
                    jwt.expEpochSec < nowSec -> Triple("Expired", colors.errorContainer, colors.error)
                    else -> Triple("Valid", colors.successContainer, colors.success)
                }

                // Header Card
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            Text("Header", style = MaterialTheme.typography.titleMedium, color = colors.primaryAccent)
                            jwt.alg?.let {
                                StudioStatusPill(
                                    text = it,
                                    containerColor = colors.surfaceElevated,
                                    contentColor = colors.primaryAccent
                                )
                            }
                            jwt.typ?.let {
                                StudioStatusPill(
                                    text = it,
                                    containerColor = colors.backgroundSecondary,
                                    contentColor = colors.textSecondary
                                )
                            }
                        }
                        IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyOutput(jwt.headerPretty)
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Header", tint = colors.primaryAccent)
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                    ) {
                        Text(
                            text = jwt.headerPretty,
                            style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(ZeltonSpacing.md)
                        )
                    }
                }

                // Payload Claims Card
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            Text("Payload Claims", style = MaterialTheme.typography.titleMedium, color = colors.success)
                            StudioStatusPill(
                                text = expStatus.first,
                                containerColor = expStatus.second,
                                contentColor = expStatus.third,
                                icon = when (expStatus.first) {
                                    "Valid" -> Icons.Rounded.CheckCircle
                                    "Expired" -> Icons.Rounded.ErrorOutline
                                    else -> null
                                }
                            )
                        }
                        IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyOutput(jwt.payloadPretty)
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Payload", tint = colors.primaryAccent)
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    if (jwt.payloadClaims.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                            jwt.payloadClaims.forEach { (k, v) ->
                                val note = if (k in setOf("exp", "iat", "nbf")) {
                                    v.toLongOrNull()?.let { epoch ->
                                        runCatching {
                                            DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochSecond(epoch))
                                        }.getOrNull()
                                    }
                                } else null
                                StudioKeyValueCard(
                                    label = k,
                                    value = if (note != null) "$v  ($note)" else v,
                                    badge = if (k == "exp") expStatus.first else null,
                                    onCopy = { onCopyOutput(v) }
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = colors.backgroundSecondary,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                        ) {
                            Text(
                                text = jwt.payloadPretty,
                                style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(ZeltonSpacing.md)
                            )
                        }
                    }
                }

                // Signature Card
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Signature", style = MaterialTheme.typography.titleMedium, color = colors.secondaryAccent)
                        Row {
                            val fullReport = buildString {
                                appendLine("=== HEADER ===")
                                appendLine(jwt.headerPretty)
                                appendLine()
                                appendLine("=== PAYLOAD ===")
                                appendLine(jwt.payloadPretty)
                                if (jwt.signatureB64.isNotEmpty()) {
                                    appendLine()
                                    appendLine("=== SIGNATURE (Base64URL) ===")
                                    append(jwt.signatureB64)
                                }
                            }
                            val reportOut = ToolExecutionResult.TextOutput(fullReport, extension = "txt")
                            IconButton(onClick = { onExportOutput(reportOut) }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export JWT Report", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onShareOutput(reportOut) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share JWT Report", tint = colors.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    if (jwt.signatureB64.isEmpty()) {
                        Text(
                            text = "Unsigned token (empty signature segment)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                            StudioKeyValueCard(
                                label = "Base64URL",
                                value = jwt.signatureB64,
                                onCopy = onCopyOutput
                            )
                            if (jwt.signatureHex.isNotEmpty()) {
                                StudioKeyValueCard(
                                    label = "Hex Bytes",
                                    value = jwt.signatureHex,
                                    onCopy = onCopyOutput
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
private fun JwtLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(ZeltonTheme.shapes.pill)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

private fun decodeJwtLive(raw: String): JwtDecodeOutcome {
    val token = raw.trim()
    if (token.isEmpty()) return JwtDecodeOutcome.Empty
    val parts = token.split('.')
    if (parts.size < 2 || parts.size > 3) {
        return JwtDecodeOutcome.Invalid("JWT must have 2 or 3 dot-separated segments")
    }
    if (parts[0].isEmpty()) return JwtDecodeOutcome.Invalid("JWT header segment is empty")
    if (parts[1].isEmpty()) return JwtDecodeOutcome.Invalid("JWT payload segment is empty")

    return runCatching {
        val headerStr = decodeBase64UrlSegment("header", parts[0]).toString(Charsets.UTF_8)
        val payloadStr = decodeBase64UrlSegment("payload", parts[1]).toString(Charsets.UTF_8)
        val headerEl = runCatching { studioStrictJson.parseToJsonElement(headerStr) }.getOrNull()
        val payloadEl = runCatching { studioStrictJson.parseToJsonElement(payloadStr) }.getOrNull()

        val headerPretty = headerEl?.let { studioPrettyJson.encodeToString(JsonElement.serializer(), it) } ?: headerStr
        val payloadPretty = payloadEl?.let { studioPrettyJson.encodeToString(JsonElement.serializer(), it) } ?: payloadStr

        val headerClaims = extractJsonClaims(headerEl)
        val payloadClaims = extractJsonClaims(payloadEl)
        val headerObj = headerEl as? JsonObject
        val payloadObj = payloadEl as? JsonObject

        val alg = (headerObj?.get("alg") as? JsonPrimitive)?.content
        val typ = (headerObj?.get("typ") as? JsonPrimitive)?.content
        val expSec = (payloadObj?.get("exp") as? JsonPrimitive)?.content?.toLongOrNull()

        val sigPart = if (parts.size == 3) parts[2] else ""
        if (sigPart.any { it.isWhitespace() }) {
            throw IllegalArgumentException("JWT signature contains whitespace")
        }
        val sigHex = if (sigPart.isNotEmpty()) {
            runCatching {
                decodeBase64UrlSegment("signature", sigPart).joinToString("") { "%02x".format(it) }
            }.getOrDefault("")
        } else ""

        JwtDecodeOutcome.Valid(
            DecodedJwtData(
                headerPretty = headerPretty,
                headerClaims = headerClaims,
                payloadPretty = payloadPretty,
                payloadClaims = payloadClaims,
                signatureB64 = sigPart,
                signatureHex = sigHex,
                alg = alg,
                typ = typ,
                expEpochSec = expSec
            )
        )
    }.getOrElse { err ->
        JwtDecodeOutcome.Invalid(err.message ?: "Failed to decode JWT")
    }
}

private fun decodeBase64UrlSegment(name: String, segment: String): ByteArray {
    if (segment.any { it.isWhitespace() }) throw IllegalArgumentException("Whitespace is not allowed in $name")
    val eqIdx = segment.indexOf('=')
    val padded = if (eqIdx >= 0) {
        if (segment.substring(eqIdx).any { it != '=' }) throw IllegalArgumentException("Invalid Base64URL padding in $name")
        val eqCount = segment.length - eqIdx
        val expectedPad = (4 - eqIdx % 4) % 4
        if (eqCount > 2 || segment.length % 4 != 0 || eqIdx % 4 == 1 || eqCount != expectedPad) {
            throw IllegalArgumentException("Invalid Base64URL padding in $name")
        }
        segment
    } else {
        if (segment.length % 4 == 1) throw IllegalArgumentException("Invalid Base64URL length in $name")
        segment + "=".repeat((4 - segment.length % 4) % 4)
    }
    return Base64.getUrlDecoder().decode(padded)
}

private fun extractJsonClaims(el: JsonElement?): List<Pair<String, String>> {
    val obj = el as? JsonObject ?: return emptyList()
    return obj.entries.map { (k, v) ->
        val str = when (v) {
            is JsonPrimitive -> if (v.isString) v.content else v.toString()
            is JsonArray, is JsonObject -> v.toString()
        }
        k to str
    }
}

// ============================================================================
// 2. Password Generator Studio (dev_password)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PasswordGeneratorStudioPanel(
    state: ToolScreenState,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val rng = remember { SecureRandom() }

    var regenNonce by remember { mutableIntStateOf(0) }
    val length = (state.options["length"]?.toFloatOrNull()?.roundToInt() ?: 20).coerceIn(4, 64)
    val count = (state.options["count"]?.toFloatOrNull()?.roundToInt() ?: 5).coerceIn(1, 15)
    val upper = state.options["upper"]?.toBooleanStrictOrNull() ?: true
    val lower = state.options["lower"]?.toBooleanStrictOrNull() ?: true
    val digits = state.options["digits"]?.toBooleanStrictOrNull() ?: true
    val symbols = state.options["symbols"]?.toBooleanStrictOrNull() ?: true

    val pool = remember(upper, lower, digits, symbols) {
        buildString {
            if (upper) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (lower) append("abcdefghijklmnopqrstuvwxyz")
            if (digits) append("0123456789")
            if (symbols) append("!@#\$%^&*()-_=+[]{};:,.?")
        }
    }

    val passwords = remember(length, count, pool, regenNonce) {
        if (pool.isEmpty()) emptyList()
        else (1..count).map {
            buildString(length) {
                repeat(length) { append(pool[rng.nextInt(pool.length)]) }
            }
        }
    }

    val entropyBits = remember(length, pool) {
        if (pool.isEmpty()) 0 else (length * log2(pool.length.toDouble())).roundToInt()
    }

    val strength = remember(entropyBits) {
        when {
            entropyBits < 40 -> Triple("Weak", 0.25f, colors.error)
            entropyBits < 65 -> Triple("Fair", 0.50f, colors.warning)
            entropyBits < 95 -> Triple("Strong", 0.78f, colors.success)
            else -> Triple("Fortress", 1.0f, colors.primaryAccent)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Hero Password Card
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                    Text("Generated Password", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                StudioStatusPill(
                    text = "${strength.first} · $entropyBits bits",
                    containerColor = strength.third.copy(alpha = 0.16f),
                    contentColor = strength.third
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))

            if (passwords.isEmpty()) {
                ZeltonErrorBanner("Enable at least one character set below")
            } else {
                val hero = passwords.first()
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCopyOutput(hero)
                    },
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.primaryAccent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ZeltonSpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hero,
                            style = ZeltonMonoStyle.copy(
                                fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryAccent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyOutput(hero)
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy hero password", tint = colors.primaryAccent)
                        }
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                // Strength bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(ZeltonTheme.shapes.pill)
                        .background(colors.backgroundSecondary)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(strength.second)
                            .height(8.dp)
                            .clip(ZeltonTheme.shapes.pill)
                            .background(strength.third)
                    )
                }
            }
        }

        // Presets + Controls
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Quick Presets", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                val isPin = length == 6 && !upper && !lower && digits && !symbols
                val isMem = length == 16 && upper && lower && digits && !symbols
                val isMax = length == 32 && upper && lower && digits && symbols
                ZeltonCategoryChip(
                    label = "PIN 6",
                    selected = isPin,
                    onClick = {
                        onOptionChanged("length", "6")
                        onOptionChanged("upper", "false")
                        onOptionChanged("lower", "false")
                        onOptionChanged("digits", "true")
                        onOptionChanged("symbols", "false")
                    }
                )
                ZeltonCategoryChip(
                    label = "Memorable 16",
                    selected = isMem,
                    onClick = {
                        onOptionChanged("length", "16")
                        onOptionChanged("upper", "true")
                        onOptionChanged("lower", "true")
                        onOptionChanged("digits", "true")
                        onOptionChanged("symbols", "false")
                    }
                )
                ZeltonCategoryChip(
                    label = "Max 32",
                    selected = isMax,
                    onClick = {
                        onOptionChanged("length", "32")
                        onOptionChanged("upper", "true")
                        onOptionChanged("lower", "true")
                        onOptionChanged("digits", "true")
                        onOptionChanged("symbols", "true")
                    }
                )
            }

            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Length",
                value = length.toFloat(),
                onValueChange = { onOptionChanged("length", it.roundToInt().toString()) },
                valueRange = 4f..64f,
                step = 1f,
                unit = "chars"
            )
            ZeltonSlider(
                label = "Count",
                value = count.toFloat(),
                onValueChange = { onOptionChanged("count", it.roundToInt().toString()) },
                valueRange = 1f..15f,
                step = 1f
            )

            Spacer(Modifier.height(ZeltonSpacing.xs))
            StudioSwitchRow("Uppercase (A-Z)", upper) { onOptionChanged("upper", it.toString()) }
            StudioSwitchRow("Lowercase (a-z)", lower) { onOptionChanged("lower", it.toString()) }
            StudioSwitchRow("Digits (0-9)", digits) { onOptionChanged("digits", it.toString()) }
            StudioSwitchRow("Symbols (!@#$...)", symbols) { onOptionChanged("symbols", it.toString()) }

            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonPrimaryButton(
                text = "Regenerate",
                onClick = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    regenNonce++
                },
                enabled = pool.isNotEmpty(),
                leadingIcon = Icons.Rounded.Refresh,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Multi-password tap-to-copy list
        if (passwords.isNotEmpty()) {
            val allText = passwords.joinToString("\n")
            val textOut = ToolExecutionResult.TextOutput(allText, extension = "txt")
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Batch (${passwords.size}) · Tap any row to copy", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Row {
                        IconButton(onClick = { onCopyOutput(allText) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy all", tint = colors.primaryAccent)
                        }
                        IconButton(onClick = { onExportOutput(textOut) }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                        }
                        IconButton(onClick = { onShareOutput(textOut) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                    passwords.forEachIndexed { idx, pw ->
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopyOutput(pw)
                            },
                            shape = ZeltonTheme.shapes.small,
                            color = colors.backgroundSecondary,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                    modifier = Modifier.width(28.dp)
                                )
                                Text(
                                    text = pw,
                                    style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 3. UUID v4/v7 Generator Studio (dev_uuid)
// ============================================================================

@Composable
private fun UuidGeneratorStudioPanel(
    state: ToolScreenState,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val rng = remember { SecureRandom() }
    var regenNonce by remember { mutableIntStateOf(0) }

    val version = state.options["version"] ?: "v4 (Random)"
    val count = (state.options["count"]?.toFloatOrNull()?.roundToInt() ?: 5).coerceIn(1, 50)
    val uppercase = state.options["uppercase"]?.toBooleanStrictOrNull() ?: false
    val noHyphens = state.options["noHyphens"]?.toBooleanStrictOrNull() ?: false

    val uuids = remember(version, count, uppercase, noHyphens, regenNonce) {
        (1..count).map {
            var id = if (version.startsWith("v7")) generateStudioUuidV7(rng) else UUID.randomUUID().toString()
            if (noHyphens) id = id.replace("-", "")
            if (uppercase) id = id.uppercase(Locale.ROOT)
            id
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            StudioChipGroup(
                label = "UUID Version",
                choices = listOf("v4 (Random)", "v7 (Time-ordered)"),
                selected = version,
                onSelect = { onOptionChanged("version", it) }
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Quantity",
                value = count.toFloat(),
                onValueChange = { onOptionChanged("count", it.roundToInt().toString()) },
                valueRange = 1f..50f,
                step = 1f
            )
            StudioSwitchRow("Uppercase", uppercase) { onOptionChanged("uppercase", it.toString()) }
            StudioSwitchRow("Strip hyphens", noHyphens) { onOptionChanged("noHyphens", it.toString()) }
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonPrimaryButton(
                text = "Generate New UUIDs",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    regenNonce++
                },
                leadingIcon = Icons.Rounded.Refresh,
                modifier = Modifier.fillMaxWidth()
            )
        }

        StatSummaryStrip(
            stats = listOf(
                StatItem("Version", if (version.startsWith("v7")) "UUIDv7" else "UUIDv4"),
                StatItem("Count", count.toString()),
                StatItem("Format", if (noHyphens) "32-char Hex" else "Canonical 36")
            )
        )

        val allText = uuids.joinToString("\n")
        val textOut = ToolExecutionResult.TextOutput(allText, extension = "txt")
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Generated UUIDs · Tap to copy", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row {
                    IconButton(onClick = { onCopyOutput(allText) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy all", tint = colors.primaryAccent)
                    }
                    IconButton(onClick = { onExportOutput(textOut) }) {
                        Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                    }
                    IconButton(onClick = { onShareOutput(textOut) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                uuids.forEachIndexed { idx, id ->
                    StudioKeyValueCard(
                        label = "UUID #${idx + 1}",
                        value = id,
                        accentValue = idx == 0,
                        onCopy = onCopyOutput
                    )
                }
            }
        }
    }
}

private fun generateStudioUuidV7(rng: SecureRandom): String {
    val bytes = ByteArray(16)
    rng.nextBytes(bytes)
    val ts = System.currentTimeMillis()
    bytes[0] = ((ts ushr 40) and 0xFF).toByte()
    bytes[1] = ((ts ushr 32) and 0xFF).toByte()
    bytes[2] = ((ts ushr 24) and 0xFF).toByte()
    bytes[3] = ((ts ushr 16) and 0xFF).toByte()
    bytes[4] = ((ts ushr 8) and 0xFF).toByte()
    bytes[5] = (ts and 0xFF).toByte()
    bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x70).toByte()
    bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
    val bb = ByteBuffer.wrap(bytes)
    return UUID(bb.long, bb.long).toString()
}

// ============================================================================
// 4. Hash Generator Studio (dev_hash)
// ============================================================================

@Composable
private fun HashGeneratorStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val upper = state.options["uppercase"]?.toBooleanStrictOrNull() ?: false
    var expectedHash by rememberSaveable(def.id) { mutableStateOf("") }

    val digests = remember(textFieldValue.text, upper) {
        val bytes = textFieldValue.text.toByteArray(Charsets.UTF_8)
        listOf(
            Triple("MD5", "128-bit", computeDigestHex("MD5", bytes, upper)),
            Triple("SHA-1", "160-bit", computeDigestHex("SHA-1", bytes, upper)),
            Triple("SHA-256", "256-bit", computeDigestHex("SHA-256", bytes, upper)),
            Triple("SHA-512", "512-bit", computeDigestHex("SHA-512", bytes, upper))
        )
    }

    val expectedClean = expectedHash.trim()
    val matchedAlgo = remember(expectedClean, digests) {
        if (expectedClean.isEmpty()) null
        else digests.firstOrNull { (_, _, hex) -> hex.equals(expectedClean, ignoreCase = true) }?.first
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
                Text("Input Payload", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row {
                    ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
                    ZeltonTextButton(text = "Sample", onClick = onLoadSampleClick)
                    if (textFieldValue.text.isNotEmpty()) {
                        IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("Type or paste text to hash live…", style = ZeltonMonoStyle, color = colors.textMuted) },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            StudioSwitchRow("Uppercase hex", upper) { onOptionChanged("uppercase", it.toString()) }
        }

        // Inline Hash Verifier
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verify Digest", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                if (expectedClean.isNotEmpty()) {
                    if (matchedAlgo != null) {
                        StudioStatusPill(
                            text = "MATCH · $matchedAlgo",
                            containerColor = colors.successContainer,
                            contentColor = colors.success,
                            icon = Icons.Rounded.VerifiedUser
                        )
                    } else {
                        StudioStatusPill(
                            text = "MISMATCH",
                            containerColor = colors.errorContainer,
                            contentColor = colors.error,
                            icon = Icons.Rounded.ErrorOutline
                        )
                    }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = expectedHash,
                onValueChange = { expectedHash = it },
                label = { Text("Compare against expected hash") },
                placeholder = { Text("Paste MD5 / SHA-1 / SHA-256 / SHA-512 hex…", style = ZeltonMonoStyle, color = colors.textMuted) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                trailingIcon = if (expectedHash.isNotEmpty()) {
                    {
                        IconButton(onClick = { expectedHash = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                        }
                    }
                } else null,
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
        }

        val fullReport = digests.joinToString("\n") { (algo, _, hex) -> "$algo: $hex" }
        val textOut = ToolExecutionResult.TextOutput(fullReport, extension = "txt")
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Digests (${textFieldValue.text.toByteArray().size} B)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row {
                    IconButton(onClick = { onCopyOutput(fullReport) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy all", tint = colors.primaryAccent)
                    }
                    IconButton(onClick = { onExportOutput(textOut) }) {
                        Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                    }
                    IconButton(onClick = { onShareOutput(textOut) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                digests.forEach { (algo, bits, hex) ->
                    val isMatched = matchedAlgo == algo
                    StudioKeyValueCard(
                        label = algo,
                        value = hex,
                        badge = if (isMatched) "MATCH · $bits" else bits,
                        accentValue = isMatched || algo == "SHA-256",
                        onCopy = onCopyOutput
                    )
                }
            }
        }
    }
}

private fun computeDigestHex(algo: String, bytes: ByteArray, upper: Boolean): String {
    val hex = MessageDigest.getInstance(algo).digest(bytes).joinToString("") { "%02x".format(it) }
    return if (upper) hex.uppercase(Locale.ROOT) else hex
}

// ============================================================================
// 5. Timestamp / Unix Converter Studio (dev_timestamp)
// ============================================================================

@Composable
private fun TimestampStudioPanel(
    def: ToolDefinition,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onLoadSampleClick: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    var nowEpochSec by remember { mutableLongStateOf(Instant.now().epochSecond) }
    LaunchedEffect(Unit) {
        while (true) {
            nowEpochSec = Instant.now().epochSecond
            delay(1000L)
        }
    }

    val parsedInstant = remember(textFieldValue.text, nowEpochSec) {
        val raw = textFieldValue.text.trim()
        if (raw.isEmpty()) {
            Result.success(Instant.ofEpochSecond(nowEpochSec))
        } else {
            val num = raw.toLongOrNull()
            if (num != null) {
                runCatching {
                    if (abs(num) >= 1_000_000_000_000L) Instant.ofEpochMilli(num)
                    else Instant.ofEpochSecond(num)
                }
            } else {
                runCatching { Instant.parse(raw) }
            }
        }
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
                Text("Epoch or ISO-8601", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Row {
                    ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
                    ZeltonTextButton(text = "Sample", onClick = onLoadSampleClick)
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("Unix seconds, millis, or 2026-12-05T10:00:00Z", style = ZeltonMonoStyle, color = colors.textMuted) },
                trailingIcon = if (textFieldValue.text.isNotEmpty()) {
                    {
                        IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                        }
                    }
                } else null,
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonPrimaryButton(
                text = "Use Now ($nowEpochSec)",
                onClick = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTextFieldValueChange(TextFieldValue(nowEpochSec.toString()))
                },
                leadingIcon = Icons.Rounded.Schedule,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val instant = parsedInstant.getOrNull()
        if (instant == null) {
            ZeltonErrorBanner("Enter Unix epoch seconds/millis or ISO-8601 UTC (e.g. 2026-12-05T10:00:00Z)")
        } else {
            val utcIso = DateTimeFormatter.ISO_INSTANT.format(instant)
            val zone = ZoneId.systemDefault()
            val localStr = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.US).withZone(zone).format(instant)
            val utcHuman = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).withZone(ZoneId.of("UTC")).format(instant)
            val millisStr = runCatching { instant.toEpochMilli().toString() }.getOrElse { "Out of 64-bit range" }
            val relative = formatRelativeInstant(instant, Instant.ofEpochSecond(nowEpochSec))

            val report = buildString {
                appendLine("Unix (seconds): ${instant.epochSecond}")
                appendLine("Unix (millis): $millisStr")
                appendLine("ISO-8601 (UTC): $utcIso")
                appendLine("UTC: $utcHuman")
                appendLine("Local (${zone.id}): $localStr")
                append("Relative: $relative")
            }
            val textOut = ToolExecutionResult.TextOutput(report, extension = "txt")

            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (textFieldValue.text.isBlank()) "Live Current Time" else "Converted Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Row {
                        IconButton(onClick = { onCopyOutput(report) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy all", tint = colors.primaryAccent)
                        }
                        IconButton(onClick = { onExportOutput(textOut) }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                        }
                        IconButton(onClick = { onShareOutput(textOut) }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                    StudioKeyValueCard("ISO-8601", utcIso, onCopy = onCopyOutput, accentValue = true)
                    StudioKeyValueCard("UTC", utcHuman, onCopy = onCopyOutput)
                    StudioKeyValueCard("Local (${zone.id})", localStr, onCopy = onCopyOutput)
                    StudioKeyValueCard("Relative", relative, onCopy = onCopyOutput)
                    StudioKeyValueCard("Unix Seconds", instant.epochSecond.toString(), onCopy = onCopyOutput)
                    StudioKeyValueCard("Unix Milliseconds", millisStr, onCopy = onCopyOutput)
                }
            }
        }
    }
}

private fun formatRelativeInstant(target: Instant, now: Instant): String {
    val secs = Duration.between(now, target).seconds
    val absSecs = abs(secs)
    if (absSecs < 5) return "just now"
    val unit = when {
        absSecs < 60 -> "$absSecs second${if (absSecs == 1L) "" else "s"}"
        absSecs < 3600 -> {
            val m = absSecs / 60
            "$m minute${if (m == 1L) "" else "s"}"
        }
        absSecs < 86_400 -> {
            val h = absSecs / 3600
            "$h hour${if (h == 1L) "" else "s"}"
        }
        absSecs < 86_400 * 30 -> {
            val d = absSecs / 86_400
            "$d day${if (d == 1L) "" else "s"}"
        }
        absSecs < 86_400 * 365 -> {
            val mo = absSecs / (86_400 * 30)
            "$mo month${if (mo == 1L) "" else "s"}"
        }
        else -> {
            val y = absSecs / (86_400 * 365)
            "$y year${if (y == 1L) "" else "s"}"
        }
    }
    return if (secs < 0) "$unit ago" else "in $unit"
}

// ============================================================================
// 6. CSS Visual Generators (Gradient, Shadow, Flexbox, Grid)
// ============================================================================

private fun parseStudioHexColor(raw: String, fallback: Color): Color {
    val clean = raw.trim().removePrefix("#")
    return when {
        clean.matches(Regex("[0-9A-Fa-f]{6}")) -> Color(("FF$clean").toLong(16))
        clean.matches(Regex("[0-9A-Fa-f]{8}")) -> Color(clean.toLong(16))
        clean.matches(Regex("[0-9A-Fa-f]{3}")) -> {
            val expanded = "${clean[0]}${clean[0]}${clean[1]}${clean[1]}${clean[2]}${clean[2]}"
            Color(("FF$expanded").toLong(16))
        }
        else -> fallback
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CssGradientStudioPanel(
    state: ToolScreenState,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val type = state.options["type"] ?: "Linear"
    val angle = state.options["angle"]?.toFloatOrNull()?.roundToInt() ?: 135
    val c1Raw = state.options["color1"] ?: "#F59E0B"
    val c2Raw = state.options["color2"] ?: "#EA580C"
    val c3Raw = state.options["color3"] ?: ""

    val c1 = remember(c1Raw) { parseStudioHexColor(c1Raw, Color(0xFFF59E0B)) }
    val c2 = remember(c2Raw) { parseStudioHexColor(c2Raw, Color(0xFFEA580C)) }
    val c3 = remember(c3Raw) { if (c3Raw.isBlank()) null else parseStudioHexColor(c3Raw, Color(0xFF7C2D12)) }
    val colorStops = remember(c1, c2, c3) { listOfNotNull(c1, c2, c3) }

    val stopsStr = listOf(c1Raw.trim(), c2Raw.trim(), c3Raw.trim()).filter { it.isNotEmpty() }.joinToString(", ")
    val cssFn = when (type) {
        "Radial" -> "radial-gradient(circle, $stopsStr)"
        "Conic" -> "conic-gradient(from ${angle}deg, $stopsStr)"
        else -> "linear-gradient(${angle}deg, $stopsStr)"
    }
    val cssCode = """
        .zelton-gradient {
          background: ${c1Raw.trim().ifBlank { "#F59E0B" }};
          background: $cssFn;
        }
    """.trimIndent()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Live Gradient Preview Box
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Text("Live Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(ZeltonTheme.shapes.input)
                    .border(ZeltonSpacing.borderWidth, colors.border, ZeltonTheme.shapes.input)
            ) {
                val brush = when (type) {
                    "Radial" -> Brush.radialGradient(
                        colors = colorStops,
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.6f
                    )
                    "Conic" -> Brush.sweepGradient(
                        colors = colorStops + colorStops.first(),
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                    else -> {
                        val rad = (angle - 90.0) * PI / 180.0
                        val dx = cos(rad).toFloat() * size.width / 2f
                        val dy = sin(rad).toFloat() * size.height / 2f
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        Brush.linearGradient(
                            colors = colorStops,
                            start = Offset(cx - dx, cy - dy),
                            end = Offset(cx + dx, cy + dy)
                        )
                    }
                }
                drawRect(brush = brush)
            }
        }

        // Presets & Controls
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Presets", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            val presets = listOf(
                Triple("Honey Sunset", "#F59E0B" to "#EA580C", "" to 135),
                Triple("Oceanic", "#0EA5E9" to "#1E3A8A", "#06B6D4" to 120),
                Triple("Emerald", "#10B981" to "#065F46", "" to 45),
                Triple("Berry", "#EC4899" to "#7C3AED", "#3B82F6" to 135)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                presets.forEach { (name, pair, thirdAndAngle) ->
                    val selected = c1Raw.equals(pair.first, true) && c2Raw.equals(pair.second, true)
                    ZeltonCategoryChip(
                        label = name,
                        selected = selected,
                        onClick = {
                            onOptionChanged("color1", pair.first)
                            onOptionChanged("color2", pair.second)
                            onOptionChanged("color3", thirdAndAngle.first)
                            onOptionChanged("angle", thirdAndAngle.second.toString())
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))
            StudioChipGroup(
                label = "Gradient Type",
                choices = listOf("Linear", "Radial", "Conic"),
                selected = type,
                onSelect = { onOptionChanged("type", it) }
            )
            if (type != "Radial") {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                ZeltonSlider(
                    label = "Angle",
                    value = angle.toFloat(),
                    onValueChange = { onOptionChanged("angle", it.roundToInt().toString()) },
                    valueRange = 0f..360f,
                    step = 15f,
                    unit = "°"
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ColorHexInputRow("Start Color", c1Raw, c1) { onOptionChanged("color1", it) }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ColorHexInputRow("End Color", c2Raw, c2) { onOptionChanged("color2", it) }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ColorHexInputRow("Third Stop (optional)", c3Raw, c3 ?: Color.Transparent) { onOptionChanged("color3", it) }
        }

        StudioCodeOutputCard(
            title = "Generated CSS",
            code = cssCode,
            extension = "css",
            mimeType = "text/css",
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
    }
}

@Composable
private fun ColorHexInputRow(
    label: String,
    value: String,
    previewColor: Color,
    onValueChange: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(ZeltonTheme.shapes.small)
                    .background(previewColor)
                    .border(1.dp, colors.border, ZeltonTheme.shapes.small)
            )
        },
        shape = ZeltonTheme.shapes.input,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primaryAccent,
            unfocusedBorderColor = colors.border,
            cursorColor = colors.primaryAccent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CssShadowStudioPanel(
    state: ToolScreenState,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val ox = state.options["offsetX"]?.toFloatOrNull()?.roundToInt() ?: 0
    val oy = state.options["offsetY"]?.toFloatOrNull()?.roundToInt() ?: 12
    val blur = state.options["blur"]?.toFloatOrNull()?.roundToInt() ?: 28
    val spread = state.options["spread"]?.toFloatOrNull()?.roundToInt() ?: -4
    val opacity = (state.options["opacity"]?.toFloatOrNull() ?: 0.25f).coerceIn(0.05f, 1f)
    val inset = state.options["inset"]?.toBooleanStrictOrNull() ?: false

    val prefix = if (inset) "inset " else ""
    val rule = "${prefix}${ox}px ${oy}px ${blur}px ${spread}px rgba(15, 23, 42, ${String.format(Locale.US, "%.2f", opacity)})"
    val cssCode = """
        .zelton-card {
          box-shadow: $rule;
          -webkit-box-shadow: $rule;
        }
    """.trimIndent()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Live Shadow Preview Stage
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Text("Live Shadow Stage", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(ZeltonTheme.shapes.input)
                    .background(Color(0xFFFFF5DF))
                    .border(ZeltonSpacing.borderWidth, colors.border, ZeltonTheme.shapes.input),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val boxW = size.width * 0.48f
                    val boxH = size.height * 0.46f
                    val left = (size.width - boxW) / 2f
                    val top = (size.height - boxH) / 2f
                    val corner = 16.dp.toPx()

                    val shadowColor = Color(0xFF0F172A).copy(alpha = opacity).toArgb()
                    val blurPx = blur.coerceAtLeast(0).toFloat() * 1.4f
                    val spreadPx = spread.toFloat() * 1.2f
                    val dxPx = ox.toFloat() * 1.4f
                    val dyPx = oy.toFloat() * 1.4f

                    drawIntoCanvas { canvas ->
                        val paint = AndroidPaint().apply {
                            isAntiAlias = true
                            color = shadowColor
                            if (blurPx > 0.5f) {
                                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                            }
                        }
                        if (!inset) {
                            canvas.nativeCanvas.drawRoundRect(
                                left + dxPx - spreadPx,
                                top + dyPx - spreadPx,
                                left + boxW + dxPx + spreadPx,
                                top + boxH + dyPx + spreadPx,
                                corner,
                                corner,
                                paint
                            )
                        }
                    }

                    // Card surface
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(left, top),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(corner, corner)
                    )

                    if (inset) {
                        drawIntoCanvas { canvas ->
                            val insetPaint = AndroidPaint().apply {
                                isAntiAlias = true
                                style = AndroidPaint.Style.STROKE
                                strokeWidth = (blur.coerceAtLeast(6) * 0.55f)
                                color = shadowColor
                                if (blurPx > 0.5f) {
                                    maskFilter = BlurMaskFilter(blurPx * 0.6f, BlurMaskFilter.Blur.NORMAL)
                                }
                            }
                            canvas.nativeCanvas.save()
                            val path = android.graphics.Path().apply {
                                addRoundRect(left, top, left + boxW, top + boxH, corner, corner, android.graphics.Path.Direction.CW)
                            }
                            canvas.nativeCanvas.clipPath(path)
                            canvas.nativeCanvas.drawRoundRect(
                                left + dxPx,
                                top + dyPx,
                                left + boxW + dxPx,
                                top + boxH + dyPx,
                                corner,
                                corner,
                                insetPaint
                            )
                            canvas.nativeCanvas.restore()
                        }
                    }
                }
                Text(
                    text = if (inset) "inset box" else ".zelton-card",
                    style = ZeltonMonoStyle.copy(color = Color(0xFF24170F), fontWeight = FontWeight.Bold)
                )
            }
        }

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Presets", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ZeltonCategoryChip("Subtle", selected = oy == 4 && blur == 12 && !inset, onClick = {
                    onOptionChanged("offsetX", "0"); onOptionChanged("offsetY", "4")
                    onOptionChanged("blur", "12"); onOptionChanged("spread", "0")
                    onOptionChanged("opacity", "0.15"); onOptionChanged("inset", "false")
                })
                ZeltonCategoryChip("Elevated", selected = oy == 12 && blur == 28 && !inset, onClick = {
                    onOptionChanged("offsetX", "0"); onOptionChanged("offsetY", "12")
                    onOptionChanged("blur", "28"); onOptionChanged("spread", "-4")
                    onOptionChanged("opacity", "0.25"); onOptionChanged("inset", "false")
                })
                ZeltonCategoryChip("Floating", selected = oy == 24 && blur == 48 && !inset, onClick = {
                    onOptionChanged("offsetX", "0"); onOptionChanged("offsetY", "24")
                    onOptionChanged("blur", "48"); onOptionChanged("spread", "-8")
                    onOptionChanged("opacity", "0.35"); onOptionChanged("inset", "false")
                })
                ZeltonCategoryChip("Inset", selected = inset, onClick = {
                    onOptionChanged("offsetX", "0"); onOptionChanged("offsetY", "6")
                    onOptionChanged("blur", "16"); onOptionChanged("spread", "0")
                    onOptionChanged("opacity", "0.25"); onOptionChanged("inset", "true")
                })
            }

            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider("Offset X", ox.toFloat(), { onOptionChanged("offsetX", it.roundToInt().toString()) }, -40f..40f, step = 2f, unit = "px")
            ZeltonSlider("Offset Y", oy.toFloat(), { onOptionChanged("offsetY", it.roundToInt().toString()) }, -40f..40f, step = 2f, unit = "px")
            ZeltonSlider("Blur Radius", blur.toFloat(), { onOptionChanged("blur", it.roundToInt().toString()) }, 0f..80f, step = 2f, unit = "px")
            ZeltonSlider("Spread", spread.toFloat(), { onOptionChanged("spread", it.roundToInt().toString()) }, -20f..30f, step = 1f, unit = "px")
            ZeltonSlider("Opacity", opacity, { onOptionChanged("opacity", String.format(Locale.US, "%.2f", it)) }, 0.05f..1f, step = 0.05f)
            StudioSwitchRow("Inset shadow", inset) { onOptionChanged("inset", it.toString()) }
        }

        StudioCodeOutputCard(
            title = "Generated CSS",
            code = cssCode,
            extension = "css",
            mimeType = "text/css",
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CssFlexboxStudioPanel(
    state: ToolScreenState,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val direction = state.options["direction"] ?: "row"
    val justify = state.options["justify"] ?: "space-between"
    val align = state.options["align"] ?: "center"
    val wrap = state.options["wrap"] ?: "wrap"
    val gap = (state.options["gap"]?.toFloatOrNull()?.roundToInt() ?: 16).coerceIn(0, 48)

    val cssCode = """
        .flex-container {
          display: flex;
          flex-direction: $direction;
          justify-content: $justify;
          align-items: $align;
          flex-wrap: $wrap;
          gap: ${gap}px;
        }
    """.trimIndent()

    val items = remember(direction) {
        val base = listOf("1", "2", "3", "4")
        if (direction.endsWith("reverse")) base.reversed() else base
    }
    val gapDp = (gap / 2).coerceIn(2, 24).dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Live Flexbox Preview Box
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Text("Live Flexbox Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Surface(
                shape = ZeltonTheme.shapes.input,
                color = colors.backgroundSecondary,
                border = BorderStroke(ZeltonSpacing.borderWidth, colors.primaryAccent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                val isRow = direction.startsWith("row")
                if (isRow) {
                    val hArr = when (justify) {
                        "center" -> Arrangement.spacedBy(gapDp, Alignment.CenterHorizontally)
                        "flex-end" -> Arrangement.spacedBy(gapDp, Alignment.End)
                        "space-between" -> Arrangement.SpaceBetween
                        "space-around" -> Arrangement.SpaceAround
                        "space-evenly" -> Arrangement.SpaceEvenly
                        else -> Arrangement.spacedBy(gapDp, Alignment.Start)
                    }
                    val vAlign = when (align) {
                        "flex-start" -> Alignment.Top
                        "flex-end" -> Alignment.Bottom
                        else -> Alignment.CenterVertically
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(ZeltonSpacing.md),
                        horizontalArrangement = hArr,
                        verticalAlignment = vAlign
                    ) {
                        items.forEachIndexed { idx, label ->
                            FlexPreviewItem(
                                label = label,
                                stretchCross = align == "stretch",
                                isRow = true,
                                sizeBoost = if (idx == 1) 12.dp else 0.dp
                            )
                        }
                    }
                } else {
                    val vArr = when (justify) {
                        "center" -> Arrangement.spacedBy(gapDp, Alignment.CenterVertically)
                        "flex-end" -> Arrangement.spacedBy(gapDp, Alignment.Bottom)
                        "space-between" -> Arrangement.SpaceBetween
                        "space-around" -> Arrangement.SpaceAround
                        "space-evenly" -> Arrangement.SpaceEvenly
                        else -> Arrangement.spacedBy(gapDp, Alignment.Top)
                    }
                    val hAlign = when (align) {
                        "flex-start" -> Alignment.Start
                        "flex-end" -> Alignment.End
                        else -> Alignment.CenterHorizontally
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(ZeltonSpacing.md),
                        verticalArrangement = vArr,
                        horizontalAlignment = hAlign
                    ) {
                        items.take(3).forEach { label ->
                            FlexPreviewItem(
                                label = label,
                                stretchCross = align == "stretch",
                                isRow = false,
                                sizeBoost = 0.dp
                            )
                        }
                    }
                }
            }
        }

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Presets", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ZeltonCategoryChip("Navbar", selected = direction == "row" && justify == "space-between", onClick = {
                    onOptionChanged("direction", "row"); onOptionChanged("justify", "space-between")
                    onOptionChanged("align", "center"); onOptionChanged("wrap", "nowrap"); onOptionChanged("gap", "16")
                })
                ZeltonCategoryChip("Centered", selected = justify == "center" && align == "center", onClick = {
                    onOptionChanged("direction", "row"); onOptionChanged("justify", "center")
                    onOptionChanged("align", "center"); onOptionChanged("wrap", "wrap"); onOptionChanged("gap", "12")
                })
                ZeltonCategoryChip("Column Stack", selected = direction == "column" && align == "stretch", onClick = {
                    onOptionChanged("direction", "column"); onOptionChanged("justify", "flex-start")
                    onOptionChanged("align", "stretch"); onOptionChanged("wrap", "nowrap"); onOptionChanged("gap", "12")
                })
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            StudioChipGroup("flex-direction", listOf("row", "column", "row-reverse", "column-reverse"), direction) {
                onOptionChanged("direction", it)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            StudioChipGroup("justify-content", listOf("flex-start", "center", "flex-end", "space-between", "space-around", "space-evenly"), justify) {
                onOptionChanged("justify", it)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            StudioChipGroup("align-items", listOf("stretch", "center", "flex-start", "flex-end", "baseline"), align) {
                onOptionChanged("align", it)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            StudioChipGroup("flex-wrap", listOf("nowrap", "wrap", "wrap-reverse"), wrap) {
                onOptionChanged("wrap", it)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonSlider("Gap", gap.toFloat(), { onOptionChanged("gap", it.roundToInt().toString()) }, 0f..48f, step = 4f, unit = "px")
        }

        StudioCodeOutputCard(
            title = "Generated Flexbox CSS",
            code = cssCode,
            extension = "css",
            mimeType = "text/css",
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
    }
}

@Composable
private fun FlexPreviewItem(
    label: String,
    stretchCross: Boolean,
    isRow: Boolean,
    sizeBoost: androidx.compose.ui.unit.Dp
) {
    val colors = ZeltonTheme.colors
    val mod = when {
        isRow && stretchCross -> Modifier.width(44.dp).height(130.dp)
        !isRow && stretchCross -> Modifier.fillMaxWidth().height(32.dp)
        isRow -> Modifier.size(44.dp, 40.dp + sizeBoost)
        else -> Modifier.width(96.dp).height(32.dp)
    }
    Surface(
        modifier = mod,
        shape = ZeltonTheme.shapes.small,
        color = colors.honeyBrand,
        border = BorderStroke(1.dp, colors.onHoneyBrand.copy(alpha = 0.3f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = ZeltonMonoStyle.copy(color = colors.onHoneyBrand, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CssGridStudioPanel(
    state: ToolScreenState,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val cols = (state.options["columns"]?.toFloatOrNull()?.roundToInt() ?: 3).coerceIn(1, 12)
    val rows = (state.options["rows"]?.toFloatOrNull()?.roundToInt() ?: 2).coerceIn(1, 8)
    val gap = (state.options["gap"]?.toFloatOrNull()?.roundToInt() ?: 16).coerceIn(0, 48)
    val responsive = state.options["responsive"]?.toBooleanStrictOrNull() ?: false

    val colRule = if (responsive) "repeat(auto-fit, minmax(220px, 1fr))" else "repeat($cols, minmax(0, 1fr))"
    val cssCode = """
        .grid-container {
          display: grid;
          grid-template-columns: $colRule;
          grid-template-rows: repeat($rows, auto);
          gap: ${gap}px;
        }
    """.trimIndent()

    val displayCols = if (responsive) cols.coerceIn(1, 4) else cols
    val gapDp = (gap / 2).coerceIn(2, 20).dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        // Live CSS Grid Preview Box
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Grid Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    text = if (responsive) "auto-fit" else "$cols × $rows",
                    style = ZeltonMonoStyle.copy(color = colors.primaryAccent)
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Surface(
                shape = ZeltonTheme.shapes.input,
                color = colors.backgroundSecondary,
                border = BorderStroke(ZeltonSpacing.borderWidth, colors.primaryAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ZeltonSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(gapDp)
                ) {
                    var cellNumber = 1
                    repeat(rows.coerceAtMost(6)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gapDp)
                        ) {
                            repeat(displayCols) {
                                val num = cellNumber++
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp),
                                    shape = ZeltonTheme.shapes.small,
                                    color = colors.honeyBrand.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, colors.onHoneyBrand.copy(alpha = 0.28f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (displayCols <= 6) "$num" else "·",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onHoneyBrand
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Presets", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ZeltonCategoryChip("2×2 Cards", selected = cols == 2 && rows == 2 && !responsive, onClick = {
                    onOptionChanged("columns", "2"); onOptionChanged("rows", "2")
                    onOptionChanged("gap", "16"); onOptionChanged("responsive", "false")
                })
                ZeltonCategoryChip("3-Col Grid", selected = cols == 3 && rows == 2 && !responsive, onClick = {
                    onOptionChanged("columns", "3"); onOptionChanged("rows", "2")
                    onOptionChanged("gap", "16"); onOptionChanged("responsive", "false")
                })
                ZeltonCategoryChip("Responsive", selected = responsive, onClick = {
                    onOptionChanged("responsive", "true"); onOptionChanged("gap", "16")
                })
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider("Columns", cols.toFloat(), { onOptionChanged("columns", it.roundToInt().toString()) }, 1f..12f, step = 1f)
            ZeltonSlider("Rows", rows.toFloat(), { onOptionChanged("rows", it.roundToInt().toString()) }, 1f..8f, step = 1f)
            ZeltonSlider("Gap", gap.toFloat(), { onOptionChanged("gap", it.roundToInt().toString()) }, 0f..48f, step = 4f, unit = "px")
            StudioSwitchRow("Responsive auto-fit minmax", responsive) { onOptionChanged("responsive", it.toString()) }
        }

        StudioCodeOutputCard(
            title = "Generated Grid CSS",
            code = cssCode,
            extension = "css",
            mimeType = "text/css",
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )
    }
}

// ============================================================================
// 7. SVG Optimizer & SVG to PNG (dev_svg_optimizer, dev_svg_to_png)
// ============================================================================

private val SAMPLE_SVGS = listOf(
    "Badge" to "<svg viewBox=\"0 0 120 120\" xmlns=\"http://www.w3.org/2000/svg\">\n  <!-- Zelton Badge -->\n  <rect x=\"10\" y=\"10\" width=\"100\" height=\"100\" rx=\"24\" fill=\"#F59E0B\" />\n  <circle cx=\"60\" cy=\"60\" r=\"28\" fill=\"#24170F\" />\n</svg>",
    "Star" to "<svg viewBox=\"0 0 120 120\" xmlns=\"http://www.w3.org/2000/svg\">\n  <!-- Star Icon -->\n  <polygon points=\"60,10 74,44 110,44 81,66 92,102 60,80 28,102 39,66 10,44 46,44\" fill=\"#FFC83D\" stroke=\"#24170F\" stroke-width=\"4\" />\n</svg>",
    "Arrow" to "<svg viewBox=\"0 0 120 120\" xmlns=\"http://www.w3.org/2000/svg\">\n  <!-- Arrow -->\n  <path d=\"M20 60 H88 M64 36 L90 60 L64 84\" fill=\"none\" stroke=\"#F59E0B\" stroke-width=\"10\" />\n</svg>"
)

private fun optimizeSvgInline(raw: String, stripScripts: Boolean): String {
    var s = raw
    if (stripScripts) {
        s = s.replace(Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("<foreignObject\\b[^>]*>[\\s\\S]*?</foreignObject>", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("\\son[a-z]+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)", RegexOption.IGNORE_CASE), "")
        s = s.replace(Regex("javascript\\s*:", RegexOption.IGNORE_CASE), "")
    }
    s = s.replace(Regex("<!--([\\s\\S]*?)-->"), "")
    s = s.replace(Regex("\\s+"), " ")
    s = s.replace(Regex(">\\s+<"), "><")
    return s.trim()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SvgPresetHeader(
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SVG Markup", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Row {
                ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
                if (textFieldValue.text.isNotEmpty()) {
                    IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                    }
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            SAMPLE_SVGS.forEach { (label, svg) ->
                ZeltonCategoryChip(
                    label = label,
                    selected = textFieldValue.text.trim() == svg.trim(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTextFieldValueChange(TextFieldValue(svg))
                    }
                )
            }
        }
    }
}

@Composable
private fun SvgOptimizerStudioPanel(
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val stripScripts = state.options["stripScripts"]?.toBooleanStrictOrNull() ?: true
    val raw = textFieldValue.text
    val hasSvg = raw.contains("<svg", ignoreCase = true)
    val optimized = remember(raw, stripScripts) {
        if (raw.isBlank() || !hasSvg) "" else optimizeSvgInline(raw, stripScripts)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            SvgPresetHeader(textFieldValue, onTextFieldValueChange, onPasteClick)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("Paste <svg> markup or pick a sample preset above…", style = ZeltonMonoStyle, color = colors.textMuted) },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            StudioSwitchRow("Strip <script> & on* handlers", stripScripts) {
                onOptionChanged("stripScripts", it.toString())
            }
        }

        if (raw.isNotBlank() && !hasSvg) {
            ZeltonErrorBanner("Input must contain an <svg> element")
        } else if (optimized.isNotEmpty()) {
            val beforeBytes = raw.toByteArray().size
            val afterBytes = optimized.toByteArray().size
            val savedPct = if (beforeBytes > 0) ((beforeBytes - afterBytes) * 100.0 / beforeBytes).roundToInt() else 0
            StatSummaryStrip(
                stats = listOf(
                    StatItem("Before", "$beforeBytes B"),
                    StatItem("After", "$afterBytes B"),
                    StatItem("Saved", "$savedPct%")
                )
            )
            StudioCodeOutputCard(
                title = "Optimized SVG",
                code = optimized,
                extension = "svg",
                mimeType = "image/svg+xml",
                onCopyOutput = onCopyOutput,
                onExportOutput = onExportOutput,
                onShareOutput = onShareOutput
            )
        }
    }
}

@Composable
private fun SvgToPngStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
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

    val sizePx = (state.options["sizePx"]?.toFloatOrNull()?.roundToInt() ?: 512).coerceIn(128, 1024)
    val bg = state.options["background"] ?: "Transparent"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            SvgPresetHeader(textFieldValue, onTextFieldValueChange, onPasteClick)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("Paste <svg> markup or pick a sample preset above…", style = ZeltonMonoStyle, color = colors.textMuted) },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = "Output Size",
                value = sizePx.toFloat(),
                onValueChange = { onOptionChanged("sizePx", it.roundToInt().toString()) },
                valueRange = 128f..1024f,
                step = 64f,
                unit = "px"
            )
            Spacer(Modifier.height(ZeltonSpacing.xs))
            StudioChipGroup(
                label = "Background",
                choices = listOf("Transparent", "White", "Dark"),
                selected = bg,
                onSelect = { onOptionChanged("background", it) }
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
                leadingIcon = Icons.Rounded.Image,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.isRunning) {
            ZeltonLoadingIndicator(message = "Rasterizing SVG…", progress = state.progress)
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(res.message, res.line, res.column)
            is ToolExecutionResult.FileOutput -> {
                if (res.stats.isNotEmpty()) StatSummaryStrip(res.stats)
                res.files.firstOrNull()?.let { file ->
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Text(res.message.ifBlank { "PNG Ready" }, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(ZeltonSpacing.sm))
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
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        FileOutputActionRow(
                            file = file,
                            onSave = { onSaveFile(file) },
                            onShare = { onShareFile(file) },
                            onView = { onViewFile(file) }
                        )
                    }
                }
            }
            else -> Unit
        }
    }
}

// ============================================================================
// 8. Cron Expression Generator Studio (dev_cron_gen)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CronGeneratorStudioPanel(
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val presets = listOf(
        "Every 5 min" to "*/5 * * * *",
        "Hourly" to "0 * * * *",
        "Daily 9 AM" to "0 9 * * *",
        "Weekdays" to "30 8 * * 1-5",
        "Monthly" to "0 0 1 * *"
    )

    val expr = textFieldValue.text.trim().ifBlank { "*/15 * * * *" }
    val evalResult = remember(expr) { evaluateCronLive(expr) }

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
                Text("Cron Expression", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                presets.forEach { (label, cron) ->
                    ZeltonCategoryChip(
                        label = label,
                        selected = expr == cron,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTextFieldValueChange(TextFieldValue(cron))
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = ZeltonMonoStyle.copy(
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    color = colors.primaryAccent
                ),
                placeholder = { Text("*/15 * * * *", style = ZeltonMonoStyle, color = colors.textMuted) },
                trailingIcon = {
                    IconButton(onClick = { onCopyOutput(expr) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy cron", tint = colors.primaryAccent)
                    }
                },
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Text(
                text = "Format: minute  hour  day-of-month  month  day-of-week",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }

        evalResult.fold(
            onFailure = { err ->
                ZeltonErrorBanner(err.message ?: "Invalid cron expression")
            },
            onSuccess = { (description, fields, runs) ->
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Text("Human Description", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Text(description, style = MaterialTheme.typography.titleMedium, color = colors.primaryAccent)
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    val labels = listOf("min", "hour", "dom", "month", "dow")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                    ) {
                        fields.forEachIndexed { idx, token ->
                            Surface(
                                shape = ZeltonTheme.shapes.small,
                                color = colors.backgroundSecondary,
                                border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                            ) {
                                Text(
                                    text = "${labels[idx]}: $token",
                                    style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                                    modifier = Modifier.padding(horizontal = ZeltonSpacing.sm, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                val report = buildString {
                    appendLine("Cron: $expr")
                    appendLine("Description: $description")
                    appendLine()
                    appendLine("Next 6 Scheduled Runs:")
                    if (runs.isEmpty()) appendLine("• No run found within next 60 days")
                    else runs.forEach { appendLine("• $it") }
                }.trimEnd()
                val textOut = ToolExecutionResult.TextOutput(report, extension = "txt")

                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Next 6 Scheduled Runs", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Row {
                            IconButton(onClick = { onCopyOutput(report) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                            }
                            IconButton(onClick = { onExportOutput(textOut) }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onShareOutput(textOut) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    if (runs.isEmpty()) {
                        Text("No run found within next 60 days", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                            runs.forEachIndexed { idx, run ->
                                StudioKeyValueCard("Run #${idx + 1}", run, onCopy = onCopyOutput)
                            }
                        }
                    }
                }
            }
        )
    }
}

private fun evaluateCronLive(expr: String): Result<Triple<String, List<String>, List<String>>> = runCatching {
    val fields = expr.split(Regex("\\s+")).filter { it.isNotEmpty() }
    require(fields.size == 5) { "Expected 5-field UNIX cron: 'min hour dom month dow'" }
    val mins = parseCronFieldStudio(fields[0], 0, 59)
    val hours = parseCronFieldStudio(fields[1], 0, 23)
    val doms = parseCronFieldStudio(fields[2], 1, 31)
    val months = parseCronFieldStudio(fields[3], 1, 12)
    val dows = parseCronFieldStudio(fields[4], 0, 7).map { if (it == 7) 0 else it }.toSet()

    val nextRuns = mutableListOf<String>()
    var cursor = ZonedDateTime.now(ZoneId.systemDefault()).withSecond(0).withNano(0).plusMinutes(1)
    var checked = 0
    val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm (EEE)", Locale.US)
    while (nextRuns.size < 6 && checked < 60 * 24 * 60) {
        checked++
        val dowCron = cursor.dayOfWeek.value % 7
        if (cursor.minute in mins && cursor.hour in hours && cursor.dayOfMonth in doms && cursor.monthValue in months && dowCron in dows) {
            nextRuns.add(cursor.format(fmt))
        }
        cursor = cursor.plusMinutes(1)
    }
    Triple(describeCron(fields), fields, nextRuns)
}

private fun parseCronFieldStudio(token: String, min: Int, max: Int): Set<Int> {
    val out = LinkedHashSet<Int>()
    for (part in token.split(',')) {
        val stepSplit = part.split('/')
        require(stepSplit.size <= 2) { "Invalid cron token '$token'" }
        val step = if (stepSplit.size == 2) stepSplit[1].toInt().also { require(it > 0) } else 1
        val rangePart = stepSplit[0]
        val (start, end) = when {
            rangePart == "*" -> min to max
            rangePart.contains('-') -> {
                val ab = rangePart.split('-')
                require(ab.size == 2)
                ab[0].toInt() to ab[1].toInt()
            }
            else -> {
                val v = rangePart.toInt()
                v to if (stepSplit.size == 2) max else v
            }
        }
        require(start in min..max && end in min..max && start <= end) { "Value out of bounds [$min..$max] in '$token'" }
        var cur = start
        while (cur <= end) {
            out.add(cur)
            cur += step
        }
    }
    return out
}

private fun describeCron(fields: List<String>): String {
    val joined = fields.joinToString(" ")
    return when (joined) {
        "* * * * *" -> "Every minute"
        "*/5 * * * *" -> "Every 5 minutes"
        "*/15 * * * *" -> "Every 15 minutes"
        "0 * * * *" -> "Every hour on the hour (:00)"
        "0 9 * * *" -> "Every day at 09:00"
        "30 8 * * 1-5" -> "Weekdays (Mon–Fri) at 08:30"
        "0 0 1 * *" -> "Monthly on the 1st at 00:00"
        else -> {
            val (m, h, dom, mon, dow) = fields
            val timeStr = if (m.startsWith("*/")) "every ${m.removePrefix("*/")} min"
            else if (m.all { it.isDigit() } && h.all { it.isDigit() }) "at ${h.padStart(2, '0')}:${m.padStart(2, '0')}"
            else if (m.all { it.isDigit() } && h == "*") "at :${m.padStart(2, '0')} every hour"
            else "min=$m, hour=$h"
            val dayStr = when {
                dom == "*" && mon == "*" && dow == "*" -> "every day"
                dow == "1-5" && dom == "*" && mon == "*" -> "on weekdays"
                else -> "dom=$dom, month=$mon, dow=$dow"
            }
            "Runs $timeStr, $dayStr"
        }
    }
}

// ============================================================================
// 9. Network Tools (IP Info, IPv4 Subnet, Port Reference)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IpInfoStudioPanel(
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val raw = textFieldValue.text.trim().substringBefore('/')
    val parsed = remember(raw) { inspectIpLiteral(raw) }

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
                Text("IPv4 / IPv6 Literal", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf(
                    "Private LAN" to "192.168.1.42",
                    "Loopback" to "127.0.0.1",
                    "Public DNS" to "8.8.8.8",
                    "IPv6 Loop" to "::1",
                    "IPv6 Doc" to "2001:db8::1"
                ).forEach { (label, ip) ->
                    ZeltonCategoryChip(
                        label = label,
                        selected = raw == ip,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTextFieldValueChange(TextFieldValue(ip))
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("e.g. 192.168.1.42 or 2001:db8::1", style = ZeltonMonoStyle, color = colors.textMuted) },
                trailingIcon = if (textFieldValue.text.isNotEmpty()) {
                    {
                        IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                        }
                    }
                } else null,
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
        }

        if (raw.isEmpty()) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Text("Enter an IPv4 or IPv6 literal or tap a preset chip above to inspect scope, binary, and PTR offline.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
        } else {
            parsed.fold(
                onFailure = { ZeltonErrorBanner(it.message ?: "Invalid IP literal") },
                onSuccess = { rows ->
                    val report = rows.joinToString("\n") { "${it.first}: ${it.second}" }
                    val textOut = ToolExecutionResult.TextOutput(report, extension = "txt")
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("IP Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Row {
                                IconButton(onClick = { onCopyOutput(report) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                                }
                                IconButton(onClick = { onExportOutput(textOut) }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                                }
                                IconButton(onClick = { onShareOutput(textOut) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(ZeltonSpacing.xs))
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                            rows.forEachIndexed { idx, (k, v) ->
                                StudioKeyValueCard(k, v, onCopy = onCopyOutput, accentValue = idx == 0)
                            }
                        }
                    }
                }
            )
        }
    }
}

private fun inspectIpLiteral(raw: String): Result<List<Pair<String, String>>> = runCatching {
    require(raw.isNotEmpty()) { "Enter an IPv4 or IPv6 address" }
    val ipv4 = Regex("^(\\d{1,3}\\.){3}\\d{1,3}$")
    val isLit = if (ipv4.matches(raw)) {
        raw.split('.').all { it.toIntOrNull()?.let { n -> n in 0..255 } == true }
    } else {
        raw.contains(':') && raw.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }
    }
    require(isLit) { "Enter a numeric IPv4 or IPv6 literal (offline inspection does not perform DNS)" }

    val addr = InetAddress.getByName(raw)
    val bytes = addr.address
    val version = if (addr is Inet4Address) "IPv4 (32-bit)" else "IPv6 (128-bit)"
    val scope = buildList {
        if (addr.isLoopbackAddress) add("Loopback")
        if (addr.isSiteLocalAddress) add("Private (RFC1918 / Site-Local)")
        if (addr.isLinkLocalAddress) add("Link-Local")
        if (addr.isMulticastAddress) add("Multicast")
        if (addr.isAnyLocalAddress) add("Unspecified (Any Local)")
        if (isEmpty()) add("Global / Public Unicast")
    }.joinToString(", ")

    val rows = mutableListOf(
        "Address" to (addr.hostAddress ?: raw),
        "Version" to version,
        "Classification" to scope
    )
    if (addr is Inet4Address) {
        val u32 = ((bytes[0].toLong() and 0xFF) shl 24) or
            ((bytes[1].toLong() and 0xFF) shl 16) or
            ((bytes[2].toLong() and 0xFF) shl 8) or
            (bytes[3].toLong() and 0xFF)
        val binary = bytes.joinToString(".") { String.format("%8s", (it.toInt() and 0xFF).toString(2)).replace(' ', '0') }
        val ptr = bytes.reversed().joinToString(".") { (it.toInt() and 0xFF).toString() } + ".in-addr.arpa"
        rows.add("Integer" to u32.toString())
        rows.add("Hex" to "0x${u32.toString(16).uppercase(Locale.ROOT)}")
        rows.add("Binary" to binary)
        rows.add("Reverse PTR" to ptr)
    } else if (addr is Inet6Address) {
        val fullHex = addr.address.toList().chunked(2).joinToString(":") { (a, b) ->
            String.format(Locale.US, "%02x%02x", a.toInt() and 0xFF, b.toInt() and 0xFF)
        }
        rows.add("Expanded IPv6" to fullHex)
    }
    rows
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ipv4SubnetStudioPanel(
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onPasteClick: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onExportOutput: (ToolExecutionResult.TextOutput) -> Unit,
    onShareOutput: (ToolExecutionResult.TextOutput) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val raw = textFieldValue.text.trim()
    val effective = raw.ifBlank { "10.0.14.55/22" }
    val calc = remember(effective) { calculateIpv4Subnet(effective) }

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
                Text("IPv4 CIDR Block", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                ZeltonTextButton(text = "Paste", onClick = onPasteClick, leadingIcon = Icons.Rounded.ContentPaste)
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf(
                    "/24 LAN" to "192.168.1.42/24",
                    "/22 Corp" to "10.0.14.55/22",
                    "/16 VPC" to "172.16.0.1/16",
                    "/30 P2P" to "10.10.10.1/30",
                    "/32 Host" to "203.0.113.5/32"
                ).forEach { (label, cidr) ->
                    ZeltonCategoryChip(
                        label = label,
                        selected = effective == cidr,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTextFieldValueChange(TextFieldValue(cidr))
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                placeholder = { Text("10.0.14.55/22", style = ZeltonMonoStyle, color = colors.textMuted) },
                trailingIcon = if (textFieldValue.text.isNotEmpty()) {
                    {
                        IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                        }
                    }
                } else null,
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
        }

        calc.fold(
            onFailure = { ZeltonErrorBanner(it.message ?: "Invalid CIDR") },
            onSuccess = { info ->
                StatSummaryStrip(
                    stats = listOf(
                        StatItem("CIDR", info.cidr),
                        StatItem("Usable Hosts", info.usableHosts.toString()),
                        StatItem("Total IPs", info.totalAddrs.toString())
                    )
                )
                val report = buildString {
                    appendLine("CIDR: ${info.cidr}")
                    appendLine("Network Address: ${info.network}")
                    appendLine("Broadcast Address: ${info.broadcast}")
                    appendLine("First Usable Host: ${info.firstHost}")
                    appendLine("Last Usable Host: ${info.lastHost}")
                    appendLine("Subnet Mask: ${info.netmask}")
                    appendLine("Wildcard Mask: ${info.wildcard}")
                    append("Usable Hosts: ${info.usableHosts} (Total IPs: ${info.totalAddrs})")
                }
                val textOut = ToolExecutionResult.TextOutput(report, extension = "txt")
                ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CIDR Breakdown", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Row {
                            IconButton(onClick = { onCopyOutput(report) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = colors.primaryAccent)
                            }
                            IconButton(onClick = { onExportOutput(textOut) }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { onShareOutput(textOut) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                        StudioKeyValueCard("Network", info.network, onCopy = onCopyOutput, accentValue = true)
                        StudioKeyValueCard("Broadcast", info.broadcast, onCopy = onCopyOutput)
                        StudioKeyValueCard("First Host", info.firstHost, onCopy = onCopyOutput)
                        StudioKeyValueCard("Last Host", info.lastHost, onCopy = onCopyOutput)
                        StudioKeyValueCard("Usable Hosts", "${info.usableHosts} (of ${info.totalAddrs} total)", onCopy = { onCopyOutput(info.usableHosts.toString()) })
                        StudioKeyValueCard("Netmask", info.netmask, onCopy = onCopyOutput)
                        StudioKeyValueCard("Wildcard Mask", info.wildcard, onCopy = onCopyOutput)
                    }
                }
            }
        )
    }
}

private data class SubnetBreakdown(
    val cidr: String,
    val network: String,
    val broadcast: String,
    val firstHost: String,
    val lastHost: String,
    val netmask: String,
    val wildcard: String,
    val usableHosts: Long,
    val totalAddrs: Long
)

private fun calculateIpv4Subnet(raw: String): Result<SubnetBreakdown> = runCatching {
    val parts = raw.split('/')
    require(parts.size == 2) { "Enter CIDR notation e.g. 192.168.1.42/24" }
    val octets = parts[0].split('.').mapNotNull { it.toIntOrNull()?.takeIf { n -> n in 0..255 } }
    val prefix = parts[1].toIntOrNull()?.takeIf { it in 0..32 }
    require(octets.size == 4 && prefix != null) { "Invalid IPv4 CIDR '$raw'" }

    val ip = ((octets[0].toLong() shl 24) or (octets[1].toLong() shl 16) or (octets[2].toLong() shl 8) or octets[3].toLong()) and 0xFFFFFFFFL
    val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
    val wildcard = mask xor 0xFFFFFFFFL
    val network = ip and mask
    val broadcast = network or wildcard
    val totalAddrs = 1L shl (32 - prefix)
    val usableHosts = when (prefix) {
        32 -> 1L
        31 -> 2L
        else -> (totalAddrs - 2L).coerceAtLeast(0L)
    }
    val firstHost = if (prefix >= 31) network else network + 1L
    val lastHost = if (prefix >= 31) broadcast else broadcast - 1L

    fun fmtIp(v: Long): String = "${(v ushr 24) and 0xFF}.${(v ushr 16) and 0xFF}.${(v ushr 8) and 0xFF}.${v and 0xFF}"

    SubnetBreakdown(
        cidr = "${fmtIp(ip)}/$prefix",
        network = fmtIp(network),
        broadcast = fmtIp(broadcast),
        firstHost = fmtIp(firstHost),
        lastHost = fmtIp(lastHost),
        netmask = fmtIp(mask),
        wildcard = fmtIp(wildcard),
        usableHosts = usableHosts,
        totalAddrs = totalAddrs
    )
}

private data class PortEntry(
    val port: Int,
    val protocol: String,
    val service: String,
    val category: String
)

private val STUDIO_PORTS = listOf(
    PortEntry(20, "TCP", "FTP Data", "Remote"),
    PortEntry(21, "TCP", "FTP Control", "Remote"),
    PortEntry(22, "TCP", "SSH / SFTP / SCP", "Remote"),
    PortEntry(23, "TCP", "Telnet (insecure)", "Remote"),
    PortEntry(25, "TCP", "SMTP Mail Transfer", "Mail"),
    PortEntry(53, "TCP/UDP", "DNS Domain Name System", "Web"),
    PortEntry(67, "UDP", "DHCP Server", "Remote"),
    PortEntry(80, "TCP", "HTTP Web", "Web"),
    PortEntry(110, "TCP", "POP3 Mail", "Mail"),
    PortEntry(123, "UDP", "NTP Network Time", "Remote"),
    PortEntry(143, "TCP", "IMAP Mail", "Mail"),
    PortEntry(389, "TCP/UDP", "LDAP Directory", "Remote"),
    PortEntry(443, "TCP/UDP", "HTTPS / HTTP3 QUIC", "Web"),
    PortEntry(445, "TCP", "SMB File Sharing", "Remote"),
    PortEntry(465, "TCP", "SMTPS", "Mail"),
    PortEntry(587, "TCP", "SMTP Submission", "Mail"),
    PortEntry(636, "TCP", "LDAPS", "Remote"),
    PortEntry(993, "TCP", "IMAPS", "Mail"),
    PortEntry(1433, "TCP", "Microsoft SQL Server", "DB"),
    PortEntry(1521, "TCP", "Oracle DB", "DB"),
    PortEntry(2049, "TCP/UDP", "NFS", "Remote"),
    PortEntry(3000, "TCP", "Dev Server (Node/Grafana)", "Web"),
    PortEntry(3306, "TCP", "MySQL / MariaDB", "DB"),
    PortEntry(3389, "TCP/UDP", "RDP Remote Desktop", "Remote"),
    PortEntry(5000, "TCP", "Flask / Registry", "Web"),
    PortEntry(5432, "TCP", "PostgreSQL", "DB"),
    PortEntry(5672, "TCP", "RabbitMQ AMQP", "DB"),
    PortEntry(6379, "TCP", "Redis", "DB"),
    PortEntry(8000, "TCP", "HTTP Dev / Django", "Web"),
    PortEntry(8080, "TCP", "HTTP Alt / Proxy", "Web"),
    PortEntry(8443, "TCP", "HTTPS Alt", "Web"),
    PortEntry(9000, "TCP", "SonarQube / MinIO", "Web"),
    PortEntry(9092, "TCP", "Apache Kafka", "DB"),
    PortEntry(27017, "TCP", "MongoDB", "DB")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortReferenceStudioPanel(
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onCopyOutput: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    var selectedGroup by rememberSaveable { mutableStateOf("All") }

    val query = textFieldValue.text.trim().lowercase(Locale.ROOT)
    val filtered = remember(selectedGroup, query) {
        STUDIO_PORTS.filter { entry ->
            val groupMatch = selectedGroup == "All" || entry.category == selectedGroup
            val textMatch = query.isEmpty() ||
                entry.port.toString().contains(query) ||
                entry.protocol.lowercase(Locale.ROOT).contains(query) ||
                entry.service.lowercase(Locale.ROOT).contains(query)
            groupMatch && textMatch
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
    ) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("All", "Web", "DB", "Mail", "Remote").forEach { group ->
                    ZeltonCategoryChip(
                        label = group,
                        selected = selectedGroup == group,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedGroup = group
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = onTextFieldValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary) },
                trailingIcon = if (textFieldValue.text.isNotEmpty()) {
                    {
                        IconButton(onClick = { onTextFieldValueChange(TextFieldValue("")) }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                        }
                    }
                } else null,
                placeholder = { Text("Search port (e.g. 5432), TCP, PostgreSQL…", style = ZeltonMonoStyle, color = colors.textMuted) },
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                shape = ZeltonTheme.shapes.input,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryAccent,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primaryAccent
                )
            )
        }

        if (filtered.isEmpty()) {
            ZeltonErrorBanner("No ports matched \"$query\" in $selectedGroup")
        } else {
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Text("Ports (${filtered.size}) · Tap to copy", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                    filtered.forEach { entry ->
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCopyOutput("${entry.port} (${entry.protocol}) - ${entry.service}")
                            },
                            shape = ZeltonTheme.shapes.small,
                            color = colors.backgroundSecondary,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                            ) {
                                Surface(
                                    shape = ZeltonTheme.shapes.small,
                                    color = colors.honeyBrand
                                ) {
                                    Text(
                                        text = entry.port.toString(),
                                        style = ZeltonMonoStyle.copy(color = colors.onHoneyBrand, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = ZeltonSpacing.sm, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    shape = ZeltonTheme.shapes.small,
                                    color = colors.surfaceElevated
                                ) {
                                    Text(
                                        text = entry.protocol,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primaryAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = entry.service,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 10. HTTP Request Builder Studio (dev_http_builder)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HttpBuilderStudioPanel(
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

    val method = state.options["method"] ?: "GET"
    val url = state.options["url"] ?: "https://httpbin.org/get"
    val headers = state.options["headers"] ?: "Accept: application/json"
    val sendLive = state.options["sendLive"]?.toBooleanStrictOrNull() ?: false
    var activeTab by rememberSaveable(def.id) { mutableStateOf("Headers") }

    val headerPairs = remember(headers) {
        headers.lines().mapNotNull { line ->
            val idx = line.indexOf(':')
            if (idx > 0) line.substring(0, idx).trim() to line.substring(idx + 1).trim() else null
        }
    }

    val curlCommand = remember(method, url, headerPairs, textFieldValue.text) {
        buildString {
            append("curl -X $method \"${url.trim()}\"")
            headerPairs.forEach { (k, v) -> append(" \\\n  -H \"$k: $v\"") }
            if (method != "GET" && textFieldValue.text.isNotBlank()) {
                append(" \\\n  -d '${textFieldValue.text.replace("'", "'\\''")}'")
            }
        }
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
                Icon(Icons.Rounded.Http, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(20.dp))
                Text("HTTP Request", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))

            // Method Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                listOf("GET", "POST", "PUT", "PATCH", "DELETE").forEach { m ->
                    ZeltonCategoryChip(
                        label = m,
                        selected = method == m,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("method", m)
                        }
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))

            OutlinedTextField(
                value = url,
                onValueChange = { onOptionChanged("url", it) },
                label = { Text("Request URL") },
                placeholder = { Text("https://httpbin.org/get") },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZeltonCategoryChip(
                    label = "Headers (${headerPairs.size})",
                    selected = activeTab == "Headers",
                    onClick = { activeTab = "Headers" }
                )
                ZeltonCategoryChip(
                    label = "Body",
                    selected = activeTab == "Body",
                    onClick = { activeTab = "Body" }
                )
                Spacer(Modifier.weight(1f))
                if (activeTab == "Body") {
                    ZeltonTextButton("Paste", onClick = onPasteClick)
                    ZeltonTextButton("Sample", onClick = onLoadSampleClick)
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))

            if (activeTab == "Headers") {
                OutlinedTextField(
                    value = headers,
                    onValueChange = { onOptionChanged("headers", it) },
                    label = { Text("Headers (Key: Value per line)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                    shape = ZeltonTheme.shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primaryAccent,
                        unfocusedBorderColor = colors.border,
                        cursorColor = colors.primaryAccent
                    )
                )
            } else {
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = onTextFieldValueChange,
                    label = { Text("Request Body (JSON / Text)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                    placeholder = { Text("{\"hello\":\"zelton\"}", style = ZeltonMonoStyle, color = colors.textMuted) },
                    shape = ZeltonTheme.shapes.input,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primaryAccent,
                        unfocusedBorderColor = colors.border,
                        cursorColor = colors.primaryAccent
                    )
                )
            }

            Spacer(Modifier.height(ZeltonSpacing.sm))
            StudioSwitchRow("Send live request (uses network)", sendLive) {
                onOptionChanged("sendLive", it.toString())
            }

            if (sendLive && state.offlineOnlyMode) {
                Spacer(Modifier.height(ZeltonSpacing.xs))
                OfflineModeBanner()
            }

            if (sendLive) {
                Spacer(Modifier.height(ZeltonSpacing.md))
                ZeltonPrimaryButton(
                    text = "Send $method Request",
                    onClick = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRunNow()
                    },
                    enabled = !state.isRunning && !state.offlineOnlyMode,
                    isLoading = state.isRunning,
                    leadingIcon = Icons.Rounded.Send,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Live cURL Preview Card
        StudioCodeOutputCard(
            title = "Live cURL Preview",
            code = curlCommand,
            extension = "sh",
            mimeType = "text/plain",
            onCopyOutput = onCopyOutput,
            onExportOutput = onExportOutput,
            onShareOutput = onShareOutput
        )

        if (state.isRunning) {
            ZeltonLoadingIndicator(message = state.progressMessage.ifBlank { "Sending request…" }, progress = state.progress)
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> ZeltonErrorBanner(res.message, res.line, res.column)
            is ToolExecutionResult.TextOutput -> {
                if (res.text.startsWith("HTTP ")) {
                    val statusLine = res.text.lineSequence().firstOrNull().orEmpty()
                    val statusCode = statusLine.removePrefix("HTTP ").substringBefore(' ').toIntOrNull() ?: 0
                    val respBodyMarker = "=== RESPONSE BODY ==="
                    val respBody = if (res.text.contains(respBodyMarker)) {
                        res.text.substringAfter(respBodyMarker).trimStart('\n', '\r')
                    } else res.text

                    val pillColor = when (statusCode) {
                        in 200..299 -> colors.successContainer to colors.success
                        in 400..599 -> colors.errorContainer to colors.error
                        else -> colors.warningContainer to colors.warning
                    }

                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                            ) {
                                Text("Live Response", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                StudioStatusPill(
                                    text = statusLine,
                                    containerColor = pillColor.first,
                                    contentColor = pillColor.second
                                )
                            }
                            Row {
                                IconButton(onClick = { onCopyOutput(respBody) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy response", tint = colors.primaryAccent)
                                }
                                IconButton(onClick = { onExportOutput(res) }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.textSecondary)
                                }
                                IconButton(onClick = { onShareOutput(res) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.textSecondary)
                                }
                            }
                        }
                        if (res.stats.isNotEmpty()) {
                            Spacer(Modifier.height(ZeltonSpacing.xs))
                            StatSummaryStrip(res.stats)
                        }
                        Spacer(Modifier.height(ZeltonSpacing.sm))
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = colors.backgroundSecondary,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(ZeltonSpacing.md)
                            ) {
                                Text(
                                    text = respBody.ifBlank { "(Empty response body)" },
                                    style = ZeltonMonoStyle.copy(color = colors.textPrimary)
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
