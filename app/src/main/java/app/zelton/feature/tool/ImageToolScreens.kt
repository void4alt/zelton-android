package app.zelton.feature.tool

import android.graphics.Bitmap
import android.net.Uri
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
import app.zelton.designsystem.ErrorBanner
import app.zelton.designsystem.KeyValueTable
import app.zelton.designsystem.LabeledField
import app.zelton.designsystem.OutputActions
import app.zelton.designsystem.formatSize
import app.zelton.domain.ToolSpec
import app.zelton.tools.image.ExtractedColor
import app.zelton.tools.image.ImageComposeEngine
import app.zelton.tools.image.ImageEngine
import app.zelton.tools.image.ImageFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ImageResult(val preview: Bitmap?, val bytes: ByteArray, val name: String, val mime: String, val infoRows: List<Pair<String, String>> = emptyList())

@Composable
fun ImageToolHost(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    when (toolId) {
        "image-metadata" -> ImageMetadataTool(spec, onBack, viewModel)
        "image-color-extractor", "image-palette" -> ImageColorsTool(spec, onBack, viewModel)
        "image-stitch" -> ImageStitchTool(spec, onBack, viewModel)
        "image-contact-sheet" -> ImageContactSheetTool(spec, onBack, viewModel)
        "image-to-pdf" -> ImageToPdfTool(spec, onBack, viewModel)
        "image-crop" -> ImageCropTool(spec, onBack, viewModel)
        else -> ImageSingleToolHost(toolId, spec, onBack, viewModel)
    }
}

