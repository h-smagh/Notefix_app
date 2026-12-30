package com.example.notefix.engine

/**
 * Parsed single visual line within a table cell, distinguishing list lines
 * so both Compose preview and PDF/PNG canvas export apply crisp hanging indents.
 */
data class TableCellLine(
    val depth: Int,
    val marker: String?,
    val isOrdered: Boolean,
    val bodySpans: List<InlineSpan>,
)

private val CELL_LIST_MARKER_REGEX = Regex("^([ \\t]*)([•◦▪\\-*+]|\\d+[.)])([ \\t]+)(.*)$")

/**
 * Splits a cell's [InlineSpan] list into separate visual lines at '\n'
 * while preserving every inline style across line boundaries.
 */
fun splitSpansIntoLines(spans: List<InlineSpan>): List<List<InlineSpan>> {
    if (spans.isEmpty()) return listOf(emptyList())
    val lines = mutableListOf<MutableList<InlineSpan>>()
    var current = mutableListOf<InlineSpan>()
    lines.add(current)

    for (span in spans) {
        val parts = span.text.split('\n')
        for (i in parts.indices) {
            if (i > 0) {
                current = mutableListOf()
                lines.add(current)
            }
            if (parts[i].isNotEmpty()) {
                current.add(span.copy(text = parts[i]))
            }
        }
    }
    return lines
}

/**
 * Parses a single table-cell line for leading indentation and optional bullet or ordered marker.
 */
fun parseTableCellLine(lineSpans: List<InlineSpan>): TableCellLine {
    val raw = lineSpans.joinToString("") { it.text }
    val match = CELL_LIST_MARKER_REGEX.find(raw)
        ?: return TableCellLine(
            depth = 0,
            marker = null,
            isOrdered = false,
            bodySpans = lineSpans,
        )

    val ws = match.groupValues[1].replace("\t", "  ")
    val rawMarker = match.groupValues[2]
    val prefixLen = match.groupValues[1].length + rawMarker.length + match.groupValues[3].length
    val depth = (ws.length / 2).coerceIn(0, 3)
    val isOrdered = rawMarker.first().isDigit()
    val displayMarker = if (isOrdered) {
        rawMarker
    } else {
        when (rawMarker) {
            "-", "*", "+" -> when (depth) {
                0 -> "•"
                1 -> "◦"
                else -> "▪"
            }
            else -> rawMarker
        }
    }

    return TableCellLine(
        depth = depth,
        marker = displayMarker,
        isOrdered = isOrdered,
        bodySpans = dropLeadingChars(lineSpans, prefixLen),
    )
}

private fun dropLeadingChars(spans: List<InlineSpan>, count: Int): List<InlineSpan> {
    if (count <= 0) return spans
    var remaining = count
    val out = mutableListOf<InlineSpan>()
    for (span in spans) {
        if (remaining <= 0) {
            out.add(span)
        } else if (span.text.length <= remaining) {
            remaining -= span.text.length
        } else {
            out.add(span.copy(text = span.text.substring(remaining)))
            remaining = 0
        }
    }
    return out
}
