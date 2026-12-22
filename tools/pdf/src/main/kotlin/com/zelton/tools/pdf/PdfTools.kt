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
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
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
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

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
        specialUiKey = "pdf_workbench",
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
        specialUiKey = "pdf_doc_pro",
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
        specialUiKey = "pdf_doc_pro",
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
        specialUiKey = "pdf_doc_pro",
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
        specialUiKey = "pdf_doc_pro",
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
        specialUiKey = "pdf_doc_pro",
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
        specialUiKey = "pdf_doc_pro",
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
        specialUiKey = "pdf_workbench",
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
        specialUiKey = "pdf_workbench",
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
        specialUiKey = "pdf_doc_pro",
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
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        actionLabel = "Count Pages"
    )

    val pageNumbers = ToolDefinition(
        id = "pdf_page_numbers",
        name = "PDF Page Number Adder",
        shortDescription = "Stamp customizable page numbers (1, Page 1 of N) across PDF pages",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "page numbers", "footer", "header"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 23,
        addedOrder = 136,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.SelectOption("position", "Position", listOf("Bottom Center", "Bottom Right", "Top Right"), "Bottom Center"),
            ToolOption.SelectOption("format", "Label Format", listOf("1", "Page 1", "1 / N", "Page 1 of N"), "Page 1 of N"),
            ToolOption.TextOption("startNumber", "Starting Page #", "1", "1")
        ),
        actionLabel = "Add Page Numbers"
    )

    val protect = ToolDefinition(
        id = "pdf_protect",
        name = "PDF Password Protection",
        shortDescription = "Encrypt a PDF locally with AES-128 password protection",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "password", "encrypt", "lock", "security"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 18,
        addedOrder = 137,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.TextOption("password", "User Password (required)", "Enter password", "zelton123")
        ),
        actionLabel = "Protect PDF"
    )

    val unlock = ToolDefinition(
        id = "pdf_unlock",
        name = "PDF Password Unlocker",
        shortDescription = "Remove password encryption from an authorized PDF given its password",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "unlock", "decrypt", "password"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 20,
        addedOrder = 138,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.TextOption("password", "Current PDF Password", "Enter password", "zelton123")
        ),
        actionLabel = "Unlock PDF"
    )

    val textSearch = ToolDefinition(
        id = "pdf_text_search",
        name = "PDF Text Search",
        shortDescription = "Search keywords across all PDF pages and list matching page numbers & lines",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "search", "find", "text"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.TEXT,
        popularRank = 24,
        addedOrder = 139,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.TextOption("query", "Search Query", "keyword", "Zelton"),
            ToolOption.ToggleOption("caseSensitive", "Case sensitive", false)
        ),
        actionLabel = "Search PDF"
    )

    val pageSize = ToolDefinition(
        id = "pdf_page_size",
        name = "PDF Page Size Converter",
        shortDescription = "Resize all PDF pages to A4, Letter, Legal or A5 with aspect-fit scaling",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "page size", "a4", "letter", "resize"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.PDF,
        popularRank = 28,
        addedOrder = 140,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        options = listOf(
            ToolOption.SelectOption("targetSize", "Target Page Size", listOf("A4", "Letter", "Legal", "A5"), "A4")
        ),
        actionLabel = "Convert Page Size"
    )

    val compare = ToolDefinition(
        id = "pdf_compare",
        name = "PDF Comparison Tool",
        shortDescription = "Compare two PDF documents page-by-page for added, removed or changed text",
        category = ToolCategory.PDF,
        tags = listOf("pdf", "compare", "diff", "pages"),
        inputType = ToolInputType.MULTI_PDF,
        outputType = ToolOutputType.TEXT,
        popularRank = 29,
        addedOrder = 141,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        actionLabel = "Compare PDFs"
    )

    val all = listOf(
        merge, split, rotate, compress, pdfToImages, imagesToPdf,
        extractText, metadata, reorder, deletePages, watermark, pageCount,
        pageNumbers, protect, unlock, textSearch, pageSize, compare
    )
}

internal sealed interface PageSelectionResult {
    data class Valid(val pages: List<Int>) : PageSelectionResult
    data class Invalid(val errorMessage: String) : PageSelectionResult
}

