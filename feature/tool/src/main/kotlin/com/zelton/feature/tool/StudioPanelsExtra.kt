package com.zelton.feature.tool

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zelton.core.io.SafFileHelper
import com.zelton.core.io.SqlStatementHelper
import com.zelton.core.io.WavWriter
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSecondaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StudentItemKind
import com.zelton.domain.model.StudentItemRecord
import com.zelton.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

private data class DrawnStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

@Composable
internal fun SignaturePadPanel(
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val context = LocalContext.current
    val colors = ZeltonTheme.colors
    val saf = remember(context) { SafFileHelper(context.applicationContext) }
    val strokes = remember { mutableStateListOf<DrawnStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var strokeColor by remember { mutableStateOf(Color.Black) }
    var strokeWidth by remember { mutableFloatStateOf(7f) }
    var exportedFile by remember { mutableStateOf<GeneratedFile?>(null) }
    var canvasWidth by remember { mutableIntStateOf(900) }
    var canvasHeight by remember { mutableIntStateOf(420) }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Draw Signature (Transparent PNG)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                ZeltonCategoryChip("Black", strokeColor == Color.Black, { strokeColor = Color.Black })
                ZeltonCategoryChip("Navy", strokeColor == Color(0xFF0F2D73), { strokeColor = Color(0xFF0F2D73) })
                ZeltonCategoryChip("Amber", strokeColor == Color(0xFFB45309), { strokeColor = Color(0xFFB45309) })
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonSlider(
                label = "Stroke Width",
                value = strokeWidth,
                onValueChange = { strokeWidth = it },
                valueRange = 2f..18f,
                step = 1f,
                unit = " px"
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(ZeltonTheme.shapes.input)
                    .background(Color.White)
                    .pointerInput(strokeColor, strokeWidth) {
                        canvasWidth = size.width.coerceAtLeast(300)
                        canvasHeight = size.height.coerceAtLeast(180)
                        detectDragGestures(
                            onDragStart = { start -> activePoints = listOf(start) },
                            onDrag = { change, _ ->
                                change.consume()
                                activePoints = activePoints + change.position
                            },
                            onDragEnd = {
                                if (activePoints.isNotEmpty()) {
                                    strokes.add(DrawnStroke(activePoints, strokeColor, strokeWidth))
                                    activePoints = emptyList()
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    fun drawPts(pts: List<Offset>, col: Color, w: Float) {
                        if (pts.size == 1) {
                            drawCircle(col, w / 2f, pts.first())
                        } else if (pts.size > 1) {
                            val p = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                            }
                            drawPath(p, col, style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    strokes.forEach { drawPts(it.points, it.color, it.widthPx) }
                    if (activePoints.isNotEmpty()) drawPts(activePoints, strokeColor, strokeWidth)
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ZeltonOutlinedButton(
                    text = "Undo",
                    onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                    enabled = strokes.isNotEmpty(),
                    leadingIcon = Icons.Rounded.Undo,
                    modifier = Modifier.weight(1f)
                )
                ZeltonOutlinedButton(
                    text = "Clear",
                    onClick = { strokes.clear(); exportedFile = null },
                    enabled = strokes.isNotEmpty(),
                    leadingIcon = Icons.Rounded.Clear,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonPrimaryButton(
                text = "Export Transparent PNG",
                onClick = {
                    val bmp = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.TRANSPARENT)
                    val canvas = android.graphics.Canvas(bmp)
                    val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeCap = AndroidPaint.Cap.ROUND
                        strokeJoin = AndroidPaint.Join.ROUND
                    }
                    strokes.forEach { st ->
                        p.color = st.color.toArgb()
                        p.strokeWidth = st.widthPx
                        if (st.points.size == 1) {
                            canvas.drawPoint(st.points[0].x, st.points[0].y, p)
                        } else if (st.points.size > 1) {
                            val ap = AndroidPath().apply {
                                moveTo(st.points[0].x, st.points[0].y)
                                for (i in 1 until st.points.size) lineTo(st.points[i].x, st.points[i].y)
                            }
                            canvas.drawPath(ap, p)
                        }
                    }
                    val out = saf.createOutputFile("signature_drawn.png")
                    out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bmp.recycle()
                    exportedFile = GeneratedFile(out.absolutePath, out.name, "image/png", out.length())
                },
                enabled = strokes.isNotEmpty(),
                leadingIcon = Icons.Rounded.Save,
                modifier = Modifier.fillMaxWidth()
            )
        }

        exportedFile?.let { file ->
            ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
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

@SuppressLint("MissingPermission")
@Composable
internal fun AudioRecorderPanel(
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val context = LocalContext.current
    val colors = ZeltonTheme.colors
    val scope = rememberCoroutineScope()
    val saf = remember(context) { SafFileHelper(context.applicationContext) }

    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    val isRecordingFlag = remember { AtomicBoolean(false) }
    var activeRecorder by remember { mutableStateOf<AudioRecord?>(null) }
    var recordingJob by remember { mutableStateOf<Job?>(null) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    val meterBars = remember { mutableStateListOf<Float>() }
    var recordedFile by remember { mutableStateOf<GeneratedFile?>(null) }
    var recError by remember { mutableStateOf<String?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasAudioPerm = granted }

    DisposableEffect(Unit) {
        onDispose {
            isRecordingFlag.set(false)
            runCatching { activeRecorder?.stop() }
            recordingJob?.cancel()
        }
    }

    fun startRecording() {
        meterBars.clear()
        elapsedMs = 0L
        recordedFile = null
        recError = null
        isRecordingFlag.set(true)
        isRecording = true
        recordingJob = scope.launch(Dispatchers.IO) {
            val sessionOut = ByteArrayOutputStream()
            val sampleRate = 16_000
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                .coerceAtLeast(2048)
            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf)
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    withContext(Dispatchers.Main) {
                        recError = "Microphone could not initialize on this device"
                        isRecording = false
                    }
                    isRecordingFlag.set(false)
                    return@launch
                }
                activeRecorder = recorder
                recorder.startRecording()
                val startMs = System.currentTimeMillis()
                val buf = ShortArray(minBuf / 2)
                val byteChunk = ByteArray(minBuf)
                while (isActive && isRecordingFlag.get()) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        var peak = 0
                        ByteBuffer.wrap(byteChunk, 0, read * 2).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(buf, 0, read)
                        sessionOut.write(byteChunk, 0, read * 2)
                        for (i in 0 until read) {
                            val a = abs(buf[i].toInt())
                            if (a > peak) peak = a
                        }
                        val norm = (peak / 32768f).coerceIn(0.05f, 1f)
                        withContext(Dispatchers.Main) {
                            elapsedMs = System.currentTimeMillis() - startMs
                            if (meterBars.size >= 40) meterBars.removeAt(0)
                            meterBars.add(norm)
                        }
                    } else if (read < 0) {
                        break
                    }
                }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) {
                    recError = "Recording error: ${t.message}"
                }
            } finally {
                activeRecorder = null
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
            }
            val raw = sessionOut.toByteArray()
            if (raw.size >= 2) {
                val shorts = ShortArray(raw.size / 2)
                ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
                val out = saf.createOutputFile("recording_${System.currentTimeMillis()}.wav")
                WavWriter.writeWav(shorts, sampleRate, 1, out)
                withContext(Dispatchers.Main) {
                    recordedFile = GeneratedFile(out.absolutePath, out.name, "audio/wav", out.length())
                    isRecording = false
                }
            } else {
                withContext(Dispatchers.Main) { isRecording = false }
            }
        }
    }

    fun stopRecording() {
        isRecordingFlag.set(false)
        isRecording = false
        runCatching { activeRecorder?.stop() }
    }

    ZeltonCard(modifier = Modifier.fillMaxWidth()) {
        Text("Local Microphone Recorder (16-bit WAV)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(Modifier.height(ZeltonSpacing.sm))

        if (!hasAudioPerm) {
            ZeltonPrimaryButton(
                text = "Grant Microphone Permission",
                onClick = { permLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                leadingIcon = Icons.Rounded.Mic,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            val sec = elapsedMs / 1000
            Text(
                text = String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60),
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = ZeltonMonoStyle.fontFamily),
                color = if (isRecording) colors.primaryAccent else colors.textPrimary
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(ZeltonTheme.shapes.input)
                    .background(colors.backgroundSecondary)
            ) {
                val barW = size.width / 44f
                meterBars.forEachIndexed { idx, amp ->
                    val h = (amp * size.height * 0.85f).coerceAtLeast(4f)
                    val x = idx * (barW * 1.05f) + 6f
                    val y = (size.height - h) / 2f
                    drawRect(colors.primaryAccent, Offset(x, y), androidx.compose.ui.geometry.Size(barW * 0.7f, h))
                }
            }
            Spacer(Modifier.height(ZeltonSpacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ZeltonPrimaryButton(
                    text = if (isRecording) "Stop & Save WAV" else "Start Recording",
                    onClick = {
                        if (!isRecording) startRecording() else stopRecording()
                    },
                    leadingIcon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    modifier = Modifier.weight(1f)
                )
            }
            recError?.let {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                ZeltonErrorBanner(message = it)
            }
            recordedFile?.let { file ->
                Spacer(Modifier.height(ZeltonSpacing.md))
                AudioOutputPreviewCard(file = file)
                Spacer(Modifier.height(ZeltonSpacing.sm))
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun HtmlPreviewPanel(initialSample: String) {
    val colors = ZeltonTheme.colors
    var htmlCode by rememberSaveable { mutableStateOf(initialSample) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("HTML / CSS Source", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = htmlCode,
                onValueChange = { htmlCode = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                shape = ZeltonTheme.shapes.input
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonPrimaryButton(
                text = "Render Preview",
                onClick = { webViewRef?.loadDataWithBaseURL("https://zelton.local/", htmlCode, "text/html", "UTF-8", null) },
                leadingIcon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )
        }
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Sandboxed Live Preview", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = WebViewClient()
                        webViewRef = this
                        loadDataWithBaseURL("https://zelton.local/", htmlCode, "text/html", "UTF-8", null)
                    }
                },
                update = { wv ->
                    webViewRef = wv
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(ZeltonTheme.shapes.input)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun JsPlaygroundPanel(initialSample: String) {
    val colors = ZeltonTheme.colors
    var code by rememberSaveable { mutableStateOf(initialSample) }
    var consoleOut by rememberSaveable { mutableStateOf("Tap Run JS to execute inside sandboxed WebView.") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val runCode: (WebView?) -> Unit = { wv ->
        val escaped = code.replace("\\", "\\\\").replace("`", "\\`").replace("\$", "\\\$")
        val script = """
            (function() {
              var logs = [];
              var origLog = console.log, origErr = console.error, origWarn = console.warn;
              console.log = function(){ logs.push(Array.from(arguments).map(String).join(' ')); };
              console.warn = function(){ logs.push('[WARN] ' + Array.from(arguments).map(String).join(' ')); };
              console.error = function(){ logs.push('[ERR] ' + Array.from(arguments).map(String).join(' ')); };
              try {
                var res = eval(`$escaped`);
                if (res !== undefined) logs.push('=> ' + (typeof res === 'object' ? JSON.stringify(res) : String(res)));
              } catch (e) {
                logs.push('Uncaught ' + e.toString());
              } finally {
                console.log = origLog; console.warn = origWarn; console.error = origErr;
              }
              if (window.ZeltonJs) window.ZeltonJs.onOutput(logs.join('\n'));
            })();
        """.trimIndent()
        wv?.evaluateJavascript(script, null)
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("JavaScript Sandbox Editor", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                shape = ZeltonTheme.shapes.input
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                ZeltonPrimaryButton(
                    text = "Run JS",
                    onClick = { runCode(webViewRef) },
                    leadingIcon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.weight(1f)
                )
                ZeltonOutlinedButton(
                    text = "Reset",
                    onClick = {
                        consoleOut = "Sandbox reset."
                        webViewRef?.loadDataWithBaseURL("https://zelton.local/", "<html><body></body></html>", "text/html", "UTF-8", null)
                    },
                    leadingIcon = Icons.Rounded.Refresh
                )
            }
        }
        // Hidden 1dp sandboxed WebView
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onOutput(out: String) {
                                post { consoleOut = out.ifBlank { "(no output)" } }
                            }
                        },
                        "ZeltonJs"
                    )
                    loadDataWithBaseURL("https://zelton.local/", "<html><body></body></html>", "text/html", "UTF-8", null)
                    webViewRef = this
                }
            },
            modifier = Modifier.size(1.dp)
        )
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Text("Console Output", style = MaterialTheme.typography.titleSmall, color = colors.primaryAccent)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            Text(consoleOut, style = ZeltonMonoStyle, color = colors.textPrimary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SqlPlaygroundPanel(initialSample: String) {
    val colors = ZeltonTheme.colors
    var sql by rememberSaveable { mutableStateOf(initialSample) }
    var columns by remember { mutableStateOf<List<String>>(emptyList()) }
    var rows by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var statusText by remember { mutableStateOf("Preloaded tables: students(id, name, major, gpa) & orders(id, student_id, item, amount)") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val db = remember {
        SQLiteDatabase.create(null).apply {
            execSQL("CREATE TABLE students (id INTEGER PRIMARY KEY, name TEXT, major TEXT, gpa REAL)")
            execSQL("INSERT INTO students VALUES (1,'Ada','CS',3.95),(2,'Ravi','AI',3.82),(3,'Maya','ECE',3.70),(4,'Leo','CS',3.60)")
            execSQL("CREATE TABLE orders (id INTEGER PRIMARY KEY, student_id INTEGER, item TEXT, amount REAL)")
            execSQL("INSERT INTO orders VALUES (101,1,'Keyboard',79.5),(102,2,'Notebook',12.0),(103,1,'Monitor',240.0)")
        }
    }
    DisposableEffect(db) { onDispose { runCatching { db.close() } } }

    fun executeSql() {
        errorMsg = null
        runCatching {
            val stmts = SqlStatementHelper.splitStatements(sql)
            var lastCols = emptyList<String>()
            var lastRows = emptyList<List<String>>()
            stmts.forEach { st ->
                if (SqlStatementHelper.isQueryStatement(st)) {
                    db.rawQuery(st, null).use { c ->
                        lastCols = c.columnNames.toList()
                        val list = mutableListOf<List<String>>()
                        while (c.moveToNext()) {
                            list.add((0 until lastCols.size).map { i -> c.getString(i) ?: "NULL" })
                        }
                        lastRows = list
                    }
                } else {
                    db.execSQL(st)
                }
            }
            columns = lastCols
            rows = lastRows
            statusText = "Executed ${stmts.size} statement(s) · ${lastRows.size} row(s)"
        }.onFailure { err -> errorMsg = err.message ?: "SQL error" }
    }

    LaunchedEffect(Unit) { executeSql() }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("SQLite In-Memory Playground", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                ZeltonCategoryChip("Students", false, { sql = "SELECT * FROM students ORDER BY gpa DESC;" })
                ZeltonCategoryChip("Orders", false, { sql = "SELECT * FROM orders;" })
                ZeltonCategoryChip("JOIN Query", false, { sql = initialSample })
                ZeltonCategoryChip("Schema", false, { sql = "SELECT name, sql FROM sqlite_master WHERE type='table';" })
            }
            Spacer(Modifier.height(ZeltonSpacing.sm))
            OutlinedTextField(
                value = sql,
                onValueChange = { sql = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                shape = ZeltonTheme.shapes.input
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonPrimaryButton(
                text = "Execute SQL",
                onClick = { executeSql() },
                leadingIcon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )
        }
        errorMsg?.let { ZeltonErrorBanner(message = it) }
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Text(statusText, style = MaterialTheme.typography.labelMedium, color = colors.primaryAccent)
            if (columns.isNotEmpty()) {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .background(colors.surfaceElevated)
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        columns.forEach { col ->
                            Text(col, style = ZeltonMonoStyle.copy(fontWeight = FontWeight.Bold), color = colors.primaryAccent, modifier = Modifier.width(110.dp))
                        }
                    }
                    HorizontalDivider(color = colors.border)
                    rows.forEach { r ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            r.forEach { cell ->
                                Text(cell, style = ZeltonMonoStyle, color = colors.textPrimary, modifier = Modifier.width(110.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PomodoroPanel() {
    val colors = ZeltonTheme.colors
    var modeIdx by rememberSaveable { mutableIntStateOf(0) } // 0=Focus 25, 1=Short 5, 2=Long 15
    val durationsSec = listOf(25 * 60, 5 * 60, 15 * 60)
    var remainingSec by rememberSaveable { mutableIntStateOf(durationsSec[0]) }
    var running by rememberSaveable { mutableStateOf(false) }
    var completedSessions by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            if (remainingSec > 0) {
                remainingSec--
            } else {
                running = false
                if (modeIdx == 0) completedSessions++
            }
        }
    }

    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
        Text("Pomodoro Study Timer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(Modifier.height(ZeltonSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
            listOf("Focus 25m", "Short 5m", "Long 15m").forEachIndexed { idx, lbl ->
                ZeltonCategoryChip(
                    label = lbl,
                    selected = modeIdx == idx,
                    onClick = {
                        running = false
                        modeIdx = idx
                        remainingSec = durationsSec[idx]
                    }
                )
            }
        }
        Spacer(Modifier.height(ZeltonSpacing.lg))
        Text(
            text = String.format(Locale.US, "%02d:%02d", remainingSec / 60, remainingSec % 60),
            style = MaterialTheme.typography.displayLarge.copy(fontFamily = ZeltonMonoStyle.fontFamily),
            color = if (remainingSec == 0) colors.success else colors.primaryAccent
        )
        Spacer(Modifier.height(ZeltonSpacing.xs))
        Text("Completed Focus Sessions: $completedSessions", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        Spacer(Modifier.height(ZeltonSpacing.md))
        Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            ZeltonPrimaryButton(
                text = if (running) "Pause" else "Start",
                onClick = { running = !running },
                leadingIcon = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                modifier = Modifier.weight(1f)
            )
            ZeltonOutlinedButton(
                text = "Reset",
                onClick = {
                    running = false
                    remainingSec = durationsSec[modeIdx]
                },
                leadingIcon = Icons.Rounded.Refresh
            )
        }
    }
}

@Serializable
data class FlashcardEntry(val front: String, val back: String)

@HiltViewModel
class FlashcardQuizViewModel @Inject constructor(
    private val studentRepository: StudentRepository
) : ViewModel() {
    val decks = studentRepository.observeItems(StudentItemKind.FLASHCARD_DECK)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveDeck(title: String, cards: List<FlashcardEntry>) {
        viewModelScope.launch {
            studentRepository.upsertItem(
                StudentItemRecord(
                    kind = StudentItemKind.FLASHCARD_DECK,
                    title = title.ifBlank { "Study Deck" },
                    payloadJson = Json.encodeToString(cards),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}

@Composable
internal fun FlashcardQuizPanel(viewModel: FlashcardQuizViewModel = hiltViewModel()) {
    val colors = ZeltonTheme.colors
    val decks by viewModel.decks.collectAsStateWithLifecycle()
    val defaultCards = remember {
        listOf(
            FlashcardEntry("Time complexity of Binary Search?", "O(log n)"),
            FlashcardEntry("Newton's Second Law?", "F = m × a"),
            FlashcardEntry("HTTP status code 404 means?", "Not Found"),
            FlashcardEntry("Formula for Molarity (M)?", "Moles of solute / Liters of solution")
        )
    }
    var selectedDeckIdx by rememberSaveable { mutableIntStateOf(-1) }
    val cards = remember(decks, selectedDeckIdx) {
        if (selectedDeckIdx in decks.indices) {
            runCatching { Json.decodeFromString<List<FlashcardEntry>>(decks[selectedDeckIdx].payloadJson) }
                .getOrNull()?.takeIf { it.isNotEmpty() } ?: defaultCards
        } else defaultCards
    }

    var cardIdx by rememberSaveable { mutableIntStateOf(0) }
    var flipped by rememberSaveable { mutableStateOf(false) }
    var knownCount by rememberSaveable { mutableIntStateOf(0) }
    var newFront by rememberSaveable { mutableStateOf("") }
    var newBack by rememberSaveable { mutableStateOf("") }
    var newDeckTitle by rememberSaveable { mutableStateOf("My Study Deck") }

    val safeIdx = cardIdx.coerceIn(0, cards.lastIndex)
    val currentCard = cards[safeIdx]

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        if (decks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                ZeltonCategoryChip("Sample Deck", selectedDeckIdx == -1, { selectedDeckIdx = -1; cardIdx = 0; flipped = false })
                decks.forEachIndexed { idx, d ->
                    ZeltonCategoryChip(d.title, selectedDeckIdx == idx, { selectedDeckIdx = idx; cardIdx = 0; flipped = false })
                }
            }
        }

        ZeltonCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { flipped = !flipped },
            elevated = true
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Card ${safeIdx + 1} / ${cards.size}", style = MaterialTheme.typography.labelMedium, color = colors.primaryAccent)
                Text("Known: $knownCount", style = MaterialTheme.typography.labelMedium, color = colors.success)
            }
            Spacer(Modifier.height(ZeltonSpacing.xs))
            LinearProgressIndicator(
                progress = { (safeIdx + 1).toFloat() / cards.size.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(ZeltonSpacing.lg))
            Text(
                text = if (flipped) "ANSWER" else "QUESTION (tap to flip)",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Text(
                text = if (flipped) currentCard.back else currentCard.front,
                style = MaterialTheme.typography.titleLarge,
                color = if (flipped) colors.primaryAccent else colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = ZeltonSpacing.lg)
            )
            Spacer(Modifier.height(ZeltonSpacing.md))
            Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                ZeltonOutlinedButton(
                    text = "Review Again",
                    onClick = {
                        flipped = false
                        cardIdx = (safeIdx + 1) % cards.size
                    },
                    modifier = Modifier.weight(1f)
                )
                ZeltonPrimaryButton(
                    text = "Got It",
                    onClick = {
                        knownCount++
                        flipped = false
                        cardIdx = (safeIdx + 1) % cards.size
                    },
                    leadingIcon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text("Save Custom Card to Room Deck", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(Modifier.height(ZeltonSpacing.xs))
            OutlinedTextField(value = newDeckTitle, onValueChange = { newDeckTitle = it }, label = { Text("Deck Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(ZeltonSpacing.xs))
            OutlinedTextField(value = newFront, onValueChange = { newFront = it }, label = { Text("Front (Question)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(ZeltonSpacing.xs))
            OutlinedTextField(value = newBack, onValueChange = { newBack = it }, label = { Text("Back (Answer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(ZeltonSpacing.sm))
            ZeltonSecondaryButton(
                text = "Add Card & Save Deck",
                onClick = {
                    if (newFront.isNotBlank() && newBack.isNotBlank()) {
                        val updated = cards + FlashcardEntry(newFront.trim(), newBack.trim())
                        viewModel.saveDeck(newDeckTitle, updated)
                        newFront = ""
                        newBack = ""
                    }
                },
                leadingIcon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
