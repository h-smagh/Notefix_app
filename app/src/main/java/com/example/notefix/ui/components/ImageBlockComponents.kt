package com.example.notefix.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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

enum class CropHandle {
    MOVE,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    NW,
    NE,
    SW,
    SE,
}

data class NormalizedCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
)

data class StretchRatioPreset(
    val key: String,
    val label: String,
    val ratio: Float?,
)

object ImageBlockMath {
    const val MIN_WIDTH_PCT = 30
    const val MAX_WIDTH_PCT = 100
    const val MIN_STRETCH_Y = 0.40f
    const val MAX_STRETCH_Y = 2.50f
    const val MIN_CROP_SPAN = 0.15f
    private val WIDTH_SNAP_POINTS = intArrayOf(50, 75, 100)

    val STRETCH_RATIO_PRESETS: List<StretchRatioPreset> = listOf(
        StretchRatioPreset(key = "orig", label = "Orig", ratio = null),
        StretchRatioPreset(key = "1:1", label = "1:1", ratio = 1f),
        StretchRatioPreset(key = "4:3", label = "4:3", ratio = 4f / 3f),
        StretchRatioPreset(key = "16:9", label = "16:9", ratio = 16f / 9f),
        StretchRatioPreset(key = "3:2", label = "3:2", ratio = 3f / 2f),
    )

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

    fun isCropped(left: Float, top: Float, right: Float, bottom: Float): Boolean =
        left > 0.005f || top > 0.005f || right < 0.995f || bottom < 0.995f

    fun croppedNaturalAspect(
        naturalAspect: Float,
        cropLeft: Float,
        cropTop: Float,
        cropRight: Float,
        cropBottom: Float,
    ): Float {
        val safeNatural = naturalAspect.coerceIn(0.25f, 4f)
        val cw = (cropRight - cropLeft).coerceIn(MIN_CROP_SPAN, 1f)
        val ch = (cropBottom - cropTop).coerceIn(MIN_CROP_SPAN, 1f)
        return (safeNatural * (cw / ch)).coerceIn(0.18f, 6f)
    }

