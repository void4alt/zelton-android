package app.zelton.feature.tool

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.zelton.core.io.FileIo
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.GhostButton
import app.zelton.designsystem.KeyValueTable
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.MonoBlock
import app.zelton.designsystem.OutputActions
import app.zelton.designsystem.formatSize
import app.zelton.domain.ToolSpec
import app.zelton.tools.image.ExtractedColor
import app.zelton.tools.image.ImageComposeEngine
import app.zelton.tools.image.ImageEngine
import app.zelton.tools.image.ImageFormat
import app.zelton.tools.pdf.PdfEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImageMetadataTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var rows by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    rows = withContext(Dispatchers.IO) { ImageComposeEngine.exifMetadata(context.contentResolver, uri) }
                    error = null
                    viewModel.record(spec.id, true, "Read metadata for " + name)
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Metadata read failed")
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an image", hint = "Reads EXIF and dimensions locally", pickedName = name) {
            picker.launch(arrayOf("image/*"))
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        if (rows.isNotEmpty()) {
            KeyValueTable(rows)
            Spacer(Modifier.height(10.dp))
            val text = rows.joinToString("\n") { it.first + ": " + it.second }
            OutputActions(
                onCopy = { exporter.copy(text) },
                onSave = { exporter.saveText("image-metadata.txt", text) },
                onShare = { exporter.share("image-metadata.txt", "text/plain", text.toByteArray()) },
                onReset = { rows = emptyList(); name = null }
            )
        }
    }
}

