package com.example.notefix.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.sp
import com.example.notefix.engine.InlineSpan
import com.example.notefix.ui.theme.JetBrainsMonoFamily

enum class RichStyleFlag {
    BOLD,
    ITALIC,
    CODE,
    SUP,
    SUB,
}

enum class ParagraphListKind {
    NONE,
    BULLETED,
    NUMBERED,
}

internal val BULLET_LINE_REGEX = Regex("^([ \\t]*)([•◦▪\\-*]) (.*)$")
internal val NUMBERED_LINE_REGEX = Regex("^([ \\t]*)(\\d+)([.)]) (.*)$")

internal const val LIST_INDENT_STEP = "    "

internal fun listIndentDepth(indent: String): Int {
    val width = indent.replace("\t", LIST_INDENT_STEP).length
    return when {
        width <= 0 -> 0
        width <= 4 -> 1
        else -> 2
    }
}

internal fun bulletMarkerForDepth(depth: Int): String = when (depth.coerceIn(0, 2)) {
    0 -> "•"
    1 -> "◦"
    else -> "▪"
}

data class CharStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val sup: Boolean = false,
    val sub: Boolean = false,
) {
    fun has(flag: RichStyleFlag): Boolean = when (flag) {
        RichStyleFlag.BOLD -> bold
        RichStyleFlag.ITALIC -> italic
        RichStyleFlag.CODE -> code
        RichStyleFlag.SUP -> sup
        RichStyleFlag.SUB -> sub
    }

    fun withFlag(flag: RichStyleFlag, enabled: Boolean): CharStyle = when (flag) {
        RichStyleFlag.BOLD -> copy(bold = enabled)
        RichStyleFlag.ITALIC -> copy(italic = enabled)
        RichStyleFlag.CODE -> copy(code = enabled)
        RichStyleFlag.SUP -> copy(sup = enabled, sub = if (enabled) false else sub)
        RichStyleFlag.SUB -> copy(sub = enabled, sup = if (enabled) false else sup)
    }

    fun toggle(flag: RichStyleFlag): CharStyle = withFlag(flag, !has(flag))
}

/**
 * Parallel character-level style buffer backed by a standard Compose [TextFieldValue].
 * Keeps a strict 1:1 invariant (`styles.size == fieldValue.text.length`) so rendering via
 * [VisualTransformation] uses [OffsetMapping.Identity] with zero IME or cursor drift.
 */
