package com.zelton.feature.tool

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.zelton.core.math.MathExpressionEvaluator
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSecondaryButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.concurrent.Executors

@Composable
fun StopwatchTimerPanel() {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var swRunning by rememberSaveable { mutableStateOf(false) }
    var swAccumulatedMs by rememberSaveable { mutableLongStateOf(0L) }
    var swStartEpochMs by rememberSaveable { mutableLongStateOf(0L) }
    var swDisplayMs by rememberSaveable { mutableLongStateOf(0L) }
    var swLapsRaw by rememberSaveable { mutableStateOf("") }

    var minutesText by rememberSaveable { mutableStateOf("5") }
    var secondsText by rememberSaveable { mutableStateOf("0") }
    var tmRunning by rememberSaveable { mutableStateOf(false) }
    var tmRemainingMs by rememberSaveable { mutableLongStateOf(300_000L) }
    var tmEndEpochMs by rememberSaveable { mutableLongStateOf(0L) }

    LaunchedEffect(swRunning, swStartEpochMs) {
        if (swRunning) {
            while (swRunning) {
                swDisplayMs = swAccumulatedMs + (System.currentTimeMillis() - swStartEpochMs).coerceAtLeast(0L)
                delay(30)
            }
        } else {
            swDisplayMs = swAccumulatedMs
        }
    }

    LaunchedEffect(tmRunning, tmEndEpochMs) {
        if (tmRunning) {
            while (tmRunning) {
                val left = (tmEndEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
                tmRemainingMs = left
                if (left == 0L) {
                    tmRunning = false
                    break
                }
                delay(50)
            }
        }
    }

    val laps = remember(swLapsRaw) {
        if (swLapsRaw.isBlank()) emptyList()
        else swLapsRaw.split(',').mapNotNull { it.toLongOrNull() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.surfaceCard,
            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
        ) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = colors.surfaceCard,
                contentColor = colors.primaryAccent,
                indicator = { tabPositions ->
                    if (tab in tabPositions.indices) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[tab]),
                            color = colors.primaryAccent
                        )
                    }
                }
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tab = 0
                    },
                    text = {
                        Text(
                            text = "Stopwatch",
                            color = if (tab == 0) colors.primaryAccent else colors.textSecondary
                        )
                    }
                )
                Tab(
                    selected = tab == 1,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tab = 1
                    },
                    text = {
                        Text(
                            text = "Timer",
                            color = if (tab == 1) colors.primaryAccent else colors.textSecondary
                        )
                    }
                )
            }
        }

        if (tab == 0) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = formatMillis(swDisplayMs),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = if (swRunning) "Pause" else "Start",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (swRunning) {
                                swAccumulatedMs += (System.currentTimeMillis() - swStartEpochMs).coerceAtLeast(0L)
                                swDisplayMs = swAccumulatedMs
                                swRunning = false
                            } else {
                                swStartEpochMs = System.currentTimeMillis()
                                swRunning = true
                            }
                        },
                        leadingIcon = if (swRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonSecondaryButton(
                        text = "Lap",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val current = if (swRunning) {
                                swAccumulatedMs + (System.currentTimeMillis() - swStartEpochMs).coerceAtLeast(0L)
                            } else swAccumulatedMs
                            if (current > 0) {
                                swLapsRaw = if (swLapsRaw.isBlank()) current.toString() else "$current,$swLapsRaw"
                            }
                        },
                        enabled = swDisplayMs > 0L,
                        leadingIcon = Icons.Rounded.Flag
                    )
                    ZeltonOutlinedButton(
                        text = "Reset",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            swRunning = false
                            swAccumulatedMs = 0L
                            swStartEpochMs = 0L
                            swDisplayMs = 0L
                            swLapsRaw = ""
                        },
                        enabled = swRunning || swDisplayMs > 0L || laps.isNotEmpty(),
                        leadingIcon = Icons.Rounded.Refresh
                    )
                }
                if (laps.isNotEmpty()) {
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                        laps.take(10).forEachIndexed { idx, value ->
                            Surface(
                                shape = ZeltonTheme.shapes.small,
                                color = colors.backgroundSecondary
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Lap ${laps.size - idx}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textSecondary
                                    )
                                    Text(
                                        text = formatMillis(value),
                                        style = ZeltonMonoStyle,
                                        color = colors.primaryAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (tmRemainingMs == 0L) "Done! 00:00.0" else formatMillis(tmRemainingMs),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Monospace
                    ),
                    color = if (tmRemainingMs == 0L) colors.success else colors.textPrimary
                )
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = {
                            minutesText = it.filter(Char::isDigit).take(3)
                            if (!tmRunning) {
                                tmRemainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                                    (secondsText.toLongOrNull() ?: 0L)) * 1000L
                            }
                        },
                        label = { Text("Min") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = ZeltonTheme.shapes.input,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.border
                        )
                    )
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = {
                            secondsText = it.filter(Char::isDigit).take(2)
                            if (!tmRunning) {
                                tmRemainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                                    (secondsText.toLongOrNull() ?: 0L)) * 1000L
                            }
                        },
                        label = { Text("Sec") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = ZeltonTheme.shapes.input,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.border
                        )
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = if (tmRunning) "Pause" else "Start",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (tmRunning) {
                                tmRemainingMs = (tmEndEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
                                tmRunning = false
                            } else {
                                if (tmRemainingMs == 0L) {
                                    tmRemainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                                        (secondsText.toLongOrNull() ?: 0L)) * 1000L
                                }
                                if (tmRemainingMs > 0L) {
                                    tmEndEpochMs = System.currentTimeMillis() + tmRemainingMs
                                    tmRunning = true
                                }
                            }
                        },
                        leadingIcon = if (tmRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Reset",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tmRunning = false
                            tmRemainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                                (secondsText.toLongOrNull() ?: 0L)) * 1000L
                        },
                        leadingIcon = Icons.Rounded.Refresh
                    )
                }
            }
        }
    }
}

