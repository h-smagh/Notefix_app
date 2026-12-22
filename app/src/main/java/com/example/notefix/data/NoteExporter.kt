package com.example.notefix.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.NoteBlock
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
    private const val STUDY_MARGIN_RATIO = 0.24f

    private const val IMAGE_WIDTH = 1200
    private const val IMAGE_PADDING_H = 68f
    private const val IMAGE_PADDING_V = 66f
    private const val IMAGE_SCALE = 1.9f
    private const val MAX_IMAGE_HEIGHT = 8200

    private val CITATION_REGEX = Regex(" ?\\[\\d+(?:\\s*[,–-]\\s*\\d+)*\\]")

    data class PaperPalette(
        val bg: Int,
        val marginBandBg: Int?,
        val marginDivider: Int?,
        val marginCueLine: Int?,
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
    )

    fun paletteFor(style: ExportPaperStyle): PaperPalette = when (style) {
        ExportPaperStyle.IVORY -> PaperPalette(
            bg = Color.parseColor("#FAF6EE"),
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            dotGridColor = null,
            accentBar = Color.parseColor("#4A4366"),
            cardBg = Color.parseColor("#FFFEFA"),
            headerBg = Color.parseColor("#EFECE2"),
            zebraBg = Color.parseColor("#F4F0E6"),
            mathBg = Color.parseColor("#F2EEE4"),
            codeBg = Color.parseColor("#E9E4D8"),
            border = Color.parseColor("#D8D1C2"),
            borderSubtle = Color.parseColor("#E8E2D5"),
            textPrimary = Color.parseColor("#211E2B"),
            textBody = Color.parseColor("#34303F"),
            textMuted = Color.parseColor("#78726A"),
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

        ExportPaperStyle.STUDY_MARGIN -> PaperPalette(
            bg = Color.parseColor("#FBF7F0"),
            marginBandBg = Color.parseColor("#EFE5D2"),
            marginDivider = Color.parseColor("#D1BFA2"),
            marginCueLine = Color.parseColor("#E2D5BF"),
            dotGridColor = null,
            accentBar = Color.parseColor("#966D3F"),
            cardBg = Color.parseColor("#FFFCF6"),
            headerBg = Color.parseColor("#F1E8DA"),
            zebraBg = Color.parseColor("#F6EFE3"),
            mathBg = Color.parseColor("#F4EDE1"),
            codeBg = Color.parseColor("#E9DFCE"),
            border = Color.parseColor("#D8CCB8"),
            borderSubtle = Color.parseColor("#E7DDD0"),
            textPrimary = Color.parseColor("#2B231A"),
            textBody = Color.parseColor("#3D3327"),
            textMuted = Color.parseColor("#837360"),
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

        ExportPaperStyle.SOFT_SAGE -> PaperPalette(
            bg = Color.parseColor("#F2F6F3"),
            marginBandBg = null,
            marginDivider = null,
            marginCueLine = null,
            dotGridColor = null,
            accentBar = Color.parseColor("#4B6B5A"),
            cardBg = Color.parseColor("#F9FCFA"),
            headerBg = Color.parseColor("#E3ECE6"),
            zebraBg = Color.parseColor("#ECF2EE"),
            mathBg = Color.parseColor("#E7EFEA"),
            codeBg = Color.parseColor("#DCE7E0"),
            border = Color.parseColor("#C7D6CC"),
            borderSubtle = Color.parseColor("#DCE7DF"),
            textPrimary = Color.parseColor("#1D2A23"),
            textBody = Color.parseColor("#2E3D35"),
            textMuted = Color.parseColor("#687A70"),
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
    }

    private class Fonts(context: Context) {
        val sans: Typeface = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.SANS_SERIF
        val editorial: Typeface = ResourcesCompat.getFont(context, R.font.lora) ?: Typeface.SERIF
        val serif: Typeface = ResourcesCompat.getFont(context, R.font.source_serif_4) ?: Typeface.SERIF
        val mono: Typeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

        fun bodyFor(style: ExportFontStyle): Typeface = when (style) {
            ExportFontStyle.SANS -> sans
            ExportFontStyle.EDITORIAL -> editorial
            ExportFontStyle.SERIF -> serif
            ExportFontStyle.MONO -> mono
        }
    }

    private sealed class DrawableChunk(val height: Float, val spacingAfter: Float) {
        class HeaderChunk(
            val titleLayout: StaticLayout,
            val dividerColor: Int,
            val accentColor: Int,
            val spacingAfterDivider: Float,
            spacingAfter: Float,
        ) : DrawableChunk(titleLayout.height + spacingAfterDivider + 2f, spacingAfter)

        class HeadingChunk(
            val level: Int,
            val layout: StaticLayout,
            val accentColor: Int,
            val dividerColor: Int,
            val barWidth: Float,
            val barGap: Float,
            val h1DividerGap: Float,
            spacingAfter: Float,
        ) : DrawableChunk(
            height = if (level == 1) layout.height + h1DividerGap + 1f else layout.height.toFloat(),
            spacingAfter = spacingAfter,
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
            if (currentPage.isNotEmpty() && y + chunk.height > maxY && chunk.height <= usableHeight) {
                pages.add(currentPage)
                currentPage = mutableListOf()
                y = topY
            }
            currentPage.add(PlacedChunk(chunk, y))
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
        counterPrefix: String = "Page",
    ) {
        canvas.drawColor(palette.bg)

        // Subtle notebook dot grid (Dot Grid paper style)
        palette.dotGridColor?.let { dotColor ->
            drawDotGrid(canvas, pageWidth, pageHeight, dotColor, spacing = 18f, radius = 0.85f)
        }

        // Study Margin side annotation band + ruled note cue lines
        val marginBandBg = palette.marginBandBg
        if (marginBandBg != null) {
            val bandX = pageWidth * (1f - STUDY_MARGIN_RATIO)
            val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = marginBandBg }
            canvas.drawRect(bandX, 0f, pageWidth, pageHeight, bandPaint)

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

            palette.marginDivider?.let { divColor ->
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = divColor
                    strokeWidth = 1f
                }
                canvas.drawLine(bandX, 0f, bandX, pageHeight, divPaint)
            }
        }

        // Top accent bar
        if (config.showAccentBar) {
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentBar }
            canvas.drawRect(0f, 0f, pageWidth, 4.5f, barPaint)
        }

        // Subtle footer rule
        val rightEdge = if (palette.marginBandBg != null) {
            pageWidth * (1f - STUDY_MARGIN_RATIO) - 18f
        } else {
            pageWidth - marginH
        }
        val footerRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.borderSubtle
            strokeWidth = 0.6f
        }
        canvas.drawLine(marginH, pageHeight - 32f, rightEdge, pageHeight - 32f, footerRulePaint)

        // Footer text
        val footerParts = mutableListOf("NoteFix")
        if (config.showTimestamps) footerParts.add(dateLabel)
        val leftFooter = footerParts.joinToString("  •  ")

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.sans
            textSize = 7.8f
            color = palette.textMuted
        }
        val footerY = pageHeight - 17.5f
        canvas.drawText(leftFooter, marginH, footerY, footerPaint)

        if (config.showPageNumbers) {
            val label = "$counterPrefix $pageNum of $totalPages"
            val w = footerPaint.measureText(label)
            canvas.drawText(label, max(marginH, rightEdge - w), footerY, footerPaint)
        }
    }

    private fun contentWidthForPage(pageWidth: Float, palette: PaperPalette): Float {
        return if (palette.marginBandBg != null) {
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
            blocks = prepared,
            title = title,
            contentWidth = contentWidth,
            scale = config.textSize.scale,
            fonts = fonts,
            bodyFont = fonts.bodyFor(config.fontStyle),
            palette = palette,
            includeHeader = config.showHeader,
        )
        val pages = paginateChunks(chunks, PDF_MARGIN_TOP, pageHeight - PDF_MARGIN_BOTTOM)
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
        previewWidthPx: Int = 720,
        counterPrefix: String = "Page",
    ): List<Bitmap> {
        val fonts = Fonts(context)
        val palette = paletteFor(config.paperStyle)
        val pageWidthPt = config.pageSize.widthPt.toFloat()
        val pageHeightPt = config.pageSize.heightPt.toFloat()
        val contentWidthPt = contentWidthForPage(pageWidthPt, palette)
        val prepared = prepareBlocks(blocks, config.showSourceCitations)
        val chunks = buildChunks(
            blocks = prepared,
            title = title,
            contentWidth = contentWidthPt,
            scale = config.textSize.scale,
            fonts = fonts,
            bodyFont = fonts.bodyFor(config.fontStyle),
            palette = palette,
            includeHeader = config.showHeader,
        )
        val pages = paginateChunks(chunks, PDF_MARGIN_TOP, pageHeightPt - PDF_MARGIN_BOTTOM)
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
        targetWidth: Int = 1080,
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
        val cards = renderPngCardPages(context, blocks, title, config, targetWidth = 1080)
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
        val cards = renderPngCardPages(context, blocks, title, config, targetWidth = 1080)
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
        targetWidth: Int = IMAGE_WIDTH,
    ): Bitmap {
        val fonts = Fonts(context)
        val palette = paletteFor(config.paperStyle)
        val ratio = targetWidth.toFloat() / IMAGE_WIDTH.toFloat()
        val scale = IMAGE_SCALE * config.textSize.scale * ratio
        val padH = IMAGE_PADDING_H * ratio
        val padV = IMAGE_PADDING_V * ratio
        val marginBandWidth = if (palette.marginBandBg != null) targetWidth * STUDY_MARGIN_RATIO else 0f
        val contentWidth = max(120f, targetWidth - padH - if (marginBandWidth > 0f) marginBandWidth + 32f * ratio else padH)

        val prepared = prepareBlocks(blocks, config.showSourceCitations)
        val chunks = buildChunks(
            blocks = prepared,
            title = title,
            contentWidth = contentWidth,
            scale = scale,
            fonts = fonts,
            bodyFont = fonts.bodyFor(config.fontStyle),
            palette = palette,
            includeHeader = config.showHeader,
        )

        val bodyHeight = chunks.sumOf { (it.height + it.spacingAfter).toDouble() }.toFloat()
        val footerHeight = 62f * ratio
        val rawHeight = ceil((padV * 2f + bodyHeight + footerHeight).toDouble()).toInt()
        val maxH = (MAX_IMAGE_HEIGHT * ratio).toInt().coerceAtLeast(360)
        val height = rawHeight.coerceIn((360 * ratio).toInt().coerceAtLeast(240), maxH)

        val bitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(palette.bg)

        palette.dotGridColor?.let { dotColor ->
            drawDotGrid(canvas, targetWidth.toFloat(), height.toFloat(), dotColor, spacing = 36f * ratio, radius = max(1f, 1.8f * ratio))
        }

        val marginBandBg = palette.marginBandBg
        if (marginBandBg != null) {
            val bandX = targetWidth - marginBandWidth
            val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = marginBandBg }
            canvas.drawRect(bandX, 0f, targetWidth.toFloat(), height.toFloat(), bandPaint)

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

            palette.marginDivider?.let { divColor ->
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = divColor
                    strokeWidth = max(1f, 2f * ratio)
                }
                canvas.drawLine(bandX, 0f, bandX, height.toFloat(), divPaint)
            }
        }

        if (config.showAccentBar) {
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentBar }
            canvas.drawRect(0f, 0f, targetWidth.toFloat(), max(3f, 10f * ratio), barPaint)
        }

        var y = padV
        for (chunk in chunks) {
            if (y + chunk.height > height - padV * 0.55f - footerHeight * 0.4f) break
            drawChunk(canvas, chunk, padH, y, contentWidth, scale)
            y += chunk.height + chunk.spacingAfter
        }

        // Footer rule + brand mark
        val ruleY = height - 66f * ratio
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.borderSubtle
            strokeWidth = max(0.8f, 1.4f * ratio)
        }
        canvas.drawLine(padH, ruleY, padH + contentWidth, ruleY, rulePaint)

        val footerParts = mutableListOf("NoteFix")
        if (config.showTimestamps) footerParts.add(currentDateLabel())
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.sans
            textSize = 18f * ratio
            color = palette.textMuted
        }
        canvas.drawText(footerParts.joinToString("  •  "), padH, height - 32f * ratio, footerPaint)

        return bitmap
    }

    fun exportPng(
        context: Context,
        blocks: List<NoteBlock>,
        title: String,
        config: ExportConfig,
        outputStream: OutputStream,
    ) {
        val bitmap = renderPngBitmap(context, blocks, title, config, IMAGE_WIDTH)
        try {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } finally {
            bitmap.recycle()
        }
    }

    private fun buildChunks(
        blocks: List<NoteBlock>,
        title: String,
        contentWidth: Float,
        scale: Float,
        fonts: Fonts,
        bodyFont: Typeface,
        palette: PaperPalette,
        includeHeader: Boolean,
    ): List<DrawableChunk> {
        val chunks = mutableListOf<DrawableChunk>()
        val wInt = max(1, contentWidth.toInt())

        if (includeHeader && title.isNotBlank()) {
            val headerPaint = makeTextPaint(bodyFont, 16f * scale, palette.textPrimary, bold = true)
            val titleLayout = makeStaticLayout(title.trim(), headerPaint, wInt, Layout.Alignment.ALIGN_NORMAL)
            chunks.add(
                DrawableChunk.HeaderChunk(
                    titleLayout = titleLayout,
                    dividerColor = palette.border,
                    accentColor = palette.accentBar,
                    spacingAfterDivider = 8f * scale,
                    spacingAfter = 13f * scale,
                )
            )
        }

        for (block in blocks) {
            when (block) {
                is NoteBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 18f
                        2 -> 14.8f
                        3 -> 13.4f
                        4 -> 12.2f
                        else -> 11.4f
                    } * scale
                    val barW = if (block.level == 2) 3f * scale else 0f
                    val barGap = if (block.level == 2) 7f * scale else 0f
                    val availW = max(1, (contentWidth - barW - barGap).toInt())
                    val paint = makeTextPaint(bodyFont, size, palette.textPrimary, bold = true)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary, forceBold = true)
                    val layout = makeStaticLayout(spanned, paint, availW, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(
                        DrawableChunk.HeadingChunk(
                            level = block.level,
                            layout = layout,
                            accentColor = palette.accentBar,
                            dividerColor = palette.border,
                            barWidth = barW,
                            barGap = barGap,
                            h1DividerGap = 5f * scale,
                            spacingAfter = if (block.level <= 2) 8f * scale else 6.5f * scale,
                        )
                    )
                }

                is NoteBlock.Paragraph -> {
                    val paint = makeTextPaint(bodyFont, 10.6f * scale, palette.textBody)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, paint, wInt, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(DrawableChunk.TextChunk(layout, 0f, spacingAfter = 8f * scale))
                }

                is NoteBlock.MathBlock -> {
                    val padH = 13f * scale
                    val padV = 9.5f * scale
                    val barW = 3f * scale
                    val innerW = max(1, (contentWidth - barW - padH * 2f).toInt())
                    val paint = makeTextPaint(fonts.editorial, 11.8f * scale, palette.textPrimary)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, paint, innerW, Layout.Alignment.ALIGN_CENTER)
                    chunks.add(
                        DrawableChunk.AccentedBoxChunk(
                            layout = layout,
                            padH = padH,
                            padV = padV,
                            bgColor = palette.mathBg,
                            borderColor = palette.borderSubtle,
                            accentColor = palette.accentBar,
                            barWidth = barW,
                            cornerRadius = 6f * scale,
                            spacingAfter = 9f * scale,
                        )
                    )
                }

                is NoteBlock.Quote -> {
                    val padH = 12f * scale
                    val padV = 8f * scale
                    val barW = 3f * scale
                    val innerW = max(1, (contentWidth - barW - padH * 2f).toInt())
                    val paint = makeTextPaint(fonts.editorial, 10.2f * scale, palette.textMuted, italic = true)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, paint, innerW, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(
                        DrawableChunk.AccentedBoxChunk(
                            layout = layout,
                            padH = padH,
                            padV = padV,
                            bgColor = palette.mathBg,
                            borderColor = null,
                            accentColor = palette.accentBar,
                            barWidth = barW,
                            cornerRadius = 5f * scale,
                            spacingAfter = 8f * scale,
                        )
                    )
                }

                is NoteBlock.ListItem -> {
                    val indent = block.depth * 14f * scale
                    val markerWidth = (if (block.ordered) 17f else 11f) * scale
                    val textOffset = indent + markerWidth
                    val availW = max(1, (contentWidth - textOffset).toInt())

                    val markerPaint = makeTextPaint(
                        bodyFont,
                        10.4f * scale,
                        if (block.ordered) palette.accentBar else palette.textMuted,
                        bold = block.ordered,
                    )
                    val bodyPaint = makeTextPaint(bodyFont, 10.4f * scale, palette.textBody)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, bodyPaint, availW, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(
                        DrawableChunk.ListChunk(
                            marker = block.marker,
                            markerPaint = markerPaint,
                            markerOffset = indent,
                            textLayout = layout,
                            textOffset = textOffset,
                            spacingAfter = 5.5f * scale,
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

                    val padH = 6.5f * scale
                    val padV = 5.5f * scale
                    val headerPaint = makeTextPaint(bodyFont, 9.2f * scale, palette.textPrimary, bold = true)
                    val cellPaint = makeTextPaint(bodyFont, 9.2f * scale, palette.textBody)

                    val headerLayouts = (0 until colCount).map { c ->
                        val cellW = max(1, (colWidths[c] - padH * 2f).toInt())
                        val spans = block.headers.getOrNull(c).orEmpty()
                        val spanned = buildSpanned(spans, fonts, palette, palette.textPrimary, forceBold = true)
                        makeStaticLayout(spanned, headerPaint, cellW, Layout.Alignment.ALIGN_NORMAL)
                    }
                    val headerHeight = (headerLayouts.maxOfOrNull { it.height } ?: 0) + padV * 2f

                    val rowLayouts = block.rows.map { row ->
                        (0 until colCount).map { c ->
                            val cellW = max(1, (colWidths[c] - padH * 2f).toInt())
                            val spans = row.getOrNull(c).orEmpty()
                            val spanned = buildSpanned(spans, fonts, palette, palette.textPrimary)
                            makeStaticLayout(spanned, cellPaint, cellW, Layout.Alignment.ALIGN_NORMAL)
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
                canvas.save()
                canvas.translate(startX, startY)
                chunk.titleLayout.draw(canvas)
                canvas.restore()

                val lineY = startY + chunk.titleLayout.height + chunk.spacingAfterDivider
                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = chunk.dividerColor
                    strokeWidth = max(0.8f, 0.9f * scale)
                }
                canvas.drawLine(startX, lineY, startX + contentWidth, lineY, divPaint)

                // Crisp short accent underline segment on the left
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = chunk.accentColor
                    strokeWidth = max(1.6f, 2f * scale)
                }
                canvas.drawLine(startX, lineY, startX + minOf(48f * scale, contentWidth * 0.25f), lineY, accentPaint)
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

                if (chunk.level == 1) {
                    val lineY = startY + chunk.layout.height + chunk.h1DividerGap
                    val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = chunk.dividerColor
                        strokeWidth = max(0.8f, 0.85f * scale)
                    }
                    canvas.drawLine(startX, lineY, startX + contentWidth, lineY, divPaint)
                }
            }

            is DrawableChunk.TextChunk -> {
                canvas.save()
                canvas.translate(startX + chunk.xOffset, startY)
                chunk.layout.draw(canvas)
                canvas.restore()
            }

            is DrawableChunk.ListChunk -> {
                val baseline = startY - chunk.textLayout.paint.fontMetrics.ascent
                canvas.drawText(chunk.marker, startX + chunk.markerOffset, baseline, chunk.markerPaint)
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
                val radius = 5.5f * scale
                val totalRect = RectF(startX, startY, startX + contentWidth, startY + chunk.height)

                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
                val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.headerBg }
                val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.zebraBg }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.border
                    style = Paint.Style.STROKE
                    strokeWidth = max(0.8f, 0.85f * scale)
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.borderSubtle
                    strokeWidth = max(0.7f, 0.65f * scale)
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
                    val bottomAlignedY = startY + chunk.headerHeight - chunk.padV - layout.height
                    canvas.save()
                    canvas.translate(x + chunk.padH, bottomAlignedY)
                    layout.draw(canvas)
                    canvas.restore()
                    x += chunk.colWidths[c]
                }

                var currY = startY + chunk.headerHeight
                canvas.drawLine(startX, currY, startX + contentWidth, currY, borderPaint)

                chunk.rows.forEachIndexed { rIndex, rowLayouts ->
                    val rowH = chunk.rowHeights[rIndex]
                    if (rIndex % 2 == 1) {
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
                canvas.restore()

                canvas.drawRoundRect(totalRect, radius, radius, borderPaint)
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
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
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
    ): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(alignment)
            .setLineSpacing(2f, 1.24f)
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
