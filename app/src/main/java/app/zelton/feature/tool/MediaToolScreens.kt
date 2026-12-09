package app.zelton.feature.tool

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.zelton.core.io.FileIo
import app.zelton.core.util.ZipUtil
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.GhostButton
import app.zelton.designsystem.KeyValueTable
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.MonoBlock
import app.zelton.designsystem.OutputActions
import app.zelton.designsystem.formatSize
import app.zelton.domain.ToolSpec
import app.zelton.tools.media.AudioEngine
import app.zelton.tools.media.PcmData
import app.zelton.tools.media.VideoEngine
import app.zelton.tools.media.WavEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun MediaToolHost(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    when (toolId) {
        "audio-trim" -> AudioTrimTool(spec, onBack, viewModel)
        "audio-convert" -> AudioConvertTool(spec, onBack, viewModel)
        "audio-speed" -> AudioSpeedTool(spec, onBack, viewModel)
        "audio-volume" -> AudioVolumeTool(spec, onBack, viewModel)
        "audio-waveform" -> AudioWaveformTool(spec, onBack, viewModel)
        "audio-metadata" -> AudioMetadataTool(spec, onBack, viewModel)
        "video-compress", "video-trim", "video-convert" -> VideoTransformTool(toolId, spec, onBack, viewModel)
        "video-metadata" -> VideoMetadataTool(spec, onBack, viewModel)
        "video-thumbnail" -> VideoThumbnailTool(spec, onBack, viewModel)
        "video-gif" -> VideoGifTool(spec, onBack, viewModel)
        "gif-frames" -> GifFramesTool(spec, onBack, viewModel)
        else -> AudioConvertTool(spec, onBack, viewModel)
    }
}

@Composable
private fun AudioTrimTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var startText by remember { mutableStateOf("0") }
    var endText by remember { mutableStateOf("30") }
    var output by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = FileIo.displayName(context.contentResolver, picked)
            output = null
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an audio file", hint = "Exports trimmed WAV", pickedName = name) {
            picker.launch(arrayOf("audio/*"))
        }
        Spacer(Modifier.height(10.dp))
        Row {
            Box(Modifier.weight(1f)) { LabeledField(value = startText, onValueChange = { startText = it.filter { ch -> ch.isDigit() } }, label = "Start (seconds)") }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { LabeledField(value = endText, onValueChange = { endText = it.filter { ch -> ch.isDigit() } }, label = "End (seconds)") }
        }
        Spacer(Modifier.height(8.dp))
        RunButton("Trim audio", uri != null, running) {
            val input = uri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        val pcm = AudioEngine.decode(context, input)
                        val trimmed = WavEngine.trim(pcm, (startText.toLongOrNull() ?: 0) * 1000, (endText.toLongOrNull() ?: 30) * 1000)
                        require(trimmed.samples.isNotEmpty()) { "Trim range produced an empty clip" }
                        WavEngine.encode(trimmed)
                    }
                    output = bytes
                    error = null
                    viewModel.record(spec.id, true, "Trimmed audio to " + formatSize(bytes.size.toLong()))
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Trim failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        AudioResultActions(output, "trimmed.wav", "audio/wav", exporter) { output = null; uri = null; name = null }
    }
}

@Composable
private fun AudioConvertTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var target by remember { mutableStateOf("WAV") }
    var output by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = FileIo.displayName(context.contentResolver, picked)
            output = null
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an audio file", hint = "Decoded and re-encoded on device", pickedName = name) {
            picker.launch(arrayOf("audio/*"))
        }
        Spacer(Modifier.height(10.dp))
        ChipsRow(listOf("WAV", "M4A (AAC)"), target) { target = it }
        Spacer(Modifier.height(8.dp))
        RunButton("Convert audio", uri != null, running) {
            val input = uri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        val pcm = AudioEngine.decode(context, input)
                        if (target == "WAV") WavEngine.encode(pcm) else AudioEngine.encodeAac(context, pcm)
                    }
                    output = bytes
                    error = null
                    viewModel.record(spec.id, true, "Converted to " + target + " (" + formatSize(bytes.size.toLong()) + ")")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Conversion failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        val outName = if (target == "WAV") "converted.wav" else "converted.m4a"
        val outMime = if (target == "WAV") "audio/wav" else "audio/mp4"
        AudioResultActions(output, outName, outMime, exporter) { output = null; uri = null; name = null }
    }
}