@Composable
private fun ImageSingleToolHost(toolId: String, spec: ToolSpec, onBack: () -> Unit, viewModel: ToolViewModel) {
    var quality by remember { mutableStateOf("88") }
    var formatLabel by remember { mutableStateOf("JPEG") }
    var widthText by remember { mutableStateOf("") }
    var heightText by remember { mutableStateOf("") }
    var keepRatio by remember { mutableStateOf(true) }
    var percentText by remember { mutableStateOf("75") }
    var resizeMode by remember { mutableStateOf("Pixels") }
    var rotateAngle by remember { mutableStateOf("90") }
    var flipMode by remember { mutableStateOf("Horizontal") }
    var presetLabel by remember { mutableStateOf("Vintage") }
    var blockSize by remember { mutableStateOf("12") }
    var blurRadius by remember { mutableStateOf("12") }
    var sharpenStrength by remember { mutableStateOf("0.8") }
    var watermarkText by remember { mutableStateOf("ZELTON") }
    var watermarkOpacity by remember { mutableStateOf("0.35") }
    var watermarkSize by remember { mutableStateOf("9") }
    var memeTop by remember { mutableStateOf("") }
    var memeBottom by remember { mutableStateOf("") }
    var tolerance by remember { mutableStateOf("32") }

    val options: @Composable () -> Unit = {
        when (toolId) {
            "image-compress" -> {
                ChipsRow(listOf("JPEG", "WebP", "PNG"), formatLabel) { formatLabel = it }
                LabeledField(value = quality, onValueChange = { quality = it.filter { ch -> ch.isDigit() } }, label = "Quality (1-100)")
            }
            "image-convert" -> {
                ChipsRow(listOf("JPEG", "PNG", "WebP"), formatLabel) { formatLabel = it }
                if (formatLabel != "PNG") LabeledField(value = quality, onValueChange = { quality = it.filter { ch -> ch.isDigit() } }, label = "Quality (1-100)")
            }
            "image-resize" -> {
                ChipsRow(listOf("Pixels", "Percent"), resizeMode) { resizeMode = it }
                if (resizeMode == "Pixels") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) { LabeledField(value = widthText, onValueChange = { widthText = it.filter { ch -> ch.isDigit() } }, label = "Width") }
                        Box(Modifier.weight(1f)) { LabeledField(value = heightText, onValueChange = { heightText = it.filter { ch -> ch.isDigit() } }, label = "Height") }
                    }
                    SwitchRow("Keep aspect ratio", keepRatio) { keepRatio = it }
                } else {
                    LabeledField(value = percentText, onValueChange = { percentText = it.filter { ch -> ch.isDigit() } }, label = "Percent (1-400)")
                }
            }
            "image-rotate" -> {
                ChipsRow(listOf("90", "180", "270", "Custom"), if (rotateAngle in listOf("90", "180", "270")) rotateAngle else "Custom") { selected ->
                    rotateAngle = if (selected == "Custom") "45" else selected
                }
                if (rotateAngle != "90" && rotateAngle != "180" && rotateAngle != "270") {
                    LabeledField(value = rotateAngle, onValueChange = { rotateAngle = it }, label = "Degrees clockwise")
                }
            }
            "image-flip" -> ChipsRow(listOf("Horizontal", "Vertical"), flipMode) { flipMode = it }
            "image-filters" -> ChipsRow(ImageEngine.FilterPreset.entries.map { it.label }, presetLabel) { presetLabel = it }
            "image-pixelate" -> LabeledField(value = blockSize, onValueChange = { blockSize = it.filter { ch -> ch.isDigit() } }, label = "Block size")
            "image-blur" -> LabeledField(value = blurRadius, onValueChange = { blurRadius = it.filter { ch -> ch.isDigit() } }, label = "Blur radius")
            "image-sharpen" -> LabeledField(value = sharpenStrength, onValueChange = { sharpenStrength = it }, label = "Strength (0.1-3)")
            "image-watermark" -> {
                LabeledField(value = watermarkText, onValueChange = { watermarkText = it }, label = "Watermark text")
                LabeledField(value = watermarkOpacity, onValueChange = { watermarkOpacity = it }, label = "Opacity (0-1)")
                LabeledField(value = watermarkSize, onValueChange = { watermarkSize = it.filter { ch -> ch.isDigit() } }, label = "Size percent")
            }
            "image-meme" -> {
                LabeledField(value = memeTop, onValueChange = { memeTop = it }, label = "Top text")
                LabeledField(value = memeBottom, onValueChange = { memeBottom = it }, label = "Bottom text")
            }
            "image-bg-remove" -> {
                LabeledField(value = tolerance, onValueChange = { tolerance = it.filter { ch -> ch.isDigit() } }, label = "Color tolerance (0-120)")
                Text(
                    "Flood-fills from the corners. Best on flat or solid backgrounds; output keeps transparency in PNG.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val format: ImageFormat = when (formatLabel) {
        "PNG" -> ImageFormat.PNG
        "WebP" -> ImageFormat.WEBP
        else -> ImageFormat.JPEG
    }
    val outputMime = when (toolId) {
        "image-compress", "image-convert", "image-resize", "image-rotate", "image-flip", "image-filters",
        "image-grayscale", "image-sepia", "image-watermark", "image-pixelate", "image-blur", "image-sharpen", "image-meme" -> format.mime
        "image-bg-remove" -> ImageFormat.PNG.mime
        else -> ImageFormat.PNG.mime
    }

    SingleImageTool(spec = spec, onBack = onBack, viewModel = viewModel, options = options) { bitmap ->
        when (toolId) {
            "image-compress" -> {
                val encoded = ImageEngine.encode(bitmap, format, quality.toIntOrNull() ?: 88)
                ImageResult(bitmap, encoded, "compressed." + format.extension, format.mime)
            }
            "image-convert" -> {
                val encoded = ImageEngine.encode(bitmap, format, quality.toIntOrNull() ?: 92)
                ImageResult(bitmap, encoded, "converted." + format.extension, format.mime)
            }
            "image-resize" -> {
                val resized = if (resizeMode == "Percent") {
                    ImageEngine.resizePercent(bitmap, percentText.toIntOrNull() ?: 75)
                } else {
                    val w = widthText.toIntOrNull()
                    val h = heightText.toIntOrNull()
                    if (w == null || h == null) {
                        if (w != null) ImageEngine.resize(bitmap, w, (bitmap.height.toDouble() * w / bitmap.width).toInt())
                        else if (h != null) ImageEngine.resize(bitmap, (bitmap.width.toDouble() * h / bitmap.height).toInt(), h)
                        else throw IllegalArgumentException("Enter a width or height")
                    } else ImageEngine.resize(bitmap, w, h)
                }
                val encoded = ImageEngine.encode(resized, ImageFormat.PNG)
                ImageResult(resized, encoded, "resized.png", ImageFormat.PNG.mime)
            }
            "image-rotate" -> {
                val degrees = rotateAngle.toFloatOrNull() ?: 90f
                val rotated = if (degrees % 90f == 0f) ImageEngine.rotate(bitmap, degrees.toInt()) else ImageComposeEngine.rotateAny(bitmap, degrees)
                ImageResult(rotated, ImageEngine.encode(rotated, ImageFormat.PNG), "rotated.png", ImageFormat.PNG.mime)
            }
            "image-flip" -> {
                val flipped = ImageEngine.flip(bitmap, flipMode == "Horizontal")
                ImageResult(flipped, ImageEngine.encode(flipped, ImageFormat.PNG), "flipped.png", ImageFormat.PNG.mime)
            }
            "image-filters" -> {
                val preset = ImageEngine.FilterPreset.entries.firstOrNull { it.label == presetLabel } ?: ImageEngine.FilterPreset.VINTAGE
                val filtered = ImageEngine.preset(bitmap, preset)
                ImageResult(filtered, ImageEngine.encode(filtered, format), "filtered." + format.extension, format.mime)
            }
            "image-grayscale" -> {
                val out = ImageEngine.grayscale(bitmap)
                ImageResult(out, ImageEngine.encode(out, format), "grayscale." + format.extension, format.mime)
            }
            "image-sepia" -> {
                val out = ImageEngine.sepia(bitmap)
                ImageResult(out, ImageEngine.encode(out, format), "sepia." + format.extension, format.mime)
            }
            "image-watermark" -> {
                val out = ImageComposeEngine.watermark(
                    bitmap, watermarkText,
                    watermarkOpacity.toFloatOrNull() ?: 0.35f,
                    watermarkSize.toIntOrNull() ?: 9
                )
                ImageResult(out, ImageEngine.encode(out, format), "watermarked." + format.extension, format.mime)
            }
            "image-pixelate" -> {
                val out = ImageEngine.pixelate(bitmap, blockSize.toIntOrNull() ?: 12)
                ImageResult(out, ImageEngine.encode(out, format), "pixelated." + format.extension, format.mime)
            }
            "image-blur" -> {
                val out = ImageEngine.boxBlur(bitmap, blurRadius.toIntOrNull() ?: 12)
                ImageResult(out, ImageEngine.encode(out, format), "blurred." + format.extension, format.mime)
            }
            "image-sharpen" -> {
                val out = ImageEngine.sharpen(bitmap, (sharpenStrength.toFloatOrNull() ?: 0.8f).coerceIn(0.1f, 3f))
                ImageResult(out, ImageEngine.encode(out, format), "sharpened." + format.extension, format.mime)
            }
            "image-meme" -> {
                val out = ImageComposeEngine.meme(bitmap, memeTop, memeBottom)
                ImageResult(out, ImageEngine.encode(out, ImageFormat.PNG), "meme.png", ImageFormat.PNG.mime)
            }
            "image-bg-remove" -> {
                val out = ImageComposeEngine.removeSolidBackground(bitmap, tolerance.toIntOrNull() ?: 32)
                ImageResult(out, ImageEngine.encode(out, ImageFormat.PNG), "background-removed.png", ImageFormat.PNG.mime)
            }
            else -> throw IllegalArgumentException("Unsupported image tool")
        }
    }
}

