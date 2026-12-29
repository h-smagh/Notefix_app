package com.example.notefix.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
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
import androidx.compose.ui.text.PlatformTextStyle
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

private val BOTTOM_PILL_HEIGHT = 72.dp
private val BOTTOM_SLOT_BASE_WIDTH = 66.dp
private val BOTTOM_SLOT_EXPAND_EXTRA = 12.dp
private val SIDE_SLOT_WIDTH = 76.dp
private val SIDE_SLOT_BASE_HEIGHT = 60.dp
private val SIDE_SLOT_EXPAND_EXTRA = 10.dp
private val ICON_CONTAINER_WIDTH = 44.dp
private val ICON_CONTAINER_HEIGHT = 32.dp
private val ICON_CIRCLE_BASE_WIDTH = 42.dp
private val ICON_CIRCLE_BASE_HEIGHT = 30.dp
private val ICON_GLYPH_SIZE = 20.dp
private val DEFAULT_DISTANCE_DP = 112f
private const val MAX_MAGNIFICATION_SCALE = 1.38f

/**
 * Floating horizontal bottom dock with spring-driven proximity magnification
 * for both mouse/trackpad hover and touch press/drag gestures.
 */
@Composable
fun MagnifyingBottomDock(
    items: List<DockItemSpec>,
    modifier: Modifier = Modifier,
    iconDistance: Dp = DEFAULT_DISTANCE_DP.dp,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val density = LocalDensity.current
    val distancePx = with(density) { iconDistance.toPx() }
    val dockShape = RoundedCornerShape(24.dp)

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
            // Opaque rounded pill with steady height so shadows stay strictly outside
            // and magnified icons rise cleanly above the top edge
            Surface(
                shape = dockShape,
                color = colors.headerSurface,
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.78f)),
                shadowElevation = 6.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .matchParentSize()
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                    .height(BOTTOM_PILL_HEIGHT),
            ) {}

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        dockOriginX = coords.positionInRoot().x
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val first = event.changes.firstOrNull()
                                when (event.type) {
                                    PointerEventType.Enter,
                                    PointerEventType.Move,
                                    PointerEventType.Press,
                                    -> {
                                        if (first != null) {
                                            pointerRootX = dockOriginX + first.position.x
                                        }
                                    }
                                    PointerEventType.Exit -> {
                                        pointerRootX = Float.POSITIVE_INFINITY
                                    }
                                    PointerEventType.Release -> {
                                        if (first?.type != PointerType.Mouse) {
                                            pointerRootX = Float.POSITIVE_INFINITY
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                items.forEach { item ->
                    val proximity = computeProximity(
                        pointerAxis = pointerRootX,
                        anchorAxis = restCentersX[item.key],
                        distancePx = distancePx,
                    )
                    DockIconSlot(
                        item = item,
                        proximity = proximity,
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
    iconDistance: Dp = DEFAULT_DISTANCE_DP.dp,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val density = LocalDensity.current
    val distancePx = with(density) { iconDistance.toPx() }
    val dockShape = RoundedCornerShape(24.dp)

    var dockOriginY by remember { mutableFloatStateOf(0f) }
    var pointerRootY by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    val restCentersY = remember { mutableStateMapOf<String, Float>() }

    // Reserve a constant layout width so hovering never shifts the main content pane
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .width(SIDE_SLOT_WIDTH + 18.dp)
            .padding(start = 12.dp, top = 16.dp, bottom = 16.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                shape = dockShape,
                color = colors.headerSurface,
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.78f)),
                shadowElevation = 6.dp,
                tonalElevation = 0.dp,
                modifier = Modifier.matchParentSize(),
            ) {}

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .width(SIDE_SLOT_WIDTH)
                    .onGloballyPositioned { coords ->
                        dockOriginY = coords.positionInRoot().y
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val first = event.changes.firstOrNull()
                                when (event.type) {
                                    PointerEventType.Enter,
                                    PointerEventType.Move,
                                    PointerEventType.Press,
                                    -> {
                                        if (first != null) {
                                            pointerRootY = dockOriginY + first.position.y
                                        }
                                    }
                                    PointerEventType.Exit -> {
                                        pointerRootY = Float.POSITIVE_INFINITY
                                    }
                                    PointerEventType.Release -> {
                                        if (first?.type != PointerType.Mouse) {
                                            pointerRootY = Float.POSITIVE_INFINITY
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .padding(horizontal = 6.dp, vertical = 12.dp),
            ) {
                items.forEach { item ->
                    val proximity = computeProximity(
                        pointerAxis = pointerRootY,
                        anchorAxis = restCentersY[item.key],
                        distancePx = distancePx,
                    )
                    DockIconSlot(
                        item = item,
                        proximity = proximity,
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

private fun computeProximity(
    pointerAxis: Float,
    anchorAxis: Float?,
    distancePx: Float,
): Float {
    if (!pointerAxis.isFinite() || anchorAxis == null || distancePx <= 0f) {
        return 0f
    }
    val delta = abs(pointerAxis - anchorAxis)
    return (1f - delta / distancePx).coerceIn(0f, 1f)
}

@Composable
private fun DockIconSlot(
    item: DockItemSpec,
    proximity: Float,
    isVertical: Boolean,
    onMeasureCenter: (Offset) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedProximity by animateFloatAsState(
        targetValue = proximity,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 380f,
        ),
        label = "dock_proximity_${item.key}",
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = 650f,
        ),
        label = "dock_press_${item.key}",
    )

    val slotWidth by animateDpAsState(
        targetValue = if (isVertical) {
            SIDE_SLOT_WIDTH
        } else {
            BOTTOM_SLOT_BASE_WIDTH + BOTTOM_SLOT_EXPAND_EXTRA * proximity
        },
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 380f,
        ),
        label = "dock_slot_w_${item.key}",
    )

    val slotHeight by animateDpAsState(
        targetValue = if (isVertical) {
            SIDE_SLOT_BASE_HEIGHT + SIDE_SLOT_EXPAND_EXTRA * proximity
        } else {
            54.5.dp
        },
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 380f,
        ),
        label = "dock_slot_h_${item.key}",
    )

    // Centered circular/pill highlight strictly aligned behind the icon (never overlapping the label)
    val hoverAlpha = (animatedProximity * 0.08f).coerceIn(0f, 0.08f)
    val targetPillColor = when {
        item.isSelected -> cs.primaryContainer
        hoverAlpha > 0.004f -> cs.onSurface.copy(alpha = hoverAlpha)
        else -> Color.Transparent
    }
    val pillColor by animateColorAsState(
        targetValue = targetPillColor,
        animationSpec = tween(140),
        label = "dock_pill_color_${item.key}",
    )
    val iconTint by animateColorAsState(
        targetValue = if (item.isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(160),
        label = "dock_icon_tint_${item.key}",
    )
    val labelColor by animateColorAsState(
        targetValue = if (item.isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(160),
        label = "dock_label_color_${item.key}",
    )

    // Scale upward from the icon's bottom-center on the horizontal dock so it never crowds the label
    val iconScale = (1f + (MAX_MAGNIFICATION_SCALE - 1f) * animatedProximity) * pressScale
    val transformOrigin = if (isVertical) {
        TransformOrigin(0.5f, 0.5f)
    } else {
        TransformOrigin(0.5f, 1.0f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (isVertical) Arrangement.Center else Arrangement.Bottom,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .then(
                if (isVertical) {
                    Modifier.width(SIDE_SLOT_WIDTH - 12.dp).height(slotHeight)
                } else {
                    Modifier.width(slotWidth).heightIn(min = 54.5.dp)
                }
            )
            .onGloballyPositioned { coords ->
                onMeasureCenter(coords.boundsInRoot().center)
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = item.onClick,
            )
            .semantics {
                this.contentDescription = item.label
                this.selected = item.isSelected
            }
            .testTag(item.testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = ICON_CONTAINER_WIDTH, height = ICON_CONTAINER_HEIGHT)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    this.transformOrigin = transformOrigin
                },
        ) {
            Box(
                modifier = Modifier
                    .size(width = ICON_CIRCLE_BASE_WIDTH, height = ICON_CIRCLE_BASE_HEIGHT)
                    .clip(CircleShape)
                    .background(pillColor),
            )
            Icon(
                imageVector = if (item.isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(ICON_GLYPH_SIZE),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (item.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                lineHeight = 13.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (item.isSelected) cs.primary else Color.Transparent),
        )
    }
}
