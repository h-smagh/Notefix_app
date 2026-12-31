package com.example.notefix

import com.example.notefix.ui.components.LoadingMorphMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadingMorphMathTest {

    @Test
    fun defaultGlyphPairsContainExpectedLatexToUnicodeMappings() {
        val pairs = LoadingMorphMath.DefaultGlyphPairs
        assertEquals(3, pairs.size)
        assertEquals("\\alpha", pairs[0].rawLatex)
        assertEquals("α", pairs[0].cleanUnicode)
        assertEquals("\\sum", pairs[1].rawLatex)
        assertEquals("∑", pairs[1].cleanUnicode)
        assertEquals("\\int", pairs[2].rawLatex)
        assertEquals("∫", pairs[2].cleanUnicode)
    }

    @Test
    fun slotMorphProgressIsStaggeredAndClamped() {
        assertEquals(0f, LoadingMorphMath.slotMorphProgress(0L, 0), 0.0001f)
        assertEquals(0f, LoadingMorphMath.slotMorphProgress(240L, 0), 0.0001f)

        val midSlot0 = LoadingMorphMath.slotMorphProgress(450L, 0)
        val midSlot1 = LoadingMorphMath.slotMorphProgress(450L, 1)
        val midSlot2 = LoadingMorphMath.slotMorphProgress(450L, 2)
        assertTrue("Slot 0 should lead Slot 1", midSlot0 > midSlot1)
        assertTrue("Slot 1 should lead Slot 2", midSlot1 > midSlot2)

        assertEquals(1f, LoadingMorphMath.slotMorphProgress(1200L, 2), 0.0001f)
        assertEquals(1f, LoadingMorphMath.slotMorphProgress(5000L, 0), 0.0001f)
    }

    @Test
    fun resolvedGlyphCountIncrementsAsSlotsFinish() {
        assertEquals(0, LoadingMorphMath.resolvedGlyphCount(0L))
        assertEquals(0, LoadingMorphMath.resolvedGlyphCount(300L))
        val mid = LoadingMorphMath.resolvedGlyphCount(600L)
        assertTrue("Expected partial resolution mid-animation, got $mid", mid in 1..2)
        assertEquals(3, LoadingMorphMath.resolvedGlyphCount(LoadingMorphMath.MIN_DISPLAY_DURATION_MS))
    }

    @Test
    fun barProgressHoldsBelowFullUntilReady() {
        val held = LoadingMorphMath.barProgress(2000L, isReady = false)
        assertTrue("Bar should hold below 1.0 when not ready, got $held", held in 0.9f..0.93f)

        val done = LoadingMorphMath.barProgress(LoadingMorphMath.MIN_DISPLAY_DURATION_MS, isReady = true)
        assertEquals(1f, done, 0.0001f)

        val pulse = LoadingMorphMath.barHoldPulseAlpha(2000L, isReady = false)
        assertTrue("Pulse alpha should stay visible, got $pulse", pulse in 0.7f..1f)
        assertEquals(1f, LoadingMorphMath.barHoldPulseAlpha(2000L, isReady = true), 0.0001f)
    }

    @Test
    fun shouldDismissRequiresBothReadinessAndMinimumDuration() {
        assertFalse(LoadingMorphMath.shouldDismiss(0L, isReady = true, reducedMotion = false))
        assertFalse(LoadingMorphMath.shouldDismiss(LoadingMorphMath.MIN_DISPLAY_DURATION_MS - 1, isReady = true, reducedMotion = false))
        assertFalse(LoadingMorphMath.shouldDismiss(LoadingMorphMath.MIN_DISPLAY_DURATION_MS + 500, isReady = false, reducedMotion = false))
        assertTrue(LoadingMorphMath.shouldDismiss(LoadingMorphMath.MIN_DISPLAY_DURATION_MS, isReady = true, reducedMotion = false))

        assertFalse(LoadingMorphMath.shouldDismiss(LoadingMorphMath.REDUCED_MOTION_DURATION_MS - 1, isReady = true, reducedMotion = true))
        assertFalse(LoadingMorphMath.shouldDismiss(LoadingMorphMath.REDUCED_MOTION_DURATION_MS + 500, isReady = false, reducedMotion = true))
        assertTrue(LoadingMorphMath.shouldDismiss(LoadingMorphMath.REDUCED_MOTION_DURATION_MS, isReady = true, reducedMotion = true))
    }

    @Test
    fun captionAndWordmarkReachCompletionWithinMinimumDuration() {
        assertEquals(0f, LoadingMorphMath.captionMorphProgress(0L), 0.0001f)
        assertEquals(1f, LoadingMorphMath.captionMorphProgress(LoadingMorphMath.MIN_DISPLAY_DURATION_MS), 0.0001f)
        assertEquals(0f, LoadingMorphMath.wordmarkProgress(0L), 0.0001f)
        assertEquals(1f, LoadingMorphMath.wordmarkProgress(LoadingMorphMath.MIN_DISPLAY_DURATION_MS), 0.0001f)
        assertEquals(1f, LoadingMorphMath.taglineProgress(LoadingMorphMath.MIN_DISPLAY_DURATION_MS), 0.0001f)
    }
}
