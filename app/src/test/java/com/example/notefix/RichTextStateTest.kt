package com.example.notefix

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.notefix.engine.InlineSpan
import com.example.notefix.ui.components.CharStyle
import com.example.notefix.ui.components.RichStyleFlag
import com.example.notefix.ui.components.RichTextState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextStateTest {

    @Test
    fun roundTripsSpansLosslesslyWithoutMarkdownMarkers() {
        val original = listOf(
            InlineSpan("Hello "),
            InlineSpan("bold", bold = true),
            InlineSpan(" and "),
            InlineSpan("italic", italic = true),
            InlineSpan(" with "),
            InlineSpan("x", italic = true),
            InlineSpan("2", sub = true),
            InlineSpan(" + "),
            InlineSpan("code", code = true),
        )

        val state = RichTextState.fromSpans(original)
        assertEquals("Hello bold and italic with x2 + code", state.text)
        assertEquals(state.text.length, state.styles.size)
        assertEquals(original, state.toSpans())
    }

    @Test
    fun toggleBoldOnSelectionFormatsAndUnformatsRange() {
        var state = RichTextState.fromPlainText("Make this bold please")
        state = state.copy(fieldValue = state.fieldValue.copy(selection = TextRange(5, 9)))

        state = state.toggleStyle(RichStyleFlag.BOLD)
        assertTrue(state.isFlagActive(RichStyleFlag.BOLD))
        assertEquals(
            listOf(
                InlineSpan("Make "),
                InlineSpan("this", bold = true),
                InlineSpan(" bold please"),
            ),
            state.toSpans(),
        )

        // Toggle off
        state = state.toggleStyle(RichStyleFlag.BOLD)
        assertFalse(state.isFlagActive(RichStyleFlag.BOLD))
        assertEquals(listOf(InlineSpan("Make this bold please")), state.toSpans())
    }

    @Test
    fun typingAfterCollapsedBoldToggleAppliesBoldToNewCharacters() {
        var state = RichTextState.fromPlainText("Hi ")
        state = state.copy(fieldValue = state.fieldValue.copy(selection = TextRange(3)))
        state = state.toggleStyle(RichStyleFlag.BOLD)
        assertTrue(state.isFlagActive(RichStyleFlag.BOLD))

        state = state.onValueChange(TextFieldValue("Hi world", TextRange(8)))
        state = state.toggleStyle(RichStyleFlag.BOLD)
        state = state.onValueChange(TextFieldValue("Hi world!", TextRange(9)))

        assertEquals(state.text.length, state.styles.size)
        assertEquals(
            listOf(
                InlineSpan("Hi "),
                InlineSpan("world", bold = true),
                InlineSpan("!"),
            ),
            state.toSpans(),
        )
    }

    @Test
    fun midStringInsertionAndDeletionMaintainStyleAlignment() {
        var state = RichTextState.fromSpans(
            listOf(
                InlineSpan("ab"),
                InlineSpan("CD", bold = true),
                InlineSpan("ef"),
            )
        )
        // Insert 'X' between 'a' and 'b' with non-bold active style
        state = state.onValueChange(TextFieldValue("abCDef", TextRange(1)))
        state = state.onValueChange(TextFieldValue("aXbCDef", TextRange(2)))
        assertEquals(state.text.length, state.styles.size)
        assertEquals(
            listOf(
                InlineSpan("aXb"),
                InlineSpan("CD", bold = true),
                InlineSpan("ef"),
            ),
            state.toSpans(),
        )

        // Delete 'C'
        state = state.onValueChange(TextFieldValue("aXbDef", TextRange(4)))
        assertEquals(state.text.length, state.styles.size)
        assertEquals(
            listOf(
                InlineSpan("aXb"),
                InlineSpan("D", bold = true),
                InlineSpan("ef"),
            ),
            state.toSpans(),
        )
    }

    @Test
    fun supAndSubAreMutuallyExclusive() {
        val sup = CharStyle().toggle(RichStyleFlag.SUP)
        assertTrue(sup.sup)
        assertFalse(sup.sub)
        val sub = sup.toggle(RichStyleFlag.SUB)
        assertFalse(sub.sup)
        assertTrue(sub.sub)
    }
}