    fun effectiveAspectRatio(naturalAspect: Float, stretchY: Float): Float {
        val safeNatural = naturalAspect.coerceIn(0.18f, 6f)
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

    fun keptAreaLabel(left: Float, top: Float, right: Float, bottom: Float): String {
        val kw = ((right - left).coerceIn(MIN_CROP_SPAN, 1f) * 100f).roundToInt()
        val kh = ((bottom - top).coerceIn(MIN_CROP_SPAN, 1f) * 100f).roundToInt()
        return "$kw% × $kh%"
    }

    fun activeStretchRatioKey(displayAspect: Float, stretchY: Float): String? {
        if (!isStretched(stretchY)) return "orig"
        for (preset in STRETCH_RATIO_PRESETS) {
            val target = preset.ratio ?: continue
            if (abs(displayAspect - target) < 0.03f) return preset.key
        }
        return null
    }

    fun stretchForRatioPreset(croppedNaturalAspect: Float, targetRatio: Float?): Float {
        if (targetRatio == null || targetRatio <= 0f) return 1f
        return snapStretchY(croppedNaturalAspect.coerceIn(0.18f, 6f) / targetRatio)
    }

    fun applyCropDrag(
        handle: CropHandle,
        start: NormalizedCropRect,
        dxNorm: Float,
        dyNorm: Float,
    ): NormalizedCropRect {
        var l = start.left
        var t = start.top
        var r = start.right
        var b = start.bottom
        when (handle) {
            CropHandle.MOVE -> {
                val w = r - l
                val h = b - t
                l = (l + dxNorm).coerceIn(0f, (1f - w).coerceAtLeast(0f))
                t = (t + dyNorm).coerceIn(0f, (1f - h).coerceAtLeast(0f))
                r = l + w
                b = t + h
            }
            CropHandle.LEFT -> l = (l + dxNorm).coerceIn(0f, (r - MIN_CROP_SPAN).coerceAtLeast(0f))
            CropHandle.RIGHT -> r = (r + dxNorm).coerceIn((l + MIN_CROP_SPAN).coerceAtMost(1f), 1f)
            CropHandle.TOP -> t = (t + dyNorm).coerceIn(0f, (b - MIN_CROP_SPAN).coerceAtLeast(0f))
            CropHandle.BOTTOM -> b = (b + dyNorm).coerceIn((t + MIN_CROP_SPAN).coerceAtMost(1f), 1f)
            CropHandle.NW -> {
                l = (l + dxNorm).coerceIn(0f, (r - MIN_CROP_SPAN).coerceAtLeast(0f))
                t = (t + dyNorm).coerceIn(0f, (b - MIN_CROP_SPAN).coerceAtLeast(0f))
            }
            CropHandle.NE -> {
                r = (r + dxNorm).coerceIn((l + MIN_CROP_SPAN).coerceAtMost(1f), 1f)
                t = (t + dyNorm).coerceIn(0f, (b - MIN_CROP_SPAN).coerceAtLeast(0f))
            }
            CropHandle.SW -> {
                l = (l + dxNorm).coerceIn(0f, (r - MIN_CROP_SPAN).coerceAtLeast(0f))
                b = (b + dyNorm).coerceIn((t + MIN_CROP_SPAN).coerceAtMost(1f), 1f)
            }
            CropHandle.SE -> {
                r = (r + dxNorm).coerceIn((l + MIN_CROP_SPAN).coerceAtMost(1f), 1f)
                b = (b + dyNorm).coerceIn((t + MIN_CROP_SPAN).coerceAtMost(1f), 1f)
            }
        }
        return NormalizedCropRect(
            left = l.coerceIn(0f, 1f),
            top = t.coerceIn(0f, 1f),
            right = r.coerceIn(0f, 1f),
            bottom = b.coerceIn(0f, 1f),
        )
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
        val rawStretch = (startHeightPx * naturalAspect.coerceIn(0.18f, 6f)) / newWidthPx
        return newWidthPct to snapStretchY(rawStretch)
    }

    fun stretchHeightForEdgeDrag(
        startHeightPx: Float,
        signedDeltaPx: Float,
        currentWidthPx: Float,
        naturalAspect: Float,
    ): Float {
        val newHeightPx = max(startHeightPx + signedDeltaPx, 56f)
        val naturalHeightPx = max(currentWidthPx / naturalAspect.coerceIn(0.18f, 6f), 30f)
        return snapStretchY(newHeightPx / naturalHeightPx)
    }

    /**
     * Fits an image frame inside [maxWidth] x [maxHeight] while preserving [displayAspect]
     * strictly so tall/square/4:3 images never squash flat when hitting height caps on tablets.
     */
    fun fitImageSize(
        maxWidth: Dp,
        maxHeight: Dp,
        widthFraction: Float,
        displayAspect: Float,
    ): Pair<Dp, Dp> {
        val safeAspect = displayAspect.coerceIn(0.18f, 6f)
        val safeMaxW = maxWidth.coerceAtLeast(1.dp)
        val safeMaxH = maxHeight.coerceAtLeast(1.dp)
        val requestedW = (safeMaxW * widthFraction.coerceIn(0.30f, 1f)).coerceAtLeast(1.dp)
        val requestedH = requestedW / safeAspect
        return if (requestedH > safeMaxH) {
            val fittedW = (safeMaxH * safeAspect).coerceAtMost(safeMaxW).coerceAtLeast(1.dp)
            fittedW to safeMaxH
        } else {
            requestedW to requestedH
        }
    }
}

private data class ImageBlockBudgets(
    val previewMaxHeight: Dp,
    val editMaxHeight: Dp,
    val cropMaxHeight: Dp,
    val zoomMaxHeight: Dp,
)

@Composable
private fun rememberImageBlockBudgets(): ImageBlockBudgets {
    val cfg = LocalConfiguration.current
    val screenW = cfg.screenWidthDp
    val screenH = cfg.screenHeightDp
    val isTablet = minOf(screenW, screenH) >= 600
    val isLandscape = screenW > screenH
    return remember(screenW, screenH) {
        when {
            isTablet && isLandscape -> ImageBlockBudgets(
                previewMaxHeight = 520.dp.coerceAtMost((screenH * 0.62f).dp),
                editMaxHeight = 480.dp.coerceAtMost((screenH * 0.58f).dp),
                cropMaxHeight = 440.dp.coerceAtMost((screenH * 0.56f).dp),
                zoomMaxHeight = (screenH * 0.84f).dp.coerceIn(320.dp, 960.dp),
            )
            isTablet -> ImageBlockBudgets(
                previewMaxHeight = 560.dp.coerceAtMost((screenH * 0.56f).dp),
                editMaxHeight = 540.dp.coerceAtMost((screenH * 0.52f).dp),
                cropMaxHeight = 500.dp.coerceAtMost((screenH * 0.52f).dp),
                zoomMaxHeight = (screenH * 0.84f).dp.coerceIn(320.dp, 960.dp),
            )
            else -> ImageBlockBudgets(
                previewMaxHeight = 380.dp.coerceAtMost((screenH * 0.52f).dp),
                editMaxHeight = 360.dp.coerceAtMost((screenH * 0.48f).dp),
                cropMaxHeight = 340.dp.coerceAtMost((screenH * 0.46f).dp),
                zoomMaxHeight = (screenH * 0.82f).dp.coerceIn(280.dp, 760.dp),
            )
        }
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
private fun CroppedBitmapCanvas(
    bitmap: Bitmap,
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    Canvas(modifier = modifier) {
        if (bitmap.isRecycled || imageBitmap.width <= 0 || imageBitmap.height <= 0) return@Canvas
        val cl = cropLeft.coerceIn(0f, 0.85f)
        val ct = cropTop.coerceIn(0f, 0.85f)
        val cr = cropRight.coerceIn((cl + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f)
        val cb = cropBottom.coerceIn((ct + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f)
        val sx = (cl * imageBitmap.width).roundToInt().coerceIn(0, imageBitmap.width - 1)
        val sy = (ct * imageBitmap.height).roundToInt().coerceIn(0, imageBitmap.height - 1)
        val sw = ((cr - cl) * imageBitmap.width).roundToInt().coerceIn(1, imageBitmap.width - sx)
        val sh = ((cb - ct) * imageBitmap.height).roundToInt().coerceIn(1, imageBitmap.height - sy)
        val dw = size.width.roundToInt().coerceAtLeast(1)
        val dh = size.height.roundToInt().coerceAtLeast(1)
        drawImage(
            image = imageBitmap,
            srcOffset = IntOffset(sx, sy),
            srcSize = IntSize(sw, sh),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dw, dh),
        )
    }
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
    val cropAspect = ImageBlockMath.croppedNaturalAspect(
        naturalAspect = naturalAspect,
        cropLeft = block.cropLeft,
        cropTop = block.cropTop,
        cropRight = block.cropRight,
        cropBottom = block.cropBottom,
    )
    val displayAspect = ImageBlockMath.effectiveAspectRatio(cropAspect, block.stretchY)
    val budgets = rememberImageBlockBudgets()

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availableW = maxWidth
        val (drawW, drawH) = ImageBlockMath.fitImageSize(
            maxWidth = availableW,
            maxHeight = budgets.previewMaxHeight,
            widthFraction = widthFraction,
            displayAspect = displayAspect,
        )
        val isNarrower = if (bitmap != null) drawW < availableW - 1.dp else block.widthPct < 100
        val effectiveHorizAlign = when {
            !isNarrower -> Alignment.CenterHorizontally
            block.align == ImageAlign.LEFT -> Alignment.Start
            block.align == ImageAlign.RIGHT -> Alignment.End
            else -> Alignment.CenterHorizontally
        }
        val effectiveCaptionAlign = when {
            !isNarrower -> TextAlign.Center
            block.align == ImageAlign.LEFT -> TextAlign.Start
            block.align == ImageAlign.RIGHT -> TextAlign.End
            else -> TextAlign.Center
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = effectiveHorizAlign,
        ) {
            Box(
                modifier = Modifier
                    .width(if (bitmap != null) drawW else availableW * widthFraction)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.background)
                    .border(1.dp, cs.outline, RoundedCornerShape(10.dp)),
            ) {
                if (bitmap != null) {
                    CroppedBitmapCanvas(
                        bitmap = bitmap,
                        cropLeft = block.cropLeft,
                        cropTop = block.cropTop,
                        cropRight = block.cropRight,
                        cropBottom = block.cropBottom,
                        modifier = Modifier
                            .width(drawW)
                            .height(drawH),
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
                    textAlign = effectiveCaptionAlign,
                    style = TextStyle(
                        fontFamily = LoraFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        fontStyle = FontStyle.Italic,
                        color = cs.onSurfaceVariant,
                    ),
                    modifier = Modifier
                        .width(if (bitmap != null) drawW else availableW * widthFraction)
                        .padding(top = 6.dp),
                )
            }
        }
    }

    if (showZoom && bitmap != null) {
        ImageZoomDialog(
            bitmap = bitmap,
            caption = block.caption,
            cropLeft = block.cropLeft,
            cropTop = block.cropTop,
            cropRight = block.cropRight,
            cropBottom = block.cropBottom,
            displayAspect = displayAspect,
            onDismiss = { showZoom = false },
        )
    }
}

@Composable
private fun ImageZoomDialog(
    bitmap: Bitmap,
    caption: String,
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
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

            val budgets = rememberImageBlockBudgets()
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center,
            ) {
                val zoomMaxH = if (caption.isNotBlank()) (budgets.zoomMaxHeight - 40.dp).coerceAtLeast(220.dp) else budgets.zoomMaxHeight
                val (drawW, drawH) = ImageBlockMath.fitImageSize(
                    maxWidth = maxWidth,
                    maxHeight = zoomMaxH,
                    widthFraction = 1f,
                    displayAspect = displayAspect,
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CroppedBitmapCanvas(
                        bitmap = bitmap,
                        cropLeft = cropLeft,
                        cropTop = cropTop,
                        cropRight = cropRight,
                        cropBottom = cropBottom,
                        modifier = Modifier
                            .width(drawW)
                            .height(drawH)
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
}

@Composable
private fun ImageCropStage(
    bitmap: Bitmap,
    naturalAspect: Float,
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
    onCropChange: (NormalizedCropRect) -> Unit,
    onResetCrop: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val budgets = rememberImageBlockBudgets()
    val isDark = cs.background.luminance() < 0.5f
    val scrimColor = if (isDark) Color(0xA809090B) else Color(0x8A1A1918)
    val cropHandleCd = stringResource(R.string.cd_image_crop_handle)

    var isDraggingAny by remember { mutableStateOf(false) }
    val latestCrop by rememberUpdatedState(NormalizedCropRect(cropLeft, cropTop, cropRight, cropBottom))
    val cropped = ImageBlockMath.isCropped(cropLeft, cropTop, cropRight, cropBottom)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Hint + compact kept-area readout (starts at 100% × 100%)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.image_block_crop_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(cs.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = ImageBlockMath.keptAreaLabel(cropLeft, cropTop, cropRight, cropBottom),
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                    ),
                )
            }
        }

        // Full original image stage with dim scrim, rule-of-thirds grid, L-brackets, and edge trim bars
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = cs.background,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val maxStageW = maxWidth
                val maxStageH = budgets.cropMaxHeight
                val safeAspect = naturalAspect.coerceIn(0.25f, 4f)
                val targetW = (maxStageH * safeAspect).coerceAtMost(maxStageW)
                val targetH = targetW / safeAspect
                val density = LocalDensity.current
                val stageWpx = with(density) { targetW.toPx() }.coerceAtLeast(40f)
                val stageHpx = with(density) { targetH.toPx() }.coerceAtLeast(40f)

                Box(
                    modifier = Modifier
                        .width(targetW)
                        .height(targetH)
                        .clip(RoundedCornerShape(4.dp)),
                ) {
                    // Base full image
                    CroppedBitmapCanvas(
                        bitmap = bitmap,
                        cropLeft = 0f,
                        cropTop = 0f,
                        cropRight = 1f,
                        cropBottom = 1f,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Scrim + crop border + rule-of-thirds grid + crisp white L-brackets & edge bars
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lPx = cropLeft * size.width
                        val tPx = cropTop * size.height
                        val rPx = cropRight * size.width
                        val bPx = cropBottom * size.height
                        val cw = rPx - lPx
                        val ch = bPx - tPx

                        // Dim 4 exterior strips around the crop box
                        if (tPx > 0f) {
                            drawRect(scrimColor, Offset.Zero, Size(size.width, tPx))
                        }
                        if (bPx < size.height) {
                            drawRect(scrimColor, Offset(0f, bPx), Size(size.width, size.height - bPx))
                        }
                        if (lPx > 0f && ch > 0f) {
                            drawRect(scrimColor, Offset(0f, tPx), Size(lPx, ch))
                        }
                        if (rPx < size.width && ch > 0f) {
                            drawRect(scrimColor, Offset(rPx, tPx), Size(size.width - rPx, ch))
                        }

                        // Rule-of-thirds grid inside crop window
                        val gridAlpha = if (isDraggingAny) 0.55f else 0.28f
                        val gridStroke = 1.dp.toPx()
                        drawLine(Color.White.copy(alpha = gridAlpha), Offset(lPx + cw / 3f, tPx), Offset(lPx + cw / 3f, bPx), gridStroke)
                        drawLine(Color.White.copy(alpha = gridAlpha), Offset(lPx + 2f * cw / 3f, tPx), Offset(lPx + 2f * cw / 3f, bPx), gridStroke)
                        drawLine(Color.White.copy(alpha = gridAlpha), Offset(lPx, tPx + ch / 3f), Offset(rPx, tPx + ch / 3f), gridStroke)
                        drawLine(Color.White.copy(alpha = gridAlpha), Offset(lPx, tPx + 2f * ch / 3f), Offset(rPx, tPx + 2f * ch / 3f), gridStroke)

                        // White crisp outline
                        drawRect(
                            color = Color.White.copy(alpha = 0.92f),
                            topLeft = Offset(lPx, tPx),
                            size = Size(cw, ch),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )

                        // Corner L-brackets
                        val arm = 16.dp.toPx().coerceAtMost(cw * 0.35f).coerceAtMost(ch * 0.35f)
                        val thick = 3.5.dp.toPx()
                        val bracketColor = Color.White
                        // NW
                        drawRect(bracketColor, Offset(lPx, tPx), Size(arm, thick))
                        drawRect(bracketColor, Offset(lPx, tPx), Size(thick, arm))
                        // NE
                        drawRect(bracketColor, Offset(rPx - arm, tPx), Size(arm, thick))
                        drawRect(bracketColor, Offset(rPx - thick, tPx), Size(thick, arm))
                        // SW
                        drawRect(bracketColor, Offset(lPx, bPx - thick), Size(arm, thick))
                        drawRect(bracketColor, Offset(lPx, bPx - arm), Size(thick, arm))
                        // SE
                        drawRect(bracketColor, Offset(rPx - arm, bPx - thick), Size(arm, thick))
                        drawRect(bracketColor, Offset(rPx - thick, bPx - arm), Size(thick, arm))

                        // Centered edge trim bars
                        val barLong = 24.dp.toPx().coerceAtMost(cw * 0.4f).coerceAtMost(ch * 0.4f)
                        val cx = lPx + cw / 2f
                        val cy = tPx + ch / 2f
                        drawRoundRect(bracketColor, Offset(cx - barLong / 2f, tPx), Size(barLong, thick), CornerRadius(thick))
                        drawRoundRect(bracketColor, Offset(cx - barLong / 2f, bPx - thick), Size(barLong, thick), CornerRadius(thick))
                        drawRoundRect(bracketColor, Offset(lPx, cy - barLong / 2f), Size(thick, barLong), CornerRadius(thick))
                        drawRoundRect(bracketColor, Offset(rPx - thick, cy - barLong / 2f), Size(thick, barLong), CornerRadius(thick))
                    }

                    // Single unified gesture detector mapping touch start unambiguously to a CropHandle enum
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .semantics { contentDescription = cropHandleCd }
                            .pointerInput(stageWpx, stageHpx) {
                                var activeHandle = CropHandle.MOVE
                                var startRect = NormalizedCropRect()
                                var accumX = 0f
                                var accumY = 0f
                                val hitCornerPx = 30.dp.toPx()
                                val hitEdgePx = 24.dp.toPx()

                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        startRect = latestCrop
                                        accumX = 0f
                                        accumY = 0f
                                        val lPx = startRect.left * stageWpx
                                        val tPx = startRect.top * stageHpx
                                        val rPx = startRect.right * stageWpx
                                        val bPx = startRect.bottom * stageHpx

                                        val nearLeft = abs(startOffset.x - lPx) <= hitCornerPx
                                        val nearRight = abs(startOffset.x - rPx) <= hitCornerPx
                                        val nearTop = abs(startOffset.y - tPx) <= hitCornerPx
                                        val nearBottom = abs(startOffset.y - bPx) <= hitCornerPx

                                        activeHandle = when {
                                            nearLeft && nearTop -> CropHandle.NW
                                            nearRight && nearTop -> CropHandle.NE
                                            nearLeft && nearBottom -> CropHandle.SW
                                            nearRight && nearBottom -> CropHandle.SE
                                            abs(startOffset.x - lPx) <= hitEdgePx && startOffset.y in tPx..bPx -> CropHandle.LEFT
                                            abs(startOffset.x - rPx) <= hitEdgePx && startOffset.y in tPx..bPx -> CropHandle.RIGHT
                                            abs(startOffset.y - tPx) <= hitEdgePx && startOffset.x in lPx..rPx -> CropHandle.TOP
                                            abs(startOffset.y - bPx) <= hitEdgePx && startOffset.x in lPx..rPx -> CropHandle.BOTTOM
                                            else -> CropHandle.MOVE
                                        }
                                        isDraggingAny = true
                                    },
                                    onDragEnd = { isDraggingAny = false },
                                    onDragCancel = { isDraggingAny = false },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        accumX += dragAmount.x
                                        accumY += dragAmount.y
                                        val updated = ImageBlockMath.applyCropDrag(
                                            handle = activeHandle,
                                            start = startRect,
                                            dxNorm = accumX / stageWpx,
                                            dyNorm = accumY / stageHpx,
                                        )
                                        onCropChange(updated)
                                    },
                                )
                            },
                    )
                }
            }
        }

        // Minimal Crop footer: non-destructive note + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.image_block_crop_footer_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
            Surface(
                onClick = { if (cropped) onResetCrop() },
                shape = RoundedCornerShape(8.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .height(34.dp)
                    .alpha(if (cropped) 1f else 0.4f)
                    .testTag("image_crop_reset_btn"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        tint = cs.onSurface,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.image_block_reset),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface,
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

    if (state.isCroppingImage && bitmap != null) {
        ImageCropStage(
            bitmap = bitmap,
            naturalAspect = naturalAspect,
            cropLeft = state.draftCropLeft,
            cropTop = state.draftCropTop,
            cropRight = state.draftCropRight,
            cropBottom = state.draftCropBottom,
            onCropChange = { rect ->
                state.setDraftCropLive(rect.left, rect.top, rect.right, rect.bottom)
            },
            onResetCrop = { state.resetDraftCrop() },
        )
        return
    }

    var dragHudText by remember { mutableStateOf<String?>(null) }

    val widthPct = state.imageWidthPct.coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT)
    val stretchY = state.imageStretchY.coerceIn(ImageBlockMath.MIN_STRETCH_Y, ImageBlockMath.MAX_STRETCH_Y)
    val stretched = ImageBlockMath.isStretched(stretchY)
    val cropped = ImageBlockMath.isCropped(
        state.imageCropLeft,
        state.imageCropTop,
        state.imageCropRight,
        state.imageCropBottom,
    )
    val cropNaturalAspect = ImageBlockMath.croppedNaturalAspect(
        naturalAspect = naturalAspect,
        cropLeft = state.imageCropLeft,
        cropTop = state.imageCropTop,
        cropRight = state.imageCropRight,
        cropBottom = state.imageCropBottom,
    )
    val displayAspect = ImageBlockMath.effectiveAspectRatio(cropNaturalAspect, stretchY)

    val latestWidthPct by rememberUpdatedState(widthPct)
    val latestStretchY by rememberUpdatedState(stretchY)
    val latestAlign by rememberUpdatedState(state.imageAlign)
    val latestCropAspect by rememberUpdatedState(cropNaturalAspect)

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
            // Single BoxWithConstraints drives true live readout, stage, handles, and L/C/R alignment state
            val budgets = rememberImageBlockBudgets()
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val outerMaxW = maxWidth
                val stageW = (outerMaxW - 28.dp).coerceAtLeast(120.dp)
                val trackWidthPx = with(density) { stageW.toPx() }.coerceAtLeast(120f)
                val latestTrackWidthPx by rememberUpdatedState(trackWidthPx)
                val frameWidthFraction = widthPct / 100f

                val (drawW, drawH) = ImageBlockMath.fitImageSize(
                    maxWidth = stageW,
                    maxHeight = budgets.editMaxHeight,
                    widthFraction = frameWidthFraction,
                    displayAspect = displayAspect,
                )
                val effectiveWidthPct = if (bitmap != null) {
                    ((drawW / stageW) * 100f).roundToInt().coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT)
                } else {
                    widthPct
                }
                val isNarrower = if (bitmap != null) drawW < stageW - 2.dp else widthPct < 100
                val latestEffectiveWidthPct by rememberUpdatedState(effectiveWidthPct)
                val latestIsNarrower by rememberUpdatedState(isNarrower)

                val frameAlignment = when {
                    !isNarrower -> Alignment.Center
                    state.imageAlign == ImageAlign.LEFT -> Alignment.CenterStart
                    state.imageAlign == ImageAlign.RIGHT -> Alignment.CenterEnd
                    else -> Alignment.Center
                }
                val showLeftEdge = !isNarrower || state.imageAlign == ImageAlign.CENTER || state.imageAlign == ImageAlign.RIGHT
                val showRightEdge = !isNarrower || state.imageAlign == ImageAlign.CENTER || state.imageAlign == ImageAlign.LEFT

                val currentFrameWidthPx = with(density) { drawW.toPx() }.coerceAtLeast(40f)
                val currentFrameHeightPx = with(density) { drawH.toPx() }.coerceAtLeast(40f)
                val latestFrameWidthPx by rememberUpdatedState(currentFrameWidthPx)
                val latestFrameHeightPx by rememberUpdatedState(currentFrameHeightPx)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Subtle hint + compact monochrome dimension readout showing TRUE visible size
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
                                text = ImageBlockMath.sizeReadoutLabel(effectiveWidthPct, stretchY),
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = frameAlignment,
                    ) {
                        Box(
                            modifier = Modifier.width(if (bitmap != null) drawW else stageW * frameWidthFraction),
                        ) {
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
                                    CroppedBitmapCanvas(
                                        bitmap = bitmap,
                                        cropLeft = state.imageCropLeft,
                                        cropTop = state.imageCropTop,
                                        cropRight = state.imageCropRight,
                                        cropBottom = state.imageCropBottom,
                                        modifier = Modifier
                                            .width(drawW)
                                            .height(drawH),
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

                            @Composable
                            fun CornerDot(
                                dirX: Float,
                                dirY: Float,
                                handleModifier: Modifier,
                            ) {
                                var handleRootOrigin by remember { mutableStateOf(Offset.Zero) }
                                val latestRootOrigin by rememberUpdatedState(handleRootOrigin)
                                var startFingerRoot by remember { mutableStateOf(Offset.Zero) }
                                var startW by remember { mutableFloatStateOf(0f) }
                                var startH by remember { mutableFloatStateOf(0f) }
                                var startPct by remember { mutableStateOf(100) }
                                var active by remember { mutableStateOf(false) }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = handleModifier
                                        .size(32.dp)
                                        .onGloballyPositioned { handleRootOrigin = it.positionInRoot() }
                                        .semantics { contentDescription = cornerHandleCd }
                                        .pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { startLocal ->
                                                    active = true
                                                    startFingerRoot = latestRootOrigin + startLocal
                                                    startPct = latestEffectiveWidthPct
                                                    startW = latestFrameWidthPx
                                                    startH = latestFrameHeightPx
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
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val currentRoot = latestRootOrigin + change.position
                                                    val totalDx = currentRoot.x - startFingerRoot.x
                                                    val totalDy = currentRoot.y - startFingerRoot.y
                                                    val sym = if (!latestIsNarrower || latestAlign == ImageAlign.CENTER) 2f else 1f
                                                    val dx = totalDx * dirX * sym
                                                    val dy = totalDy * dirY
                                                    val deltaWFromY = dy * (startW / max(startH, 40f))
                                                    val deltaPxW = if (abs(dx) >= abs(deltaWFromY)) dx else deltaWFromY
                                                    val nextPct = ImageBlockMath.snapWidthPct(
                                                        startPct + (deltaPxW / latestTrackWidthPx) * 100f,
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

                            @Composable
                            fun VerticalEdgePill(
                                dirY: Float,
                                handleModifier: Modifier,
                            ) {
                                var handleRootOrigin by remember { mutableStateOf(Offset.Zero) }
                                val latestRootOrigin by rememberUpdatedState(handleRootOrigin)
                                var startFingerRoot by remember { mutableStateOf(Offset.Zero) }
                                var startH by remember { mutableFloatStateOf(0f) }
                                var active by remember { mutableStateOf(false) }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = handleModifier
                                        .width(56.dp)
                                        .height(28.dp)
                                        .onGloballyPositioned { handleRootOrigin = it.positionInRoot() }
                                        .semantics { contentDescription = edgeHandleCd }
                                        .pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { startLocal ->
                                                    active = true
                                                    startFingerRoot = latestRootOrigin + startLocal
                                                    startH = latestFrameHeightPx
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
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val currentRoot = latestRootOrigin + change.position
                                                    val totalDy = currentRoot.y - startFingerRoot.y
                                                    val nextStretch = ImageBlockMath.stretchHeightForEdgeDrag(
                                                        startHeightPx = startH,
                                                        signedDeltaPx = totalDy * dirY,
                                                        currentWidthPx = latestFrameWidthPx,
                                                        naturalAspect = latestCropAspect,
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

                            @Composable
                            fun HorizontalEdgePill(
                                dirX: Float,
                                handleModifier: Modifier,
                            ) {
                                var handleRootOrigin by remember { mutableStateOf(Offset.Zero) }
                                val latestRootOrigin by rememberUpdatedState(handleRootOrigin)
                                var startFingerRoot by remember { mutableStateOf(Offset.Zero) }
                                var startPct by remember { mutableStateOf(100) }
                                var startH by remember { mutableFloatStateOf(0f) }
                                var active by remember { mutableStateOf(false) }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = handleModifier
                                        .width(28.dp)
                                        .height(52.dp)
                                        .onGloballyPositioned { handleRootOrigin = it.positionInRoot() }
                                        .semantics { contentDescription = edgeHandleCd }
                                        .pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { startLocal ->
                                                    active = true
                                                    startFingerRoot = latestRootOrigin + startLocal
                                                    startPct = latestEffectiveWidthPct
                                                    startH = latestFrameHeightPx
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
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val currentRoot = latestRootOrigin + change.position
                                                    val totalDx = currentRoot.x - startFingerRoot.x
                                                    val (nextPct, nextStretch) = ImageBlockMath.stretchWidthForEdgeDrag(
                                                        startWidthPct = startPct,
                                                        startHeightPx = startH,
                                                        signedDeltaPx = totalDx * dirX,
                                                        trackWidthPx = latestTrackWidthPx,
                                                        naturalAspect = latestCropAspect,
                                                        symmetric = !latestIsNarrower || latestAlign == ImageAlign.CENTER,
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

                    // Stretch ratio chips (Orig / 1:1 / 4:3 / 16:9 / 3:2) + Left / Center / Right alignment buttons
                    val activeRatioKey = ImageBlockMath.activeStretchRatioKey(displayAspect, stretchY)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.image_block_ratio_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                modifier = Modifier.padding(end = 2.dp),
                            )
                            ImageBlockMath.STRETCH_RATIO_PRESETS.forEach { preset ->
                                val active = activeRatioKey == preset.key
                                Surface(
                                    onClick = {
                                        val nextStretch = ImageBlockMath.stretchForRatioPreset(cropNaturalAspect, preset.ratio)
                                        state.recordImageGestureStart()
                                        state.setImageStretchLive(nextStretch)
                                    },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (active) cs.primaryContainer else cs.surfaceVariant,
                                    border = BorderStroke(1.dp, if (active) cs.primary else Color.Transparent),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("image_ratio_${preset.key}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                    ) {
                                        Text(
                                            text = if (preset.key == "orig") stringResource(R.string.image_block_ratio_orig) else preset.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.padding(start = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val alignEnabled = isNarrower
                            listOf(
                                Triple(ImageAlign.LEFT, Icons.AutoMirrored.Outlined.FormatAlignLeft, R.string.cd_image_align_left),
                                Triple(ImageAlign.CENTER, Icons.Outlined.FormatAlignCenter, R.string.cd_image_align_center),
                                Triple(ImageAlign.RIGHT, Icons.AutoMirrored.Outlined.FormatAlignRight, R.string.cd_image_align_right),
                            ).forEach { (alignOption, icon, cdRes) ->
                                val active = alignEnabled && state.imageAlign == alignOption
                                Surface(
                                    onClick = { if (alignEnabled) state.updateImageAlign(alignOption) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (active) cs.primaryContainer else cs.surfaceVariant,
                                    border = BorderStroke(1.dp, if (active) cs.primary else Color.Transparent),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .alpha(if (alignEnabled) 1f else 0.4f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = stringResource(cdRes),
                                            tint = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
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

            // Monochrome action toolbar: Crop, Reset, Replace, Remove
            val canReset = stretched || cropped
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { if (bitmap != null) state.enterCropMode() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (cropped) cs.primaryContainer else cs.surfaceVariant,
                        border = BorderStroke(1.dp, if (cropped) cs.primary else Color.Transparent),
                        modifier = Modifier
                            .height(34.dp)
                            .alpha(if (bitmap != null) 1f else 0.4f)
                            .testTag("image_block_crop_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Crop,
                                contentDescription = null,
                                tint = if (cropped) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.image_block_crop),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (cropped) cs.onPrimaryContainer else cs.onSurface,
                            )
                        }
                    }

                    Surface(
                        onClick = { if (canReset) state.resetImageStretchAndCrop() },
                        shape = RoundedCornerShape(8.dp),
                        color = if (canReset) cs.primaryContainer else cs.surfaceVariant,
                        border = BorderStroke(1.dp, if (canReset) cs.primary else Color.Transparent),
                        modifier = Modifier
                            .height(34.dp)
                            .alpha(if (canReset) 1f else 0.4f)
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
                                tint = if (canReset) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.image_block_reset),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (canReset) cs.onPrimaryContainer else cs.onSurfaceVariant,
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
