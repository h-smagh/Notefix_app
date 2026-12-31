package com.example.notefix.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.SourceSerifMathFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal data class GlyphMorphPair(
    val rawLatex: String,
    val cleanUnicode: String,
)

internal object LoadingMorphMath {
    const val MIN_DISPLAY_DURATION_MS = 1440L
    const val REDUCED_MOTION_DURATION_MS = 320L
    const val EXIT_FADE_DURATION_MS = 340

    private const val CARD_ENTRY_START_MS = 0L
    private const val CARD_ENTRY_DURATION_MS = 260L

    private const val FIRST_SLOT_START_MS = 240L
    private const val SLOT_STAGGER_MS = 150L
    private const val SLOT_DURATION_MS = 420L

    private const val CAPTION_FLIP_START_MS = 640L
    private const val CAPTION_FLIP_DURATION_MS = 320L

    private const val WORDMARK_START_MS = 380L
    private const val WORDMARK_DURATION_MS = 460L

    private const val TAGLINE_START_MS = 540L
    private const val TAGLINE_DURATION_MS = 440L

    private const val BAR_START_MS = 90L
    private const val BAR_HOLD_DURATION_MS = 1180L
    private const val BAR_HOLD_FRACTION = 0.92f

    val DefaultGlyphPairs = listOf(
        GlyphMorphPair(rawLatex = "\\alpha", cleanUnicode = "α"),
        GlyphMorphPair(rawLatex = "\\sum", cleanUnicode = "∑"),
        GlyphMorphPair(rawLatex = "\\int", cleanUnicode = "∫"),
    )

    fun normalizedProgress(elapsedMs: Long, startMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L) return if (elapsedMs >= startMs) 1f else 0f
        return ((elapsedMs - startMs).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun easeOutCubic(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        val inv = 1f - c
        return 1f - inv * inv * inv
    }

    /**
     * Gentle editorial overshoot curve: crisp landing with a restrained settle (~2.2%).
     */
    fun easeOutBackSubtle(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        val c1 = 0.72f
        val c3 = c1 + 1f
        val x = c - 1f
        return (1f + c3 * x * x * x + c1 * x * x).coerceIn(0f, 1.06f)
    }

    fun cardEntryProgress(elapsedMs: Long): Float =
        easeOutCubic(normalizedProgress(elapsedMs, CARD_ENTRY_START_MS, CARD_ENTRY_DURATION_MS))

    fun slotMorphProgress(elapsedMs: Long, slotIndex: Int): Float {
        val startMs = FIRST_SLOT_START_MS + slotIndex.coerceAtLeast(0) * SLOT_STAGGER_MS
        return easeOutCubic(normalizedProgress(elapsedMs, startMs, SLOT_DURATION_MS))
    }

    fun slotSettleScaleProgress(elapsedMs: Long, slotIndex: Int): Float {
        val startMs = FIRST_SLOT_START_MS + slotIndex.coerceAtLeast(0) * SLOT_STAGGER_MS
        return easeOutBackSubtle(normalizedProgress(elapsedMs, startMs, SLOT_DURATION_MS))
    }

    fun resolvedGlyphCount(elapsedMs: Long, totalSlots: Int = DefaultGlyphPairs.size): Int {
        var count = 0
        for (i in 0 until totalSlots) {
            if (slotMorphProgress(elapsedMs, i) >= 0.72f) count++
        }
        return count
    }

    fun captionMorphProgress(elapsedMs: Long): Float =
        easeOutCubic(normalizedProgress(elapsedMs, CAPTION_FLIP_START_MS, CAPTION_FLIP_DURATION_MS))

    fun wordmarkProgress(elapsedMs: Long): Float =
        easeOutCubic(normalizedProgress(elapsedMs, WORDMARK_START_MS, WORDMARK_DURATION_MS))

    fun taglineProgress(elapsedMs: Long): Float =
        easeOutCubic(normalizedProgress(elapsedMs, TAGLINE_START_MS, TAGLINE_DURATION_MS))

    fun barProgress(elapsedMs: Long, isReady: Boolean): Float {
        val raw = easeOutCubic(normalizedProgress(elapsedMs, BAR_START_MS, BAR_HOLD_DURATION_MS))
        if (!isReady) {
            return raw * BAR_HOLD_FRACTION
        }
        val finish = easeOutCubic(
            normalizedProgress(
                elapsedMs = elapsedMs,
                startMs = BAR_START_MS + BAR_HOLD_DURATION_MS,
                durationMs = 170L,
            ),
        )
        return (raw * BAR_HOLD_FRACTION + (1f - raw * BAR_HOLD_FRACTION) * finish).coerceIn(0f, 1f)
    }

    fun barHoldPulseAlpha(elapsedMs: Long, isReady: Boolean): Float {
        if (isReady || elapsedMs < BAR_START_MS + BAR_HOLD_DURATION_MS) return 1f
        val phase = ((elapsedMs - (BAR_START_MS + BAR_HOLD_DURATION_MS)).toFloat() / 900f) * (2f * PI.toFloat())
        return 0.72f + 0.28f * ((sin(phase) + 1f) * 0.5f)
    }

    fun shouldDismiss(
        elapsedMs: Long,
        isReady: Boolean,
        reducedMotion: Boolean,
    ): Boolean {
        val requiredMs = if (reducedMotion) REDUCED_MOTION_DURATION_MS else MIN_DISPLAY_DURATION_MS
        return isReady && elapsedMs >= requiredMs
    }
}

private val EditorialEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Editorial stationery cold-launch screen for NoteFix.
 *
 * Shows a monochrome specimen card where raw LaTeX tokens (`\alpha`, `\sum`, `\int`)
 * morph cleanly into typeset Unicode math (`α`, `∑`, `∫`) above the app logo and wordmark.
 */
@Composable
fun NoteFixLoadingScreen(
    isReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isAnimatorReducedMotionEnabled(context) }
    val latestIsReady by rememberUpdatedState(isReady)
    val latestOnFinished by rememberUpdatedState(onFinished)
    var hasFinished by remember { mutableStateOf(false) }
    var elapsedMs by remember {
        mutableLongStateOf(
            if (reducedMotion) LoadingMorphMath.MIN_DISPLAY_DURATION_MS else 0L,
        )
    }

