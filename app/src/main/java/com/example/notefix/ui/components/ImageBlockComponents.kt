package com.example.notefix.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.notefix.data.NoteMediaStore
import com.example.notefix.engine.ImageAlign
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.LoraFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ImageBlockMath {
    const val MIN_WIDTH_PCT = 30
    const val MAX_WIDTH_PCT = 100
    const val MIN_STRETCH_Y = 0.40f
    const val MAX_STRETCH_Y = 2.50f
    private val WIDTH_SNAP_POINTS = intArrayOf(50, 75, 100)

    fun snapWidthPct(rawPct: Float): Int {
        val clamped = rawPct.roundToInt().coerceIn(MIN_WIDTH_PCT, MAX_WIDTH_PCT)
        for (snap in WIDTH_SNAP_POINTS) {
            if (abs(clamped - snap) <= 2) return snap
        }
        return clamped
    }

    fun snapStretchY(raw: Float): Float {
        val clamped = raw.coerceIn(MIN_STRETCH_Y, MAX_STRETCH_Y)
        if (abs(clamped - 1f) <= 0.03f) return 1f
        return (clamped * 100f).roundToInt() / 100f
    }

    fun isStretched(stretchY: Float): Boolean = abs(stretchY - 1f) > 0.015f

    fun effectiveAspectRatio(naturalAspect: Float, stretchY: Float): Float {
        val safeNatural = naturalAspect.coerceIn(0.25f, 4f)
        val safeStretch = stretchY.coerceIn(MIN_STRETCH_Y, MAX_STRETCH_Y)
        return (safeNatural / safeStretch).coerceIn(0.18f, 6f)
    }

    fun sizeReadoutLabel(widthPct: Int, stretchY: Float): String {
        val w = widthPct.coerceIn(MIN_WIDTH_PCT, MAX_WIDTH_PCT)
        return if (isStretched(stretchY)) {
            String.format(Locale.US, "%d%% · %.2f×", w, stretchY)
        } else {
            "$w%"
        }
    }

    fun stretchWidthForEdgeDrag(
        startWidthPct: Int,
        startHeightPx: Float,
        signedDeltaPx: Float,
        trackWidthPx: Float,
        naturalAspect: Float,
        symmetric: Boolean,
    ): Pair<Int, Float> {
        val safeTrack = max(trackWidthPx, 120f)
        val factor = if (symmetric) 2f else 1f
        val newWidthPct = (startWidthPct + (signedDeltaPx * factor / safeTrack) * 100f)
            .roundToInt()
            .coerceIn(MIN_WIDTH_PCT, MAX_WIDTH_PCT)
        val newWidthPx = max((newWidthPct / 100f) * safeTrack, 40f)
        val rawStretch = (startHeightPx * naturalAspect.coerceIn(0.25f, 4f)) / newWidthPx
        return newWidthPct to snapStretchY(rawStretch)
    }

    fun stretchHeightForEdgeDrag(
        startHeightPx: Float,
        signedDeltaPx: Float,
        currentWidthPx: Float,
        naturalAspect: Float,
    ): Float {
        val newHeightPx = max(startHeightPx + signedDeltaPx, 56f)
        val naturalHeightPx = max(currentWidthPx / naturalAspect.coerceIn(0.25f, 4f), 30f)
        return snapStretchY(newHeightPx / naturalHeightPx)
    }
}

@Composable
private fun rememberNoteMediaBitmap(uri: String): Pair<Bitmap?, Float> {
    val context = LocalContext.current
    return produceState<Pair<Bitmap?, Float>>(initialValue = null to 1.5f, key1 = uri) {
        if (uri.isBlank()) {
            value = null to 1.5f
        } else {
            value = withContext(Dispatchers.IO) {
                val bmp = NoteMediaStore.loadBitmap(context, uri)
                val aspect = if (bmp != null && bmp.height > 0) {
                    (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.25f, 4f)
                } else {
                    NoteMediaStore.loadAspectRatio(context, uri)
                }
                bmp to aspect
            }
        }
    }.value
}

