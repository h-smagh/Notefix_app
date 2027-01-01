package com.example.notefix.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.DocumentsContract
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.notefix.engine.ImageAlign
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.NoteBlock
import com.example.notefix.engine.parseTableCellLine
import com.example.notefix.engine.splitSpansIntoLines
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * Renders structured NoteFix blocks cleanly to multi-page vector PDF documents,
 * high-resolution Long PNG images, Paged PNG Card decks, and live preview bitmaps
 * using the bundled Inter, Lora, Source Serif 4, and JetBrains Mono typefaces.
 */
object NoteExporter {

    private const val PDF_MARGIN_H = 40f
    private const val PDF_MARGIN_TOP = 42f
    private const val PDF_MARGIN_BOTTOM = 42f
    private const val STUDY_MARGIN_RATIO = 0.28f

    private const val BASE_IMAGE_WIDTH = 1200
    const val LONG_PNG_EXPORT_WIDTH = 2400
    const val PNG_CARD_EXPORT_WIDTH = 2160
    const val PREVIEW_RENDER_WIDTH = 1440
    const val MAX_LONG_PNG_HEIGHT = 12000

    private const val IMAGE_PADDING_H = 68f
    private const val IMAGE_PADDING_V = 66f
    private const val IMAGE_SCALE = 1.9f
    private const val MAX_IMAGE_HEIGHT = 8200
    private const val TEXT_PAINT_FLAGS =
        Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG

    private val CITATION_REGEX = Regex(" ?\\[\\d+(?:\\s*[,–-]\\s*\\d+)*\\]")

    data class PaperPalette(
        val bg: Int,
        val marginBandBg: Int?,
        val marginDivider: Int?,
        val marginCueLine: Int?,
        val marginDotColor: Int? = null,
        val marginLabel: String? = null,
        val dotGridColor: Int?,
        val accentBar: Int,
        val cardBg: Int,
        val headerBg: Int,
        val zebraBg: Int,
        val mathBg: Int,
        val codeBg: Int,
        val border: Int,
        val borderSubtle: Int,
        val textPrimary: Int,
        val textBody: Int,
        val textMuted: Int,
        val boldColor: Int = textPrimary,
        val editorialMode: Boolean = false,
    ) {
        val hasMarginColumn: Boolean
            get() = marginBandBg != null || marginDivider != null
    }

    fun paletteFor(style: ExportPaperStyle): PaperPalette = when (style) {
        ExportPaperStyle.IVORY -> PaperPalette(
            bg = Color.parseColor("#FAF7F0"),
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            marginDotColor = null,
            marginLabel = null,
            dotGridColor = null,
            accentBar = Color.parseColor("#2F558F"),
            cardBg = Color.parseColor("#FAF7F0"),
            headerBg = Color.parseColor("#E6E8ED"),
            zebraBg = Color.parseColor("#F5F1E8"),
            mathBg = Color.parseColor("#F3EEE3"),
            codeBg = Color.parseColor("#EBE5D8"),
            border = Color.parseColor("#D8D1C4"),
            borderSubtle = Color.parseColor("#E5DFD2"),
            textPrimary = Color.parseColor("#1D2A44"),
            textBody = Color.parseColor("#2B303A"),
            textMuted = Color.parseColor("#7B8089"),
            boldColor = Color.parseColor("#141B29"),
            editorialMode = true,
        )

        ExportPaperStyle.STUDY_MARGIN -> PaperPalette(
            bg = Color.parseColor("#FAF7F0"),
            marginBandBg = null,
            marginDivider = Color.parseColor("#DBD3C2"),
            marginCueLine = null,
            marginDotColor = Color.parseColor("#C6BFB0"),
            marginLabel = "STUDY NOTES",
            dotGridColor = null,
            accentBar = Color.parseColor("#2F558F"),
            cardBg = Color.parseColor("#FAF7F0"),
            headerBg = Color.parseColor("#E6E8ED"),
            zebraBg = Color.parseColor("#F5F1E8"),
            mathBg = Color.parseColor("#F3EEE3"),
            codeBg = Color.parseColor("#EBE5D8"),
            border = Color.parseColor("#D8D1C4"),
            borderSubtle = Color.parseColor("#E5DFD2"),
            textPrimary = Color.parseColor("#1D2A44"),
            textBody = Color.parseColor("#2B303A"),
            textMuted = Color.parseColor("#7B8089"),
            boldColor = Color.parseColor("#141B29"),
            editorialMode = true,
        )

        ExportPaperStyle.ECLIPSE -> PaperPalette(
            bg = Color.parseColor("#0E131D"),
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            marginDotColor = null,
            marginLabel = null,
            dotGridColor = null,
            accentBar = Color.parseColor("#7CB2F5"),
            cardBg = Color.parseColor("#141B29"),
            headerBg = Color.parseColor("#25324A"),
            zebraBg = Color.parseColor("#172030"),
            mathBg = Color.parseColor("#151D2C"),
            codeBg = Color.parseColor("#212C40"),
            border = Color.parseColor("#2C3950"),
            borderSubtle = Color.parseColor("#1F293B"),
            textPrimary = Color.parseColor("#8AB4F8"),
            textBody = Color.parseColor("#D3DAE6"),
            textMuted = Color.parseColor("#7B879E"),
            boldColor = Color.parseColor("#F4F7FC"),
            editorialMode = true,
        )

        ExportPaperStyle.CRISP_WHITE -> PaperPalette(
            bg = Color.WHITE,
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            dotGridColor = null,
            accentBar = Color.parseColor("#5B527A"),
            cardBg = Color.WHITE,
            headerBg = Color.parseColor("#EFF2F8"),
            zebraBg = Color.parseColor("#F7F8FC"),
            mathBg = Color.parseColor("#F2F1F6"),
            codeBg = Color.parseColor("#EAE7F2"),
            border = Color.parseColor("#D5DCE8"),
            borderSubtle = Color.parseColor("#E6EAF2"),
            textPrimary = Color.parseColor("#1D1A29"),
            textBody = Color.parseColor("#2E2B3D"),
            textMuted = Color.parseColor("#726E87"),
        )

        ExportPaperStyle.LINED_GRID -> PaperPalette(
            bg = Color.parseColor("#FCFCFF"),
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            dotGridColor = Color.parseColor("#DCE1EE"),
            accentBar = Color.parseColor("#4E5A78"),
            cardBg = Color.parseColor("#FFFFFF"),
            headerBg = Color.parseColor("#EDF0F7"),
            zebraBg = Color.parseColor("#F5F7FC"),
            mathBg = Color.parseColor("#F1F3FA"),
            codeBg = Color.parseColor("#E6EBF5"),
            border = Color.parseColor("#D1D8E6"),
            borderSubtle = Color.parseColor("#E4E8F2"),
            textPrimary = Color.parseColor("#1B2130"),
            textBody = Color.parseColor("#2D3547"),
            textMuted = Color.parseColor("#6E778C"),
        )

        ExportPaperStyle.MIDNIGHT -> PaperPalette(
            bg = Color.parseColor("#131724"),
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            dotGridColor = null,
            accentBar = Color.parseColor("#A298C0"),
            cardBg = Color.parseColor("#1B2031"),
            headerBg = Color.parseColor("#24293F"),
            zebraBg = Color.parseColor("#1F2438"),
            mathBg = Color.parseColor("#1E2336"),
            codeBg = Color.parseColor("#2B3049"),
            border = Color.parseColor("#353B56"),
            borderSubtle = Color.parseColor("#262B41"),
            textPrimary = Color.parseColor("#F3F0FA"),
            textBody = Color.parseColor("#DDD9EC"),
            textMuted = Color.parseColor("#9A94B3"),
        )

        ExportPaperStyle.NOTEBOOKLM -> PaperPalette(
            bg = Color.parseColor("#0F0F0F"),
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            dotGridColor = null,
            accentBar = Color.parseColor("#A2A2A2"),
            cardBg = Color.parseColor("#161616"),
            headerBg = Color.parseColor("#202020"),
            zebraBg = Color.parseColor("#1A1A1A"),
            mathBg = Color.parseColor("#171717"),
            codeBg = Color.parseColor("#262626"),
            border = Color.parseColor("#333333"),
            borderSubtle = Color.parseColor("#242424"),
            textPrimary = Color.parseColor("#ECECEC"),
            textBody = Color.parseColor("#C7C7C7"),
            textMuted = Color.parseColor("#8A8A8A"),
            boldColor = Color.parseColor("#F0F0F0"),
        )
    }

