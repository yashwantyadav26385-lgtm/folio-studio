package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DocBlockType(val label: String) {
    HEADING_1("Heading 1"),
    HEADING_2("Heading 2"),
    PARAGRAPH("Paragraph"),
    BULLET("Bullet"),
    NUMBERED("Numbered"),
    CHECKLIST("Checklist"),
    QUOTE("Quote"),
    DIVIDER("Divider"),
    IMAGE("Image")
}

data class DocBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: DocBlockType = DocBlockType.PARAGRAPH,
    val text: String = "",
    val checked: Boolean = false,
    val imagePath: String? = null
)

data class RichDocumentContent(
    val title: String = "Untitled Document",
    val subtitle: String = "",
    val pageSize: PageSizePreset = PageSizePreset.A4,
    val accentHex: String = "#D9381E",
    val blocks: List<DocBlock> = listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = ""))
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("title", title)
        root.put("subtitle", subtitle)
        root.put("pageSize", pageSize.name)
        root.put("accentHex", accentHex)
        val arr = JSONArray()
        blocks.forEach { block ->
            val obj = JSONObject()
            obj.put("id", block.id)
            obj.put("type", block.type.name)
            obj.put("text", block.text)
            obj.put("checked", block.checked)
            if (block.imagePath != null) obj.put("imagePath", block.imagePath)
            arr.put(obj)
        }
        root.put("blocks", arr)
        return root.toString(2)
    }

    fun toPlainText(): String {
        val sb = StringBuilder()
        if (title.isNotBlank()) sb.appendLine(title)
        if (subtitle.isNotBlank()) {
            sb.appendLine(subtitle)
            sb.appendLine()
        }
        var numIndex = 1
        blocks.forEach { block ->
            when (block.type) {
                DocBlockType.HEADING_1 -> {
                    numIndex = 1
                    sb.appendLine()
                    sb.appendLine(block.text.uppercase())
                }
                DocBlockType.HEADING_2 -> {
                    numIndex = 1
                    sb.appendLine()
                    sb.appendLine(block.text)
                }
                DocBlockType.PARAGRAPH -> {
                    numIndex = 1
                    sb.appendLine(block.text)
                }
                DocBlockType.BULLET -> {
                    numIndex = 1
                    sb.appendLine("• ${block.text}")
                }
                DocBlockType.NUMBERED -> {
                    sb.appendLine("${numIndex++}. ${block.text}")
                }
                DocBlockType.CHECKLIST -> {
                    numIndex = 1
                    val mark = if (block.checked) "[x]" else "[ ]"
                    sb.appendLine("$mark ${block.text}")
                }
                DocBlockType.QUOTE -> {
                    numIndex = 1
                    sb.appendLine("> ${block.text}")
                }
                DocBlockType.DIVIDER -> {
                    numIndex = 1
                    sb.appendLine("────────────────────────")
                }
                DocBlockType.IMAGE -> {
                    numIndex = 1
                    if (block.text.isNotBlank()) sb.appendLine("[Image: ${block.text}]")
                }
            }
        }
        return sb.toString().trim()
    }

    fun toMarkdown(): String {
        val sb = StringBuilder()
        if (title.isNotBlank()) sb.appendLine("# $title")
        if (subtitle.isNotBlank()) {
            sb.appendLine("*$subtitle*")
            sb.appendLine()
        }
        var numIndex = 1
        blocks.forEach { block ->
            when (block.type) {
                DocBlockType.HEADING_1 -> {
                    numIndex = 1
                    sb.appendLine("\n## ${block.text}")
                }
                DocBlockType.HEADING_2 -> {
                    numIndex = 1
                    sb.appendLine("\n### ${block.text}")
                }
                DocBlockType.PARAGRAPH -> {
                    numIndex = 1
                    sb.appendLine("\n${block.text}")
                }
                DocBlockType.BULLET -> {
                    numIndex = 1
                    sb.appendLine("- ${block.text}")
                }
                DocBlockType.NUMBERED -> {
                    sb.appendLine("${numIndex++}. ${block.text}")
                }
                DocBlockType.CHECKLIST -> {
                    numIndex = 1
                    val mark = if (block.checked) "x" else " "
                    sb.appendLine("- [$mark] ${block.text}")
                }
                DocBlockType.QUOTE -> {
                    numIndex = 1
                    sb.appendLine("> ${block.text}")
                }
                DocBlockType.DIVIDER -> {
                    numIndex = 1
                    sb.appendLine("\n---\n")
                }
                DocBlockType.IMAGE -> {
                    numIndex = 1
                    sb.appendLine("![${block.text}](${block.imagePath ?: ""})")
                }
            }
        }
        return sb.toString().trim()
    }

    companion object {
        fun fromJsonString(json: String): RichDocumentContent {
            return try {
                val root = JSONObject(json)
                val title = root.optString("title", "Untitled Document")
                val subtitle = root.optString("subtitle", "")
                val pageSizeName = root.optString("pageSize", PageSizePreset.A4.name)
                val pageSize = PageSizePreset.entries.firstOrNull { it.name == pageSizeName }
                    ?: PageSizePreset.A4
                val accentHex = root.optString("accentHex", "#D9381E")
                val arr = root.optJSONArray("blocks") ?: JSONArray()
                val blocks = mutableListOf<DocBlock>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val typeName = obj.optString("type", DocBlockType.PARAGRAPH.name)
                    val type = DocBlockType.entries.firstOrNull { it.name == typeName }
                        ?: DocBlockType.PARAGRAPH
                    blocks.add(
                        DocBlock(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            type = type,
                            text = obj.optString("text", ""),
                            checked = obj.optBoolean("checked", false),
                            imagePath = if (obj.has("imagePath") && !obj.isNull("imagePath")) {
                                obj.getString("imagePath")
                            } else {
                                null
                            }
                        )
                    )
                }
                if (blocks.isEmpty()) {
                    blocks.add(DocBlock(type = DocBlockType.PARAGRAPH, text = ""))
                }
                RichDocumentContent(
                    title = title,
                    subtitle = subtitle,
                    pageSize = pageSize,
                    accentHex = accentHex,
                    blocks = blocks
                )
            } catch (_: Exception) {
                RichDocumentContent(
                    blocks = listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = json))
                )
            }
        }
    }
}

enum class PageSizePreset(val label: String, val widthPt: Int, val heightPt: Int) {
    A4("A4 (210 × 297 mm)", 595, 842),
    LETTER("US Letter (8.5 × 11 in)", 612, 792),
    LEGAL("Legal (8.5 × 14 in)", 612, 1008)
}
