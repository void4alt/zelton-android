package app.zelton.tools.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.min

data class PdfOutput(val name: String, val bytes: ByteArray)

object PdfEngine {

    fun merge(documents: List<ByteArray>): ByteArray {
        require(documents.isNotEmpty()) { "No PDFs to merge" }
        val merger = PDFMergerUtility()
        val output = ByteArrayOutputStream()
        documents.forEach { merger.addSource(ByteArrayInputStream(it)) }
        merger.destinationStream = output
        merger.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
        return output.toByteArray()
    }

    fun parsePageSpec(spec: String, pageCount: Int): List<Int> {
        val cleaned = spec.trim()
        if (cleaned.isEmpty()) return (1..pageCount).toList()
        val pages = sortedSetOf<Int>()
        cleaned.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
            if (part.contains('-')) {
                val (a, b) = part.split('-', limit = 2).map { it.trim().toIntOrNull() }
                val from = (a ?: 1).coerceIn(1, pageCount)
                val to = (b ?: pageCount).coerceIn(1, pageCount)
                (min(from, to)..max(from, to)).forEach { pages.add(it) }
            } else {
                val n = part.toIntOrNull() ?: throw IllegalArgumentException("Invalid page: $part")
                if (n in 1..pageCount) pages.add(n)
            }
        }
        require(pages.isNotEmpty()) { "No valid pages selected" }
        return pages.toList()
    }

    fun parseOrder(spec: String, pageCount: Int): List<Int> {
        if (spec.trim().isEmpty()) return (1..pageCount).toList()
        val order = spec.split(',').map { it.trim() }.filter { it.isNotEmpty() }.map { part ->
            part.toIntOrNull()?.takeIf { it in 1..pageCount } ?: throw IllegalArgumentException("Invalid page number: $part")
        }
        require(order.isNotEmpty()) { "Order is empty" }
        return order
    }

    fun split(document: ByteArray, ranges: String): List<PdfOutput> {
        PDDocument.load(ByteArrayInputStream(document)).use { source ->
            val pageCount = source.numberOfPages
            val parts = if (ranges.isBlank()) {
                (1..pageCount).map { listOf(it) }
            } else {
                ranges.split(';').map { it.trim() }.filter { it.isNotEmpty() }.map { parsePageSpec(it, pageCount) }
            }
            return parts.mapIndexed { index, pages ->
                PDDocument().use { target ->
                    pages.forEach { pageNumber -> target.importPage(source.getPage(pageNumber - 1)) }
                    val out = ByteArrayOutputStream()
                    target.save(out)
                    val label = if (pages.size == 1) "page-${pages.first()}" else "pages-${pages.first()}-${pages.last()}"
                    PdfOutput("split-${index + 1}-$label.pdf", out.toByteArray())
                }
            }
        }
    }

    fun rotate(document: ByteArray, degrees: Int, pageSpec: String = ""): ByteArray {
        PDDocument.load(ByteArrayInputStream(document)).use { doc ->
            val pages = parsePageSpec(pageSpec, doc.numberOfPages)
            pages.forEach { pageNumber ->
                val page = doc.getPage(pageNumber - 1)
                page.rotation = ((page.rotation + degrees) % 360 + 360) % 360
            }
            return save(doc)
        }
    }

    fun deletePages(document: ByteArray, spec: String): ByteArray {
        PDDocument.load(ByteArrayInputStream(document)).use { doc ->
            val pages = parsePageSpec(spec, doc.numberOfPages)
            require(pages.size < doc.numberOfPages) { "Cannot delete every page" }
            pages.sortedDescending().forEach { doc.removePage(it - 1) }
            return save(doc)
        }
    }

    fun reorder(document: ByteArray, orderSpec: String): ByteArray {
        PDDocument.load(ByteArrayInputStream(document)).use { source ->
            val order = parseOrder(orderSpec, source.numberOfPages)
            PDDocument().use { target ->
                order.forEach { target.importPage(source.getPage(it - 1)) }
                return save(target)
            }
        }
    }

    fun watermark(document: ByteArray, text: String, opacity: Float, fontSizePercent: Int = 8): ByteArray {
        PDDocument.load(ByteArrayInputStream(document)).use { doc ->
            doc.pages.forEach { page ->
                val width = page.mediaBox.width
                val height = page.mediaBox.height
                val fontSize = (width * (fontSizePercent.coerceIn(2, 30) / 100f)).coerceAtLeast(8f)
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
                    val gs = PDExtendedGraphicsState()
                    gs.nonStrokingAlphaConstant = opacity.coerceIn(0.02f, 1f)
                    gs.strokingAlphaConstant = opacity.coerceIn(0.02f, 1f)
                    stream.setGraphicsStateParameters(gs)
                    stream.setNonStrokingColor(0.45f, 0.45f, 0.5f)
                    stream.beginText()
                    stream.setFont(PDType1Font.HELVETICA_BOLD, fontSize)
                    val textWidth = PDType1Font.HELVETICA_BOLD.getStringWidth(text) / 1000f * fontSize
                    stream.setTextMatrix(Matrix.getRotateInstance(-Math.PI / 6, width / 2f - textWidth / 2f, height / 2f))
                    stream.showText(text)
                    stream.endText()
                }
            }
            return save(doc)
        }
    }

    fun extractText(document: ByteArray): String {
        PDDocument.load(ByteArrayInputStream(document)).use { doc ->
            return PDFTextStripper().apply { sortByPosition = true }.getText(doc)
        }
    }

    fun metadata(document: ByteArray): List<Pair<String, String>> {
        PDDocument.load(ByteArrayInputStream(document)).use { doc ->
            val rows = mutableListOf<Pair<String, String>>()
            val info = doc.documentInformation
            rows.add("Pages" to doc.numberOfPages.toString())
            rows.add("PDF version" to doc.version.toString())
            rows.add("Encrypted" to if (doc.isEncrypted) "Yes" else "No")
            if (doc.numberOfPages > 0) {
                val box = doc.getPage(0).mediaBox
                rows.add("Page size" to "%.0f x %.0f pt".format(box.width, box.height))
                rows.add("Page size (mm)" to "%.0f x %.0f mm".format(box.width * 25.4 / 72, box.height * 25.4 / 72))
            }
            fun add(value: String?, label: String) {
                if (!value.isNullOrBlank()) rows.add(label to value)
            }
            add(info.title, "Title")
            add(info.author, "Author")
            add(info.subject, "Subject")
            add(info.keywords, "Keywords")
            add(info.creator, "Creator")
            add(info.producer, "Producer")
            add(info.creationDate?.time?.toString(), "Created")
            add(info.modificationDate?.time?.toString(), "Modified")
            return rows
        }
    }

    fun pageCount(document: ByteArray): Int {
        PDDocument.load(ByteArrayInputStream(document)).use { return it.numberOfPages }
    }

    fun imagesToPdf(images: List<ByteArray>): ByteArray {
        require(images.isNotEmpty()) { "No images selected" }
        PDDocument().use { doc ->
            images.forEach { bytes ->
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: throw IllegalArgumentException("Could not decode an image")
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                val margin = 28f
                val availableW = PDRectangle.A4.width - 2 * margin
                val availableH = PDRectangle.A4.height - 2 * margin
                val scale = min(availableW / bitmap.width, availableH / bitmap.height)
                val drawW = bitmap.width * scale
                val drawH = bitmap.height * scale
                val x = (PDRectangle.A4.width - drawW) / 2f
                val y = (PDRectangle.A4.height - drawH) / 2f
                val image = LosslessFactory.createFromImage(doc, bitmap)
                PDPageContentStream(doc, page).use { stream ->
                    stream.drawImage(image, x, y, drawW, drawH)
                }
                bitmap.recycle()
            }
            return save(doc)
        }
    }

    fun imageToPdf(image: ByteArray): ByteArray = imagesToPdf(listOf(image))

    fun pdfToImages(context: Context, document: ByteArray, scale: Float, format: String): List<PdfOutput> {
        val temp = writeTemp(context, document, "render-src.pdf")
        val outputs = mutableListOf<PdfOutput>()
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (index in 0 until renderer.pageCount) {
                        renderer.openPage(index).use { page ->
                            val width = max(1, (page.width * scale).toInt())
                            val height = max(1, (page.height * scale).toInt())
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val out = ByteArrayOutputStream()
                            if (format.uppercase() == "JPEG") {
                                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                                outputs.add(PdfOutput("page-${index + 1}.jpg", out.toByteArray()))
                            } else {
                                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                                outputs.add(PdfOutput("page-${index + 1}.png", out.toByteArray()))
                            }
                            bitmap.recycle()
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }
        return outputs
    }

    fun compress(context: Context, document: ByteArray, scale: Float, jpegQuality: Int): ByteArray {
        val temp = writeTemp(context, document, "compress-src.pdf")
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    PDDocument().use { doc ->
                        for (index in 0 until renderer.pageCount) {
                            renderer.openPage(index).use { page ->
                                val width = max(1, (page.width * scale).toInt())
                                val height = max(1, (page.height * scale).toInt())
                                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                bitmap.eraseColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val jpeg = ByteArrayOutputStream()
                                bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(20, 95), jpeg)
                                val pdPage = PDPage(PDRectangle(page.width.toFloat(), page.height.toFloat()))
                                doc.addPage(pdPage)
                                val image = com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory.createFromStream(doc, ByteArrayInputStream(jpeg.toByteArray()))
                                PDPageContentStream(doc, pdPage).use { stream ->
                                    stream.drawImage(image, 0f, 0f, page.width.toFloat(), page.height.toFloat())
                                }
                                bitmap.recycle()
                            }
                        }
                        return save(doc)
                    }
                }
            }
        } finally {
            temp.delete()
        }
    }

    private fun writeTemp(context: Context, bytes: ByteArray, name: String): File {
        val file = File(context.cacheDir, name)
        file.writeBytes(bytes)
        return file
    }

    private fun save(doc: PDDocument): ByteArray {
        val out = ByteArrayOutputStream()
        doc.save(out)
        return out.toByteArray()
    }
}
