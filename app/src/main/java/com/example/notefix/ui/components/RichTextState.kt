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

    fun onValueChange(newValue: TextFieldValue): RichTextState {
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