    private class Fonts(context: Context) {
        val sans: Typeface = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.SANS_SERIF
        val geometric: Typeface = ResourcesCompat.getFont(context, R.font.outfit) ?: Typeface.SANS_SERIF
        val jakarta: Typeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val dmSans: Typeface = ResourcesCompat.getFont(context, R.font.dm_sans) ?: Typeface.SANS_SERIF
        val jost: Typeface = ResourcesCompat.getFont(context, R.font.jost) ?: Typeface.SANS_SERIF
        val space: Typeface = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.SANS_SERIF
        val olympusHeading: Typeface = ResourcesCompat.getFont(context, R.font.cinzel) ?: Typeface.SERIF
        val olympusBody: Typeface = ResourcesCompat.getFont(context, R.font.cormorant_garamond) ?: Typeface.SERIF
        val editorial: Typeface = ResourcesCompat.getFont(context, R.font.lora) ?: Typeface.SERIF
        val serif: Typeface = ResourcesCompat.getFont(context, R.font.source_serif_4) ?: Typeface.SERIF
        val mono: Typeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        fun bodyFor(style: ExportFontStyle): Typeface = when (style) {
            ExportFontStyle.SANS -> sans
            ExportFontStyle.GEOMETRIC -> geometric
            ExportFontStyle.JAKARTA -> jakarta
            ExportFontStyle.DM_SANS -> dmSans
            ExportFontStyle.JOST -> jost
            ExportFontStyle.SPACE -> space
            ExportFontStyle.OLYMPUS -> olympusBody
            ExportFontStyle.EDITORIAL -> editorial
            ExportFontStyle.SERIF -> serif
            ExportFontStyle.MONO -> mono
        }

        fun headingFor(style: ExportFontStyle, editorialMode: Boolean): Typeface = when (style) {
            ExportFontStyle.OLYMPUS -> olympusHeading
            ExportFontStyle.MONO -> mono
            else -> if (editorialMode) serif else bodyFor(style)
        }
    }

    private sealed class DrawableChunk(
        val height: Float,
        val spacingAfter: Float,
        val spacingBefore: Float = 0f,
    ) {
        class HeaderChunk(
            val eyebrow: String?,
            val eyebrowPaint: TextPaint?,
            val eyebrowGap: Float,
            val titleLayout: StaticLayout,
            val dividerColor: Int,
            val accentColor: Int,
            val spacingAfterDivider: Float,
            val editorialMode: Boolean,
            spacingAfter: Float,
        ) : DrawableChunk(
            height = (if (eyebrow != null && eyebrowPaint != null) eyebrowPaint.textSize + eyebrowGap else 0f) +
                titleLayout.height + spacingAfterDivider + 2f,
            spacingAfter = spacingAfter,
        )

        class HeadingChunk(
            val level: Int,
            val layout: StaticLayout,
            val accentColor: Int,
            val barWidth: Float,
            val barGap: Float,
            spacingBefore: Float = 0f,
            spacingAfter: Float,
        ) : DrawableChunk(
            height = layout.height.toFloat(),
            spacingAfter = spacingAfter,
            spacingBefore = spacingBefore,
        )

        class TextChunk(
            val layout: StaticLayout,
            val xOffset: Float,
            spacingAfter: Float,
        ) : DrawableChunk(layout.height.toFloat(), spacingAfter)

        class ListChunk(
            val marker: String,
            val markerPaint: TextPaint,
            val markerOffset: Float,
            val textLayout: StaticLayout,
            val textOffset: Float,
            val isBullet: Boolean = false,
            val bulletDepth: Int = 0,
            val bulletColor: Int = 0,
            val bulletRadius: Float = 0f,
            spacingAfter: Float,
        ) : DrawableChunk(max(textLayout.height.toFloat(), markerPaint.textSize * 1.4f), spacingAfter)

        class AccentedBoxChunk(
            val layout: StaticLayout,
            val padH: Float,
            val padV: Float,
            val bgColor: Int,
            val borderColor: Int?,
            val accentColor: Int,
            val barWidth: Float,
            val cornerRadius: Float,
            spacingAfter: Float,
        ) : DrawableChunk(layout.height + padV * 2f, spacingAfter)

        class TableChunk(
            val headers: List<StaticLayout>,
            val rows: List<List<StaticLayout>>,
            val colWidths: List<Float>,
            val headerHeight: Float,
            val rowHeights: List<Float>,
            val padH: Float,
            val padV: Float,
            val palette: PaperPalette,
            spacingAfter: Float,
        ) : DrawableChunk(headerHeight + rowHeights.sum(), spacingAfter)

        class ImageChunk(
            val bitmap: Bitmap,
            val srcRect: Rect?,
            val drawWidth: Float,
            val drawHeight: Float,
            val xOffset: Float,
            val cornerRadius: Float,
            val borderColor: Int,
            val captionLayout: StaticLayout?,
            val captionGap: Float,
            spacingBefore: Float = 0f,
            spacingAfter: Float,
        ) : DrawableChunk(
            height = drawHeight + (if (captionLayout != null) captionGap + captionLayout.height else 0f),
            spacingAfter = spacingAfter,
            spacingBefore = spacingBefore,
        )

        class DividerChunk(
            val color: Int,
            val strokeWidth: Float,
            spacingBefore: Float = 0f,
            spacingAfter: Float,
        ) : DrawableChunk(max(strokeWidth, 1f), spacingAfter, spacingBefore)
    }

    private data class PlacedChunk(val chunk: DrawableChunk, val y: Float)

    private fun currentDateLabel(): String {
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
    }

    private fun prepareBlocks(blocks: List<NoteBlock>, showCitations: Boolean): List<NoteBlock> {
        if (showCitations) return blocks
        fun stripSpans(spans: List<InlineSpan>): List<InlineSpan> =
            spans.map { span ->
                val cleaned = span.text.replace(CITATION_REGEX, "")
                if (cleaned == span.text) span else span.copy(text = cleaned)
            }

        return blocks.map { block ->
            when (block) {
                is NoteBlock.Heading -> block.copy(spans = stripSpans(block.spans))
                is NoteBlock.Paragraph -> block.copy(spans = stripSpans(block.spans))
                is NoteBlock.MathBlock -> block.copy(spans = stripSpans(block.spans))
                is NoteBlock.Quote -> block.copy(spans = stripSpans(block.spans))
                is NoteBlock.ListItem -> block.copy(spans = stripSpans(block.spans))
                is NoteBlock.Table -> block.copy(
                    headers = block.headers.map(::stripSpans),
                    rows = block.rows.map { row -> row.map(::stripSpans) },
                )
                is NoteBlock.Image -> block
                is NoteBlock.Divider -> block
            }
        }
    }

