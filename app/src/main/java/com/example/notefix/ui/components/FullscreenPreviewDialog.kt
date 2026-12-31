package com.example.notefix.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

/**
 * Full-screen maximum view modal for Export Studio PDF pages, PNG cards, or Long PNGs.
 * Supports smooth pinch-to-zoom, panning when zoomed, double-tap zoom toggle,
 * and synced page navigation.
 */
@Composable
fun FullscreenPreviewDialog(
    isPagedMode: Boolean,
    pages: List<Bitmap>,
    longPng: Bitmap?,
    pageAspectRatio: Float,
    counterLabel: String,
    initialPage: Int,
    onPageChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val safePageCount = pages.size.coerceAtLeast(1)
    val safeInitial = initialPage.coerceIn(0, safePageCount - 1)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { safePageCount })

    var currentZoomScale by remember { mutableFloatStateOf(1f) }
    var currentPan by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(pagerState.currentPage) {
        currentZoomScale = 1f
        currentPan = Offset.Zero
        if (isPagedMode) {
            onPageChanged(pagerState.currentPage)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E0F12)),
        ) {
            // Maximum-area preview content
            if (isPagedMode) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = currentZoomScale <= 1.01f,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(top = 64.dp, bottom = if (safePageCount > 1) 72.dp else 20.dp, start = 8.dp, end = 8.dp),
                ) { pageIdx ->
                    val bmp = pages.getOrNull(pageIdx)
                    val imgBmp = remember(bmp) {
                        if (bmp != null && !bmp.isRecycled) bmp.asImageBitmap() else null
                    }
                    if (imgBmp != null) {
                        val isActivePage = pageIdx == pagerState.currentPage
                        var containerSize by remember { mutableStateOf(IntSize.Zero) }

                        val targetScale = if (isActivePage) currentZoomScale else 1f
                        val targetOffset = if (isActivePage) currentPan else Offset.Zero
                        val animScale by animateFloatAsState(
                            targetValue = targetScale,
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                            label = "fullscreen_page_scale",
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { containerSize = it }
                                .pointerInput(isActivePage) {
                                    if (!isActivePage) return@pointerInput
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (currentZoomScale > 1.05f) {
                                                currentZoomScale = 1f
                                                currentPan = Offset.Zero
                                            } else {
                                                currentZoomScale = 2.2f
                                            }
                                        },
                                    )
                                }
                                .pinchZoomAndPan(
                                    enabled = isActivePage,
                                    isZoomedProvider = { currentZoomScale > 1.01f },
                                    onTransform = { zoom, pan ->
                                        val nextScale = (currentZoomScale * zoom).coerceIn(1f, 4f)
                                        if (nextScale <= 1.01f) {
                                            currentZoomScale = 1f
                                            currentPan = Offset.Zero
                                        } else {
                                            val maxX = (containerSize.width * (nextScale - 1f)) / 2f
                                            val maxY = (containerSize.height * (nextScale - 1f)) / 2f
                                            currentZoomScale = nextScale
                                            currentPan = Offset(
                                                x = (currentPan.x + pan.x).coerceIn(-maxX, maxX),
                                                y = (currentPan.y + pan.y).coerceIn(-maxY, maxY),
                                            )
                                        }
                                    },
                                ),
                        ) {
                            Image(
                                bitmap = imgBmp,
                                contentDescription = "$counterLabel ${pageIdx + 1} full-screen preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = animScale
                                        scaleY = animScale
                                        translationX = targetOffset.x
                                        translationY = targetOffset.y
                                    }
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        }
                    }
                }
            } else {
                val imgBmp = remember(longPng) {
                    if (longPng != null && !longPng.isRecycled) longPng.asImageBitmap() else null
                }
                if (imgBmp != null) {
                    var containerSize by remember { mutableStateOf(IntSize.Zero) }
                    val scrollState = rememberScrollState()
                    val animScale by animateFloatAsState(
                        targetValue = currentZoomScale,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                        label = "fullscreen_png_scale",
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(top = 64.dp, bottom = 16.dp, start = 8.dp, end = 8.dp)
                            .onSizeChanged { containerSize = it }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (currentZoomScale > 1.05f) {
                                            currentZoomScale = 1f
                                            currentPan = Offset.Zero
                                        } else {
                                            currentZoomScale = 2f
                                        }
                                    },
                                )
                            }
                            .pinchZoomAndPan(
                                enabled = true,
                                isZoomedProvider = { currentZoomScale > 1.01f },
                                onTransform = { zoom, pan ->
                                    val nextScale = (currentZoomScale * zoom).coerceIn(1f, 4f)
                                    if (nextScale <= 1.01f) {
                                        currentZoomScale = 1f
                                        currentPan = Offset.Zero
                                    } else {
                                        val maxX = (containerSize.width * (nextScale - 1f)) / 2f
                                        val maxY = (containerSize.height * (nextScale - 1f)) / 2f
                                        currentZoomScale = nextScale
                                        currentPan = Offset(
                                            x = (currentPan.x + pan.x).coerceIn(-maxX, maxX),
                                            y = (currentPan.y + pan.y).coerceIn(-maxY, maxY),
                                        )
                                    }
                                },
                            )
                            .verticalScroll(scrollState, enabled = currentZoomScale <= 1.01f),
                    ) {
                        Image(
                            bitmap = imgBmp,
                            contentDescription = stringResource(R.string.cd_image_preview),
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = animScale
                                    scaleY = animScale
                                    translationX = currentPan.x
                                    translationY = currentPan.y
                                }
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    }
                }
            }

            // Minimal floating top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC1E2024),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                ) {
                    Text(
                        text = if (isPagedMode) {
                            "$counterLabel ${pagerState.currentPage + 1} of $safePageCount"
                        } else {
                            "Long PNG"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xCC1E2024),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fullscreen_collapse_button"),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_exit_fullscreen),
                            contentDescription = stringResource(R.string.cd_collapse_preview),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Bottom page switcher when viewing multi-page documents
            if (isPagedMode && safePageCount > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC1E2024),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                            modifier = Modifier.testTag("fullscreen_prev_page"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_page),
                                tint = if (pagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.35f),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCC1E2024),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / $safePageCount",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC1E2024),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(safePageCount - 1))
                                }
                            },
                            enabled = pagerState.currentPage < safePageCount - 1,
                            modifier = Modifier.testTag("fullscreen_next_page"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_page),
                                tint = if (pagerState.currentPage < safePageCount - 1) Color.White else Color.White.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Handles pinch-to-zoom and zoomed panning without stealing single-finger horizontal
 * swipes from [HorizontalPager] or vertical scrolls at 1x zoom.
 */
private fun Modifier.pinchZoomAndPan(
    enabled: Boolean,
    isZoomedProvider: () -> Boolean,
    onTransform: (zoomDelta: Float, panDelta: Offset) -> Unit,
): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2 || isZoomedProvider()) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (zoomChange != 1f || panChange != Offset.Zero) {
                    onTransform(zoomChange, panChange)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}
