package com.example.notefix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.SubdirectoryArrowLeft
import androidx.compose.material.icons.outlined.Subscript
import androidx.compose.material.icons.outlined.Superscript
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.PlusJakartaSansFamily
import com.example.notefix.ui.theme.SourceSerifMathFamily

internal data class RichListRow(
    val id: Long,
    val ordered: Boolean,
    val depth: Int,
    val state: RichTextState,
)

internal data class RichTableCellRef(
    val isHeader: Boolean,
    val rowIndex: Int,
    val colIndex: Int,
)

@Composable
internal fun RichTextField(
    state: RichTextState,
    onStateChange: (RichTextState) -> Unit,
    placeholder: String,
    textStyle: TextStyle,
    defaultBold: Boolean = false,
    autoContinueLists: Boolean = false,
    onFocus: (() -> Unit)? = null,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val visualTransformation = remember(state.styles, colors.codeBg, defaultBold) {
        state.toVisualTransformation(codeBg = colors.codeBg, defaultBold = defaultBold)
    }

    BasicTextField(
        value = state.fieldValue,
        onValueChange = { onStateChange(state.onValueChange(it, autoContinueLists = autoContinueLists)) },
        textStyle = textStyle,
        cursorBrush = SolidColor(cs.primary),
        visualTransformation = visualTransformation,
        modifier = modifier
            .onFocusChanged { if (it.isFocused) onFocus?.invoke() }
            .testTag(testTag),
        decorationBox = { inner ->
            Box(modifier = Modifier.fillMaxWidth()) {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle.copy(
                            color = colors.textMuted.copy(alpha = 0.65f),
                            fontWeight = FontWeight.Normal,
                        ),
                    )
                }
                inner()
            }
        },
    )
}

@Composable
internal fun RichFormatToolbar(
    activeState: RichTextState?,
    showTableHelpers: Boolean,
    onToggleStyle: (RichStyleFlag) -> Unit,
    onInsertBullet: () -> Unit,
    onInsertNewline: () -> Unit,
    onOpenSymbolPicker: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val boldActive = activeState?.isFlagActive(RichStyleFlag.BOLD) == true
    val italicActive = activeState?.isFlagActive(RichStyleFlag.ITALIC) == true
    val codeActive = activeState?.isFlagActive(RichStyleFlag.CODE) == true
    val supActive = activeState?.isFlagActive(RichStyleFlag.SUP) == true
    val subActive = activeState?.isFlagActive(RichStyleFlag.SUB) == true

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RichStyleChip(
            icon = Icons.Outlined.FormatBold,
            label = stringResource(R.string.block_fmt_bold),
            contentDescription = stringResource(R.string.block_cd_bold),
            active = boldActive,
            emphasize = true,
            testTag = "rich_fmt_bold",
            onClick = { onToggleStyle(RichStyleFlag.BOLD) },
        )
        RichStyleChip(
            icon = Icons.Outlined.FormatItalic,
            label = stringResource(R.string.block_fmt_italic),
            contentDescription = stringResource(R.string.block_cd_italic),
            active = italicActive,
            testTag = "rich_fmt_italic",
            onClick = { onToggleStyle(RichStyleFlag.ITALIC) },
        )
        RichStyleChip(
            icon = Icons.Outlined.Code,
            label = stringResource(R.string.block_fmt_code),
            contentDescription = stringResource(R.string.block_cd_code),
            active = codeActive,
            testTag = "rich_fmt_code",
            onClick = { onToggleStyle(RichStyleFlag.CODE) },
        )
        RichStyleChip(
            icon = Icons.Outlined.Superscript,
            label = stringResource(R.string.block_fmt_sup),
            contentDescription = stringResource(R.string.block_cd_sup),
            active = supActive,
            testTag = "rich_fmt_sup",
            onClick = { onToggleStyle(RichStyleFlag.SUP) },
        )
        RichStyleChip(
            icon = Icons.Outlined.Subscript,
            label = stringResource(R.string.block_fmt_sub),
            contentDescription = stringResource(R.string.block_cd_sub),
            active = subActive,
            testTag = "rich_fmt_sub",
            onClick = { onToggleStyle(RichStyleFlag.SUB) },
        )
        if (showTableHelpers) {
            RichStyleChip(
                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                label = stringResource(R.string.block_fmt_bullet),
                contentDescription = stringResource(R.string.block_cd_bullet),
                active = false,
                testTag = "rich_fmt_bullet",
                onClick = onInsertBullet,
            )
            RichStyleChip(
                icon = Icons.Outlined.SubdirectoryArrowLeft,
                label = stringResource(R.string.block_fmt_br),
                contentDescription = stringResource(R.string.block_cd_br),
                active = false,
                testTag = "rich_fmt_br",
                onClick = onInsertNewline,
            )
        }
        if (onOpenSymbolPicker != null) {
            OmegaSymbolChip(
                onClick = onOpenSymbolPicker,
                testTag = "rich_fmt_symbol",
            )
        }
    }
}

