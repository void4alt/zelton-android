package com.zelton.tools.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import com.zelton.core.io.SafFileHelper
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
import com.zelton.tools.image.ImageEngine
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PdfBoxInitializer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    @Volatile
    private var initialized = false

    fun ensureReady() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    PDFBoxResourceLoader.init(context)
                    initialized = true
                }
            }
        }
    }
}

object PdfDescriptors {
    val merge = ToolDefinition(
        id = "pdf_merge",
        name = "Merge PDF",
        shortDescription = "Combine multiple PDF files in your chosen order locally",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "merge", "combine"),
        inputType = ToolInputType.MULTI_PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 6,
        supportedExtensions = listOf("pdf"),
        actionLabel = "Merge PDFs"
    )

    val split = ToolDefinition(
        id = "pdf_split",
        name = "Split PDF",
        shortDescription = "Extract specific page ranges (e.g. 1-3,5) or split every page",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "split", "extract", "pages"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 11,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.SelectOption("mode", "Split Mode", listOf("Extract Range", "Every Page Separately"), "Extract Range"),
            ToolOption.TextOption("range", "Page Range (1-based, e.g. 1-3,5)", "1-2", "1")
        ),
        actionLabel = "Split PDF"
    )

    val rotate = ToolDefinition(
        id = "pdf_rotate",
        name = "Rotate PDF",
        shortDescription = "Rotate all PDF pages by 90°, 180° or 270°",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "rotate", "orientation"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 19,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.SelectOption("degrees", "Rotation", listOf("90", "180", "270"), "90")
        ),
        actionLabel = "Rotate PDF"
    )

    val compress = ToolDefinition(
        id = "pdf_compress",
        name = "Compress PDF",
        shortDescription = "Optimize PDF size by re-encoding pages at configurable DPI & JPEG quality",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "compress", "shrink"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 12,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.SliderOption("quality", "JPEG Quality", 25f, 95f, 5f, 65f, "%"),
            ToolOption.SliderOption("dpi", "Render DPI", 72f, 200f, 12f, 120f, " dpi")
        ),
        actionLabel = "Compress PDF"
    )

    val pdfToImages = ToolDefinition(
        id = "pdf_to_images",
        name = "PDF to Images",
        shortDescription = "Render every PDF page as a PNG or JPEG image",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "images", "png", "jpg", "render"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.MULTI_IMAGE,
        popularRank = 13,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.SelectOption("format", "Format", listOf("PNG", "JPEG"), "PNG"),
            ToolOption.SliderOption("dpi", "Resolution DPI", 72f, 250f, 12f, 144f, " dpi")
        ),
        actionLabel = "Render Pages"
    )

    val imagesToPdf = ToolDefinition(
        id = "images_to_pdf",
        name = "Images to PDF",
        shortDescription = "Assemble selected photos or scans into a single PDF document",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "images", "scan"),
        inputType = ToolInputType.MULTI_IMAGE,
        outputType = ToolOutputType.PDF,
        popularRank = 14,
        supportedExtensions = listOf("jpg", "jpeg", "png", "webp"),
        actionLabel = "Build PDF"
    )

    val extractText = ToolDefinition(
        id = "pdf_extract_text",
        name = "Extract PDF Text",
        shortDescription = "Extract readable text across all pages of a PDF locally",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "text", "extract"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.TEXT,
        popularRank = 17,
        supportedExtensions = listOf("pdf"),
        actionLabel = "Extract Text"
    )

    val metadata = ToolDefinition(
        id = "pdf_metadata",
        name = "PDF Metadata Viewer",
        shortDescription = "Inspect PDF properties or export a metadata-stripped copy",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "metadata", "info", "privacy"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.TEXT,
        popularRank = 27,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.ToggleOption("strip", "Export metadata-clean copy", false)
        ),
        actionLabel = "Inspect PDF Metadata"
    )

    val reorder = ToolDefinition(
        id = "pdf_reorder",
        name = "Reorder PDF Pages",
        shortDescription = "Reorder pages using a custom list (e.g. 3,1,2) or reverse order",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "reorder", "organize"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 30,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.TextOption("order", "New Page Order (e.g. 3,1,2 or 'reverse')", "reverse", "reverse")
        ),
        actionLabel = "Reorder Pages"
    )

    val deletePages = ToolDefinition(
        id = "pdf_delete_pages",
        name = "Delete PDF Pages",
        shortDescription = "Remove unwanted pages or ranges (e.g. 2,4-6) from a PDF",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "delete", "remove", "pages"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 31,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.TextOption("pages", "Pages to Delete (e.g. 2,4-5)", "1", "1")
        ),
        actionLabel = "Delete Pages"
    )

    val watermark = ToolDefinition(
        id = "pdf_watermark",
        name = "Add Watermark",
        shortDescription = "Stamp a diagonal translucent text watermark across all PDF pages",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "watermark", "stamp"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 34,
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.TextOption("text", "Watermark Text", "CONFIDENTIAL", "CONFIDENTIAL"),
            ToolOption.SliderOption("opacity", "Opacity", 0.1f, 0.8f, 0.05f, 0.25f)
        ),
        actionLabel = "Apply Watermark"
    )

    val pageCount = ToolDefinition(
        id = "pdf_page_count",
        name = "PDF Page Counter",
        shortDescription = "Count pages and inspect page dimensions and orientation",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "pages", "count", "size"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.TEXT,
        popularRank = 35,
        supportedExtensions = listOf("pdf"),
        actionLabel = "Count Pages"
    )

    val all = listOf(
        merge, split, rotate, compress, pdfToImages, imagesToPdf,
        extractText, metadata, reorder, deletePages, watermark, pageCount
    )
}

