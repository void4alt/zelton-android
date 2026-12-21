package com.zelton.tools.pdf

import com.tom_roush.pdfbox.multipdf.LayerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

class PdfPageNumbersTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.pageNumbers
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "pnum_")
        return try {
            val pos = request.optionString("position", "Bottom Center")
            val fmt = request.optionString("format", "Page 1 of N")
            val startNum = request.optionString("startNumber", "1").toIntOrNull()?.coerceAtLeast(1) ?: 1
            PDDocument.load(temp).use { doc ->
                val total = doc.numberOfPages
                val font = PDType1Font.HELVETICA
                val fontSize = 10f
                for (i in 0 until total) {
                    val page = doc.getPage(i)
                    val box = page.mediaBox ?: PDRectangle.A4
                    val num = startNum + i
                    val label = when (fmt) {
                        "1" -> "$num"
                        "Page 1" -> "Page $num"
                        "1 / N" -> "$num / ${startNum + total - 1}"
                        else -> "Page $num of ${startNum + total - 1}"
                    }
                    val textWidth = font.getStringWidth(label) / 1000f * fontSize
                    val x = when {
                        pos.contains("Right") -> (box.upperRightX - 36f - textWidth).coerceAtLeast(box.lowerLeftX + 18f)
                        else -> box.lowerLeftX + (box.width - textWidth) / 2f
                    }
                    val y = if (pos.startsWith("Top")) box.upperRightY - 26f else box.lowerLeftY + 20f
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        cs.beginText()
                        cs.setFont(font, fontSize)
                        cs.newLineAtOffset(x, y)
                        cs.showText(label)
                        cs.endText()
                    }
                }
                val out = saf.createOutputFile("numbered.pdf")
                doc.save(out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                    stats = listOf(StatItem("Pages", total.toString())),
                    message = "Added page numbers to $total page(s)"
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("Failed to add page numbers: ${e.message}")
        } finally {
            temp.delete()
        }
    }
}

class PdfProtectTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.protect
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        val password = request.optionString("password", "").trim()
        if (password.isEmpty()) return ToolExecutionResult.Error("Enter a password to protect the PDF")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "prot_")
        return try {
            PDDocument.load(temp).use { doc ->
                val ap = AccessPermission()
                val policy = StandardProtectionPolicy(password, password, ap).apply {
                    encryptionKeyLength = 128
                }
                doc.protect(policy)
                val out = saf.createOutputFile("protected.pdf")
                doc.save(out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                    stats = listOf(StatItem("Encryption", "AES-128"), StatItem("Pages", doc.numberOfPages.toString())),
                    message = "PDF password-protected"
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("PDF protection failed: ${e.message}")
        } finally {
            temp.delete()
        }
    }
}

class PdfUnlockTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.unlock
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        val password = request.optionString("password", "")
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "unlk_")
        return try {
            PDDocument.load(temp, password).use { doc ->
                doc.isAllSecurityToBeRemoved = true
                val out = saf.createOutputFile("unlocked.pdf")
                doc.save(out)
                ToolExecutionResult.FileOutput(
                    files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                    stats = listOf(StatItem("Pages", doc.numberOfPages.toString()), StatItem("Security", "Removed")),
                    message = "Unlocked PDF saved"
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: InvalidPasswordException) {
            ToolExecutionResult.Error("Incorrect password for this PDF")
        } catch (e: Exception) {
            ToolExecutionResult.Error("PDF unlock failed: ${e.message}")
        } finally {
            temp.delete()
        }
    }
}

class PdfTextSearchTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.textSearch
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        val query = request.optionString("query", "").trim()
        if (query.isEmpty()) return ToolExecutionResult.Error("Enter a search query")
        val caseSensitive = request.optionBoolean("caseSensitive", false)
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "srch_")
        return try {
            PDDocument.load(temp).use { doc ->
                val stripper = PDFTextStripper()
                val hits = mutableListOf<String>()
                var pagesWithHits = 0
                for (p in 1..doc.numberOfPages) {
                    stripper.startPage = p
                    stripper.endPage = p
                    val pageLines = stripper.getText(doc).lines()
                    val matching = pageLines.filter { ln ->
                        ln.contains(query, ignoreCase = !caseSensitive)
                    }
                    if (matching.isNotEmpty()) {
                        pagesWithHits++
                        matching.forEach { ln -> hits.add("Page $p: ${ln.trim()}") }
                    }
                }
                val text = if (hits.isEmpty()) {
                    "No matches found for \"$query\" across ${doc.numberOfPages} page(s)."
                } else {
                    "Found ${hits.size} matching line(s) on $pagesWithHits of ${doc.numberOfPages} page(s):\n\n" + hits.joinToString("\n")
                }
                ToolExecutionResult.TextOutput(
                    text = text,
                    stats = listOf(StatItem("Hits", hits.size.toString()), StatItem("Pages", "$pagesWithHits/${doc.numberOfPages}"))
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("PDF search failed: ${e.message}")
        } finally {
            temp.delete()
        }
    }
}

class PdfPageSizeConverterTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.pageSize
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        val targetRect = when (request.optionString("targetSize", "A4")) {
            "Letter" -> PDRectangle.LETTER
            "Legal" -> PDRectangle.LEGAL
            "A5" -> PDRectangle.A5
            else -> PDRectangle.A4
        }
        init.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "psize_")
        return try {
            PDDocument.load(temp).use { srcDoc ->
                PDDocument().use { dstDoc ->
                    val layerUtil = LayerUtility(dstDoc)
                    for (i in 0 until srcDoc.numberOfPages) {
                        val srcPage = srcDoc.getPage(i)
                        val srcBox = srcPage.cropBox ?: srcPage.mediaBox ?: PDRectangle.A4
                        val newPage = PDPage(targetRect)
                        dstDoc.addPage(newPage)
                        val form = layerUtil.importPageAsForm(srcDoc, i)
                        val scale = min(targetRect.width / max(srcBox.width, 1f), targetRect.height / max(srcBox.height, 1f))
                        val dx = (targetRect.width - srcBox.width * scale) / 2f
                        val dy = (targetRect.height - srcBox.height * scale) / 2f
                        PDPageContentStream(dstDoc, newPage).use { cs ->
                            cs.saveGraphicsState()
                            cs.transform(Matrix.getTranslateInstance(dx, dy))
                            cs.transform(Matrix.getScaleInstance(scale, scale))
                            cs.drawForm(form)
                            cs.restoreGraphicsState()
                        }
                    }
                    val out = saf.createOutputFile("resized_${request.optionString("targetSize", "A4").lowercase()}.pdf")
                    dstDoc.save(out)
                    ToolExecutionResult.FileOutput(
                        files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                        stats = listOf(StatItem("Pages", dstDoc.numberOfPages.toString()), StatItem("Size", request.optionString("targetSize", "A4"))),
                        message = "Converted ${dstDoc.numberOfPages} page(s) to ${request.optionString("targetSize", "A4")}"
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("Page size conversion failed: ${e.message}")
        } finally {
            temp.delete()
        }
    }
}

class PdfCompareTool @Inject constructor(
    private val saf: SafFileHelper,
    private val init: PdfBoxInitializer
) : ZeltonTool {
    override val definition = PdfDescriptors.compare
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.inputUris.size < 2) return ToolExecutionResult.Error("Select 2 PDF files to compare")
        init.ensureReady()
        val f1 = saf.copyUriToTempFile(request.inputUris[0], "cmp1_")
        val f2 = saf.copyUriToTempFile(request.inputUris[1], "cmp2_")
        return try {
            fun extractPages(file: java.io.File): List<String> = PDDocument.load(file).use { doc ->
                val stripper = PDFTextStripper()
                (1..doc.numberOfPages).map { p ->
                    stripper.startPage = p
                    stripper.endPage = p
                    stripper.getText(doc).trim()
                }
            }
            val pages1 = extractPages(f1)
            val pages2 = extractPages(f2)
            val maxPages = max(pages1.size, pages2.size)
            var samePages = 0
            var diffPages = 0
            val report = buildString {
                appendLine("PDF Comparison")
                appendLine("File A Pages: ${pages1.size} · File B Pages: ${pages2.size}")
                appendLine()
                for (i in 0 until maxPages) {
                    val a = pages1.getOrNull(i)
                    val b = pages2.getOrNull(i)
                    when {
                        a == null -> {
                            diffPages++
                            appendLine("Page ${i + 1}: ADDED in File B (${b?.length ?: 0} chars)")
                        }
                        b == null -> {
                            diffPages++
                            appendLine("Page ${i + 1}: REMOVED in File B (${a.length} chars)")
                        }
                        a == b -> {
                            samePages++
                            appendLine("Page ${i + 1}: Identical")
                        }
                        else -> {
                            diffPages++
                            val aLines = a.lines().toSet()
                            val bLines = b.lines().toSet()
                            val added = (bLines - aLines).take(3)
                            val removed = (aLines - bLines).take(3)
                            appendLine("Page ${i + 1}: CHANGED (${a.length} -> ${b.length} chars)")
                            removed.forEach { appendLine("  - $it") }
                            added.forEach { appendLine("  + $it") }
                        }
                    }
                }
            }.trimEnd()
            ToolExecutionResult.TextOutput(
                text = report,
                stats = listOf(StatItem("Identical", samePages.toString()), StatItem("Changed", diffPages.toString()))
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            ToolExecutionResult.Error("PDF comparison failed: ${e.message}")
        } finally {
            f1.delete()
            f2.delete()
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PdfExtraToolsBindModule {
    @Binds @IntoMap @StringKey("pdf_page_numbers") abstract fun b13(t: PdfPageNumbersTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_protect") abstract fun b14(t: PdfProtectTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_unlock") abstract fun b15(t: PdfUnlockTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_text_search") abstract fun b16(t: PdfTextSearchTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_page_size") abstract fun b17(t: PdfPageSizeConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("pdf_compare") abstract fun b18(t: PdfCompareTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object PdfExtraDescriptorsModule {
    @Provides @IntoSet fun d13(): ToolDefinition = PdfDescriptors.pageNumbers
    @Provides @IntoSet fun d14(): ToolDefinition = PdfDescriptors.protect
    @Provides @IntoSet fun d15(): ToolDefinition = PdfDescriptors.unlock
    @Provides @IntoSet fun d16(): ToolDefinition = PdfDescriptors.textSearch
    @Provides @IntoSet fun d17(): ToolDefinition = PdfDescriptors.pageSize
    @Provides @IntoSet fun d18(): ToolDefinition = PdfDescriptors.compare
}
