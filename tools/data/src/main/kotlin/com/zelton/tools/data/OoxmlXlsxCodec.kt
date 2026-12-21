package com.zelton.tools.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.InputStream
import java.io.StringReader
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object OoxmlXlsxCodec {

    fun readSheetRows(input: InputStream, sheetIndex: Int = 1): List<List<String>> {
        val entries = LinkedHashMap<String, String>()
        ZipInputStream(input).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (!e.isDirectory && e.name.endsWith(".xml", ignoreCase = true)) {
                    entries[e.name.replace('\\', '/')] = zis.readBytes().toString(Charsets.UTF_8)
                }
                e = zis.nextEntry
            }
        }
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetPath = "xl/worksheets/sheet${sheetIndex}.xml"
        val sheetXml = entries[sheetPath]
            ?: entries.entries.firstOrNull { it.key.startsWith("xl/worksheets/sheet") }?.value
            ?: throw IllegalArgumentException("Not a valid XLSX workbook (missing worksheet XML)")

        return parseWorksheet(sheetXml, sharedStrings)
    }

    private fun parseSharedStrings(xml: String): List<String> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        val strings = mutableListOf<String>()
        val cur = StringBuilder()
        var inSi = false
        var inT = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; cur.setLength(0) }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) cur.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { strings.add(cur.toString()); inSi = false }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseWorksheet(xml: String, sharedStrings: List<String>): List<List<String>> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var inRow = false
        var cellType = ""
        var cellRefCol = -1
        var inVal = false
        var inInlineT = false
        val cellBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> {
                        inRow = true
                        currentRow = mutableListOf()
                    }
                    "c" -> if (inRow) {
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        cellRefCol = columnIndexFromRef(ref)
                        cellBuf.setLength(0)
                    }
                    "v" -> if (inRow) inVal = true
                    "t" -> if (inRow && cellType == "inlineStr") inInlineT = true
                }
                XmlPullParser.TEXT -> if (inRow && (inVal || inInlineT)) {
                    cellBuf.append(parser.text)
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inVal = false
                    "t" -> inInlineT = false
                    "c" -> if (inRow) {
                        val raw = cellBuf.toString()
                        val resolved = when (cellType) {
                            "s" -> raw.trim().toIntOrNull()?.let { sharedStrings.getOrElse(it) { "" } } ?: ""
                            "b" -> if (raw.trim() == "1") "true" else "false"
                            else -> raw
                        }
                        val targetIdx = if (cellRefCol >= 0) cellRefCol else currentRow.size
                        while (currentRow.size < targetIdx) currentRow.add("")
                        currentRow.add(resolved)
                        cellRefCol = -1
                        cellType = ""
                    }
                    "row" -> if (inRow) {
                        if (currentRow.any { it.isNotEmpty() }) {
                            rows.add(currentRow)
                        }
                        inRow = false
                    }
                }
            }
            event = parser.next()
        }
        val maxCols = rows.maxOfOrNull { it.size } ?: 0
        return rows.map { r -> if (r.size < maxCols) r + List(maxCols - r.size) { "" } else r }
    }

    private fun columnIndexFromRef(ref: String): Int {
        if (ref.isEmpty()) return -1
        var col = 0
        var any = false
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                any = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                any = true
            } else break
        }
        return if (any) col - 1 else -1
    }

    private fun colRefName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            n--
            sb.append(('A'.code + (n % 26)).toChar())
            n /= 26
        }
        return sb.reverse().toString()
    }

    fun writeWorkbook(rows: List<List<String>>, outFile: File, sheetName: String = "Sheet1") {
        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
              <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            </Types>
        """.trimIndent()

        val rootRels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
            </Relationships>
        """.trimIndent()

        val wbRels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            </Relationships>
        """.trimIndent()

        val safeSheet = escapeXml(sheetName.take(31).ifBlank { "Sheet1" })
        val workbookXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <sheets>
                <sheet name="$safeSheet" sheetId="1" r:id="rId1"/>
              </sheets>
            </workbook>
        """.trimIndent()

        val rowsXml = buildString {
            rows.forEachIndexed { rIdx, cols ->
                val rNum = rIdx + 1
                append("<row r=\"$rNum\">")
                cols.forEachIndexed { cIdx, cell ->
                    val ref = "${colRefName(cIdx)}$rNum"
                    val trimmed = cell.trim()
                    val numVal = trimmed.toDoubleOrNull()?.takeIf { it.isFinite() }
                    val unsigned = trimmed.trimStart('-', '+')
                    val isLeadingZeroCode = unsigned.length > 1 && unsigned[0] == '0' && unsigned[1] != '.'
                    if (numVal != null && !isLeadingZeroCode) {
                        append("<c r=\"$ref\"><v>$trimmed</v></c>")
                    } else {
                        append("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escapeXml(cell)}</t></is></c>")
                    }
                }
                append("</row>")
            }
        }

        val sheetXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                $rowsXml
              </sheetData>
            </worksheet>
        """.trimIndent()

        ZipOutputStream(outFile.outputStream()).use { zos ->
            fun add(name: String, xml: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(xml.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            add("[Content_Types].xml", contentTypes)
            add("_rels/.rels", rootRels)
            add("xl/workbook.xml", workbookXml)
            add("xl/_rels/workbook.xml.rels", wbRels)
            add("xl/worksheets/sheet1.xml", sheetXml)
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
