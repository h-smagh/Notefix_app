package com.example.notefix

import com.example.notefix.data.PersonalNote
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
}