    LaunchedEffect(reducedMotion) {
        val startNanos = withFrameNanos { it }
        if (reducedMotion) {
            elapsedMs = LoadingMorphMath.MIN_DISPLAY_DURATION_MS
            var reducedElapsed = 0L
            while (!LoadingMorphMath.shouldDismiss(reducedElapsed, latestIsReady, reducedMotion = true)) {
                val frameNanos = withFrameNanos { it }
                reducedElapsed = ((frameNanos - startNanos) / 1_000_000L).coerceAtLeast(0L)
            }
            if (!hasFinished) {
                hasFinished = true
                latestOnFinished()
            }
            return@LaunchedEffect
        }

        val initialElapsed = elapsedMs
        while (true) {
            val frameNanos = withFrameNanos { it }
            val currentElapsed = initialElapsed + ((frameNanos - startNanos) / 1_000_000L).coerceAtLeast(0L)
            elapsedMs = currentElapsed
            if (LoadingMorphMath.shouldDismiss(currentElapsed, latestIsReady, reducedMotion = false)) {
                if (!hasFinished) {
                    hasFinished = true
                    latestOnFinished()
                }
                break
            }
        }
    }

    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val isDark = cs.background.luminance() < 0.5f
    val loadingCd = stringResource(R.string.loading_cd)
    val pairs = LoadingMorphMath.DefaultGlyphPairs

