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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.SubdirectoryArrowLeft
import androidx.compose.material.icons.outlined.Subscript
import androidx.compose.material.icons.outlined.Superscript
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.ImageAlign
import com.example.notefix.engine.InlineSpan
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.EditableItemHelper
import com.example.notefix.ui.EditableItemKind
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.PlusJakartaSansFamily
import com.example.notefix.ui.theme.SourceSerifMathFamily

internal enum class BlockEditMode {
    VISUAL,
    RAW,
}

@Stable
internal class BlockEditorDraftState(
    initialKind: EditableItemKind,
    initialBlocks: List<NoteBlock>,
    private val fixOptions: FixOptions,
) {
    var kind by mutableStateOf(initialKind)
        private set
    var editMode by mutableStateOf(BlockEditMode.VISUAL)
        private set
    var showSymbolPicker by mutableStateOf(false)

    var rawDraft by mutableStateOf(
        run {
            val serialized = if (initialBlocks.isNotEmpty()) {
                EditableItemHelper.serializeBlocksToMarkdown(initialBlocks)
            } else {
                ""
            }
            TextFieldValue(serialized, TextRange(serialized.length))
        }
    )

    var headingLevel by mutableIntStateOf(
        ((initialBlocks.firstOrNull() as? NoteBlock.Heading)?.level ?: 2).coerceIn(1, 4)
    )

    var textState by mutableStateOf(
        if (initialKind == EditableItemKind.PARAGRAPH) {
            EditableItemHelper.paragraphBlocksToRichState(initialBlocks)
        } else {
            val spans = when (val first = initialBlocks.firstOrNull()) {
                is NoteBlock.Heading -> first.spans
                is NoteBlock.Paragraph -> first.spans
                is NoteBlock.Quote -> first.spans
                is NoteBlock.MathBlock -> first.spans
                else -> emptyList()
            }
            RichTextState.fromSpans(spans)
        }
    )

    private val initialTable = initialBlocks.firstOrNull { it is NoteBlock.Table } as? NoteBlock.Table

    val tableHeaders: SnapshotStateList<RichTextState> = mutableStateListOf<RichTextState>().apply {
        if (initialTable == null || initialTable.headers.isEmpty()) {
            add(RichTextState.empty())
            add(RichTextState.empty())
        } else {
            initialTable.headers.forEach { add(RichTextState.fromSpans(it)) }
        }
    }

    val tableRows: SnapshotStateList<MutableList<RichTextState>> =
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

    var focusedCell by mutableStateOf(RichTableCellRef(isHeader = true, rowIndex = 0, colIndex = 0))

    private val initialImage = initialBlocks.firstOrNull { it is NoteBlock.Image } as? NoteBlock.Image

    var imageUri by mutableStateOf(initialImage?.uri.orEmpty())
    var imageCaption by mutableStateOf(initialImage?.caption.orEmpty())
    var imageWidthPct by mutableIntStateOf(
        (initialImage?.widthPct ?: ImageBlockMath.DEFAULT_NEW_WIDTH_PCT)
            .coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT)
    )
    var imageAlign by mutableStateOf(initialImage?.align ?: ImageAlign.CENTER)
    var imageStretchY by mutableFloatStateOf(
        (initialImage?.stretchY ?: 1f).coerceIn(ImageBlockMath.MIN_STRETCH_Y, ImageBlockMath.MAX_STRETCH_Y)
    )
    var imageCropLeft by mutableFloatStateOf((initialImage?.cropLeft ?: 0f).coerceIn(0f, 0.85f))
    var imageCropTop by mutableFloatStateOf((initialImage?.cropTop ?: 0f).coerceIn(0f, 0.85f))
    var imageCropRight by mutableFloatStateOf((initialImage?.cropRight ?: 1f).coerceIn(0.15f, 1f))
    var imageCropBottom by mutableFloatStateOf((initialImage?.cropBottom ?: 1f).coerceIn(0.15f, 1f))

    var isCroppingImage by mutableStateOf(false)
    var draftCropLeft by mutableFloatStateOf(imageCropLeft)
    var draftCropTop by mutableFloatStateOf(imageCropTop)
    var draftCropRight by mutableFloatStateOf(imageCropRight)
    var draftCropBottom by mutableFloatStateOf(imageCropBottom)

    val activeRichState: RichTextState?
        get() = when (kind) {
            EditableItemKind.TABLE -> {
                if (focusedCell.isHeader) {
                    tableHeaders.getOrNull(focusedCell.colIndex)
                } else {
                    tableRows.getOrNull(focusedCell.rowIndex)?.getOrNull(focusedCell.colIndex)
                }
            }
            EditableItemKind.HEADING,
            EditableItemKind.PARAGRAPH,
            EditableItemKind.QUOTE -> textState
            else -> null
        }

    val canSave: Boolean
        get() = when {
            kind == EditableItemKind.DIVIDER -> true
            editMode == BlockEditMode.RAW -> rawDraft.text.isNotBlank()
            kind == EditableItemKind.IMAGE -> imageUri.isNotBlank()
            kind == EditableItemKind.TABLE -> {
                tableHeaders.any { it.text.isNotBlank() } ||
                    tableRows.any { row -> row.any { it.text.isNotBlank() } }
            }
            else -> textState.text.isNotBlank()
        }

    private data class DraftSnapshot(
        val kind: EditableItemKind,
        val editMode: BlockEditMode,
        val headingLevel: Int,
        val textState: RichTextState,
        val rawDraft: TextFieldValue,
        val tableHeaders: List<RichTextState>,
        val tableRows: List<List<RichTextState>>,
        val imageUri: String,
        val imageCaption: String,
        val imageWidthPct: Int,
        val imageAlign: ImageAlign,
        val imageStretchY: Float,
        val imageCropLeft: Float,
        val imageCropTop: Float,
        val imageCropRight: Float,
        val imageCropBottom: Float,
    )

    private val undoStack = ArrayDeque<DraftSnapshot>()
    private val redoStack = ArrayDeque<DraftSnapshot>()
    private var lastTextSnapshotMs: Long = 0L
    private var lastTextEditKind: Int = 0 // 0=none, 1=insert, -1=delete

    val canUndoDraft: Boolean
        get() = undoStack.isNotEmpty()
    val canRedoDraft: Boolean
        get() = redoStack.isNotEmpty()

    private fun captureSnapshot() = DraftSnapshot(
        kind = kind,
        editMode = editMode,
        headingLevel = headingLevel,
        textState = textState,
        rawDraft = rawDraft,
        tableHeaders = tableHeaders.toList(),
        tableRows = tableRows.map { it.toList() },
        imageUri = imageUri,
        imageCaption = imageCaption,
        imageWidthPct = imageWidthPct,
        imageAlign = imageAlign,
        imageStretchY = imageStretchY,
        imageCropLeft = imageCropLeft,
        imageCropTop = imageCropTop,
        imageCropRight = imageCropRight,
        imageCropBottom = imageCropBottom,
    )

    private fun pushUndoSnapshot(snapshot: DraftSnapshot = captureSnapshot()) {
        if (undoStack.size >= 40) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
        redoStack.clear()
    }

    private fun restoreSnapshot(snapshot: DraftSnapshot) {
        kind = snapshot.kind
        editMode = snapshot.editMode
        headingLevel = snapshot.headingLevel
        textState = snapshot.textState
        rawDraft = snapshot.rawDraft
        tableHeaders.clear()
        tableHeaders.addAll(snapshot.tableHeaders)
        tableRows.clear()
        snapshot.tableRows.forEach { row -> tableRows.add(row.toMutableStateList()) }
        imageUri = snapshot.imageUri
        imageCaption = snapshot.imageCaption
        imageWidthPct = snapshot.imageWidthPct
        imageAlign = snapshot.imageAlign
        imageStretchY = snapshot.imageStretchY
        imageCropLeft = snapshot.imageCropLeft
        imageCropTop = snapshot.imageCropTop
        imageCropRight = snapshot.imageCropRight
        imageCropBottom = snapshot.imageCropBottom
        isCroppingImage = false
        lastTextSnapshotMs = 0L
        lastTextEditKind = 0
    }

    private fun maybeRecordCoalescedTextEdit(
        oldText: String,
        newText: String,
        stylesChanged: Boolean,
    ) {
        if (stylesChanged) {
            pushUndoSnapshot()
            lastTextSnapshotMs = 0L
            lastTextEditKind = 0
            return
        }
        if (oldText == newText) return
        val now = System.currentTimeMillis()
        val delta = newText.length - oldText.length
        val editKind = if (delta >= 0) 1 else -1
        val isBoundary = kotlin.math.abs(delta) > 1 ||
            (delta == 1 && newText.lastOrNull()?.let { it == ' ' || it == '\n' } == true)
        val shouldRecord = undoStack.isEmpty() ||
            isBoundary ||
            editKind != lastTextEditKind ||
            (now - lastTextSnapshotMs) > 450L
        if (shouldRecord) {
            pushUndoSnapshot()
            lastTextSnapshotMs = now
            lastTextEditKind = editKind
        }
    }

    fun updateTextState(next: RichTextState) {
        val current = textState
        maybeRecordCoalescedTextEdit(
            oldText = current.text,
            newText = next.text,
            stylesChanged = current.text == next.text && current.styles != next.styles,
        )
        textState = next
    }

    fun updateRawDraft(next: TextFieldValue, forceSnapshot: Boolean = false) {
        val current = rawDraft
        if (forceSnapshot && next.text != current.text) {
            pushUndoSnapshot()
            lastTextSnapshotMs = 0L
            lastTextEditKind = 0
        } else {
            maybeRecordCoalescedTextEdit(
                oldText = current.text,
                newText = next.text,
                stylesChanged = false,
            )
        }
        rawDraft = next
    }

    fun undoDraft(): Boolean {
        if (undoStack.isEmpty()) return false
        val current = captureSnapshot()
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        restoreSnapshot(previous)
        return true
    }

    fun redoDraft(): Boolean {
        if (redoStack.isEmpty()) return false
        val current = captureSnapshot()
        val next = redoStack.removeLast()
        if (undoStack.size >= 40) {
            undoStack.removeFirst()
        }
        undoStack.addLast(current)
        restoreSnapshot(next)
        return true
    }

    fun applyRichTransform(transform: (RichTextState) -> RichTextState) {
        val before = captureSnapshot()
        var changed = false
        when (kind) {
            EditableItemKind.TABLE -> {
                if (focusedCell.isHeader && focusedCell.colIndex in tableHeaders.indices) {
                    val prev = tableHeaders[focusedCell.colIndex]
                    val next = transform(prev)
                    if (next != prev) {
                        tableHeaders[focusedCell.colIndex] = next
                        changed = true
                    }
                } else if (!focusedCell.isHeader && focusedCell.rowIndex in tableRows.indices) {
                    val row = tableRows[focusedCell.rowIndex]
                    if (focusedCell.colIndex in row.indices) {
                        val prev = row[focusedCell.colIndex]
                        val next = transform(prev)
                        if (next != prev) {
                            row[focusedCell.colIndex] = next
                            changed = true
                        }
                    }
                }
            }
            EditableItemKind.HEADING,
            EditableItemKind.PARAGRAPH,
            EditableItemKind.QUOTE,
            EditableItemKind.EQUATION -> {
                val prev = textState
                val next = transform(prev)
                if (next != prev) {
                    textState = next
                    changed = true
                }
            }
            else -> Unit
        }
        if (changed) {
            pushUndoSnapshot(before)
            lastTextSnapshotMs = 0L
            lastTextEditKind = 0
        }
    }

    fun updateImageUri(uri: String) {
        pushUndoSnapshot()
        imageUri = uri
        imageStretchY = 1f
        imageCropLeft = 0f
        imageCropTop = 0f
        imageCropRight = 1f
        imageCropBottom = 1f
        isCroppingImage = false
    }

    fun updateImageCaption(caption: String) {
        imageCaption = caption
    }

    fun updateImageAlign(align: ImageAlign) {
        if (align == imageAlign) return
        pushUndoSnapshot()
        imageAlign = align
    }

    fun resetImageStretch() {
        if (!ImageBlockMath.isStretched(imageStretchY)) return
        pushUndoSnapshot()
        imageStretchY = 1f
    }

    fun resetImageStretchAndCrop() {
        val cropped = ImageBlockMath.isCropped(imageCropLeft, imageCropTop, imageCropRight, imageCropBottom)
        if (!ImageBlockMath.isStretched(imageStretchY) && !cropped) return
        pushUndoSnapshot()
        imageStretchY = 1f
        imageCropLeft = 0f
        imageCropTop = 0f
        imageCropRight = 1f
        imageCropBottom = 1f
        isCroppingImage = false
    }

    fun enterCropMode() {
        draftCropLeft = imageCropLeft
        draftCropTop = imageCropTop
        draftCropRight = imageCropRight
        draftCropBottom = imageCropBottom
        isCroppingImage = true
    }

    fun cancelCropMode() {
        draftCropLeft = imageCropLeft
        draftCropTop = imageCropTop
        draftCropRight = imageCropRight
        draftCropBottom = imageCropBottom
        isCroppingImage = false
    }

    fun applyCropMode() {
        pushUndoSnapshot()
        imageCropLeft = draftCropLeft.coerceIn(0f, 0.85f)
        imageCropTop = draftCropTop.coerceIn(0f, 0.85f)
        imageCropRight = draftCropRight.coerceIn((imageCropLeft + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f)
        imageCropBottom = draftCropBottom.coerceIn((imageCropTop + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f)
        isCroppingImage = false
    }

    fun resetDraftCrop() {
        draftCropLeft = 0f
        draftCropTop = 0f
        draftCropRight = 1f
        draftCropBottom = 1f
    }

    fun setDraftCropLive(left: Float, top: Float, right: Float, bottom: Float) {
        draftCropLeft = left
        draftCropTop = top
        draftCropRight = right
        draftCropBottom = bottom
    }

    fun clearImage() {
        pushUndoSnapshot()
        imageUri = ""
        imageStretchY = 1f
        imageCropLeft = 0f
        imageCropTop = 0f
        imageCropRight = 1f
        imageCropBottom = 1f
        isCroppingImage = false
    }

    fun recordImageGestureStart() {
        pushUndoSnapshot()
    }

    fun setImageWidthLive(widthPct: Int) {
        imageWidthPct = widthPct.coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT)
    }

    fun setImageStretchLive(stretchY: Float) {
        imageStretchY = stretchY.coerceIn(ImageBlockMath.MIN_STRETCH_Y, ImageBlockMath.MAX_STRETCH_Y)
    }

    fun setImageWidthAndStretchLive(widthPct: Int, stretchY: Float) {
        imageWidthPct = widthPct.coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT)
        imageStretchY = stretchY.coerceIn(ImageBlockMath.MIN_STRETCH_Y, ImageBlockMath.MAX_STRETCH_Y)
    }

    fun toggleBold(): Boolean {
        if (kind == EditableItemKind.EQUATION || kind == EditableItemKind.DIVIDER || kind == EditableItemKind.IMAGE) return false
        if (editMode == BlockEditMode.VISUAL) {
            applyRichTransform { it.toggleStyle(RichStyleFlag.BOLD) }
        } else {
            updateRawDraft(toggleRawWrap(rawDraft, "**"), forceSnapshot = true)
        }
        return true
    }

    fun toggleItalic(): Boolean {
        if (kind == EditableItemKind.EQUATION || kind == EditableItemKind.DIVIDER || kind == EditableItemKind.IMAGE) return false
        if (editMode == BlockEditMode.VISUAL) {
            applyRichTransform { it.toggleStyle(RichStyleFlag.ITALIC) }
        } else {
            updateRawDraft(toggleRawWrap(rawDraft, "*"), forceSnapshot = true)
        }
        return true
    }

    fun selectAllActive(): Boolean {
        if (kind == EditableItemKind.DIVIDER || kind == EditableItemKind.IMAGE) return false
        if (editMode == BlockEditMode.RAW) {
            rawDraft = rawDraft.copy(selection = TextRange(0, rawDraft.text.length))
            return true
        }
        return when (kind) {
            EditableItemKind.TABLE -> {
                if (focusedCell.isHeader && focusedCell.colIndex in tableHeaders.indices) {
                    val cell = tableHeaders[focusedCell.colIndex]
                    tableHeaders[focusedCell.colIndex] = cell.copy(
                        fieldValue = cell.fieldValue.copy(selection = TextRange(0, cell.text.length)),
                    )
                    true
                } else if (!focusedCell.isHeader && focusedCell.rowIndex in tableRows.indices) {
                    val row = tableRows[focusedCell.rowIndex]
                    if (focusedCell.colIndex in row.indices) {
                        val cell = row[focusedCell.colIndex]
                        row[focusedCell.colIndex] = cell.copy(
                            fieldValue = cell.fieldValue.copy(selection = TextRange(0, cell.text.length)),
                        )
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            }
            EditableItemKind.HEADING,
            EditableItemKind.PARAGRAPH,
            EditableItemKind.QUOTE,
            EditableItemKind.EQUATION -> {
                textState = textState.copy(
                    fieldValue = textState.fieldValue.copy(selection = TextRange(0, textState.text.length)),
                )
                true
            }
            EditableItemKind.IMAGE,
            EditableItemKind.DIVIDER -> false
        }
    }

    fun insertSymbol(symbol: String) {
        if (editMode == BlockEditMode.VISUAL) {
            applyRichTransform { it.insertText(symbol) }
        } else {
            updateRawDraft(insertRawAtCursor(rawDraft, symbol), forceSnapshot = true)
        }
    }

    fun switchKind(option: EditableItemKind) {
        if (option == kind) return
        if (editMode == BlockEditMode.RAW && rawDraft.text.isNotBlank()) {
            val parsed = EditableItemHelper.parseEditedText(option, rawDraft.text, fixOptions)
            loadVisualFromBlocks(option, parsed)
        }
        kind = option
    }

    fun switchMode(target: BlockEditMode) {
        if (target == editMode) return
        if (target == BlockEditMode.VISUAL) {
            if (rawDraft.text.isNotBlank()) {
                val parsed = EditableItemHelper.parseEditedText(kind, rawDraft.text, fixOptions)
                loadVisualFromBlocks(kind, parsed)
            }
        } else {
            val md = EditableItemHelper.serializeBlocksToMarkdown(buildVisualBlocks())
            rawDraft = TextFieldValue(md, TextRange(md.length))
        }
        editMode = target
    }

    fun buildVisualBlocks(): List<NoteBlock> = when (kind) {
        EditableItemKind.HEADING -> {
            val spans = textState.toSpans()
            if (spans.isEmpty()) emptyList() else listOf(NoteBlock.Heading(headingLevel, spans))
        }
        EditableItemKind.PARAGRAPH -> EditableItemHelper.richStateToParagraphBlocks(textState)
        EditableItemKind.QUOTE -> {
            val spans = textState.toSpans()
            if (spans.isEmpty()) emptyList() else listOf(NoteBlock.Quote(spans))
        }
        EditableItemKind.EQUATION -> {
            val spans = textState.toSpans()
            if (spans.isEmpty()) emptyList() else listOf(NoteBlock.MathBlock(spans))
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
        EditableItemKind.IMAGE -> {
            if (imageUri.isBlank()) {
                emptyList()
            } else {
                listOf(
                    NoteBlock.Image(
                        uri = imageUri.trim(),
                        caption = imageCaption.trim(),
                        widthPct = imageWidthPct.coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT),
                        align = imageAlign,
                        stretchY = imageStretchY.coerceIn(ImageBlockMath.MIN_STRETCH_Y, ImageBlockMath.MAX_STRETCH_Y),
                        cropLeft = imageCropLeft.coerceIn(0f, 0.85f),
                        cropTop = imageCropTop.coerceIn(0f, 0.85f),
                        cropRight = imageCropRight.coerceIn((imageCropLeft + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f),
                        cropBottom = imageCropBottom.coerceIn((imageCropTop + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f),
                    )
                )
            }
        }
        EditableItemKind.DIVIDER -> listOf(NoteBlock.Divider)
    }

    fun buildResultBlocks(): List<NoteBlock> = when {
        kind == EditableItemKind.DIVIDER -> listOf(NoteBlock.Divider)
        editMode == BlockEditMode.VISUAL -> buildVisualBlocks()
        else -> EditableItemHelper.parseEditedText(kind, rawDraft.text, fixOptions)
    }

    private fun loadVisualFromBlocks(targetKind: EditableItemKind, blocks: List<NoteBlock>) {
        when (targetKind) {
            EditableItemKind.HEADING -> {
                val h = blocks.firstOrNull { it is NoteBlock.Heading } as? NoteBlock.Heading
                headingLevel = (h?.level ?: 2).coerceIn(1, 4)
                val fallback = h?.spans ?: (blocks.firstOrNull() as? NoteBlock.Paragraph)?.spans ?: emptyList()
                textState = RichTextState.fromSpans(fallback)
            }
            EditableItemKind.PARAGRAPH -> {
                textState = EditableItemHelper.paragraphBlocksToRichState(blocks)
            }
            EditableItemKind.QUOTE -> {
                val q = blocks.firstOrNull { it is NoteBlock.Quote } as? NoteBlock.Quote
                textState = RichTextState.fromSpans(q?.spans ?: emptyList())
            }
            EditableItemKind.EQUATION -> {
                val m = blocks.firstOrNull { it is NoteBlock.MathBlock } as? NoteBlock.MathBlock
                textState = RichTextState.fromSpans(m?.spans ?: emptyList())
            }
            EditableItemKind.IMAGE -> {
                val img = blocks.firstOrNull { it is NoteBlock.Image } as? NoteBlock.Image
                imageUri = img?.uri.orEmpty()
                imageCaption = img?.caption.orEmpty()
                imageWidthPct = (img?.widthPct ?: ImageBlockMath.DEFAULT_NEW_WIDTH_PCT)
                    .coerceIn(ImageBlockMath.MIN_WIDTH_PCT, ImageBlockMath.MAX_WIDTH_PCT)
                imageAlign = img?.align ?: ImageAlign.CENTER
                imageStretchY = (img?.stretchY ?: 1f).coerceIn(ImageBlockMath.MIN_STRETCH_Y, ImageBlockMath.MAX_STRETCH_Y)
                imageCropLeft = (img?.cropLeft ?: 0f).coerceIn(0f, 0.85f)
                imageCropTop = (img?.cropTop ?: 0f).coerceIn(0f, 0.85f)
                imageCropRight = (img?.cropRight ?: 1f).coerceIn((imageCropLeft + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f)
                imageCropBottom = (img?.cropBottom ?: 1f).coerceIn((imageCropTop + ImageBlockMath.MIN_CROP_SPAN).coerceAtMost(1f), 1f)
                isCroppingImage = false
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
                                List(colCount) { idx ->
                                    RichTextState.fromSpans(row.getOrElse(idx) { emptyList() })
                                }.toMutableStateList()
                            )
                        }
                    }
                }
                focusedCell = RichTableCellRef(isHeader = true, rowIndex = 0, colIndex = 0)
            }
            EditableItemKind.DIVIDER -> Unit
        }
    }
}