    private fun paginateChunks(
        chunks: List<DrawableChunk>,
        topY: Float,
        maxY: Float,
    ): List<List<PlacedChunk>> {
        if (chunks.isEmpty()) return listOf(emptyList())
        val pages = mutableListOf<List<PlacedChunk>>()
        var currentPage = mutableListOf<PlacedChunk>()
        var y = topY
        val usableHeight = maxY - topY

        for (chunk in chunks) {
            val extraBefore = if (currentPage.isNotEmpty()) chunk.spacingBefore else 0f
            if (currentPage.isNotEmpty() && y + extraBefore + chunk.height > maxY && chunk.height <= usableHeight) {
                pages.add(currentPage)
                currentPage = mutableListOf()
                y = topY
                currentPage.add(PlacedChunk(chunk, y))
            } else {
                y += extraBefore
                currentPage.add(PlacedChunk(chunk, y))
            }
            y += chunk.height + chunk.spacingAfter
        }
        if (currentPage.isNotEmpty()) {
            pages.add(currentPage)
        }
        return pages
    }

    private fun drawDotGrid(canvas: Canvas, width: Float, height: Float, dotColor: Int, spacing: Float, radius: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
        var x = spacing
        while (x < width) {
            var y = spacing
            while (y < height) {
                canvas.drawCircle(x, y, radius, paint)
                y += spacing
            }
            x += spacing
        }
    }

    private fun drawPageChrome(
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        marginH: Float,
        palette: PaperPalette,
        config: ExportConfig,
        fonts: Fonts,
        pageNum: Int,
        totalPages: Int,
        dateLabel: String,
        runningTitle: String? = null,
        counterPrefix: String = "Page",
    ) {
        canvas.drawColor(palette.bg)

        // Subtle notebook dot grid (Dot Grid paper style)
        palette.dotGridColor?.let { dotColor ->
            drawDotGrid(canvas, pageWidth, pageHeight, dotColor, spacing = 18f, radius = 0.85f)
        }

        // Study Margin side annotation column (clean matching paper + divider + dot grid)
        if (palette.hasMarginColumn) {
            val bandX = pageWidth * (1f - STUDY_MARGIN_RATIO)
            palette.marginBandBg?.let { marginBandBg ->
                val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = marginBandBg }
                canvas.drawRect(bandX, 0f, pageWidth, pageHeight, bandPaint)
            }

            palette.marginCueLine?.let { cueColor ->
                val cuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cueColor
                    strokeWidth = 0.65f
                }
                var cueY = 48f
                while (cueY < pageHeight - 36f) {
                    canvas.drawLine(bandX + 10f, cueY, pageWidth - 10f, cueY, cuePaint)
                    cueY += 22f
                }
            }

            palette.marginLabel?.let { label ->
                val labelPaint = Paint(TEXT_PAINT_FLAGS).apply {
                    typeface = fonts.mono
                    textSize = 6.6f
                    color = palette.textMuted
                    letterSpacing = 0.12f
                }
                canvas.drawText(label, bandX + 14f, 32f, labelPaint)
            }

            palette.marginDotColor?.let { dotColor ->
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
                val step = 18f
                var dx = bandX + 15f
                while (dx < pageWidth - 12f) {
                    var dy = 48f
                    while (dy < pageHeight - 34f) {
                        canvas.drawCircle(dx, dy, 0.9f, dotPaint)
                        dy += step
                    }
                    dx += step
                }
            }

