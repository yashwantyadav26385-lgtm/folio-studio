package com.example.engine

import android.util.Xml
import com.example.data.model.DocBlockType
import com.example.data.model.RichDocumentContent
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object DocxEngine {

    fun readDocxText(file: File): String {
        if (!file.exists()) return ""
        return try {
            ZipInputStream(FileInputStream(file)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        return parseDocumentXml(zis)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun parseDocumentXml(stream: ZipInputStream): String {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")
        val paragraphs = mutableListOf<String>()
        val currentParagraph = StringBuilder()
        var insideText = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "w:t", "t" -> insideText = true
                        "w:br", "br" -> currentParagraph.append("\n")
                        "w:tab", "tab" -> currentParagraph.append("    ")
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideText) {
                        currentParagraph.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "w:t", "t" -> insideText = false
                        "w:p", "p" -> {
                            paragraphs.add(currentParagraph.toString())
                            currentParagraph.clear()
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return paragraphs.joinToString("\n")
    }

    fun writeDocxFromText(title: String, text: String, outFile: File) {
        val paragraphs = mutableListOf<Pair<String, Boolean>>()
        if (title.isNotBlank()) {
            paragraphs.add(title to true)
        }
        text.lines().forEach { line ->
            paragraphs.add(line to false)
        }
        writeDocxPackage(paragraphs, outFile)
    }

    fun writeDocxFromRichDocument(doc: RichDocumentContent, outFile: File) {
        val paragraphs = mutableListOf<Pair<String, Boolean>>()
        if (doc.title.isNotBlank()) paragraphs.add(doc.title to true)
        if (doc.subtitle.isNotBlank()) paragraphs.add(doc.subtitle to false)
        var num = 1
        doc.blocks.forEach { block ->
            if (block.type != DocBlockType.NUMBERED) num = 1
            when (block.type) {
                DocBlockType.HEADING_1, DocBlockType.HEADING_2 -> paragraphs.add(block.text to true)
                DocBlockType.BULLET -> paragraphs.add("• ${block.text}" to false)
                DocBlockType.NUMBERED -> paragraphs.add("${num++}. ${block.text}" to false)
                DocBlockType.CHECKLIST -> {
                    val mark = if (block.checked) "[x]" else "[ ]"
                    paragraphs.add("$mark ${block.text}" to false)
                }
                DocBlockType.QUOTE -> paragraphs.add("\"${block.text}\"" to false)
                DocBlockType.DIVIDER -> paragraphs.add("────────────────────────" to false)
                DocBlockType.PARAGRAPH -> paragraphs.add(block.text to false)
                DocBlockType.IMAGE -> {
                    if (block.text.isNotBlank()) paragraphs.add("[Image: ${block.text}]" to false)
                }
            }
        }
        writeDocxPackage(paragraphs, outFile)
    }

    private fun writeDocxPackage(paragraphs: List<Pair<String, Boolean>>, outFile: File) {
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"/>"""

        val bodyXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""")
            for ((line, isHeading) in paragraphs) {
                append("<w:p><w:r>")
                if (isHeading) {
                    append("""<w:rPr><w:b/><w:sz w:val="32"/></w:rPr>""")
                } else {
                    append("""<w:rPr><w:sz w:val="22"/></w:rPr>""")
                }
                append("""<w:t xml:space="preserve">${escapeXml(line)}</w:t>""")
                append("</w:r></w:p>")
            }
            append("""<w:sectPr><w:pgSz w:w="11906" w:h="16838"/></w:sectPr>""")
            append("</w:body></w:document>")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            fun putEntry(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            putEntry("[Content_Types].xml", contentTypes)
            putEntry("_rels/.rels", rootRels)
            putEntry("word/_rels/document.xml.rels", docRels)
            putEntry("word/document.xml", bodyXml)
        }
    }

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