@Composable
fun ImageColorsTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var colors by remember { mutableStateOf<List<ExtractedColor>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var source by remember { mutableStateOf<Bitmap?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    source?.recycle()
                    source = withContext(Dispatchers.IO) { ImageEngine.decode(context.contentResolver, uri, 1200) }
                    colors = null
                    error = null
                } catch (e: Exception) {
                    error = e.message
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an image", hint = "Extract dominant colors locally", pickedName = name) {
            picker.launch(arrayOf("image/*"))
        }
        Spacer(Modifier.height(12.dp))
        val bitmap = source
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(10.dp))
        }
        RunButton("Extract colors", bitmap != null, running) {
            val input = source ?: return@RunButton
            running = true
            scope.launch {
                try {
                    colors = withContext(Dispatchers.Default) { ImageComposeEngine.dominantColors(input, 8) }
                    error = null
                    viewModel.record(spec.id, true, "Extracted palette")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Palette failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        colors?.let { list ->
            list.forEach { color ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF000000.toInt() or color.red.shl(16) or color.green.shl(8) or color.blue))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(color.hex, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "%.0f%%".format(color.share * 100),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val cssText = if (spec.id == "image-palette") {
                ":root {\n" + list.mapIndexed { index, c -> "  --zelton-" + (index + 1) + ": " + c.hex.lowercase() + ";" }.joinToString("\n") + "\n}"
            } else {
                list.joinToString("\n") { it.hex }
            }
            MonoBlock(cssText)
            Spacer(Modifier.height(10.dp))
            OutputActions(
                onCopy = { exporter.copy(cssText) },
                onSave = { exporter.saveText(if (spec.id == "image-palette") "palette.css" else "colors.txt", cssText) },
                onShare = { exporter.share(if (spec.id == "image-palette") "palette.css" else "colors.txt", "text/plain", cssText.toByteArray()) },
                onReset = { colors = null; source?.recycle(); source = null; name = null }
            )
        }
    }
}

@Composable
fun ImageStitchTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<List<Pair<String, android.net.Uri>>>(emptyList()) }
    var vertical by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<ByteArray?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            picked = picked + uris.map { FileIo.displayName(context.contentResolver, it) to it }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(
            label = "Pick images",
            hint = if (picked.isEmpty()) "Two or more images" else picked.size.toString() + " images selected",
            pickedName = null
        ) { picker.launch(arrayOf("image/*")) }
        Spacer(Modifier.height(8.dp))
        picked.forEach { entry ->
            Text(entry.first, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SwitchRow("Stack vertically", vertical) { vertical = it }
        Spacer(Modifier.height(8.dp))
        RunButton("Stitch images", picked.size >= 2, running) {
            running = true
            scope.launch {
                try {
                    val bitmaps = withContext(Dispatchers.IO) {
                        picked.map { entry ->
                            ImageEngine.decode(context.contentResolver, entry.second, 2400)
                                ?: error("Could not decode " + entry.first)
                        }
                    }
                    val stitched = withContext(Dispatchers.Default) { ImageComposeEngine.stitch(bitmaps, vertical) }
                    preview?.recycle()
                    preview = stitched
                    result = ImageEngine.encode(stitched, ImageFormat.PNG)
                    error = null
                    viewModel.record(spec.id, true, "Stitched " + bitmaps.size + " images")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Stitch failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        preview?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(8.dp))
            val bytes = result
            if (bytes != null) {
                Text(
                    "Output: " + formatSize(bytes.size.toLong()) + " - " + bitmap.width + " x " + bitmap.height,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                OutputActions(
                    canCopy = false,
                    onCopy = {},
                    onSave = { exporter.save("stitched.png", ImageFormat.PNG.mime, bytes) },
                    onShare = { exporter.share("stitched.png", ImageFormat.PNG.mime, bytes) },
                    onReset = { preview?.recycle(); preview = null; result = null; picked = emptyList() }
                )
            }
        }
    }
}

@Composable
fun ImageContactSheetTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var columns by remember { mutableStateOf("3") }
    var cellSize by remember { mutableStateOf("320") }
    var result by remember { mutableStateOf<ByteArray?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) picked = picked + uris
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(
            label = "Pick images",
            hint = if (picked.isEmpty()) "Any number of images" else picked.size.toString() + " images selected",
            pickedName = null
        ) { picker.launch(arrayOf("image/*")) }
        Spacer(Modifier.height(8.dp))
        LabeledField(value = columns, onValueChange = { columns = it.filter { ch -> ch.isDigit() } }, label = "Columns")
        LabeledField(value = cellSize, onValueChange = { cellSize = it.filter { ch -> ch.isDigit() } }, label = "Cell size (px)")
        Spacer(Modifier.height(8.dp))
        RunButton("Build contact sheet", picked.isNotEmpty(), running) {
            running = true
            scope.launch {
                try {
                    val bitmaps = withContext(Dispatchers.IO) {
                        picked.mapNotNull { ImageEngine.decode(context.contentResolver, it, 1600) }
                    }
                    require(bitmaps.isNotEmpty()) { "No images could be decoded" }
                    val sheet = withContext(Dispatchers.Default) {
                        ImageComposeEngine.contactSheet(bitmaps, columns.toIntOrNull() ?: 3, cellSize.toIntOrNull() ?: 320)
                    }
                    preview?.recycle()
                    preview = sheet
                    result = ImageEngine.encode(sheet, ImageFormat.PNG)
                    error = null
                    viewModel.record(spec.id, true, "Built contact sheet")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Contact sheet failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        preview?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(8.dp))
            val bytes = result
            if (bytes != null) {
                OutputActions(
                    canCopy = false,
                    onCopy = {},
                    onSave = { exporter.save("contact-sheet.png", ImageFormat.PNG.mime, bytes) },
                    onShare = { exporter.share("contact-sheet.png", ImageFormat.PNG.mime, bytes) },
                    onReset = { preview?.recycle(); preview = null; result = null; picked = emptyList() }
                )
            }
        }
    }
}

@Composable
fun ImageToPdfTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<ByteArray?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var pickedUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pickedUri = uri
            name = FileIo.displayName(context.contentResolver, uri)
            result = null
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an image", hint = "Wrapped into a single-page PDF", pickedName = name) {
            picker.launch(arrayOf("image/*"))
        }
        Spacer(Modifier.height(12.dp))
        RunButton("Create PDF", pickedUri != null, running) {
            val uri = pickedUri ?: return@RunButton
            running = true
            scope.launch {
                try {
                    val pdf = withContext(Dispatchers.IO) {
                        val bitmap = ImageEngine.decode(context.contentResolver, uri) ?: error("Could not decode image")
                        val jpeg = ImageEngine.encode(bitmap, ImageFormat.JPEG, 92)
                        PdfEngine.imageToPdf(jpeg)
                    }
                    result = pdf
                    error = null
                    viewModel.record(spec.id, true, "Image converted to PDF (" + formatSize(pdf.size.toLong()) + ")")
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "PDF creation failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        result?.let { bytes ->
            KeyValueTable(
                listOf(
                    "Format" to "PDF (A4, centered image)",
                    "Size" to formatSize(bytes.size.toLong()),
                    "Pages" to "1"
                )
            )
            Spacer(Modifier.height(10.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save("image.pdf", "application/pdf", bytes) },
                onShare = { exporter.share("image.pdf", "application/pdf", bytes) },
                onReset = { result = null; pickedUri = null; name = null }
            )
        }
    }
}

