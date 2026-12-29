package com.example.notefix

import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.EditableItem
import com.example.notefix.ui.EditableItemHelper
import com.example.notefix.ui.EditableItemKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorEnhancementsTest {

    private fun paragraph(id: Long, vararg spans: InlineSpan) = EditableItem(
        id = id,
        kind = EditableItemKind.PARAGRAPH,
        blocks = listOf(NoteBlock.Paragraph(spans.toList())),
    )

    @Test
    fun convertItemKind_preservesFormattingAcrossTextBlocks() {
        val original = paragraph(
            10L,
            InlineSpan("Key "),
            InlineSpan("formula", bold = true),
            InlineSpan(" term", italic = true),
        )

        val asHeading = EditableItemHelper.convertItemKind(original, EditableItemKind.HEADING)
        assertNotNull(asHeading)
        assertEquals(EditableItemKind.HEADING, asHeading!!.kind)
        val hBlock = asHeading.blocks.first() as NoteBlock.Heading
        assertEquals(2, hBlock.level)
        assertEquals(3, hBlock.spans.size)
        assertTrue(hBlock.spans[1].bold)
        assertTrue(hBlock.spans[2].italic)

        val asQuote = EditableItemHelper.convertItemKind(asHeading, EditableItemKind.QUOTE)
        assertNotNull(asQuote)
        assertEquals(EditableItemKind.QUOTE, asQuote!!.kind)
        assertEquals(3, (asQuote.blocks.first() as NoteBlock.Quote).spans.size)

        val backToPara = EditableItemHelper.convertItemKind(asQuote, EditableItemKind.PARAGRAPH)
        assertNotNull(backToPara)
        assertEquals(EditableItemKind.PARAGRAPH, backToPara!!.kind)
        assertEquals(10L, backToPara.id)
    }

    @Test
    fun convertItemKind_rejectsNonTextOrSameKind() {
        val divider = EditableItem(1L, EditableItemKind.DIVIDER, listOf(NoteBlock.Divider))
        val equation = EditableItem(2L, EditableItemKind.EQUATION, listOf(NoteBlock.MathBlock(listOf(InlineSpan("E=mc^2")))))
        val para = paragraph(3L, InlineSpan("hi"))

        assertNull(EditableItemHelper.convertItemKind(divider, EditableItemKind.PARAGRAPH))
        assertNull(EditableItemHelper.convertItemKind(equation, EditableItemKind.QUOTE))
        assertNull(EditableItemHelper.convertItemKind(para, EditableItemKind.PARAGRAPH))
    }

    @Test
    fun buildOutline_extractsNonEmptyHeadingsInOrder() {
        val items = listOf(
            paragraph(1L, InlineSpan("Lead text")),
            EditableItem(2L, EditableItemKind.HEADING, listOf(NoteBlock.Heading(1, listOf(InlineSpan("Chapter 1"))))),
            EditableItem(3L, EditableItemKind.HEADING, listOf(NoteBlock.Heading(2, listOf(InlineSpan("   "))))),
            paragraph(4L, InlineSpan("Body")),
            EditableItem(5L, EditableItemKind.HEADING, listOf(NoteBlock.Heading(2, listOf(InlineSpan("Key "), InlineSpan("Ideas"))))),
            EditableItem(6L, EditableItemKind.DIVIDER, listOf(NoteBlock.Divider)),
            EditableItem(7L, EditableItemKind.HEADING, listOf(NoteBlock.Heading(3, listOf(InlineSpan("Summary"))))),
        )

        val outline = EditableItemHelper.buildOutline(items)
        assertEquals(3, outline.size)
        assertEquals(2L, outline[0].itemId)
        assertEquals(1, outline[0].itemIndex)
        assertEquals(1, outline[0].level)
        assertEquals("Chapter 1", outline[0].title)
        assertEquals(5L, outline[1].itemId)
        assertEquals(4, outline[1].itemIndex)
        assertEquals("Key Ideas", outline[1].title)
        assertEquals(7L, outline[2].itemId)
        assertEquals(6, outline[2].itemIndex)
        assertEquals(3, outline[2].level)
    }

    @Test
    fun draftState_supportsFormattingShortcutsSelectAllAndUndoRedo() {
        val draft = com.example.notefix.ui.components.BlockEditorDraftState(
            initialKind = EditableItemKind.PARAGRAPH,
            initialBlocks = listOf(NoteBlock.Paragraph(listOf(InlineSpan("Hello world")))),
            fixOptions = com.example.notefix.engine.FixOptions(),
        )

        assertTrue(draft.selectAllActive())
        assertEquals(0, draft.textState.fieldValue.selection.start)
        assertEquals(11, draft.textState.fieldValue.selection.end)

        assertTrue(draft.toggleBold())
        assertTrue(draft.textState.styles.all { it.bold })
        assertTrue(draft.toggleItalic())
        assertTrue(draft.textState.styles.all { it.bold && it.italic })

        assertTrue(draft.undoDraft())
        assertTrue(draft.textState.styles.all { it.bold && !it.italic })
        assertTrue(draft.undoDraft())
        assertTrue(draft.textState.styles.all { !it.bold && !it.italic })

        assertTrue(draft.redoDraft())
        assertTrue(draft.textState.styles.all { it.bold && !it.italic })
    }

    @Test
    fun nextEditableItemId_skipsDividersAndRespectsBounds() {
        val items = listOf(
            paragraph(1L, InlineSpan("First")),
            EditableItem(2L, EditableItemKind.HEADING, listOf(NoteBlock.Heading(2, listOf(InlineSpan("Section"))))),
            EditableItem(3L, EditableItemKind.DIVIDER, listOf(NoteBlock.Divider)),
            EditableItem(4L, EditableItemKind.DIVIDER, listOf(NoteBlock.Divider)),
            paragraph(5L, InlineSpan("After dividers")),
            EditableItem(6L, EditableItemKind.DIVIDER, listOf(NoteBlock.Divider)),
        )

        assertEquals(2L, EditableItemHelper.nextEditableItemId(items, 1L))
        assertEquals(5L, EditableItemHelper.nextEditableItemId(items, 2L)) // Skips consecutive dividers
        assertEquals(5L, EditableItemHelper.nextEditableItemId(items, 3L))
        assertNull(EditableItemHelper.nextEditableItemId(items, 5L)) // Only a divider remains
        assertNull(EditableItemHelper.nextEditableItemId(items, 6L)) // Last block
        assertNull(EditableItemHelper.nextEditableItemId(items, 99L)) // Missing block
    }
}