@Composable
internal fun OmegaSymbolChip(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val cd = stringResource(R.string.symbol_cd_open_picker)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = cd }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "Ω",
                style = TextStyle(
                    fontFamily = SourceSerifMathFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                ),
            )
            Text(
                text = stringResource(R.string.symbol_btn_label),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = cs.onSurface,
            )
        }
    }
}

@Composable
private fun RichStyleChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    emphasize: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val containerColor = when {
        active -> cs.primary
        emphasize -> cs.primaryContainer
        else -> cs.surfaceVariant
    }
    val contentColor = when {
        active -> cs.onPrimary
        emphasize -> cs.onPrimaryContainer
        else -> cs.onSurface
    }
    val borderColor = when {
        active -> cs.primary
        emphasize -> cs.primary.copy(alpha = 0.35f)
        else -> cs.outline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (active || emphasize) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
            )
        }
    }
}

@Composable
internal fun VisualListEditor(
    rows: MutableList<RichListRow>,
    ordered: Boolean,
    focusedIndex: Int,
    onToggleOrdered: (Boolean) -> Unit,
    onFocusRow: (Int) -> Unit,
    onUpdateRowState: (Int, RichTextState) -> Unit,
    onIndent: (Int) -> Unit,
    onOutdent: (Int) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Bullet vs Numbered switch
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = { onToggleOrdered(false) },
                shape = RoundedCornerShape(8.dp),
                color = if (!ordered) cs.primaryContainer else cs.surfaceVariant,
                border = BorderStroke(1.dp, if (!ordered) cs.primary.copy(alpha = 0.4f) else cs.outline),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("list_type_bulleted"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = null,
                        tint = if (!ordered) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.block_list_bulleted),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (!ordered) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (!ordered) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    )
                }
            }
            Surface(
                onClick = { onToggleOrdered(true) },
                shape = RoundedCornerShape(8.dp),
                color = if (ordered) cs.primaryContainer else cs.surfaceVariant,
                border = BorderStroke(1.dp, if (ordered) cs.primary.copy(alpha = 0.4f) else cs.outline),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("list_type_numbered"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatListNumbered,
                        contentDescription = null,
                        tint = if (ordered) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.block_list_numbered),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (ordered) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (ordered) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    )
                }
            }
        }

        // List item cards
        val depthCounters = IntArray(4)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = cs.background,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                rows.forEachIndexed { idx, row ->
                    val d = row.depth.coerceIn(0, 3)
                    depthCounters[d] += 1
                    for (k in d + 1..3) depthCounters[k] = 0
                    val marker = if (ordered) {
                        "${depthCounters[d]}."
                    } else {
                        when (d) {
                            0 -> "•"
                            1 -> "◦"
                            else -> "▪"
                        }
                    }
                    val isFocused = idx == focusedIndex

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isFocused) cs.primaryContainer.copy(alpha = 0.25f) else Color.Transparent)
                            .padding(start = (12 + d * 18).dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = marker,
                            style = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = if (ordered) 13.sp else 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant,
                            ),
                            modifier = Modifier
                                .padding(top = 12.dp, end = 8.dp),
                        )

                        RichTextField(
                            state = row.state,
                            onStateChange = { onUpdateRowState(idx, it) },
                            placeholder = stringResource(R.string.block_list_item_placeholder),
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = cs.onSurface,
                            ),
                            onFocus = { onFocusRow(idx) },
                            testTag = "rich_list_item_$idx",
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 12.dp),
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (d > 0) {
                                IconButton(
                                    onClick = { onOutdent(idx) },
                                    modifier = Modifier.testTag("rich_list_outdent_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.FormatIndentDecrease,
                                        contentDescription = stringResource(R.string.block_list_cd_outdent),
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (d < 2) {
                                IconButton(
                                    onClick = { onIndent(idx) },
                                    modifier = Modifier.testTag("rich_list_indent_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.FormatIndentIncrease,
                                        contentDescription = stringResource(R.string.block_list_cd_indent),
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (rows.size > 1) {
                                IconButton(
                                    onClick = { onRemoveRow(idx) },
                                    modifier = Modifier.testTag("rich_list_remove_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.block_list_cd_remove),
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (idx < rows.lastIndex) {
                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onAddRow,
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(1.dp, cs.outline),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("rich_list_add_item"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.block_list_add_item),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            )
        }
    }
}

@Composable
internal fun VisualTableRichEditor(
    headers: MutableList<RichTextState>,
    rows: MutableList<MutableList<RichTextState>>,
    focusedCell: RichTableCellRef,
    onFocusCell: (RichTableCellRef) -> Unit,
    onAddColumn: () -> Unit,
    onRemoveColumn: (Int) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val minColWidth = 152.dp

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = cs.background,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val deleteColWidth = if (rows.size > 1) 48.dp else 0.dp
                val dividersWidth = (headers.size - 1).coerceAtLeast(0).dp
                val minRequiredWidth = minColWidth * headers.size + deleteColWidth + dividersWidth
                val fitsInContainer = minRequiredWidth <= maxWidth
                val rowWidthModifier = if (fitsInContainer) {
                    Modifier.width(maxWidth)
                } else {
                    Modifier
                }

                Column(
                    modifier = if (fitsInContainer) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    },
                ) {
                    // Header row
                    Row(
                        modifier = rowWidthModifier
                            .height(IntrinsicSize.Min)
                            .background(cs.surfaceVariant),
                        verticalAlignment = Alignment.Top,
                    ) {
                        headers.forEachIndexed { colIdx, cellState ->
                            val ref = RichTableCellRef(isHeader = true, rowIndex = 0, colIndex = colIdx)
                            val isFocused = focusedCell == ref
                            Box(
                                modifier = (if (fitsInContainer) Modifier.weight(1f) else Modifier.width(minColWidth))
                                    .fillMaxHeight()
                                    .background(
                                        if (isFocused) cs.primaryContainer.copy(alpha = 0.65f) else Color.Transparent
                                    ),
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 2.dp, top = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.block_table_col_hint, colIdx + 1),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.5.sp,
                                            ),
                                            color = colors.textMuted,
                                        )
                                        if (headers.size > 1) {
                                            IconButton(
                                                onClick = { onRemoveColumn(colIdx) },
                                                modifier = Modifier.testTag("table_remove_col_$colIdx"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = stringResource(R.string.block_table_cd_remove_col),
                                                    tint = colors.textMuted,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(24.dp))
                                        }
                                    }
                                    RichTextField(
                                        state = cellState,
                                        onStateChange = { headers[colIdx] = it },
                                        placeholder = stringResource(R.string.block_table_col_hint, colIdx + 1),
                                        textStyle = TextStyle(
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface,
                                        ),
                                        defaultBold = true,
                                        onFocus = { onFocusCell(ref) },
                                        testTag = "table_header_$colIdx",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    )
                                }
                            }
                            if (colIdx < headers.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(cs.outline),
                                )
                            }
                        }
                        if (rows.size > 1) {
                            Spacer(modifier = Modifier.width(48.dp))
                        }
                    }

                    // Body rows
                    rows.forEachIndexed { rowIdx, row ->
                        HorizontalDivider(color = cs.outline, thickness = 1.dp)
                        Row(
                            modifier = rowWidthModifier
                                .height(IntrinsicSize.Min)
                                .background(cs.surface),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            row.forEachIndexed { colIdx, cellState ->
                                val ref = RichTableCellRef(isHeader = false, rowIndex = rowIdx, colIndex = colIdx)
                                val isFocused = focusedCell == ref
                                Box(
                                    modifier = (if (fitsInContainer) Modifier.weight(1f) else Modifier.width(minColWidth))
                                        .fillMaxHeight()
                                        .heightIn(min = 56.dp)
                                        .background(
                                            if (isFocused) cs.primaryContainer.copy(alpha = 0.35f) else Color.Transparent
                                        )
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    RichTextField(
                                        state = cellState,
                                        onStateChange = { row[colIdx] = it },
                                        placeholder = stringResource(R.string.block_table_cell_hint),
                                        textStyle = TextStyle(
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = cs.onSurface,
                                        ),
                                        onFocus = { onFocusCell(ref) },
                                        testTag = "table_cell_${rowIdx}_$colIdx",
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (colIdx < row.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(colors.borderSubtle),
                                    )
                                }
                            }
                            if (rows.size > 1) {
                                IconButton(
                                    onClick = { onRemoveRow(rowIdx) },
                                    modifier = Modifier
                                        .width(48.dp)
                                        .testTag("table_remove_row_$rowIdx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.block_table_cd_remove_row),
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // + Row and + Column buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onAddRow,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, cs.outline),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("table_add_row"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.block_table_add_row),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                )
            }
            OutlinedButton(
                onClick = onAddColumn,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, cs.outline),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("table_add_col"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.block_table_add_col),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                )
            }
        }
    }
}
