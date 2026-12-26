package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DocBlockType(val label: String) {
    H1("H1"),
    H2("H2"),
    H3("H3"),
    PARAGRAPH("Body"),
    BULLET("Bullet"),
    NUMBERED("Number"),
    QUOTE("Quote"),
    TABLE("Table"),
}

enum class TextAlignOption(val label: String) {
    START("Left"),
    CENTER("Center"),
    END("Right"),
}

data class DocBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: DocBlockType = DocBlockType.PARAGRAPH,
    val text: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val align: TextAlignOption = TextAlignOption.START,
    val colorHex: Long? = null,
    val tableRows: List<List<String>> = emptyList(),
)

data class RichDocument(
    val blocks: List<DocBlock> = listOf(DocBlock(type = DocBlockType.H1, text = "")),
) {
    fun wordCount(): Int {
        val allText = buildString {
            blocks.forEach { block ->
                append(' ')
                if (block.type == DocBlockType.TABLE) {
                    block.tableRows.forEach { row -> row.forEach { append(' ').append(it) } }
                } else {
                    append(block.text)
                }
            }
        }
        return allText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun charCount(): Int = blocks.sumOf { block ->
        if (block.type == DocBlockType.TABLE) {
            block.tableRows.sumOf { row -> row.sumOf { it.length } }
        } else {
            block.text.length
        }
    }

    fun toPlainText(): String = buildString {
        blocks.forEach { block ->
            when (block.type) {
                DocBlockType.TABLE -> {
                    block.tableRows.forEach { row -> appendLine(row.joinToString(" | ")) }
                }
                DocBlockType.BULLET -> appendLine("• ${block.text}")
                DocBlockType.NUMBERED -> appendLine("1. ${block.text}")
                DocBlockType.QUOTE -> appendLine("> ${block.text}")
                else -> appendLine(block.text)
            }
        }
    }.trim()

    fun findAndReplace(find: String, replace: String, matchCase: Boolean): Pair<RichDocument, Int> {
        if (find.isEmpty()) return this to 0
        var count = 0
        val regex = Regex(Regex.escape(find), if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE))
        val updated = blocks.map { block ->
            if (block.type == DocBlockType.TABLE) {
                val newRows = block.tableRows.map { row ->
                    row.map { cell ->
                        val matches = regex.findAll(cell).count()
                        count += matches
                        if (matches > 0) regex.replace(cell, Regex.escapeReplacement(replace)) else cell
                    }
                }
                block.copy(tableRows = newRows)
            } else {
                val matches = regex.findAll(block.text).count()
                count += matches
                if (matches > 0) {
                    block.copy(text = regex.replace(block.text, Regex.escapeReplacement(replace)))
                } else {
                    block
                }
            }
        }
        return RichDocument(updated) to count
    }

    fun toJson(): String {
        val arr = JSONArray()
        blocks.forEach { b ->
            val obj = JSONObject()
                .put("id", b.id)
                .put("type", b.type.name)
                .put("text", b.text)
                .put("bold", b.bold)
                .put("italic", b.italic)
                .put("underline", b.underline)
                .put("align", b.align.name)
            if (b.colorHex != null) obj.put("colorHex", b.colorHex)
            if (b.tableRows.isNotEmpty()) {
                val rowsArr = JSONArray()
                b.tableRows.forEach { row ->
                    val rArr = JSONArray()
                    row.forEach { rArr.put(it) }
                    rowsArr.put(rArr)
                }
                obj.put("tableRows", rowsArr)
            }
            arr.put(obj)
        }
        return JSONObject().put("blocks", arr).toString()
    }

    fun toHtml(title: String, forWordDoc: Boolean = false): String {
        val escapedTitle = escapeHtml(title)
        val bodyHtml = buildString {
            var numIdx = 0
            blocks.forEach { block ->
                val alignCss = when (block.align) {
                    TextAlignOption.START -> "left"
                    TextAlignOption.CENTER -> "center"
                    TextAlignOption.END -> "right"
                }
                val colorCss = block.colorHex?.let { hex ->
                    val rgb = hex and 0xFFFFFF
                    String.format("color:#%06X;", rgb)
                } ?: ""
                val weightCss = if (block.bold) "font-weight:700;" else ""
                val styleCss = if (block.italic) "font-style:italic;" else ""
                val decoCss = if (block.underline) "text-decoration:underline;" else ""
                val inlineStyle = "text-align:$alignCss;$colorCss$weightCss$styleCss$decoCss"
                val content = escapeHtml(block.text).replace("\n", "<br/>")
                if (block.type != DocBlockType.NUMBERED) numIdx = 0

                when (block.type) {
                    DocBlockType.H1 -> appendLine("<h1 style=\"$inlineStyle margin:18px 0 8px;font-size:26px;\">$content</h1>")
                    DocBlockType.H2 -> appendLine("<h2 style=\"$inlineStyle margin:16px 0 6px;font-size:20px;\">$content</h2>")
                    DocBlockType.H3 -> appendLine("<h3 style=\"$inlineStyle margin:14px 0 6px;font-size:16px;\">$content</h3>")
                    DocBlockType.PARAGRAPH -> appendLine("<p style=\"$inlineStyle margin:6px 0;font-size:14px;line-height:1.6;\">$content</p>")
                    DocBlockType.BULLET -> appendLine("<p style=\"$inlineStyle margin:4px 0 4px 20px;font-size:14px;line-height:1.5;\">&bull; $content</p>")
                    DocBlockType.NUMBERED -> {
                        numIdx++
                        appendLine("<p style=\"$inlineStyle margin:4px 0 4px 20px;font-size:14px;line-height:1.5;\">$numIdx. $content</p>")
                    }
                    DocBlockType.QUOTE -> appendLine(
                        "<blockquote style=\"$inlineStyle border-left:4px solid #4F46E5;margin:12px 0;padding:8px 14px;background:#F1F5F9;font-style:italic;\">$content</blockquote>"
                    )
                    DocBlockType.TABLE -> {
                        appendLine("<table style=\"border-collapse:collapse;width:100%;margin:12px 0;font-size:13px;\">")
                        block.tableRows.forEachIndexed { rIdx, row ->
                            appendLine("<tr>")
                            val tag = if (rIdx == 0) "th" else "td"
                            val bg = if (rIdx == 0) "background:#E0E7FF;font-weight:700;" else ""
                            row.forEach { cell ->
                                appendLine("<$tag style=\"border:1px solid #CBD5E1;padding:8px 10px;text-align:left;$bg\">${escapeHtml(cell)}</$tag>")
                            }
                            appendLine("</tr>")
                        }
                        appendLine("</table>")
                    }
                }
            }
        }
        val docNs = if (forWordDoc) {
            "xmlns:o=\"urn:schemas-microsoft-com:office:office\" xmlns:w=\"urn:schemas-microsoft-com:office:word\" xmlns=\"http://www.w3.org/TR/REC-html40\""
        } else {
            ""
        }
        return """
            <!DOCTYPE html>
            <html $docNs>
            <head>
              <meta charset="utf-8"/>
              <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline';"/>
              <title>$escapedTitle</title>
              <style>
                body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; color: #0F172A; max-width: 780px; margin: 28px auto; padding: 0 20px; }
                .footer { margin-top: 32px; padding-top: 12px; border-top: 1px solid #E2E8F0; color: #64748B; font-size: 11px; }
              </style>
            </head>
            <body>
              $bodyHtml
              <div class="footer">Created with MMJ Core Desk 27</div>
            </body>
            </html>
        """.trimIndent()
    }

    companion object {
        fun fromJson(raw: String): RichDocument {
            return runCatching {
                val root = JSONObject(raw)
                val arr = root.optJSONArray("blocks") ?: return RichDocument()
                val list = mutableListOf<DocBlock>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val rows = mutableListOf<List<String>>()
                    val rowsArr = obj.optJSONArray("tableRows")
                    if (rowsArr != null) {
                        for (r in 0 until rowsArr.length()) {
                            val rArr = rowsArr.getJSONArray(r)
                            val row = mutableListOf<String>()
                            for (c in 0 until rArr.length()) row.add(rArr.optString(c))
                            rows.add(row)
                        }
                    }
                    list.add(
                        DocBlock(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            type = runCatching { DocBlockType.valueOf(obj.optString("type")) }
                                .getOrDefault(DocBlockType.PARAGRAPH),
                            text = obj.optString("text"),
                            bold = obj.optBoolean("bold", false),
                            italic = obj.optBoolean("italic", false),
                            underline = obj.optBoolean("underline", false),
                            align = runCatching { TextAlignOption.valueOf(obj.optString("align")) }
                                .getOrDefault(TextAlignOption.START),
                            colorHex = if (obj.has("colorHex") && !obj.isNull("colorHex")) obj.getLong("colorHex") else null,
                            tableRows = rows,
                        )
                    )
                }
                if (list.isEmpty()) RichDocument() else RichDocument(list)
            }.getOrDefault(RichDocument())
        }

        private fun escapeHtml(input: String): String =
            input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
    }
}
