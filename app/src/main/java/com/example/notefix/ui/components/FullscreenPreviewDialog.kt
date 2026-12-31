package com.example.notefix.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-screen maximum view modal for Export Studio PDF pages, PNG cards, or Long PNGs.
 * Supports smooth pinch-to-zoom, panning when zoomed, double-tap zoom toggle,
 * quick 1x/2x/3x magnification controls with live custom zoom readout, and page navigation.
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
    var activeContainerSize by remember { mutableStateOf(IntSize.Zero) }

    val applyZoomPreset: (Float) -> Unit = { target ->
        val next = target.coerceIn(1f, 4f)
        currentZoomScale = next
        if (next <= 1.01f) {
            currentPan = Offset.Zero
        } else {
            val maxX = (activeContainerSize.width * (next - 1f)) / 2f
            val maxY = (activeContainerSize.height * (next - 1f)) / 2f
            currentPan = Offset(
                x = currentPan.x.coerceIn(-maxX, maxX),
                y = currentPan.y.coerceIn(-maxY, maxY),
            )
        }
    }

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
                        .padding(top = 64.dp, bottom = 84.dp, start = 8.dp, end = 8.dp),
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
                                .onSizeChanged {
                                    containerSize = it
                                    if (isActivePage) {
                                        activeContainerSize = it
                                    }
                                }
                                .pointerInput(isActivePage) {
                                    if (!isActivePage) return@pointerInput
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (currentZoomScale > 1.05f) {
                                                applyZoomPreset(1f)
                                            } else {
                                                applyZoomPreset(2f)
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
                            .padding(top = 64.dp, bottom = 84.dp, start = 8.dp, end = 8.dp)
                            .onSizeChanged {
                                containerSize = it
                                activeContainerSize = it
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (currentZoomScale > 1.05f) {
                                            applyZoomPreset(1f)
                                        } else {
                                            applyZoomPreset(2f)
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

            // Floating bottom magnification bar with optional prev/next page arrows
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, start = 12.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isPagedMode && safePageCount > 1) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xE021211E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.size(56.dp),
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("fullscreen_prev_page"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_page),
                                tint = if (pagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.32f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                FullscreenZoomControlPill(
                    currentScale = currentZoomScale,
                    onSelectPreset = applyZoomPreset,
                )

                if (isPagedMode && safePageCount > 1) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xE021211E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.size(56.dp),
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(safePageCount - 1))
                                }
                            },
                            enabled = pagerState.currentPage < safePageCount - 1,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("fullscreen_next_page"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_page),
                                tint = if (pagerState.currentPage < safePageCount - 1) Color.White else Color.White.copy(alpha = 0.32f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val ZOOM_PRESETS = listOf(1f, 2f, 3f)
private val ZOOM_SEGMENT_WIDTH = 54.dp
private val ZOOM_SEGMENT_HEIGHT = 48.dp
private val ZOOM_ACTIVE_PILL_COLOR = Color(0xFFEEECE7)
private val ZOOM_ACTIVE_TEXT_COLOR = Color(0xFF1A1918)

@Composable
private fun FullscreenZoomControlPill(
    currentScale: Float,
    onSelectPreset: (Float) -> Unit,
) {
    val activePresetIndex = ZOOM_PRESETS.indexOfFirst { abs(currentScale - it) < 0.04f }
    val isCustomZoom = activePresetIndex < 0
    val customLabel = remember(currentScale) {
        String.format(Locale.US, "%.1f×", currentScale)
    }

    val indicatorAlpha by animateFloatAsState(
        targetValue = if (activePresetIndex >= 0) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "zoom_active_pill_alpha",
    )
    val indicatorOffsetDp by animateFloatAsState(
        targetValue = if (activePresetIndex >= 0) {
            activePresetIndex * ZOOM_SEGMENT_WIDTH.value
        } else {
            0f
        },
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 560f),
        label = "zoom_active_pill_offset",
    )

    val resetZoomCd = stringResource(R.string.cd_reset_zoom)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xE021211E),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        modifier = Modifier
            .height(56.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                // Sliding warm-white active capsule when snapped to 1x, 2x, or 3x
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (indicatorOffsetDp.dp.toPx()).roundToInt(),
                                y = 0,
                            )
                        }
                        .width(ZOOM_SEGMENT_WIDTH)
                        .height(ZOOM_SEGMENT_HEIGHT)
                        .graphicsLayer { alpha = indicatorAlpha }
                        .clip(RoundedCornerShape(999.dp))
                        .background(ZOOM_ACTIVE_PILL_COLOR),
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ZOOM_PRESETS.forEachIndexed { idx, preset ->
                        val isSelected = idx == activePresetIndex
                        val label = "${preset.toInt()}×"
                        val zoomCd = stringResource(R.string.cd_zoom_level, label)
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) ZOOM_ACTIVE_TEXT_COLOR else Color.White.copy(alpha = 0.74f),
                            animationSpec = tween(durationMillis = 140),
                            label = "zoom_preset_color_$idx",
                        )

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(ZOOM_SEGMENT_WIDTH)
                                .height(ZOOM_SEGMENT_HEIGHT)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    role = Role.Tab,
                                    onClick = { onSelectPreset(preset) },
                                )
                                .semantics {
                                    contentDescription = zoomCd
                                    selected = isSelected
                                }
                                .testTag("fullscreen_zoom_${preset.toInt()}x"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = textColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Live readout chip when pinch-zoomed between or above presets (e.g. 1.3x)
            AnimatedVisibility(
                visible = isCustomZoom,
                enter = fadeIn(tween(140)) + expandHorizontally(expandFrom = Alignment.Start),
                exit = fadeOut(tween(110)) + shrinkHorizontally(shrinkTowards = Alignment.Start),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(ZOOM_SEGMENT_HEIGHT)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(
                            role = Role.Button,
                            onClick = { onSelectPreset(1f) },
                        )
                        .semantics { contentDescription = resetZoomCd }
                        .padding(start = 6.dp, end = 12.dp)
                        .testTag("fullscreen_zoom_custom_readout"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = customLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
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