@Composable
private fun AudioSpeedTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    AudioPcmTransformTool(spec, onBack, viewModel, "Speed factor (0.25-4)", "1.5") { pcm, value ->
        WavEngine.changeSpeed(pcm, value)
    }
}

@Composable
private fun AudioVolumeTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    AudioPcmTransformTool(spec, onBack, viewModel, "Gain multiplier (0-8)", "1.5") { pcm, value ->
        WavEngine.changeVolume(pcm, value)
    }
}

@Composable
private fun AudioPcmTransformTool(
    spec: ToolSpec,
    onBack: () -> Unit,
    viewModel: ToolViewModel,
    parameterLabel: String,
    defaultParam: String,
    transform: (PcmData, Double) -> PcmData
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var param by remember { mutableStateOf(defaultParam) }
    var output by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = FileIo.displayName(context.contentResolver, picked)
            output = null
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an audio file", hint = "Tape-style DSP, exported as WAV", pickedName = name) {
            picker.launch(arrayOf("audio/*"))
        }
        Spacer(Modifier.height(10.dp))
        LabeledField(value = param, onValueChange = { param = it }, label = parameterLabel)
        Text(
            "Speed changes also shift pitch (classic tape behaviour). Output is 16-bit WAV.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        RunButton("Process audio", uri != null, running) {
            val input = uri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        val pcm = AudioEngine.decode(context, input)
                        WavEngine.encode(transform(pcm, param.toDoubleOrNull() ?: 1.0))
                    }
                    output = bytes
                    error = null
                    viewModel.record(spec.id, true, "Processed audio (" + formatSize(bytes.size.toLong()) + ")")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Processing failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        AudioResultActions(output, "processed.wav", "audio/wav", exporter) { output = null; uri = null; name = null }
    }
}

@Composable
private fun AudioWaveformTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = FileIo.displayName(context.contentResolver, picked)
            imageBytes = null
            bitmap = null
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an audio file", hint = "Peaks rendered to a PNG image", pickedName = name) {
            picker.launch(arrayOf("audio/*"))
        }
        Spacer(Modifier.height(10.dp))
        RunButton("Render waveform", uri != null, running) {
            val input = uri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        val pcm = AudioEngine.decode(context, input)
                        AudioEngine.waveform(context, pcm)
                    }
                    imageBytes = bytes
                    bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    error = null
                    viewModel.record(spec.id, true, "Rendered waveform")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Waveform failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { imageBytes?.let { exporter.save("waveform.png", "image/png", it) } },
                onShare = { imageBytes?.let { exporter.share("waveform.png", "image/png", it) } },
                onReset = { imageBytes = null; bitmap = null }
            )
        }
    }
}

@Composable
private fun AudioMetadataTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    rows = withContext(Dispatchers.IO) { AudioEngine.metadata(context, uri) }
                    error = null
                    viewModel.record(spec.id, true, "Read audio metadata")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Metadata failed")
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an audio file", hint = "Reads tags and track info", pickedName = name) {
            picker.launch(arrayOf("audio/*"))
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        rows?.let { list ->
            KeyValueTable(list)
            Spacer(Modifier.height(10.dp))
            val text = list.joinToString("\n") { it.first + ": " + it.second }
            OutputActions(
                onCopy = { exporter.copy(text) },
                onSave = { exporter.saveText("audio-metadata.txt", text) },
                onShare = { exporter.share("audio-metadata.txt", "text/plain", text.toByteArray()) },
                onReset = { rows = null; name = null }
            )
        }
    }
}