    val cardProgress = if (reducedMotion) 1f else LoadingMorphMath.cardEntryProgress(elapsedMs)
    val captionProgress = if (reducedMotion) 1f else LoadingMorphMath.captionMorphProgress(elapsedMs)
    val wordmarkProgress = if (reducedMotion) 1f else LoadingMorphMath.wordmarkProgress(elapsedMs)
    val taglineProgress = if (reducedMotion) 1f else LoadingMorphMath.taglineProgress(elapsedMs)
    val barProgress = if (reducedMotion) 1f else LoadingMorphMath.barProgress(elapsedMs, isReady)
    val barPulseAlpha = if (reducedMotion) 1f else LoadingMorphMath.barHoldPulseAlpha(elapsedMs, isReady)
    val resolvedCount = if (reducedMotion) pairs.size else LoadingMorphMath.resolvedGlyphCount(elapsedMs, pairs.size)

    val density = LocalDensity.current
    val cardLiftPx = with(density) { 12.dp.toPx() }
    val wordmarkLiftPx = with(density) { 10.dp.toPx() }
    val taglineLiftPx = with(density) { 8.dp.toPx() }
    val captionDriftPx = with(density) { 4.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.bgTop, colors.bgBottom),
                ),
            )
            // Block taps from passing through to the live screen underneath while fading out.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .semantics {
                contentDescription = loadingCd
                liveRegion = LiveRegionMode.Polite
            }
            .testTag("app_loading_screen"),
        contentAlignment = Alignment.Center,
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 460.dp
        val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
        val metrics = remember(isLandscape, isCompactHeight, isTablet) {
            resolveLoadingMetrics(
                isLandscape = isLandscape,
                isCompactHeight = isCompactHeight,
                isTablet = isTablet,
            )
        }

        StationeryRuledBackdrop(
            lineColor = cs.onSurface.copy(alpha = if (isDark) 0.045f else 0.04f),
            lineSpacing = metrics.ruledSpacing,
            modifier = Modifier.fillMaxSize(),
        )

        if (isLandscape) {
            // Horizontal editorial lockup for landscape phones and tablets.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = metrics.outerHorizontalPadding, vertical = metrics.outerVerticalPadding)
                    .clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                BrandLockupBlock(
                    metrics = metrics,
                    wordmarkProgress = wordmarkProgress,
                    taglineProgress = taglineProgress,
                    barProgress = barProgress,
                    barPulseAlpha = barPulseAlpha,
                    wordmarkLiftPx = wordmarkLiftPx,
                    taglineLiftPx = taglineLiftPx,
                    horizontalAlignment = Alignment.Start,
                )

                Spacer(modifier = Modifier.width(metrics.splitGap))

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(metrics.splitDividerHeight)
                        .graphicsLayer { alpha = cardProgress * 0.85f }
                        .background(colors.borderSubtle),
                )

                Spacer(modifier = Modifier.width(metrics.splitGap))

                SpecimenMorphCard(
                    pairs = pairs,
                    metrics = metrics,
                    elapsedMs = elapsedMs,
                    reducedMotion = reducedMotion,
                    isDark = isDark,
                    cardProgress = cardProgress,
                    captionProgress = captionProgress,
                    resolvedCount = resolvedCount,
                    cardLiftPx = cardLiftPx,
                    captionDriftPx = captionDriftPx,
                    modifier = Modifier
                        .widthIn(max = metrics.cardMaxWidth)
                        .weight(1f, fill = false),
                )
            }
        } else {
            // Vertical editorial stack for portrait phones, tablets, and narrow split-screen.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = metrics.outerHorizontalPadding, vertical = metrics.outerVerticalPadding)
                    .clearAndSetSemantics {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SpecimenMorphCard(
                    pairs = pairs,
                    metrics = metrics,
                    elapsedMs = elapsedMs,
                    reducedMotion = reducedMotion,
                    isDark = isDark,
                    cardProgress = cardProgress,
                    captionProgress = captionProgress,
                    resolvedCount = resolvedCount,
                    cardLiftPx = cardLiftPx,
                    captionDriftPx = captionDriftPx,
                    modifier = Modifier
                        .widthIn(max = metrics.cardMaxWidth)
                        .fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(metrics.cardToBrandGap))

                BrandLockupBlock(
                    metrics = metrics,
                    wordmarkProgress = wordmarkProgress,
                    taglineProgress = taglineProgress,
                    barProgress = barProgress,
                    barPulseAlpha = barPulseAlpha,
                    wordmarkLiftPx = wordmarkLiftPx,
                    taglineLiftPx = taglineLiftPx,
                    horizontalAlignment = Alignment.CenterHorizontally,
                )
            }
        }
    }
}

