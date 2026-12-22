package com.zelton.tools.documents

import android.graphics.Color
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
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
import com.zelton.tools.pdf.PdfBoxInitializer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoMap
import dagger.multibindings.StringKey
import java.io.File
import java.util.Locale
import javax.inject.Inject

object DocumentDescriptors {
    val docxToPdf = ToolDefinition(
        id = "doc_docx_to_pdf",
        name = "Word (DOCX) to PDF",
        shortDescription = "Convert .docx Word documents into clean paginated PDF files offline",
        category = ToolCategory.DOCUMENTS,
        tags = listOf("docx", "word", "pdf", "convert", "document"),
        inputType = ToolInputType.FILE,
        outputType = ToolOutputType.PDF,
        popularRank = 14,
        addedOrder = 130,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("docx"),
        options = listOf(
            ToolOption.SelectOption("pageSize", "Page Size", listOf("A4 (595×842)", "US Letter (612×792)"), "A4 (595×842)")
        ),
        actionLabel = "Convert DOCX to PDF",
        usageGuide = "Select a .docx file. Extracts paragraphs and headings from ECMA-376 OOXML and renders a paginated PDF.",
        supportedFormatsLabel = "Input: .docx · Output: .pdf",
        relatedToolIds = listOf("doc_pdf_to_docx", "pdf_merge", "pdf_compress")
    )

    val pdfToDocx = ToolDefinition(
        id = "doc_pdf_to_docx",
        name = "PDF to Word (DOCX)",
        shortDescription = "Extract text per PDF page into an editable .docx Word document",
        category = ToolCategory.DOCUMENTS,
        tags = listOf("pdf", "docx", "word", "convert", "editable"),
        inputType = ToolInputType.PDF,
        outputType = ToolOutputType.FILE,
        popularRank = 15,
        addedOrder = 131,
        specialUiKey = "pdf_doc_pro",
        supportedExtensions = listOf("pdf"),
        actionLabel = "Convert PDF to DOCX",
        usageGuide = "Select a text-based PDF to convert its pages into an editable Word (.docx) document.",
        supportedFormatsLabel = "Input: .pdf · Output: .docx",
        relatedToolIds = listOf("doc_docx_to_pdf", "pdf_extract_text", "pdf_text_search")
    )

