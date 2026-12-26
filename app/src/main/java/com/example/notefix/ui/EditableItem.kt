package com.example.notefix.ui

import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.LatexFixer
import com.example.notefix.engine.NoteBlock

enum class EditableItemKind(val badge: String, val pluralLabel: String) {
    HEADING("HEADING", "Headings"),
    LIST("LIST", "Lists"),
    PARAGRAPH("PARAGRAPH", "Paragraphs"),
    EQUATION("EQUATION", "Equations"),
    QUOTE("QUOTE", "Quotes"),
    TABLE("TABLE", "Tables"),
    DIVIDER("DIVIDER", "Dividers"),
}

data class EditableItem(
    val id: Long,
    val kind: EditableItemKind,
    val blocks: List<NoteBlock>,
    val selected: Boolean = true,
)

object EditableItemHelper {

    fun groupBlocks(blocks: List<NoteBlock>, nextId: () -> Long): List<EditableItem> {
        val result = mutableListOf<EditableItem>()
        var i = 0
        while (i < blocks.size) {
            val block = blocks[i]
            when (block) {
                is NoteBlock.ListItem -> {
                    val grouped = mutableListOf<NoteBlock>()
                    while (i < blocks.size && blocks[i] is NoteBlock.ListItem) {
                        grouped.add(blocks[i])
                        i++
                    }
                    result.add(EditableItem(id = nextId(), kind = EditableItemKind.LIST, blocks = grouped))
                }
                is NoteBlock.Heading -> {
                    result.add(EditableItem(id = nextId(), kind = EditableItemKind.HEADING, blocks = listOf(block)))
                    i++
                }
                is NoteBlock.Paragraph -> {
                    result.add(EditableItem(id = nextId(), kind = EditableItemKind.PARAGRAPH, blocks = listOf(block)))
                    i++
                }
                is NoteBlock.MathBlock -> {
                    result.add(EditableItem(id = nextId(), kind = EditableItemKind.EQUATION, blocks = listOf(block)))
                    i++
                }
                is NoteBlock.Quote -> {
                    result.add(EditableItem(id = nextId(), kind = EditableItemKind.QUOTE, blocks = listOf(block)))
                    i++
                }
                is NoteBlock.Table -> {
                    result.add(EditableItem(id = nextId(), kind = EditableItemKind.TABLE, blocks = listOf(block)))
                    i++
                }
                is NoteBlock.Divider -> {
                    result.add(EditableItem(id = nextId(), kind = EditableItemKind.DIVIDER, blocks = listOf(block)))
                    i++
                }
            }
        }
        return result
    }

    fun deriveTitle(blocks: List<NoteBlock>): String {
        val firstHeading = blocks.firstOrNull { it is NoteBlock.Heading } as? NoteBlock.Heading
        val headingText = firstHeading?.spans?.joinToString("") { it.text }?.trim()
        if (!headingText.isNullOrEmpty()) {
            return headingText.take(64)
        }
        return "Fixed Note"
    }

    fun serializeToMarkdown(item: EditableItem): String {
        return serializeBlocksToMarkdown(item.blocks)
    }

    fun serializeBlocksToMarkdown(blocks: List<NoteBlock>): String {
        return blocks.joinToString("\n") { block ->
            when (block) {
                is NoteBlock.Heading -> {
                    val prefix = "#".repeat(block.level.coerceIn(1, 6))
                    "$prefix ${serializeSpans(block.spans)}"
                }
                is NoteBlock.Paragraph -> serializeSpans(block.spans)
                is NoteBlock.MathBlock -> "$$\n${serializeSpans(block.spans)}\n$$"
                is NoteBlock.Quote -> "> ${serializeSpans(block.spans)}"
                is NoteBlock.ListItem -> {
                    val indent = "  ".repeat(block.depth.coerceAtLeast(0))
                    val marker = if (block.ordered) block.marker else "-"
                    "$indent$marker ${serializeSpans(block.spans)}"
                }
                is NoteBlock.Table -> {
                    val headerLine = "| " + block.headers.joinToString(" | ") { serializeSpans(it).replace("\n", "<br>") } + " |"
                    val sepLine = "| " + block.headers.joinToString(" | ") { "---" } + " |"
                    val bodyLines = block.rows.map { row ->
                        "| " + row.joinToString(" | ") { serializeSpans(it).replace("\n", "<br>") } + " |"
                    }
                    (listOf(headerLine, sepLine) + bodyLines).joinToString("\n")
                }
                is NoteBlock.Divider -> "---"
            }
        }
    }

    fun parseEditedText(
        kind: EditableItemKind,
        rawText: String,
        options: FixOptions,
    ): List<NoteBlock> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val candidate = when (kind) {
            EditableItemKind.HEADING -> {
                if (trimmed.startsWith("#")) trimmed else "## $trimmed"
            }
            EditableItemKind.QUOTE -> {
                trimmed.lines().joinToString("\n") { line ->
                    val t = line.trimStart()
                    if (t.startsWith(">")) line else "> $line"
                }
            }
            EditableItemKind.EQUATION -> {
                if (trimmed.startsWith("$$") || trimmed.startsWith("\\[")) trimmed else "$$\n$trimmed\n$$"
            }
            EditableItemKind.LIST -> trimmed
            EditableItemKind.PARAGRAPH -> trimmed
            EditableItemKind.TABLE -> trimmed
            EditableItemKind.DIVIDER -> "---"
        }

        val parsed = LatexFixer.fixNotebookNote(candidate, options).blocks
        if (parsed.isNotEmpty()) return parsed

        return listOf(NoteBlock.Paragraph(listOf(InlineSpan(trimmed))))
    }

    private fun serializeSpans(spans: List<InlineSpan>): String {
        val sb = StringBuilder()
        for (span in spans) {
            var text = span.text
            if (text.isEmpty()) continue
            if (span.code) {
                text = "`$text`"
            } else {
                if (span.bold && span.italic) {
                    text = "***$text***"
                } else if (span.bold) {
                    text = "**$text**"
                } else if (span.italic) {
                    text = "*$text*"
                }
            }
            sb.append(text)
        }
        return sb.toString()
    }
}