private data class LoadingScreenMetrics(
    val outerHorizontalPadding: Dp,
    val outerVerticalPadding: Dp,
    val ruledSpacing: Dp,
    val cardMaxWidth: Dp,
    val cardCornerRadius: Dp,
    val cardHeaderVerticalPadding: Dp,
    val morphRowHeight: Dp,
    val slotDividerHeight: Dp,
    val rawFontSize: TextUnit,
    val cleanFontSize: TextUnit,
    val cleanLineHeight: TextUnit,
    val underlineWidth: Dp,
    val underlineBottomPadding: Dp,
    val cardToBrandGap: Dp,
    val splitGap: Dp,
    val splitDividerHeight: Dp,
    val logoSize: Dp,
    val logoCornerRadius: Dp,
    val logoWordmarkGap: Dp,
    val wordmarkFontSize: TextUnit,
    val wordmarkToTaglineGap: Dp,
    val taglineFontSize: TextUnit,
    val taglineToBarGap: Dp,
    val barWidth: Dp,
)

private fun resolveLoadingMetrics(
    isLandscape: Boolean,
    isCompactHeight: Boolean,
    isTablet: Boolean,
): LoadingScreenMetrics = when {
    isTablet && isLandscape -> LoadingScreenMetrics(
        outerHorizontalPadding = 48.dp,
        outerVerticalPadding = 24.dp,
        ruledSpacing = 40.dp,
        cardMaxWidth = 376.dp,
        cardCornerRadius = 24.dp,
        cardHeaderVerticalPadding = 12.dp,
        morphRowHeight = 124.dp,
        slotDividerHeight = 56.dp,
        rawFontSize = 13.5.sp,
        cleanFontSize = 42.sp,
        cleanLineHeight = 46.sp,
        underlineWidth = 32.dp,
        underlineBottomPadding = 16.dp,
        cardToBrandGap = 32.dp,
        splitGap = 44.dp,
        splitDividerHeight = 116.dp,
        logoSize = 46.dp,
        logoCornerRadius = 12.dp,
        logoWordmarkGap = 13.dp,
        wordmarkFontSize = 33.sp,
        wordmarkToTaglineGap = 8.dp,
        taglineFontSize = 14.5.sp,
        taglineToBarGap = 24.dp,
        barWidth = 124.dp,
    )
    isTablet -> LoadingScreenMetrics(
        outerHorizontalPadding = 36.dp,
        outerVerticalPadding = 28.dp,
        ruledSpacing = 40.dp,
        cardMaxWidth = 376.dp,
        cardCornerRadius = 24.dp,
        cardHeaderVerticalPadding = 12.dp,
        morphRowHeight = 126.dp,
        slotDividerHeight = 56.dp,
        rawFontSize = 13.5.sp,
        cleanFontSize = 44.sp,
        cleanLineHeight = 48.sp,
        underlineWidth = 32.dp,
        underlineBottomPadding = 16.dp,
        cardToBrandGap = 34.dp,
        splitGap = 40.dp,
        splitDividerHeight = 116.dp,
        logoSize = 46.dp,
        logoCornerRadius = 12.dp,
        logoWordmarkGap = 13.dp,
        wordmarkFontSize = 33.sp,
        wordmarkToTaglineGap = 9.dp,
        taglineFontSize = 14.5.sp,
        taglineToBarGap = 28.dp,
        barWidth = 132.dp,
    )
    isLandscape -> LoadingScreenMetrics(
        outerHorizontalPadding = 32.dp,
        outerVerticalPadding = 16.dp,
        ruledSpacing = 32.dp,
        cardMaxWidth = 320.dp,
        cardCornerRadius = 20.dp,
        cardHeaderVerticalPadding = 9.dp,
        morphRowHeight = 92.dp,
        slotDividerHeight = 44.dp,
        rawFontSize = 12.sp,
        cleanFontSize = 33.sp,
        cleanLineHeight = 37.sp,
        underlineWidth = 26.dp,
        underlineBottomPadding = 12.dp,
        cardToBrandGap = 24.dp,
        splitGap = 30.dp,
        splitDividerHeight = 96.dp,
        logoSize = 38.dp,
        logoCornerRadius = 10.dp,
        logoWordmarkGap = 11.dp,
        wordmarkFontSize = 27.sp,
        wordmarkToTaglineGap = 6.dp,
        taglineFontSize = 12.5.sp,
        taglineToBarGap = 18.dp,
        barWidth = 104.dp,
    )
    isCompactHeight -> LoadingScreenMetrics(
        outerHorizontalPadding = 24.dp,
        outerVerticalPadding = 14.dp,
        ruledSpacing = 30.dp,
        cardMaxWidth = 296.dp,
        cardCornerRadius = 18.dp,
        cardHeaderVerticalPadding = 8.dp,
        morphRowHeight = 82.dp,
        slotDividerHeight = 40.dp,
        rawFontSize = 11.5.sp,
        cleanFontSize = 30.sp,
        cleanLineHeight = 34.sp,
        underlineWidth = 24.dp,
        underlineBottomPadding = 10.dp,
        cardToBrandGap = 16.dp,
        splitGap = 24.dp,
        splitDividerHeight = 88.dp,
        logoSize = 32.dp,
        logoCornerRadius = 8.dp,
        logoWordmarkGap = 9.dp,
        wordmarkFontSize = 24.sp,
        wordmarkToTaglineGap = 5.dp,
        taglineFontSize = 12.sp,
        taglineToBarGap = 14.dp,
        barWidth = 92.dp,
    )
    else -> LoadingScreenMetrics(
        outerHorizontalPadding = 28.dp,
        outerVerticalPadding = 20.dp,
        ruledSpacing = 36.dp,
        cardMaxWidth = 312.dp,
        cardCornerRadius = 22.dp,
        cardHeaderVerticalPadding = 10.dp,
        morphRowHeight = 104.dp,
        slotDividerHeight = 48.dp,
        rawFontSize = 12.5.sp,
        cleanFontSize = 36.sp,
        cleanLineHeight = 40.sp,
        underlineWidth = 28.dp,
        underlineBottomPadding = 14.dp,
        cardToBrandGap = 28.dp,
        splitGap = 32.dp,
        splitDividerHeight = 96.dp,
        logoSize = 38.dp,
        logoCornerRadius = 10.dp,
        logoWordmarkGap = 11.dp,
        wordmarkFontSize = 28.sp,
        wordmarkToTaglineGap = 7.dp,
        taglineFontSize = 13.sp,
        taglineToBarGap = 24.dp,
        barWidth = 104.dp,
    )
}