            palette.marginDivider?.let { divColor ->
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = divColor
                    strokeWidth = 0.85f
                }
                val topInset = if (palette.editorialMode) 22f else 0f
                val bottomInset = if (palette.editorialMode) 22f else 0f
                canvas.drawLine(bandX, topInset, bandX, pageHeight - bottomInset, divPaint)
            }
        }

        // Top accent bar (omitted on editorial styles Ivory, Study Margin, Eclipse for pure airy fidelity)
        if (config.showAccentBar && !palette.editorialMode) {
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentBar }
            canvas.drawRect(0f, 0f, pageWidth, 4.5f, barPaint)
        }

        val rightEdge = if (palette.hasMarginColumn) {
            pageWidth * (1f - STUDY_MARGIN_RATIO) - 18f
        } else {
            pageWidth - marginH
        }

        // Quiet running header on continuation pages in editorial styles (Ivory / Study Margin)
        if (palette.editorialMode && pageNum > 1 && config.showHeader && !runningTitle.isNullOrBlank()) {
            val runPaint = Paint(TEXT_PAINT_FLAGS).apply {
                typeface = fonts.mono
                textSize = 7.4f
                color = palette.textMuted
            }
            val maxHeaderW = max(40f, rightEdge - marginH)
            val truncated = runPaint.breakText(runningTitle.trim(), true, maxHeaderW, null)
            val headerText = if (truncated < runningTitle.trim().length) {
                runningTitle.trim().take((truncated - 1).coerceAtLeast(1)) + "…"
            } else {
                runningTitle.trim()
            }
            canvas.drawText(headerText, marginH, 31f, runPaint)
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.border
                strokeWidth = 0.7f
            }
            canvas.drawLine(marginH, 38.5f, rightEdge, 38.5f, rulePaint)
        }

        val leftFooter = if (config.showTimestamps) dateLabel else ""
        val hasFooter = leftFooter.isNotEmpty() || config.showPageNumbers

        // Subtle footer rule (non-editorial styles draw the divider above footer)
        if (hasFooter && !palette.editorialMode) {
            val footerRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.borderSubtle
                strokeWidth = 0.6f
            }
            canvas.drawLine(marginH, pageHeight - 32f, rightEdge, pageHeight - 32f, footerRulePaint)
        }

        if (hasFooter) {
            val footerPaint = Paint(TEXT_PAINT_FLAGS).apply {
                typeface = if (palette.editorialMode) fonts.mono else fonts.sans
                textSize = if (palette.editorialMode) 7.2f else 7.8f
                color = palette.textMuted
            }
            val footerY = pageHeight - 17.5f
            if (leftFooter.isNotEmpty()) {
                canvas.drawText(leftFooter, marginH, footerY, footerPaint)
            }

            if (config.showPageNumbers) {
                val label = if (palette.editorialMode) {
                    "$counterPrefix $pageNum / $totalPages"
                } else {
                    "$counterPrefix $pageNum of $totalPages"
                }
                val w = footerPaint.measureText(label)
                canvas.drawText(label, max(marginH, rightEdge - w), footerY, footerPaint)
            }
        }
    }

    private fun contentWidthForPage(pageWidth: Float, palette: PaperPalette): Float {
        return if (palette.hasMarginColumn) {
            pageWidth * (1f - STUDY_MARGIN_RATIO) - PDF_MARGIN_H - 18f
        } else {
            pageWidth - PDF_MARGIN_H * 2f
        }
    }

    fun exportPdf(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        outputStream: OutputStream,
    ) {
        val fonts = Fonts(context)
        val palette = paletteFor(config.paperStyle)
        val pageWidth = config.pageSize.widthPt
        val pageHeight = config.pageSize.heightPt
        val contentWidth = contentWidthForPage(pageWidth.toFloat(), palette)
        val prepared = prepareBlocks(blocks, config.showSourceCitations)
        val chunks = buildChunks(
            context = context,
            blocks = prepared,
            title = title,
            contentWidth = contentWidth,
            scale = config.textSize.scale,
            fonts = fonts,
            fontStyle = config.fontStyle,
            palette = palette,
            includeHeader = config.showHeader,
        )
        val topY = if (palette.editorialMode) 54f else PDF_MARGIN_TOP
        val pages = paginateChunks(chunks, topY, pageHeight - PDF_MARGIN_BOTTOM)
        val dateLabel = currentDateLabel()

        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, placedList ->
                val pageNum = index + 1
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                )
                val canvas = page.canvas
                drawPageChrome(
                    canvas = canvas,
                    pageWidth = pageWidth.toFloat(),
                    pageHeight = pageHeight.toFloat(),
                    marginH = PDF_MARGIN_H,
                    palette = palette,
                    config = config,
                    fonts = fonts,
                    pageNum = pageNum,
                    totalPages = pages.size,
                    dateLabel = dateLabel,
                    runningTitle = title,
                    counterPrefix = "Page",
                )
                for (placed in placedList) {
                    drawChunk(canvas, placed.chunk, PDF_MARGIN_H, placed.y, contentWidth, config.textSize.scale)
                }
                document.finishPage(page)
            }
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    fun renderPdfPreviewPages(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        previewWidthPx: Int = PREVIEW_RENDER_WIDTH,
        counterPrefix: String = "Page",
    ): List<Bitmap> {
        val fonts = Fonts(context)
        val palette = paletteFor(config.paperStyle)
        val pageWidthPt = config.pageSize.widthPt.toFloat()
        val pageHeightPt = config.pageSize.heightPt.toFloat()
        val contentWidthPt = contentWidthForPage(pageWidthPt, palette)
        val prepared = prepareBlocks(blocks, config.showSourceCitations)
        val chunks = buildChunks(
            context = context,
            blocks = prepared,
            title = title,
            contentWidth = contentWidthPt,
            scale = config.textSize.scale,
            fonts = fonts,
            fontStyle = config.fontStyle,
            palette = palette,
            includeHeader = config.showHeader,
        )
        val topY = if (palette.editorialMode) 54f else PDF_MARGIN_TOP
        val pages = paginateChunks(chunks, topY, pageHeightPt - PDF_MARGIN_BOTTOM)
        val dateLabel = currentDateLabel()

        val renderScale = previewWidthPx / pageWidthPt
        val previewHeightPx = max(1, (pageHeightPt * renderScale).toInt())

        return pages.mapIndexed { index, placedList ->
            val bitmap = Bitmap.createBitmap(previewWidthPx, previewHeightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.save()
            canvas.scale(renderScale, renderScale)
            drawPageChrome(
                canvas = canvas,
                pageWidth = pageWidthPt,
                pageHeight = pageHeightPt,
                marginH = PDF_MARGIN_H,
                palette = palette,
                config = config,
                fonts = fonts,
                pageNum = index + 1,
                totalPages = pages.size,
                dateLabel = dateLabel,
                runningTitle = title,
                counterPrefix = counterPrefix,
            )
            for (placed in placedList) {
                drawChunk(canvas, placed.chunk, PDF_MARGIN_H, placed.y, contentWidthPt, config.textSize.scale)
            }
            canvas.restore()
            bitmap
        }
    }

    fun renderPngCardPages(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        targetWidth: Int = PNG_CARD_EXPORT_WIDTH,
    ): List<Bitmap> = renderPdfPreviewPages(
        context = context,
        blocks = blocks,
        title = title,
        config = config,
        previewWidthPx = targetWidth,
        counterPrefix = "Card",
    )

    fun exportPngCard(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        cardIndex: Int,
        outputStream: OutputStream,
    ) {
        val cards = renderPngCardPages(context, blocks, title, config, targetWidth = PNG_CARD_EXPORT_WIDTH)
        try {
            val safeIndex = cardIndex.coerceIn(0, cards.lastIndex)
            cards[safeIndex].compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } finally {
            cards.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    fun exportAllPngCardsToTree(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        baseName: String,
        treeUri: Uri,
    ): Int {
        val cards = renderPngCardPages(context, blocks, title, config, targetWidth = PNG_CARD_EXPORT_WIDTH)
        var saved = 0
        try {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            cards.forEachIndexed { idx, bitmap ->
                val padded = String.format(Locale.US, "%02d", idx + 1)
                val fileName = "$baseName-card-$padded.png"
                val fileUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    parentDocUri,
                    "image/png",
                    fileName,
                )
                if (fileUri != null) {
                    context.contentResolver.openOutputStream(fileUri)?.use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                        saved++
                    }
                }
            }
        } finally {
            cards.forEach { if (!it.isRecycled) it.recycle() }
        }
        return saved
    }

    fun renderPngBitmap(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        targetWidth: Int = LONG_PNG_EXPORT_WIDTH,
    ): Bitmap {
        val fonts = Fonts(context)
        val palette = paletteFor(config.paperStyle)
        val ratio = targetWidth.toFloat() / BASE_IMAGE_WIDTH.toFloat()
        val scale = IMAGE_SCALE * config.textSize.scale * ratio
        val padH = IMAGE_PADDING_H * ratio
        val padV = IMAGE_PADDING_V * ratio
        val marginBandWidth = if (palette.hasMarginColumn) targetWidth * STUDY_MARGIN_RATIO else 0f
        val contentWidth = max(120f, targetWidth - padH - if (marginBandWidth > 0f) marginBandWidth + 32f * ratio else padH)

        val prepared = prepareBlocks(blocks, config.showSourceCitations)
        val chunks = buildChunks(
            context = context,
            blocks = prepared,
            title = title,
            contentWidth = contentWidth,
            scale = scale,
            fonts = fonts,
            fontStyle = config.fontStyle,
            palette = palette,
            includeHeader = config.showHeader,
        )

        val bodyHeight = chunks.sumOf { (it.spacingBefore + it.height + it.spacingAfter).toDouble() }.toFloat()
        val footerHeight = if (config.showTimestamps) 62f * ratio else 0f
        val rawHeight = ceil((padV * 2f + bodyHeight + footerHeight).toDouble()).toInt()
        val maxH = (MAX_IMAGE_HEIGHT * ratio).toInt().coerceIn(360, MAX_LONG_PNG_HEIGHT)
        val height = rawHeight.coerceIn((360 * ratio).toInt().coerceAtLeast(240), maxH)

        val bitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(palette.bg)

        palette.dotGridColor?.let { dotColor ->
            drawDotGrid(canvas, targetWidth.toFloat(), height.toFloat(), dotColor, spacing = 36f * ratio, radius = max(1f, 1.8f * ratio))
        }

        if (palette.hasMarginColumn) {
            val bandX = targetWidth - marginBandWidth
            palette.marginBandBg?.let { marginBandBg ->
                val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = marginBandBg }
                canvas.drawRect(bandX, 0f, targetWidth.toFloat(), height.toFloat(), bandPaint)
            }

            palette.marginCueLine?.let { cueColor ->
                val cuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cueColor
                    strokeWidth = max(0.8f, 1.4f * ratio)
                }
                var cueY = 92f * ratio
                while (cueY < height - 56f * ratio) {
                    canvas.drawLine(bandX + 20f * ratio, cueY, targetWidth - 20f * ratio, cueY, cuePaint)
                    cueY += 44f * ratio
                }
            }

            palette.marginLabel?.let { label ->
                val labelPaint = Paint(TEXT_PAINT_FLAGS).apply {
                    typeface = fonts.mono
                    textSize = 13.5f * ratio
                    color = palette.textMuted
                    letterSpacing = 0.12f
                }
                canvas.drawText(label, bandX + 28f * ratio, 68f * ratio, labelPaint)
            }

            palette.marginDotColor?.let { dotColor ->
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
                val step = 36f * ratio
                val radius = max(1f, 1.8f * ratio)
                var dx = bandX + 30f * ratio
                while (dx < targetWidth - 22f * ratio) {
                    var dy = 98f * ratio
                    while (dy < height - 64f * ratio) {
                        canvas.drawCircle(dx, dy, radius, dotPaint)
                        dy += step
                    }
                    dx += step
                }
            }

            palette.marginDivider?.let { divColor ->
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = divColor
                    strokeWidth = max(1f, 1.7f * ratio)
                }
                val topInset = if (palette.editorialMode) 44f * ratio else 0f
                val bottomInset = if (palette.editorialMode) 44f * ratio else 0f
                canvas.drawLine(bandX, topInset, bandX, height - bottomInset, divPaint)
            }
        }

        if (config.showAccentBar && !palette.editorialMode) {
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentBar }
            canvas.drawRect(0f, 0f, targetWidth.toFloat(), max(3f, 10f * ratio), barPaint)
        }

        var y = padV
        for (i in chunks.indices) {
            val chunk = chunks[i]
            val extraBefore = if (i > 0) chunk.spacingBefore else 0f
            if (y + extraBefore + chunk.height > height - padV * 0.55f - footerHeight * 0.4f) break
            y += extraBefore
            drawChunk(canvas, chunk, padH, y, contentWidth, scale)
            y += chunk.height + chunk.spacingAfter
        }

        // Optional footer rule (non-editorial styles only) and timestamp
        if (config.showTimestamps) {
            if (!palette.editorialMode) {
                val ruleY = height - 66f * ratio
                val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.borderSubtle
                    strokeWidth = max(0.8f, 1.4f * ratio)
                }
                canvas.drawLine(padH, ruleY, padH + contentWidth, ruleY, rulePaint)
            }

            val footerPaint = Paint(TEXT_PAINT_FLAGS).apply {
                typeface = if (palette.editorialMode) fonts.mono else fonts.sans
                textSize = (if (palette.editorialMode) 15.5f else 18f) * ratio
                color = palette.textMuted
            }
            canvas.drawText(currentDateLabel(), padH, height - 32f * ratio, footerPaint)
        }

        return bitmap
    }

    fun exportPng(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        outputStream: OutputStream,
    ) {
        val bitmap = renderPngBitmap(context, blocks, title, config, LONG_PNG_EXPORT_WIDTH)
        try {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } finally {
            bitmap.recycle()
        }
    }

    private fun buildChunks(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        contentWidth: Float,
        scale: Float,
        fonts: Fonts,
        fontStyle: ExportFontStyle,
        palette: PaperPalette,
        includeHeader: Boolean,
    ): List<DrawableChunk> {
        val chunks = mutableListOf<DrawableChunk>()
        val wInt = max(1, contentWidth.toInt())
        val isEditorial = palette.editorialMode
        val lineMult = if (isEditorial) 1.32f else 1.24f

        val bodyFont = fonts.bodyFor(fontStyle)
        val headingFont = fonts.headingFor(fontStyle, isEditorial)
        val headingFakeBold = !isEditorial && fontStyle != ExportFontStyle.OLYMPUS

        if (includeHeader && title.isNotBlank()) {
            val eyebrow = if (isEditorial) "STUDY NOTE" else null
            val eyebrowPaint = if (isEditorial) {
                TextPaint(TEXT_PAINT_FLAGS).apply {
                    typeface = fonts.mono
                    textSize = 6.8f * scale
                    color = palette.textMuted
                    letterSpacing = 0.16f
                }
            } else {
                null
            }
            val titleSize = when {
                fontStyle == ExportFontStyle.OLYMPUS -> 18.5f
                isEditorial -> 18.5f
                else -> 16f
            }
            val headerPaint = makeTextPaint(
                typeface = headingFont,
                size = titleSize * scale,
                color = palette.textPrimary,
                bold = headingFakeBold,
            )
            val titleLayout = makeStaticLayout(title.trim(), headerPaint, wInt, Layout.Alignment.ALIGN_NORMAL, lineMult = 1.2f)
            chunks.add(
                DrawableChunk.HeaderChunk(
                    eyebrow = eyebrow,
                    eyebrowPaint = eyebrowPaint,
                    eyebrowGap = 5.5f * scale,
                    titleLayout = titleLayout,
                    dividerColor = palette.border,
                    accentColor = palette.accentBar,
                    spacingAfterDivider = 9f * scale,
                    editorialMode = isEditorial,
                    spacingAfter = 14f * scale,
                )
            )
        }

        for (block in blocks) {
            when (block) {
                is NoteBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> if (isEditorial) 15.2f else 18f
                        2 -> if (isEditorial) 13.6f else 14.8f
                        3 -> if (isEditorial) 12.2f else 13.2f
                        4 -> 11.4f
                        else -> 10.8f
                    } * scale
                    val barW = 0f
                    val barGap = 0f
                    val availW = max(1, contentWidth.toInt())
                    val paint = makeTextPaint(headingFont, size, palette.textPrimary, bold = headingFakeBold)
                    val spanned = buildSpanned(
                        spans = block.spans,
                        fonts = fonts,
                        palette = palette,
                        strongColor = palette.textPrimary,
                        forceBold = headingFakeBold,
                    )
                    val layout = makeStaticLayout(spanned, paint, availW, Layout.Alignment.ALIGN_NORMAL, lineMult = 1.22f)
                    val spaceBefore = when {
                        isEditorial && block.level <= 2 -> 13f * scale
                        isEditorial && block.level == 3 -> 9.5f * scale
                        else -> 0f
                    }
                    chunks.add(
                        DrawableChunk.HeadingChunk(
                            level = block.level,
                            layout = layout,
                            accentColor = palette.accentBar,
                            barWidth = barW,
                            barGap = barGap,
                            spacingBefore = spaceBefore,
                            spacingAfter = if (block.level <= 2) 8.5f * scale else 6.5f * scale,
                        )
                    )
                }

                is NoteBlock.Paragraph -> {
                    val bodySize = if (isEditorial) 9.4f else 10.5f
                    val paint = makeTextPaint(bodyFont, bodySize * scale, palette.textBody)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.boldColor)
                    val layout = makeStaticLayout(spanned, paint, wInt, Layout.Alignment.ALIGN_NORMAL, lineMult = lineMult)
                    chunks.add(DrawableChunk.TextChunk(layout, 0f, spacingAfter = (if (isEditorial) 7.5f else 8f) * scale))
                }

                is NoteBlock.MathBlock -> {
                    val padH = 13f * scale
                    val padV = 9.5f * scale
                    val barW = if (isEditorial) 2.2f * scale else 3f * scale
                    val innerW = max(1, (contentWidth - barW - padH * 2f).toInt())
                    val paint = makeTextPaint(fonts.editorial, (if (isEditorial) 10.6f else 11.8f) * scale, palette.textPrimary)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.boldColor)
                    val layout = makeStaticLayout(spanned, paint, innerW, Layout.Alignment.ALIGN_CENTER, lineMult = lineMult)
                    chunks.add(
                        DrawableChunk.AccentedBoxChunk(
                            layout = layout,
                            padH = padH,
                            padV = padV,
                            bgColor = palette.mathBg,
                            borderColor = palette.borderSubtle,
                            accentColor = palette.accentBar,
                            barWidth = barW,
                            cornerRadius = (if (isEditorial) 3.5f else 6f) * scale,
                            spacingAfter = 9f * scale,
                        )
                    )
                }

                is NoteBlock.Quote -> {
                    val padH = 12f * scale
                    val padV = 8f * scale
                    val barW = if (isEditorial) 2.2f * scale else 3f * scale
                    val innerW = max(1, (contentWidth - barW - padH * 2f).toInt())
                    val paint = makeTextPaint(fonts.editorial, (if (isEditorial) 9.4f else 10.2f) * scale, palette.textMuted, italic = true)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.boldColor)
                    val layout = makeStaticLayout(spanned, paint, innerW, Layout.Alignment.ALIGN_NORMAL, lineMult = lineMult)
                    chunks.add(
                        DrawableChunk.AccentedBoxChunk(
                            layout = layout,
                            padH = padH,
                            padV = padV,
                            bgColor = palette.mathBg,
                            borderColor = null,
                            accentColor = palette.accentBar,
                            barWidth = barW,
                            cornerRadius = (if (isEditorial) 3.5f else 5f) * scale,
                            spacingAfter = 8f * scale,
                        )
                    )
                }

                is NoteBlock.ListItem -> {
                    val bodySize = if (isEditorial) 9.4f else 10.4f
                    val indent = block.depth * 18f * scale
                    val markerWidth = (if (block.ordered) 16f else 11.5f) * scale
                    val textOffset = indent + markerWidth
                    val availW = max(1, (contentWidth - textOffset).toInt())

                    val markerPaint = makeTextPaint(
                        bodyFont,
                        bodySize * scale,
                        if (block.ordered || isEditorial) palette.accentBar else palette.textMuted,
                        bold = block.ordered && !isEditorial,
                    )
                    val bodyPaint = makeTextPaint(bodyFont, bodySize * scale, palette.textBody)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.boldColor)
                    val layout = makeStaticLayout(spanned, bodyPaint, availW, Layout.Alignment.ALIGN_NORMAL, lineMult = lineMult)
                    chunks.add(
                        DrawableChunk.ListChunk(
                            marker = block.marker,
                            markerPaint = markerPaint,
                            markerOffset = indent,
                            textLayout = layout,
                            textOffset = textOffset,
                            isBullet = !block.ordered,
                            bulletDepth = block.depth,
                            bulletColor = palette.accentBar,
                            bulletRadius = (if (block.depth == 0) 1.65f else 1.5f) * scale,
                            spacingAfter = (if (isEditorial) 4.2f else 5.5f) * scale,
                        )
                    )
                }

                is NoteBlock.Table -> {
                    val colCount = max(block.headers.size, block.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
                    val weights = List(colCount) { col ->
                        val headerLen = block.headers.getOrNull(col)?.sumOf { it.text.length } ?: 4
                        val maxRowLen = block.rows.maxOfOrNull { row ->
                            row.getOrNull(col)?.sumOf { it.text.length } ?: 0
                        } ?: 4
                        max(headerLen, maxRowLen).coerceIn(6, 26).toFloat()
                    }
                    val totalWeight = weights.sum().coerceAtLeast(1f)
                    val colWidths = weights.map { contentWidth * (it / totalWeight) }

                    val padH = (if (isEditorial) 5.5f else 6.5f) * scale
                    val padV = (if (isEditorial) 5f else 5.5f) * scale
                    val tableFontSize = (if (isEditorial) 8.4f else 9.2f) * scale
                    val headerPaint = makeTextPaint(bodyFont, tableFontSize, palette.boldColor, bold = !isEditorial)
                    val cellPaint = makeTextPaint(bodyFont, tableFontSize, palette.textBody)

                    val headerAlign = if (isEditorial) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
                    val hasMultilineOrBulletedCells = block.rows.any { row ->
                        row.any { spans ->
                            val raw = spans.joinToString("") { it.text }.trimStart()
                            raw.contains('\n') || raw.startsWith("•") || raw.startsWith("◦") ||
                                raw.startsWith("▪") || raw.startsWith("- ")
                        }
                    }
                    val bodyAlign = if (isEditorial && !hasMultilineOrBulletedCells) {
                        Layout.Alignment.ALIGN_CENTER
                    } else {
                        Layout.Alignment.ALIGN_NORMAL
                    }
                    val headerLayouts = (0 until colCount).map { c ->
                        val cellW = max(1, (colWidths[c] - padH * 2f).toInt())
                        val spans = block.headers.getOrNull(c).orEmpty()
                        val spanned = buildSpanned(spans, fonts, palette, palette.boldColor, forceBold = !isEditorial)
                        makeStaticLayout(spanned, headerPaint, cellW, headerAlign, lineMult = 1.18f)
                    }
                    val headerHeight = (headerLayouts.maxOfOrNull { it.height } ?: 0) + padV * 2f

                    val rowLayouts = block.rows.map { row ->
                        (0 until colCount).map { c ->
                            val cellW = max(1, (colWidths[c] - padH * 2f).toInt())
                            val spans = row.getOrNull(c).orEmpty()
                            val spanned = buildTableCellSpanned(spans, fonts, palette, palette.boldColor, cellPaint, scale)
                            makeStaticLayout(spanned, cellPaint, cellW, bodyAlign, lineMult = 1.18f)
                        }
                    }
                    val rowHeights = rowLayouts.map { r ->
                        (r.maxOfOrNull { it.height } ?: 0) + padV * 2f
                    }

                    chunks.add(
                        DrawableChunk.TableChunk(
                            headers = headerLayouts,
                            rows = rowLayouts,
                            colWidths = colWidths,
                            headerHeight = headerHeight,
                            rowHeights = rowHeights,
                            padH = padH,
                            padV = padV,
                            palette = palette,
                            spacingAfter = 10f * scale,
                        )
                    )
                }

                is NoteBlock.Image -> {
                    val bitmap = NoteMediaStore.loadBitmap(context, block.uri)
                    if (bitmap != null && bitmap.height > 0 && bitmap.width > 0) {
                        val widthPct = block.widthPct.coerceIn(30, 100)
                        val stretchY = block.stretchY.coerceIn(0.4f, 2.5f)
                        val cl = block.cropLeft.coerceIn(0f, 0.85f)
                        val ct = block.cropTop.coerceIn(0f, 0.85f)
                        val cr = block.cropRight.coerceIn((cl + 0.15f).coerceAtMost(1f), 1f)
                        val cb = block.cropBottom.coerceIn((ct + 0.15f).coerceAtMost(1f), 1f)
                        val isCropped = cl > 0.005f || ct > 0.005f || cr < 0.995f || cb < 0.995f
                        val srcRect = if (isCropped) {
                            val sx = (cl * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                            val sy = (ct * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                            val sr = (cr * bitmap.width).toInt().coerceIn(sx + 1, bitmap.width)
                            val sb = (cb * bitmap.height).toInt().coerceIn(sy + 1, bitmap.height)
                            Rect(sx, sy, sr, sb)
                        } else {
                            null
                        }
                        val baseAspect = (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.25f, 4f)
                        val cropAspect = (baseAspect * ((cr - cl).coerceIn(0.15f, 1f) / (cb - ct).coerceIn(0.15f, 1f))).coerceIn(0.18f, 6f)
                        val effectiveAspect = (cropAspect / stretchY).coerceIn(0.18f, 6f)
                        val maxHeight = contentWidth * 0.62f
                        val unstretchedMaxW = minOf(contentWidth, maxHeight * cropAspect)
                        var drawWidth = unstretchedMaxW * (widthPct / 100f)
                        var drawHeight = drawWidth / effectiveAspect
                        if (drawHeight > maxHeight) {
                            val capRatio = maxHeight / drawHeight
                            drawHeight = maxHeight
                            drawWidth *= capRatio
                        }
                        val isNarrower = drawWidth < contentWidth - 1f
                        val xOffset = when {
                            !isNarrower -> (contentWidth - drawWidth) / 2f
                            block.align == ImageAlign.LEFT -> 0f
                            block.align == ImageAlign.RIGHT -> contentWidth - drawWidth
                            else -> (contentWidth - drawWidth) / 2f
                        }
                        val captionText = block.caption.trim()
                        val captionLayout = if (captionText.isNotEmpty()) {
                            val captionPaint = makeTextPaint(
                                typeface = fonts.editorial,
                                size = 8.4f * scale,
                                color = palette.textMuted,
                                italic = true,
                            )
                            val alignment = when {
                                !isNarrower -> Layout.Alignment.ALIGN_CENTER
                                block.align == ImageAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
                                block.align == ImageAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                                else -> Layout.Alignment.ALIGN_CENTER
                            }
                            makeStaticLayout(
                                text = captionText,
                                paint = captionPaint,
                                width = max(1, drawWidth.toInt()),
                                alignment = alignment,
                                lineMult = 1.2f,
                            )
                        } else {
                            null
                        }
                        chunks.add(
                            DrawableChunk.ImageChunk(
                                bitmap = bitmap,
                                srcRect = srcRect,
                                drawWidth = drawWidth,
                                drawHeight = drawHeight,
                                xOffset = xOffset,
                                cornerRadius = 6f * scale,
                                borderColor = palette.border,
                                captionLayout = captionLayout,
                                captionGap = 4f * scale,
                                spacingBefore = 3f * scale,
                                spacingAfter = 10f * scale,
                            )
                        )
                    }
                }

                is NoteBlock.Divider -> {
                    chunks.add(
                        DrawableChunk.DividerChunk(
                            color = palette.border,
                            strokeWidth = max(0.75f, 0.85f * scale),
                            spacingBefore = 4f * scale,
                            spacingAfter = 9f * scale,
                        )
                    )
                }
            }
        }
        return chunks
    }

    private fun drawChunk(
        canvas: Canvas,
        chunk: DrawableChunk,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        scale: Float,
    ) {
        when (chunk) {
            is DrawableChunk.HeaderChunk -> {
                var titleY = startY
                if (chunk.eyebrow != null && chunk.eyebrowPaint != null) {
                    val eyebrowBaseline = startY - chunk.eyebrowPaint.fontMetrics.ascent
                    canvas.drawText(chunk.eyebrow, startX, eyebrowBaseline, chunk.eyebrowPaint)
                    titleY += chunk.eyebrowPaint.textSize + chunk.eyebrowGap
                }
                canvas.save()
                canvas.translate(startX, titleY)
                chunk.titleLayout.draw(canvas)
                canvas.restore()

                val lineY = titleY + chunk.titleLayout.height + chunk.spacingAfterDivider
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = chunk.dividerColor
                    strokeWidth = max(0.8f, 0.9f * scale)
                }
                canvas.drawLine(startX, lineY, startX + contentWidth, lineY, divPaint)

                if (!chunk.editorialMode) {
                    // Crisp short accent underline segment on the left (non-editorial styles)
                    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = chunk.accentColor
                        strokeWidth = max(1.6f, 2f * scale)
                    }
                    canvas.drawLine(startX, lineY, startX + minOf(48f * scale, contentWidth * 0.25f), lineY, accentPaint)
                }
            }

            is DrawableChunk.HeadingChunk -> {
                if (chunk.barWidth > 0f) {
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chunk.accentColor }
                    val barRect = RectF(
                        startX,
                        startY + 2f * scale,
                        startX + chunk.barWidth,
                        startY + chunk.layout.height - 2f * scale,
                    )
                    canvas.drawRoundRect(barRect, chunk.barWidth / 2f, chunk.barWidth / 2f, barPaint)
                }
                canvas.save()
                canvas.translate(startX + chunk.barWidth + chunk.barGap, startY)
                chunk.layout.draw(canvas)
                canvas.restore()
            }

            is DrawableChunk.TextChunk -> {
                canvas.save()
                canvas.translate(startX + chunk.xOffset, startY)
                chunk.layout.draw(canvas)
                canvas.restore()
            }

            is DrawableChunk.ListChunk -> {
                if (chunk.isBullet) {
                    val centerX = startX + chunk.markerOffset + 3.2f * scale
                    val firstLineCenterY = startY + (chunk.textLayout.paint.fontMetrics.descent - chunk.textLayout.paint.fontMetrics.ascent) * 0.43f
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = chunk.bulletColor
                        if (chunk.bulletDepth > 0) {
                            style = Paint.Style.STROKE
                            strokeWidth = max(0.75f, 0.85f * scale)
                        } else {
                            style = Paint.Style.FILL
                        }
                    }
                    canvas.drawCircle(centerX, firstLineCenterY, chunk.bulletRadius, dotPaint)
                } else {
                    val baseline = startY - chunk.textLayout.paint.fontMetrics.ascent
                    canvas.drawText(chunk.marker, startX + chunk.markerOffset, baseline, chunk.markerPaint)
                }
                canvas.save()
                canvas.translate(startX + chunk.textOffset, startY)
                chunk.textLayout.draw(canvas)
                canvas.restore()
            }

            is DrawableChunk.AccentedBoxChunk -> {
                val rect = RectF(startX, startY, startX + contentWidth, startY + chunk.height)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chunk.bgColor }
                canvas.save()
                val clipPath = Path().apply {
                    addRoundRect(rect, chunk.cornerRadius, chunk.cornerRadius, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawRect(rect, bgPaint)

                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chunk.accentColor }
                canvas.drawRect(startX, startY, startX + chunk.barWidth, startY + chunk.height, accentPaint)
                canvas.restore()

                chunk.borderColor?.let { borderCol ->
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = borderCol
                        style = Paint.Style.STROKE
                        strokeWidth = max(0.7f, 0.8f * scale)
                    }
                    canvas.drawRoundRect(rect, chunk.cornerRadius, chunk.cornerRadius, borderPaint)
                }

                canvas.save()
                canvas.translate(startX + chunk.barWidth + chunk.padH, startY + chunk.padV)
                chunk.layout.draw(canvas)
                canvas.restore()
            }

            is DrawableChunk.TableChunk -> {
                val palette = chunk.palette
                val radius = if (palette.editorialMode) 2f * scale else 5.5f * scale
                val totalRect = RectF(startX, startY, startX + contentWidth, startY + chunk.height)

                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
                val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.headerBg }
                val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.zebraBg }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.border
                    style = Paint.Style.STROKE
                    strokeWidth = max(0.75f, 0.8f * scale)
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (palette.editorialMode) palette.border else palette.borderSubtle
                    strokeWidth = max(0.65f, 0.65f * scale)
                }

                canvas.drawRoundRect(totalRect, radius, radius, bgPaint)

                val headerRect = RectF(startX, startY, startX + contentWidth, startY + chunk.headerHeight)
                canvas.save()
                val clipPath = Path().apply {
                    addRoundRect(totalRect, radius, radius, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawRect(headerRect, headerBgPaint)

                var x = startX
                for (c in chunk.headers.indices) {
                    val layout = chunk.headers[c]
                    val verticallyCenteredY = startY + (chunk.headerHeight - layout.height) / 2f
                    canvas.save()
                    canvas.translate(x + chunk.padH, verticallyCenteredY)
                    layout.draw(canvas)
                    canvas.restore()
                    x += chunk.colWidths[c]
                }

                var currY = startY + chunk.headerHeight
                canvas.drawLine(startX, currY, startX + contentWidth, currY, borderPaint)

                chunk.rows.forEachIndexed { rIndex, rowLayouts ->
                    val rowH = chunk.rowHeights[rIndex]
                    if (rIndex % 2 == 1 && !palette.editorialMode) {
                        canvas.drawRect(startX, currY, startX + contentWidth, currY + rowH, zebraPaint)
                    }
                    x = startX
                    for (c in rowLayouts.indices) {
                        val layout = rowLayouts[c]
                        canvas.save()
                        canvas.translate(x + chunk.padH, currY + chunk.padV)
                        layout.draw(canvas)
                        canvas.restore()
                        x += chunk.colWidths[c]
                    }
                    currY += rowH
                    if (rIndex < chunk.rows.lastIndex) {
                        canvas.drawLine(startX, currY, startX + contentWidth, currY, linePaint)
                    }
                }

                // Crisp vertical column gridlines in editorial mode (matches Ivory Paper table)
                if (palette.editorialMode && chunk.colWidths.size > 1) {
                    var vx = startX
                    for (c in 0 until chunk.colWidths.lastIndex) {
                        vx += chunk.colWidths[c]
                        canvas.drawLine(vx, startY, vx, startY + chunk.height, linePaint)
                    }
                }
                canvas.restore()

                canvas.drawRoundRect(totalRect, radius, radius, borderPaint)
            }

            is DrawableChunk.ImageChunk -> {
                val left = startX + chunk.xOffset
                val rect = RectF(left, startY, left + chunk.drawWidth, startY + chunk.drawHeight)
                val clipPath = Path().apply {
                    addRoundRect(rect, chunk.cornerRadius, chunk.cornerRadius, Path.Direction.CW)
                }
                val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.save()
                canvas.clipPath(clipPath)
                if (!chunk.bitmap.isRecycled) {
                    canvas.drawBitmap(chunk.bitmap, chunk.srcRect, rect, bitmapPaint)
                }
                canvas.restore()

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = chunk.borderColor
                    strokeWidth = max(0.75f, 0.85f * scale)
                }
                canvas.drawRoundRect(rect, chunk.cornerRadius, chunk.cornerRadius, borderPaint)

                if (chunk.captionLayout != null) {
                    canvas.save()
                    canvas.translate(left, startY + chunk.drawHeight + chunk.captionGap)
                    chunk.captionLayout.draw(canvas)
                    canvas.restore()
                }
            }

            is DrawableChunk.DividerChunk -> {
                val lineY = startY + chunk.height / 2f
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = chunk.color
                    strokeWidth = chunk.strokeWidth
                }
                canvas.drawLine(startX, lineY, startX + contentWidth, lineY, divPaint)
            }
        }
    }

    private fun makeTextPaint(
        typeface: Typeface,
        size: Float,
        color: Int,
        bold: Boolean = false,
        italic: Boolean = false,
    ): TextPaint {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return TextPaint(TEXT_PAINT_FLAGS).apply {
            this.typeface = if (style == Typeface.NORMAL) typeface else Typeface.create(typeface, style)
            this.isFakeBoldText = bold
            this.textSize = size
            this.color = color
        }
    }

    private fun makeStaticLayout(
        text: CharSequence,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        lineMult: Float = 1.24f,
    ): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setLineSpacing(2f, lineMult)
            .setIncludePad(false)
            .build()

    private fun buildSpanned(
        spans: List<InlineSpan>,
        fonts: Fonts,
        palette: PaperPalette,
        strongColor: Int,
        forceBold: Boolean = false,
    ): CharSequence {
        val ssb = SpannableStringBuilder()
        for (span in spans) {
            val start = ssb.length
            ssb.append(span.text)
            val end = ssb.length
            if (end <= start) continue

            if (span.code) {
                ssb.setSpan(CustomTypefaceSpan(fonts.mono), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(BackgroundColorSpan(palette.codeBg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(RelativeSizeSpan(0.9f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (span.sup) {
                ssb.setSpan(SuperscriptSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(RelativeSizeSpan(0.72f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (span.sub) {
                ssb.setSpan(SubscriptSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(RelativeSizeSpan(0.72f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

            val isBold = span.bold || forceBold
            if (isBold && span.italic) {
                ssb.setSpan(StyleSpan(Typeface.BOLD_ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(FakeBoldSpan(strongColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (isBold) {
                ssb.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(FakeBoldSpan(strongColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (span.italic) {
                ssb.setSpan(StyleSpan(Typeface.ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return ssb
    }

    private fun buildTableCellSpanned(
        spans: List<InlineSpan>,
        fonts: Fonts,
        palette: PaperPalette,
        strongColor: Int,
        paint: TextPaint,
        scale: Float,
    ): CharSequence {
        val parsedLines = splitSpansIntoLines(spans).map(::parseTableCellLine)
        if (parsedLines.none { it.marker != null }) {
            return buildSpanned(spans, fonts, palette, strongColor)
        }
        val ssb = SpannableStringBuilder()
        parsedLines.forEachIndexed { idx, line ->
            val paraStart = ssb.length
            val marker = line.marker
            if (marker != null) {
                val prefix = "$marker "
                ssb.append(prefix)
                ssb.setSpan(StyleSpan(Typeface.BOLD), paraStart, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(FakeBoldSpan(strongColor), paraStart, ssb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                val body = buildSpanned(line.bodySpans, fonts, palette, strongColor)
                ssb.append(body)
                val paraEnd = ssb.length
                val firstMargin = (line.depth * 11f * scale).toInt()
                val markerW = paint.measureText(prefix).toInt().coerceAtLeast((8f * scale).toInt())
                ssb.setSpan(
                    LeadingMarginSpan.Standard(firstMargin, firstMargin + markerW),
                    paraStart,
                    paraEnd,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            } else {
                ssb.append(buildSpanned(line.bodySpans, fonts, palette, strongColor))
            }
            if (idx < parsedLines.lastIndex) {
                ssb.append('\n')
            }
        }
        return ssb
    }

    private class CustomTypefaceSpan(private val customTypeface: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) {
            tp.typeface = customTypeface
        }

        override fun updateMeasureState(tp: TextPaint) {
            tp.typeface = customTypeface
        }
    }

    /**
     * Guarantees unmistakable bold rendering on static Regular .ttf assets across all Android API levels.
     */
    private class FakeBoldSpan(private val colorInt: Int) : MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) {
            tp.isFakeBoldText = true
            tp.color = colorInt
        }

        override fun updateMeasureState(tp: TextPaint) {
            tp.isFakeBoldText = true
        }
    }
}
