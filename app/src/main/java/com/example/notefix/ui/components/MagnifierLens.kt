package com.example.notefix.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Shared state connecting a high-resolution image preview target with an unclipped
 * stage-level [MagnifierLensOverlay]. Drawing the loupe at stage level prevents
 * page rounded corners, scroll containers, or pagers from clipping any edge or corner.
 */
@Stable
class MagnifierLensState(
    val zoomFactor: Float = 1.8f,
    val lensSize: Dp = 184.dp,
    val touchLift: Dp = 36.dp,
) {
    var stageCoordinates by mutableStateOf<LayoutCoordinates?>(null)
    var activeBitmap by mutableStateOf<ImageBitmap?>(null)
    var imageBoundsInStage by mutableStateOf(Rect.Zero)
    var samplePointInStage by mutableStateOf(Offset.Zero)
    var lensCenterInStage by mutableStateOf(Offset.Zero)
    var isHovering by mutableStateOf(false)
    var isTouching by mutableStateOf(false)
    var backdropColor by mutableStateOf(Color.White)

    val isActive: Boolean
        get() = (isHovering || isTouching) && activeBitmap != null && imageBoundsInStage.width > 0f && imageBoundsInStage.height > 0f

    fun updateFromLocal(
        targetCoords: LayoutCoordinates?,
        localPoint: Offset,
        bitmap: ImageBitmap,
        backdrop: Color,
        touchOffsetYPx: Float,
        hovering: Boolean,
        touching: Boolean,
    ) {
        val stage = stageCoordinates ?: return
        if (targetCoords == null || !targetCoords.isAttached || !stage.isAttached) return

        val topLeft = stage.localPositionOf(targetCoords, Offset.Zero)
        val bottomRight = stage.localPositionOf(
            targetCoords,
            Offset(targetCoords.size.width.toFloat(), targetCoords.size.height.toFloat()),
        )
        val rect = Rect(
            left = min(topLeft.x, bottomRight.x),
            top = min(topLeft.y, bottomRight.y),
            right = max(topLeft.x, bottomRight.x),
            bottom = max(topLeft.y, bottomRight.y),
        )
        val rawStagePoint = stage.localPositionOf(targetCoords, localPoint)
        val clampedSample = Offset(
            x = rawStagePoint.x.coerceIn(rect.left, rect.right),
            y = rawStagePoint.y.coerceIn(rect.top, rect.bottom),
        )

        activeBitmap = bitmap
        imageBoundsInStage = rect
        samplePointInStage = clampedSample
        lensCenterInStage = Offset(
            x = clampedSample.x,
            y = clampedSample.y - touchOffsetYPx,
        )
        backdropColor = backdrop
        isHovering = hovering
        isTouching = touching
    }

    fun dismissHover() {
        isHovering = false
    }

    fun dismissTouch() {
        isTouching = false
    }

    fun clearIfBitmap(bitmap: ImageBitmap) {
        if (activeBitmap === bitmap) {
            isHovering = false
            isTouching = false
            activeBitmap = null
        }
    }
}

@Composable
fun rememberMagnifierLensState(
    zoomFactor: Float = 1.8f,
    lensSize: Dp = 184.dp,
    touchLift: Dp = 36.dp,
): MagnifierLensState = remember(zoomFactor, lensSize, touchLift) {
    MagnifierLensState(
        zoomFactor = zoomFactor,
        lensSize = lensSize,
        touchLift = touchLift,
    )
}

/**
 * Registers pointer hover & touch press-drag inspection on an image surface,
 * delegating rendering to [MagnifierLensOverlay] above any clipping container.
 */
