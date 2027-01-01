package com.example.notefix.ui

import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.ImageAlign
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.LatexFixer
import com.example.notefix.engine.NoteBlock

import com.example.notefix.ui.components.BULLET_LINE_REGEX
import com.example.notefix.ui.components.CharStyle
import com.example.notefix.ui.components.NUMBERED_LINE_REGEX
import com.example.notefix.ui.components.RichTextState
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class EditableItemKind(val badge: String, val pluralLabel: String) {
    HEADING("HEADING", "Headings"),
    PARAGRAPH("PARAGRAPH", "Paragraphs"),
    QUOTE("QUOTE", "Quotes"),
    TABLE("TABLE", "Tables"),
    EQUATION("EQUATION", "Equations"),
    IMAGE("IMAGE", "Images"),
    DIVIDER("DIVIDER", "Dividers"),
}

data class EditableItem(
    val id: Long,
    val kind: EditableItemKind,
    val blocks: List<NoteBlock>,
    val selected: Boolean = true,
)

data class OutlineEntry(
    val itemId: Long,
    val itemIndex: Int,
    val level: Int,
    val title: String,
)

object EditableItemHelper {

    fun groupBlocks(blocks: List<NoteBlock>, nextId: () -> Long): List<EditableItem> {
        val result = mutableListOf<EditableItem>()
        var i = 0
        while (i < blocks.size) {
            val block = blocks[i]
            when (block) {
                is NoteBlock.ListItem -> {
                    val grouped = mutableListOf(block)
                    val ordered = block.ordered
                    var j = i + 1
                    while (j < blocks.size) {
                        val next = blocks[j]
                        if (next is NoteBlock.ListItem && next.ordered == ordered) {
                            grouped.add(next)
                            j++
                        } else {
                            break
                        }
                    }
                    result.add(
                        EditableItem(
                            id = nextId(),
                            kind = EditableItemKind.PARAGRAPH,
                            blocks = grouped,
                        )
                    )
                    i = j
                }
                is NoteBlock.Heading -> {
                    result.add(EditableItem(nextId(), EditableItemKind.HEADING, listOf(block)))
                    i++
                }
                is NoteBlock.Paragraph -> {
                    result.add(EditableItem(nextId(), EditableItemKind.PARAGRAPH, listOf(block)))
                    i++
                }
                is NoteBlock.Quote -> {
                    result.add(EditableItem(nextId(), EditableItemKind.QUOTE, listOf(block)))
                    i++
                }
                is NoteBlock.Table -> {
                    result.add(EditableItem(nextId(), EditableItemKind.TABLE, listOf(block)))
                    i++
                }
                is NoteBlock.MathBlock -> {
                    result.add(EditableItem(nextId(), EditableItemKind.EQUATION, listOf(block)))
                    i++
                }
                is NoteBlock.Image -> {
                    result.add(EditableItem(nextId(), EditableItemKind.IMAGE, listOf(block)))
                    i++
                }
                is NoteBlock.Divider -> {
                    result.add(EditableItem(nextId(), EditableItemKind.DIVIDER, listOf(block)))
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

    fun serializeImageMarkdown(block: NoteBlock.Image): String {
        if (block.uri.isBlank()) return ""
        val caption = block.caption.replace("\n", " ").replace("]", "").trim()
        val attrs = mutableListOf<String>()
        val clampedWidth = block.widthPct.coerceIn(30, 100)
        val clampedStretch = block.stretchY.coerceIn(0.4f, 2.5f)
        if (clampedWidth != 100) {
            attrs.add("width=$clampedWidth")
        }
        if (block.align != ImageAlign.CENTER) {
            attrs.add("align=${block.align.token}")
        }
        if (kotlin.math.abs(clampedStretch - 1f) > 0.015f) {
            attrs.add(String.format(java.util.Locale.US, "stretch=%.2f", clampedStretch))
        }
        val cl = block.cropLeft.coerceIn(0f, 0.85f)
        val ct = block.cropTop.coerceIn(0f, 0.85f)
        val cr = block.cropRight.coerceIn((cl + 0.15f).coerceAtMost(1f), 1f)
        val cb = block.cropBottom.coerceIn((ct + 0.15f).coerceAtMost(1f), 1f)
        if (cl > 0.005f || ct > 0.005f || cr < 0.995f || cb < 0.995f) {
            attrs.add(String.format(java.util.Locale.US, "crop=%.2f:%.2f:%.2f:%.2f", cl, ct, cr, cb))
        }
        val suffix = if (attrs.isNotEmpty()) "{${attrs.joinToString(",")}}" else ""
        return "![$caption](${block.uri.trim()})$suffix"
    }

    fun serializeBlocksToMarkdown(blocks: List<NoteBlock>): String {
        val sb = StringBuilder()
        var prev: NoteBlock? = null
        for (block in blocks) {
            if (prev != null) {
                val bothList = prev is NoteBlock.ListItem && block is NoteBlock.ListItem
                sb.append(if (bothList) "\n" else "\n\n")
            }
            sb.append(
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
                    is NoteBlock.Image -> serializeImageMarkdown(block)
                    is NoteBlock.Divider -> "---"
                }
            )
            prev = block
        }
        return sb.toString()
    }

    fun parseEditedText(
        kind: EditableItemKind,
        rawText: String,
        options: FixOptions,
    ): List<NoteBlock> {
        if (kind == EditableItemKind.DIVIDER) {
            return listOf(NoteBlock.Divider)
        }
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        val candidate = when (kind) {
            EditableItemKind.HEADING -> {
                if (trimmed.startsWith("#")) trimmed else "## $trimmed"
            }
            EditableItemKind.QUOTE -> {
                if (trimmed.startsWith(">")) trimmed else trimmed.lines().joinToString("\n") { "> $it" }
            }
            EditableItemKind.EQUATION -> {
                if (trimmed.startsWith("$$") || trimmed.startsWith("\\[")) trimmed else "$$\n$trimmed\n$$"
            }
            EditableItemKind.TABLE -> trimmed
            EditableItemKind.PARAGRAPH -> trimmed
            EditableItemKind.IMAGE -> trimmed
            EditableItemKind.DIVIDER -> "---"
        }

        val parsed = LatexFixer.fixNotebookNote(candidate, options).blocks
        if (parsed.isNotEmpty()) return parsed

        if (kind == EditableItemKind.IMAGE) {
            return emptyList()
        }
        return listOf(NoteBlock.Paragraph(listOf(InlineSpan(trimmed))))
    }

    fun createEmptyBlocks(kind: EditableItemKind): List<NoteBlock> = when (kind) {
        EditableItemKind.HEADING -> listOf(NoteBlock.Heading(level = 2, spans = emptyList()))
        EditableItemKind.PARAGRAPH -> listOf(NoteBlock.Paragraph(spans = emptyList()))
        EditableItemKind.QUOTE -> listOf(NoteBlock.Quote(spans = emptyList()))
        EditableItemKind.TABLE -> listOf(
            NoteBlock.Table(
                headers = listOf(emptyList(), emptyList()),
                rows = listOf(listOf(emptyList(), emptyList())),
            )
        )
        EditableItemKind.EQUATION -> listOf(NoteBlock.MathBlock(spans = emptyList()))
        EditableItemKind.IMAGE -> listOf(
            NoteBlock.Image(
                uri = "",
                widthPct = com.example.notefix.ui.components.ImageBlockMath.DEFAULT_NEW_WIDTH_PCT,
            )
        )
        EditableItemKind.DIVIDER -> listOf(NoteBlock.Divider)
    }

    fun paragraphBlocksToRichState(blocks: List<NoteBlock>): RichTextState {
        val textBuilder = StringBuilder()
        val styleList = mutableListOf<CharStyle>()

        fun appendSpans(spans: List<InlineSpan>) {
            for (span in spans) {
                if (span.text.isEmpty()) continue
                val cs = CharStyle(
                    bold = span.bold,
                    italic = span.italic,
                    code = span.code,
                    sup = span.sup,
                    sub = span.sub,
                )
                textBuilder.append(span.text)
                repeat(span.text.length) { styleList.add(cs) }
            }
        }

        fun appendPlain(str: String) {
            if (str.isEmpty()) return
            textBuilder.append(str)
            repeat(str.length) { styleList.add(CharStyle()) }
        }

        var prev: NoteBlock? = null
        for (block in blocks) {
            when (block) {
                is NoteBlock.Paragraph -> {
                    if (prev != null) {
                        appendPlain(if (prev is NoteBlock.Paragraph) "\n\n" else "\n")
                    }
                    appendSpans(block.spans)
                    prev = block
                }
                is NoteBlock.ListItem -> {
                    if (prev != null) appendPlain("\n")
                    val indent = com.example.notefix.ui.components.LIST_INDENT_STEP.repeat(block.depth.coerceIn(0, 2))
                    val marker = if (block.ordered) block.marker else com.example.notefix.ui.components.bulletMarkerForDepth(block.depth)
                    appendPlain("$indent$marker ")
                    appendSpans(block.spans)
                    prev = block
                }
                else -> Unit
            }
        }

        val text = textBuilder.toString()
        val active = styleList.lastOrNull() ?: CharStyle()
        return RichTextState(
            fieldValue = TextFieldValue(text = text, selection = TextRange(text.length)),
            styles = styleList,
            activeStyle = active,
        )
    }

    fun richStateToParagraphBlocks(state: RichTextState): List<NoteBlock> {
        val text = state.text
        if (text.isEmpty()) return emptyList()

        val result = mutableListOf<NoteBlock>()
        val currentParaSpans = mutableListOf<InlineSpan>()

        fun flushParagraph() {
            if (currentParaSpans.isNotEmpty()) {
                val hasText = currentParaSpans.any { it.text.isNotBlank() }
                if (hasText) {
                    // Trim trailing newline spans if any
                    val cleaned = currentParaSpans.toMutableList()
                    while (cleaned.isNotEmpty() && cleaned.last().text.isEmpty()) {
                        cleaned.removeAt(cleaned.lastIndex)
                    }
                    if (cleaned.isNotEmpty()) {
                        result.add(NoteBlock.Paragraph(cleaned))
                    }
                }
                currentParaSpans.clear()
            }
        }

        var lineStart = 0
        while (lineStart <= text.length) {
            val nl = text.indexOf('\n', lineStart)
            val lineEnd = if (nl == -1) text.length else nl
            val line = text.substring(lineStart, lineEnd)

            val bulletMatch = BULLET_LINE_REGEX.matchEntire(line)
            val numberMatch = if (bulletMatch == null) NUMBERED_LINE_REGEX.matchEntire(line) else null

            when {
                bulletMatch != null -> {
                    flushParagraph()
                    val indent = bulletMatch.groupValues[1]
                    val depth = com.example.notefix.ui.components.listIndentDepth(indent)
                    val prefixLen = indent.length + bulletMatch.groupValues[2].length + 1
                    val contentSpans = state.spansFromRange(lineStart + prefixLen, lineEnd)
                    if (contentSpans.any { it.text.isNotBlank() }) {
                        result.add(
                            NoteBlock.ListItem(
                                ordered = false,
                                marker = "-",
                                depth = depth,
                                spans = contentSpans,
                            )
                        )
                    }
                }
                numberMatch != null -> {
                    flushParagraph()
                    val indent = numberMatch.groupValues[1]
                    val num = numberMatch.groupValues[2]
                    val delim = numberMatch.groupValues[3]
                    val depth = com.example.notefix.ui.components.listIndentDepth(indent)
                    val prefixLen = indent.length + num.length + delim.length + 1
                    val contentSpans = state.spansFromRange(lineStart + prefixLen, lineEnd)
                    if (contentSpans.any { it.text.isNotBlank() }) {
                        result.add(
                            NoteBlock.ListItem(
                                ordered = true,
                                marker = "$num.",
                                depth = depth,
                                spans = contentSpans,
                            )
                        )
                    }
                }
                line.isBlank() -> {
                    flushParagraph()
                }
                else -> {
                    if (currentParaSpans.isNotEmpty()) {
                        currentParaSpans.add(InlineSpan("\n"))
                    }
                    currentParaSpans.addAll(state.spansFromRange(lineStart, lineEnd))
                }
            }

            if (nl == -1) break
            lineStart = nl + 1
        }
        flushParagraph()
        return result
    }

    fun isItemContentEmpty(item: EditableItem): Boolean = when (item.kind) {
        EditableItemKind.DIVIDER -> false
        EditableItemKind.HEADING -> item.blocks.filterIsInstance<NoteBlock.Heading>()
            .all { h -> h.spans.all { it.text.isBlank() } }
        EditableItemKind.PARAGRAPH -> item.blocks.all { block ->
            when (block) {
                is NoteBlock.Paragraph -> block.spans.all { it.text.isBlank() }
                is NoteBlock.ListItem -> block.spans.all { it.text.isBlank() }
                else -> true
            }
        }
        EditableItemKind.QUOTE -> item.blocks.filterIsInstance<NoteBlock.Quote>()
            .all { q -> q.spans.all { it.text.isBlank() } }
        EditableItemKind.EQUATION -> item.blocks.filterIsInstance<NoteBlock.MathBlock>()
            .all { m -> m.spans.all { it.text.isBlank() } }
        EditableItemKind.IMAGE -> item.blocks.filterIsInstance<NoteBlock.Image>()
            .all { img -> img.uri.isBlank() }
        EditableItemKind.TABLE -> item.blocks.filterIsInstance<NoteBlock.Table>()
            .all { t ->
                t.headers.all { cell -> cell.all { it.text.isBlank() } } &&
                    t.rows.all { row -> row.all { cell -> cell.all { it.text.isBlank() } } }
            }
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

    private val convertibleTextKinds = setOf(
        EditableItemKind.PARAGRAPH,
        EditableItemKind.HEADING,
        EditableItemKind.QUOTE,
    )

    fun canConvertKind(kind: EditableItemKind): Boolean = kind in convertibleTextKinds

    /**
     * Converts a text block between PARAGRAPH, HEADING, and QUOTE while preserving inline formatting.
     * Returns null when the item cannot be converted or already matches [targetKind].
     */
    fun convertItemKind(item: EditableItem, targetKind: EditableItemKind): EditableItem? {
        if (!canConvertKind(item.kind) || !canConvertKind(targetKind) || item.kind == targetKind) {
            return null
        }
        val combinedSpans = extractTextSpans(item.blocks)
        val newBlocks: List<NoteBlock> = when (targetKind) {
            EditableItemKind.HEADING -> listOf(NoteBlock.Heading(level = 2, spans = combinedSpans))
            EditableItemKind.PARAGRAPH -> listOf(NoteBlock.Paragraph(spans = combinedSpans))
            EditableItemKind.QUOTE -> listOf(NoteBlock.Quote(spans = combinedSpans))
            else -> return null
        }
        return item.copy(kind = targetKind, blocks = newBlocks)
    }

    private fun extractTextSpans(blocks: List<NoteBlock>): List<InlineSpan> {
        val result = mutableListOf<InlineSpan>()
        for (block in blocks) {
            val blockSpans = when (block) {
                is NoteBlock.Heading -> block.spans
                is NoteBlock.Paragraph -> block.spans
                is NoteBlock.Quote -> block.spans
                is NoteBlock.ListItem -> block.spans
                else -> emptyList()
            }
            if (result.isNotEmpty() && blockSpans.isNotEmpty()) {
                result.add(InlineSpan("\n"))
            }
            result.addAll(blockSpans)
        }
        return result
    }

    /**
     * Builds a flat document outline from all non-empty Heading blocks in reading order.
     */
    fun buildOutline(items: List<EditableItem>): List<OutlineEntry> {
        val entries = mutableListOf<OutlineEntry>()
        items.forEachIndexed { index, item ->
            if (item.kind == EditableItemKind.HEADING) {
                val heading = item.blocks.firstOrNull() as? NoteBlock.Heading
                val level = (heading?.level ?: 2).coerceIn(1, 6)
                val title = heading?.spans?.joinToString("") { it.text }
                    ?.replace(Regex("\\s+"), " ")
                    ?.trim()
                    .orEmpty()
                if (title.isNotEmpty()) {
                    entries.add(
                        OutlineEntry(
                            itemId = item.id,
                            itemIndex = index,
                            level = level,
                            title = title,
                        )
                    )
                }
            }
        }
        return entries
    }

    /**
     * Returns the id of the first editable (non-[EditableItemKind.DIVIDER]) block
     * following [currentItemId], or null if none exists.
     */
    fun nextEditableItemId(items: List<EditableItem>, currentItemId: Long): Long? {
        val idx = items.indexOfFirst { it.id == currentItemId }
        if (idx < 0) return null
        for (i in (idx + 1) until items.size) {
            val candidate = items[i]
            if (candidate.kind != EditableItemKind.DIVIDER) {
                return candidate.id
            }
        }
        return null
    }
}