internal fun parsePageSelectionStrict(spec: String, totalPages: Int): PageSelectionResult {
    if (totalPages <= 0) return PageSelectionResult.Invalid("PDF has no pages")
    val trimmed = spec.trim()
    if (trimmed.isEmpty()) return PageSelectionResult.Invalid("Enter page numbers (e.g. 1-3,5)")
    val parts = trimmed.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.isEmpty()) return PageSelectionResult.Invalid("Enter page numbers (e.g. 1-3,5)")

    val result = mutableListOf<Int>()
    for (part in parts) {
        if (part.contains('-')) {
            val bounds = part.split('-')
            if (bounds.size != 2) {
                return PageSelectionResult.Invalid("Invalid page range '$part' for $totalPages-page PDF")
            }
            val start = bounds[0].trim().toIntOrNull()
            val end = bounds[1].trim().toIntOrNull()
            if (start == null || end == null) {
                return PageSelectionResult.Invalid("Invalid page range '$part' for $totalPages-page PDF")
            }
            if (start !in 1..totalPages || end !in 1..totalPages) {
                return PageSelectionResult.Invalid("Page range '$part' is out of range for $totalPages-page PDF")
            }
            val range = if (start <= end) start..end else start downTo end
            range.forEach { result.add(it) }
        } else {
            val page = part.toIntOrNull()
                ?: return PageSelectionResult.Invalid("Invalid page number '$part' for $totalPages-page PDF")
            if (page !in 1..totalPages) {
                return PageSelectionResult.Invalid("Page $page is out of range for $totalPages-page PDF")
            }
            result.add(page)
        }
    }
    return PageSelectionResult.Valid(result)
}

internal fun parsePageSelection(spec: String, totalPages: Int): List<Int> =
    when (val res = parsePageSelectionStrict(spec, totalPages)) {
        is PageSelectionResult.Valid -> res.pages
        is PageSelectionResult.Invalid -> emptyList()
    }

private fun loadPdfDocument(file: File): PDDocument {
    if (file.length() == 0L) {
        throw IllegalArgumentException("PDF file is empty (0 bytes)")
    }
    return PDDocument.load(file)
}

private inline fun runPdfTool(block: () -> ToolExecutionResult): ToolExecutionResult =
    try {
        block()
    } catch (c: CancellationException) {
        throw c
    } catch (_: InvalidPasswordException) {
        ToolExecutionResult.Error("PDF is encrypted / password-protected and cannot be processed")
    } catch (e: FileNotFoundException) {
        ToolExecutionResult.Error("Unable to open PDF file: ${e.message ?: "file not found"}")
    } catch (e: IOException) {
        ToolExecutionResult.Error("Invalid or corrupted PDF file: ${e.message ?: "unable to parse"}")
    } catch (_: OutOfMemoryError) {
        ToolExecutionResult.Error("PDF is too large to process in memory")
    } catch (e: Exception) {
        ToolExecutionResult.Error(e.message ?: "PDF processing failed")
    }

class PdfMergeTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.merge
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        if (request.inputUris.size < 2) return@runPdfTool ToolExecutionResult.Error("Add at least 2 PDF files to merge")
        init.ensureReady()
        val temps = mutableListOf<File>()
        val outFile = saf.createOutputFile("merged.pdf")
        try {
            val merger = PDFMergerUtility()
            merger.destinationFileName = outFile.absolutePath
            request.inputUris.forEachIndexed { idx, uri ->
                currentCoroutineContext().ensureActive()
                onProgress((idx + 1f) / (request.inputUris.size + 1f), "Reading PDF ${idx + 1}…")
                val f = saf.copyUriToTempFile(uri, "merge_${idx}_")
                temps.add(f)
                if (f.length() == 0L) {
                    outFile.delete()
                    return@runPdfTool ToolExecutionResult.Error("PDF file #${idx + 1} is empty (0 bytes)")
                }
                merger.addSource(f)
            }
            merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
            val pageTotal = loadPdfDocument(outFile).use { it.numberOfPages }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(outFile.absolutePath, outFile.name, "application/pdf", outFile.length())),
                stats = listOf(StatItem("Files", request.inputUris.size.toString()), StatItem("Total Pages", pageTotal.toString())),
                message = "Merged ${request.inputUris.size} PDFs ($pageTotal pages)"
            )
        } catch (t: Throwable) {
            outFile.delete()
            throw t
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "split_")
        val outFiles = mutableListOf<GeneratedFile>()
        try {
            loadPdfDocument(temp).use { doc ->
                if (doc.numberOfPages == 0) {
                    return@runPdfTool ToolExecutionResult.Error("PDF has no pages")
                }
                val mode = request.optionString("mode", "Extract Range")
                if (mode == "Every Page Separately") {
                    val splitter = Splitter()
                    val pages = splitter.split(doc)
                    try {
                        pages.forEachIndexed { idx, part ->
                            currentCoroutineContext().ensureActive()
                            val out = saf.createOutputFile("page_${idx + 1}.pdf")
                            try {
                                part.save(out)
                                outFiles.add(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length()))
                            } catch (t: Throwable) {
                                out.delete()
                                throw t
                            }
                        }
                    } finally {
                        pages.forEach { runCatching { it.close() } }
                    }
                } else {
                    val selected = when (val parsed = parsePageSelectionStrict(request.optionString("range", "1"), doc.numberOfPages)) {
                        is PageSelectionResult.Valid -> parsed.pages
                        is PageSelectionResult.Invalid -> return@runPdfTool ToolExecutionResult.Error(parsed.errorMessage)
                    }
                    PDDocument().use { newDoc ->
                        selected.forEach { pageNum ->
                            currentCoroutineContext().ensureActive()
                            newDoc.importPage(doc.getPage(pageNum - 1))
                        }
                        val out = saf.createOutputFile("extracted_pages.pdf")
                        try {
                            newDoc.save(out)
                            outFiles.add(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length()))
                        } catch (t: Throwable) {
                            out.delete()
                            throw t
                        }
                    }
                }
                ToolExecutionResult.FileOutput(
                    files = outFiles,
                    stats = listOf(StatItem("Output PDFs", outFiles.size.toString())),
                    message = "Split complete (${outFiles.size} file(s))"
                )
            }
        } catch (t: Throwable) {
            outFiles.forEach { File(it.filePath).delete() }
            throw t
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        val degStr = request.optionString("degrees", "90").trim()
        val deg = degStr.toIntOrNull()
            ?: return@runPdfTool ToolExecutionResult.Error("Rotation angle must be a multiple of 90°")
        if (deg % 90 != 0) {
            return@runPdfTool ToolExecutionResult.Error("Rotation angle must be a multiple of 90°")
        }
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "rot_")
        try {
            loadPdfDocument(temp).use { doc ->
                if (doc.numberOfPages == 0) {
                    return@runPdfTool ToolExecutionResult.Error("PDF has no pages")
                }
                if (doc.isEncrypted && doc.currentAccessPermission?.canModify() == false) {
                    return@runPdfTool ToolExecutionResult.Error("PDF is encrypted and restricts modifications")
                }
                if (doc.isEncrypted) {
                    doc.isAllSecurityToBeRemoved = true
                }
                for (i in 0 until doc.numberOfPages) {
                    currentCoroutineContext().ensureActive()
                    val page = doc.getPage(i)
                    page.rotation = ((page.rotation + deg) % 360 + 360) % 360
                }
                val out = saf.createOutputFile("rotated_${deg}.pdf")
                try {
                    doc.save(out)
                } catch (t: Throwable) {
                    out.delete()
                    throw t
                }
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val quality = request.optionInt("quality", 65) / 100f
        val dpi = request.optionInt("dpi", 120).toFloat().coerceIn(36f, 300f)
        val temp = saf.copyUriToTempFile(uri, "cmp_")
        val origBytes = temp.length()
        try {
            loadPdfDocument(temp).use { src ->
                if (src.numberOfPages == 0) {
                    return@runPdfTool ToolExecutionResult.Error("PDF has no pages")
                }
                val renderer = PDFRenderer(src)
                PDDocument().use { dst ->
                    for (i in 0 until src.numberOfPages) {
                        currentCoroutineContext().ensureActive()
                        onProgress((i + 1f) / src.numberOfPages, "Optimizing page ${i + 1}/${src.numberOfPages}…")
                        val box = src.getPage(i).mediaBox ?: PDRectangle.LETTER
                        val safeDpi = minOf(dpi, 4096f * 72f / maxOf(box.width, box.height, 1f)).coerceAtLeast(1f)
                        val bmp = renderer.renderImageWithDPI(i, safeDpi)
                        try {
                            val page = PDPage(PDRectangle(bmp.width.toFloat(), bmp.height.toFloat()))
                            dst.addPage(page)
                            val pdImage = JPEGFactory.createFromImage(dst, bmp, quality.coerceIn(0.2f, 0.95f))
                            PDPageContentStream(dst, page).use { cs ->
                                cs.drawImage(pdImage, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
                            }
                        } finally {
                            if (!bmp.isRecycled) bmp.recycle()
                        }
                    }
                    val out = saf.createOutputFile("compressed.pdf")
                    try {
                        dst.save(out)
                    } catch (t: Throwable) {
                        out.delete()
                        throw t
                    }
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val format = request.optionString("format", "PNG")
        val dpi = request.optionInt("dpi", 144).toFloat().coerceIn(36f, 300f)
        val temp = saf.copyUriToTempFile(uri, "p2i_")
        val outFiles = mutableListOf<GeneratedFile>()
        try {
            if (temp.length() == 0L) {
                return@runPdfTool ToolExecutionResult.Error("PDF file is empty (0 bytes)")
            }
            // Prefer native Android PdfRenderer when available for crisp system font rendering, fallback to PdfBox
            runCatching {
                ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (renderer.pageCount <= 0) return@use
                        val scale = dpi / 72f
                        for (i in 0 until renderer.pageCount) {
                            currentCoroutineContext().ensureActive()
                            onProgress((i + 1f) / renderer.pageCount, "Rendering page ${i + 1}/${renderer.pageCount}…")
                            renderer.openPage(i).use { page ->
                                var w = (page.width * scale).toInt().coerceAtLeast(1)
                                var h = (page.height * scale).toInt().coerceAtLeast(1)
                                val maxSide = maxOf(w, h)
                                if (maxSide > 4096) {
                                    val ratio = 4096f / maxSide
                                    w = (w * ratio).toInt().coerceAtLeast(1)
                                    h = (h * ratio).toInt().coerceAtLeast(1)
                                }
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                try {
                                    bmp.eraseColor(Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    outFiles.add(ImageEngine.saveBitmap(saf, bmp, "page_${i + 1}", format, 92))
                                } finally {
                                    if (!bmp.isRecycled) bmp.recycle()
                                }
                            }
                        }
                    }
                }
            }.onFailure { err ->
                outFiles.forEach { File(it.filePath).delete() }
                outFiles.clear()
                if (err is CancellationException) throw err
            }

            if (outFiles.isEmpty()) {
                loadPdfDocument(temp).use { doc ->
                    if (doc.numberOfPages == 0) {
                        return@runPdfTool ToolExecutionResult.Error("PDF has no pages")
                    }
                    val renderer = PDFRenderer(doc)
                    for (i in 0 until doc.numberOfPages) {
                        currentCoroutineContext().ensureActive()
                        onProgress((i + 1f) / doc.numberOfPages, "Rendering page ${i + 1}/${doc.numberOfPages}…")
                        val box = doc.getPage(i).mediaBox ?: PDRectangle.LETTER
                        val safeDpi = minOf(dpi, 4096f * 72f / maxOf(box.width, box.height, 1f)).coerceAtLeast(1f)
                        val bmp = renderer.renderImageWithDPI(i, safeDpi)
                        try {
                            outFiles.add(ImageEngine.saveBitmap(saf, bmp, "page_${i + 1}", format, 92))
                        } finally {
                            if (!bmp.isRecycled) bmp.recycle()
                        }
                    }
                }
            }

            ToolExecutionResult.FileOutput(
                files = outFiles,
                stats = listOf(StatItem("Pages", outFiles.size.toString())),
                message = "Rendered ${outFiles.size} image(s)"
            )
        } catch (t: Throwable) {
            outFiles.forEach { File(it.filePath).delete() }
            throw t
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = try {
        if (request.inputUris.isEmpty()) {
            ToolExecutionResult.Error("Select at least 1 image")
        } else {
            val out = saf.createOutputFile("images_document.pdf")
            ImageEngine.imagesToPdfFromUris(context, saf, request.inputUris, out, 2400, onProgress)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                stats = listOf(StatItem("Pages", request.inputUris.size.toString())),
                message = "Built ${request.inputUris.size}-page PDF"
            )
        }
    } catch (c: CancellationException) {
        throw c
    } catch (_: OutOfMemoryError) {
        ToolExecutionResult.Error("Image is too large to process in memory")
    } catch (e: Exception) {
        ToolExecutionResult.Error(e.message ?: "Failed to build PDF from images")
    }
}

class PdfExtractTextTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.extractText
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "txt_")
        try {
            loadPdfDocument(temp).use { doc ->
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "meta_")
        try {
            loadPdfDocument(temp).use { doc ->
                val info = doc.documentInformation
                if (request.optionBoolean("strip", false)) {
                    if (doc.isEncrypted && doc.currentAccessPermission?.canModify() == false) {
                        return@runPdfTool ToolExecutionResult.Error("PDF is encrypted and restricts modifications")
                    }
                    if (doc.isEncrypted) {
                        doc.isAllSecurityToBeRemoved = true
                    }
                    info.title = null
                    info.author = null
                    info.subject = null
                    info.keywords = null
                    info.creator = null
                    info.producer = null
                    val out = saf.createOutputFile("pdf_metadata_stripped.pdf")
                    try {
                        doc.save(out)
                    } catch (t: Throwable) {
                        out.delete()
                        throw t
                    }
                    return@runPdfTool ToolExecutionResult.FileOutput(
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "reord_")
        try {
            loadPdfDocument(temp).use { doc ->
                if (doc.numberOfPages == 0) {
                    return@runPdfTool ToolExecutionResult.Error("PDF has no pages")
                }
                val spec = request.optionString("order", "reverse").trim()
                if (spec.isEmpty()) {
                    return@runPdfTool ToolExecutionResult.Error("Provide valid 1-based page numbers or 'reverse'")
                }
                val order = if (spec.equals("reverse", true)) {
                    (doc.numberOfPages downTo 1).toList()
                } else {
                    when (val parsed = parsePageSelectionStrict(spec, doc.numberOfPages)) {
                        is PageSelectionResult.Valid -> parsed.pages
                        is PageSelectionResult.Invalid -> return@runPdfTool ToolExecutionResult.Error(parsed.errorMessage)
                    }
                }
                PDDocument().use { dst ->
                    order.forEach { p -> dst.importPage(doc.getPage(p - 1)) }
                    val out = saf.createOutputFile("reordered.pdf")
                    try {
                        dst.save(out)
                    } catch (t: Throwable) {
                        out.delete()
                        throw t
                    }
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "del_")
        try {
            loadPdfDocument(temp).use { doc ->
                if (doc.numberOfPages == 0) {
                    return@runPdfTool ToolExecutionResult.Error("PDF has no pages")
                }
                if (doc.isEncrypted && doc.currentAccessPermission?.canModify() == false) {
                    return@runPdfTool ToolExecutionResult.Error("PDF is encrypted and restricts modifications")
                }
                val toDelete = when (val parsed = parsePageSelectionStrict(request.optionString("pages", ""), doc.numberOfPages)) {
                    is PageSelectionResult.Valid -> parsed.pages.toSet()
                    is PageSelectionResult.Invalid -> return@runPdfTool ToolExecutionResult.Error(parsed.errorMessage)
                }
                if (toDelete.size >= doc.numberOfPages) {
                    return@runPdfTool ToolExecutionResult.Error("Cannot delete all pages of the PDF")
                }
                if (doc.isEncrypted) {
                    doc.isAllSecurityToBeRemoved = true
                }
                for (p in toDelete.sortedDescending()) {
                    doc.removePage(p - 1)
                }
                val out = saf.createOutputFile("pages_deleted.pdf")
                try {
                    doc.save(out)
                } catch (t: Throwable) {
                    out.delete()
                    throw t
                }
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        val cleanText = request.optionString("text", "CONFIDENTIAL").replace('\r', ' ').replace('\n', ' ').trim()
        if (cleanText.isBlank()) return@runPdfTool ToolExecutionResult.Error("Enter watermark text")
        init.ensureReady()
        val opacity = request.optionFloat("opacity", 0.25f).coerceIn(0.05f, 0.9f)
        val temp = saf.copyUriToTempFile(uri, "wm_")
        try {
            loadPdfDocument(temp).use { doc ->
                if (doc.numberOfPages == 0) {
                    return@runPdfTool ToolExecutionResult.Error("PDF has no pages")
                }
                if (doc.isEncrypted && doc.currentAccessPermission?.canModify() == false) {
                    return@runPdfTool ToolExecutionResult.Error("PDF is encrypted and restricts modifications")
                }
                if (doc.isEncrypted) {
                    doc.isAllSecurityToBeRemoved = true
                }
                val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = opacity }
                for (i in 0 until doc.numberOfPages) {
                    currentCoroutineContext().ensureActive()
                    val page = doc.getPage(i)
                    val box = page.mediaBox ?: PDRectangle.LETTER
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        cs.setGraphicsStateParameters(gs)
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA_BOLD, 44f)
                        cs.setNonStrokingColor(124f / 255f, 92f / 255f, 1f)
                        val m = Matrix.getRotateInstance(Math.toRadians(35.0), box.width * 0.25f, box.height * 0.35f)
                        cs.setTextMatrix(m)
                        try {
                            cs.showText(cleanText)
                        } catch (_: IllegalArgumentException) {
                            return@runPdfTool ToolExecutionResult.Error(
                                "Watermark text contains characters not supported by standard PDF font"
                            )
                        }
                        cs.endText()
                    }
                }
                val out = saf.createOutputFile("watermarked.pdf")
                try {
                    doc.save(out)
                } catch (t: Throwable) {
                    out.delete()
                    throw t
                }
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
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult = runPdfTool {
        val uri = request.inputUris.firstOrNull() ?: return@runPdfTool ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "cnt_")
        try {
            loadPdfDocument(temp).use { doc ->
                val lines = (0 until doc.numberOfPages).map { idx ->
                    val box = doc.getPage(idx).mediaBox ?: PDRectangle.LETTER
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