@Composable
fun ImageBlockPreview(
    block: NoteBlock.Image,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val (bitmap, naturalAspect) = rememberNoteMediaBitmap(block.uri)
    var showZoom by remember { mutableStateOf(false) }

    val widthFraction = (block.widthPct.coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT) / 100f)
    val horizontalAlign = when {
        block.widthPct >= 100 -> Alignment.CenterHorizontally
        block.align == ImageAlign.LEFT -> Alignment.Start
        block.align == ImageAlign.RIGHT -> Alignment.End
        else -> Alignment.CenterHorizontally
    }
    val captionAlign = when {
        block.widthPct >= 100 -> TextAlign.Center
        block.align == ImageAlign.LEFT -> TextAlign.Start
        block.align == ImageAlign.RIGHT -> TextAlign.End
        else -> TextAlign.Center
    }
    val displayAspect = ImageBlockMath.effectiveAspectRatio(naturalAspect, block.stretchY)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = horizontalAlign,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .clip(RoundedCornerShape(10.dp))
                .background(cs.background)
                .border(1.dp, cs.outline, RoundedCornerShape(10.dp)),
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                    contentDescription = block.caption.ifBlank { stringResource(R.string.block_type_image_title) },
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(displayAspect)
                        .heightIn(max = 380.dp),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x9E141416))
                        .clickable(role = Role.Button) { showZoom = true }
                        .semantics {
                            contentDescription = "Zoom image"
                        }
                        .testTag("image_block_zoom"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = stringResource(R.string.cd_image_zoom),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.image_block_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
        }

        if (block.caption.isNotBlank()) {
            Text(
                text = block.caption.trim(),
                textAlign = captionAlign,
                style = TextStyle(
                    fontFamily = LoraFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontStyle = FontStyle.Italic,
                    color = cs.onSurfaceVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .padding(top = 6.dp),
            )
        }
    }

    if (showZoom && bitmap != null) {
        ImageZoomDialog(
            bitmap = bitmap,
            caption = block.caption,
            displayAspect = displayAspect,
            onDismiss = { showZoom = false },
        )
    }
}

