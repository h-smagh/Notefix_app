package com.example.notefix

import androidx.compose.ui.unit.dp
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.ImageAlign
import com.example.notefix.engine.LatexFixer
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.EditableItemHelper
import com.example.notefix.ui.EditableItemKind
import com.example.notefix.ui.components.ImageBlockMath
import com.example.notefix.ui.components.ResizeHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageBlockMathTest {

    @Test
    fun fitImageSize_portraitHasZeroDeadZoneAcrossFullWidthRange() {
        val maxW = 348.dp
        val maxH = 260.dp
        val portraitAspect = 9f / 16f // 0.5625

        val (w100, h100) = ImageBlockMath.fitImageSize(maxW, maxH, 1.00f, portraitAspect, portraitAspect)
        val (w90, h90) = ImageBlockMath.fitImageSize(maxW, maxH, 0.90f, portraitAspect, portraitAspect)
        val (w75, h75) = ImageBlockMath.fitImageSize(maxW, maxH, 0.75f, portraitAspect, portraitAspect)
        val (w50, h50) = ImageBlockMath.fitImageSize(maxW, maxH, 0.50f, portraitAspect, portraitAspect)
        val (w30, h30) = ImageBlockMath.fitImageSize(maxW, maxH, 0.30f, portraitAspect, portraitAspect)

        // Never exceeds compact height budget
        assertEquals(260f, h100.value, 0.5f)
        // Strictly shrinks on every single step from 100% down to 30%
        assertTrue("Expected w90 < w100, got $w90 vs $w100", w90.value < w100.value - 5f)
        assertTrue("Expected w75 < w90, got $w75 vs $w90", w75.value < w90.value - 10f)
        assertTrue("Expected w50 < w75, got $w50 vs $w75", w50.value < w75.value - 20f)
        assertTrue("Expected w30 < w50, got $w30 vs $w50", w30.value < w50.value - 15f)
        assertTrue("Expected h75 < h100, got $h75 vs $h100", h75.value < h100.value - 30f)
        assertTrue("Expected h50 == h100/2, got $h50 vs ${h100 / 2}", kotlin.math.abs(h50.value - h100.value * 0.5f) < 1f)
        assertEquals(portraitAspect, w30.value / h30.value, 0.02f)
    }

    @Test
    fun fitImageSize_verticalStretchActuallyGrowsHeightWhenRoomRemains() {
        val maxW = 348.dp
        val maxH = 260.dp
        val squareAspect = 1f

        val (wBase, hBase) = ImageBlockMath.fitImageSize(
            maxWidth = maxW,
            maxHeight = maxH,
            widthFraction = 0.70f,
            displayAspect = ImageBlockMath.effectiveAspectRatio(squareAspect, 1.0f),
            naturalAspect = squareAspect,
        )
        val (wTall, hTall) = ImageBlockMath.fitImageSize(
            maxWidth = maxW,
            maxHeight = maxH,
            widthFraction = 0.70f,
            displayAspect = ImageBlockMath.effectiveAspectRatio(squareAspect, 1.4f),
            naturalAspect = squareAspect,
        )

        assertEquals(wBase.value, wTall.value, 0.5f)
        assertTrue("Expected height to grow when stretching vertically: $hBase -> $hTall", hTall.value > hBase.value + 50f)
        assertTrue("Expected stretched height to stay within maxH", hTall.value <= maxH.value + 0.5f)
    }

    @Test
    fun fitImageSize_tabletLandscapeKeepsImagesBalancedAndResponsive() {
        val maxW = 740.dp
        val maxH = 340.dp
        val aspect43 = 4f / 3f

        val (w100, h100) = ImageBlockMath.fitImageSize(maxW, maxH, 1.0f, aspect43, aspect43)
        val (w75, h75) = ImageBlockMath.fitImageSize(maxW, maxH, 0.75f, aspect43, aspect43)
        assertEquals(340f, h100.value, 0.5f)
        assertTrue("Expected 75% to shrink height cleanly on tablet", kotlin.math.abs(h75.value - 255f) < 1f)
        assertTrue("Expected 75% to shrink width cleanly on tablet", kotlin.math.abs(w75.value - w100.value * 0.75f) < 1f)
    }

    @Test
    fun cornerResizeWidthPct_tracksDiagonalAndHasNoSignFlipJump() {
        // 1:1 square centered: start 200x200 in 200px base, sym=2 => ray (a=100, b=200)
        val bigger = ImageBlockMath.cornerResizeWidthPct(
            startWidthPct = 70,
            startWidthPx = 140f,
            startHeightPx = 140f,
            baseWidthPx = 200f,
            totalDx = 20f,
            totalDy = 40f,
            dirX = 1f,
            dirY = 1f,
            symmetric = true,
        )
        assertTrue("Dragging outward should increase widthPct: got $bigger", bigger > 85)

        // Crossing the anti-diagonal axis should vary smoothly (no violent sign flip)
        val p1 = ImageBlockMath.cornerResizeWidthPct(
            startWidthPct = 70,
            startWidthPx = 200f,
            startHeightPx = 200f,
            baseWidthPx = 200f,
            totalDx = -41f,
            totalDy = 40f,
            dirX = 1f,
            dirY = 1f,
            symmetric = false,
        )
        val p2 = ImageBlockMath.cornerResizeWidthPct(
            startWidthPct = 70,
            startWidthPx = 200f,
            startHeightPx = 200f,
            baseWidthPx = 200f,
            totalDx = -40f,
            totalDy = 41f,
            dirX = 1f,
            dirY = 1f,
            symmetric = false,
        )
        assertTrue("Expected smooth transition across diagonal, got $p1 vs $p2", kotlin.math.abs(p1 - p2) <= 2)
    }

    @Test
    fun stretchWidthForEdgeDrag_handlesNarrowPortraitBaseWidth() {
        val (pct, stretch) = ImageBlockMath.stretchWidthForEdgeDrag(
            startWidthPct = 100,
            startHeightPx = 260f,
            signedDeltaPx = -29f, // ~20% narrower on a 146px fitted portrait track
            trackWidthPx = 146f,
            naturalAspect = 9f / 16f,
            symmetric = false,
        )
        assertEquals(80, pct)
        assertTrue("Narrowing width at fixed height should increase stretchY: got $stretch", stretch > 1.2f)
    }

    @Test
    fun hitTestResizeHandle_prioritizesCornersAndRespectsPinnedEdges() {
        val left = 50f
        val top = 40f
        val right = 250f
        val bottom = 200f

        assertEquals(
            ResizeHandle.NW,
            ImageBlockMath.hitTestResizeHandle(54f, 44f, left, top, right, bottom, 28f, 24f, allowLeft = false, allowRight = true),
        )
        assertEquals(
            ResizeHandle.SE,
            ImageBlockMath.hitTestResizeHandle(245f, 198f, left, top, right, bottom, 28f, 24f, allowLeft = true, allowRight = true),
        )
        assertEquals(
            ResizeHandle.TOP,
            ImageBlockMath.hitTestResizeHandle(150f, 42f, left, top, right, bottom, 28f, 24f, allowLeft = true, allowRight = true),
        )
        assertNull(
            "Pinned left edge should not hit-test when allowLeft=false",
            ImageBlockMath.hitTestResizeHandle(52f, 120f, left, top, right, bottom, 28f, 24f, allowLeft = false, allowRight = true),
        )
        assertEquals(
            ResizeHandle.RIGHT,
            ImageBlockMath.hitTestResizeHandle(248f, 120f, left, top, right, bottom, 28f, 24f, allowLeft = false, allowRight = true),
        )
        assertNull(
            "Center of image must return null so parent list can scroll",
            ImageBlockMath.hitTestResizeHandle(150f, 120f, left, top, right, bottom, 28f, 24f, allowLeft = true, allowRight = true),
        )
    }

    @Test
    fun newImageBlockDefaultsToCompact75PercentAndRoundTrips() {
        val created = EditableItemHelper.createEmptyBlocks(EditableItemKind.IMAGE).single() as NoteBlock.Image
        assertEquals(ImageBlockMath.DEFAULT_NEW_WIDTH_PCT, created.widthPct)

        val populated = created.copy(uri = "notefix-media://sample.jpg", align = ImageAlign.LEFT)
        val md = EditableItemHelper.serializeImageMarkdown(populated)
        val parsed = LatexFixer.fixNotebookNote(md, FixOptions()).blocks.single() as NoteBlock.Image
        assertEquals(75, parsed.widthPct)
        assertEquals(ImageAlign.LEFT, parsed.align)
        assertEquals("notefix-media://sample.jpg", parsed.uri)
    }
}