    val resumeBuilder = ToolDefinition(
        id = "doc_resume_builder",
        name = "Resume / CV Builder",
        shortDescription = "Build a structured ATS-friendly Resume PDF & text copy locally",
        category = ToolCategory.DOCUMENTS,
        tags = listOf("resume", "cv", "pdf", "job", "student"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.PDF,
        popularRank = 17,
        addedOrder = 132,
        specialUiKey = "pdf_doc_pro",
        sampleInput = "Name: Aarav Kulkarni\nTitle: Computer Engineering Undergraduate\nContact: aarav@example.edu | +91-9876543210 | Pune, IN\nSummary: Built offline-first Android apps in Kotlin & Jetpack Compose.\nEducation: B.E. Computer Engineering (CGPA 8.9/10), 2023–2027\nSkills: Kotlin, Jetpack Compose, SQL, Python, Git\nProjects: Zelton Local Utility Suite | Campus Attendance Tracker\nExperience: Android Intern at HoneyLab (May–Jul 2026)",
        options = listOf(
            ToolOption.SelectOption("accent", "Accent Style", listOf("Classic Slate", "Honey Amber", "Academic Navy"), "Academic Navy")
        ),
        actionLabel = "Generate Resume PDF",
        usageGuide = "Fill or edit the labeled sections (Name, Title, Contact, Summary, Education, Skills, Projects, Experience) to generate a formatted PDF.",
        relatedToolIds = listOf("doc_cover_letter", "doc_docx_to_pdf", "image_id_photo")
    )

    val coverLetter = ToolDefinition(
        id = "doc_cover_letter",
        name = "Cover Letter Generator",
        shortDescription = "Compose a tailored professional cover letter with instant PDF/TXT export",
        category = ToolCategory.DOCUMENTS,
        tags = listOf("cover letter", "job", "internship", "writing"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 29,
        addedOrder = 133,
        specialUiKey = "pdf_doc_pro",
        options = listOf(
            ToolOption.TextOption("applicant", "Your Name", "Aarav Kulkarni", "Aarav Kulkarni"),
            ToolOption.TextOption("role", "Target Role", "Android Engineering Intern", "Android Engineering Intern"),
            ToolOption.TextOption("company", "Company / Organization", "HoneyLab Systems", "HoneyLab Systems"),
            ToolOption.TextOption("highlights", "Key Skills & Achievement", "Kotlin, Jetpack Compose, and building a 200-tool offline Android suite", "Kotlin, Jetpack Compose, and building local-first mobile apps"),
            ToolOption.SelectOption("tone", "Tone", listOf("Professional", "Enthusiastic", "Academic / Research"), "Professional")
        ),
        actionLabel = "Generate Cover Letter",
        usageGuide = "Enter your name, role, company, and key highlights to generate a crisp, editable cover letter.",
        relatedToolIds = listOf("doc_resume_builder", "text_word_count", "doc_citation_gen")
    )

    val citationGen = ToolDefinition(
        id = "doc_citation_gen",
        name = "Citation Generator",
        shortDescription = "Format academic citations in APA 7, MLA 9, Chicago 17, IEEE & Harvard",
        category = ToolCategory.DOCUMENTS,
        tags = listOf("citation", "apa", "mla", "chicago", "ieee", "harvard"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 21,
        addedOrder = 134,
        specialUiKey = "pdf_doc_pro",
        options = listOf(
            ToolOption.SelectOption("style", "Citation Style", listOf("APA 7", "MLA 9", "Chicago 17", "IEEE", "Harvard", "All Styles"), "APA 7"),
            ToolOption.SelectOption("sourceType", "Source Type", listOf("Journal Article", "Book", "Website"), "Journal Article"),
            ToolOption.TextOption("author", "Author (Last, First)", "Knuth, Donald E.", "Knuth, Donald E."),
            ToolOption.TextOption("title", "Title", "The Art of Computer Programming", "Structured Programming with go to Statements"),
            ToolOption.TextOption("container", "Journal / Publisher / Site", "ACM Computing Surveys", "ACM Computing Surveys"),
            ToolOption.TextOption("year", "Year", "1974", "1974"),
            ToolOption.TextOption("urlOrPages", "Pages / Vol / URL", "Vol. 6(4), pp. 261-301", "Vol. 6(4), pp. 261-301")
        ),
        actionLabel = "Format Citation",
        usageGuide = "Fill author, title, publication, year, and pages/URL. Choose 'All Styles' to compare APA, MLA, Chicago, IEEE & Harvard side-by-side.",
        relatedToolIds = listOf("doc_bibliography_gen", "text_word_count", "doc_cover_letter")
    )

    val bibliographyGen = ToolDefinition(
        id = "doc_bibliography_gen",
        name = "Bibliography Generator",
        shortDescription = "Compile sorted multi-source bibliographies in APA/MLA/Chicago/IEEE/Harvard or BibTeX",
        category = ToolCategory.DOCUMENTS,
        tags = listOf("bibliography", "references", "bibtex", "apa", "mla", "ieee"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 25,
        addedOrder = 135,
        specialUiKey = "pdf_doc_pro",
        sampleInput = "Knuth, Donald E. | Structured Programming | ACM Computing Surveys | 1974 | pp. 261-301\nCormen, Thomas H. | Introduction to Algorithms | MIT Press | 2022 | 4th ed.\nBerners-Lee, Tim | Information Management: A Proposal | CERN | 1989 | https://www.w3.org/History/1989/proposal.html",
        options = listOf(
            ToolOption.SelectOption("style", "Bibliography Style", listOf("APA 7", "MLA 9", "Chicago 17", "IEEE", "Harvard", "BibTeX"), "APA 7")
        ),
        actionLabel = "Generate Bibliography",
        usageGuide = "Enter one source per line as: Author | Title | PublisherOrJournal | Year | PagesOrURL.",
        relatedToolIds = listOf("doc_citation_gen", "text_word_count", "doc_docx_to_pdf")
    )

    val all = listOf(docxToPdf, pdfToDocx, resumeBuilder, coverLetter, citationGen, bibliographyGen)
}

private fun sanitizeWinAnsi(raw: String): String {
    val sb = StringBuilder(raw.length)
    for (ch in raw) {
        when (ch) {
            '\u2014', '\u2013' -> sb.append('-')
            '\u2018', '\u2019' -> sb.append('\'')
            '\u201C', '\u201D' -> sb.append('"')
            '\u2022', '\u00B7' -> sb.append('*')
            '\u00A0' -> sb.append(' ')
            '\t' -> sb.append("  ")
            else -> if (ch.code in 32..126 || ch.code in 160..255) sb.append(ch) else sb.append(' ')
        }
    }
    return sb.toString()
}

internal fun renderParagraphsToPdf(
    paragraphs: List<DocxParagraph>,
    outFile: File,
    pageWidth: Int = 595,
    pageHeight: Int = 842,
    headerBanner: String? = null,
    accentColor: Int = Color.rgb(30, 58, 138)
): Int {
    val margin = 48f
    val maxTextWidth = pageWidth - margin * 2
    val bodyFont = PDType1Font.HELVETICA
    val headingFont = PDType1Font.HELVETICA_BOLD
    val accentR = Color.red(accentColor)
    val accentG = Color.green(accentColor)
    val accentB = Color.blue(accentColor)

    PDDocument().use { pdf ->
        var pageNum = 1
        var page = PDPage(PDRectangle(pageWidth.toFloat(), pageHeight.toFloat()))
        pdf.addPage(page)
        var cs = PDPageContentStream(pdf, page)
        var y = pageHeight - margin

        fun drawTextLine(text: String, font: PDType1Font, size: Float, xPos: Float, yBaseline: Float, r: Int, g: Int, b: Int) {
            val safe = sanitizeWinAnsi(text)
            if (safe.isEmpty()) return
            cs.beginText()
            cs.setFont(font, size)
            cs.setNonStrokingColor(r, g, b)
            cs.newLineAtOffset(xPos, yBaseline)
            cs.showText(safe)
            cs.endText()
        }

        fun measure(text: String, font: PDType1Font, size: Float): Float {
            val safe = sanitizeWinAnsi(text)
            return if (safe.isEmpty()) 0f else font.getStringWidth(safe) / 1000f * size
        }

        fun newPage() {
            cs.close()
            pageNum++
            page = PDPage(PDRectangle(pageWidth.toFloat(), pageHeight.toFloat()))
            pdf.addPage(page)
            cs = PDPageContentStream(pdf, page)
            y = pageHeight - margin
        }

        if (!headerBanner.isNullOrBlank()) {
            drawTextLine(headerBanner, headingFont, 18f, margin, y - 14f, accentR, accentG, accentB)
            y -= 24f
            cs.setStrokingColor(accentR, accentG, accentB)
            cs.setLineWidth(1.5f)
            cs.moveTo(margin, y)
            cs.lineTo(pageWidth - margin, y)
            cs.stroke()
            y -= 18f
        }

        for (p in paragraphs) {
            val font = if (p.isHeading) headingFont else bodyFont
            val fontSize = if (p.isHeading) 14.5f else 11f
            val lineHeight = if (p.isHeading) 20f else 16f
            val (r, g, b) = if (p.isHeading) Triple(accentR, accentG, accentB) else Triple(30, 30, 30)
            val rawLines = p.text.split('\n')
            for (rawLine in rawLines) {
                val words = rawLine.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isEmpty()) {
                    y -= lineHeight * 0.6f
                    continue
                }
                val current = StringBuilder()
                for (word in words) {
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (measure(candidate, font, fontSize) <= maxTextWidth) {
                        current.clear()
                        current.append(candidate)
                    } else {
                        if (y - lineHeight < margin) newPage()
                        drawTextLine(current.toString(), font, fontSize, margin, y, r, g, b)
                        y -= lineHeight
                        current.clear()
                        current.append(word)
                    }
                }
                if (current.isNotEmpty()) {
                    if (y - lineHeight < margin) newPage()
                    drawTextLine(current.toString(), font, fontSize, margin, y, r, g, b)
                    y -= lineHeight
                }
            }
            y -= if (p.isHeading) 6f else 8f
        }

        cs.close()
        pdf.save(outFile)
        return pageNum
    }
}

class DocxToPdfTool @Inject constructor(
    private val saf: SafFileHelper,
    private val pdfInit: PdfBoxInitializer
) : ZeltonTool {
    override val definition = DocumentDescriptors.docxToPdf
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a .docx Word file")
        pdfInit.ensureReady()
        val isLetter = request.optionString("pageSize", "").contains("Letter")
        val w = if (isLetter) 612 else 595
        val h = if (isLetter) 792 else 842
        return try {
            onProgress(0.2f, "Reading DOCX XML…")
            val paragraphs = saf.openInputStream(uri)?.use { OoxmlDocxCodec.extractParagraphs(it) }
                ?: return ToolExecutionResult.Error("Cannot open selected DOCX file")
            if (paragraphs.isEmpty()) return ToolExecutionResult.Error("DOCX document contained no readable text paragraphs")
            onProgress(0.7f, "Rendering PDF pages…")
            val meta = saf.inspectUri(uri)
            val base = meta.displayName.substringBeforeLast('.').ifBlank { "document" }
            val out = saf.createOutputFile("${base}.pdf")
            val pages = renderParagraphsToPdf(paragraphs, out, pageWidth = w, pageHeight = h)
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
                stats = listOf(StatItem("Paragraphs", paragraphs.size.toString()), StatItem("Pages", pages.toString())),
                message = "Converted DOCX to $pages-page PDF"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("DOCX to PDF failed: ${e.message}")
        }
    }
}

class PdfToDocxTool @Inject constructor(
    private val saf: SafFileHelper,
    private val pdfInit: PdfBoxInitializer
) : ZeltonTool {
    override val definition = DocumentDescriptors.pdfToDocx
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val uri = request.inputUris.firstOrNull() ?: return ToolExecutionResult.Error("Select a PDF file")
        pdfInit.ensureReady()
        val temp = saf.copyUriToTempFile(uri, "pdf2docx_")
        return try {
            onProgress(0.2f, "Extracting PDF text…")
            val paragraphs = mutableListOf<DocxParagraph>()
            var pageCount = 0
            PDDocument.load(temp, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                pageCount = doc.numberOfPages
                val stripper = PDFTextStripper()
                for (p in 1..pageCount) {
                    stripper.startPage = p
                    stripper.endPage = p
                    val pageText = stripper.getText(doc).trim()
                    if (pageText.isNotEmpty()) {
                        if (pageCount > 1) paragraphs.add(DocxParagraph("Page $p", isHeading = true))
                        pageText.split(Regex("\r?\n\r?\n")).forEach { block ->
                            val clean = block.trim()
                            if (clean.isNotEmpty()) paragraphs.add(DocxParagraph(clean))
                        }
                    }
                }
            }
            if (paragraphs.isEmpty()) return ToolExecutionResult.Error("PDF contains no selectable text (it may be scanned images)")
            onProgress(0.75f, "Packaging DOCX…")
            val meta = saf.inspectUri(uri)
            val base = meta.displayName.substringBeforeLast('.').ifBlank { "document" }
            val out = saf.createOutputFile("${base}.docx")
            OoxmlDocxCodec.writeDocx(paragraphs, out)
            ToolExecutionResult.FileOutput(
                files = listOf(
                    GeneratedFile(
                        filePath = out.absolutePath,
                        displayName = out.name,
                        mimeType = SafFileHelper.inferMimeType("a.docx"),
                        sizeBytes = out.length()
                    )
                ),
                stats = listOf(StatItem("Pages", pageCount.toString()), StatItem("Paragraphs", paragraphs.size.toString())),
                message = "Converted $pageCount-page PDF to DOCX"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("PDF to DOCX failed: ${e.message}")
        } finally {
            temp.delete()
        }
    }
}

class ResumeBuilderTool @Inject constructor(
    private val saf: SafFileHelper,
    private val pdfInit: PdfBoxInitializer
) : ZeltonTool {
    override val definition = DocumentDescriptors.resumeBuilder
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter your resume sections")
        pdfInit.ensureReady()
        val accent = when (request.optionString("accent", "Academic Navy")) {
            "Honey Amber" -> Color.rgb(180, 105, 14)
            "Classic Slate" -> Color.rgb(51, 65, 85)
            else -> Color.rgb(30, 58, 138)
        }
        val lines = request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var nameHeader = "Curriculum Vitae"
        val paragraphs = mutableListOf<DocxParagraph>()
        lines.forEach { line ->
            val colon = line.indexOf(':')
            if (colon > 0) {
                val key = line.substring(0, colon).trim()
                val value = line.substring(colon + 1).trim()
                if (key.equals("Name", true)) {
                    nameHeader = value
                } else {
                    paragraphs.add(DocxParagraph(key.uppercase(Locale.ROOT), isHeading = true))
                    paragraphs.add(DocxParagraph(value))
                }
            } else {
                paragraphs.add(DocxParagraph(line))
            }
        }
        val out = saf.createOutputFile("zelton_resume.pdf")
        val pages = renderParagraphsToPdf(paragraphs, out, headerBanner = nameHeader, accentColor = accent)
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(out.absolutePath, out.name, "application/pdf", out.length())),
            stats = listOf(StatItem("Pages", pages.toString()), StatItem("Size", SafFileHelper.formatBytes(out.length()))),
            message = "Generated Resume PDF ($pages page)"
        )
    }
}

class CoverLetterGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DocumentDescriptors.coverLetter
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val applicant = request.optionString("applicant", "Applicant").ifBlank { "Applicant" }
        val role = request.optionString("role", "Engineering Role").ifBlank { "Engineering Role" }
        val company = request.optionString("company", "Hiring Team").ifBlank { "your organization" }
        val highlights = request.optionString("highlights", "technical problem-solving and software engineering")
        val tone = request.optionString("tone", "Professional")
        val opener = when (tone) {
            "Enthusiastic" -> "I am excited to apply for the $role position at $company!"
            "Academic / Research" -> "I am writing to express my strong interest in the $role opportunity at $company."
            else -> "Please accept this letter as my application for the $role position at $company."
        }
        val letter = """
            Dear Hiring Manager at $company,

            $opener With hands-on experience in $highlights, I am confident in my ability to contribute meaningfully to your team from day one.

            In my recent projects, I have focused on writing clean, reliable, and well-tested solutions while collaborating effectively under tight deadlines. I particularly value $company's commitment to engineering quality and user-focused design, and I welcome the opportunity to bring that same rigor to the $role role.

            Thank you for considering my application. I look forward to discussing how my background aligns with your team's goals.

            Sincerely,
            $applicant
        """.trimIndent()
        return ToolExecutionResult.TextOutput(
            text = letter,
            stats = listOf(StatItem("Words", letter.split(Regex("\\s+")).size.toString()))
        )
    }
}

