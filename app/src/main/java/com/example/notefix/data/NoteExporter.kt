package com.example.notefix.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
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
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Renders structured NoteFix blocks cleanly to multi-page vector PDF documents
 * and high-resolution PNG images using the bundled Plus Jakarta Sans, Source Serif 4,
 * and JetBrains Mono typefaces.
 */
object NoteExporter {

    private const val PDF_PAGE_WIDTH = 595   // A4 width in points
    private const val PDF_PAGE_HEIGHT = 842  // A4 height in points
    private const val PDF_MARGIN_H = 42f
    private const val PDF_MARGIN_TOP = 46f
    private const val PDF_MARGIN_BOTTOM = 44f

    private const val IMAGE_WIDTH = 1200
    private const val IMAGE_PADDING_H = 72f
    private const val IMAGE_PADDING_V = 68f
    private const val IMAGE_SCALE = 1.95f
    private const val MAX_IMAGE_HEIGHT = 8000

    private data class ExportPalette(
        val bg: Int,
        val cardBg: Int,
        val headerBg: Int,
        val mathBg: Int,
        val codeBg: Int,
        val border: Int,
        val borderSubtle: Int,
        val textPrimary: Int,
        val textBody: Int,
        val textMuted: Int,
    )

    private val LightPalette = ExportPalette(
        bg = Color.WHITE,
        cardBg = Color.parseColor("#FFFFFF"),
        headerBg = Color.parseColor("#EFF2F8"),
        mathBg = Color.parseColor("#F2F1F6"),
        codeBg = Color.parseColor("#EAE7F2"),
        border = Color.parseColor("#D5DCE8"),
        borderSubtle = Color.parseColor("#E6EAF2"),
        textPrimary = Color.parseColor("#1E1B2B"),
        textBody = Color.parseColor("#2E2B3D"),
        textMuted = Color.parseColor("#7B7791"),
    )

    private val DarkPalette = ExportPalette(
        bg = Color.parseColor("#121118"),
        cardBg = Color.parseColor("#1A1822"),
        headerBg = Color.parseColor("#221F2D"),
        mathBg = Color.parseColor("#201D2B"),
        codeBg = Color.parseColor("#2B263B"),
        border = Color.parseColor("#353046"),
        borderSubtle = Color.parseColor("#262234"),
        textPrimary = Color.parseColor("#F0EEF6"),
        textBody = Color.parseColor("#DCD8E8"),
        textMuted = Color.parseColor("#8E87AB"),
    )

    private class Fonts(context: Context) {
        val sans: Typeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val serif: Typeface = ResourcesCompat.getFont(context, R.font.source_serif_4) ?: Typeface.SERIF
        val mono: Typeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    }

    private sealed class DrawableChunk(val height: Float, val spacingAfter: Float) {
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

        class BoxedTextChunk(
            val layout: StaticLayout,
            val padH: Float,
            val padV: Float,
            val bgColor: Int,
            val borderColor: Int,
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
            val palette: ExportPalette,
            spacingAfter: Float,
        ) : DrawableChunk(headerHeight + rowHeights.sum(), spacingAfter)
    }

    fun exportPdf(
        context: Context,
        blocks: List<NoteBlock>,
        outputStream: OutputStream,
    ) {
        val fonts = Fonts(context)
        val palette = LightPalette
        val contentWidth = PDF_PAGE_WIDTH - PDF_MARGIN_H * 2f
        val chunks = buildChunks(blocks, contentWidth, 1f, fonts, palette)

        val document = PdfDocument()
        val maxContentY = PDF_PAGE_HEIGHT - PDF_MARGIN_BOTTOM
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = page.canvas
        canvas.drawColor(palette.bg)
        var y = PDF_MARGIN_TOP

        fun drawFooter(target: Canvas, num: Int) {
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.sans
                textSize = 8.5f
                color = palette.textMuted
            }
            target.drawText("NoteFix", PDF_MARGIN_H, PDF_PAGE_HEIGHT - 20f, footerPaint)
            val label = "Page $num"
            val w = footerPaint.measureText(label)
            target.drawText(label, PDF_PAGE_WIDTH - PDF_MARGIN_H - w, PDF_PAGE_HEIGHT - 20f, footerPaint)
        }

