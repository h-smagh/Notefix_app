package com.example.notefix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.PlusJakartaSansFamily
import com.example.notefix.ui.theme.SourceSerifMathFamily

@Composable
fun NotePreview(
    blocks: List<NoteBlock>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalNoteFixColors.current
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is NoteBlock.Heading -> {
                    val (size, weight, topPad) = when (block.level) {
                        1 -> Triple(22.sp, FontWeight.SemiBold, 4.dp)
                        2 -> Triple(18.sp, FontWeight.SemiBold, 6.dp)
                        3 -> Triple(16.5.sp, FontWeight.SemiBold, 4.dp)
                        4 -> Triple(15.sp, FontWeight.SemiBold, 2.dp)
                        else -> Triple(14.sp, FontWeight.SemiBold, 2.dp)
                    }
                    val annotated = remember(block.spans, cs.onSurface, colors.codeBg) {
                        buildSpannedText(block.spans, cs.onSurface, colors.codeBg)
                    }
                    Text(
                        text = annotated,
                        modifier = Modifier.padding(top = topPad),
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = size,
                            lineHeight = size * 1.32f,
                            fontWeight = weight,
                            color = cs.onSurface,
                            letterSpacing = (-0.2).sp,
                        ),
                    )
                }

                is NoteBlock.Paragraph -> {
                    val annotated = remember(block.spans, cs.onSurface, colors.codeBg) {
                        buildSpannedText(block.spans, cs.onSurface, colors.codeBg)
                    }
                    Text(
                        text = annotated,
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.5.sp,
                            lineHeight = 23.sp,
                            color = colors.textBody,
                        ),
                    )
                }

                is NoteBlock.MathBlock -> {
                    val annotated = remember(block.spans, cs.onSurface, colors.codeBg) {
                        buildSpannedText(block.spans, cs.onSurface, colors.codeBg)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.mathBlockBg)
                            .border(1.dp, cs.outline, RoundedCornerShape(8.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = annotated,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                fontFamily = SourceSerifMathFamily,
                                fontSize = 16.sp,
                                lineHeight = 24.sp,
                                color = cs.onSurface,
                            ),
                        )
                    }
                }

                is NoteBlock.Quote -> {
                    val annotated = remember(block.spans, cs.onSurfaceVariant, colors.codeBg) {
                        buildSpannedText(block.spans, cs.onSurfaceVariant, colors.codeBg)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.mathBlockBg)
                            .border(1.dp, cs.outline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = annotated,
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                fontStyle = FontStyle.Italic,
                                color = cs.onSurfaceVariant,
                            ),
                        )
                    }
                }

                is NoteBlock.ListItem -> {
                    val startPad = (block.depth * 18).dp
                    val annotated = remember(block.spans, cs.onSurface, colors.codeBg) {
                        buildSpannedText(block.spans, cs.onSurface, colors.codeBg)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = startPad),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = block.marker,
                            modifier = Modifier.width(if (block.ordered) 22.dp else 16.dp),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp,
                                color = colors.textMuted,
                                fontWeight = if (block.ordered) FontWeight.Medium else FontWeight.Normal,
                            ),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = annotated,
                            modifier = Modifier.weight(1f),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.5.sp,
                                lineHeight = 22.5.sp,
                                color = colors.textBody,
                            ),
                        )
                    }
                }

                is NoteBlock.Table -> {
                    PreviewTable(block = block)
                }
            }
        }
    }
}

@Composable
private fun PreviewTable(block: NoteBlock.Table) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val columnCount = remember(block) {
        maxOf(
            block.headers.size,
            block.rows.maxOfOrNull { it.size } ?: 0,
        ).coerceAtLeast(1)
    }

    // Compute clean minimum column widths based on content length
    val colWidths = remember(block, columnCount) {
        List(columnCount) { col ->
            val headerLen = block.headers.getOrNull(col)?.sumOf { it.text.length } ?: 4
            val maxRowLen = block.rows.maxOfOrNull { row ->
                row.getOrNull(col)?.sumOf { it.text.length } ?: 0
            } ?: 4
            val longest = maxOf(headerLen, maxRowLen)
            when {
                longest <= 6 -> 78.dp
                longest <= 14 -> 108.dp
                longest <= 24 -> 132.dp
                else -> 156.dp
            }
        }
    }

    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, cs.outline, shape)
            .background(cs.surface)
            .horizontalScroll(rememberScrollState()),
    ) {
        Column(modifier = Modifier.width(IntrinsicSize.Max)) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.headerSurface),
                verticalAlignment = Alignment.Bottom,
            ) {
                for (c in 0 until columnCount) {
                    val spans = block.headers.getOrNull(c).orEmpty()
                    val annotated = remember(spans, cs.onSurface, colors.codeBg) {
                        buildSpannedText(spans, cs.onSurface, colors.codeBg)
                    }
                    Text(
                        text = annotated,
                        modifier = Modifier
                            .width(colWidths[c])
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                        ),
                    )
                }
            }
            HorizontalDivider(color = cs.outline, thickness = 1.dp)

            // Body rows
            block.rows.forEachIndexed { rIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    for (c in 0 until columnCount) {
                        val spans = row.getOrNull(c).orEmpty()
                        val annotated = remember(spans, cs.onSurface, colors.codeBg) {
                            buildSpannedText(spans, cs.onSurface, colors.codeBg)
                        }
                        Text(
                            text = annotated,
                            modifier = Modifier
                                .width(colWidths[c])
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = colors.textBody,
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
                if (rIndex < block.rows.lastIndex) {
                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                }
            }
        }
    }
}

private fun buildSpannedText(
    spans: List<InlineSpan>,
    strongColor: Color,
    codeBg: Color,
): AnnotatedString = buildAnnotatedString {
    spans.forEach { span ->
        val start = length
        append(span.text)
        val end = length
        if (end > start) {
            when {
                span.code -> addStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.5.sp,
                        background = codeBg,
                    ),
                    start,
                    end,
                )
                span.sup -> addStyle(
                    SpanStyle(
                        fontSize = 10.sp,
                        baselineShift = BaselineShift.Superscript,
                    ),
                    start,
                    end,
                )
                span.sub -> addStyle(
                    SpanStyle(
                        fontSize = 10.sp,
                        baselineShift = BaselineShift.Subscript,
                    ),
                    start,
                    end,
                )
            }
            if (span.bold) {
                addStyle(
                    SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        color = strongColor,
                    ),
                    start,
                    end,
                )
            }
            if (span.italic) {
                addStyle(
                    SpanStyle(fontStyle = FontStyle.Italic),
                    start,
                    end,
                )
            }
        }
    }
}
