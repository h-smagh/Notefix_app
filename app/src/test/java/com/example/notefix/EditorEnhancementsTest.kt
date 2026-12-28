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

    private fun heading(id: Long, level: Int, text: String) = EditableItem(
        id = id,
        kind = EditableItemKind.HEADING,
        blocks = listOf(NoteBlock.Heading(level, listOf(InlineSpan(text)))),
    )

    private fun paragraph(id: Long, vararg spans: InlineSpan) = EditableItem(
        id = id,
        kind = EditableItemKind.PARAGRAPH,
        blocks = listOf(NoteBlock.Paragraph(spans.toList())),
    )

    @Test
    fun headingFold_respectsHierarchyAndStopsAtSiblingOrHigherHeading() {
        val items = listOf(
            heading(1, level = 1, "Chapter 1"),
            paragraph(2, InlineSpan("Intro")),
            heading(3, level = 2, "Section 1.1"),
            paragraph(4, InlineSpan("Body A")),
            heading(5, level = 3, "Detail 1.1.1"),
            paragraph(6, InlineSpan("Deep body")),
            heading(7, level = 2, "Section 1.2"),
            paragraph(8, InlineSpan("Body B")),
            heading(9, level = 1, "Empty Chapter"),
        )

        val foldedSub = EditableItemHelper.computeHeadingFolds(items, collapsedHeadingIds = setOf(3L))
        assertEquals(7, foldedSub.sectionCounts[1L]) // 2..8
        assertEquals(3, foldedSub.sectionCounts[3L]) // 4,5,6
        assertEquals(1, foldedSub.sectionCounts[5L]) // 6
        assertEquals(1, foldedSub.sectionCounts[7L]) // 8
        assertEquals(0, foldedSub.sectionCounts[9L])
        assertEquals(setOf(4L, 5L, 6L), foldedSub.hiddenIds)

        val foldedTop = EditableItemHelper.computeHeadingFolds(items, collapsedHeadingIds = setOf(1L))
        assertEquals(setOf(2L, 3L, 4L, 5L, 6L, 7L, 8L), foldedTop.hiddenIds)
    }

    @Test
    fun headingFold_ignoresEmptyCollapsedHeading() {
        val items = listOf(
            heading(1, level = 2, "Empty"),
            heading(2, level = 2, "Next"),
            paragraph(3, InlineSpan("Text")),
        )
        val info = EditableItemHelper.computeHeadingFolds(items, collapsedHeadingIds = setOf(1L))
        assertTrue(info.hiddenIds.isEmpty())
    }

    @Test
    fun enclosingHeadingIds_returnsOnlyAncestorHeadings() {
        val items = listOf(
            heading(1, level = 1, "Top"),
            heading(2, level = 2, "Sibling"),
            paragraph(3, InlineSpan("Sibling text")),
            heading(4, level = 2, "Active"),
            heading(5, level = 3, "Nested"),
            paragraph(6, InlineSpan("Target")),
        )
        assertEquals(setOf(1L, 4L, 5L), EditableItemHelper.enclosingHeadingIds(items, 6L))
        assertEquals(setOf(1L), EditableItemHelper.enclosingHeadingIds(items, 4L))
        assertTrue(EditableItemHelper.enclosingHeadingIds(items, 1L).isEmpty())
    }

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
}