@Composable
fun BitmapMagnifierTarget(
    bitmap: ImageBitmap,
    lensState: MagnifierLensState,
    backdropColor: Color,
    ariaLabel: String,
    modifier: Modifier = Modifier,
    touchRequiresLongPress: Boolean = true,
    onTouchLensActiveChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val touchLiftPx = with(density) { lensState.touchLift.toPx() }
    var targetCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .semantics { contentDescription = ariaLabel }
            .onGloballyPositioned { targetCoords = it }
            .pointerInput(bitmap, backdropColor, touchRequiresLongPress) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val first = event.changes.firstOrNull() ?: continue
                        val isPointerHoverType =
                            first.type == PointerType.Mouse || first.type == PointerType.Stylus
                        if (isPointerHoverType) {
                            when (event.type) {
                                PointerEventType.Enter,
                                PointerEventType.Move,
                                -> {
                                    lensState.updateFromLocal(
                                        targetCoords = targetCoords,
                                        localPoint = first.position,
                                        bitmap = bitmap,
                                        backdrop = backdropColor,
                                        touchOffsetYPx = 0f,
                                        hovering = true,
                                        touching = lensState.isTouching,
                                    )
                                }
                                PointerEventType.Exit -> {
                                    lensState.dismissHover()
                                }
                                else -> Unit
                            }
                        } else if (!touchRequiresLongPress) {
                            when (event.type) {
                                PointerEventType.Press,
                                PointerEventType.Move,
                                -> {
                                    if (!lensState.isTouching) {
                                        onTouchLensActiveChange(true)
                                    }
                                    lensState.updateFromLocal(
                                        targetCoords = targetCoords,
                                        localPoint = first.position,
                                        bitmap = bitmap,
                                        backdrop = backdropColor,
                                        touchOffsetYPx = touchLiftPx,
                                        hovering = lensState.isHovering,
                                        touching = true,
                                    )
                                }
                                PointerEventType.Release,
                                PointerEventType.Exit,
                                -> {
                                    if (lensState.isTouching) {
                                        lensState.dismissTouch()
                                        onTouchLensActiveChange(false)
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }
            .then(
                if (touchRequiresLongPress) {
                    Modifier.pointerInput(bitmap, backdropColor) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                                onTouchLensActiveChange(true)
                                lensState.updateFromLocal(
                                    targetCoords = targetCoords,
                                    localPoint = startOffset,
                                    bitmap = bitmap,
                                    backdrop = backdropColor,
                                    touchOffsetYPx = touchLiftPx,
                                    hovering = lensState.isHovering,
                                    touching = true,
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                lensState.updateFromLocal(
                                    targetCoords = targetCoords,
                                    localPoint = change.position,
                                    bitmap = bitmap,
                                    backdrop = backdropColor,
                                    touchOffsetYPx = touchLiftPx,
                                    hovering = lensState.isHovering,
                                    touching = true,
                                )
                            },
                            onDragEnd = {
                                lensState.dismissTouch()
                                onTouchLensActiveChange(false)
                            },
                            onDragCancel = {
                                lensState.dismissTouch()
                                onTouchLensActiveChange(false)
                            },
                        )
                    }
                } else {
                    Modifier
                }
            ),
    ) {
        content()
    }
}

/**
 * Unclipped stage-level overlay that renders the high-resolution zoomed loupe
 * sampled directly from the target [ImageBitmap] so edges, corners, headers,
 * and footers are completely visible without container clipping.
 */
