package com.example.notefix.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class ThemeTransitionVariant(val label: String) {
    CIRCLE("Circle"),
    SQUARE("Square"),
    TRIANGLE("Triangle"),
    DIAMOND("Diamond"),
    HEXAGON("Hexagon"),
    RECTANGLE("Rectangle"),
    STAR("Star"),
}

internal data class ActiveThemeReveal(
    val snapshot: ImageBitmap,
    val origin: Offset?,
    val variant: ThemeTransitionVariant,
    val fromCenter: Boolean,
    val durationMillis: Int,
)

private val CssEaseInOut = CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f)

@Stable
class ThemeRevealController internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val captureSnapshot: suspend () -> ImageBitmap?,
) {
    internal var activeReveal by mutableStateOf<ActiveThemeReveal?>(null)
        private set

    internal val progress = Animatable(0f)

    private var isTransitioning = false

    fun toggleTheme(
        originInRoot: Offset?,
        variant: ThemeTransitionVariant,
        fromCenter: Boolean,
        durationMillis: Int = 420,
        onApplyTheme: () -> Unit,
    ) {
        if (isTransitioning) return

        if (isReducedMotionEnabled(context)) {
            onApplyTheme()
            return
        }

        isTransitioning = true
        scope.launch {
            val snapshot = try {
                captureSnapshot()
            } catch (_: Throwable) {
                null
            }

            if (snapshot == null || snapshot.width <= 0 || snapshot.height <= 0) {
                isTransitioning = false
                onApplyTheme()
                return@launch
            }

            progress.snapTo(0f)
            activeReveal = ActiveThemeReveal(
                snapshot = snapshot,
                origin = originInRoot,
                variant = variant,
                fromCenter = fromCenter,
                durationMillis = durationMillis,
            )

            // Flip the theme immediately underneath the captured old-theme snapshot.
            onApplyTheme()

            val easing = if (variant == ThemeTransitionVariant.STAR) {
                LinearEasing
            } else {
                CssEaseInOut
            }

            try {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMillis,
                        easing = easing,
                    ),
                )
            } finally {
                activeReveal = null
                progress.snapTo(0f)
                isTransitioning = false
            }
        }
    }

    private fun isReducedMotionEnabled(context: Context): Boolean {
        return try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale == 0f
        } catch (_: Throwable) {
            false
        }
    }
}

@Composable
fun ThemeRevealHost(
    modifier: Modifier = Modifier,
    content: @Composable (controller: ThemeRevealController) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    val controller = remember(context, scope, graphicsLayer) {
        ThemeRevealController(
            context = context,
            scope = scope,
            captureSnapshot = { graphicsLayer.toImageBitmap() },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(graphicsLayer)
                },
        ) {
            content(controller)
        }

        val reveal = controller.activeReveal
        if (reveal != null) {
            val t = controller.progress.value
            val revealPath = remember { Path() }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val cx = if (reveal.fromCenter || reveal.origin == null) {
                    w / 2f
                } else {
                    reveal.origin.x.coerceIn(0f, w)
                }
                val cy = if (reveal.fromCenter || reveal.origin == null) {
                    h / 2f
                } else {
                    reveal.origin.y.coerceIn(0f, h)
                }

                val maxRadius = hypot(max(cx, w - cx), max(cy, h - cy))
                populateRevealPath(
                    path = revealPath,
                    variant = reveal.variant,
                    cx = cx,
                    cy = cy,
                    maxRadius = maxRadius,
                    viewportWidth = w,
                    viewportHeight = h,
                    fraction = t,
                )

                // Draw the old-theme snapshot everywhere outside the expanding shape so the
                // live new theme is revealed smoothly outward from the toggle origin.
                clipPath(path = revealPath, clipOp = ClipOp.Difference) {
                    drawImage(
                        image = reveal.snapshot,
                        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                    )
                }
            }
        }
    }
}

private fun populateRevealPath(
    path: Path,
    variant: ThemeTransitionVariant,
    cx: Float,
    cy: Float,
    maxRadius: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    fraction: Float,
) {
    path.reset()
    val t = fraction.coerceIn(0f, 1f)
    if (t <= 0f && variant != ThemeTransitionVariant.STAR) return

    when (variant) {
        ThemeTransitionVariant.CIRCLE -> {
            val r = maxRadius * t
            if (r > 0f) {
                path.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
            }
        }

        ThemeTransitionVariant.SQUARE -> {
            val halfW = max(cx, viewportWidth - cx)
            val halfH = max(cy, viewportHeight - cy)
            val halfSide = max(halfW, halfH) * 1.05f * t
            path.moveTo(cx - halfSide, cy - halfSide)
            path.lineTo(cx + halfSide, cy - halfSide)
            path.lineTo(cx + halfSide, cy + halfSide)
            path.lineTo(cx - halfSide, cy + halfSide)
            path.close()
        }

        ThemeTransitionVariant.TRIANGLE -> {
            val scale = maxRadius * 2.2f * t
            val dx = (sqrt(3.0) / 2.0).toFloat() * scale
            path.moveTo(cx, cy - scale)
            path.lineTo(cx + dx, cy + 0.5f * scale)
            path.lineTo(cx - dx, cy + 0.5f * scale)
            path.close()
        }

        ThemeTransitionVariant.DIAMOND -> {
            val r = maxRadius * sqrt(2.0).toFloat() * t
            path.moveTo(cx, cy - r)
            path.lineTo(cx + r, cy)
            path.lineTo(cx, cy + r)
            path.lineTo(cx - r, cy)
            path.close()
        }

        ThemeTransitionVariant.HEXAGON -> {
            val r = maxRadius * sqrt(2.0).toFloat() * t
            for (i in 0 until 6) {
                val angle = -PI / 2.0 + (i * PI) / 3.0
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }

        ThemeTransitionVariant.RECTANGLE -> {
            val halfW = max(cx, viewportWidth - cx) * t
            val halfH = max(cy, viewportHeight - cy) * t
            path.moveTo(cx - halfW, cy - halfH)
            path.lineTo(cx + halfW, cy - halfH)
            path.lineTo(cx + halfW, cy + halfH)
            path.lineTo(cx - halfW, cy + halfH)
            path.close()
        }

        ThemeTransitionVariant.STAR -> {
            val maxR = maxRadius * sqrt(2.0).toFloat() * 1.03f
            val startR = max(2f, maxR * 0.025f)
            val radius = startR + (maxR - startR) * t
            val innerRatio = 0.42f
            for (i in 0 until 5) {
                val outerAngle = -PI / 2.0 + (i * 2.0 * PI) / 5.0
                val ox = cx + (radius * cos(outerAngle)).toFloat()
                val oy = cy + (radius * sin(outerAngle)).toFloat()
                if (i == 0) path.moveTo(ox, oy) else path.lineTo(ox, oy)

                val innerAngle = outerAngle + PI / 5.0
                val ix = cx + (radius * innerRatio * cos(innerAngle)).toFloat()
                val iy = cy + (radius * innerRatio * sin(innerAngle)).toFloat()
                path.lineTo(ix, iy)
            }
            path.close()
        }
    }
}
