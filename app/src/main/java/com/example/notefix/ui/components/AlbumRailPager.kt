package com.example.notefix.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Native Compose fanned page deck for Export Studio previews.
 * The active page stands upright with the unclipped [BitmapMagnifierTarget] active,
 * while neighboring pages fan outward along a shallow arc and can be tapped to focus.
 */
@Composable
fun AlbumRailPager(
    pagerState: PagerState,
    pages: List<Bitmap>,
    pageAspectRatio: Float,
    counterLabel: String,
    lensState: MagnifierLensState,
    isTouchLensActive: Boolean,
    onTouchLensActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sleeveHeight: Dp = 304.dp,
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val safeAspect = pageAspectRatio.coerceIn(0.45f, 2.2f)

    // Cache ImageBitmap conversions per Bitmap instance so fanning & magnification stay silky-smooth
    val imageBitmaps: List<ImageBitmap?> = remember(pages) {
        pages.map { bmp ->
            if (!bmp.isRecycled) bmp.asImageBitmap() else null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { clip = false },
        contentAlignment = Alignment.Center,
    ) {
        val rawSleeveWidth = sleeveHeight * safeAspect
        val maxSleeveWidth = (maxWidth - 96.dp).coerceAtLeast(150.dp)
        val sleeveWidth = if (rawSleeveWidth > maxSleeveWidth) maxSleeveWidth else rawSleeveWidth
        val resolvedHeight = (sleeveWidth / safeAspect).coerceAtMost(sleeveHeight)
        val horizontalPad = ((maxWidth - sleeveWidth) / 2f).coerceAtLeast(48.dp)

        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isTouchLensActive,
            beyondViewportPageCount = 2,
            contentPadding = PaddingValues(horizontal = horizontalPad),
            pageSpacing = (-16).dp,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { clip = false },
        ) { pageIdx ->
            val bmp = pages.getOrNull(pageIdx)
            val imgBmp = imageBitmaps.getOrNull(pageIdx)
            val isCurrentPage = pageIdx == pagerState.currentPage

            // Signed offset from active center: <0 left, 0 center, >0 right
            val rawOffset = (pageIdx - pagerState.currentPage) - pagerState.currentPageOffsetFraction
            val absOffset = abs(rawOffset).coerceAtMost(2.5f)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(sleeveWidth)
                    .height(resolvedHeight + 16.dp)
                    .zIndex(10f - absOffset)
                    .graphicsLayer {
                        val scale = (1f - absOffset * 0.12f).coerceIn(0.76f, 1f)
                        scaleX = scale
                        scaleY = scale
                        rotationZ = (rawOffset * 7.8f).coerceIn(-16f, 16f)
                        translationY = absOffset * absOffset * 9.dp.toPx()
                        translationX = -rawOffset * 12.dp.toPx()
                        alpha = (1f - absOffset * 0.18f).coerceIn(0.55f, 1f)
                        clip = false
                    }
                    .testTag("album_rail_page_$pageIdx")
                    .then(
                        if (!isCurrentPage) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                scope.launch {
                                    pagerState.animateScrollToPage(pageIdx)
                                }
                            }
                        } else {
                            Modifier
                        }
                    ),
            ) {
                if (bmp != null && !bmp.isRecycled && imgBmp != null) {
                    val pageShape = RoundedCornerShape(10.dp)
                    val sleeveShadow = if (isCurrentPage) 14.dp else 6.dp
                    val sleeveContent: @Composable () -> Unit = {
                        Surface(
                            shape = pageShape,
                            color = cs.surface,
                            border = BorderStroke(
                                width = if (isCurrentPage) 1.dp else 0.75.dp,
                                color = if (isCurrentPage) cs.outline else cs.outline.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(sleeveShadow, pageShape, clip = false)
                                .clip(pageShape),
                        ) {
                            Image(
                                bitmap = imgBmp,
                                contentDescription = "$counterLabel ${pageIdx + 1} preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(sleeveWidth)
                            .height(resolvedHeight)
                            .aspectRatio(safeAspect),
                    ) {
                        if (isCurrentPage) {
                            BitmapMagnifierTarget(
                                bitmap = imgBmp,
                                lensState = lensState,
                                backdropColor = cs.surfaceVariant,
                                ariaLabel = "$counterLabel ${pageIdx + 1} zoom lens",
                                touchRequiresLongPress = true,
                                onTouchLensActiveChange = onTouchLensActiveChange,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                sleeveContent()
                            }
                        } else {
                            sleeveContent()
                        }
                    }
                }
            }
        }
    }
}