internal fun formatCitationEntry(
    style: String,
    sourceType: String,
    author: String,
    title: String,
    container: String,
    year: String,
    extra: String
): String {
    val cleanAuthor = author.trim().ifBlank { "Unknown Author" }
    val cleanTitle = title.trim().ifBlank { "Untitled" }
    val cleanContainer = container.trim().ifBlank { "Publisher" }
    val cleanYear = year.trim().ifBlank { "n.d." }
    val cleanExtra = extra.trim()
    val extraSuffix = if (cleanExtra.isNotEmpty()) " $cleanExtra." else ""

    return when (style) {
        "APA 7" -> "$cleanAuthor ($cleanYear). $cleanTitle. $cleanContainer.$extraSuffix".replace("..", ".")
        "MLA 9" -> {
            val formattedTitle = if (sourceType == "Book") cleanTitle else "\"$cleanTitle.\""
            "$cleanAuthor. $formattedTitle $cleanContainer, $cleanYear${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        }
        "Chicago 17" -> "$cleanAuthor. $cleanYear. \"$cleanTitle.\" $cleanContainer${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        "IEEE" -> "$cleanAuthor, \"$cleanTitle,\" $cleanContainer, $cleanYear${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        "Harvard" -> "$cleanAuthor ($cleanYear) '$cleanTitle', $cleanContainer${if (cleanExtra.isNotEmpty()) ", $cleanExtra" else ""}."
        else -> {
            val key = cleanAuthor.substringBefore(',').lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "") + cleanYear
            val entryType = when (sourceType) {
                "Book" -> "@book"
                "Website" -> "@misc"
                else -> "@article"
            }
            "$entryType{$key,\n  author = {$cleanAuthor},\n  title = {$cleanTitle},\n  journal = {$cleanContainer},\n  year = {$cleanYear},\n  note = {$cleanExtra}\n}"
        }
    }
}

class CitationGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DocumentDescriptors.citationGen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val style = request.optionString("style", "APA 7")
        val sourceType = request.optionString("sourceType", "Journal Article")
        val author = request.optionString("author", "")
        val title = request.optionString("title", "")
        val container = request.optionString("container", "")
        val year = request.optionString("year", "")
        val extra = request.optionString("urlOrPages", "")
        if (title.isBlank() && author.isBlank()) return ToolExecutionResult.Error("Provide at least Author or Title")

        val text = if (style == "All Styles") {
            listOf("APA 7", "MLA 9", "Chicago 17", "IEEE", "Harvard").joinToString("\n\n") { s ->
                "[$s]\n${formatCitationEntry(s, sourceType, author, title, container, year, extra)}"
            }
        } else {
            formatCitationEntry(style, sourceType, author, title, container, year, extra)
        }
        return ToolExecutionResult.TextOutput(text)
    }
}

class BibliographyGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DocumentDescriptors.bibliographyGen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter sources as: Author | Title | Publication | Year | PagesOrURL")
        val style = request.optionString("style", "APA 7")
        val lines = request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val formatted = lines.mapIndexed { idx, line ->
            val p = line.split('|').map { it.trim() }
            if (p.size < 3) return ToolExecutionResult.Error("Line ${idx + 1}: expected at least 'Author | Title | Publication | Year'", idx + 1)
            val entry = formatCitationEntry(
                style = style,
                sourceType = "Journal Article",
                author = p[0],
                title = p[1],
                container = p[2],
                year = p.getOrElse(3) { "n.d." },
                extra = p.getOrElse(4) { "" }
            )
            p[0] to entry
        }.let { list ->
            if (style == "IEEE") {
                list.mapIndexed { i, (_, e) -> "[${i + 1}] $e" }
            } else {
                list.sortedBy { it.first.lowercase(Locale.ROOT) }.map { it.second }
            }
        }
        val out = formatted.joinToString("\n\n")
        return ToolExecutionResult.TextOutput(
            text = out,
            extension = if (style == "BibTeX") "bib" else "txt",
            stats = listOf(StatItem("Sources", formatted.size.toString()), StatItem("Style", style))
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DocumentToolsBindModule {
    @Binds @IntoMap @StringKey("doc_docx_to_pdf") abstract fun b1(t: DocxToPdfTool): ZeltonTool
    @Binds @IntoMap @StringKey("doc_pdf_to_docx") abstract fun b2(t: PdfToDocxTool): ZeltonTool
    @Binds @IntoMap @StringKey("doc_resume_builder") abstract fun b3(t: ResumeBuilderTool): ZeltonTool
    @Binds @IntoMap @StringKey("doc_cover_letter") abstract fun b4(t: CoverLetterGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("doc_citation_gen") abstract fun b5(t: CitationGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("doc_bibliography_gen") abstract fun b6(t: BibliographyGeneratorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object DocumentDescriptorsModule {
    @Provides
    @ElementsIntoSet
    fun provideDocumentDescriptors(): Set<ToolDefinition> = DocumentDescriptors.all.toSet()
}