@Composable
private fun SpecimenMorphCard(
    pairs: List<GlyphMorphPair>,
    metrics: LoadingScreenMetrics,
    elapsedMs: Long,
    reducedMotion: Boolean,
    isDark: Boolean,
    cardProgress: Float,
    captionProgress: Float,
    resolvedCount: Int,
    cardLiftPx: Float,
    captionDriftPx: Float,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val cardShape = RoundedCornerShape(metrics.cardCornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = cardProgress
                val s = 0.96f + 0.04f * cardProgress
                scaleX = s
                scaleY = s
                translationY = (1f - cardProgress) * cardLiftPx
            }
            .then(
                if (isDark) {
                    Modifier
                } else {
                    Modifier.shadow(
                        elevation = 14.dp,
                        shape = cardShape,
                        ambientColor = cs.onSurface.copy(alpha = 0.07f),
                        spotColor = cs.onSurface.copy(alpha = 0.09f),
                    )
                },
            )
            .clip(cardShape)
            .background(cs.surface)
            .border(width = 1.dp, color = cs.outline, shape = cardShape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Micro-header: status dot + RAW LATEX -> CLEAN UNICODE + resolved counter.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.headerSurface)
                    .padding(horizontal = 16.dp, vertical = metrics.cardHeaderVerticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val dotColor = lerp(
                        colors.textMuted.copy(alpha = 0.45f),
                        cs.primary,
                        captionProgress,
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )

                    Box(contentAlignment = Alignment.CenterStart) {
                        Text(
                            text = stringResource(R.string.loading_state_raw),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.graphicsLayer {
                                alpha = (1f - captionProgress * 1.4f).coerceIn(0f, 1f)
                                translationY = -captionProgress * captionDriftPx
                            },
                        )
                        Text(
                            text = stringResource(R.string.loading_state_clean),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.graphicsLayer {
                                val cleanAlpha = ((captionProgress - 0.25f) / 0.75f).coerceIn(0f, 1f)
                                alpha = cleanAlpha
                                translationY = (1f - cleanAlpha) * captionDriftPx
                            },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.loading_counter, resolvedCount, pairs.size),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp,
                    ),
                    color = if (resolvedCount == pairs.size) cs.onSurface else colors.textMuted,
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = colors.borderSubtle,
            )

            // Three staggered morph slots.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.morphRowHeight)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pairs.forEachIndexed { index, pair ->
                    val morph = if (reducedMotion) {
                        1f
                    } else {
                        LoadingMorphMath.slotMorphProgress(elapsedMs, index)
                    }
                    val settle = if (reducedMotion) {
                        1f
                    } else {
                        LoadingMorphMath.slotSettleScaleProgress(elapsedMs, index)
                    }

                    GlyphMorphSlot(
                        pair = pair,
                        morphProgress = morph,
                        settleProgress = settle,
                        metrics = metrics,
                        modifier = Modifier.weight(1f),
                    )

                    if (index < pairs.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(metrics.slotDividerHeight)
                                .background(colors.borderSubtle),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandLockupBlock(
    metrics: LoadingScreenMetrics,
    wordmarkProgress: Float,
    taglineProgress: Float,
    barProgress: Float,
    barPulseAlpha: Float,
    wordmarkLiftPx: Float,
    taglineLiftPx: Float,
    horizontalAlignment: Alignment.Horizontal,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val trackColor = cs.outlineVariant
    val fillColor = cs.primary

    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
    ) {
        // App logo + wordmark lockup mirroring NoteFixTopBar (without version badge).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(metrics.logoWordmarkGap),
            modifier = Modifier.graphicsLayer {
                alpha = wordmarkProgress
                translationY = (1f - wordmarkProgress) * wordmarkLiftPx
            },
        ) {
            Surface(
                modifier = Modifier
                    .size(metrics.logoSize)
                    .graphicsLayer {
                        val logoScale = 0.86f + 0.14f * wordmarkProgress
                        scaleX = logoScale
                        scaleY = logoScale
                    },
                shape = RoundedCornerShape(metrics.logoCornerRadius),
                color = cs.surfaceVariant,
                border = BorderStroke(1.dp, cs.outline),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_notefix_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(metrics.logoCornerRadius)),
                )
            }
            Text(
                text = "NoteFix",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = metrics.wordmarkFontSize,
                    letterSpacing = (-0.65).sp,
                ),
                color = cs.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(metrics.wordmarkToTaglineGap))

        Text(
            text = stringResource(R.string.loading_tagline),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = metrics.taglineFontSize,
                letterSpacing = 0.1.sp,
            ),
            color = cs.onSurfaceVariant,
            modifier = Modifier.graphicsLayer {
                alpha = taglineProgress
                translationY = (1f - taglineProgress) * taglineLiftPx
            },
        )

        Spacer(modifier = Modifier.height(metrics.taglineToBarGap))

        // Whisper-thin editorial ink progress rule.
        Canvas(
            modifier = Modifier
                .width(metrics.barWidth)
                .height(2.5.dp)
                .graphicsLayer {
                    alpha = EditorialEase.transform(taglineProgress) * barPulseAlpha
                },
        ) {
            val r = size.height / 2f
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(r, r),
            )
            val fillW = (size.width * barProgress.coerceIn(0f, 1f))
            if (fillW > 0.5f) {
                drawRoundRect(
                    color = fillColor,
                    size = Size(width = fillW, height = size.height),
                    cornerRadius = CornerRadius(r, r),
                )
            }
        }
    }
}

