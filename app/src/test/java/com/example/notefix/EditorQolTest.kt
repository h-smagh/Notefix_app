package com.example.notefix

import com.example.notefix.data.PersonalNote
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.EditableItem
import com.example.notefix.ui.EditableItemHelper
import com.example.notefix.ui.EditableItemKind
import com.example.notefix.ui.components.buildPickerSymbols
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorQolTest {

    @Test
    fun personalNoteSupportsFolderFieldWithEmptyDefault() {
        val unfiled = PersonalNote(title = "Draft", content = "Hello")
        assertEquals("", unfiled.folder)

        val filed = unfiled.copy(folder = "Physics")
        assertEquals("Physics", filed.folder)
    }

    @Test
    fun buildPickerSymbolsProducesCleanDeduplicatedInsertableSymbols() {
        val symbols = buildPickerSymbols()
        val texts = symbols.map { it.insertText }

        assertTrue(symbols.isNotEmpty())
        assertEquals(texts.size, texts.toSet().size)
        assertFalse(texts.contains("abc"))
        assertFalse(texts.any { it.contains(" / ") })
        assertTrue(texts.contains("Ω"))
        assertTrue(texts.contains("ω"))
        assertTrue(texts.contains("δ"))
        assertTrue(texts.contains("Δ"))
        assertTrue(texts.contains("√"))
        assertTrue(texts.contains("°"))
        assertFalse(texts.contains("√x"))
    }

    @Test
    fun createEmptyBlocksAndEmptyCheckHandleAllBlockKinds() {
        EditableItemKind.entries.forEachIndexed { idx, kind ->
            val blocks = EditableItemHelper.createEmptyBlocks(kind)
            assertTrue("Expected non-empty block list for $kind", blocks.isNotEmpty())
            val item = EditableItem(id = idx.toLong(), kind = kind, blocks = blocks)
            if (kind == EditableItemKind.DIVIDER) {
                assertFalse("Divider should never be treated as empty", EditableItemHelper.isItemContentEmpty(item))
            } else {
                assertTrue("Newly created $kind should be empty", EditableItemHelper.isItemContentEmpty(item))
            }
        }

        val filledParagraph = EditableItem(
            id = 99L,
            kind = EditableItemKind.PARAGRAPH,
            blocks = listOf(NoteBlock.Paragraph(listOf(InlineSpan("Hello")))),
        )
        assertFalse(EditableItemHelper.isItemContentEmpty(filledParagraph))

        val listParagraph = EditableItem(
            id = 100L,
            kind = EditableItemKind.PARAGRAPH,
            blocks = listOf(NoteBlock.ListItem(ordered = false, marker = "-", depth = 0, spans = listOf(InlineSpan("Milk")))),
        )
        assertFalse(EditableItemHelper.isItemContentEmpty(listParagraph))
    }

    @Test
    fun paragraphListTogglesAndEnterContinuationWorkCleanly() {
        val plain = com.example.notefix.ui.components.RichTextState.fromPlainText("Milk")
        assertEquals(com.example.notefix.ui.components.ParagraphListKind.NONE, plain.activeListKind())

        val bulleted = plain.toggleListPrefix(ordered = false)
        assertEquals("• Milk", bulleted.text)
        assertEquals(com.example.notefix.ui.components.ParagraphListKind.BULLETED, bulleted.activeListKind())

        val afterEnter = bulleted.onValueChange(
            androidx.compose.ui.text.input.TextFieldValue(
                text = "• Milk\n",
                selection = androidx.compose.ui.text.TextRange(7),
            ),
            autoContinueLists = true,
        )
        assertEquals("• Milk\n• ", afterEnter.text)
        assertEquals(9, afterEnter.fieldValue.selection.start)

        // Pressing Enter on empty bullet exits list
        val exited = afterEnter.onValueChange(
            androidx.compose.ui.text.input.TextFieldValue(
                text = "• Milk\n• \n",
                selection = androidx.compose.ui.text.TextRange(10),
            ),
            autoContinueLists = true,
        )
        assertEquals("• Milk\n", exited.text)

        // Switching to numbered & continuing
        val numbered = plain.toggleListPrefix(ordered = true)
        assertEquals("1. Milk", numbered.text)
        assertEquals(com.example.notefix.ui.components.ParagraphListKind.NUMBERED, numbered.activeListKind())

        val numEnter = numbered.onValueChange(
            androidx.compose.ui.text.input.TextFieldValue(
                text = "1. Milk\n",
                selection = androidx.compose.ui.text.TextRange(8),
            ),
            autoContinueLists = true,
        )
        assertEquals("1. Milk\n2. ", numEnter.text)

        // Toggle off numbered
        assertEquals("Milk", numbered.toggleListPrefix(ordered = true).text)
    }

    @Test
    fun paragraphBlocksRoundTripMixedTextAndStyledLists() {
        val original: List<NoteBlock> = listOf(
            NoteBlock.Paragraph(listOf(InlineSpan("Intro:"))),
            NoteBlock.ListItem(
                ordered = false,
                marker = "-",
                depth = 0,
                spans = listOf(InlineSpan("Bold item", bold = true)),
            ),
            NoteBlock.ListItem(
                ordered = true,
                marker = "1.",
                depth = 1,
                spans = listOf(InlineSpan("Nested", italic = true)),
            ),
        )
        val state = EditableItemHelper.paragraphBlocksToRichState(original)
        assertEquals("Intro:\n• Bold item\n    1. Nested", state.text)

        val rebuilt = EditableItemHelper.richStateToParagraphBlocks(state)
        assertEquals(original, rebuilt)
    }

    @Test
    fun indentOutdentSubpointsUpdateMarkersAndNumbering() {
        val bullet = com.example.notefix.ui.components.RichTextState.fromPlainText("• Item")
        assertTrue(bullet.canIndentList())
        assertFalse(bullet.canOutdentList())

        val level1 = bullet.indentListLines(increase = true)
        assertEquals("    ◦ Item", level1.text)
        assertTrue(level1.canIndentList())
        assertTrue(level1.canOutdentList())

        val level2 = level1.indentListLines(increase = true)
        assertEquals("        ▪ Item", level2.text)
        assertFalse(level2.canIndentList())
        assertTrue(level2.canOutdentList())

        // Outdent returns cleanly to level 1 and level 0
        assertEquals("    ◦ Item", level2.indentListLines(increase = false).text)
        assertEquals("• Item", level1.indentListLines(increase = false).text)

        // Legacy 2-space Markdown indents are still recognized as level 1
        val legacy = com.example.notefix.ui.components.RichTextState.fromPlainText("  ◦ Legacy")
        assertTrue(legacy.canIndentList())
        assertTrue(legacy.canOutdentList())
        assertEquals("        ▪ Legacy", legacy.indentListLines(increase = true).text)
        assertEquals("• Legacy", legacy.indentListLines(increase = false).text)

        // Numbered subpoint restarts at 1., and outdenting continues parent numbering
        val twoMain = com.example.notefix.ui.components.RichTextState.fromPlainText("1. Main\n2. Sub")
        val sub = twoMain.indentListLines(increase = true)
        assertEquals("1. Main\n    1. Sub", sub.text)
        val backOut = sub.indentListLines(increase = false)
        assertEquals("1. Main\n2. Sub", backOut.text)
    }
}