internal fun parsePageSelection(spec: String, totalPages: Int): List<Int> {
    val result = mutableListOf<Int>()
    spec.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
        if (part.contains('-')) {
            val bounds = part.split('-')
            val start = bounds.getOrNull(0)?.trim()?.toIntOrNull()
            val end = bounds.getOrNull(1)?.trim()?.toIntOrNull()
            if (start != null && end != null) {
                val range = if (start <= end) start..end else start downTo end
                range.forEach { p -> if (p in 1..totalPages) result.add(p) }
            }
        } else {
            part.toIntOrNull()?.let { p -> if (p in 1..totalPages) result.add(p) }
        }
    }
    return result
}

class PdfMergeTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.merge
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.inputUris.size < 2) return ToolExecutionResult.Error("Add at least 2 PDF files to merge")
        init.ensureReady()
        val temps = mutableListOf<File>()
        return try {
            val merger = PDFMergerUtility()
            val outFile = saf.createOutputFile("merged.pdf")
            merger.destinationFileName = outFile.absolutePath
            request.inputUris.forEachIndexed { idx, uri ->
                onProgress((idx + 1f) / (request.inputUris.size + 1f), "Reading PDF ${idx + 1}…")
                val f = saf.copyUriToTempFile(uri, "merge_${idx}_")
                temps.add(f)
                merger.addSource(f)
            }
            merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
            val pageTotal = PDDocument.load(outFile).use { it.numberOfPages }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "application/pdf", outFile.length())),
                stats = listOf(StatItem("Files", request.inputUris.size.toString()), StatItem("Total Pages", pageTotal.toString())),
                message = "Merged ${request.inputUris.size} PDFs ($pageTotal pages)"
            )
        } finally {
            temps.forEach { it.delete() }
        }
    }
}

class PdfSplitTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.split
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "split_")
        return try {
            PDDocument.load(temp).use { doc ->
                val mode = request.optionString("mode", "Extract Range")
                val outFiles = mutableListOf<GeneratedFile>()
                if (mode == "Every Page Separately") {
                    val splitter = Splitter()
                    val pages = splitter.split(doc)
                    pages.forEachIndexed { idx, part ->
                        part.use { p ->
                            val out = saf.createOutputFile("page_${idx + 1}.pdf")
                            p.save(out)
                            outFiles.add(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length()))
                        }
                    }
                } else {
                    val selected = parsePageSelection(request.optionString("range", "1"), doc.numberOfPages)
                    if (selected.isEmpty()) {
                        return ToolExecutionResult.Error("Invalid page range for ${doc.numberOfPages}-page PDF")
                    }
                    PDDocument().use { newDoc ->
                        selected.forEach { pageNum ->
                            newDoc.importPage(doc.getPage(pageNum - 1))
                        }
                        val out = saf.createOutputFile("extracted_pages.pdf")
                        newDoc.save(out)
                        outFiles.add(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length()))
                    }
                }
                ToolExecutionResult.FileOutput(
                    files = outFiles,
                    stats = listOf(StatItem("Output PDFs", outFiles.size.toString())),
                    message = "Split complete (${outFiles.size} file(s))"
                )
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfRotateTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.rotate
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val deg = request.optionString("degrees", "90").toIntOrNull() ?: 90
        val temp = saf.copyUriToTempFile(uri, "rot_")
        return try {
            PDDocument.load(temp).use { doc ->
                for (i in 0 until doc.numberOfPages) {
                    val page = doc.getPage(i)
                    page.rotation = (page.rotation + deg) % 360
                }
                val out = saf.createOutputFile("rotated_${deg}.pdf")
                doc.save(out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                    message = "Rotated ${doc.numberOfPages} page(s) by ${deg}°"
                )
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfCompressTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.compress
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val quality = request.optionInt("quality", 65) / 100f
        val dpi = request.optionInt("dpi", 120).toFloat()
        val temp = saf.copyUriToTempFile(uri, "cmp_")
        val origBytes = temp.length()
        return try {
            PDDocument.load(temp).use { src ->
                val renderer = PDFRenderer(src)
                PDDocument().use { dst ->
                    for (i in 0 until src.numberOfPages) {
                        onProgress((i + 1f) / src.numberOfPages, "Optimizing page ${i + 1}/${src.numberOfPages}…")
                        val bmp = renderer.renderImageWithDPI(i, dpi)
                        val page = PDPage(PDRectangle(bmp.width.toFloat(), bmp.height.toFloat()))
                        dst.addPage(page)
                        val pdImage = JPEGFactory.createFromImage(dst, bmp, quality.coerceIn(0.2f, 0.95f))
                        PDPageContentStream(dst, page).use { cs ->
                            cs.drawImage(pdImage, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
                        }
                        bmp.recycle()
                    }
                    val out = saf.createOutputFile("compressed.pdf")
                    dst.save(out)
                    ToolExecutionResult.FileOutput(
                        files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                        stats = listOf(
                            StatItem("Original", SafFileHelper.formatBytes(origBytes)),
                            StatItem("Compressed", SafFileHelper.formatBytes(out.length()))
                        ),
                        message = "Compressed ${src.numberOfPages} page(s)"
                    )
                }
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfToImagesTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.pdfToImages
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val format = request.optionString("format", "PNG")
        val dpi = request.optionInt("dpi", 144).toFloat()
        val temp = saf.copyUriToTempFile(uri, "p2i_")
        return try {
            val outFiles = mutableListOf<GeneratedFile>()
            // Prefer native Android PdfRenderer when available for crisp system font rendering, fallback to PdfBox
            val nativeUsed = runCatching {
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val scale = dpi / 72f
                        for (i in 0 until renderer.pageCount) {
                            onProgress((i + 1f) / renderer.pageCount, "Rendering page ${i + 1}/${renderer.pageCount}…")
                            renderer.openPage(i).use { page ->
                                val w = (page.width * scale).toInt().coerceAtLeast(1)
                                val h = (page.height * scale).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                outFiles.add(ImageEngine.saveBitmap(saf, bmp, "page_${i + 1}", format, 92))
                                bmp.recycle()
                            }
                        }
                    }
                }
                true
            }.getOrDefault(false)

            if (!nativeUsed) {
                PDDocument.load(temp).use { doc ->
                    val renderer = PDFRenderer(doc)
                    for (i in 0 until doc.numberOfPages) {
                        val bmp = renderer.renderImageWithDPI(i, dpi)
                        outFiles.add(ImageEngine.saveBitmap(saf, bmp, "page_${i + 1}", format, 92))
                        bmp.recycle()
                    }
                }
            }

            ToolExecutionResult.FileOutput(
                files = outFiles,
                stats = listOf(StatItem("Pages", outFiles.size.toString())),
                message = "Rendered ${outFiles.size} image(s)"
            )
        } finally {
            temp.delete()
        }
    }
}

class ImagesToPdfTool @Inject constructor(
    @ApplicationContext private val context: Context,
    private val saf: SafFileHelper
) : ZeltonTool {
    override val definition = PdfDescriptors.imagesToPdf
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.inputUris.isEmpty()) return ToolExecutionResult.Error("Select at least 1 image")
        val bitmaps = request.inputUris.map { ImageEngine.decodeSafely(saf, it, 2400).first }
        val out = saf.createOutputFile("images_document.pdf")
        ImageEngine.imagesToPdf(context, bitmaps, out)
        bitmaps.forEach { it.recycle() }
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
            stats = listOf(StatItem("Pages", request.inputUris.size.toString())),
            message = "Built ${request.inputUris.size}-page PDF"
        )
    }
}

class PdfExtractTextTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.extractText
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "txt_")
        return try {
            PDDocument.load(temp).use { doc ->
                val text = PDFTextStripper().getText(doc).trim()
                val words = Regex("\\b\\w+\\b").findAll(text).count()
                ToolExecutionResult.TextOutput(
                    text = text.ifBlank { "No embedded selectable text found in this PDF." },
                    extension = "txt",
                    stats = listOf(StatItem("Pages", doc.numberOfPages.toString()), StatItem("Words", words.toString()))
                )
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfMetadataTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.metadata
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "meta_")
        return try {
            PDDocument.load(temp).use { doc ->
                val info = doc.documentInformation
                if (request.optionBoolean("strip", false)) {
                    info.title = null
                    info.author = null
                    info.subject = null
                    info.keywords = null
                    info.creator = null
                    info.producer = null
                    val out = saf.createOutputFile("pdf_metadata_stripped.pdf")
                    doc.save(out)
                    return ToolExecutionResult.FileOutput(
                        files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                        message = "Metadata stripped and PDF exported"
                    )
                }
                val report = buildString {
                    appendLine("Pages: ${doc.numberOfPages}")
                    appendLine("PDF Version: ${doc.version}")
                    appendLine("Encrypted: ${doc.isEncrypted}")
                    appendLine("Title: ${info.title ?: "-"}")
                    appendLine("Author: ${info.author ?: "-"}")
                    appendLine("Subject: ${info.subject ?: "-"}")
                    appendLine("Creator: ${info.creator ?: "-"}")
                    append("Producer: ${info.producer ?: "-"}")
                }
                ToolExecutionResult.TextOutput(
                    text = report,
                    stats = listOf(StatItem("Pages", doc.numberOfPages.toString()), StatItem("Version", doc.version.toString()))
                )
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfReorderTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.reorder
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "reord_")
        return try {
            PDDocument.load(temp).use { doc ->
                val spec = request.optionString("order", "reverse").trim()
                val order = if (spec.equals("reverse", true)) {
                    (doc.numberOfPages downTo 1).toList()
                } else {
                    parsePageSelection(spec, doc.numberOfPages)
                }
                if (order.isEmpty()) return ToolExecutionResult.Error("Provide valid 1-based page numbers or 'reverse'")
                PDDocument().use { dst ->
                    order.forEach { p -> dst.importPage(doc.getPage(p - 1)) }
                    val out = saf.createOutputFile("reordered.pdf")
                    dst.save(out)
                    ToolExecutionResult.FileOutput(
                        files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                        stats = listOf(StatItem("Pages", order.size.toString())),
                        message = "Reordered ${order.size} page(s)"
                    )
                }
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfDeletePagesTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.deletePages
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "del_")
        return try {
            PDDocument.load(temp).use { doc ->
                val toDelete = parsePageSelection(request.optionString("pages", ""), doc.numberOfPages).toSet()
                if (toDelete.isEmpty()) return ToolExecutionResult.Error("Specify valid page numbers to delete")
                if (toDelete.size >= doc.numberOfPages) return ToolExecutionResult.Error("Cannot delete all pages of the PDF")
                for (p in toDelete.sortedDescending()) {
                    doc.removePage(p - 1)
                }
                val out = saf.createOutputFile("pages_deleted.pdf")
                doc.save(out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                    stats = listOf(StatItem("Remaining Pages", doc.numberOfPages.toString())),
                    message = "Deleted ${toDelete.size} page(s)"
                )
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfWatermarkTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.watermark
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        val text = request.optionString("text", "CONFIDENTIAL")
        if (text.isBlank()) return ToolExecutionResult.Error("Enter watermark text")
        init.ensureReady()
        val opacity = request.optionFloat("opacity", 0.25f).coerceIn(0.05f, 0.9f)
        val temp = saf.copyUriToTempFile(uri, "wm_")
        return try {
            PDDocument.load(temp).use { doc ->
                val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = opacity }
                for (i in 0 until doc.numberOfPages) {
                    val page = doc.getPage(i)
                    val box = page.mediaBox
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        cs.setGraphicsStateParameters(gs)
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA_BOLD, 44f)
                        cs.setNonStrokingColor(124, 92, 255)
                        val m = Matrix.getRotateInstance(Math.toRadians(35.0), box.width * 0.25f, box.height * 0.35f)
                        cs.setTextMatrix(m)
                        cs.showText(text)
                        cs.endText()
                    }
                }
                val out = saf.createOutputFile("watermarked.pdf")
                doc.save(out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                    message = "Watermarked ${doc.numberOfPages} page(s)"
                )
            }
        } finally {
            temp.delete()
        }
    }
}

class PdfPageCountTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.pageCount
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "cnt_")
        return try {
            PDDocument.load(temp).use { doc ->
                val lines = (0 until doc.numberOfPages).map { idx ->
                    val box = doc.getPage(idx).mediaBox
                    val orient = if (box.width >= box.height) "Landscape" else "Portrait"
                    "Page ${idx + 1}: ${box.width.toInt()} × ${box.height.toInt()} pt ($orient)"
                }
                ToolExecutionResult.TextOutput(
                    text = "Total Pages: ${doc.numberOfPages}\n\n" + lines.joinToString("\n"),
                    stats = listOf(StatItem("Pages", doc.numberOfPages.toString()))
                )
            }
        } finally {
            temp.delete()
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PdfToolsBindModule {
    @Binds @IntoMap @StringKey("pdf_merge") abstract fun b1(t: PdfMergeTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_split") abstract fun b2(t: PdfSplitTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_rotate") abstract fun b3(t: PdfRotateTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_compress") abstract fun b4(t: PdfCompressTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_to_images") abstract fun b5(t: PdfToImagesTool): ZeltonTool
    @Binds @IntoMap @StringKey("images_to_pdf") abstract fun b6(t: ImagesToPdfTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_extract_text") abstract fun b7(t: PdfExtractTextTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_metadata") abstract fun b8(t: PdfMetadataTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_reorder") abstract fun b9(t: PdfReorderTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_delete_pages") abstract fun b10(t: PdfDeletePagesTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_watermark") abstract fun b11(t: PdfWatermarkTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_page_count") abstract fun b12(t: PdfPageCountTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object PdfDescriptorsModule {
    @Provides @IntoSet fun d1(): ToolDefinition = PdfDescriptors.merge
    @Provides @IntoSet fun d2(): ToolDefinition = PdfDescriptors.split
    @Provides @IntoSet fun d3(): ToolDefinition = PdfDescriptors.rotate
    @Provides @IntoSet fun d4(): ToolDefinition = PdfDescriptors.compress
    @Provides @IntoSet fun d5(): ToolDefinition = PdfDescriptors.pdfToImages
    @Provides @IntoSet fun d6(): ToolDefinition = PdfDescriptors.imagesToPdf
    @Provides @IntoSet fun d7(): ToolDefinition = PdfDescriptors.extractText
    @Provides @IntoSet fun d8(): ToolDefinition = PdfDescriptors.metadata
    @Provides @IntoSet fun d9(): ToolDefinition = PdfDescriptors.reorder
    @Provides @IntoSet fun d10(): ToolDefinition = PdfDescriptors.deletePages
    @Provides @IntoSet fun d11(): ToolDefinition = PdfDescriptors.watermark
    @Provides @IntoSet fun d12(): ToolDefinition = PdfDescriptors.pageCount
}
