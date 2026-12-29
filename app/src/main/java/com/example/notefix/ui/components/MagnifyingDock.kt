package com.example.notefix.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notefix.ui.theme.LocalNoteFixColors
import kotlin.math.abs

@Immutable
data class DockItemSpec(
    val key: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isSelected: Boolean,
    val testTag: String,
    val onClick: () -> Unit,
)

private const val DEFAULT_ICON_SIZE_DP = 40f
private const val DEFAULT_MAGNIFICATION_DP = 60f
private const val DEFAULT_DISTANCE_DP = 140f

/**
 * Floating horizontal bottom dock with spring-driven proximity magnification
 * for both mouse/trackpad hover and touch press/drag gestures.
 */
@Composable
fun MagnifyingBottomDock(
    items: List<DockItemSpec>,
    modifier: Modifier = Modifier,
    iconSize: Dp = DEFAULT_ICON_SIZE_DP.dp,
    iconMagnification: Dp = DEFAULT_MAGNIFICATION_DP.dp,
    iconDistance: Dp = DEFAULT_DISTANCE_DP.dp,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val density = LocalDensity.current
    val distancePx = with(density) { iconDistance.toPx() }
    val pillHeight = iconSize + 32.dp

    var dockOriginX by remember { mutableFloatStateOf(0f) }
    var pointerRootX by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    val restCentersX = remember { mutableStateMapOf<String, Float>() }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            // Steady-height frosted pill anchored to the bottom edge so magnified icons rise above it
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.headerSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .matchParentSize()
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                    .height(pillHeight),
            ) {}

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        dockOriginX = coords.positionInRoot().x
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pos = event.changes.firstOrNull()?.position
                                when (event.type) {
                                    PointerEventType.Enter,
                                    PointerEventType.Move,
                                    PointerEventType.Press,
                                    -> {
                                        if (pos != null) {
                                            pointerRootX = dockOriginX + pos.x
                                        }
                                    }
                                    PointerEventType.Exit,
                                    PointerEventType.Release,
                                    -> {
                                        pointerRootX = Float.POSITIVE_INFINITY
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                items.forEach { item ->
                    val anchorX = restCentersX[item.key]
                    val targetSizeDp = computeMagnifiedSize(
                        pointerAxis = pointerRootX,
                        anchorAxis = anchorX,
                        distancePx = distancePx,
                        baseSize = iconSize,
                        magnifiedSize = iconMagnification,
                    )
                    DockIconSlot(
                        item = item,
                        baseSize = iconSize,
                        magnifiedSize = iconMagnification,
                        targetSize = targetSizeDp,
                        isVertical = false,
                        onMeasureCenter = { center ->
                            if (!pointerRootX.isFinite() || restCentersX[item.key] == null) {
                                restCentersX[item.key] = center.x
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * Floating vertical side dock for tablets/wide windows with matching
 * spring-driven proximity magnification along the Y axis.
 */
@Composable
fun MagnifyingSideDock(
    items: List<DockItemSpec>,
    modifier: Modifier = Modifier,
    iconSize: Dp = DEFAULT_ICON_SIZE_DP.dp,
    iconMagnification: Dp = DEFAULT_MAGNIFICATION_DP.dp,
    iconDistance: Dp = DEFAULT_DISTANCE_DP.dp,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val density = LocalDensity.current
    val distancePx = with(density) { iconDistance.toPx() }
    val slotWidth = iconSize + 36.dp

    var dockOriginY by remember { mutableFloatStateOf(0f) }
    var pointerRootY by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    val restCentersY = remember { mutableStateMapOf<String, Float>() }

    // Reserve a constant layout width so hovering never shifts the main content pane
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .width(slotWidth + 16.dp)
            .padding(start = 12.dp, top = 16.dp, bottom = 16.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.headerSurface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
                tonalElevation = 1.dp,
                modifier = Modifier.matchParentSize(),
            ) {}

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .width(slotWidth)
                    .onGloballyPositioned { coords ->
                        dockOriginY = coords.positionInRoot().y
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val pos = event.changes.firstOrNull()?.position
                                when (event.type) {
                                    PointerEventType.Enter,
                                    PointerEventType.Move,
                                    PointerEventType.Press,
                                    -> {
                                        if (pos != null) {
                                            pointerRootY = dockOriginY + pos.y
                                        }
                                    }
                                    PointerEventType.Exit,
                                    PointerEventType.Release,
                                    -> {
                                        pointerRootY = Float.POSITIVE_INFINITY
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            ) {
                items.forEach { item ->
                    val anchorY = restCentersY[item.key]
                    val targetSizeDp = computeMagnifiedSize(
                        pointerAxis = pointerRootY,
                        anchorAxis = anchorY,
                        distancePx = distancePx,
                        baseSize = iconSize,
                        magnifiedSize = iconMagnification,
                    )
                    DockIconSlot(
                        item = item,
                        baseSize = iconSize,
                        magnifiedSize = iconMagnification,
                        targetSize = targetSizeDp,
                        isVertical = true,
                        onMeasureCenter = { center ->
                            if (!pointerRootY.isFinite() || restCentersY[item.key] == null) {
                                restCentersY[item.key] = center.y
                            }
                        },
                    )
                }
            }
        }
    }
}

private fun computeMagnifiedSize(
    pointerAxis: Float,
    anchorAxis: Float?,
    distancePx: Float,
    baseSize: Dp,
    magnifiedSize: Dp,
): Dp {
    if (!pointerAxis.isFinite() || anchorAxis == null || distancePx <= 0f) {
        return baseSize
    }
    val delta = abs(pointerAxis - anchorAxis)
    val factor = (1f - delta / distancePx).coerceIn(0f, 1f)
    return baseSize + (magnifiedSize - baseSize) * factor
}

@Composable
private fun DockIconSlot(
    item: DockItemSpec,
    baseSize: Dp,
    magnifiedSize: Dp,
    targetSize: Dp,
    isVertical: Boolean,
    onMeasureCenter: (Offset) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val sizeSpan = (magnifiedSize - baseSize).coerceAtLeast(1.dp)
    val liftPx = with(density) { 4.dp.toPx() }

    val animatedSize by animateDpAsState(
        targetValue = targetSize,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 360f,
        ),
        label = "dock_icon_size_${item.key}",
    )

    val liftFraction by animateFloatAsState(
        targetValue = ((targetSize - baseSize) / sizeSpan).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dock_icon_lift_${item.key}",
    )

    val pillColor by animateColorAsState(
        targetValue = if (item.isSelected) cs.primaryContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "dock_pill_color_${item.key}",
    )
    val iconTint by animateColorAsState(
        targetValue = if (item.isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(180),
        label = "dock_icon_tint_${item.key}",
    )
    val labelColor by animateColorAsState(
        targetValue = if (item.isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(180),
        label = "dock_label_color_${item.key}",
    )

    val glyphSize = (animatedSize.value * 0.48f).coerceIn(20f, 30f).dp
    val circleSize = (animatedSize - 4.dp).coerceAtLeast(36.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                onMeasureCenter(coords.boundsInRoot().center)
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 32.dp),
                role = Role.Tab,
                onClick = item.onClick,
            )
            .semantics {
                this.contentDescription = item.label
                this.selected = item.isSelected
            }
            .padding(horizontal = 4.dp)
            .testTag(item.testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(
                    width = if (isVertical) baseSize else animatedSize,
                    height = animatedSize,
                )
                .graphicsLayer {
                    if (isVertical) {
                        translationX = liftFraction * liftPx
                        val scale = (animatedSize / baseSize).coerceIn(0.95f, 1.55f)
                        scaleX = scale
                        scaleY = scale
                    } else {
                        translationY = -liftFraction * liftPx
                    }
                },
        ) {
            Box(
                modifier = Modifier
                    .size(if (isVertical) (baseSize - 4.dp).coerceAtLeast(36.dp) else circleSize)
                    .clip(CircleShape)
                    .background(pillColor),
            )
            Icon(
                imageVector = if (item.isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (isVertical) 20.dp else glyphSize),
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (item.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                lineHeight = 13.sp,
            ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (item.isSelected) cs.primary else Color.Transparent),
        )
    }
}