private fun formatMillis(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    val tenths = (ms % 1000) / 100
    return String.format(Locale.US, "%02d:%02d.%d", min, sec, tenths)
}

@Composable
fun CalculatorPanel(onShowMessage: (String) -> Unit = {}) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    var expression by rememberSaveable { mutableStateOf("") }
    val evaluated = remember(expression) {
        if (expression.isBlank()) "" else evaluateMathExpression(expression)
    }
    val rows = listOf(
        listOf("C", "(", ")", "/"),
        listOf("7", "8", "9", "*"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "^", "⌫"),
        listOf("sin(", "cos(", "sqrt(", "ln(")
    )
    val isErrorResult = evaluated == "Syntax error" || evaluated == "Math error"

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = expression,
            onValueChange = { expression = it },
            label = { Text("Expression") },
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
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Surface(
            shape = ZeltonTheme.shapes.input,
            color = colors.backgroundSecondary,
            border = BorderStroke(
                ZeltonSpacing.borderWidth,
                if (isErrorResult) colors.error.copy(alpha = 0.5f) else colors.border
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (evaluated.isNotEmpty()) "= $evaluated" else "= 0",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isErrorResult) colors.error else colors.primaryAccent,
                    modifier = Modifier.weight(1f)
                )
                if (evaluated.isNotEmpty() && !isErrorResult) {
                    IconButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        clipboard.setText(AnnotatedString(evaluated))
                        onShowMessage("Copied result to clipboard")
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy result",
                            tint = colors.primaryAccent
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    row.forEach { key ->
                        val isOperator = key in setOf("/", "*", "-", "+", "^")
                        val isDestructive = key == "C" || key == "⌫"
                        val container = when {
                            isOperator -> colors.primaryAccent
                            isDestructive -> colors.surfaceElevated
                            else -> colors.backgroundSecondary
                        }
                        val content = when {
                            isOperator -> colors.onPrimaryAccent
                            isDestructive -> colors.warning
                            else -> colors.textPrimary
                        }
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (key) {
                                    "C" -> expression = ""
                                    "⌫" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                    else -> expression += key
                                }
                            },
                            shape = ZeltonTheme.shapes.input,
                            contentPadding = PaddingValues(vertical = ZeltonSpacing.md),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = container,
                                contentColor = content
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = ZeltonSpacing.minTouchTarget)
                                .then(
                                    if (key == "⌫") Modifier.semantics { contentDescription = "Backspace" }
                                    else if (key == "C") Modifier.semantics { contentDescription = "Clear" }
                                    else Modifier
                                )
                        ) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

fun evaluateMathExpression(input: String): String =
    if (input.isBlank()) "" else MathExpressionEvaluator.evaluate(input)

