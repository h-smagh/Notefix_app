package com.example.notefix.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Interactive circular magnifying lens matching a hover/drag radial-zoom loupe.
 * Supports immediate mouse/stylus hover and touch press-drag inspection.
 */
@Composable
fun MagnifierLensBox(
    modifier: Modifier = Modifier,
    zoomFactor: Float = 1.3f,
    lensSize: Dp = 170.dp,
    durationMillis: Int = 110,
    touchRequiresLongPress: Boolean = false,
    backdropColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    ariaLabel: String = "Zoom Area",
    onTouchLensActiveChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    require(zoomFactor >= 1f) { "zoomFactor must be >= 1f" }
    val density = LocalDensity.current
    val cs = MaterialTheme.colorScheme
    val lensSizePx = with(density) { lensSize.toPx() }
    val lensRadiusPx = lensSizePx / 2f

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var isHovering by remember { mutableStateOf(false) }
    var isTouching by remember { mutableStateOf(false) }
    var lensPos by remember { mutableStateOf(Offset.Zero) }

    val active = isHovering || isTouching

    val lensAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = durationMillis),
        label = "lens_alpha",
    )
    val lensScale by animateFloatAsState(
        targetValue = if (active) 1f else 0.72f,
        animationSpec = tween(durationMillis = durationMillis),
        label = "lens_scale",
    )

    val containerWidthDp = with(density) { containerSize.width.toDp() }
    val containerHeightDp = with(density) { containerSize.height.toDp() }

    Box(
        modifier = modifier
            .semantics { contentDescription = ariaLabel }
            .onSizeChanged { containerSize = it }
            // Mouse / stylus hover (never consumes events)
            .pointerInput(touchRequiresLongPress) {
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
                                    lensPos = first.position
                                    isHovering = true
                                }
                                PointerEventType.Exit -> {
                                    isHovering = false
                                }
                                else -> Unit
                            }
                        } else if (!touchRequiresLongPress) {
                            when (event.type) {
                                PointerEventType.Press,
                                PointerEventType.Move,
                                -> {
                                    lensPos = first.position
                                    if (!isTouching) {
                                        isTouching = true
                                        onTouchLensActiveChange(true)
                                    }
                                }
                                PointerEventType.Release,
                                PointerEventType.Exit,
                                -> {
                                    if (isTouching) {
                                        isTouching = false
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
                    Modifier.pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                                lensPos = startOffset
                                isTouching = true
                                onTouchLensActiveChange(true)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                lensPos = change.position
                            },
                            onDragEnd = {
                                isTouching = false
                                onTouchLensActiveChange(false)
                            },
                            onDragCancel = {
                                isTouching = false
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

        if (lensAlpha > 0.005f && containerSize.width > 0 && containerSize.height > 0) {
            val clampedX = lensPos.x.coerceIn(0f, containerSize.width.toFloat())
            val clampedY = lensPos.y.coerceIn(0f, containerSize.height.toFloat())

            Box(
                contentAlignment = Alignment.TopStart,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (clampedX - lensRadiusPx).roundToInt(),
                            y = (clampedY - lensRadiusPx).roundToInt(),
                        )
                    }
                    .size(lensSize)
                    .graphicsLayer {
                        alpha = lensAlpha
                        scaleX = lensScale
                        scaleY = lensScale
                        transformOrigin = TransformOrigin.Center
                        shadowElevation = 10.dp.toPx()
                        shape = CircleShape
                        clip = true
                    }
                    .background(backdropColor, CircleShape)
                    .border(1.5.dp, cs.outline.copy(alpha = 0.8f), CircleShape),
            ) {
                Box(
                    modifier = Modifier
                        .requiredSize(containerWidthDp, containerHeightDp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = zoomFactor
                            scaleY = zoomFactor
                            translationX = lensRadiusPx - clampedX * zoomFactor
                            translationY = lensRadiusPx - clampedY * zoomFactor
                        },
                ) {
                    content()
                }
            }
        }
    }
}