@Composable
private fun SingleImageTool(
    spec: ToolSpec,
    onBack: () -> Unit,
    viewModel: ToolViewModel,
    options: @Composable () -> Unit,
    process: suspend (Bitmap) -> ImageResult
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exporter = rememberExporter(spec.id, viewModel)
    var pickedName by remember { mutableStateOf<String?>(null) }
    var source by remember { mutableStateOf<Bitmap?>(null) }
    var sourceBytes by remember { mutableStateOf<Long>(0) }
    var sourceInfo by remember { mutableStateOf<String>("") }
    var result by remember { mutableStateOf<ImageResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val name = FileIo.displayName(context.contentResolver, uri)
                    sourceBytes = FileIo.sizeOf(context.contentResolver, uri) ?: 0L
                    val bitmap = withContext(Dispatchers.IO) { ImageEngine.decode(context.contentResolver, uri) }
                        ?: error("Could not decode that image")
                    source?.recycle()
                    source = bitmap
                    pickedName = name
                    sourceInfo = bitmap.width.toString() + " x " + bitmap.height
                    result = null
                    error = null
                } catch (e: Exception) {
                    error = e.message ?: "Could not read image"
                }
            }
        }
    }

    ToolPage(spec, onBack, viewModel) {
        PickerCard(
            label = "Pick an image",
            hint = if (pickedName == null) "PNG, JPEG, WebP" else sourceInfo + " - " + formatSize(sourceBytes),
            pickedName = pickedName
        ) { picker.launch(arrayOf("image/*")) }
        Spacer(Modifier.height(10.dp))
        source?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Spacer(Modifier.height(12.dp))
        }
        options()
        Spacer(Modifier.height(8.dp))
        RunButton("Process image", source != null, running) {
            val input = source ?: return@RunButton
            running = true
            error = null
            scope.launch {
                try {
                    val output = withContext(Dispatchers.Default) { process(input) }
                    result = output
                    viewModel.record(spec.id, true, output.name + " - " + formatSize(output.bytes.size.toLong()))
                } catch (e: Exception) {
                    error = e.message ?: "Processing failed"
                    viewModel.record(spec.id, false, e.message ?: "Processing failed")
                } finally {
                    running = false
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        error?.let { ErrorBanner(it) }
        result?.let { output ->
            SectionTitle("Result")
            val preview = output.preview
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = "Result",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Output: " + formatSize(output.bytes.size.toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (sourceBytes > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "(input " + formatSize(sourceBytes) + ")",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutputActions(
                canCopy = false,
                onCopy = {},
                onSave = { exporter.save(output.name, output.mime, output.bytes) },
                onShare = { exporter.share(output.name, output.mime, output.bytes) },
                onReset = {
                    result = null
                    source?.recycle()
                    source = null
                    pickedName = null
                    error = null
                }
            )
        }
    }
}
