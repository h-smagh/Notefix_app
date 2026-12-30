package com.example.notefix.ui.components

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared animation clock for [shineBorder] so multiple visible cards animate smoothly
 * from a single infinite transition without per-card animator overhead.
 */
@Composable
fun rememberShineBorderProgress(durationMillis: Int = 5200): State<Float> {
    val transition = rememberInfiniteTransition(label = "shine_border_clock")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shine_border_progress",
    )
}

/**
 * Draws an animated traveling light-beam border around a rounded rectangle perimeter.
 * Reading [progress] inside [drawWithContent] keeps updates strictly in the draw phase
 * for zero recomposition cost during animation frames.
 */
fun Modifier.shineBorder(
    progress: () -> Float,
    shineColor: Color,
    cornerRadius: Dp = 12.dp,
    borderWidth: Dp = 1.25.dp,
    phaseOffset: Float = 0f,
    maxAlpha: Float = 0.85f,
): Modifier = drawWithContent {
    drawContent()
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f || maxAlpha <= 0.01f) return@drawWithContent

    val strokePx = borderWidth.toPx()
    val halfStroke = strokePx / 2f
    val cornerPx = (cornerRadius.toPx() - halfStroke).coerceAtLeast(0f)
    val cx = w / 2f
    val cy = h / 2f
    val angleDeg = ((progress() + phaseOffset) % 1f) * 360f

    val transparent = Color.Transparent.toArgb()
    val soft = shineColor.copy(alpha = (maxAlpha * 0.24f).coerceIn(0f, 1f)).toArgb()
    val peak = shineColor.copy(alpha = maxAlpha.coerceIn(0f, 1f)).toArgb()
    val tail = shineColor.copy(alpha = (maxAlpha * 0.32f).coerceIn(0f, 1f)).toArgb()
    val secondary = shineColor.copy(alpha = (maxAlpha * 0.48f).coerceIn(0f, 1f)).toArgb()
    val secondarySoft = shineColor.copy(alpha = (maxAlpha * 0.16f).coerceIn(0f, 1f)).toArgb()

    val shader = SweepGradient(
        cx,
        cy,
        intArrayOf(
            transparent,
            soft,
            peak,
            tail,
            transparent,
            transparent,
            secondarySoft,
            secondary,
            transparent,
            transparent,
        ),
        floatArrayOf(0f, 0.08f, 0.16f, 0.24f, 0.34f, 0.56f, 0.65f, 0.72f, 0.82f, 1f),
    )
    val matrix = Matrix().apply { setRotate(angleDeg, cx, cy) }
    shader.setLocalMatrix(matrix)

    drawRoundRect(
        brush = ShaderBrush(shader),
        topLeft = Offset(halfStroke, halfStroke),
        size = Size(w - strokePx, h - strokePx),
        cornerRadius = CornerRadius(cornerPx, cornerPx),
        style = Stroke(width = strokePx),
    )
}