@Composable
private fun GlyphMorphSlot(
    pair: GlyphMorphPair,
    morphProgress: Float,
    settleProgress: Float,
    metrics: LoadingScreenMetrics,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val density = LocalDensity.current
    val rawDriftPx = with(density) { 10.dp.toPx() }
    val cleanRisePx = with(density) { 11.dp.toPx() }

    val rawAlpha = (1f - morphProgress * 1.65f).coerceIn(0f, 1f)
    val cleanAlpha = ((morphProgress - 0.18f) / 0.72f).coerceIn(0f, 1f)
    val underlineProgress = ((morphProgress - 0.1f) / 0.85f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Raw monospace LaTeX chip dissolving upward.
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = rawAlpha
                    val s = 1f - 0.16f * morphProgress
                    scaleX = s
                    scaleY = s
                    translationY = -rawDriftPx * morphProgress
                }
                .clip(RoundedCornerShape(8.dp))
                .background(colors.codeBg)
                .border(
                    width = 1.dp,
                    color = colors.borderSubtle,
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = pair.rawLatex,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = metrics.rawFontSize,
                    letterSpacing = (-0.2).sp,
                ),
                color = colors.textMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }

        // Typeset Unicode glyph settling into exact center.
        Text(
            text = pair.cleanUnicode,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = SourceSerifMathFamily,
                fontWeight = FontWeight.Normal,
                fontSize = metrics.cleanFontSize,
                lineHeight = metrics.cleanLineHeight,
            ),
            color = cs.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer {
                alpha = cleanAlpha
                val s = 0.78f + 0.22f * settleProgress
                scaleX = s
                scaleY = s
                translationY = (1f - settleProgress) * cleanRisePx
            },
        )

        // Delicate ink-rule stroke beneath the resolved glyph.
        val strokeColor = cs.primary.copy(alpha = 0.22f + 0.52f * underlineProgress)
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = metrics.underlineBottomPadding)
                .width(metrics.underlineWidth)
                .height(1.5.dp),
        ) {
            val w = size.width * underlineProgress
            if (w > 0.5f) {
                val startX = (size.width - w) / 2f
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(startX, 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                )
            }
        }
    }
}

/**
 * Quiet stationery notebook hairlines radiating softly from the vertical center.
 */
@Composable
private fun StationeryRuledBackdrop(
    lineColor: Color,
    lineSpacing: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val lineSpacingPx = with(LocalDensity.current) { lineSpacing.toPx() }
    val strokeWidthPx = with(LocalDensity.current) { 1.dp.toPx() }

    Canvas(modifier = modifier) {
        if (size.height <= 0f || lineSpacingPx <= 0f) return@Canvas
        val centerY = size.height / 2f
        val maxDistance = size.height * 0.48f
        val halfCount = (maxDistance / lineSpacingPx).toInt() + 1

        for (i in -halfCount..halfCount) {
            val y = centerY + i * lineSpacingPx
            val distRatio = (abs(y - centerY) / maxDistance).coerceIn(0f, 1f)
            val edgeFade = (1f - distRatio * distRatio).coerceIn(0f, 1f)
            if (edgeFade <= 0.02f) continue
            drawLine(
                color = lineColor.copy(alpha = lineColor.alpha * edgeFade),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokeWidthPx,
            )
        }
    }
}

private fun isAnimatorReducedMotionEnabled(context: Context): Boolean {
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
