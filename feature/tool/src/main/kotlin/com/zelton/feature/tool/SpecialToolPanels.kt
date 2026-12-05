package com.zelton.feature.tool

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.zelton.designsystem.components.ZeltonSurfaceCard
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun StopwatchTimerPanel() {
    var tab by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Stopwatch") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Timer") })
        }
        if (tab == 0) {
            var running by remember { mutableStateOf(false) }
            var elapsedMs by remember { mutableLongStateOf(0L) }
            val laps = remember { mutableStateListOf<Long>() }

            LaunchedEffect(running) {
                var last = System.currentTimeMillis()
                while (running) {
                    delay(30)
                    val now = System.currentTimeMillis()
                    elapsedMs += (now - last)
                    last = now
                }
            }

            ZeltonSurfaceCard {
                Text(
                    text = formatMillis(elapsedMs),
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = FontFamily.Monospace)
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { running = !running }) {
                        Text(if (running) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = { if (elapsedMs > 0) laps.add(0, elapsedMs) }) {
                        Text("Lap")
                    }
                    OutlinedButton(onClick = {
                        running = false
                        elapsedMs = 0L
                        laps.clear()
                    }) {
                        Text("Reset")
                    }
                }
                if (laps.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    laps.take(10).forEachIndexed { idx, value ->
                        Text(
                            text = "Lap ${laps.size - idx}: ${formatMillis(value)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                }
            }
        } else {
            var minutesText by remember { mutableStateOf("5") }
            var secondsText by remember { mutableStateOf("0") }
            var remainingMs by remember { mutableLongStateOf(300_000L) }
            var running by remember { mutableStateOf(false) }

            LaunchedEffect(running) {
                var last = System.currentTimeMillis()
                while (running && remainingMs > 0) {
                    delay(50)
                    val now = System.currentTimeMillis()
                    remainingMs = (remainingMs - (now - last)).coerceAtLeast(0L)
                    last = now
                    if (remainingMs == 0L) running = false
                }
            }

            ZeltonSurfaceCard {
                Text(
                    text = if (remainingMs == 0L) "Done! 00:00.0" else formatMillis(remainingMs),
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = FontFamily.Monospace)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = {
                            minutesText = it.filter(Char::isDigit).take(3)
                            if (!running) {
                                remainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                                    (secondsText.toLongOrNull() ?: 0L)) * 1000L
                            }
                        },
                        label = { Text("Min") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = {
                            secondsText = it.filter(Char::isDigit).take(2)
                            if (!running) {
                                remainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                                    (secondsText.toLongOrNull() ?: 0L)) * 1000L
                            }
                        },
                        label = { Text("Sec") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (remainingMs == 0L) {
                            remainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                                (secondsText.toLongOrNull() ?: 0L)) * 1000L
                        }
                        if (remainingMs > 0L) running = !running
                    }) {
                        Text(if (running) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = {
                        running = false
                        remainingMs = ((minutesText.toLongOrNull() ?: 0L) * 60 +
                            (secondsText.toLongOrNull() ?: 0L)) * 1000L
                    }) {
                        Text("Reset")
                    }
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
fun CalculatorPanel() {
    var expression by remember { mutableStateOf("") }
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

    ZeltonSurfaceCard {
        OutlinedTextField(
            value = expression,
            onValueChange = { expression = it },
            label = { Text("Expression") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (evaluated.isNotEmpty()) "= $evaluated" else "= 0",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        FilledTonalButton(
                            onClick = {
                                when (key) {
                                    "C" -> expression = ""
                                    "⌫" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                    else -> expression += key
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(key, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

fun evaluateMathExpression(input: String): String {
    return runCatching {
        val parser = MathParser(input)
        val res = parser.parse()
        if (res == res.toLong().toDouble()) res.toLong().toString()
        else String.format(Locale.US, "%.8f", res).trimEnd('0').trimEnd('.')
    }.getOrElse { "Syntax error" }
}

private class MathParser(private val str: String) {
    private var pos = -1
    private var ch = 0

    private fun nextChar() {
        ch = if (++pos < str.length) str[pos].code else -1
    }

    private fun eat(charToEat: Int): Boolean {
        while (ch == ' '.code) nextChar()
        if (ch == charToEat) {
            nextChar()
            return true
        }
        return false
    }

    fun parse(): Double {
        nextChar()
        val x = parseExpression()
        if (pos < str.length) throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
        return x
    }

    private fun parseExpression(): Double {
        var x = parseTerm()
        while (true) {
            x = when {
                eat('+'.code) -> x + parseTerm()
                eat('-'.code) -> x - parseTerm()
                else -> return x
            }
        }
    }

    private fun parseTerm(): Double {
        var x = parseFactor()
        while (true) {
            x = when {
                eat('*'.code) -> x * parseFactor()
                eat('/'.code) -> x / parseFactor()
                else -> return x
            }
        }
    }

    private fun parseFactor(): Double {
        if (eat('+'.code)) return parseFactor()
        if (eat('-'.code)) return -parseFactor()
        var x: Double
        val startPos = pos
        if (eat('('.code)) {
            x = parseExpression()
            if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
        } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
            while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
            x = str.substring(startPos, pos).toDouble()
        } else if (ch in 'a'.code..'z'.code) {
            while (ch in 'a'.code..'z'.code) nextChar()
            val func = str.substring(startPos, pos)
            x = parseFactor()
            x = when (func) {
                "sqrt" -> sqrt(x)
                "sin" -> sin(Math.toRadians(x))
                "cos" -> cos(Math.toRadians(x))
                "ln" -> ln(x)
                "log" -> log10(x)
                else -> throw IllegalArgumentException("Unknown function: $func")
            }
        } else {
            throw IllegalArgumentException("Unexpected character")
        }
        if (eat('^'.code)) x = x.pow(parseFactor())
        return x
    }
}

@Composable
fun QrScannerPanel() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var scannedValue by remember { mutableStateOf<String?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPerm = granted }

    ZeltonSurfaceCard {
        if (!hasCameraPerm) {
            Text("Camera permission is required to scan live QR & barcodes offline.")
            Spacer(Modifier.height(10.dp))
            Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                Text("Grant Camera Permission")
            }
        } else {
            val executor = remember { Executors.newSingleThreadExecutor() }
            DisposableEffect(Unit) {
                onDispose { executor.shutdown() }
            }
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val provider = cameraProviderFuture.get()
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
                                val buffer = imageProxy.planes[0].buffer
                                val bytes = ByteArray(buffer.remaining())
                                buffer.get(bytes)
                                val source = PlanarYUVLuminanceSource(
                                    bytes,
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
                                scannedValue = result.text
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
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.height(10.dp))
            if (scannedValue != null) {
                Text("Scanned result:", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = scannedValue.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { clipboard.setText(AnnotatedString(scannedValue.orEmpty())) }) {
                    Text("Copy scanned value")
                }
            } else {
                Text(
                    "Point camera at a QR code or barcode…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
