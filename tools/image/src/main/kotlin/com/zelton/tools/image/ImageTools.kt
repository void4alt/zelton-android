package com.zelton.tools.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.exifinterface.media.ExifInterface
import com.zelton.core.io.SafFileHelper
import com.zelton.core.media.CaptionBoxRenderer
import com.zelton.core.rust.ZeltonNativeBridge
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import java.util.Locale
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

object ImageDescriptors {
    val compress = ToolDefinition(
        id = "image_compress",
        name = "Image Compressor",
        shortDescription = "Compress JPEG or WebP images locally with quality slider & byte delta",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "compress", "optimize", "jpeg", "webp"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 1,
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("format", "Output Format", listOf("JPEG", "WEBP"), "JPEG"),
            ToolOption.SliderOption("quality", "Quality", 10f, 100f, 5f, 75f, "%")
        ),
        actionLabel = "Compress Images",
        supportsBatch = true
    )

    val convert = ToolDefinition(
        id = "image_convert",
        name = "Image Converter",
        shortDescription = "Batch convert images between JPEG, PNG and WebP formats on-device",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "convert", "png", "jpg", "webp", "batch"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 2,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp", "bmp"),
        options = listOf(
            ToolOption.SelectOption("format", "Target Format", listOf("PNG", "JPEG", "WEBP"), "PNG"),
            ToolOption.SliderOption("quality", "Quality (JPEG/WEBP)", 20f, 100f, 5f, 90f, "%")
        ),
        actionLabel = "Convert Images",
        supportsBatch = true
    )

    val resize = ToolDefinition(
        id = "image_resize",
        name = "Image Resizer",
        shortDescription = "Batch resize image dimensions with optional aspect-ratio lock",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "resize", "scale", "dimensions", "batch"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 9,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.TextOption("width", "Target Width (px)", "1080", "1080"),
            ToolOption.TextOption("height", "Target Height (px, blank = auto)", "Auto", ""),
            ToolOption.ToggleOption("keepAspect", "Preserve aspect ratio", true)
        ),
        actionLabel = "Resize Images",
        supportsBatch = true
    )

    val crop = ToolDefinition(
        id = "image_crop",
        name = "Image Cropper",
        shortDescription = "Crop images by aspect ratio preset (1:1, 4:3, 16:9) or inset %",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "crop", "aspect"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 15,
        specialUiKey = "image_crop_studio",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("ratio", "Aspect Preset", listOf("1:1 Square", "4:3", "16:9", "Center Inset"), "1:1 Square"),
            ToolOption.SliderOption("insetPct", "Inset % (when Center Inset)", 0f, 40f, 2f, 10f, "%")
        ),
        actionLabel = "Crop Image"
    )

    val rotate = ToolDefinition(
        id = "image_rotate",
        name = "Image Rotator",
        shortDescription = "Rotate images 90°, 180°, 270° or any custom angle",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "rotate", "angle"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 20,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("angle", "Angle", listOf("90°", "180°", "270°", "45°"), "90°")
        ),
        actionLabel = "Rotate Image"
    )

    val flip = ToolDefinition(
        id = "image_flip",
        name = "Image Flipper",
        shortDescription = "Mirror images horizontally, vertically or both",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "flip", "mirror"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 24,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("direction", "Direction", listOf("Horizontal", "Vertical", "Both"), "Horizontal")
        ),
        actionLabel = "Flip Image"
    )

    val filters = ToolDefinition(
        id = "image_filters",
        name = "Image Filters",
        shortDescription = "Adjust brightness, contrast and saturation locally",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "filter", "brightness", "contrast", "saturation"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 22,
        specialUiKey = "image_filters_studio",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SliderOption("brightness", "Brightness", -100f, 100f, 5f, 0f),
            ToolOption.SliderOption("contrast", "Contrast", 0.5f, 2.0f, 0.1f, 1.0f),
            ToolOption.SliderOption("saturation", "Saturation", 0f, 2.0f, 0.1f, 1.2f)
        ),
        actionLabel = "Apply Filters"
    )

    val grayscale = ToolDefinition(
        id = "image_grayscale",
        name = "Grayscale Converter",
        shortDescription = "Convert color images to monochrome grayscale",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "grayscale", "bw"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 26,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        actionLabel = "Convert to Grayscale"
    )

    val sepia = ToolDefinition(
        id = "image_sepia",
        name = "Sepia Filter",
        shortDescription = "Apply a warm vintage sepia tone matrix",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "sepia", "vintage"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 30,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        actionLabel = "Apply Sepia"
    )

    val watermark = ToolDefinition(
        id = "image_watermark",
        name = "Watermark Creator",
        shortDescription = "Overlay custom text watermarks with opacity and placement",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "watermark", "copyright"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 28,
        specialUiKey = "image_watermark_studio",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.TextOption("text", "Watermark Text", "© Zelton", "© Zelton"),
            ToolOption.SelectOption("position", "Position", listOf("Bottom Right", "Center", "Bottom Left"), "Bottom Right"),
            ToolOption.SliderOption("opacity", "Opacity", 15f, 100f, 5f, 55f, "%")
        ),
        actionLabel = "Add Watermark",
        supportsBatch = true
    )

    val metadata = ToolDefinition(
        id = "image_metadata",
        name = "Image Metadata Viewer",
        shortDescription = "Inspect EXIF camera tags or strip metadata for privacy",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "exif", "metadata", "privacy"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.TEXT,
        popularRank = 18,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.ToggleOption("stripExif", "Export metadata-clean copy", false)
        ),
        actionLabel = "Inspect EXIF",
        supportsBatch = true
    )

    val colorExtract = ToolDefinition(
        id = "image_color_extract",
        name = "Color Extractor",
        shortDescription = "Extract dominant HEX and RGB colors from any image",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "color", "extract", "hex"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.TEXT,
        popularRank = 29,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SliderOption("count", "Colors", 3f, 10f, 1f, 6f)
        ),
        actionLabel = "Extract Colors"
    )

    val palette = ToolDefinition(
        id = "image_palette",
        name = "Palette Generator",
        shortDescription = "Generate a visual 5-color swatch card PNG from an image",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "palette", "swatch"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 31,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        actionLabel = "Generate Palette"
    )

    val pixelate = ToolDefinition(
        id = "image_pixelate",
        name = "Image Pixelator",
        shortDescription = "Pixelate images or redact sensitive regions cleanly",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "pixelate", "mosaic", "redact"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 32,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SliderOption("block", "Block Size", 4f, 64f, 4f, 16f, " px")
        ),
        actionLabel = "Pixelate Image"
    )

    val blur = ToolDefinition(
        id = "image_blur",
        name = "Image Blur",
        shortDescription = "Apply smooth box blur with adjustable radius",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "blur", "soften"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 33,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SliderOption("radius", "Blur Radius", 2f, 20f, 1f, 6f, " px")
        ),
        actionLabel = "Blur Image"
    )

    val sharpen = ToolDefinition(
        id = "image_sharpen",
        name = "Image Sharpen",
        shortDescription = "Enhance edges and crispness with a 3×3 convolution kernel",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "sharpen", "crisp"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 35,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SliderOption("amount", "Strength", 0.3f, 2.0f, 0.1f, 0.8f)
        ),
        actionLabel = "Sharpen Image"
    )

    val meme = ToolDefinition(
        id = "image_meme",
        name = "Meme Generator",
        shortDescription = "Add White/Dark caption boxes or classic outlined meme text to images",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "meme", "caption", "text", "white box"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 12,
        specialUiKey = "image_meme_studio",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("styleMode", "Meme Style", listOf("White Caption Box", "Classic Meme"), "White Caption Box"),
            ToolOption.SelectOption("boxPosition", "Caption Position", listOf("Top", "Bottom"), "Top"),
            ToolOption.SelectOption("boxTheme", "Caption Theme", listOf("White", "Dark"), "White"),
            ToolOption.SelectOption("boxFontSize", "Font Size", listOf("Small", "Medium", "Large"), "Medium"),
            ToolOption.SelectOption("boxAlign", "Alignment", listOf("Center", "Left"), "Center"),
            ToolOption.TextOption("topText", "Top / Box Caption", "WHEN THE BUILD PASSES", "WHEN THE BUILD PASSES"),
            ToolOption.TextOption("bottomText", "Bottom Text (Classic / Optional)", "", "")
        ),
        actionLabel = "Create Meme"
    )

    val imageToGif = ToolDefinition(
        id = "image_to_gif",
        name = "Image to GIF",
        shortDescription = "Combine 2–50 images into an animated GIF with fit modes, boomerang & caption box",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "gif", "slideshow", "animate", "boomerang", "meme"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 7,
        addedOrder = 201,
        specialUiKey = "image_to_gif_studio",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SliderOption("fps", "FPS", 1f, 20f, 1f, 4f, " fps"),
            ToolOption.TextOption("delayMs", "Frame Delay (ms, optional)", "250", ""),
            ToolOption.SelectOption("fitMode", "Aspect Fit", listOf("Contain White", "Contain Black", "Center Crop", "Match First"), "Contain White"),
            ToolOption.SelectOption("widthPx", "GIF Width", listOf("240 px", "360 px", "480 px", "640 px"), "480 px"),
            ToolOption.SelectOption("loopMode", "Loop Mode", listOf("Infinite", "Play Once", "Boomerang"), "Infinite"),
            ToolOption.ToggleOption("dither", "Floyd-Steinberg Dithering", true),
            ToolOption.ToggleOption("captionEnabled", "Add Caption Box", false),
            ToolOption.TextOption("captionText", "Caption Text", "", ""),
            ToolOption.SelectOption("captionPosition", "Caption Position", listOf("Top", "Bottom"), "Top"),
            ToolOption.SelectOption("captionTheme", "Caption Theme", listOf("White", "Dark"), "White"),
            ToolOption.SelectOption("captionSize", "Caption Size", listOf("Small", "Medium", "Large"), "Medium"),
            ToolOption.SelectOption("captionAlign", "Caption Alignment", listOf("Center", "Left"), "Center")
        ),
        actionLabel = "Create GIF"
    )

    val stitch = ToolDefinition(
        id = "image_stitch",
        name = "Screenshot Stitcher",
        shortDescription = "Combine multiple screenshots vertically or side by side",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "stitch", "combine", "screenshot"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 21,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("direction", "Layout", listOf("Vertical", "Horizontal"), "Vertical")
        ),
        actionLabel = "Stitch Images"
    )

    val contactSheet = ToolDefinition(
        id = "image_contact_sheet",
        name = "Contact Sheet Generator",
        shortDescription = "Arrange multiple images into a uniform thumbnail grid PNG",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "grid", "contact sheet", "collage"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 40,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SliderOption("columns", "Columns", 2f, 5f, 1f, 3f)
        ),
        actionLabel = "Build Contact Sheet"
    )

    val imageToPdf = ToolDefinition(
        id = "image_to_pdf",
        name = "Image-to-PDF",
        shortDescription = "Convert one or more images into a multi-page PDF document",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "pdf", "convert"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.PDF,
        popularRank = 8,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        actionLabel = "Create PDF"
    )

    val bgRemove = ToolDefinition(
        id = "image_bg_remove",
        name = "Background Removal",
        shortDescription = "Remove solid, white or green-screen backgrounds into transparent PNG",
        category = ToolCategory.IMAGE,
        tags = listOf("image", "background", "transparent", "png"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 16,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("mode", "Background Target", listOf("Auto Corner", "White", "Green Screen"), "Auto Corner"),
            ToolOption.SliderOption("tolerance", "Color Tolerance", 10f, 120f, 5f, 45f)
        ),
        actionLabel = "Remove Background"
    )

    val handwritingPreview = ToolDefinition(
        id = "image_handwriting_preview",
        name = "Handwriting Font Previewer",
        shortDescription = "Render notes in cursive/serif/monospace styles on lined or cream paper PNG",
        category = ToolCategory.IMAGE,
        tags = listOf("handwriting", "font", "notes", "paper", "design"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.IMAGE,
        popularRank = 27,
        addedOrder = 157,
        specialUiKey = "image_studio_pro",
        sampleInput = "Physics Notes — Ch. 4\nWork Done = F · d · cos(theta)\nAlways verify SI units before substituting!",
        options = listOf(
            ToolOption.SelectOption("style", "Script Style", listOf("Cursive Script", "Classic Serif", "Clean Sans", "Monospace Lab"), "Cursive Script"),
            ToolOption.SelectOption("paper", "Paper Background", listOf("Ruled Notebook", "Cream Parchment", "Grid Paper", "Plain White"), "Ruled Notebook"),
            ToolOption.SelectOption("ink", "Ink Color", listOf("Blue Pen", "Black Ink", "Sepia Ink"), "Blue Pen")
        ),
        actionLabel = "Render Handwriting PNG"
    )

    val signatureCreator = ToolDefinition(
        id = "image_signature_creator",
        name = "Signature Creator",
        shortDescription = "Draw a crisp digital signature on canvas and export transparent PNG or SVG",
        category = ToolCategory.IMAGE,
        tags = listOf("signature", "sign", "draw", "transparent", "png"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 13,
        addedOrder = 158,
        specialUiKey = "signature_pad",
        options = listOf(
            ToolOption.TextOption("typedName", "Fallback Text Signature (if canvas empty)", "A. Kulkarni", "A. Kulkarni"),
            ToolOption.SelectOption("ink", "Ink Color", listOf("Black", "Navy Blue", "Honey Amber"), "Black")
        ),
        actionLabel = "Export Signature PNG"
    )

    val idPhoto = ToolDefinition(
        id = "image_id_photo",
        name = "ID Photo Maker",
        shortDescription = "Crop & format ID photos (35×45mm, College ID, Admit Card) at 300 DPI",
        category = ToolCategory.IMAGE,
        tags = listOf("id photo", "student", "admit card", "300dpi", "crop"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 19,
        addedOrder = 159,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("preset", "ID Size Preset", listOf("35×45 mm (413×531 px)", "25×35 mm (295×413 px)", "1×1 in Square (300×300 px)"), "35×45 mm (413×531 px)"),
            ToolOption.SelectOption("bg", "Border / Backdrop", listOf("White", "Light Blue", "Light Gray"), "White")
        ),
        actionLabel = "Create ID Photo"
    )

    val passportPhoto = ToolDefinition(
        id = "image_passport_photo",
        name = "Passport Photo Resizer",
        shortDescription = "Generate US (2×2 in), India/Schengen/UK (35×45 mm) passport photos & 4×6 print sheets",
        category = ToolCategory.IMAGE,
        tags = listOf("passport", "visa", "photo", "2x2", "35x45"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 14,
        addedOrder = 160,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("standard", "Country Standard", listOf("US 2×2 in (600×600 px)", "India / UK / EU 35×45 mm (413×531 px)", "China 33×48 mm (390×567 px)"), "India / UK / EU 35×45 mm (413×531 px)"),
            ToolOption.ToggleOption("printSheet", "Also generate 4×6 inch printable sheet", true)
        ),
        actionLabel = "Generate Passport Photo"
    )

    val dpiCalc = ToolDefinition(
        id = "image_dpi_calc",
        name = "Image DPI Calculator",
        shortDescription = "Compute print dimensions from pixels & DPI, or required pixels for print size",
        category = ToolCategory.IMAGE,
        tags = listOf("dpi", "ppi", "print", "resolution", "inches"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 34,
        addedOrder = 161,
        specialUiKey = "image_studio_pro",
        options = listOf(
            ToolOption.TextOption("widthPx", "Image Width (px)", "2400", "2400"),
            ToolOption.TextOption("heightPx", "Image Height (px)", "3000", "3000"),
            ToolOption.TextOption("dpi", "Target Print DPI", "300", "300")
        ),
        actionLabel = "Calculate Print Size"
    )

    val aspectRatio = ToolDefinition(
        id = "image_aspect_ratio",
        name = "Image Aspect Ratio Calculator",
        shortDescription = "Reduce dimensions to exact aspect ratio and compute scaled width/height",
        category = ToolCategory.IMAGE,
        tags = listOf("aspect ratio", "16:9", "resolution", "scale"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 37,
        addedOrder = 162,
        specialUiKey = "image_studio_pro",
        options = listOf(
            ToolOption.TextOption("width", "Width", "1920", "1920"),
            ToolOption.TextOption("height", "Height", "1080", "1080"),
            ToolOption.TextOption("newWidth", "Scale to Target Width (optional)", "1280", "1280")
        ),
        actionLabel = "Calculate Ratio"
    )

    val faviconGen = ToolDefinition(
        id = "image_favicon_gen",
        name = "Favicon Generator",
        shortDescription = "Generate 16, 32, 48, 180 & 192px web favicons + ICO file from any logo image",
        category = ToolCategory.IMAGE,
        tags = listOf("favicon", "ico", "web", "icon", "bundle"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 23,
        addedOrder = 163,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("png", "jpg", "jpeg", "webp"),
        actionLabel = "Generate Favicons",
        supportsBatch = true
    )

    val appIconGen = ToolDefinition(
        id = "image_app_icon_gen",
        name = "App Icon Generator",
        shortDescription = "Generate Android mdpi..xxxhdpi & Play Store 512px icon PNGs in one bundle",
        category = ToolCategory.IMAGE,
        tags = listOf("app icon", "android", "mipmap", "512px", "launcher"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 25,
        addedOrder = 164,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("png", "jpg", "jpeg", "webp"),
        options = listOf(
            ToolOption.ToggleOption("rounded", "Apply rounded icon mask", false)
        ),
        actionLabel = "Generate App Icons",
        supportsBatch = true
    )

    val socialResizer = ToolDefinition(
        id = "image_social_resizer",
        name = "Social Media Post Resizer",
        shortDescription = "Resize images for Instagram, YouTube Thumbnail, LinkedIn & X with fit or crop",
        category = ToolCategory.IMAGE,
        tags = listOf("social", "instagram", "youtube", "thumbnail", "resize"),
        inputType = ToolInputType.IMAGE,
        outputType = ToolOutputType.IMAGE,
        popularRank = 17,
        addedOrder = 165,
        specialUiKey = "image_studio_pro",
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        options = listOf(
            ToolOption.SelectOption("preset", "Platform Preset", listOf("Instagram Square (1080×1080)", "Instagram Portrait (1080×1350)", "Instagram Story / Reel (1080×1920)", "YouTube Thumbnail (1280×720)", "LinkedIn Link (1200×627)", "X / Twitter Post (1600×900)"), "YouTube Thumbnail (1280×720)"),
            ToolOption.SelectOption("fitMode", "Fit Mode", listOf("Center Crop (Fill)", "Fit with Padding"), "Center Crop (Fill)")
        ),
        actionLabel = "Resize for Social"
    )

    val certificateGen = ToolDefinition(
        id = "image_certificate_gen",
        name = "Certificate Generator",
        shortDescription = "Generate an elegant landscape achievement certificate in PDF & PNG locally",
        category = ToolCategory.IMAGE,
        tags = listOf("certificate", "award", "student", "pdf", "design"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 29,
        addedOrder = 166,
        specialUiKey = "image_studio_pro",
        options = listOf(
            ToolOption.TextOption("recipient", "Recipient Name", "Aarav Kulkarni", "Aarav Kulkarni"),
            ToolOption.TextOption("title", "Certificate Title", "Certificate of Achievement", "Certificate of Achievement"),
            ToolOption.TextOption("reason", "Awarded For", "Completing Kotlin & Android Studio Workshop", "Completing the Kotlin & Mobile Engineering Workshop"),
            ToolOption.TextOption("issuer", "Issuer / Organization", "Zelton Academy", "Zelton Academy"),
            ToolOption.TextOption("date", "Date", "2026-12-21", "2026-12-21")
        ),
        actionLabel = "Generate Certificate"
    )

    val all = listOf(
        compress, convert, resize, crop, rotate, flip, filters, grayscale, sepia,
        watermark, metadata, colorExtract, palette, pixelate, blur, sharpen,
        meme, imageToGif, stitch, contactSheet, imageToPdf, bgRemove,
        handwritingPreview, signatureCreator, idPhoto, passportPhoto, dpiCalc,
        aspectRatio, faviconGen, appIconGen, socialResizer, certificateGen
    )
}

private inline fun runImageTool(block: () -> ToolExecutionResult): ToolExecutionResult =
    try {
        block()
    } catch (c: CancellationException) {
        throw c
    } catch (_: OutOfMemoryError) {
        ToolExecutionResult.Error("Image is too large to process in memory")
    } catch (e: Exception) {
        ToolExecutionResult.Error(e.message ?: "Image processing failed")
    }

class ImageCompressTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.compress
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.isEmpty()) return@runImageTool ToolExecutionResult.Error("Select an image first")
        val format = request.optionString("format", "JPEG")
        val quality = request.optionInt("quality", 75)
        if (request.inputUris.size == 1) {
            val uri = request.inputUris.first()
            val (bmp, origBytes) = ImageEngine.decodeSafely(saf, uri)
            val out: GeneratedFile
            val dims: String
            try {
                out = ImageEngine.saveBitmap(saf, bmp, "compressed", format, quality)
                dims = "${bmp.width}×${bmp.height}"
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
            val savedPct = if (origBytes > 0) ((origBytes - out.sizeBytes) * 100.0 / origBytes).roundToInt() else 0
            return@runImageTool ToolExecutionResult.FileOutput(
                files = listOf(out),
                stats = listOf(
                    StatItem("Dimensions", dims),
                    StatItem("Original", SafFileHelper.formatBytes(origBytes)),
                    StatItem("Compressed", "${SafFileHelper.formatBytes(out.sizeBytes)} (${savedPct}% saved)")
                ),
                message = "Compressed to ${format.uppercase(Locale.ROOT)}"
            )
        }
        val outputs = mutableListOf<GeneratedFile>()
        var totalOrig = 0L
        var totalOut = 0L
        request.inputUris.forEachIndexed { idx, uri ->
            currentCoroutineContext().ensureActive()
            onProgress(idx.toFloat() / request.inputUris.size, "Compressing ${idx + 1}/${request.inputUris.size}…")
            val (bmp, origBytes) = ImageEngine.decodeSafely(saf, uri)
            try {
                val base = saf.inspectUri(uri).displayName.substringBeforeLast('.').ifBlank { "compressed_${idx + 1}" }
                val out = ImageEngine.saveBitmap(saf, bmp, "${base}_compressed", format, quality)
                outputs.add(out)
                totalOrig += origBytes
                totalOut += out.sizeBytes
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
        val savedPct = if (totalOrig > 0) ((totalOrig - totalOut) * 100.0 / totalOrig).roundToInt() else 0
        ToolExecutionResult.FileOutput(
            files = outputs,
            stats = listOf(
                StatItem("Files", outputs.size.toString()),
                StatItem("Original", SafFileHelper.formatBytes(totalOrig)),
                StatItem("Compressed", "${SafFileHelper.formatBytes(totalOut)} (${savedPct}% saved)")
            ),
            message = "Compressed ${outputs.size} images to ${format.uppercase(Locale.ROOT)}"
        )
    }
}

class ImageConvertTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.convert
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.isEmpty()) return@runImageTool ToolExecutionResult.Error("Select one or more images first")
        val format = request.optionString("format", "PNG")
        val quality = request.optionInt("quality", 90)
        val outputs = mutableListOf<GeneratedFile>()
        request.inputUris.forEachIndexed { idx, uri ->
            onProgress(idx.toFloat() / request.inputUris.size, "Converting ${idx + 1}/${request.inputUris.size}…")
            val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
            try {
                val base = saf.inspectUri(uri).displayName.substringBeforeLast('.').ifBlank { "converted_${idx + 1}" }
                outputs.add(ImageEngine.saveBitmap(saf, bmp, base, format, quality))
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
        ToolExecutionResult.FileOutput(
            files = outputs,
            stats = listOf(StatItem("Files", outputs.size.toString()), StatItem("Format", format)),
            message = "Converted ${outputs.size} image(s) to $format"
        )
    }
}

class ImageResizeTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.resize
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.isEmpty()) return@runImageTool ToolExecutionResult.Error("Select one or more images first")
        val rawWidth = request.optionString("width", "1080").trim()
        val parsedW = rawWidth.toIntOrNull() ?: return@runImageTool ToolExecutionResult.Error("Enter valid width")
        if (parsedW !in 1..8192) {
            return@runImageTool ToolExecutionResult.Error("Width must be between 1 and 8192")
        }
        val keepAspect = request.optionBoolean("keepAspect", true)
        val rawHeightStr = request.optionString("height", "").trim()
        val parsedH = if (!keepAspect && rawHeightStr.isNotEmpty()) {
            val h = rawHeightStr.toIntOrNull() ?: return@runImageTool ToolExecutionResult.Error("Enter valid height")
            if (h !in 1..8192) return@runImageTool ToolExecutionResult.Error("Height must be between 1 and 8192")
            h
        } else {
            null
        }
        val outputs = mutableListOf<GeneratedFile>()
        var lastTargetH = parsedW
        request.inputUris.forEachIndexed { idx, uri ->
            onProgress(idx.toFloat() / request.inputUris.size, "Resizing ${idx + 1}/${request.inputUris.size}…")
            val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
            var scaled: Bitmap? = null
            try {
                val targetH = parsedH ?: ((parsedW.toDouble() / bmp.width) * bmp.height).roundToInt().coerceIn(1, 8192)
                lastTargetH = targetH
                scaled = Bitmap.createScaledBitmap(bmp, parsedW, targetH, true)
                val base = saf.inspectUri(uri).displayName.substringBeforeLast('.').ifBlank { "resized_${idx + 1}" }
                outputs.add(ImageEngine.saveBitmap(saf, scaled, "${base}_${parsedW}x${targetH}", "PNG", 100))
            } finally {
                if (scaled != null && scaled !== bmp && !scaled.isRecycled) scaled.recycle()
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
        ToolExecutionResult.FileOutput(
            files = outputs,
            stats = listOf(StatItem("Files", outputs.size.toString()), StatItem("New Size", "${parsedW}×${lastTargetH}")),
            message = if (outputs.size == 1) "Resized to ${parsedW}×${lastTargetH}" else "Resized ${outputs.size} images"
        )
    }
}

class ImageCropTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.crop
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var cropped: Bitmap? = null
        try {
            val ratio = request.optionString("ratio", "1:1 Square")
            val inset = request.optionInt("insetPct", 10).coerceIn(0, 45)
            val (rawCropW, rawCropH) = when (ratio) {
                "1:1 Square" -> {
                    val s = minOf(bmp.width, bmp.height)
                    s to s
                }
                "4:3" -> fitAspect(bmp.width, bmp.height, 4.0 / 3.0)
                "16:9" -> fitAspect(bmp.width, bmp.height, 16.0 / 9.0)
                else -> {
                    val factor = (100 - 2 * inset) / 100.0
                    (bmp.width * factor).roundToInt().coerceAtLeast(1) to (bmp.height * factor).roundToInt().coerceAtLeast(1)
                }
            }
            val cropW = rawCropW.coerceIn(1, bmp.width)
            val cropH = rawCropH.coerceIn(1, bmp.height)
            val x = ((bmp.width - cropW) / 2).coerceIn(0, bmp.width - cropW)
            val y = ((bmp.height - cropH) / 2).coerceIn(0, bmp.height - cropH)
            cropped = Bitmap.createBitmap(bmp, x, y, cropW, cropH)
            val out = ImageEngine.saveBitmap(saf, cropped, "cropped", "PNG", 100)
            ToolExecutionResult.FileOutput(
                files = listOf(out),
                stats = listOf(StatItem("Cropped", "${cropW}×${cropH}")),
                message = "Cropped ($ratio)"
            )
        } finally {
            if (cropped != null && cropped !== bmp && !cropped.isRecycled) cropped.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    private fun fitAspect(w: Int, h: Int, target: Double): Pair<Int, Int> {
        val cur = w.toDouble() / h
        return if (cur > target) (h * target).roundToInt().coerceIn(1, w) to h
        else w to (w / target).roundToInt().coerceIn(1, h)
    }
}

class ImageRotateTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.rotate
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val degStr = request.optionString("angle", "90°").removeSuffix("°").trim()
        val deg = if (degStr.isEmpty()) 90f else {
            degStr.toFloatOrNull()?.takeIf { it.isFinite() }
                ?: return@runImageTool ToolExecutionResult.Error("Invalid rotation angle")
        }
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var rotated: Bitmap? = null
        try {
            rotated = ImageEngine.rotateBitmap(bmp, deg)
            val out = ImageEngine.saveBitmap(saf, rotated, "rotated", "PNG", 100)
            ToolExecutionResult.FileOutput(listOf(out), message = "Rotated ${deg.roundToInt()}°")
        } finally {
            if (rotated != null && rotated !== bmp && !rotated.isRecycled) rotated.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class ImageFlipTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.flip
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val dir = request.optionString("direction", "Horizontal")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var flipped: Bitmap? = null
        try {
            flipped = ImageEngine.flipBitmap(bmp, dir == "Horizontal" || dir == "Both", dir == "Vertical" || dir == "Both")
            val out = ImageEngine.saveBitmap(saf, flipped, "flipped", "PNG", 100)
            ToolExecutionResult.FileOutput(listOf(out), message = "Flipped $dir")
        } finally {
            if (flipped != null && flipped !== bmp && !flipped.isRecycled) flipped.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class ImageFiltersTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.filters
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val brightness = request.optionFloat("brightness", 0f).takeIf { it.isFinite() } ?: 0f
        val contrast = request.optionFloat("contrast", 1f).takeIf { it.isFinite() } ?: 1f
        val saturation = request.optionFloat("saturation", 1.2f).takeIf { it.isFinite() } ?: 1.2f
        val cm = ImageEngine.adjustBcs(brightness, contrast, saturation)
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var filtered: Bitmap? = null
        try {
            filtered = ImageEngine.applyColorMatrix(bmp, cm)
            val out = ImageEngine.saveBitmap(saf, filtered, "filtered", "JPEG", 92)
            ToolExecutionResult.FileOutput(listOf(out), message = "Filters applied")
        } finally {
            if (filtered != null && !filtered.isRecycled) filtered.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class GrayscaleTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.grayscale
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var gray: Bitmap? = null
        try {
            gray = applyNativePixelFilter(bmp, mode = 0)
                ?: ImageEngine.applyColorMatrix(bmp, ColorMatrix().apply { setSaturation(0f) })
            val out = ImageEngine.saveBitmap(saf, gray, "grayscale", "JPEG", 92)
            ToolExecutionResult.FileOutput(listOf(out), message = "Converted to grayscale")
        } finally {
            if (gray != null && !gray.isRecycled) gray.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class SepiaTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.sepia
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var sepia: Bitmap? = null
        try {
            sepia = applyNativePixelFilter(bmp, mode = 1)
                ?: ImageEngine.applyColorMatrix(bmp, ImageEngine.sepiaMatrix())
            val out = ImageEngine.saveBitmap(saf, sepia, "sepia", "JPEG", 92)
            ToolExecutionResult.FileOutput(listOf(out), message = "Sepia filter applied")
        } finally {
            if (sepia != null && !sepia.isRecycled) sepia.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class WatermarkTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.watermark
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.isEmpty()) return@runImageTool ToolExecutionResult.Error("Select an image first")
        val text = request.optionString("text", "© Zelton")
        if (text.isBlank()) return@runImageTool ToolExecutionResult.Error("Enter watermark text")
        val position = request.optionString("position", "Bottom Right")
        val opacityPct = request.optionInt("opacity", 55)
        val outputs = mutableListOf<GeneratedFile>()
        request.inputUris.forEachIndexed { idx, uri ->
            currentCoroutineContext().ensureActive()
            onProgress(idx.toFloat() / request.inputUris.size, "Watermarking ${idx + 1}/${request.inputUris.size}…")
            val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
            var outBmp: Bitmap? = null
            try {
                outBmp = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    ?: return@runImageTool ToolExecutionResult.Error("Unable to copy image for watermarking")
                val canvas = Canvas(outBmp)
                val alpha = (opacityPct * 255 / 100).coerceIn(10, 255)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    this.alpha = alpha
                    textSize = (outBmp.width * 0.05f).coerceAtLeast(24f)
                    typeface = Typeface.DEFAULT_BOLD
                    setShadowLayer(4f, 2f, 2f, Color.argb(alpha, 0, 0, 0))
                }
                val bounds = Rect()
                paint.getTextBounds(text, 0, text.length, bounds)
                val pad = outBmp.width * 0.04f
                val (x, y) = when (position) {
                    "Center" -> (outBmp.width - bounds.width()) / 2f to (outBmp.height + bounds.height()) / 2f
                    "Bottom Left" -> pad to outBmp.height - pad
                    else -> (outBmp.width - bounds.width() - pad) to (outBmp.height - pad)
                }
                canvas.drawText(text, x, y, paint)
                val base = if (request.inputUris.size == 1) "watermarked" else {
                    saf.inspectUri(uri).displayName.substringBeforeLast('.').ifBlank { "img_${idx + 1}" } + "_watermarked"
                }
                outputs.add(ImageEngine.saveBitmap(saf, outBmp, base, "PNG", 100))
            } finally {
                if (outBmp != null && !outBmp.isRecycled) outBmp.recycle()
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
        ToolExecutionResult.FileOutput(
            files = outputs,
            stats = listOf(StatItem("Images", outputs.size.toString())),
            message = if (outputs.size == 1) "Watermark applied" else "Watermarked ${outputs.size} images"
        )
    }
}

class ImageMetadataTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.metadata
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.isEmpty()) return@runImageTool ToolExecutionResult.Error("Select an image first")
        val stripExif = request.optionBoolean("stripExif", false)
        val tags = listOf(
            ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL, ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_IMAGE_WIDTH, ExifInterface.TAG_IMAGE_LENGTH,
            ExifInterface.TAG_ORIENTATION, ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_EXPOSURE_TIME, ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_FOCAL_LENGTH, ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_GPS_LONGITUDE
        )
        val reports = mutableListOf<String>()
        val cleanedFiles = mutableListOf<GeneratedFile>()
        var totalTags = 0
        request.inputUris.forEachIndexed { idx, uri ->
            currentCoroutineContext().ensureActive()
            val temp = saf.copyUriToTempFile(uri, "exif_")
            try {
                if (temp.length() == 0L) {
                    return@runImageTool ToolExecutionResult.Error("Image file is empty (0 bytes)")
                }
                val exif = ExifInterface(temp)
                val lines = tags.mapNotNull { tag -> exif.getAttribute(tag)?.let { "$tag: $it" } }
                totalTags += lines.size
                if (stripExif) {
                    val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
                    val out = try {
                        val base = if (request.inputUris.size == 1) "exif_stripped" else {
                            saf.inspectUri(uri).displayName.substringBeforeLast('.').ifBlank { "img_${idx + 1}" } + "_clean"
                        }
                        ImageEngine.saveBitmap(saf, bmp, base, "JPEG", 95)
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                    cleanedFiles.add(out)
                } else {
                    val body = if (lines.isEmpty()) "No EXIF metadata tags present." else lines.joinToString("\n")
                    if (request.inputUris.size == 1) {
                        reports.add(body)
                    } else {
                        val name = saf.inspectUri(uri).displayName
                        reports.add("[$name]\n$body")
                    }
                }
            } finally {
                temp.delete()
            }
        }
        if (stripExif) {
            return@runImageTool ToolExecutionResult.FileOutput(
                files = cleanedFiles,
                stats = listOf(StatItem("Files", cleanedFiles.size.toString()), StatItem("EXIF Tags Found", totalTags.toString())),
                message = if (cleanedFiles.size == 1) "Saved metadata-clean image" else "Saved ${cleanedFiles.size} metadata-clean images"
            )
        }
        ToolExecutionResult.TextOutput(
            text = reports.joinToString("\n\n"),
            stats = listOf(StatItem("Tags", totalTags.toString()), StatItem("Files", request.inputUris.size.toString()))
        )
    }
}

class ColorExtractTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.colorExtract
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, maxDimension = 1024)
        val colors = try {
            val count = request.optionInt("count", 6)
            extractNativeDominantColors(bmp, count)
                ?: ImageEngine.extractDominantColors(bmp, count)
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
        val report = colors.joinToString("\n") { (c, pct) ->
            val hex = String.format(Locale.US, "#%02X%02X%02X", Color.red(c), Color.green(c), Color.blue(c))
            "$hex · rgb(${Color.red(c)}, ${Color.green(c)}, ${Color.blue(c)}) · ${String.format(Locale.US, "%.1f", pct)}%"
        }
        ToolExecutionResult.TextOutput(
            text = report.ifBlank { "No opaque colors detected" },
            stats = listOf(StatItem("Colors", colors.size.toString()))
        )
    }
}

class PaletteGeneratorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.palette
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, maxDimension = 1024)
        val colors = try {
            extractNativeDominantColors(bmp, 5)
                ?: ImageEngine.extractDominantColors(bmp, 5)
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
        if (colors.isEmpty()) return@runImageTool ToolExecutionResult.Error("No colors extracted")
        val swatchW = 200
        val w = swatchW * colors.size
        val h = 280
        val card = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(card)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 26f
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.CENTER
            }
            colors.forEachIndexed { idx, (c, _) ->
                paint.color = c
                canvas.drawRect(idx * swatchW.toFloat(), 0f, (idx + 1) * swatchW.toFloat(), h - 60f, paint)
                paint.color = Color.parseColor("#131720")
                canvas.drawRect(idx * swatchW.toFloat(), h - 60f, (idx + 1) * swatchW.toFloat(), h.toFloat(), paint)
                textPaint.color = Color.WHITE
                val hex = String.format(Locale.US, "#%02X%02X%02X", Color.red(c), Color.green(c), Color.blue(c))
                canvas.drawText(hex, idx * swatchW + swatchW / 2f, h - 22f, textPaint)
            }
            val out = ImageEngine.saveBitmap(saf, card, "palette", "PNG", 100)
            ToolExecutionResult.FileOutput(listOf(out), message = "Generated ${colors.size}-color palette")
        } finally {
            if (!card.isRecycled) card.recycle()
        }
    }
}

class PixelateTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.pixelate
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var outBmp: Bitmap? = null
        try {
            val block = request.optionInt("block", 16).coerceIn(2, 100)
            outBmp = applyNativePixelFilter(bmp, mode = 2, param = block.toFloat())
                ?: ImageEngine.pixelate(bmp, block)
            val out = ImageEngine.saveBitmap(saf, outBmp, "pixelated", "PNG", 100)
            ToolExecutionResult.FileOutput(listOf(out), message = "Pixelated image")
        } finally {
            if (outBmp != null && outBmp !== bmp && !outBmp.isRecycled) outBmp.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class BlurTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.blur
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, maxDimension = 2048)
        var outBmp: Bitmap? = null
        try {
            val radius = request.optionInt("radius", 6)
            outBmp = applyNativePixelFilter(bmp, mode = 3, param = radius.coerceIn(1, 24).toFloat())
                ?: ImageEngine.boxBlur(bmp, radius)
            val out = ImageEngine.saveBitmap(saf, outBmp, "blurred", "JPEG", 92)
            ToolExecutionResult.FileOutput(listOf(out), message = "Blur applied")
        } finally {
            if (outBmp != null && !outBmp.isRecycled) outBmp.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class SharpenTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.sharpen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val amount = request.optionFloat("amount", 0.8f).takeIf { it.isFinite() }?.coerceIn(0f, 5f) ?: 0.8f
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, maxDimension = 2048)
        var outBmp: Bitmap? = null
        try {
            outBmp = applyNativePixelFilter(bmp, mode = 4, param = amount)
                ?: ImageEngine.sharpen(bmp, amount)
            val out = ImageEngine.saveBitmap(saf, outBmp, "sharpened", "JPEG", 94)
            ToolExecutionResult.FileOutput(listOf(out), message = "Image sharpened")
        } finally {
            if (outBmp != null && !outBmp.isRecycled) outBmp.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class MemeGeneratorTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.meme
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val styleMode = request.optionString("styleMode", "White Caption Box")
        val boxPosition = request.optionString("boxPosition", "Top")
        val boxTheme = request.optionString("boxTheme", "White")
        val boxFontSize = request.optionString("boxFontSize", "Medium")
        val boxAlign = request.optionString("boxAlign", "Center")
        val topRaw = request.optionString("topText", "").trim()
        val bottomRaw = request.optionString("bottomText", "").trim()

        val (bmp, _) = ImageEngine.decodeSafely(saf, uri)
        var current: Bitmap = bmp
        try {
            if (styleMode.contains("Classic", ignoreCase = true)) {
                val mutable = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    ?: return@runImageTool ToolExecutionResult.Error("Unable to copy image for meme generation")
                current = mutable
                val canvas = Canvas(mutable)
                val textSize = (mutable.width * 0.08f).coerceAtLeast(28f)
                val maxW = (mutable.width * 0.92f).roundToInt().coerceAtLeast(16)
                val fill = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    this.textSize = textSize
                    typeface = Typeface.DEFAULT_BOLD
                }
                val stroke = TextPaint(fill).apply {
                    color = Color.BLACK
                    style = Paint.Style.STROKE
                    strokeWidth = textSize * 0.14f
                }
                val top = topRaw.uppercase(Locale.ROOT)
                val bottom = bottomRaw.uppercase(Locale.ROOT)
                if (top.isNotEmpty()) {
                    val strokeLayout = StaticLayout.Builder.obtain(top, 0, top.length, stroke, maxW)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
                    val fillLayout = StaticLayout.Builder.obtain(top, 0, top.length, fill, maxW)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
                    canvas.save()
                    canvas.translate(mutable.width * 0.04f, textSize * 0.35f)
                    strokeLayout.draw(canvas)
                    fillLayout.draw(canvas)
                    canvas.restore()
                }
                if (bottom.isNotEmpty()) {
                    val strokeLayout = StaticLayout.Builder.obtain(bottom, 0, bottom.length, stroke, maxW)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
                    val fillLayout = StaticLayout.Builder.obtain(bottom, 0, bottom.length, fill, maxW)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
                    val y = (mutable.height - fillLayout.height - textSize * 0.35f).coerceAtLeast(0f)
                    canvas.save()
                    canvas.translate(mutable.width * 0.04f, y)
                    strokeLayout.draw(canvas)
                    fillLayout.draw(canvas)
                    canvas.restore()
                }
            } else {
                val primary = topRaw.ifEmpty { bottomRaw }
                if (primary.isNotEmpty()) {
                    val stamped = CaptionBoxRenderer.applyCaptionBar(
                        bitmap = current,
                        text = primary,
                        position = boxPosition,
                        theme = boxTheme,
                        fontSize = boxFontSize,
                        align = boxAlign
                    )
                    if (stamped !== current && current !== bmp && !current.isRecycled) current.recycle()
                    current = stamped
                }
                if (topRaw.isNotEmpty() && bottomRaw.isNotEmpty() && bottomRaw != topRaw) {
                    val opposite = if (boxPosition.equals("Bottom", ignoreCase = true)) "Top" else "Bottom"
                    val stamped2 = CaptionBoxRenderer.applyCaptionBar(
                        bitmap = current,
                        text = bottomRaw,
                        position = opposite,
                        theme = boxTheme,
                        fontSize = boxFontSize,
                        align = boxAlign
                    )
                    if (stamped2 !== current && current !== bmp && !current.isRecycled) current.recycle()
                    current = stamped2
                }
            }
            val out = ImageEngine.saveBitmap(saf, current, "meme", "JPEG", 92)
            ToolExecutionResult.FileOutput(listOf(out), message = "Meme created")
        } finally {
            if (current !== bmp && !current.isRecycled) current.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

class ScreenshotStitcherTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.stitch
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.size < 2) return@runImageTool ToolExecutionResult.Error("Select at least 2 images to stitch")
        val perImgMax = (4096 / request.inputUris.size.coerceAtLeast(1)).coerceIn(512, 2048)
        val bitmaps = mutableListOf<Bitmap>()
        var stitched: Bitmap? = null
        try {
            request.inputUris.forEach { uri ->
                currentCoroutineContext().ensureActive()
                bitmaps.add(ImageEngine.decodeSafely(saf, uri, perImgMax).first)
            }
            val vertical = request.optionString("direction", "Vertical") == "Vertical"
            val outWL = if (vertical) bitmaps.maxOf { it.width.toLong() } else bitmaps.sumOf { it.width.toLong() }
            val outHL = if (vertical) bitmaps.sumOf { it.height.toLong() } else bitmaps.maxOf { it.height.toLong() }
            if (outWL > 16384L || outHL > 16384L) {
                return@runImageTool ToolExecutionResult.Error("Combined stitched dimensions (${outWL}×${outHL}) exceed memory limit")
            }
            val outW = outWL.toInt()
            val outH = outHL.toInt()
            stitched = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(stitched)
            canvas.drawColor(Color.BLACK)
            var offset = 0f
            bitmaps.forEach { b ->
                if (vertical) {
                    canvas.drawBitmap(b, 0f, offset, null)
                    offset += b.height
                } else {
                    canvas.drawBitmap(b, offset, 0f, null)
                    offset += b.width
                }
                if (!b.isRecycled) b.recycle()
            }
            val out = ImageEngine.saveBitmap(saf, stitched, "stitched", "PNG", 100)
            ToolExecutionResult.FileOutput(
                files = listOf(out),
                stats = listOf(StatItem("Images", request.inputUris.size.toString()), StatItem("Dimensions", "${outW}×${outH}")),
                message = "Stitched ${request.inputUris.size} images"
            )
        } finally {
            bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            if (stitched != null && !stitched.isRecycled) stitched.recycle()
        }
    }
}

class ContactSheetTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.contactSheet
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.isEmpty()) return@runImageTool ToolExecutionResult.Error("Add one or more images")
        val cols = request.optionInt("columns", 3).coerceIn(2, 6)
        val thumbSize = 360
        val rows = ceil(request.inputUris.size.toDouble() / cols).toInt().coerceAtLeast(1)
        if (rows * thumbSize > 16384) {
            return@runImageTool ToolExecutionResult.Error("Too many images for contact sheet memory limit")
        }
        val sheet = Bitmap.createBitmap(cols * thumbSize, rows * thumbSize, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(sheet)
            canvas.drawColor(Color.parseColor("#0B0D12"))
            request.inputUris.forEachIndexed { idx, uri ->
                currentCoroutineContext().ensureActive()
                val (b, _) = ImageEngine.decodeSafely(saf, uri, 1024)
                var scaled: Bitmap? = null
                try {
                    val r = idx / cols
                    val c = idx % cols
                    scaled = Bitmap.createScaledBitmap(b, thumbSize - 16, thumbSize - 16, true)
                    canvas.drawBitmap(scaled, c * thumbSize + 8f, r * thumbSize + 8f, null)
                } finally {
                    if (scaled != null && scaled !== b && !scaled.isRecycled) scaled.recycle()
                    if (!b.isRecycled) b.recycle()
                }
            }
            val out = ImageEngine.saveBitmap(saf, sheet, "contact_sheet", "JPEG", 92)
            ToolExecutionResult.FileOutput(listOf(out), message = "Generated ${cols}×${rows} contact sheet")
        } finally {
            if (!sheet.isRecycled) sheet.recycle()
        }
    }
}

class ImageToPdfTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = ImageDescriptors.imageToPdf
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        if (request.inputUris.isEmpty()) return@runImageTool ToolExecutionResult.Error("Add one or more images")
        val outFile = saf.createOutputFile("images_to_pdf.pdf")
        ImageEngine.imagesToPdfFromUris(context, saf, request.inputUris, outFile, 2400, onProgress)
        ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "application/pdf", outFile.length())),
            stats = listOf(StatItem("Pages", request.inputUris.size.toString())),
            message = "Created ${request.inputUris.size}-page PDF"
        )
    }
}

class BackgroundRemovalTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = ImageDescriptors.bgRemove
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runImageTool {
        val uri = request.inputUris.firstOrNull() ?: return@runImageTool ToolExecutionResult.Error("Select an image first")
        val (bmp, _) = ImageEngine.decodeSafely(saf, uri, 2048)
        var result: Bitmap? = null
        try {
            val mode = request.optionString("mode", "Auto Corner")
            val tol = request.optionInt("tolerance", 45)
            result = if (mode == "Auto Corner") {
                applyNativePixelFilter(bmp, mode = 5, param = (tol * kotlin.math.sqrt(3.0)).toFloat())
                    ?: ImageEngine.removeSolidBackground(bmp, tol, mode)
            } else {
                ImageEngine.removeSolidBackground(bmp, tol, mode)
            }
            val out = ImageEngine.saveBitmap(saf, result, "bg_removed", "PNG", 100)
            ToolExecutionResult.FileOutput(listOf(out), message = "Background removed ($mode)")
        } finally {
            if (result != null && !result.isRecycled) result.recycle()
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

private fun applyNativePixelFilter(src: Bitmap, mode: Int, param: Float = 0f): Bitmap? {
    if (!ZeltonNativeBridge.isLoaded) return null
    val w = src.width
    val h = src.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    val filtered = ZeltonNativeBridge.applyPixelFilter(pixels, w, h, mode, param) ?: return null
    return Bitmap.createBitmap(filtered, w, h, Bitmap.Config.ARGB_8888)
}

private fun extractNativeDominantColors(src: Bitmap, count: Int): List<Pair<Int, Float>>? {
    if (!ZeltonNativeBridge.isLoaded || count <= 0) return null
    val w = src.width
    val h = src.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    src.getPixels(pixels, 0, w, 0, 0, w, h)
    val dominant = ZeltonNativeBridge.extractDominantColors(pixels, count) ?: return null
    if (dominant.isEmpty()) return null
    val counts = IntArray(dominant.size)
    var opaqueTotal = 0
    for (p in pixels) {
        if ((p ushr 24) < 128) continue
        opaqueTotal++
        val r = (p ushr 16) and 0xFF
        val g = (p ushr 8) and 0xFF
        val b = p and 0xFF
        var bestIdx = 0
        var bestDist = Int.MAX_VALUE
        for (i in dominant.indices) {
            val c = dominant[i]
            val dr = r - ((c ushr 16) and 0xFF)
            val dg = g - ((c ushr 8) and 0xFF)
            val db = b - (c and 0xFF)
            val dist = dr * dr + dg * dg + db * db
            if (dist < bestDist) {
                bestDist = dist
                bestIdx = i
            }
        }
        counts[bestIdx]++
    }
    if (opaqueTotal == 0) return null
    return dominant.indices.map { i ->
        dominant[i] to (counts[i] * 100f / opaqueTotal)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ImageToolsBindModule {
    @Binds @IntoMap @StringKey("image_compress") abstract fun b1(t: ImageCompressTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_convert") abstract fun b2(t: ImageConvertTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_resize") abstract fun b3(t: ImageResizeTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_crop") abstract fun b4(t: ImageCropTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_rotate") abstract fun b5(t: ImageRotateTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_flip") abstract fun b6(t: ImageFlipTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_filters") abstract fun b7(t: ImageFiltersTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_grayscale") abstract fun b8(t: GrayscaleTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_sepia") abstract fun b9(t: SepiaTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_watermark") abstract fun b10(t: WatermarkTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_metadata") abstract fun b11(t: ImageMetadataTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_color_extract") abstract fun b12(t: ColorExtractTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_palette") abstract fun b13(t: PaletteGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_pixelate") abstract fun b14(t: PixelateTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_blur") abstract fun b15(t: BlurTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_sharpen") abstract fun b16(t: SharpenTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_meme") abstract fun b17(t: MemeGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_stitch") abstract fun b18(t: ScreenshotStitcherTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_contact_sheet") abstract fun b19(t: ContactSheetTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_to_pdf") abstract fun b20(t: ImageToPdfTool): ZeltonTool
    @Binds @IntoMap @StringKey("image_bg_remove") abstract fun b21(t: BackgroundRemovalTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object ImageDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = ImageDescriptors.compress
    @Provides @IntoSet fun d2(): ToolDefinition = ImageDescriptors.convert
    @Provides @IntoSet fun d3(): ToolDefinition = ImageDescriptors.resize
    @Provides @IntoSet fun d4(): ToolDefinition = ImageDescriptors.crop
    @Provides @IntoSet fun d5(): ToolDefinition = ImageDescriptors.rotate
    @Provides @IntoSet fun d6(): ToolDefinition = ImageDescriptors.flip
    @Provides @IntoSet fun d7(): ToolDefinition = ImageDescriptors.filters
    @Provides @IntoSet fun d8(): ToolDefinition = ImageDescriptors.grayscale
    @Provides @IntoSet fun d9(): ToolDefinition = ImageDescriptors.sepia
    @Provides @IntoSet fun d10(): ToolDefinition = ImageDescriptors.watermark
    @Provides @IntoSet fun d11(): ToolDefinition = ImageDescriptors.metadata
    @Provides @IntoSet fun d12(): ToolDefinition = ImageDescriptors.colorExtract
    @Provides @IntoSet fun d13(): ToolDefinition = ImageDescriptors.palette
    @Provides @IntoSet fun d14(): ToolDefinition = ImageDescriptors.pixelate
    @Provides @IntoSet fun d15(): ToolDefinition = ImageDescriptors.blur
    @Provides @IntoSet fun d16(): ToolDefinition = ImageDescriptors.sharpen
    @Provides @IntoSet fun d17(): ToolDefinition = ImageDescriptors.meme
    @Provides @IntoSet fun d18(): ToolDefinition = ImageDescriptors.stitch
    @Provides @IntoSet fun d19(): ToolDefinition = ImageDescriptors.contactSheet
    @Provides @IntoSet fun d20(): ToolDefinition = ImageDescriptors.imageToPdf
    @Provides @IntoSet fun d21(): ToolDefinition = ImageDescriptors.bgRemove
}