@Composable
internal fun rememberBlockEditorDraftState(
    key: Any?,
    initialKind: EditableItemKind,
    initialBlocks: List<NoteBlock>,
    fixOptions: FixOptions,
): BlockEditorDraftState = remember(key, initialKind, initialBlocks) {
    BlockEditorDraftState(
        initialKind = initialKind,
        initialBlocks = initialBlocks,
        fixOptions = fixOptions,
    )
}

@Composable
internal fun BlockEditorBody(
    state: BlockEditorDraftState,
    allowKindChange: Boolean,
    showModeHeader: Boolean = true,
    showHeadingLevelRow: Boolean = true,
    showHintText: Boolean = true,
    compactHeights: Boolean = false,
    autoFocus: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val kind = state.kind
    val editMode = state.editMode
    val focusRequester = remember { FocusRequester() }

    if (autoFocus) {
        LaunchedEffect(Unit) {
            if (kind == EditableItemKind.HEADING ||
                kind == EditableItemKind.PARAGRAPH ||
                kind == EditableItemKind.QUOTE ||
                kind == EditableItemKind.EQUATION
            ) {
                runCatching { focusRequester.requestFocus() }
            }
        }
    }

    val focusModifier = if (autoFocus) Modifier.focusRequester(focusRequester) else Modifier

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (compactHeights) 10.dp else 12.dp),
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
                            .clickable { state.switchKind(option) }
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
            if ((showModeHeader || kind == EditableItemKind.IMAGE) && !state.isCroppingImage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (kind == EditableItemKind.IMAGE) {
                        BlockModeSegmentedToggle(
                            editMode = editMode,
                            onSelectMode = state::switchMode,
                        )
                        if (editMode == BlockEditMode.RAW) {
                            Text(
                                text = stringResource(R.string.image_block_raw_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                    } else {
                        Text(
                            text = if (kind == EditableItemKind.TABLE && editMode == BlockEditMode.VISUAL) {
                                stringResource(R.string.block_table_dims, state.tableHeaders.size, state.tableRows.size)
                            } else {
                                kind.badge
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                        BlockModeSegmentedToggle(
                            editMode = editMode,
                            onSelectMode = state::switchMode,
                        )
                    }
                }
            }

            if (editMode == BlockEditMode.VISUAL) {
                when (kind) {
                    EditableItemKind.HEADING -> {
                        if (showHeadingLevelRow) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..4).forEach { lvl ->
                                    val selected = state.headingLevel == lvl
                                    Surface(
                                        onClick = { state.headingLevel = lvl },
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
                        }
                        val headingSp = when (state.headingLevel) {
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
                                state = state.textState,
                                onStateChange = { state.updateTextState(it) },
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
                                modifier = focusModifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (compactHeights) 56.dp else 92.dp)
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
                                state = state.textState,
                                onStateChange = { state.updateTextState(it) },
                                placeholder = stringResource(R.string.block_visual_placeholder),
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = cs.onSurface,
                                ),
                                autoContinueLists = true,
                                testTag = "block_visual_text_input",
                                modifier = focusModifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (compactHeights) 88.dp else 160.dp)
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
                                    state = state.textState,
                                    onStateChange = { state.updateTextState(it) },
                                    placeholder = stringResource(R.string.block_visual_quote_placeholder),
                                    textStyle = TextStyle(
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.5.sp,
                                        lineHeight = 22.sp,
                                        color = cs.onSurfaceVariant,
                                    ),
                                    testTag = "block_visual_quote_input",
                                    modifier = focusModifier
                                        .weight(1f)
                                        .heightIn(min = if (compactHeights) 76.dp else 120.dp)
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
                                state = state.textState,
                                onStateChange = { state.updateTextState(it) },
                                placeholder = stringResource(R.string.block_visual_equation_placeholder),
                                textStyle = TextStyle(
                                    fontFamily = SourceSerifMathFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 26.sp,
                                    color = cs.onSurface,
                                ),
                                testTag = "block_visual_equation_input",
                                modifier = focusModifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (compactHeights) 76.dp else 110.dp)
                                    .padding(16.dp),
                            )
                        }
                    }

                    EditableItemKind.TABLE -> {
                        VisualTableRichEditor(
                            headers = state.tableHeaders,
                            rows = state.tableRows,
                            focusedCell = state.focusedCell,
                            onFocusCell = { state.focusedCell = it },
                            onAddColumn = {
                                state.tableHeaders.add(RichTextState.empty())
                                state.tableRows.forEach { row -> row.add(RichTextState.empty()) }
                            },
                            onRemoveColumn = { colIdx ->
                                if (state.tableHeaders.size > 1 && colIdx in state.tableHeaders.indices) {
                                    state.tableHeaders.removeAt(colIdx)
                                    state.tableRows.forEach { row ->
                                        if (colIdx in row.indices) row.removeAt(colIdx)
                                    }
                                    if (state.focusedCell.colIndex >= state.tableHeaders.size) {
                                        state.focusedCell = state.focusedCell.copy(colIndex = state.tableHeaders.lastIndex)
                                    }
                                }
                            },
                            onAddRow = {
                                val cols = state.tableHeaders.size
                                state.tableRows.add(MutableList(cols) { RichTextState.empty() }.toMutableStateList())
                            },
                            onRemoveRow = { rowIdx ->
                                if (state.tableRows.size > 1 && rowIdx in state.tableRows.indices) {
                                    state.tableRows.removeAt(rowIdx)
                                    if (!state.focusedCell.isHeader && state.focusedCell.rowIndex >= state.tableRows.size) {
                                        state.focusedCell = state.focusedCell.copy(rowIndex = state.tableRows.lastIndex)
                                    }
                                }
                            },
                        )
                    }

                    EditableItemKind.IMAGE -> {
                        VisualImageBlockEditor(state = state)
                    }

                    EditableItemKind.DIVIDER -> Unit
                }

                if (showHintText && kind != EditableItemKind.IMAGE) {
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
                }
            } else {
                OutlinedTextField(
                    value = state.rawDraft,
                    onValueChange = { state.updateRawDraft(it) },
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
                    minLines = if (compactHeights) 3 else 5,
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
                        .heightIn(min = if (compactHeights) 96.dp else 160.dp)
                        .testTag("block_dialog_text_input"),
                )

                if (showHintText && kind != EditableItemKind.IMAGE) {
                    Text(
                        text = stringResource(R.string.block_fmt_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BlockFormatToolbarBar(
    state: BlockEditorDraftState,
    onInsertNextBlock: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (state.kind == EditableItemKind.IMAGE && state.editMode == BlockEditMode.VISUAL) {
        return
    }
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val kind = state.kind
    val editMode = state.editMode

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        if (editMode == BlockEditMode.VISUAL) {
            if (kind == EditableItemKind.EQUATION) {
                CompactOmegaToolbarButton(
                    showLabel = true,
                    onClick = { state.showSymbolPicker = true },
                    testTag = "equation_fmt_symbol",
                )
            } else {
                val active = state.activeRichState
                CompactToolbarIconButton(
                    icon = Icons.Outlined.FormatBold,
                    contentDescription = stringResource(R.string.block_cd_bold),
                    active = active?.isFlagActive(RichStyleFlag.BOLD) == true,
                    testTag = "rich_fmt_bold",
                    onClick = { state.applyRichTransform { it.toggleStyle(RichStyleFlag.BOLD) } },
                )
                CompactToolbarIconButton(
                    icon = Icons.Outlined.FormatItalic,
                    contentDescription = stringResource(R.string.block_cd_italic),
                    active = active?.isFlagActive(RichStyleFlag.ITALIC) == true,
                    testTag = "rich_fmt_italic",
                    onClick = { state.applyRichTransform { it.toggleStyle(RichStyleFlag.ITALIC) } },
                )
                CompactToolbarIconButton(
                    icon = Icons.Outlined.Code,
                    contentDescription = stringResource(R.string.block_cd_code),
                    active = active?.isFlagActive(RichStyleFlag.CODE) == true,
                    testTag = "rich_fmt_code",
                    onClick = { state.applyRichTransform { it.toggleStyle(RichStyleFlag.CODE) } },
                )
                CompactToolbarIconButton(
                    icon = Icons.Outlined.Superscript,
                    contentDescription = stringResource(R.string.block_cd_sup),
                    active = active?.isFlagActive(RichStyleFlag.SUP) == true,
                    testTag = "rich_fmt_sup",
                    onClick = { state.applyRichTransform { it.toggleStyle(RichStyleFlag.SUP) } },
                )
                CompactToolbarIconButton(
                    icon = Icons.Outlined.Subscript,
                    contentDescription = stringResource(R.string.block_cd_sub),
                    active = active?.isFlagActive(RichStyleFlag.SUB) == true,
                    testTag = "rich_fmt_sub",
                    onClick = { state.applyRichTransform { it.toggleStyle(RichStyleFlag.SUB) } },
                )
                if (kind == EditableItemKind.PARAGRAPH) {
                    val activeList = state.textState.activeListKind()
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(22.dp)
                            .background(colors.borderSubtle),
                    )
                    CompactToolbarIconButton(
                        icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = stringResource(R.string.block_list_bulleted),
                        active = activeList == ParagraphListKind.BULLETED,
                        testTag = "rich_fmt_bullet_list",
                        onClick = { state.applyRichTransform { it.toggleListPrefix(ordered = false) } },
                    )
                    CompactToolbarIconButton(
                        icon = Icons.Outlined.FormatListNumbered,
                        contentDescription = stringResource(R.string.block_list_numbered),
                        active = activeList == ParagraphListKind.NUMBERED,
                        testTag = "rich_fmt_numbered_list",
                        onClick = { state.applyRichTransform { it.toggleListPrefix(ordered = true) } },
                    )
                    if (activeList != ParagraphListKind.NONE) {
                        CompactToolbarIconButton(
                            icon = Icons.AutoMirrored.Outlined.FormatIndentDecrease,
                            contentDescription = stringResource(R.string.block_list_cd_outdent),
                            active = false,
                            enabled = state.textState.canOutdentList(),
                            testTag = "rich_fmt_outdent",
                            onClick = { state.applyRichTransform { it.indentListLines(increase = false) } },
                        )
                        CompactToolbarIconButton(
                            icon = Icons.AutoMirrored.Outlined.FormatIndentIncrease,
                            contentDescription = stringResource(R.string.block_list_cd_indent),
                            active = false,
                            enabled = state.textState.canIndentList(),
                            testTag = "rich_fmt_indent",
                            onClick = { state.applyRichTransform { it.indentListLines(increase = true) } },
                        )
                    }
                }
                if (kind == EditableItemKind.TABLE) {
                    CompactToolbarIconButton(
                        icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = stringResource(R.string.block_cd_bullet),
                        active = false,
                        testTag = "rich_fmt_bullet",
                        onClick = { state.applyRichTransform { it.insertLinePrefix("• ") } },
                    )
                    CompactToolbarIconButton(
                        icon = Icons.Outlined.SubdirectoryArrowLeft,
                        contentDescription = stringResource(R.string.block_cd_br),
                        active = false,
                        testTag = "rich_fmt_br",
                        onClick = { state.applyRichTransform { it.insertText("\n") } },
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(colors.borderSubtle),
                )
                CompactOmegaToolbarButton(
                    showLabel = false,
                    onClick = { state.showSymbolPicker = true },
                    testTag = "rich_fmt_symbol",
                )
            }
        } else {
            CompactToolbarIconButton(
                icon = Icons.Outlined.FormatBold,
                contentDescription = stringResource(R.string.block_cd_bold),
                active = false,
                testTag = "raw_fmt_bold",
                onClick = { state.updateRawDraft(toggleRawWrap(state.rawDraft, "**"), forceSnapshot = true) },
            )
            CompactToolbarIconButton(
                icon = Icons.Outlined.FormatItalic,
                contentDescription = stringResource(R.string.block_cd_italic),
                active = false,
                testTag = "raw_fmt_italic",
                onClick = { state.updateRawDraft(toggleRawWrap(state.rawDraft, "*"), forceSnapshot = true) },
            )
            CompactToolbarIconButton(
                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                contentDescription = stringResource(R.string.block_cd_bullet),
                active = false,
                testTag = "raw_fmt_bullet",
                onClick = { state.updateRawDraft(insertRawLinePrefix(state.rawDraft, "- "), forceSnapshot = true) },
            )
            CompactToolbarIconButton(
                icon = Icons.Outlined.Code,
                contentDescription = stringResource(R.string.block_cd_code),
                active = false,
                testTag = "raw_fmt_code",
                onClick = { state.updateRawDraft(toggleRawWrap(state.rawDraft, "`"), forceSnapshot = true) },
            )
            CompactToolbarIconButton(
                icon = Icons.Outlined.Functions,
                contentDescription = stringResource(R.string.block_cd_math),
                active = false,
                testTag = "raw_fmt_math",
                onClick = { state.updateRawDraft(toggleRawWrap(state.rawDraft, "$"), forceSnapshot = true) },
            )
            if (kind == EditableItemKind.TABLE) {
                CompactToolbarIconButton(
                    icon = Icons.Outlined.SubdirectoryArrowLeft,
                    contentDescription = stringResource(R.string.block_cd_br),
                    active = false,
                    testTag = "raw_fmt_br",
                    onClick = { state.updateRawDraft(insertRawAtCursor(state.rawDraft, "<br>"), forceSnapshot = true) },
                )
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(22.dp)
                    .background(colors.borderSubtle),
            )
            CompactOmegaToolbarButton(
                showLabel = false,
                onClick = { state.showSymbolPicker = true },
                testTag = "raw_fmt_symbol",
            )
        }
        }
        if (onInsertNextBlock != null) {
            val enabled = state.canSave
            val cd = stringResource(R.string.cd_new_block_below)
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(22.dp)
                    .background(colors.borderSubtle),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled, onClick = onInsertNextBlock)
                    .semantics {
                        this.role = Role.Button
                        this.contentDescription = cd
                    }
                    .testTag("editor_toolbar_next_block"),
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (enabled) cs.primaryContainer else cs.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (enabled) cs.primary.copy(alpha = 0.35f) else colors.borderSubtle.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (enabled) cs.onPrimaryContainer else colors.textMuted.copy(alpha = 0.45f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactToolbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                this.role = Role.Button
                this.contentDescription = contentDescription
            }
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (active && enabled) cs.primary else Color.Transparent),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    !enabled -> cs.onSurface.copy(alpha = 0.32f)
                    active -> cs.onPrimary
                    else -> cs.onSurface
                },
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CompactOmegaToolbarButton(
    showLabel: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    val cd = stringResource(R.string.symbol_cd_open_picker)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .then(if (showLabel) Modifier.padding(horizontal = 4.dp) else Modifier.width(48.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = cd
            }
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(cs.primaryContainer.copy(alpha = 0.7f))
                .padding(horizontal = if (showLabel) 12.dp else 10.dp),
        ) {
            Text(
                text = "Ω",
                style = TextStyle(
                    fontFamily = SourceSerifMathFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                ),
            )
            if (showLabel) {
                Text(
                    text = stringResource(R.string.symbol_btn_label),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = cs.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
internal fun BlockModeSegmentedToggle(
    editMode: BlockEditMode,
    onSelectMode: (BlockEditMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = cs.surfaceVariant,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ModeTab(
                label = stringResource(R.string.block_mode_visual),
                selected = editMode == BlockEditMode.VISUAL,
                testTag = "block_mode_visual",
                onClick = { onSelectMode(BlockEditMode.VISUAL) },
            )
            ModeTab(
                label = stringResource(R.string.block_mode_raw),
                selected = editMode == BlockEditMode.RAW,
                testTag = "block_mode_raw",
                onClick = { onSelectMode(BlockEditMode.RAW) },
            )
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
        return TextFieldValue(
            text.substring(0, start) + inner + text.substring(end),
            TextRange(start, start + inner.length),
        )
    }
    val updated = text.substring(0, start) + marker + selected + marker + text.substring(end)
    return TextFieldValue(updated, TextRange(start + mLen, end + mLen))
}

private fun insertRawAtCursor(value: TextFieldValue, snippet: String): TextFieldValue {
    val text = value.text
    val start = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
    val end = maxOf(value.selection.start, value.selection.end).coerceIn(start, text.length)
    return TextFieldValue(
        text.substring(0, start) + snippet + text.substring(end),
        TextRange(start + snippet.length),
    )
}

private fun insertRawLinePrefix(value: TextFieldValue, prefix: String): TextFieldValue {
    val text = value.text
    val cursor = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
    val needsNewline = cursor > 0 && text[cursor - 1] != '\n'
    val insertion = if (needsNewline) "\n$prefix" else prefix
    return insertRawAtCursor(value, insertion)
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