@Composable
private fun ImageZoomDialog(
    bitmap: Bitmap,
    caption: String,
    displayAspect: Float,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE60B0B0D))
                .clickable(onClick = onDismiss)
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF)),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_image_close_zoom),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                    contentDescription = caption.ifBlank { stringResource(R.string.block_type_image_title) },
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(displayAspect)
                        .heightIn(max = 560.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                if (caption.isNotBlank()) {
                    Text(
                        text = caption.trim(),
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontFamily = LoraFamily,
                            fontSize = 13.5.sp,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xD9FFFFFF),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun VisualImageBlockEditor(
    state: BlockEditorDraftState,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { pickedUri ->
        if (pickedUri != null) {
            scope.launch {
                val saved = NoteMediaStore.importImage(context, pickedUri)
                if (saved != null) {
                    state.updateImageUri(NoteMediaStore.toMediaUri(saved.fileName))
                }
            }
        }
    }

    val openGallery: () -> Unit = {
        pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val (bitmap, naturalAspect) = rememberNoteMediaBitmap(state.imageUri)
    var dragHudText by remember { mutableStateOf<String?>(null) }

    val widthPct = state.imageWidthPct.coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT)
    val stretchY = state.imageStretchY.coerceIn(ImageBlockMath.MIN_STRETCH_Y, ImageBlockMath.MAX_STRETCH_Y)
    val stretched = ImageBlockMath.isStretched(stretchY)
    val displayAspect = ImageBlockMath.effectiveAspectRatio(naturalAspect, stretchY)

    val latestWidthPct by rememberUpdatedState(widthPct)
    val latestStretchY by rememberUpdatedState(stretchY)
    val latestAlign by rememberUpdatedState(state.imageAlign)
    val latestNaturalAspect by rememberUpdatedState(naturalAspect)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.imageUri.isBlank()) {
            // Dashed empty/pick drop zone matching NoteFix stationery style
            val dashColor = cs.outline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.background)
                    .drawBehind {
                        drawRoundRect(
                            color = dashColor,
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(
                                width = 1.25.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                            ),
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.image_block_add_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.image_block_add_subtitle),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                    Surface(
                        onClick = openGallery,
                        shape = RoundedCornerShape(8.dp),
                        color = cs.primary,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("image_block_pick_btn"),
                    ) {
                        Text(
                            text = stringResource(R.string.image_block_pick),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        } else {
            // Subtle hint + compact monochrome dimension readout (no separate slider bar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.image_block_gesture_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(cs.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = ImageBlockMath.sizeReadoutLabel(widthPct, stretchY),
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                        ),
                    )
                }
            }

            // Resizable / stretchable stage with 4 corner dots (resize) and 4 edge pills (stretch)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                val trackWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(120f)
                val frameAlignment = when {
                    widthPct >= 100 -> Alignment.Center
                    state.imageAlign == ImageAlign.LEFT -> Alignment.CenterStart
                    state.imageAlign == ImageAlign.RIGHT -> Alignment.CenterEnd
                    else -> Alignment.Center
                }
                val frameWidthFraction = widthPct / 100f
                val showLeftEdge = state.imageAlign == ImageAlign.CENTER || state.imageAlign == ImageAlign.RIGHT
                val showRightEdge = state.imageAlign == ImageAlign.CENTER || state.imageAlign == ImageAlign.LEFT

                val currentFrameWidthPx = trackWidthPx * frameWidthFraction
                val currentFrameHeightPx = (currentFrameWidthPx / displayAspect).coerceAtMost(with(density) { 360.dp.toPx() })

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = frameAlignment,
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(frameWidthFraction),
                    ) {
                        // Image frame
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.background)
                                .border(
                                    width = if (stretched) 1.5.dp else 1.dp,
                                    color = if (stretched) cs.primary else cs.outline,
                                    shape = RoundedCornerShape(10.dp),
                                ),
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                                    contentDescription = state.imageCaption.ifBlank { stringResource(R.string.block_type_image_title) },
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(displayAspect)
                                        .heightIn(max = 360.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.image_block_missing),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }

                        // Monochrome floating live HUD pill while dragging
                        androidx.compose.animation.AnimatedVisibility(
                            visible = dragHudText != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(cs.primary)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = dragHudText.orEmpty(),
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onPrimary,
                                    ),
                                )
                            }
                        }

                        val cornerHandleCd = stringResource(R.string.cd_image_resize_corner)
                        val edgeHandleCd = stringResource(R.string.cd_image_stretch_edge)

                        // Helper for corner proportional resize
                        @Composable
                        fun CornerDot(
                            dirX: Float,
                            dirY: Float,
                            handleModifier: Modifier,
                        ) {
                            var startW by remember { mutableFloatStateOf(0f) }
                            var startH by remember { mutableFloatStateOf(0f) }
                            var startPct by remember { mutableStateOf(100) }
                            var accumX by remember { mutableFloatStateOf(0f) }
                            var accumY by remember { mutableFloatStateOf(0f) }
                            var active by remember { mutableStateOf(false) }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = handleModifier
                                    .size(32.dp)
                                    .semantics { contentDescription = cornerHandleCd }
                                    .pointerInput(trackWidthPx) {
                                        detectDragGestures(
                                            onDragStart = {
                                                active = true
                                                startPct = latestWidthPct
                                                val w = trackWidthPx * (startPct / 100f)
                                                startW = w
                                                startH = w / ImageBlockMath.effectiveAspectRatio(latestNaturalAspect, latestStretchY)
                                                accumX = 0f
                                                accumY = 0f
                                                state.recordImageGestureStart()
                                                dragHudText = "Resize · $startPct%"
                                            },
                                            onDragEnd = {
                                                active = false
                                                dragHudText = null
                                            },
                                            onDragCancel = {
                                                active = false
                                                dragHudText = null
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                accumX += dragAmount.x
                                                accumY += dragAmount.y
                                                val sym = if (latestAlign == ImageAlign.CENTER) 2f else 1f
                                                val dx = accumX * dirX * sym
                                                val dy = accumY * dirY
                                                val deltaWFromY = dy * (startW / max(startH, 40f))
                                                val deltaPxW = if (abs(dx) >= abs(deltaWFromY)) dx else deltaWFromY
                                                val nextPct = ImageBlockMath.snapWidthPct(
                                                    startPct + (deltaPxW / trackWidthPx) * 100f,
                                                )
                                                state.setImageWidthLive(nextPct)
                                                dragHudText = "Resize · $nextPct%"
                                            },
                                        )
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 15.dp else 12.dp)
                                        .shadow(2.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(cs.primary)
                                        .border(2.5.dp, cs.surface, CircleShape),
                                )
                            }
                        }

                        val cornerOffPx = with(density) { 16.dp.roundToPx() }
                        CornerDot(-1f, -1f, Modifier.align(Alignment.TopStart).offset { IntOffset(-cornerOffPx, -cornerOffPx) })
                        CornerDot(1f, -1f, Modifier.align(Alignment.TopEnd).offset { IntOffset(cornerOffPx, -cornerOffPx) })
                        CornerDot(-1f, 1f, Modifier.align(Alignment.BottomStart).offset { IntOffset(-cornerOffPx, cornerOffPx) })
                        CornerDot(1f, 1f, Modifier.align(Alignment.BottomEnd).offset { IntOffset(cornerOffPx, cornerOffPx) })

                        // Helper for top/bottom horizontal edge pill (vertical stretch)
                        @Composable
                        fun VerticalEdgePill(
                            dirY: Float,
                            handleModifier: Modifier,
                        ) {
                            var startH by remember { mutableFloatStateOf(0f) }
                            var accumY by remember { mutableFloatStateOf(0f) }
                            var active by remember { mutableStateOf(false) }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = handleModifier
                                    .width(56.dp)
                                    .height(28.dp)
                                    .semantics { contentDescription = edgeHandleCd }
                                    .pointerInput(trackWidthPx) {
                                        detectDragGestures(
                                            onDragStart = {
                                                active = true
                                                startH = currentFrameHeightPx
                                                accumY = 0f
                                                state.recordImageGestureStart()
                                                dragHudText = String.format(Locale.US, "Stretch H · %.2f×", latestStretchY)
                                            },
                                            onDragEnd = {
                                                active = false
                                                dragHudText = null
                                            },
                                            onDragCancel = {
                                                active = false
                                                dragHudText = null
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                accumY += dragAmount.y
                                                val wPx = trackWidthPx * (latestWidthPct / 100f)
                                                val nextStretch = ImageBlockMath.stretchHeightForEdgeDrag(
                                                    startHeightPx = startH,
                                                    signedDeltaPx = accumY * dirY,
                                                    currentWidthPx = wPx,
                                                    naturalAspect = latestNaturalAspect,
                                                )
                                                state.setImageStretchLive(nextStretch)
                                                dragHudText = String.format(Locale.US, "Stretch H · %.2f×", nextStretch)
                                            },
                                        )
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (active) 34.dp else 30.dp)
                                        .height(if (active) 7.dp else 6.dp)
                                        .shadow(2.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(if (active) cs.primary else cs.surface)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (active) cs.primary else cs.onSurfaceVariant,
                                            shape = CircleShape,
                                        ),
                                )
                            }
                        }

                        // Helper for left/right vertical edge pill (horizontal stretch)
                        @Composable
                        fun HorizontalEdgePill(
                            dirX: Float,
                            handleModifier: Modifier,
                        ) {
                            var startPct by remember { mutableStateOf(100) }
                            var startH by remember { mutableFloatStateOf(0f) }
                            var accumX by remember { mutableFloatStateOf(0f) }
                            var active by remember { mutableStateOf(false) }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = handleModifier
                                    .width(28.dp)
                                    .height(52.dp)
                                    .semantics { contentDescription = edgeHandleCd }
                                    .pointerInput(trackWidthPx) {
                                        detectDragGestures(
                                            onDragStart = {
                                                active = true
                                                startPct = latestWidthPct
                                                startH = currentFrameHeightPx
                                                accumX = 0f
                                                state.recordImageGestureStart()
                                                dragHudText = "Stretch W · $startPct%"
                                            },
                                            onDragEnd = {
                                                active = false
                                                dragHudText = null
                                            },
                                            onDragCancel = {
                                                active = false
                                                dragHudText = null
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                accumX += dragAmount.x
                                                val (nextPct, nextStretch) = ImageBlockMath.stretchWidthForEdgeDrag(
                                                    startWidthPct = startPct,
                                                    startHeightPx = startH,
                                                    signedDeltaPx = accumX * dirX,
                                                    trackWidthPx = trackWidthPx,
                                                    naturalAspect = latestNaturalAspect,
                                                    symmetric = latestAlign == ImageAlign.CENTER,
                                                )
                                                state.setImageWidthAndStretchLive(nextPct, nextStretch)
                                                dragHudText = "Stretch W · $nextPct%"
                                            },
                                        )
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (active) 7.dp else 6.dp)
                                        .height(if (active) 32.dp else 28.dp)
                                        .shadow(2.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(if (active) cs.primary else cs.surface)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (active) cs.primary else cs.onSurfaceVariant,
                                            shape = CircleShape,
                                        ),
                                )
                            }
                        }

                        val edgeOffPx = with(density) { 14.dp.roundToPx() }
                        VerticalEdgePill(-1f, Modifier.align(Alignment.TopCenter).offset { IntOffset(0, -edgeOffPx) })
                        VerticalEdgePill(1f, Modifier.align(Alignment.BottomCenter).offset { IntOffset(0, edgeOffPx) })
                        if (showLeftEdge) {
                            HorizontalEdgePill(-1f, Modifier.align(Alignment.CenterStart).offset { IntOffset(-edgeOffPx, 0) })
                        }
                        if (showRightEdge) {
                            HorizontalEdgePill(1f, Modifier.align(Alignment.CenterEnd).offset { IntOffset(edgeOffPx, 0) })
                        }
                    }
                }
            }

            // Caption input matching Paragraph / Quote / Equation 10dp container
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cs.background,
                border = BorderStroke(1.dp, cs.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicTextField(
                    value = state.imageCaption,
                    onValueChange = { state.updateImageCaption(it) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        color = cs.onSurface,
                    ),
                    cursorBrush = SolidColor(cs.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("image_block_caption_input"),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (state.imageCaption.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.image_block_caption_placeholder),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = colors.textMuted,
                                )
                            }
                            inner()
                        }
                    },
                )
            }

            // Monochrome chip toolbar: Align L/C/R, Reset, Replace, Remove
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val alignEnabled = widthPct < 100
                    listOf(
                        Triple(ImageAlign.LEFT, Icons.AutoMirrored.Outlined.FormatAlignLeft, R.string.cd_image_align_left),
                        Triple(ImageAlign.CENTER, Icons.Outlined.FormatAlignCenter, R.string.cd_image_align_center),
                        Triple(ImageAlign.RIGHT, Icons.AutoMirrored.Outlined.FormatAlignRight, R.string.cd_image_align_right),
                    ).forEach { (alignOption, icon, cdRes) ->
                        val active = alignEnabled && state.imageAlign == alignOption
                        Surface(
                            onClick = { if (alignEnabled) state.updateImageAlign(alignOption) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) cs.primaryContainer else cs.surfaceVariant,
                            border = BorderStroke(1.dp, if (active) cs.primary else Color.Transparent),
                            modifier = Modifier
                                .size(34.dp)
                                .alpha(if (alignEnabled) 1f else 0.4f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = stringResource(cdRes),
                                    tint = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { if (stretched) state.resetImageStretch() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (stretched) cs.primaryContainer else cs.surfaceVariant,
                        border = BorderStroke(1.dp, if (stretched) cs.primary else Color.Transparent),
                        modifier = Modifier
                            .height(34.dp)
                            .alpha(if (stretched) 1f else 0.4f)
                            .testTag("image_block_reset_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                tint = if (stretched) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.image_block_reset),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (stretched) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = openGallery,
                        shape = RoundedCornerShape(8.dp),
                        color = cs.surfaceVariant,
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("image_block_replace_btn"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.image_block_replace),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface,
                            )
                        }
                    }

                    Surface(
                        onClick = { state.clearImage() },
                        shape = RoundedCornerShape(8.dp),
                        color = cs.errorContainer,
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("image_block_remove_btn"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.image_block_remove),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.error,
                            )
                        }
                    }
                }
            }
        }
    }
}