@Composable
fun QrScannerPanel(onShowMessage: (String) -> Unit = {}) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var scannedValue by rememberSaveable { mutableStateOf<String?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPerm = granted }

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        if (!hasCameraPerm) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
            ) {
                Text(
                    text = "Camera permission is required to scan live QR & barcodes offline.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary
                )
                ZeltonPrimaryButton(
                    text = "Grant Camera Permission",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        permLauncher.launch(Manifest.permission.CAMERA)
                    },
                    leadingIcon = Icons.Rounded.QrCodeScanner,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            val executor = remember(lifecycleOwner) { Executors.newSingleThreadExecutor() }
            val cameraState = remember(lifecycleOwner) {
                object {
                    @Volatile var disposed = false
                    var provider: ProcessCameraProvider? = null
                }
            }
            var cameraError by remember(lifecycleOwner) { mutableStateOf<String?>(null) }

            DisposableEffect(lifecycleOwner) {
                cameraState.disposed = false
                onDispose {
                    cameraState.disposed = true
                    runCatching { cameraState.provider?.unbindAll() }
                    executor.shutdown()
                }
            }

            if (cameraError != null) {
                ZeltonErrorBanner(message = cameraError.orEmpty())
            } else {
                key(lifecycleOwner) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = runCatching {
                                ProcessCameraProvider.getInstance(ctx)
                            }.getOrElse { err ->
                                val msg = err.message ?: "Unable to initialize camera"
                                mainExecutor.execute {
                                    if (!cameraState.disposed) {
                                        cameraError = msg
                                        onShowMessage(msg)
                                    }
                                }
                                return@AndroidView previewView
                            }
                            cameraProviderFuture.addListener({
                                val provider = runCatching { cameraProviderFuture.get() }.getOrElse { err ->
                                    if (!cameraState.disposed) {
                                        val msg = err.message ?: "Unable to initialize camera"
                                        cameraError = msg
                                        onShowMessage(msg)
                                    }
                                    return@addListener
                                }
                                if (cameraState.disposed) {
                                    runCatching { provider.unbindAll() }
                                    return@addListener
                                }
                                cameraState.provider = provider
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setResolutionSelector(
                                        ResolutionSelector.Builder()
                                            .setResolutionStrategy(
                                                ResolutionStrategy(
                                                    Size(1280, 720),
                                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                                )
                                            )
                                            .build()
                                    )
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                val reader = MultiFormatReader()
                                analysis.setAnalyzer(executor) { imageProxy ->
                                    try {
                                        val yBytes = extractLuminanceBytes(imageProxy) ?: return@setAnalyzer
                                        val source = PlanarYUVLuminanceSource(
                                            yBytes,
                                            imageProxy.width,
                                            imageProxy.height,
                                            0,
                                            0,
                                            imageProxy.width,
                                            imageProxy.height,
                                            false
                                        )
                                        val bitmap = BinaryBitmap(HybridBinarizer(source))
                                        val result = reader.decodeWithState(bitmap)
                                        val text = result.text
                                        mainExecutor.execute {
                                            if (!cameraState.disposed) scannedValue = text
                                        }
                                    } catch (_: Throwable) {
                                    } finally {
                                        reader.reset()
                                        imageProxy.close()
                                    }
                                }
                                runCatching {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                }.onFailure { err ->
                                    runCatching { provider.unbindAll() }
                                    if (!cameraState.disposed) {
                                        val msg = err.message ?: "Unable to bind camera"
                                        cameraError = msg
                                        onShowMessage(msg)
                                    }
                                }
                            }, mainExecutor)
                            previewView
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(ZeltonTheme.shapes.input)
                    )
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            if (scannedValue != null) {
                Text(
                    text = "Scanned result:",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Surface(
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                ) {
                    Text(
                        text = scannedValue.orEmpty(),
                        style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ZeltonSpacing.md)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                    ZeltonPrimaryButton(
                        text = "Copy scanned value",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            clipboard.setText(AnnotatedString(scannedValue.orEmpty()))
                            onShowMessage("Copied scanned value to clipboard")
                        },
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Clear",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scannedValue = null
                        }
                    )
                }
            } else {
                Text(
                    text = "Point camera at a QR code or barcode…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }
    }
}

private fun extractLuminanceBytes(imageProxy: ImageProxy): ByteArray? {
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0) return null
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer.duplicate()
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    if (rowStride <= 0 || pixelStride <= 0) return null

    val yBytes = ByteArray(width * height)
    if (pixelStride == 1 && rowStride == width && buffer.remaining() >= yBytes.size) {
        buffer.get(yBytes)
        return yBytes
    }
    val basePos = buffer.position()
    val limit = buffer.limit()
    if (pixelStride == 1) {
        for (row in 0 until height) {
            val rowStart = basePos + row * rowStride
            if (rowStart + width > limit) return null
            buffer.position(rowStart)
            buffer.get(yBytes, row * width, width)
        }
    } else {
        var outIdx = 0
        for (row in 0 until height) {
            val rowStart = basePos + row * rowStride
            for (col in 0 until width) {
                val idx = rowStart + col * pixelStride
                if (idx >= limit) return null
                yBytes[outIdx++] = buffer.get(idx)
            }
        }
    }
    return yBytes
}
