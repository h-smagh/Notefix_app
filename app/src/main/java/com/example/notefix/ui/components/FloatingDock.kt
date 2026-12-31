package com.example.notefix.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

enum class DockOrientation {
    Horizontal,
    Vertical,
}

data class DockDestination(
    val id: String,
    val label: String,
    @param:DrawableRes val iconRes: Int,
    val selected: Boolean,
    val onClick: () -> Unit,
    val testTag: String = "nav_$id",
)

// Concentric pill proportions (expands only along the longer axis):
// Horizontal: fixed 64dp height (52dp inner + 6dp pad), width 236dp -> ~286dp.
// Vertical:   fixed 76dp width (64dp inner + 6dp pad), height 212dp -> ~252dp.
private val DEFAULT_DISTANCE = 140.dp
private val DOCK_PAD = 6.dp
private val DOCK_GAP = 4.dp
private val H_BASE_MAIN = 72.dp
private val H_MAX_MAIN = 98.dp
private val H_BASE_CROSS = 52.dp
private val V_BASE_MAIN = 64.dp
private val V_MAX_MAIN = 84.dp
private val V_BASE_CROSS = 64.dp
private val BASE_ICON_SIZE = 21.dp
private val MAX_ICON_SIZE = 27.dp

/**
 * Subtle AGSL glass shader adding gentle bevel refraction and optical lens magnification
 * to the Haze-blurred backdrop pixels on Android 13+ (API 33+).
 */
