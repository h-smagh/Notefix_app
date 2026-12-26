package com.example.notefix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.SubdirectoryArrowLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.EditableItemHelper
import com.example.notefix.ui.EditableItemKind
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.PlusJakartaSansFamily
import com.example.notefix.ui.theme.SourceSerifMathFamily

private enum class BlockEditMode {
    VISUAL,
    RAW,
}

@Composable
fun BlockContentDialog(
    dialogTitle: String,
    initialKind: EditableItemKind,
    initialBlocks: List<NoteBlock>,
    fixOptions: FixOptions,
    allowKindChange: Boolean,
    onDismiss: () -> Unit,
    onSaveBlocks: (EditableItemKind, List<NoteBlock>) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    var kind by remember(initialKind) { mutableStateOf(initialKind) }
    var editMode by remember(initialKind) { mutableStateOf(BlockEditMode.VISUAL) }

    // Raw Markdown draft (used only when user switches to Markdown mode)
    var rawDraft by remember(initialBlocks, initialKind) {
        val serialized = if (initialBlocks.isNotEmpty()) {
            EditableItemHelper.serializeBlocksToMarkdown(initialBlocks)
        } else {
            ""
        }
        mutableStateOf(TextFieldValue(serialized, TextRange(serialized.length)))
    }

    // ---- Visual state holders ----
    var headingLevel by remember(initialBlocks) {
        val first = initialBlocks.firstOrNull() as? NoteBlock.Heading
        mutableIntStateOf((first?.level ?: 2).coerceIn(1, 4))
    }

    var textState by remember(initialBlocks, initialKind) {
        val spans = when (val first = initialBlocks.firstOrNull()) {
            is NoteBlock.Heading -> first.spans
            is NoteBlock.Paragraph -> first.spans
            is NoteBlock.Quote -> first.spans
            is NoteBlock.MathBlock -> first.spans
            else -> emptyList()
        }
        mutableStateOf(RichTextState.fromSpans(spans))
    }

    var listIdCounter by remember { mutableLongStateOf(1L) }
    var listOrdered by remember(initialBlocks) {
        val first = initialBlocks.firstOrNull { it is NoteBlock.ListItem } as? NoteBlock.ListItem
        mutableStateOf(first?.ordered ?: false)
    }
    val listRows = remember(initialBlocks) {
        val items = initialBlocks.filterIsInstance<NoteBlock.ListItem>()
        mutableStateListOf<RichListRow>().apply {
            if (items.isEmpty()) {
                add(RichListRow(id = 0L, ordered = false, depth = 0, state = RichTextState.empty()))
            } else {
                items.forEachIndexed { idx, li ->
                    add(
                        RichListRow(
                            id = idx.toLong(),
                            ordered = li.ordered,
                            depth = li.depth.coerceIn(0, 2),
                            state = RichTextState.fromSpans(li.spans),
                        )
                    )
                }
            }
        }
    }
    var focusedListIdx by remember(initialBlocks) { mutableIntStateOf(0) }

    val initialTable = remember(initialBlocks) {
        initialBlocks.firstOrNull { it is NoteBlock.Table } as? NoteBlock.Table
    }
    val tableHeaders = remember(initialTable) {
        mutableStateListOf<RichTextState>().apply {
            if (initialTable == null || initialTable.headers.isEmpty()) {
                add(RichTextState.empty())
                add(RichTextState.empty())
            } else {
                initialTable.headers.forEach { add(RichTextState.fromSpans(it)) }
            }
        }
    }
    val tableRows = remember(initialTable) {
        mutableStateListOf<MutableList<RichTextState>>().apply {
            val colCount = tableHeaders.size
            if (initialTable == null || initialTable.rows.isEmpty()) {
                add(MutableList(colCount) { RichTextState.empty() }.toMutableStateList())
                add(MutableList(colCount) { RichTextState.empty() }.toMutableStateList())
            } else {
                initialTable.rows.forEach { row ->
                    val padded = List(colCount) { idx ->
                        val spans = row.getOrElse(idx) { emptyList() }
                        RichTextState.fromSpans(spans)
                    }
                    add(padded.toMutableStateList())
                }
            }
        }
    }
    var focusedCell by remember(initialTable) {
        mutableStateOf(RichTableCellRef(isHeader = true, rowIndex = 0, colIndex = 0))
    }

    // ---- Conversion helpers between Visual state and NoteBlock list ----
    val buildVisualBlocks: () -> List<NoteBlock> = {
        when (kind) {
            EditableItemKind.HEADING -> {
                val spans = textState.toSpans()
                if (spans.isEmpty()) emptyList() else listOf(NoteBlock.Heading(headingLevel, spans))
            }
            EditableItemKind.PARAGRAPH -> {
                val spans = textState.toSpans()
                if (spans.isEmpty()) emptyList() else listOf(NoteBlock.Paragraph(spans))
            }
            EditableItemKind.QUOTE -> {
                val spans = textState.toSpans()
                if (spans.isEmpty()) emptyList() else listOf(NoteBlock.Quote(spans))
            }
            EditableItemKind.EQUATION -> {
                val spans = textState.toSpans()
                if (spans.isEmpty()) emptyList() else listOf(NoteBlock.MathBlock(spans))
            }
            EditableItemKind.LIST -> {
                val depthCounters = IntArray(4)
                listRows.mapNotNull { row ->
                    val spans = row.state.toSpans()
                    if (spans.isEmpty() || row.state.text.isBlank()) {
                        null
                    } else {
                        val d = row.depth.coerceIn(0, 2)
                        depthCounters[d] += 1
                        for (k in d + 1..3) depthCounters[k] = 0
                        NoteBlock.ListItem(
                            ordered = listOrdered,
                            marker = if (listOrdered) "${depthCounters[d]}." else "-",
                            depth = d,
                            spans = spans,
                        )
                    }
                }
            }
            EditableItemKind.TABLE -> {
                val allHeadersEmpty = tableHeaders.all { it.text.isBlank() }
                val headers = tableHeaders.mapIndexed { idx, state ->
                    if (allHeadersEmpty) {
                        listOf(InlineSpan("Column ${idx + 1}"))
                    } else {
                        state.toSpans()
                    }
                }
                val rows = tableRows.map { row ->
                    List(tableHeaders.size) { colIdx ->
                        row.getOrElse(colIdx) { RichTextState.empty() }.toSpans()
                    }
                }
                if (allHeadersEmpty && tableRows.all { r -> r.all { it.text.isBlank() } }) {
                    emptyList()
                } else {
                    listOf(NoteBlock.Table(headers = headers, rows = rows))
                }
            }
            EditableItemKind.DIVIDER -> listOf(NoteBlock.Divider)
        }
    }

    val loadVisualFromBlocks: (EditableItemKind, List<NoteBlock>) -> Unit = { targetKind, blocks ->
        when (targetKind) {
            EditableItemKind.HEADING -> {
                val h = blocks.firstOrNull { it is NoteBlock.Heading } as? NoteBlock.Heading
                headingLevel = (h?.level ?: 2).coerceIn(1, 4)
                val fallback = h?.spans ?: (blocks.firstOrNull() as? NoteBlock.Paragraph)?.spans ?: emptyList()
                textState = RichTextState.fromSpans(fallback)
            }
            EditableItemKind.PARAGRAPH -> {
                val p = blocks.firstOrNull { it is NoteBlock.Paragraph } as? NoteBlock.Paragraph
                textState = RichTextState.fromSpans(p?.spans ?: emptyList())
            }
            EditableItemKind.QUOTE -> {
                val q = blocks.firstOrNull { it is NoteBlock.Quote } as? NoteBlock.Quote
                textState = RichTextState.fromSpans(q?.spans ?: emptyList())
            }
            EditableItemKind.EQUATION -> {
                val m = blocks.firstOrNull { it is NoteBlock.MathBlock } as? NoteBlock.MathBlock
                textState = RichTextState.fromSpans(m?.spans ?: emptyList())
            }
            EditableItemKind.LIST -> {
                val items = blocks.filterIsInstance<NoteBlock.ListItem>()
                listOrdered = items.firstOrNull()?.ordered ?: false
                listRows.clear()
                if (items.isEmpty()) {
                    listRows.add(RichListRow(id = listIdCounter++, ordered = listOrdered, depth = 0, state = RichTextState.empty()))
                } else {
                    items.forEach { li ->
                        listRows.add(
                            RichListRow(
                                id = listIdCounter++,
                                ordered = li.ordered,
                                depth = li.depth.coerceIn(0, 2),
                                state = RichTextState.fromSpans(li.spans),
                            )
                        )
                    }
                }
                focusedListIdx = 0
            }
            EditableItemKind.TABLE -> {
                val t = blocks.firstOrNull { it is NoteBlock.Table } as? NoteBlock.Table
                tableHeaders.clear()
                tableRows.clear()
                if (t == null || t.headers.isEmpty()) {
                    tableHeaders.add(RichTextState.empty())
                    tableHeaders.add(RichTextState.empty())
                    tableRows.add(MutableList(2) { RichTextState.empty() }.toMutableStateList())
                    tableRows.add(MutableList(2) { RichTextState.empty() }.toMutableStateList())
                } else {
                    t.headers.forEach { tableHeaders.add(RichTextState.fromSpans(it)) }
                    val colCount = tableHeaders.size
                    if (t.rows.isEmpty()) {
                        tableRows.add(MutableList(colCount) { RichTextState.empty() }.toMutableStateList())
                    } else {
                        t.rows.forEach { row ->
                            tableRows.add(
                                List(colCount) { idx -> RichTextState.fromSpans(row.getOrElse(idx) { emptyList() }) }
                                    .toMutableStateList()
                            )
                        }
                    }
                }
                focusedCell = RichTableCellRef(isHeader = true, rowIndex = 0, colIndex = 0)
            }
            EditableItemKind.DIVIDER -> Unit
        }
    }

    // Active rich text state for the formatting toolbar
    val activeRichState: RichTextState? = when (kind) {
        EditableItemKind.TABLE -> {
            if (focusedCell.isHeader) {
                tableHeaders.getOrNull(focusedCell.colIndex)
            } else {
                tableRows.getOrNull(focusedCell.rowIndex)?.getOrNull(focusedCell.colIndex)
            }
        }
        EditableItemKind.LIST -> listRows.getOrNull(focusedListIdx)?.state
        EditableItemKind.HEADING,
        EditableItemKind.PARAGRAPH,
        EditableItemKind.QUOTE -> textState
        else -> null
    }

    val applyRichTransform: ((RichTextState) -> RichTextState) -> Unit = { transform ->
        when (kind) {
            EditableItemKind.TABLE -> {
                if (focusedCell.isHeader && focusedCell.colIndex in tableHeaders.indices) {
                    tableHeaders[focusedCell.colIndex] = transform(tableHeaders[focusedCell.colIndex])
                } else if (!focusedCell.isHeader && focusedCell.rowIndex in tableRows.indices) {
                    val row = tableRows[focusedCell.rowIndex]
                    if (focusedCell.colIndex in row.indices) {
                        row[focusedCell.colIndex] = transform(row[focusedCell.colIndex])
                    }
                }
            }
            EditableItemKind.LIST -> {
                if (focusedListIdx in listRows.indices) {
                    val current = listRows[focusedListIdx]
                    listRows[focusedListIdx] = current.copy(state = transform(current.state))
                }
            }
            EditableItemKind.HEADING,
            EditableItemKind.PARAGRAPH,
            EditableItemKind.QUOTE -> {
                textState = transform(textState)
            }
            else -> Unit
        }
    }

    val canSave = when {
        kind == EditableItemKind.DIVIDER -> true
        editMode == BlockEditMode.RAW -> rawDraft.text.isNotBlank()
        kind == EditableItemKind.TABLE -> {
            tableHeaders.any { it.text.isNotBlank() } ||
                tableRows.any { row -> row.any { it.text.isNotBlank() } }
        }
        kind == EditableItemKind.LIST -> listRows.any { it.state.text.isNotBlank() }
        else -> textState.text.isNotBlank()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 680.dp)
                .imePadding(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = dialogTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("block_dialog_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

                // Scrollable body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (allowKindChange) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            EditableItemKind.entries.forEach { option ->
                                val selected = kind == option
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) cs.primaryContainer else cs.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) cs.primary.copy(alpha = 0.35f) else Color.Transparent,
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            if (option != kind) {
                                                if (editMode == BlockEditMode.RAW && rawDraft.text.isNotBlank()) {
                                                    val parsed = EditableItemHelper.parseEditedText(option, rawDraft.text, fixOptions)
                                                    loadVisualFromBlocks(option, parsed)
                                                }
                                                kind = option
                                            }
                                        }
                                        .testTag("block_kind_${option.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = option.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (kind == EditableItemKind.DIVIDER) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = cs.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "---",
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                        color = cs.onSurfaceVariant,
                                    ),
                                )
                                HorizontalDivider(color = cs.outline, thickness = 1.dp)
                            }
                        }
                    } else {
                        // Visual / Markdown segmented toggle + optional table dims
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (kind == EditableItemKind.TABLE && editMode == BlockEditMode.VISUAL) {
                                    stringResource(R.string.block_table_dims, tableHeaders.size, tableRows.size)
                                } else {
                                    kind.badge
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )

                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = cs.surfaceVariant,
                            ) {
                                Row(
                                    modifier = Modifier.padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    ModeTab(
                                        label = stringResource(R.string.block_mode_visual),
                                        selected = editMode == BlockEditMode.VISUAL,
                                        testTag = "block_mode_visual",
                                        onClick = {
                                            if (editMode != BlockEditMode.VISUAL) {
                                                if (rawDraft.text.isNotBlank()) {
                                                    val parsed = EditableItemHelper.parseEditedText(kind, rawDraft.text, fixOptions)
                                                    loadVisualFromBlocks(kind, parsed)
                                                }
                                                editMode = BlockEditMode.VISUAL
                                            }
                                        },
                                    )
                                    ModeTab(
                                        label = stringResource(R.string.block_mode_raw),
                                        selected = editMode == BlockEditMode.RAW,
                                        testTag = "block_mode_raw",
                                        onClick = {
                                            if (editMode != BlockEditMode.RAW) {
                                                val md = EditableItemHelper.serializeBlocksToMarkdown(buildVisualBlocks())
                                                rawDraft = TextFieldValue(md, TextRange(md.length))
                                                editMode = BlockEditMode.RAW
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        if (editMode == BlockEditMode.VISUAL) {
                            // Rich-text toolbar for text/list/table blocks
                            if (kind != EditableItemKind.EQUATION) {
                                RichFormatToolbar(
                                    activeState = activeRichState,
                                    showTableHelpers = kind == EditableItemKind.TABLE,
                                    onToggleStyle = { flag ->
                                        applyRichTransform { it.toggleStyle(flag) }
                                    },
                                    onInsertBullet = {
                                        applyRichTransform { it.insertLinePrefix("• ") }
                                    },
                                    onInsertNewline = {
                                        applyRichTransform { it.insertText("\n") }
                                    },
                                )
                            }

                            when (kind) {
                                EditableItemKind.HEADING -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (1..4).forEach { lvl ->
                                            val selected = headingLevel == lvl
                                            Surface(
                                                onClick = { headingLevel = lvl },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (selected) cs.primaryContainer else cs.surfaceVariant,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) cs.primary.copy(alpha = 0.4f) else cs.outline,
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("heading_level_$lvl"),
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                ) {
                                                    Text(
                                                        text = "H$lvl",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        ),
                                                        color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    val headingSp = when (headingLevel) {
                                        1 -> 21.sp
                                        2 -> 18.sp
                                        3 -> 16.sp
                                        else -> 15.sp
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = cs.background,
                                        border = BorderStroke(1.dp, cs.outline),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        RichTextField(
                                            state = textState,
                                            onStateChange = { textState = it },
                                            placeholder = stringResource(R.string.block_visual_heading_placeholder),
                                            textStyle = TextStyle(
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = headingSp,
                                                lineHeight = headingSp * 1.3f,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onSurface,
                                                letterSpacing = (-0.3).sp,
                                            ),
                                            defaultBold = true,
                                            testTag = "block_visual_heading_input",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 92.dp)
                                                .padding(14.dp),
                                        )
                                    }
                                }

                                EditableItemKind.PARAGRAPH -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = cs.background,
                                        border = BorderStroke(1.dp, cs.outline),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        RichTextField(
                                            state = textState,
                                            onStateChange = { textState = it },
                                            placeholder = stringResource(R.string.block_visual_placeholder),
                                            textStyle = TextStyle(
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 15.sp,
                                                lineHeight = 23.sp,
                                                color = cs.onSurface,
                                            ),
                                            testTag = "block_visual_text_input",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 160.dp)
                                                .padding(14.dp),
                                        )
                                    }
                                }

                                EditableItemKind.QUOTE -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = cs.background,
                                        border = BorderStroke(1.dp, cs.outline),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.5.dp)
                                                    .fillMaxHeight()
                                                    .background(cs.primary.copy(alpha = 0.65f)),
                                            )
                                            RichTextField(
                                                state = textState,
                                                onStateChange = { textState = it },
                                                placeholder = stringResource(R.string.block_visual_quote_placeholder),
                                                textStyle = TextStyle(
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 22.sp,
                                                    color = cs.onSurfaceVariant,
                                                ),
                                                testTag = "block_visual_quote_input",
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 120.dp)
                                                    .padding(14.dp),
                                            )
                                        }
                                    }
                                }

                                EditableItemKind.EQUATION -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.mathBlockBg,
                                        border = BorderStroke(1.dp, cs.outline),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        RichTextField(
                                            state = textState,
                                            onStateChange = { textState = it },
                                            placeholder = stringResource(R.string.block_visual_equation_placeholder),
                                            textStyle = TextStyle(
                                                fontFamily = SourceSerifMathFamily,
                                                fontSize = 17.sp,
                                                lineHeight = 26.sp,
                                                color = cs.onSurface,
                                            ),
                                            testTag = "block_visual_equation_input",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 110.dp)
                                                .padding(16.dp),
                                        )
                                    }
                                }

                                EditableItemKind.LIST -> {
                                    VisualListEditor(
                                        rows = listRows,
                                        ordered = listOrdered,
                                        focusedIndex = focusedListIdx,
                                        onToggleOrdered = { listOrdered = it },
                                        onFocusRow = { focusedListIdx = it },
                                        onUpdateRowState = { idx, next ->
                                            if (idx in listRows.indices) {
                                                listRows[idx] = listRows[idx].copy(state = next)
                                            }
                                        },
                                        onIndent = { idx ->
                                            if (idx in listRows.indices) {
                                                val r = listRows[idx]
                                                listRows[idx] = r.copy(depth = (r.depth + 1).coerceAtMost(2))
                                            }
                                        },
                                        onOutdent = { idx ->
                                            if (idx in listRows.indices) {
                                                val r = listRows[idx]
                                                listRows[idx] = r.copy(depth = (r.depth - 1).coerceAtLeast(0))
                                            }
                                        },
                                        onAddRow = {
                                            val depth = listRows.lastOrNull()?.depth ?: 0
                                            listRows.add(
                                                RichListRow(
                                                    id = listIdCounter++,
                                                    ordered = listOrdered,
                                                    depth = depth,
                                                    state = RichTextState.empty(),
                                                )
                                            )
                                            focusedListIdx = listRows.lastIndex
                                        },
                                        onRemoveRow = { idx ->
                                            if (listRows.size > 1 && idx in listRows.indices) {
                                                listRows.removeAt(idx)
                                                if (focusedListIdx >= listRows.size) {
                                                    focusedListIdx = listRows.lastIndex
                                                }
                                            }
                                        },
                                    )
                                }

                                EditableItemKind.TABLE -> {
                                    VisualTableRichEditor(
                                        headers = tableHeaders,
                                        rows = tableRows,
                                        focusedCell = focusedCell,
                                        onFocusCell = { focusedCell = it },
                                        onAddColumn = {
                                            tableHeaders.add(RichTextState.empty())
                                            tableRows.forEach { row -> row.add(RichTextState.empty()) }
                                        },
                                        onRemoveColumn = { colIdx ->
                                            if (tableHeaders.size > 1 && colIdx in tableHeaders.indices) {
                                                tableHeaders.removeAt(colIdx)
                                                tableRows.forEach { row ->
                                                    if (colIdx in row.indices) row.removeAt(colIdx)
                                                }
                                                if (focusedCell.colIndex >= tableHeaders.size) {
                                                    focusedCell = focusedCell.copy(colIndex = tableHeaders.lastIndex)
                                                }
                                            }
                                        },
                                        onAddRow = {
                                            val cols = tableHeaders.size
                                            tableRows.add(MutableList(cols) { RichTextState.empty() }.toMutableStateList())
                                        },
                                        onRemoveRow = { rowIdx ->
                                            if (tableRows.size > 1 && rowIdx in tableRows.indices) {
                                                tableRows.removeAt(rowIdx)
                                                if (!focusedCell.isHeader && focusedCell.rowIndex >= tableRows.size) {
                                                    focusedCell = focusedCell.copy(rowIndex = tableRows.lastIndex)
                                                }
                                            }
                                        },
                                    )
                                }

                                EditableItemKind.DIVIDER -> Unit
                            }

                            Text(
                                text = stringResource(
                                    if (kind == EditableItemKind.TABLE) {
                                        R.string.block_table_tip
                                    } else {
                                        R.string.block_visual_hint
                                    }
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        } else {
                            // Optional raw Markdown / LaTeX mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RawFormatButton(
                                    icon = Icons.Outlined.FormatBold,
                                    label = stringResource(R.string.block_fmt_bold),
                                    contentDescription = stringResource(R.string.block_cd_bold),
                                    onClick = { rawDraft = toggleRawWrap(rawDraft, "**") },
                                )
                                RawFormatButton(
                                    icon = Icons.Outlined.FormatItalic,
                                    label = stringResource(R.string.block_fmt_italic),
                                    contentDescription = stringResource(R.string.block_cd_italic),
                                    onClick = { rawDraft = toggleRawWrap(rawDraft, "*") },
                                )
                                RawFormatButton(
                                    icon = Icons.Outlined.FormatListBulleted,
                                    label = stringResource(R.string.block_fmt_bullet),
                                    contentDescription = stringResource(R.string.block_cd_bullet),
                                    onClick = { rawDraft = insertRawLinePrefix(rawDraft, "- ") },
                                )
                                RawFormatButton(
                                    icon = Icons.Outlined.Code,
                                    label = stringResource(R.string.block_fmt_code),
                                    contentDescription = stringResource(R.string.block_cd_code),
                                    onClick = { rawDraft = toggleRawWrap(rawDraft, "`") },
                                )
                                RawFormatButton(
                                    icon = Icons.Outlined.Functions,
                                    label = stringResource(R.string.block_fmt_math),
                                    contentDescription = stringResource(R.string.block_cd_math),
                                    onClick = { rawDraft = toggleRawWrap(rawDraft, "$") },
                                )
                                if (kind == EditableItemKind.TABLE) {
                                    RawFormatButton(
                                        icon = Icons.Outlined.SubdirectoryArrowLeft,
                                        label = stringResource(R.string.block_fmt_br),
                                        contentDescription = stringResource(R.string.block_cd_br),
                                        onClick = { rawDraft = insertRawAtCursor(rawDraft, "<br>") },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = rawDraft,
                                onValueChange = { rawDraft = it },
                                textStyle = TextStyle(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = cs.onSurface,
                                ),
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.editor_block_hint),
                                        color = colors.textMuted,
                                    )
                                },
                                minLines = 5,
                                maxLines = 12,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = cs.primary,
                                    unfocusedBorderColor = cs.outline,
                                    focusedContainerColor = cs.background,
                                    unfocusedContainerColor = cs.background,
                                    cursorColor = cs.primary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp)
                                    .testTag("block_dialog_text_input"),
                            )

                            Text(
                                text = stringResource(R.string.block_fmt_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("block_dialog_cancel"),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val resultBlocks = if (kind == EditableItemKind.DIVIDER) {
                                listOf(NoteBlock.Divider)
                            } else if (editMode == BlockEditMode.VISUAL) {
                                buildVisualBlocks()
                            } else {
                                EditableItemHelper.parseEditedText(kind, rawDraft.text, fixOptions)
                            }
                            if (resultBlocks.isNotEmpty()) {
                                onSaveBlocks(kind, resultBlocks)
                            }
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("block_dialog_save"),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

private fun toggleRawWrap(value: TextFieldValue, marker: String): TextFieldValue {
    val text = value.text
    val start = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
    val end = maxOf(value.selection.start, value.selection.end).coerceIn(start, text.length)
    val mLen = marker.length
    if (start == end) {
        val updated = text.substring(0, start) + marker + marker + text.substring(end)
        return TextFieldValue(updated, TextRange(start + mLen))
    }
    val selected = text.substring(start, end)
    if (selected.length >= mLen * 2 && selected.startsWith(marker) && selected.endsWith(marker)) {
        val inner = selected.substring(mLen, selected.length - mLen)
        return TextFieldValue(text.substring(0, start) + inner + text.substring(end), TextRange(start, start + inner.length))
    }
    val updated = text.substring(0, start) + marker + selected + marker + text.substring(end)
    return TextFieldValue(updated, TextRange(start + mLen, end + mLen))
}

private fun insertRawAtCursor(value: TextFieldValue, snippet: String): TextFieldValue {
    val text = value.text
    val start = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
    val end = maxOf(value.selection.start, value.selection.end).coerceIn(start, text.length)
    return TextFieldValue(text.substring(0, start) + snippet + text.substring(end), TextRange(start + snippet.length))
}

private fun insertRawLinePrefix(value: TextFieldValue, prefix: String): TextFieldValue {
    val text = value.text
    val cursor = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
    val needsNewline = cursor > 0 && text[cursor - 1] != '\n'
    val insertion = if (needsNewline) "\n$prefix" else prefix
    return insertRawAtCursor(value, insertion)
}

@Composable
private fun RawFormatButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outline),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurface,
            )
        }
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (selected) colors.segmentActive else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, cs.outline) else null,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(7.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            )
        }
    }
}