data class RichTextState(
    val fieldValue: TextFieldValue,
    val styles: List<CharStyle>,
    val activeStyle: CharStyle = CharStyle(),
) {
    val text: String get() = fieldValue.text

    fun isFlagActive(flag: RichStyleFlag): Boolean {
        val len = fieldValue.text.length
        val start = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, len)
        val end = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(start, len)
        return if (start < end) {
            (start until end).all { styles.getOrElse(it) { CharStyle() }.has(flag) }
        } else {
            activeStyle.has(flag)
        }
    }

    fun activeListKind(): ParagraphListKind {
        val text = fieldValue.text
        val range = selectedLineRanges(text, fieldValue.selection)
        if (range.isEmpty()) return ParagraphListKind.NONE
        val lines = range.map { text.substring(it.first, it.second) }
        val targets = if (lines.size > 1) lines.filter { it.isNotBlank() }.ifEmpty { lines } else lines
        return when {
            targets.all { BULLET_LINE_REGEX.matches(it) } -> ParagraphListKind.BULLETED
            targets.all { NUMBERED_LINE_REGEX.matches(it) } -> ParagraphListKind.NUMBERED
            else -> ParagraphListKind.NONE
        }
    }

    fun onValueChange(
        newValue: TextFieldValue,
        autoContinueLists: Boolean = false,
    ): RichTextState {
        val oldText = fieldValue.text
        val newText = newValue.text

        if (oldText == newText) {
            // Selection/cursor moved without text edits -> sync typing style to character before cursor
            val newActive = if (newValue.selection != fieldValue.selection) {
                val cursor = minOf(newValue.selection.start, newValue.selection.end).coerceIn(0, newText.length)
                if (newValue.selection.collapsed) {
                    if (cursor > 0 && cursor <= styles.size) {
                        styles[cursor - 1]
                    } else {
                        styles.firstOrNull() ?: CharStyle()
                    }
                } else {
                    styles.getOrNull(cursor) ?: activeStyle
                }
            } else {
                activeStyle
            }
            return copy(fieldValue = newValue, activeStyle = newActive)
        }

        // Compute minimal common prefix & suffix diff
        val oldLen = oldText.length
        val newLen = newText.length
        var prefix = 0
        val maxPrefix = minOf(oldLen, newLen)
        while (prefix < maxPrefix && oldText[prefix] == newText[prefix]) {
            prefix++
        }

        var suffix = 0
        val maxSuffix = minOf(oldLen - prefix, newLen - prefix)
        while (suffix < maxSuffix && oldText[oldLen - 1 - suffix] == newText[newLen - 1 - suffix]) {
            suffix++
        }

        val insertedCount = newLen - prefix - suffix
        val removedEnd = oldLen - suffix

        // Handle Enter auto-continuation / list exit on bulleted & numbered lines
        if (autoContinueLists &&
            insertedCount == 1 &&
            removedEnd == prefix &&
            newText[prefix] == '\n' &&
            newValue.selection.collapsed
        ) {
            val lineStart = if (prefix == 0) 0 else oldText.lastIndexOf('\n', prefix - 1) + 1
            val prevLine = oldText.substring(lineStart, prefix)
            val bulletMatch = BULLET_LINE_REGEX.matchEntire(prevLine)
            val numberMatch = if (bulletMatch == null) NUMBERED_LINE_REGEX.matchEntire(prevLine) else null

            if (bulletMatch != null) {
                val indent = bulletMatch.groupValues[1]
                val marker = bulletMatch.groupValues[2]
                val body = bulletMatch.groupValues[3]
                if (body.isBlank()) {
                    // Exit empty bullet item cleanly
                    val updatedText = oldText.substring(0, lineStart) + oldText.substring(removedEnd)
                    val updatedStyles = ArrayList<CharStyle>(updatedText.length)
                    for (i in 0 until lineStart) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    for (i in removedEnd until oldLen) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    return RichTextState(
                        fieldValue = TextFieldValue(updatedText, TextRange(lineStart)),
                        styles = updatedStyles,
                        activeStyle = CharStyle(),
                    )
                } else {
                    val continuation = "$indent$marker "
                    val updatedText = newText.substring(0, prefix + 1) + continuation + newText.substring(prefix + 1)
                    val updatedStyles = ArrayList<CharStyle>(updatedText.length)
                    for (i in 0 until prefix) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    repeat(1 + continuation.length) { updatedStyles.add(CharStyle()) }
                    for (i in removedEnd until oldLen) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    return RichTextState(
                        fieldValue = TextFieldValue(updatedText, TextRange(prefix + 1 + continuation.length)),
                        styles = updatedStyles,
                        activeStyle = CharStyle(),
                    )
                }
            } else if (numberMatch != null) {
                val indent = numberMatch.groupValues[1]
                val num = numberMatch.groupValues[2].toIntOrNull() ?: 1
                val delim = numberMatch.groupValues[3]
                val body = numberMatch.groupValues[4]
                if (body.isBlank()) {
                    // Exit empty numbered item cleanly
                    val updatedText = oldText.substring(0, lineStart) + oldText.substring(removedEnd)
                    val updatedStyles = ArrayList<CharStyle>(updatedText.length)
                    for (i in 0 until lineStart) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    for (i in removedEnd until oldLen) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    return RichTextState(
                        fieldValue = TextFieldValue(updatedText, TextRange(lineStart)),
                        styles = updatedStyles,
                        activeStyle = CharStyle(),
                    )
                } else {
                    val continuation = "$indent${num + 1}$delim "
                    val updatedText = newText.substring(0, prefix + 1) + continuation + newText.substring(prefix + 1)
                    val updatedStyles = ArrayList<CharStyle>(updatedText.length)
                    for (i in 0 until prefix) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    repeat(1 + continuation.length) { updatedStyles.add(CharStyle()) }
                    for (i in removedEnd until oldLen) updatedStyles.add(styles.getOrElse(i) { CharStyle() })
                    return RichTextState(
                        fieldValue = TextFieldValue(updatedText, TextRange(prefix + 1 + continuation.length)),
                        styles = updatedStyles,
                        activeStyle = CharStyle(),
                    )
                }
            }
        }

        val updatedStyles = ArrayList<CharStyle>(newLen)
        for (i in 0 until prefix) {
            updatedStyles.add(styles.getOrElse(i) { CharStyle() })
        }
        if (insertedCount > 0) {
            // Use the explicit activeStyle (which tracks cursor position & toolbar toggles)
            repeat(insertedCount) {
                updatedStyles.add(activeStyle)
            }
        }
        for (i in removedEnd until oldLen) {
            updatedStyles.add(styles.getOrElse(i) { CharStyle() })
        }

        return copy(
            fieldValue = newValue,
            styles = updatedStyles,
        )
    }

    fun toggleListPrefix(ordered: Boolean): RichTextState {
        val text = fieldValue.text
        val ranges = selectedLineRanges(text, fieldValue.selection)
        if (ranges.isEmpty()) return this

        val lines = ranges.map { text.substring(it.first, it.second) }
        val nonBlankMask = lines.map { it.isNotBlank() }
        val targetIndices = if (ranges.size > 1 && nonBlankMask.any { it }) {
            ranges.indices.filter { nonBlankMask[it] }
        } else {
            ranges.indices.toList()
        }

        val targetKind = if (ordered) ParagraphListKind.NUMBERED else ParagraphListKind.BULLETED
        val turnOff = targetIndices.all { idx ->
            val line = lines[idx]
            if (targetKind == ParagraphListKind.BULLETED) {
                BULLET_LINE_REGEX.matches(line)
            } else {
                NUMBERED_LINE_REGEX.matches(line)
            }
        }

        // Determine starting number if continuing right after an existing numbered line
        var nextNum = 1
        if (ordered && !turnOff) {
            val firstStart = ranges.first().first
            if (firstStart > 0 && text[firstStart - 1] == '\n') {
                val prevEnd = firstStart - 1
                val prevStart = if (prevEnd == 0) 0 else text.lastIndexOf('\n', prevEnd - 1) + 1
                val prevLine = text.substring(prevStart, prevEnd)
                val prevMatch = NUMBERED_LINE_REGEX.matchEntire(prevLine)
                if (prevMatch != null) {
                    nextNum = (prevMatch.groupValues[2].toIntOrNull() ?: 0) + 1
                }
            }
        }

        val newTextBuilder = StringBuilder()
        val newStyles = ArrayList<CharStyle>(text.length + 16)
        var cursor = 0
        var selStart = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, text.length)
        var selEnd = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(selStart, text.length)
        var deltaForStart = 0
        var deltaForEnd = 0

        val targetSet = targetIndices.toSet()
        for (i in ranges.indices) {
            val (lStart, lEnd) = ranges[i]
            if (lStart > cursor) {
                newTextBuilder.append(text, cursor, lStart)
                for (k in cursor until lStart) newStyles.add(styles.getOrElse(k) { CharStyle() })
            }
            val line = lines[i]
            if (i in targetSet) {
                val bulletMatch = BULLET_LINE_REGEX.matchEntire(line)
                val numberMatch = if (bulletMatch == null) NUMBERED_LINE_REGEX.matchEntire(line) else null
                val indent = bulletMatch?.groupValues?.get(1) ?: numberMatch?.groupValues?.get(1) ?: ""
                val oldPrefixLen = when {
                    bulletMatch != null -> indent.length + bulletMatch.groupValues[2].length + 1
                    numberMatch != null -> indent.length + numberMatch.groupValues[2].length + numberMatch.groupValues[3].length + 1
                    else -> 0
                }
                val newPrefix = if (turnOff) {
                    indent
                } else if (ordered) {
                    val p = "$indent$nextNum. "
                    nextNum++
                    p
                } else {
                    "$indent${bulletMarkerForDepth(listIndentDepth(indent))} "
                }

                newTextBuilder.append(newPrefix)
                repeat(newPrefix.length) { newStyles.add(CharStyle()) }
                val bodyStart = lStart + oldPrefixLen
                newTextBuilder.append(text, bodyStart, lEnd)
                for (k in bodyStart until lEnd) newStyles.add(styles.getOrElse(k) { CharStyle() })

                val lineDelta = newPrefix.length - oldPrefixLen
                if (selStart >= lStart + oldPrefixLen) {
                    deltaForStart += lineDelta
                } else if (selStart >= lStart) {
                    deltaForStart += (newPrefix.length - (selStart - lStart))
                }
                if (selEnd >= lStart + oldPrefixLen) {
                    deltaForEnd += lineDelta
                } else if (selEnd >= lStart) {
                    deltaForEnd += (newPrefix.length - (selEnd - lStart))
                }
            } else {
                newTextBuilder.append(line)
                for (k in lStart until lEnd) newStyles.add(styles.getOrElse(k) { CharStyle() })
            }
            cursor = lEnd
        }

        if (cursor < text.length) {
            newTextBuilder.append(text, cursor, text.length)
            for (k in cursor until text.length) newStyles.add(styles.getOrElse(k) { CharStyle() })
        }

        val updatedText = newTextBuilder.toString()
        val updatedStart = (selStart + deltaForStart).coerceIn(0, updatedText.length)
        val updatedEnd = (selEnd + deltaForEnd).coerceIn(updatedStart, updatedText.length)
        return RichTextState(
            fieldValue = TextFieldValue(updatedText, TextRange(updatedStart, updatedEnd)),
            styles = newStyles,
            activeStyle = activeStyle,
        )
    }

    fun canIndentList(): Boolean {
        val text = fieldValue.text
        return selectedLineRanges(text, fieldValue.selection).any { (s, e) ->
            val line = text.substring(s, e)
            val m = BULLET_LINE_REGEX.matchEntire(line) ?: NUMBERED_LINE_REGEX.matchEntire(line)
            if (m == null) {
                false
            } else {
                val depth = listIndentDepth(m.groupValues[1])
                depth < 2
            }
        }
    }

    fun canOutdentList(): Boolean {
        val text = fieldValue.text
        return selectedLineRanges(text, fieldValue.selection).any { (s, e) ->
            val line = text.substring(s, e)
            val m = BULLET_LINE_REGEX.matchEntire(line) ?: NUMBERED_LINE_REGEX.matchEntire(line)
            if (m == null) {
                false
            } else {
                val depth = listIndentDepth(m.groupValues[1])
                depth > 0
            }
        }
    }

    fun indentListLines(increase: Boolean): RichTextState {
        val text = fieldValue.text
        val ranges = selectedLineRanges(text, fieldValue.selection)
        if (ranges.isEmpty()) return this

        // Build full list of all lines before first selected line to find numbered siblings at target depth
        val allRanges = selectedLineRanges(text, TextRange(0, text.length))
        val newTextBuilder = StringBuilder()
        val newStyles = ArrayList<CharStyle>(text.length + 12)
        var cursor = 0
        val selStart = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, text.length)
        val selEnd = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(selStart, text.length)
        var deltaForStart = 0
        var deltaForEnd = 0
        var changed = false

        val selectedSet = ranges.toSet()
        // Track updated line strings so multi-line selection indenting/outdenting chains numbering cleanly
        val resolvedLines = ArrayList<String>(allRanges.size)

        for (idx in allRanges.indices) {
            val (lStart, lEnd) = allRanges[idx]
            val line = text.substring(lStart, lEnd)
            if (Pair(lStart, lEnd) !in selectedSet) {
                resolvedLines.add(line)
                continue
            }

            if (lStart > cursor) {
                newTextBuilder.append(text, cursor, lStart)
                for (k in cursor until lStart) newStyles.add(styles.getOrElse(k) { CharStyle() })
            }

            val bulletMatch = BULLET_LINE_REGEX.matchEntire(line)
            val numberMatch = if (bulletMatch == null) NUMBERED_LINE_REGEX.matchEntire(line) else null

            if (bulletMatch != null) {
                val oldIndent = bulletMatch.groupValues[1]
                val oldDepth = listIndentDepth(oldIndent)
                val newDepth = if (increase) (oldDepth + 1).coerceAtMost(2) else (oldDepth - 1).coerceAtLeast(0)
                if (newDepth != oldDepth) {
                    changed = true
                    val oldPrefixLen = oldIndent.length + bulletMatch.groupValues[2].length + 1
                    val newPrefix = "${LIST_INDENT_STEP.repeat(newDepth)}${bulletMarkerForDepth(newDepth)} "
                    newTextBuilder.append(newPrefix)
                    repeat(newPrefix.length) { newStyles.add(CharStyle()) }
                    val bodyStart = lStart + oldPrefixLen
                    newTextBuilder.append(text, bodyStart, lEnd)
                    for (k in bodyStart until lEnd) newStyles.add(styles.getOrElse(k) { CharStyle() })

                    val lineDelta = newPrefix.length - oldPrefixLen
                    if (selStart >= bodyStart) {
                        deltaForStart += lineDelta
                    } else if (selStart >= lStart) {
                        deltaForStart += (newPrefix.length - (selStart - lStart))
                    }
                    if (selEnd >= bodyStart) {
                        deltaForEnd += lineDelta
                    } else if (selEnd >= lStart) {
                        deltaForEnd += (newPrefix.length - (selEnd - lStart))
                    }
                    resolvedLines.add(newPrefix + text.substring(bodyStart, lEnd))
                } else {
                    newTextBuilder.append(line)
                    for (k in lStart until lEnd) newStyles.add(styles.getOrElse(k) { CharStyle() })
                    resolvedLines.add(line)
                }
            } else if (numberMatch != null) {
                val oldIndent = numberMatch.groupValues[1]
                val oldDepth = listIndentDepth(oldIndent)
                val newDepth = if (increase) (oldDepth + 1).coerceAtMost(2) else (oldDepth - 1).coerceAtLeast(0)
                if (newDepth != oldDepth) {
                    changed = true
                    val oldPrefixLen = oldIndent.length + numberMatch.groupValues[2].length + numberMatch.groupValues[3].length + 1
                    val delim = numberMatch.groupValues[3]
                    var newNum = 1
                    for (p in (resolvedLines.size - 1) downTo 0) {
                        val prevLine = resolvedLines[p]
                        val pm = NUMBERED_LINE_REGEX.matchEntire(prevLine)
                        val bm = if (pm == null) BULLET_LINE_REGEX.matchEntire(prevLine) else null
                        if (pm != null) {
                            val pd = listIndentDepth(pm.groupValues[1])
                            if (pd == newDepth) {
                                newNum = (pm.groupValues[2].toIntOrNull() ?: 0) + 1
                                break
                            } else if (pd < newDepth) {
                                break
                            }
                        } else if (bm != null) {
                            val pd = listIndentDepth(bm.groupValues[1])
                            if (pd < newDepth) break
                        } else {
                            break
                        }
                    }
                    val newPrefix = "${LIST_INDENT_STEP.repeat(newDepth)}$newNum$delim "
                    newTextBuilder.append(newPrefix)
                    repeat(newPrefix.length) { newStyles.add(CharStyle()) }
                    val bodyStart = lStart + oldPrefixLen
                    newTextBuilder.append(text, bodyStart, lEnd)
                    for (k in bodyStart until lEnd) newStyles.add(styles.getOrElse(k) { CharStyle() })

                    val lineDelta = newPrefix.length - oldPrefixLen
                    if (selStart >= bodyStart) {
                        deltaForStart += lineDelta
                    } else if (selStart >= lStart) {
                        deltaForStart += (newPrefix.length - (selStart - lStart))
                    }
                    if (selEnd >= bodyStart) {
                        deltaForEnd += lineDelta
                    } else if (selEnd >= lStart) {
                        deltaForEnd += (newPrefix.length - (selEnd - lStart))
                    }
                    resolvedLines.add(newPrefix + text.substring(bodyStart, lEnd))
                } else {
                    newTextBuilder.append(line)
                    for (k in lStart until lEnd) newStyles.add(styles.getOrElse(k) { CharStyle() })
                    resolvedLines.add(line)
                }
            } else {
                newTextBuilder.append(line)
                for (k in lStart until lEnd) newStyles.add(styles.getOrElse(k) { CharStyle() })
                resolvedLines.add(line)
            }
            cursor = lEnd
        }

        if (!changed) return this
        if (cursor < text.length) {
            newTextBuilder.append(text, cursor, text.length)
            for (k in cursor until text.length) newStyles.add(styles.getOrElse(k) { CharStyle() })
        }

        val updatedText = newTextBuilder.toString()
        val updatedStart = (selStart + deltaForStart).coerceIn(0, updatedText.length)
        val updatedEnd = (selEnd + deltaForEnd).coerceIn(updatedStart, updatedText.length)
        return RichTextState(
            fieldValue = TextFieldValue(updatedText, TextRange(updatedStart, updatedEnd)),
            styles = newStyles,
            activeStyle = activeStyle,
        )
    }

    fun toggleStyle(flag: RichStyleFlag): RichTextState {
        val len = fieldValue.text.length
        val start = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, len)
        val end = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(start, len)

        if (start == end) {
            return copy(activeStyle = activeStyle.toggle(flag))
        }

        val allEnabled = (start until end).all { styles.getOrElse(it) { CharStyle() }.has(flag) }
        val nextEnabled = !allEnabled
        val updatedStyles = styles.toMutableList()
        for (i in start until end) {
            if (i in updatedStyles.indices) {
                updatedStyles[i] = updatedStyles[i].withFlag(flag, nextEnabled)
            }
        }
        return copy(
            styles = updatedStyles,
            activeStyle = activeStyle.withFlag(flag, nextEnabled),
        )
    }

    fun insertText(snippet: String): RichTextState {
        if (snippet.isEmpty()) return this
        val text = fieldValue.text
        val start = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, text.length)
        val end = maxOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(start, text.length)
        val updatedText = text.substring(0, start) + snippet + text.substring(end)
        val updatedValue = TextFieldValue(
            text = updatedText,
            selection = TextRange(start + snippet.length),
        )
        return onValueChange(updatedValue)
    }

    fun insertLinePrefix(prefix: String): RichTextState {
        val text = fieldValue.text
        val cursor = minOf(fieldValue.selection.start, fieldValue.selection.end).coerceIn(0, text.length)
        val needsNewline = cursor > 0 && text[cursor - 1] != '\n'
        val insertion = if (needsNewline) "\n$prefix" else prefix
        return insertText(insertion)
    }

    fun spansFromRange(start: Int, end: Int): List<InlineSpan> {
        val raw = fieldValue.text
        val safeStart = start.coerceIn(0, raw.length)
        val safeEnd = end.coerceIn(safeStart, raw.length)
        if (safeStart == safeEnd) return emptyList()
        val result = mutableListOf<InlineSpan>()
        var runStart = safeStart
        var runStyle = styles.getOrElse(safeStart) { CharStyle() }
        for (i in (safeStart + 1) until safeEnd) {
            val s = styles.getOrElse(i) { CharStyle() }
            if (s != runStyle) {
                result.add(
                    InlineSpan(
                        text = raw.substring(runStart, i),
                        bold = runStyle.bold,
                        italic = runStyle.italic,
                        code = runStyle.code,
                        sup = runStyle.sup,
                        sub = runStyle.sub,
                    )
                )
                runStart = i
                runStyle = s
            }
        }
        result.add(
            InlineSpan(
                text = raw.substring(runStart, safeEnd),
                bold = runStyle.bold,
                italic = runStyle.italic,
                code = runStyle.code,
                sup = runStyle.sup,
                sub = runStyle.sub,
            )
        )
        return result
    }

    private fun selectedLineRanges(text: String, selection: TextRange): List<Pair<Int, Int>> {
        val len = text.length
        val start = minOf(selection.start, selection.end).coerceIn(0, len)
        val rawEnd = maxOf(selection.start, selection.end).coerceIn(start, len)
        val effectiveEnd = if (rawEnd > start && rawEnd <= len && text[rawEnd - 1] == '\n') rawEnd - 1 else rawEnd

        val firstLineStart = if (start == 0) 0 else text.lastIndexOf('\n', start - 1) + 1
        val ranges = mutableListOf<Pair<Int, Int>>()
        var lineStart = firstLineStart
        while (lineStart <= len) {
            val nl = text.indexOf('\n', lineStart)
            val lineEnd = if (nl == -1) len else nl
            ranges.add(lineStart to lineEnd)
            if (nl == -1 || lineEnd >= effectiveEnd) break
            lineStart = nl + 1
        }
        return ranges
    }

    fun toSpans(): List<InlineSpan> {
        val raw = fieldValue.text
        if (raw.isEmpty()) return emptyList()
        val result = mutableListOf<InlineSpan>()
        var runStart = 0
        var runStyle = styles.getOrElse(0) { CharStyle() }
        for (i in 1 until raw.length) {
            val s = styles.getOrElse(i) { CharStyle() }
            if (s != runStyle) {
                result.add(
                    InlineSpan(
                        text = raw.substring(runStart, i),
                        bold = runStyle.bold,
                        italic = runStyle.italic,
                        code = runStyle.code,
                        sup = runStyle.sup,
                        sub = runStyle.sub,
                    )
                )
                runStart = i
                runStyle = s
            }
        }
        result.add(
            InlineSpan(
                text = raw.substring(runStart),
                bold = runStyle.bold,
                italic = runStyle.italic,
                code = runStyle.code,
                sup = runStyle.sup,
                sub = runStyle.sub,
            )
        )
        return result
    }

    fun toVisualTransformation(codeBg: Color, defaultBold: Boolean = false): VisualTransformation {
        val snapshotStyles = styles
        return VisualTransformation { annotated ->
            val styled = buildAnnotatedString {
                append(annotated.text)
                val len = annotated.text.length
                if (len > 0) {
                    var runStart = 0
                    var runStyle = snapshotStyles.getOrElse(0) { CharStyle() }
                    for (i in 1..len) {
                        val next = if (i < len) snapshotStyles.getOrElse(i) { CharStyle() } else null
                        if (next != runStyle) {
                            val spanStyle = toSpanStyle(runStyle, codeBg, defaultBold)
                            if (spanStyle != null) {
                                addStyle(spanStyle, runStart, i)
                            }
                            if (next != null) {
                                runStart = i
                                runStyle = next
                            }
                        }
                    }
                }
            }
            TransformedText(styled, OffsetMapping.Identity)
        }
    }

    private fun toSpanStyle(
        style: CharStyle,
        codeBg: Color,
        defaultBold: Boolean,
    ): SpanStyle? {
        val hasAny = style.bold || style.italic || style.code || style.sup || style.sub
        if (!hasAny) return null
        return SpanStyle(
            fontWeight = if (style.bold || defaultBold) FontWeight.Bold else null,
            fontStyle = if (style.italic) FontStyle.Italic else null,
            fontFamily = if (style.code) JetBrainsMonoFamily else null,
            background = if (style.code) codeBg else Color.Unspecified,
            fontSize = if (style.sup || style.sub) 11.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
            baselineShift = when {
                style.sup -> BaselineShift.Superscript
                style.sub -> BaselineShift.Subscript
                else -> null
            },
        )
    }

    companion object {
        fun fromSpans(
            spans: List<InlineSpan>,
            placeCursorAtEnd: Boolean = true,
            defaultStyle: CharStyle = CharStyle(),
        ): RichTextState {
            val textBuilder = StringBuilder()
            val styleList = mutableListOf<CharStyle>()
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
                repeat(span.text.length) {
                    styleList.add(cs)
                }
            }
            val text = textBuilder.toString()
            val cursor = if (placeCursorAtEnd) text.length else 0
            val active = styleList.lastOrNull() ?: defaultStyle
            return RichTextState(
                fieldValue = TextFieldValue(text = text, selection = TextRange(cursor)),
                styles = styleList,
                activeStyle = active,
            )
        }

        fun fromPlainText(
            text: String,
            defaultStyle: CharStyle = CharStyle(),
        ): RichTextState {
            val styleList = List(text.length) { defaultStyle }
            return RichTextState(
                fieldValue = TextFieldValue(text = text, selection = TextRange(text.length)),
                styles = styleList,
                activeStyle = defaultStyle,
            )
        }

        fun empty(defaultStyle: CharStyle = CharStyle()): RichTextState = RichTextState(
            fieldValue = TextFieldValue("", TextRange(0)),
            styles = emptyList(),
            activeStyle = defaultStyle,
        )
    }
}
