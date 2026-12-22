package com.example.notefix.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

internal data class ActiveThemeReveal(
    val snapshot: ImageBitmap,
    val origin: Offset?,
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
                fromCenter = fromCenter,
                durationMillis = durationMillis,
            )

            // Flip the theme immediately underneath the captured old-theme snapshot.
            onApplyTheme()

            try {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMillis,
                        easing = CssEaseInOut,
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
                val radius = maxRadius * t.coerceIn(0f, 1f)

                revealPath.reset()
                if (radius > 0f) {
                    revealPath.addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                }

                // Draw the old-theme snapshot outside the expanding circle so the live new theme
                // radiates cleanly outward from the toggle origin.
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