@Composable
fun ImageCropTool(spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf<String?>(null) }
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var leftPercent by remember { mutableStateOf(0f) }
    var topPercent by remember { mutableStateOf(0f) }
    var rightPercent by remember { mutableStateOf(0f) }
    var bottomPercent by remember { mutableStateOf(0f) }
    var result by remember { mutableStateOf<ByteArray?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val exporter = rememberExporter(spec.id, viewModel)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    name = FileIo.displayName(context.contentResolver, uri)
                    source?.recycle()
                    source = withContext(Dispatchers.IO) { ImageEngine.decode(context.contentResolver, uri) }
                    preview?.recycle()
                    preview = null
                    result = null
                    error = null
                } catch (e: Exception) {
                    error = e.message
                }
            }
        }
    }
    ToolPage(spec, onBack, viewModel) {
        PickerCard(label = "Pick an image", hint = "Crop with percentage trims", pickedName = name) {
            picker.launch(arrayOf("image/*"))
        }
        Spacer(Modifier.height(10.dp))
        source?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(10.dp))
            Text("Left trim: " + leftPercent.toInt() + "%", style = MaterialTheme.typography.labelSmall)
            Slider(value = leftPercent, onValueChange = { leftPercent = it }, valueRange = 0f..45f)
            Text("Top trim: " + topPercent.toInt() + "%", style = MaterialTheme.typography.labelSmall)
            Slider(value = topPercent, onValueChange = { topPercent = it }, valueRange = 0f..45f)
            Text("Right trim: " + rightPercent.toInt() + "%", style = MaterialTheme.typography.labelSmall)
            Slider(value = rightPercent, onValueChange = { rightPercent = it }, valueRange = 0f..45f)
            Text("Bottom trim: " + bottomPercent.toInt() + "%", style = MaterialTheme.typography.labelSmall)
            Slider(value = bottomPercent, onValueChange = { bottomPercent = it }, valueRange = 0f..45f)
            Spacer(Modifier.height(8.dp))
            RunButton("Apply crop", true, false) {
                try {
                    val l = (bitmap.width * leftPercent / 100f).toInt()
                    val t = (bitmap.height * topPercent / 100f).toInt()
                    val r = bitmap.width - (bitmap.width * rightPercent / 100f).toInt()
                    val b = bitmap.height - (bitmap.height * bottomPercent / 100f).toInt()
                    if (r - l < 8 || b - t < 8) error("Crop region is too small")
                    val cropped = ImageEngine.crop(bitmap, l, t, r, b)
                    preview?.recycle()
                    preview = cropped
                    result = ImageEngine.encode(cropped, ImageFormat.PNG)
                    error = null
                    viewModel.record(spec.id, true, "Cropped to " + cropped.width + " x " + cropped.height)
                } catch (e: Exception) {
                    error = e.message
                    viewModel.record(spec.id, false, e.message ?: "Crop failed")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        preview?.let { cropped ->
            Image(
                bitmap = cropped.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(8.dp))
            val bytes = result
            if (bytes != null) {
                OutputActions(
                    canCopy = false,
                    onCopy = {},
                    onSave = { exporter.save("cropped.png", ImageFormat.PNG.mime, bytes) },
                    onShare = { exporter.share("cropped.png", ImageFormat.PNG.mime, bytes) },
                    onReset = { preview?.recycle(); preview = null; result = null }
                )
            }
        }
    }
}