@Composable
private fun VideoTransformTool(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var startText by remember { mutableStateOf("0") }
    var endText by remember { mutableStateOf("15") }
    var bitrate by remember { mutableStateOf("3") }
    var scale by remember { mutableStateOf("1.0") }
    var outputBytes by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = FileIo.displayName(context.contentResolver, picked)
            outputBytes = null
            scope.launch {
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(context, picked)
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    retriever.release()
                    endText = (durationMs / 1000).toString()
                } catch (_: Exception) {
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a video", hint = "Re-encodes to H.264 MP4", pickedName = name) {
            picker.launch(arrayOf("video/*"))
        }
        Spacer(Modifier.height(10.dp))
        if (toolId == "video-trim") {
            Row {
                Box(Modifier.weight(1f)) { LabeledField(value = startText, onValueChange = { startText = it.filter { ch -> ch.isDigit() } }, label = "Start (s)") }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) { LabeledField(value = endText, onValueChange = { endText = it.filter { ch -> ch.isDigit() } }, label = "End (s)") }
            }
        }
        if (toolId == "video-compress") {
            ChipsRow(listOf("1", "2", "3", "6"), bitrate) { bitrate = it }
            ChipsRow(listOf("1.0", "0.75", "0.5"), scale) { scale = it }
            Text(
                "Target bitrate in Mbps and output scale. Lower values shrink files more aggressively.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        RunButton("Export video", uri != null, running) {
            val input = uri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val outputFile = File(context.cacheDir, "video-export.mp4")
                    val result = when (toolId) {
                        "video-trim" -> VideoEngine.export(
                            context, input, outputFile,
                            startMs = (startText.toLongOrNull() ?: 0) * 1000,
                            endMs = (endText.toLongOrNull() ?: 15) * 1000
                        )
                        "video-compress" -> VideoEngine.export(
                            context, input, outputFile,
                            scaleFactor = scale.toFloatOrNull() ?: 1f,
                            bitrate = ((bitrate.toDoubleOrNull() ?: 3.0) * 1_000_000).toInt()
                        )
                        else -> VideoEngine.export(context, input, outputFile)
                    }
                    result.onSuccess { file ->
                        outputBytes = file.readBytes()
                        error = null
                        viewModel.record(spec.id, true, "Exported video (" + formatSize(file.length()) + ")")
                    }.onFailure { e ->
                        error = e.message ?: "Export failed"
                        viewModel.record(spec.id, false, e.message ?: "Export failed")
                    }
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Export failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        outputBytes?.let { bytes ->
            Text("Output: " + formatSize(bytes.size.toLong()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save("video.mp4", "video/mp4", bytes) },
                onShare = { exporter.share("video.mp4", "video/mp4", bytes) },
                onReset = { outputBytes = null; uri = null; name = null }
            )
        }
    }
}

@Composable
private fun VideoMetadataTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    rows = withContext(Dispatchers.IO) { VideoEngine.metadata(context, uri) }
                    error = null
                    viewModel.record(spec.id, true, "Read video metadata")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Metadata failed")
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a video", hint = "Reads container and track info", pickedName = name) {
            picker.launch(arrayOf("video/*"))
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        rows?.let { list ->
            KeyValueTable(list)
            Spacer(Modifier.height(10.dp))
            val text = list.joinToString("\n") { it.first + ": " + it.second }
            OutputActions(
                onCopy = { exporter.copy(text) },
                onSave = { exporter.saveText("video-metadata.txt", text) },
                onShare = { exporter.share("video-metadata.txt", "text/plain", text.toByteArray()) },
                onReset = { rows = null; name = null }
            )
        }
    }
}

@Composable
private fun VideoThumbnailTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var atText by remember { mutableStateOf("1") }
    var thumb by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var thumbBytes by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = FileIo.displayName(context.contentResolver, picked)
            thumb = null
            thumbBytes = null
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a video", hint = "Frame grab at a timestamp", pickedName = name) {
            picker.launch(arrayOf("video/*"))
        }
        Spacer(Modifier.height(10.dp))
        LabeledField(value = atText, onValueChange = { atText = it }, label = "Position (seconds)")
        Spacer(Modifier.height(8.dp))
        RunButton("Extract frame", uri != null, running) {
            val input = uri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        VideoEngine.thumbnail(context, input, ((atText.toDoubleOrNull() ?: 1.0) * 1000).toLong())
                    }
                    thumbBytes = bytes
                    thumb = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    error = null
                    viewModel.record(spec.id, true, "Extracted video frame")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Frame extraction failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        thumb?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { thumbBytes?.let { exporter.save("thumbnail.jpg", "image/jpeg", it) } },
                onShare = { thumbBytes?.let { exporter.share("thumbnail.jpg", "image/jpeg", it) } },
                onReset = { thumb = null; thumbBytes = null }
            )
        }
    }
}