private const val MINIMAL_GLASS_LENS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float lensCenterAxis;
uniform float lensStrength;
uniform float isVertical;
half4 main(float2 coord) {
    if (size.x <= 1.0 || size.y <= 1.0) {
        return content.eval(coord);
    }
    float2 uv = coord / size;
    float2 centered = (uv - float2(0.5, 0.5)) * 2.0;
    float ax = abs(centered.x);
    float ay = abs(centered.y);
    float edgeX = ax * ax * ax;
    float edgeY = ay * ay * ay;
    float2 bevelShift = isVertical > 0.5
        ? float2(centered.x * (ax * ax * 0.075 + edgeY * 0.018), centered.y * edgeY * 0.036)
        : float2(centered.x * edgeX * 0.036, centered.y * (ay * ay * 0.075 + edgeX * 0.018));
    float2 lensPos = isVertical > 0.5
        ? float2(0.5, clamp(lensCenterAxis / size.y, 0.0, 1.0))
        : float2(clamp(lensCenterAxis / size.x, 0.0, 1.0), 0.5);
    float2 aspect = isVertical > 0.5
        ? float2(1.0, size.y / size.x)
        : float2(size.x / size.y, 1.0);
    float2 toLens = (uv - lensPos) * aspect;
    float dist = length(toLens);
    float lensFactor = smoothstep(0.68, 0.0, dist);
    float magAmount = mix(0.06, 0.20, clamp(lensStrength, 0.0, 1.0));
    float2 lensShift = (toLens / aspect) * (lensFactor * lensFactor * magAmount);
    float2 sampleCoord = clamp(
        coord - (bevelShift * size) - (lensShift * size),
        float2(0.0),
        size - float2(1.0)
    );
    half4 col = content.eval(sampleCoord);
    float rimAxis = isVertical > 0.5 ? abs(centered.x) : abs(centered.y);
    float rim = smoothstep(0.66, 1.0, rimAxis) * 0.048;
    float spec = lensFactor * 0.038 * (0.4 + 0.6 * clamp(lensStrength, 0.0, 1.0));
    half3 rgb = half3(clamp(float3(col.rgb) + float3(rim + spec), 0.0, 1.0));
    return half4(rgb, col.a);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object GlassLensShaderFactory {
    fun createOrNull(): RuntimeShader? = try {
        RuntimeShader(MINIMAL_GLASS_LENS_AGSL)
    } catch (_: Throwable) {
        null
    }

    fun buildRenderEffect(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        lensCenterAxis: Float,
        lensStrength: Float,
        isVertical: Boolean,
    ): RenderEffect? = try {
        shader.setFloatUniform("size", width.coerceAtLeast(1f), height.coerceAtLeast(1f))
        shader.setFloatUniform("lensCenterAxis", lensCenterAxis)
        shader.setFloatUniform("lensStrength", lensStrength.coerceIn(0f, 1f))
        shader.setFloatUniform("isVertical", if (isVertical) 1f else 0f)
        RenderEffect.createRuntimeShaderEffect(shader, "content")
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun FloatingDock(
    destinations: List<DockDestination>,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    orientation: DockOrientation = DockOrientation.Horizontal,
    distance: Dp = DEFAULT_DISTANCE,
) {
    if (destinations.isEmpty()) return

    val cs = MaterialTheme.colorScheme
    val isDark = cs.surface.luminance() < 0.5f
    val isVertical = orientation == DockOrientation.Vertical
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val baseMainDp = if (isVertical) V_BASE_MAIN else H_BASE_MAIN
    val maxMainDp = if (isVertical) V_MAX_MAIN else H_MAX_MAIN
    val crossDp = if (isVertical) V_BASE_CROSS else H_BASE_CROSS
    val baseMainPx = with(density) { baseMainDp.toPx() }
    val maxMainPx = with(density) { maxMainDp.toPx() }
    val gapPx = with(density) { DOCK_GAP.toPx() }
    val padPx = with(density) { DOCK_PAD.toPx() }
    val distancePx = with(density) { distance.toPx() }

    val selectedIndex = destinations.indexOfFirst { it.selected }.coerceAtLeast(0)

    var pointerAxis by remember { mutableFloatStateOf(Float.NaN) }
    var isPointerActive by remember { mutableStateOf(false) }
    var pulseTick by remember { mutableIntStateOf(0) }
    var lastHapticIndex by remember { mutableIntStateOf(-1) }
    var dockWidthPx by remember { mutableFloatStateOf(0f) }
    var dockHeightPx by remember { mutableFloatStateOf(0f) }

    // Clear touch pulse shortly after lift so quick taps still give a crisp glass wave
    LaunchedEffect(pulseTick) {
        if (pulseTick > 0) {
            delay(170L)
            if (!isPointerActive) {
                pointerAxis = Float.NaN
                lastHapticIndex = -1
            }
        }
    }

    // Overdamped Magic UI magnification spring for taut, wobble-free response
    val slotSpring = remember {
        spring<Float>(dampingRatio = 1.55f, stiffness = 1500f)
    }

    // Estimate resting centers so proximity stays symmetric along the active axis
    val restStepPx = baseMainPx + gapPx
    val activeMainPx = if (pointerAxis.isFinite()) pointerAxis else {
        padPx + selectedIndex * restStepPx + baseMainPx * 0.5f
    }

    val slotMainPxList = destinations.mapIndexed { index, _ ->
        val restCenter = padPx + index * restStepPx + baseMainPx * 0.5f
        val proximity = if (pointerAxis.isFinite() && distancePx > 0f) {
            (1f - abs(pointerAxis - restCenter) / distancePx).coerceIn(0f, 1f)
        } else {
            0f
        }
        val targetMain = baseMainPx + (maxMainPx - baseMainPx) * proximity
        val animatedMain by animateFloatAsState(
            targetValue = targetMain,
            animationSpec = slotSpring,
            label = "dock_slot_main_$index",
        )
        animatedMain
    }

    val slotIconDpList = destinations.mapIndexed { index, _ ->
        val restCenter = padPx + index * restStepPx + baseMainPx * 0.5f
        val proximity = if (pointerAxis.isFinite() && distancePx > 0f) {
            (1f - abs(pointerAxis - restCenter) / distancePx).coerceIn(0f, 1f)
        } else {
            0f
        }
        val targetIcon = BASE_ICON_SIZE.value + (MAX_ICON_SIZE.value - BASE_ICON_SIZE.value) * proximity
        val animatedIcon by animateFloatAsState(
            targetValue = targetIcon,
            animationSpec = slotSpring,
            label = "dock_icon_size_$index",
        )
        animatedIcon.dp
    }

    // Compute the slot currently under the pointer using actual animated slot sizes
    val hoveredIndex = if (isPointerActive && pointerAxis.isFinite()) {
        var acc = padPx
        var bestIdx = selectedIndex
        var bestDist = Float.POSITIVE_INFINITY
        slotMainPxList.forEachIndexed { i, mainPx ->
            val center = acc + mainPx * 0.5f
            val d = abs(pointerAxis - center)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
            acc += mainPx + gapPx
        }
        bestIdx
    } else {
        -1
    }

    val indicatorIndex = if (hoveredIndex >= 0) hoveredIndex else selectedIndex

    // Fire a crisp tick each time the sliding circle crosses into a new slot
    LaunchedEffect(hoveredIndex) {
        if (hoveredIndex >= 0) {
            if (lastHapticIndex >= 0 && lastHapticIndex != hoveredIndex) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastHapticIndex = hoveredIndex
        }
    }

    // Compute exact offset & size of the concentric sliding active pill
    val targetIndicatorOffsetPx = run {
        var acc = 0f
        for (i in 0 until indicatorIndex) {
            acc += slotMainPxList[i] + gapPx
        }
        acc
    }
    val targetIndicatorMainPx = slotMainPxList.getOrElse(indicatorIndex) { baseMainPx }

    val indicatorSpring = remember {
        spring<Float>(dampingRatio = 0.96f, stiffness = 580f)
    }

    val indicatorOffsetPx by animateFloatAsState(
        targetValue = targetIndicatorOffsetPx,
        animationSpec = indicatorSpring,
        label = "dock_indicator_offset",
    )
    val indicatorMainPx by animateFloatAsState(
        targetValue = targetIndicatorMainPx,
        animationSpec = slotSpring,
        label = "dock_indicator_size",
    )

    val lensStrengthTarget = if (pointerAxis.isFinite()) 1f else 0f
    val lensStrength by animateFloatAsState(
        targetValue = lensStrengthTarget,
        animationSpec = spring(dampingRatio = 1.2f, stiffness = 700f),
        label = "dock_lens_strength",
    )
    val lensCenterAxis by animateFloatAsState(
        targetValue = activeMainPx,
        animationSpec = spring(dampingRatio = 1.1f, stiffness = 850f),
        label = "dock_lens_center",
    )

    val pillShape = RoundedCornerShape(percent = 50)
    val glassShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            GlassLensShaderFactory.createOrNull()
        } else {
            null
        }
    }

    val glassTint = if (isDark) {
        Color(0xFF181818).copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.24f)
    }
    val glassFallbackColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Color.Transparent
    } else if (isDark) {
        Color(0xFF1E1E1E).copy(alpha = 0.84f)
    } else {
        Color.White.copy(alpha = 0.84f)
    }
    val hazeStyle = remember(glassTint, glassFallbackColor) {
        HazeStyle(
            backgroundColor = glassFallbackColor,
            tint = HazeTint(color = glassTint),
            blurRadius = 12.dp,
            noiseFactor = 0.015f,
        )
    }

    val rimBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.07f),
                    Color.White.copy(alpha = 0.14f),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.78f),
                    Color.Black.copy(alpha = 0.09f),
                    Color.White.copy(alpha = 0.56f),
                ),
            )
        }
    }

    val sheenBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.08f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.20f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.06f),
                ),
            )
        }
    }

    val activePillColor = if (isDark) {
        Color.White.copy(alpha = 0.13f)
    } else {
        Color.Black.copy(alpha = 0.065f)
    }
    val activePillBorder = if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.Black.copy(alpha = 0.10f)
    }

    val outerModifier = if (isVertical) {
        modifier
    } else {
        modifier.navigationBarsPadding()
    }

    Box(
        modifier = outerModifier
            .shadow(
                elevation = if (isDark) 12.dp else 8.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.40f else 0.08f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.06f),
            )
            .clip(pillShape)
            .onSizeChanged { size ->
                dockWidthPx = size.width.toFloat()
                dockHeightPx = size.height.toFloat()
            }
            .pointerInput(destinations, isVertical) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        val axisPos = if (isVertical) change.position.y else change.position.x
                        when (event.type) {
                            PointerEventType.Enter,
                            PointerEventType.Press,
                            PointerEventType.Move,
                            -> {
                                isPointerActive = true
                                pointerAxis = axisPos
                            }
                            PointerEventType.Exit -> {
                                isPointerActive = false
                                pointerAxis = Float.NaN
                                lastHapticIndex = -1
                            }
                            PointerEventType.Release -> {
                                if (change.type != PointerType.Mouse) {
                                    isPointerActive = false
                                    pulseTick++
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            },
    ) {
        // Layer 1: Haze-blurred backdrop with subtle AGSL lens refraction (Android 13+)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    shape = pillShape
                    clip = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        glassShader != null &&
                        dockWidthPx > 1f &&
                        dockHeightPx > 1f
                    ) {
                        renderEffect = GlassLensShaderFactory.buildRenderEffect(
                            shader = glassShader,
                            width = dockWidthPx,
                            height = dockHeightPx,
                            lensCenterAxis = lensCenterAxis,
                            lensStrength = lensStrength,
                            isVertical = isVertical,
                        )?.asComposeRenderEffect()
                    }
                }
                .hazeEffect(state = hazeState, style = hazeStyle)
                .background(sheenBrush),
        )

        // Layer 2: Crisp glass rim highlight stroke
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = 1.dp, brush = rimBrush, shape = pillShape),
        )

        // Layer 3: Concentric sliding active pill + destination items
        Box(
            modifier = Modifier
                .padding(DOCK_PAD)
                .selectableGroup(),
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        if (isVertical) {
                            IntOffset(x = 0, y = indicatorOffsetPx.roundToInt())
                        } else {
                            IntOffset(x = indicatorOffsetPx.roundToInt(), y = 0)
                        }
                    }
                    .then(
                        if (isVertical) {
                            Modifier
                                .width(crossDp)
                                .height(with(density) { indicatorMainPx.toDp() })
                        } else {
                            Modifier
                                .width(with(density) { indicatorMainPx.toDp() })
                                .height(crossDp)
                        }
                    )
                    .clip(pillShape)
                    .background(activePillColor)
                    .border(width = 0.5.dp, color = activePillBorder, shape = pillShape),
            )

            if (isVertical) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DOCK_GAP),
                ) {
                    destinations.forEachIndexed { index, dest ->
                        DockTabItem(
                            destination = dest,
                            isUnderIndicator = index == indicatorIndex,
                            mainSize = with(density) { slotMainPxList[index].toDp() },
                            crossSize = crossDp,
                            iconSize = slotIconDpList[index],
                            isVertical = true,
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dest.onClick()
                            },
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DOCK_GAP),
                ) {
                    destinations.forEachIndexed { index, dest ->
                        DockTabItem(
                            destination = dest,
                            isUnderIndicator = index == indicatorIndex,
                            mainSize = with(density) { slotMainPxList[index].toDp() },
                            crossSize = crossDp,
                            iconSize = slotIconDpList[index],
                            isVertical = false,
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dest.onClick()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTabItem(
    destination: DockDestination,
    isUnderIndicator: Boolean,
    mainSize: Dp,
    crossSize: Dp,
    iconSize: Dp,
    isVertical: Boolean,
    onTap: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }

    val tint by animateColorAsState(
        targetValue = when {
            destination.selected -> cs.primary
            isUnderIndicator -> cs.onSurface
            else -> cs.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 150),
        label = "dock_tint_${destination.id}",
    )

    val itemModifier = (if (isVertical) {
        Modifier.width(crossSize).height(mainSize)
    } else {
        Modifier.width(mainSize).height(crossSize)
    })
        .clip(RoundedCornerShape(percent = 50))
        .selectable(
            selected = destination.selected,
            onClick = onTap,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Tab,
        )
        .semantics {
            contentDescription = destination.label
        }
        .testTag(destination.testTag)

    Column(
        modifier = itemModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(id = destination.iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = destination.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (destination.selected) FontWeight.SemiBold else FontWeight.Medium,
                lineHeight = 12.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