        fun nextPage() {
            drawFooter(canvas, pageNumber)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(
                PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNumber).create()
            )
            canvas = page.canvas
            canvas.drawColor(palette.bg)
            y = PDF_MARGIN_TOP
        }

        for (chunk in chunks) {
            val usableHeight = maxContentY - PDF_MARGIN_TOP
            if (y > PDF_MARGIN_TOP && y + chunk.height > maxContentY && chunk.height <= usableHeight) {
                nextPage()
            }
            drawChunk(canvas, chunk, PDF_MARGIN_H, y, contentWidth, 1f)
            y += chunk.height + chunk.spacingAfter
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)
        try {
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    fun exportPng(
        context: Context,
        blocks: List<NoteBlock>,
        darkMode: Boolean,
        outputStream: OutputStream,
    ) {
        val fonts = Fonts(context)
        val palette = if (darkMode) DarkPalette else LightPalette
        val contentWidth = IMAGE_WIDTH - IMAGE_PADDING_H * 2f
        val chunks = buildChunks(blocks, contentWidth, IMAGE_SCALE, fonts, palette)

        val bodyHeight = chunks.sumOf { (it.height + it.spacingAfter).toDouble() }.toFloat()
        val footerHeight = 54f
        val rawHeight = ceil((IMAGE_PADDING_V * 2f + bodyHeight + footerHeight).toDouble()).toInt()
        val height = rawHeight.coerceIn(360, MAX_IMAGE_HEIGHT)

        val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(palette.bg)

            // Soft framed card backdrop
            val cardRect = RectF(28f, 28f, IMAGE_WIDTH - 28f, height - 28f)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.border
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(cardRect, 24f, 24f, cardPaint)
            canvas.drawRoundRect(cardRect, 24f, 24f, borderPaint)

            var y = IMAGE_PADDING_V
            for (chunk in chunks) {
                if (y + chunk.height > height - IMAGE_PADDING_V - footerHeight / 2f) break
                drawChunk(canvas, chunk, IMAGE_PADDING_H, y, contentWidth, IMAGE_SCALE)
                y += chunk.height + chunk.spacingAfter
            }

            // Quiet footer brand mark
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.sans
                textSize = 20f
                color = palette.textMuted
            }
            canvas.drawText("Formatted with NoteFix", IMAGE_PADDING_H, height - 48f, footerPaint)

            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } finally {
            bitmap.recycle()
        }
    }

    private fun buildChunks(
        blocks: List<NoteBlock>,
        contentWidth: Float,
        scale: Float,
        fonts: Fonts,
        palette: ExportPalette,
    ): List<DrawableChunk> {
        val chunks = mutableListOf<DrawableChunk>()
        val wInt = max(1, contentWidth.toInt())

        for (block in blocks) {
            when (block) {
                is NoteBlock.Heading -> {
                    val size = when (block.level) {
                        1 -> 20f
                        2 -> 16f
                        3 -> 14.5f
                        4 -> 13f
                        else -> 12f
                    } * scale
                    val paint = makeTextPaint(fonts.sans, size, palette.textPrimary, bold = true)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary, forceBold = true)
                    val layout = makeStaticLayout(spanned, paint, wInt, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(DrawableChunk.TextChunk(layout, 0f, spacingAfter = 8f * scale))
                }

                is NoteBlock.Paragraph -> {
                    val paint = makeTextPaint(fonts.sans, 11.2f * scale, palette.textBody)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, paint, wInt, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(DrawableChunk.TextChunk(layout, 0f, spacingAfter = 9f * scale))
                }

                is NoteBlock.MathBlock -> {
                    val padH = 14f * scale
                    val padV = 10f * scale
                    val innerW = max(1, (contentWidth - padH * 2f).toInt())
                    val paint = makeTextPaint(fonts.serif, 12.5f * scale, palette.textPrimary)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, paint, innerW, Layout.Alignment.ALIGN_CENTER)
                    chunks.add(
                        DrawableChunk.BoxedTextChunk(
                            layout = layout,
                            padH = padH,
                            padV = padV,
                            bgColor = palette.mathBg,
                            borderColor = palette.border,
                            cornerRadius = 7f * scale,
                            spacingAfter = 10f * scale,
                        )
                    )
                }

                is NoteBlock.Quote -> {
                    val padH = 14f * scale
                    val padV = 9f * scale
                    val innerW = max(1, (contentWidth - padH * 2f).toInt())
                    val paint = makeTextPaint(fonts.sans, 10.8f * scale, palette.textMuted, italic = true)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, paint, innerW, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(
                        DrawableChunk.BoxedTextChunk(
                            layout = layout,
                            padH = padH,
                            padV = padV,
                            bgColor = palette.mathBg,
                            borderColor = palette.border,
                            cornerRadius = 7f * scale,
                            spacingAfter = 9f * scale,
                        )
                    )
                }

                is NoteBlock.ListItem -> {
                    val indent = block.depth * 16f * scale
                    val markerWidth = (if (block.ordered) 18f else 12f) * scale
                    val textOffset = indent + markerWidth
                    val availW = max(1, (contentWidth - textOffset).toInt())

                    val markerPaint = makeTextPaint(
                        fonts.sans,
                        11f * scale,
                        palette.textMuted,
                        bold = block.ordered,
                    )
                    val bodyPaint = makeTextPaint(fonts.sans, 11f * scale, palette.textBody)
                    val spanned = buildSpanned(block.spans, fonts, palette, palette.textPrimary)
                    val layout = makeStaticLayout(spanned, bodyPaint, availW, Layout.Alignment.ALIGN_NORMAL)
                    chunks.add(
                        DrawableChunk.ListChunk(
                            marker = block.marker,
                            markerPaint = markerPaint,
                            markerOffset = indent,
                            textLayout = layout,
                            textOffset = textOffset,
                            spacingAfter = 6f * scale,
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

                    val padH = 7f * scale
                    val padV = 6f * scale
                    val headerPaint = makeTextPaint(fonts.sans, 9.5f * scale, palette.textPrimary, bold = true)
                    val cellPaint = makeTextPaint(fonts.sans, 9.5f * scale, palette.textBody)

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
                            spacingAfter = 12f * scale,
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

            is DrawableChunk.BoxedTextChunk -> {
                val rect = RectF(startX, startY, startX + contentWidth, startY + chunk.height)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chunk.bgColor }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = chunk.borderColor
                    style = Paint.Style.STROKE
                    strokeWidth = max(1f, 0.9f * scale)
                }
                canvas.drawRoundRect(rect, chunk.cornerRadius, chunk.cornerRadius, bgPaint)
                canvas.drawRoundRect(rect, chunk.cornerRadius, chunk.cornerRadius, borderPaint)
                canvas.save()
                canvas.translate(startX + chunk.padH, startY + chunk.padV)
                chunk.layout.draw(canvas)
                canvas.restore()
            }

            is DrawableChunk.TableChunk -> {
                val palette = chunk.palette
                val radius = 6f * scale
                val totalRect = RectF(startX, startY, startX + contentWidth, startY + chunk.height)

                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
                val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.headerBg }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.border
                    style = Paint.Style.STROKE
                    strokeWidth = max(1f, 0.9f * scale)
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.borderSubtle
                    strokeWidth = max(0.8f, 0.7f * scale)
                }

                canvas.drawRoundRect(totalRect, radius, radius, bgPaint)

                // Header background fill
                val headerRect = RectF(startX, startY, startX + contentWidth, startY + chunk.headerHeight)
                canvas.save()
                val clipPath = android.graphics.Path().apply {
                    addRoundRect(totalRect, radius, radius, android.graphics.Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                canvas.drawRect(headerRect, headerBgPaint)

                // Draw headers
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

                // Divider under header
                var currY = startY + chunk.headerHeight
                canvas.drawLine(startX, currY, startX + contentWidth, currY, borderPaint)

                // Draw rows
                chunk.rows.forEachIndexed { rIndex, rowLayouts ->
                    x = startX
                    for (c in rowLayouts.indices) {
                        val layout = rowLayouts[c]
                        canvas.save()
                        canvas.translate(x + chunk.padH, currY + chunk.padV)
                        layout.draw(canvas)
                        canvas.restore()
                        x += chunk.colWidths[c]
                    }
                    currY += chunk.rowHeights[rIndex]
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
        palette: ExportPalette,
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
                ssb.setSpan(ForegroundColorSpan(strongColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else if (isBold) {
                ssb.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                ssb.setSpan(ForegroundColorSpan(strongColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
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
}