@Composable
private fun VideoGifTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<android.net.Uri?>(null) }
    var startText by remember { mutableStateOf("0") }
    var endText by remember { mutableStateOf("5") }
    var fpsText by remember { mutableStateOf("8") }
    var gifBytes by remember { mutableStateOf<ByteArray?>(null) }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            uri = picked
            name = FileIo.displayName(context.contentResolver, picked)
            gifBytes = null
            preview = null
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick a video", hint = "Local GIF encoding", pickedName = name) {
            picker.launch(arrayOf("video/*"))
        }
        Spacer(Modifier.height(10.dp))
        Row {
            Box(Modifier.weight(1f)) { LabeledField(value = startText, onValueChange = { startText = it.filter { ch -> ch.isDigit() } }, label = "Start (s)") }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { LabeledField(value = endText, onValueChange = { endText = it.filter { ch -> ch.isDigit() } }, label = "End (s)") }
        }
        LabeledField(value = fpsText, onValueChange = { fpsText = it.filter { ch -> ch.isDigit() } }, label = "Frames per second (2-15)")
        Spacer(Modifier.height(8.dp))
        RunButton("Create GIF", uri != null, running) {
            val input = uri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        VideoEngine.makeGif(
                            context,
                            input,
                            (startText.toLongOrNull() ?: 0) * 1000,
                            (endText.toLongOrNull() ?: 5) * 1000,
                            fpsText.toIntOrNull() ?: 8
                        )
                    }
                    gifBytes = bytes
                    preview = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    error = null
                    viewModel.record(spec.id, true, "Created GIF (" + formatSize(bytes.size.toLong()) + ")")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "GIF creation failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        preview?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { gifBytes?.let { exporter.save("animation.gif", "image/gif", it) } },
                onShare = { gifBytes?.let { exporter.share("animation.gif", "image/gif", it) } },
                onReset = { gifBytes = null; preview = null }
            )
        }
    }
}

@Composable
private fun GifFramesTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var frames by remember { mutableStateOf<List<Pair<String, ByteArray>>?>(null) }
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            name = FileIo.displayName(context.contentResolver, picked)
            frames = null
            preview = null
            scope.launch {
                try {
                    running = true
                    val extracted = withContext(Dispatchers.IO) { VideoEngine.extractGifFrames(context, picked) }
                    frames = extracted
                    preview = extracted.firstOrNull()?.let { BitmapFactory.decodeByteArray(it.second, 0, it.second.size) }
                    error = null
                    viewModel.record(spec.id, true, "Extracted " + extracted.size + " GIF frames")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "GIF decode failed")
                } finally {
                    running = false
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an animated GIF", hint = "Frames extracted as PNGs", pickedName = name) {
            picker.launch(arrayOf("image/gif", "image/*"))
        }
        Spacer(Modifier.height(10.dp))
        if (running) Text("Extracting frames...", style = MaterialTheme.typography.labelMedium)
        error?.let { ErrorBanner(it) }
        frames?.let { list ->
            preview?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                list.size.toString() + " frames extracted",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            GhostButton("Save all as ZIP") {
                exporter.save("gif-frames.zip", "application/zip", ZipUtil.zip(list))
            }
            Spacer(Modifier.height(8.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save(list.first().first, "image/png", list.first().second) },
                onShare = { exporter.share(list.first().first, "image/png", list.first().second) },
                onReset = { frames = null; preview = null }
            )
        }
    }
}

@Composable
private fun AudioResultActions(
    bytes: ByteArray?,
    name: String,
    mime: String,
    exporter: Exporter,
    onReset: () -> Unit
) {
    bytes?.let { data ->
        Text(
            "Output: " + formatSize(data.size.toLong()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        OutputActions(
            canCopy = false,
            onCopy = {},
            onSave = { exporter.save(name, mime, data) },
            onShare = { exporter.share(name, mime, data) },
            onReset = onReset
        )
    }
}