@Composable
fun MagnifierLensOverlay(
    state: MagnifierLensState,
    modifier: Modifier = Modifier,
    durationMillis: Int = 110,
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val lensSizePx = with(density) { state.lensSize.toPx() }
    val lensRadiusPx = lensSizePx / 2f
    val borderStrokePx = with(density) { 1.75.dp.toPx() }
    val innerRimPx = with(density) { 0.75.dp.toPx() }
    val reticleRadiusPx = with(density) { 2.2.dp.toPx() }

    val lensAlpha by animateFloatAsState(
        targetValue = if (state.isActive) 1f else 0f,
        animationSpec = tween(durationMillis = durationMillis),
        label = "bitmap_lens_alpha",
    )
    val lensScale by animateFloatAsState(
        targetValue = if (state.isActive) 1f else 0.72f,
        animationSpec = tween(durationMillis = durationMillis),
        label = "bitmap_lens_scale",
    )

    val bitmap = state.activeBitmap
    val imgRect = state.imageBoundsInStage

    if (lensAlpha <= 0.005f || bitmap == null || imgRect.width <= 0f || imgRect.height <= 0f) {
        return
    }

    val ringColor = cs.outline.copy(alpha = 0.9f)
    val innerHighlight = Color.White.copy(alpha = 0.55f)
    val shadowColor = Color.Black.copy(alpha = 0.24f)
    val reticleColor = cs.primary.copy(alpha = 0.55f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f),
    ) {
        val currentRadius = lensRadiusPx * lensScale
        if (currentRadius <= 1f) return@Canvas

        // Keep lens center slightly inside horizontal screen bounds only if needed,
        // while allowing it to overhang page corners, margins, headers, and footers freely.
        val cx = state.lensCenterInStage.x.coerceIn(
            minimumValue = (-currentRadius * 0.15f).coerceAtMost(size.width * 0.5f),
            maximumValue = (size.width + currentRadius * 0.15f).coerceAtLeast(size.width * 0.5f),
        )
        val cy = state.lensCenterInStage.y.coerceIn(
            minimumValue = (-currentRadius * 0.35f).coerceAtMost(size.height * 0.5f),
            maximumValue = (size.height + currentRadius * 0.25f).coerceAtLeast(size.height * 0.5f),
        )
        val center = Offset(cx, cy)

        // Subtle soft shadow behind loupe
        drawIntoCanvas { canvas ->
            val shadowPaint = androidx.compose.ui.graphics.Paint().apply {
                color = shadowColor.copy(alpha = shadowColor.alpha * lensAlpha)
                isAntiAlias = true
                asFrameworkPaint().setMaskFilter(
                    android.graphics.BlurMaskFilter(
                        with(density) { 12.dp.toPx() },
                        android.graphics.BlurMaskFilter.Blur.NORMAL,
                    )
                )
            }
            canvas.drawCircle(
                center = center + Offset(0f, with(density) { 5.dp.toPx() }),
                radius = currentRadius,
                paint = shadowPaint,
            )
        }

        // Circular clip path for magnified bitmap sampling
        val circlePath = Path().apply {
            addOval(
                Rect(
                    left = cx - currentRadius,
                    top = cy - currentRadius,
                    right = cx + currentRadius,
                    bottom = cy + currentRadius,
                )
            )
        }

        clipPath(circlePath) {
            drawRect(
                color = state.backdropColor.copy(alpha = lensAlpha),
                topLeft = Offset(cx - currentRadius, cy - currentRadius),
                size = Size(currentRadius * 2f, currentRadius * 2f),
            )

            // Exact mapping from stage image rect to full-resolution bitmap pixels
            val u = ((state.samplePointInStage.x - imgRect.left) / imgRect.width).coerceIn(0f, 1f)
            val v = ((state.samplePointInStage.y - imgRect.top) / imgRect.height).coerceIn(0f, 1f)
            val srcCenterX = u * bitmap.width.toFloat()
            val srcCenterY = v * bitmap.height.toFloat()

            val displayScaleX = imgRect.width / bitmap.width.toFloat()
            val displayScaleY = imgRect.height / bitmap.height.toFloat()
            val srcHalfSpanX = currentRadius / (displayScaleX * state.zoomFactor)
            val srcHalfSpanY = currentRadius / (displayScaleY * state.zoomFactor)

            val rawSrcLeft = srcCenterX - srcHalfSpanX
            val rawSrcTop = srcCenterY - srcHalfSpanY
            val rawSrcRight = srcCenterX + srcHalfSpanX
            val rawSrcBottom = srcCenterY + srcHalfSpanY

            val clippedLeft = max(0f, rawSrcLeft)
            val clippedTop = max(0f, rawSrcTop)
            val clippedRight = min(bitmap.width.toFloat(), rawSrcRight)
            val clippedBottom = min(bitmap.height.toFloat(), rawSrcBottom)

            if (clippedRight > clippedLeft && clippedBottom > clippedTop) {
                val srcLeftInt = floor(clippedLeft).toInt().coerceIn(0, bitmap.width - 1)
                val srcTopInt = floor(clippedTop).toInt().coerceIn(0, bitmap.height - 1)
                val srcRightInt = ceil(clippedRight).toInt().coerceIn(srcLeftInt + 1, bitmap.width)
                val srcBottomInt = ceil(clippedBottom).toInt().coerceIn(srcTopInt + 1, bitmap.height)

                val dstLeft = cx + (srcLeftInt - srcCenterX) * displayScaleX * state.zoomFactor
                val dstTop = cy + (srcTopInt - srcCenterY) * displayScaleY * state.zoomFactor
                val dstRight = cx + (srcRightInt - srcCenterX) * displayScaleX * state.zoomFactor
                val dstBottom = cy + (srcBottomInt - srcCenterY) * displayScaleY * state.zoomFactor

                drawImage(
                    image = bitmap,
                    srcOffset = IntOffset(srcLeftInt, srcTopInt),
                    srcSize = IntSize(srcRightInt - srcLeftInt, srcBottomInt - srcTopInt),
                    dstOffset = IntOffset(dstLeft.roundToInt(), dstTop.roundToInt()),
                    dstSize = IntSize(
                        width = max(1, (dstRight - dstLeft).roundToInt()),
                        height = max(1, (dstBottom - dstTop).roundToInt()),
                    ),
                    alpha = lensAlpha,
                    filterQuality = FilterQuality.High,
                )

                // Hairline sheet border rendered inside the lens when peeking past page edge
                val sheetDstLeft = cx + (0f - srcCenterX) * displayScaleX * state.zoomFactor
                val sheetDstTop = cy + (0f - srcCenterY) * displayScaleY * state.zoomFactor
                val sheetDstRight = cx + (bitmap.width.toFloat() - srcCenterX) * displayScaleX * state.zoomFactor
                val sheetDstBottom = cy + (bitmap.height.toFloat() - srcCenterY) * displayScaleY * state.zoomFactor
                drawRect(
                    color = cs.outline.copy(alpha = 0.65f * lensAlpha),
                    topLeft = Offset(sheetDstLeft, sheetDstTop),
                    size = Size(sheetDstRight - sheetDstLeft, sheetDstBottom - sheetDstTop),
                    style = Stroke(width = innerRimPx),
                )
            }
        }

        // Subtle center reticle dot while touch-lifted so user sees exact inspected point
        if (state.isTouching) {
            drawCircle(
                color = reticleColor.copy(alpha = reticleColor.alpha * lensAlpha),
                radius = reticleRadiusPx,
                center = center,
            )
        }

        // Crisp double bezel rim
        drawCircle(
            color = innerHighlight.copy(alpha = innerHighlight.alpha * lensAlpha),
            radius = currentRadius - innerRimPx * 1.4f,
            center = center,
            style = Stroke(width = innerRimPx),
        )
        drawCircle(
            color = ringColor.copy(alpha = ringColor.alpha * lensAlpha),
            radius = currentRadius,
            center = center,
            style = Stroke(width = borderStrokePx),
        )
    }
}
