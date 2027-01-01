package com.example.notefix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.example.notefix.engine.parseTableCellLine
import com.example.notefix.engine.splitSpansIntoLines
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.LoraFamily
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
                    val (size, topPad) = when (block.level) {
                        1 -> 21.sp to 4.dp
                        2 -> 17.5.sp to 8.dp
                        3 -> 15.5.sp to 5.dp
                        4 -> 14.5.sp to 3.dp
                        else -> 13.5.sp to 2.dp
                    }
                    val annotated = remember(block.spans, cs.onSurface, colors.codeBg) {
                        buildSpannedText(block.spans, cs.onSurface, colors.codeBg)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = topPad),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = annotated,
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = size,
                                lineHeight = size * 1.3f,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                                letterSpacing = (-0.4).sp,
                            ),
                        )
                    }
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.mathBlockBg)
                            .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = annotated,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                fontFamily = SourceSerifMathFamily,
                                fontSize = 15.5.sp,
                                lineHeight = 24.sp,
                                color = cs.onSurface,
                            ),
                        )
                    }
                }

                is NoteBlock.Quote -> {
                    val annotated = remember(block.spans, cs.onSurface, colors.codeBg) {
                        buildSpannedText(block.spans, cs.onSurface, colors.codeBg)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                            .background(colors.mathBlockBg.copy(alpha = 0.6f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .background(cs.primary.copy(alpha = 0.72f)),
                        )
                        Text(
                            text = annotated,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = TextStyle(
                                fontFamily = LoraFamily,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                fontStyle = FontStyle.Italic,
                                color = cs.onSurfaceVariant,
                            ),
                        )
                    }
                }

                is NoteBlock.ListItem -> {
                    val startPad = (block.depth * 24).dp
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
                            text = if (block.ordered) block.marker else bulletMarkerForDepth(block.depth),
                            modifier = Modifier.width(if (block.ordered) 24.dp else 16.dp),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.sp,
                                lineHeight = 22.5.sp,
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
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

                is NoteBlock.Image -> {
                    ImageBlockPreview(block = block)
                }

                is NoteBlock.Divider -> {
                    HorizontalDivider(
                        color = cs.outline,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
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

    val colWidths = remember(block, columnCount) {
        List(columnCount) { col ->
            val headerLen = block.headers.getOrNull(col)
                ?.joinToString("") { it.text }
                ?.split('\n')
                ?.maxOfOrNull { it.length } ?: 4
            val maxRowLen = block.rows.maxOfOrNull { row ->
                row.getOrNull(col)
                    ?.joinToString("") { it.text }
                    ?.split('\n')
                    ?.maxOfOrNull { it.length } ?: 0
            } ?: 4
            val longest = maxOf(headerLen, maxRowLen)
            when {
                longest <= 6 -> 80.dp
                longest <= 14 -> 112.dp
                longest <= 24 -> 136.dp
                else -> 160.dp
            }
        }
    }

    val shape = RoundedCornerShape(10.dp)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, cs.outline, shape)
            .background(cs.surface),
    ) {
        val totalNatural = remember(colWidths) { colWidths.fold(0.dp) { acc, w -> acc + w } }
        val fitsInContainer = totalNatural <= maxWidth

        Box(
            modifier = if (fitsInContainer) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            },
        ) {
            Column(
                modifier = if (fitsInContainer) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.width(IntrinsicSize.Max)
                },
            ) {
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
                            modifier = (if (fitsInContainer) {
                                Modifier.weight(colWidths[c].value.coerceAtLeast(1f))
                            } else {
                                Modifier.width(colWidths[c])
                            }).padding(horizontal = 12.dp, vertical = 10.dp),
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface,
                            ),
                        )
                    }
                }
                HorizontalDivider(color = cs.outline, thickness = 1.dp)

                block.rows.forEachIndexed { rIndex, row ->
                    val zebraBg = if (rIndex % 2 == 1) colors.mathBlockBg.copy(alpha = 0.35f) else Color.Transparent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(zebraBg),
                        verticalAlignment = Alignment.Top,
                    ) {
                        for (c in 0 until columnCount) {
                            val spans = row.getOrNull(c).orEmpty()
                            TableCellContent(
                                spans = spans,
                                strongColor = cs.onSurface,
                                codeBg = colors.codeBg,
                                bodyColor = colors.textBody,
                                modifier = (if (fitsInContainer) {
                                    Modifier.weight(colWidths[c].value.coerceAtLeast(1f))
                                } else {
                                    Modifier.width(colWidths[c])
                                }).padding(horizontal = 12.dp, vertical = 9.dp),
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
}

@Composable
private fun TableCellContent(
    spans: List<InlineSpan>,
    strongColor: Color,
    codeBg: Color,
    bodyColor: Color,
    modifier: Modifier = Modifier,
) {
    val parsedLines = remember(spans) {
        splitSpansIntoLines(spans).map(::parseTableCellLine)
    }
    val hasListLine = remember(parsedLines) { parsedLines.any { it.marker != null } }

    if (!hasListLine) {
        val annotated = remember(spans, strongColor, codeBg) {
            buildSpannedText(spans, strongColor, codeBg)
        }
        Text(
            text = annotated,
            modifier = modifier,
            style = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                lineHeight = 18.5.sp,
                color = bodyColor,
                fontFeatureSettings = "tnum",
            ),
        )
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        parsedLines.forEach { line ->
            val marker = line.marker
            val bodyAnnotated = remember(line.bodySpans, strongColor, codeBg) {
                buildSpannedText(line.bodySpans, strongColor, codeBg)
            }
            if (marker != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = (line.depth * 14).dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = marker,
                        modifier = Modifier.width(if (line.isOrdered) 18.dp else 12.dp),
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 18.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = strongColor,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                    Text(
                        text = bodyAnnotated,
                        modifier = Modifier.weight(1f),
                        style = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            lineHeight = 18.5.sp,
                            color = bodyColor,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            } else {
                Text(
                    text = bodyAnnotated,
                    style = TextStyle(
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp,
                        color = bodyColor,
                        fontFeatureSettings = "tnum",
                    ),
                )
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
                        fontWeight = FontWeight.Bold,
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
