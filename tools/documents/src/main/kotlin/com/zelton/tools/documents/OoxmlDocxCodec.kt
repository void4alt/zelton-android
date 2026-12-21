package com.zelton.tools.documents

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class DocxParagraph(
    val text: String,
    val isHeading: Boolean = false
)

object OoxmlDocxCodec {
    fun extractParagraphs(input: InputStream): List<DocxParagraph> {
        var docXml: String? = null
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.equals("word/document.xml", ignoreCase = true)) {
                    docXml = zis.readBytes().toString(Charsets.UTF_8)
                    break
                }
                entry = zis.nextEntry
            }
        }
        val xml = docXml ?: throw IllegalArgumentException("Not a valid DOCX package (missing word/document.xml)")
        return parseDocumentXml(xml)
    }

    fun parseDocumentXml(xml: String): List<DocxParagraph> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        val paragraphs = mutableListOf<DocxParagraph>()
        val currentText = StringBuilder()
        var inParagraph = false
        var inText = false
        var isHeading = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "p" -> {
                            inParagraph = true
                            currentText.setLength(0)
                            isHeading = false
                        }
                        "pStyle" -> {
                            if (inParagraph) {
                                val valAttr = parser.getAttributeValue(null, "val")
                                    ?: (0 until parser.attributeCount).firstNotNullOfOrNull { idx ->
                                        if (parser.getAttributeName(idx) == "val") parser.getAttributeValue(idx) else null
                                    }
                                if (valAttr != null && (valAttr.startsWith("Heading", true) || valAttr.equals("Title", true))) {
                                    isHeading = true
                                }
                            }
                        }
                        "t" -> if (inParagraph) inText = true
                        "tab" -> if (inParagraph) currentText.append("    ")
                        "br" -> if (inParagraph) currentText.append('\n')
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inParagraph && inText) {
                        currentText.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inText = false
                        "p" -> {
                            if (inParagraph) {
                                val line = currentText.toString().trimEnd()
                                if (line.isNotBlank()) {
                                    paragraphs.add(DocxParagraph(line, isHeading))
                                }
                                inParagraph = false
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return paragraphs
    }

    fun writeDocx(paragraphs: List<DocxParagraph>, outFile: File) {
        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>
        """.trimIndent()

        val rootRels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        val docBody = buildString {
            paragraphs.forEach { p ->
                val lines = p.text.split('\n')
                append("<w:p>")
                if (p.isHeading) {
                    append("<w:r><w:rPr><w:b/><w:sz w:val=\"28\"/></w:rPr><w:t xml:space=\"preserve\">${escapeXml(p.text)}</w:t></w:r>")
                } else {
                    lines.forEachIndexed { idx, ln ->
                        if (idx > 0) append("<w:r><w:br/></w:r>")
                        append("<w:r><w:t xml:space=\"preserve\">${escapeXml(ln)}</w:t></w:r>")
                    }
                }
                append("</w:p>")
            }
        }

        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                $docBody
                <w:sectPr><w:pgSz w:w="12240" w:h="15840"/></w:sectPr>
              </w:body>
            </w:document>
        """.trimIndent()

        ZipOutputStream(outFile.outputStream()).use { zos ->
            fun addEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypes)
            addEntry("_rels/.rels", rootRels)
            addEntry("word/document.xml", documentXml)
        }
    }

    private fun escapeXml(s: String): String = buildString(s.length) {
        for (c in s) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (c.code >= 0x20 || c == '\t' || c == '\n' || c == '\r') append(c)
            }
        }
    }
}
