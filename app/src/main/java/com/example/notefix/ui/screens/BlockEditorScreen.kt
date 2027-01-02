package com.example.notefix.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Toc
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.EditableItem
import com.example.notefix.ui.EditableItemHelper
import com.example.notefix.ui.EditableItemKind
import com.example.notefix.ui.components.BlockEditorBody
import com.example.notefix.ui.components.BlockEditorDraftState
import com.example.notefix.ui.components.BlockFormatToolbarBar
import com.example.notefix.ui.components.BlockKindDragGhost
import com.example.notefix.ui.components.BlockModeSegmentedToggle
import com.example.notefix.ui.components.BlockQuickInsertBar
import com.example.notefix.ui.components.BlockQuickInsertVerticalMenu
import com.example.notefix.ui.components.FolderPickerDialog
import com.example.notefix.ui.components.NoteOutlineModalSheet
import com.example.notefix.ui.components.NoteOutlineSideDrawer
import com.example.notefix.ui.components.NotePreview
import com.example.notefix.ui.components.QuickBlockGlyphForKind
import com.example.notefix.ui.components.SymbolPickerSheet
import com.example.notefix.ui.components.quickBlockTitleRes
import com.example.notefix.ui.components.rememberBlockEditorDraftState
import com.example.notefix.ui.components.rememberShineBorderProgress
import com.example.notefix.ui.components.shineBorder
import com.example.notefix.ui.theme.JetBrainsMonoFamily
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.SourceSerifMathFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface NewBlockDropTarget {
    data class InsertAt(val visibleIndex: Int) : NewBlockDropTarget
    data class ConvertItem(val itemId: Long) : NewBlockDropTarget
}

@Composable
fun BlockEditorScreen(
    documentTitle: String,
    rawTitle: String = documentTitle,
    editorSessionKey: String = "editor",
    items: List<EditableItem>,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onSelectByKind: (EditableItemKind) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onDragStart: () -> Unit,
    onDragMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onDragEnd: () -> Unit,
    onDuplicate: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onConvertKind: (id: Long, targetKind: EditableItemKind) -> Boolean = { _, _ -> false },
    onDuplicateSelected: () -> Int = { 0 },
    onDeleteSelected: () -> Int = { 0 },
    onMoveSelectedUp: () -> Boolean = { false },
    onMoveSelectedDown: () -> Boolean = { false },
    onSaveBlocks: (id: Long, kind: EditableItemKind, blocks: List<NoteBlock>) -> Unit,
    onInsertEmptyBlock: (kind: EditableItemKind, beforeItemId: Long?) -> Long,
    onDiscardEmptyBlock: (id: Long) -> Unit,
    fixOptions: FixOptions,
    onOpenExportStudio: () -> Unit,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    currentFolder: String = "",
    existingFolders: List<String> = emptyList(),
    onUpdateFolder: ((String) -> Unit)? = null,
    onCopyNote: (() -> Unit)? = null,
    onSendToHome: (() -> Unit)? = null,
    onDeleteNote: (() -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    onShowUndoMessage: ((String, () -> Unit) -> Unit)? = null,
    showBorderEffect: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val titleFocusRequester = remember { FocusRequester() }
    val density = LocalDensity.current
    val shineProgress = if (showBorderEffect) {
        rememberShineBorderProgress()
    } else {
        null
    }
    val edgeThresholdPx = with(density) { 56.dp.toPx() }
    val scrollStepPx = with(density) { 12.dp.toPx() }

    val selectedCount = items.count { it.selected }
    val allSelected = items.isNotEmpty() && selectedCount == items.size
    val canMoveSelectedUp = remember(items) {
        items.indices.any { i -> i > 0 && items[i].selected && !items[i - 1].selected }
    }
    val canMoveSelectedDown = remember(items) {
        items.indices.any { i -> i < items.lastIndex && items[i].selected && !items[i + 1].selected }
    }

    var selectionMode by remember { mutableStateOf(false) }
    var editingItemId by remember { mutableStateOf<Long?>(null) }
    var newlyAddedItemId by remember { mutableStateOf<Long?>(null) }
    var showOutline by remember { mutableStateOf(false) }
    var highlightedItemId by remember { mutableStateOf<Long?>(null) }
    var activeKindFilter by remember { mutableStateOf<EditableItemKind?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val displayedItems = remember(items, activeKindFilter) {
        if (activeKindFilter == null) items else items.filter { it.kind == activeKindFilter }
    }

    val outlineEntries = remember(items) { EditableItemHelper.buildOutline(items) }
    val activeOutlineItemId by remember(outlineEntries, listState) {
        derivedStateOf {
            if (outlineEntries.isEmpty()) {
                null
            } else {
                val firstIdx = listState.firstVisibleItemIndex
                outlineEntries.lastOrNull { it.itemIndex <= firstIdx }?.itemId
                    ?: outlineEntries.first().itemId
            }
        }
    }

    LaunchedEffect(outlineEntries) {
        if (outlineEntries.isEmpty() && showOutline) {
            showOutline = false
        }
    }

    LaunchedEffect(highlightedItemId) {
        if (highlightedItemId != null) {
            delay(1400L)
            highlightedItemId = null
        }
    }

    // Expandable title panel draft (Samsung Notes-style) keeps trailing spaces intact while typing
    var isTitleExpanded by remember(editorSessionKey) { mutableStateOf(false) }
    var titleDraft by remember(editorSessionKey) { mutableStateOf(rawTitle) }
    LaunchedEffect(rawTitle, isTitleExpanded) {
        if (!isTitleExpanded && titleDraft.trim() != rawTitle.trim()) {
            titleDraft = rawTitle
        }
    }

    val editingItem = if (selectionMode) null else items.firstOrNull { it.id == editingItemId }
    val activeDraftState = editingItem?.let { item ->
        rememberBlockEditorDraftState(
            key = item.id,
            initialKind = item.kind,
            initialBlocks = item.blocks,
            fixOptions = fixOptions,
        )
    }

    var showFolderDialog by remember { mutableStateOf(false) }
    var showDeleteNoteDialog by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showHeaderQuickPicker by remember { mutableStateOf(false) }
    var headerPickerPinnedByClick by remember { mutableStateOf(false) }
    val addBlockHoverSource = remember { MutableInteractionSource() }
    val quickPickerHoverSource = remember { MutableInteractionSource() }
    val isAddBlockHovered by addBlockHoverSource.collectIsHoveredAsState()
    val isQuickPickerHovered by quickPickerHoverSource.collectIsHoveredAsState()

    // Drag-to-reorder existing blocks
    var draggingItemId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    // Drag-to-insert new block from quick-insert bar or directly from + Block (Paragraph)
    var draggingNewKind by remember { mutableStateOf<EditableItemKind?>(null) }
    var draggingFromAddButton by remember { mutableStateOf(false) }
    var addBlockRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var bottomBarHeightPx by remember { mutableFloatStateOf(0f) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var dropTarget by remember { mutableStateOf<NewBlockDropTarget?>(null) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var rootWidth by remember { mutableFloatStateOf(0f) }
    var listTopRoot by remember { mutableFloatStateOf(0f) }
    var listBottomRoot by remember { mutableFloatStateOf(0f) }
    var ghostSize by remember { mutableStateOf(IntSize.Zero) }

    val latestItems by rememberUpdatedState(items)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val convertedFmt = stringResource(R.string.snackbar_block_converted)

    fun dismissQuickPickers() {
        showHeaderQuickPicker = false
        headerPickerPinnedByClick = false
    }

    // Pop open quick-insert row on cursor hover; auto-close after a short grace period when cursor leaves
    val isDraggingNewBlock = draggingNewKind != null
    LaunchedEffect(
        isAddBlockHovered,
        isQuickPickerHovered,
        showHeaderQuickPicker,
        headerPickerPinnedByClick,
        isDraggingNewBlock,
        selectionMode,
    ) {
        if (selectionMode) return@LaunchedEffect
        if (isAddBlockHovered && !showHeaderQuickPicker) {
            showHeaderQuickPicker = true
            headerPickerPinnedByClick = false
        } else if (
            showHeaderQuickPicker &&
            !headerPickerPinnedByClick &&
            !isAddBlockHovered &&
            !isQuickPickerHovered &&
            !isDraggingNewBlock
        ) {
            delay(260L)
            showHeaderQuickPicker = false
        }
    }

    fun clearNewBlockDrag() {
        draggingNewKind = null
        draggingFromAddButton = false
        dropTarget = null
    }

    fun computeDropTarget(
        pointerRoot: Offset,
        draggedKind: EditableItemKind? = draggingNewKind,
    ): NewBlockDropTarget? {
        val cancelThresholdPx = with(density) { 12.dp.toPx() }
        if (pointerRoot.y < listTopRoot - cancelThresholdPx) return null
        if (listBottomRoot > listTopRoot && pointerRoot.y > listBottomRoot + cancelThresholdPx) return null
        val currentItems = latestItems
        if (currentItems.isEmpty()) return NewBlockDropTarget.InsertAt(0)
        val layoutInfo = listState.layoutInfo
        val visibleInfos = layoutInfo.visibleItemsInfo.filter { it.key is Long }
        if (visibleInfos.isEmpty()) return NewBlockDropTarget.InsertAt(currentItems.size)
        val pointerInViewport = pointerRoot.y - listTopRoot + layoutInfo.viewportStartOffset

        // Hovering the body of a different text block (Paragraph/Heading/Quote) with a text kind converts it in place
        if (draggedKind != null && EditableItemHelper.canConvertKind(draggedKind)) {
            val hoveredInfo = visibleInfos.firstOrNull { info ->
                pointerInViewport >= info.offset && pointerInViewport <= info.offset + info.size
            }
            if (hoveredInfo != null) {
                val hoveredItem = currentItems.firstOrNull { it.id == hoveredInfo.key }
                if (hoveredItem != null &&
                    EditableItemHelper.canConvertKind(hoveredItem.kind) &&
                    hoveredItem.kind != draggedKind
                ) {
                    val maxEdgePx = with(density) { 26.dp.toPx() }
                    val edgePx = minOf(hoveredInfo.size * 0.24f, maxEdgePx)
                    if (pointerInViewport >= hoveredInfo.offset + edgePx &&
                        pointerInViewport <= hoveredInfo.offset + hoveredInfo.size - edgePx
                    ) {
                        return NewBlockDropTarget.ConvertItem(hoveredItem.id)
                    }
                }
            }
        }

        val firstAfter = visibleInfos.firstOrNull { info ->
            pointerInViewport < info.offset + info.size / 2f
        }
        val insertIdx = if (firstAfter != null) {
            currentItems.indexOfFirst { it.id == firstAfter.key }
                .takeIf { it >= 0 } ?: currentItems.size
        } else {
            val lastIdx = currentItems.indexOfFirst { it.id == visibleInfos.last().key }
            if (lastIdx >= 0) (lastIdx + 1).coerceAtMost(currentItems.size) else currentItems.size
        }
        return NewBlockDropTarget.InsertAt(insertIdx)
    }

    fun updateDropTarget(
        pointerRoot: Offset,
        draggedKind: EditableItemKind? = draggingNewKind,
    ) {
        dragPointerRoot = pointerRoot
        val next = computeDropTarget(pointerRoot, draggedKind)
        if (next != dropTarget) {
            dropTarget = next
            if (next != null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun commitActiveEditAndClose() {
        val activeItem = editingItem
        val draft = activeDraftState
        val wasNew = activeItem != null && activeItem.id == newlyAddedItemId
        var hasContent = true
        if (activeItem != null && draft != null) {
            val targetKind = draft.kind
            val blocks = draft.buildResultBlocks()
            hasContent = blocks.isNotEmpty() &&
                !EditableItemHelper.isItemContentEmpty(activeItem.copy(kind = targetKind, blocks = blocks))
            if (hasContent && (blocks != activeItem.blocks || targetKind != activeItem.kind)) {
                onSaveBlocks(activeItem.id, targetKind, blocks)
            }
        }
        editingItemId = null
        newlyAddedItemId = null
        if (wasNew && !hasContent) {
            onDiscardEmptyBlock(activeItem.id)
        }
    }

    fun collapseTitleEditor() {
        focusManager.clearFocus()
        isTitleExpanded = false
    }

    fun openTitleEditor() {
        commitActiveEditAndClose()
        dismissQuickPickers()
        if (selectionMode) selectionMode = false
        isTitleExpanded = true
    }

    fun insertAndEdit(kind: EditableItemKind, beforeItemId: Long? = null) {
        commitActiveEditAndClose()
        dismissQuickPickers()
        activeKindFilter = null
        showFilterSheet = false
        if (isTitleExpanded) {
            collapseTitleEditor()
        }
        val newId = onInsertEmptyBlock(kind, beforeItemId)
        if (kind != EditableItemKind.DIVIDER) {
            newlyAddedItemId = newId
            editingItemId = newId
        }
    }

    fun splitBlockAfter(sourceItem: EditableItem, draft: BlockEditorDraftState) {
        val targetKind = draft.kind
        val blocks = draft.buildResultBlocks()
        val hasContent = blocks.isNotEmpty() &&
            !EditableItemHelper.isItemContentEmpty(
                sourceItem.copy(kind = targetKind, blocks = blocks)
            )
        if (!hasContent) return
        val currentItems = latestItems
        val sourceIndex = currentItems.indexOfFirst { it.id == sourceItem.id }
        val beforeItemId = if (sourceIndex >= 0) currentItems.getOrNull(sourceIndex + 1)?.id else null
        if (blocks != sourceItem.blocks || targetKind != sourceItem.kind) {
            onSaveBlocks(sourceItem.id, targetKind, blocks)
        }
        dismissQuickPickers()
        if (isTitleExpanded) {
            collapseTitleEditor()
        }
        val newId = onInsertEmptyBlock(EditableItemKind.PARAGRAPH, beforeItemId)
        newlyAddedItemId = newId
        editingItemId = newId
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun editNextBlockFromCurrent(): Boolean {
        val current = editingItem ?: return false
        val nextId = EditableItemHelper.nextEditableItemId(latestItems, current.id) ?: return false
        commitActiveEditAndClose()
        dismissQuickPickers()
        editingItemId = nextId
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        return true
    }

    fun finishNewBlockDrag() {
        val kind = draggingNewKind
        val target = dropTarget
        val currentItems = latestItems
        clearNewBlockDrag()
        if (kind == null || target == null) return
        when (target) {
            is NewBlockDropTarget.InsertAt -> {
                val beforeId = currentItems.getOrNull(target.visibleIndex)?.id
                insertAndEdit(kind, beforeItemId = beforeId)
            }
            is NewBlockDropTarget.ConvertItem -> {
                commitActiveEditAndClose()
                dismissQuickPickers()
                if (onConvertKind(target.itemId, kind)) {
                    val label = kind.badge.lowercase().replaceFirstChar { it.uppercase() }
                    onShowMessage(convertedFmt.format(label))
                }
            }
        }
    }

    // Smooth continuous auto-scroll while holding a new block near the list edges
    LaunchedEffect(draggingNewKind) {
        if (draggingNewKind == null) return@LaunchedEffect
        while (draggingNewKind != null) {
            if (latestItems.isNotEmpty() && listBottomRoot > listTopRoot) {
                val y = dragPointerRoot.y
                when {
                    y > listBottomRoot - edgeThresholdPx && y <= listBottomRoot + edgeThresholdPx -> {
                        listState.scrollBy(scrollStepPx)
                        updateDropTarget(dragPointerRoot)
                    }
                    y >= listTopRoot - 12f && y < listTopRoot + edgeThresholdPx -> {
                        listState.scrollBy(-scrollStepPx)
                        updateDropTarget(dragPointerRoot)
                    }
                }
            }
            delay(16L)
        }
    }

    // Clear inline editor if its block disappeared; auto-clear filter if matching items are gone
    LaunchedEffect(items, editingItemId, activeKindFilter) {
        val currentId = editingItemId
        if (currentId != null && items.none { it.id == currentId }) {
            editingItemId = null
            newlyAddedItemId = null
        }
        if (activeKindFilter != null && items.none { it.kind == activeKindFilter }) {
            activeKindFilter = null
        }
        if (items.isEmpty() && selectionMode) {
            selectionMode = false
        }
    }

    // Smoothly bring the actively edited block into view only when not already comfortably visible
    LaunchedEffect(editingItemId, displayedItems) {
        val id = editingItemId ?: return@LaunchedEffect
        val idx = displayedItems.indexOfFirst { it.id == id }
        if (idx < 0) return@LaunchedEffect
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
        val isFullyVisible = itemInfo != null &&
            itemInfo.offset >= layoutInfo.viewportStartOffset &&
            (itemInfo.offset + itemInfo.size) <= layoutInfo.viewportEndOffset
        if (!isFullyVisible) {
            listState.animateScrollToItem(idx)
        }
    }

    // Intercept back press for expanded title, drag-insert, inline editing, filter sheet, quick-insert bar, or Select mode
    BackHandler(enabled = isTitleExpanded) {
        collapseTitleEditor()
    }
    BackHandler(enabled = !isTitleExpanded && draggingNewKind != null) {
        clearNewBlockDrag()
    }
    BackHandler(enabled = !isTitleExpanded && draggingNewKind == null && editingItemId != null) {
        commitActiveEditAndClose()
    }
    BackHandler(enabled = !isTitleExpanded && showOutline) {
        showOutline = false
    }
    BackHandler(enabled = !isTitleExpanded && !showOutline && showFilterSheet) {
        showFilterSheet = false
    }
    BackHandler(enabled = !isTitleExpanded && !showOutline && !showFilterSheet && draggingNewKind == null && editingItemId == null && showHeaderQuickPicker) {
        dismissQuickPickers()
    }
    BackHandler(enabled = !isTitleExpanded && !showOutline && !showFilterSheet && draggingNewKind == null && editingItemId == null && !showHeaderQuickPicker && selectionMode) {
        selectionMode = false
    }

    val availableKinds = remember(items) {
        EditableItemKind.entries.filter { kind -> items.any { it.kind == kind } }
    }

    val duplicatedMsg = stringResource(R.string.snackbar_block_duplicated)
    val deletedBlockMsg = stringResource(R.string.snackbar_block_deleted)
    val dupSingleMsg = stringResource(R.string.snackbar_blocks_duplicated_single)
    val dupPluralFmt = stringResource(R.string.snackbar_blocks_duplicated_plural)
    val delSingleMsg = stringResource(R.string.snackbar_blocks_deleted_single)
    val delPluralFmt = stringResource(R.string.snackbar_blocks_deleted_plural)
    val movedFolderFmt = stringResource(R.string.snackbar_note_moved_folder)
    val removedFolderMsg = stringResource(R.string.snackbar_note_removed_folder)
    val moveUpLabel = stringResource(R.string.cd_move_up)
    val moveDownLabel = stringResource(R.string.cd_move_down)

    val triggerUndoableDelete: (String) -> Unit = { message ->
        if (onShowUndoMessage != null) {
            onShowUndoMessage(message) {
                commitActiveEditAndClose()
                onUndo()
            }
        } else {
            onShowMessage(message)
        }
    }

    val countLabel = if (selectionMode) {
        stringResource(R.string.editor_selected_count, selectedCount, items.size)
    } else if (items.size == 1) {
        stringResource(R.string.editor_block_count_single)
    } else {
        stringResource(R.string.editor_block_count_plural, items.size)
    }
    val subtitleText = if (currentFolder.isNotBlank()) {
        "$currentFolder · $countLabel"
    } else {
        countLabel
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val hasPrimaryMod = (keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && !keyEvent.isAltPressed
                if (keyEvent.key == Key.Escape) {
                    when {
                        isTitleExpanded -> { collapseTitleEditor(); true }
                        showOutline -> { showOutline = false; true }
                        showFilterSheet -> { showFilterSheet = false; true }
                        editingItemId != null -> { focusManager.clearFocus(); commitActiveEditAndClose(); true }
                        showHeaderQuickPicker -> { dismissQuickPickers(); true }
                        selectionMode -> { selectionMode = false; true }
                        else -> false
                    }
                } else if (!hasPrimaryMod) {
                    false
                } else {
                    val draft = activeDraftState
                    when (keyEvent.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            when {
                                isTitleExpanded -> { collapseTitleEditor(); true }
                                draft != null -> { focusManager.clearFocus(); commitActiveEditAndClose(); true }
                                else -> false
                            }
                        }
                        Key.B -> {
                            if (!isTitleExpanded && draft != null && !keyEvent.isShiftPressed) {
                                draft.toggleBold()
                            } else {
                                false
                            }
                        }
                        Key.I -> {
                            if (!isTitleExpanded && draft != null && !keyEvent.isShiftPressed) {
                                draft.toggleItalic()
                            } else {
                                false
                            }
                        }
                        Key.A -> {
                            when {
                                !isTitleExpanded && draft != null && !keyEvent.isShiftPressed -> draft.selectAllActive()
                                !isTitleExpanded && draft == null && selectionMode -> { onSelectAll(); true }
                                else -> false
                            }
                        }
                        Key.Z -> {
                            if (keyEvent.isShiftPressed) {
                                // Ctrl/Cmd + Shift + Z -> Redo
                                if (!isTitleExpanded && draft != null && draft.redoDraft()) {
                                    true
                                } else if (!isTitleExpanded && canRedo) {
                                    commitActiveEditAndClose()
                                    onRedo()
                                    true
                                } else {
                                    false
                                }
                            } else {
                                // Ctrl/Cmd + Z -> Undo
                                if (!isTitleExpanded && draft != null && draft.undoDraft()) {
                                    true
                                } else if (!isTitleExpanded && canUndo) {
                                    commitActiveEditAndClose()
                                    onUndo()
                                    true
                                } else {
                                    false
                                }
                            }
                        }
                        Key.Y -> {
                            if (!isTitleExpanded && !keyEvent.isShiftPressed) {
                                if (draft != null && draft.redoDraft()) {
                                    true
                                } else if (canRedo) {
                                    commitActiveEditAndClose()
                                    onRedo()
                                    true
                                } else {
                                    false
                                }
                            } else {
                                false
                            }
                        }
                        Key.N -> {
                            if (!isTitleExpanded && !selectionMode && !keyEvent.isShiftPressed) {
                                val current = editingItem
                                if (current != null && draft != null) {
                                    splitBlockAfter(current, draft)
                                } else {
                                    insertAndEdit(EditableItemKind.PARAGRAPH)
                                }
                                true
                            } else {
                                false
                            }
                        }
                        Key.S -> {
                            if (!isTitleExpanded && !selectionMode && !keyEvent.isShiftPressed && draft != null) {
                                editNextBlockFromCurrent()
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
            }
            .onGloballyPositioned { coords ->
                rootOrigin = coords.positionInRoot()
                rootWidth = coords.size.width.toFloat()
            },
    ) {
        val isExpandedWidth = maxWidth >= 700.dp
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Surface(
                color = colors.headerSurface,
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                commitActiveEditAndClose()
                                if (selectionMode) {
                                    selectionMode = false
                                } else {
                                    onBack()
                                }
                            },
                            modifier = Modifier.testTag("editor_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = cs.onSurface,
                            )
                        }
                        val editTitleCd = stringResource(R.string.cd_edit_note_title)
                        val hasTitle = titleDraft.trim().isNotEmpty()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = editTitleCd,
                                    onClick = { openTitleEditor() },
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("editor_header_title"),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = if (hasTitle) titleDraft.trim() else stringResource(R.string.notes_title_placeholder),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (hasTitle) cs.onSurface else colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (onTogglePin != null) {
                            IconButton(
                                onClick = onTogglePin,
                                modifier = Modifier.testTag("editor_pin_button"),
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = stringResource(
                                        if (isPinned) R.string.notes_action_unpin else R.string.notes_action_pin
                                    ),
                                    modifier = Modifier.size(20.dp),
                                    tint = if (isPinned) cs.primary else cs.onSurfaceVariant,
                                )
                            }
                        }
                        Box {
                            IconButton(
                                onClick = {
                                    dismissQuickPickers()
                                    overflowExpanded = true
                                },
                                modifier = Modifier.testTag("editor_more_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.notes_action_more),
                                    tint = cs.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = overflowExpanded,
                                onDismissRequest = { overflowExpanded = false },
                                containerColor = cs.surface,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.cd_rename_document)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        openTitleEditor()
                                    },
                                )
                                if (onUpdateFolder != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.notes_folder_action)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.FolderOpen,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            showFolderDialog = true
                                        },
                                    )
                                }
                                if (onCopyNote != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.notes_action_copy)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            commitActiveEditAndClose()
                                            onCopyNote()
                                        },
                                    )
                                }
                                if (onSendToHome != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.notes_action_send_home)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            commitActiveEditAndClose()
                                            onSendToHome()
                                        },
                                    )
                                }
                                if (onDeleteNote != null) {
                                    HorizontalDivider(color = colors.borderSubtle)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.notes_action_delete),
                                                color = colors.danger,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = null,
                                                tint = colors.danger,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            overflowExpanded = false
                                            showDeleteNoteDialog = true
                                        },
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

                    // Compact utility bar: switches cleanly between Writing and Select mode
                    if (selectionMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.editor_selected_count, selectedCount, items.size),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = cs.onSurface,
                            )
                            TextButton(
                                onClick = { selectionMode = false },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("editor_select_done_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.editor_action_done),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        commitActiveEditAndClose()
                                        dismissQuickPickers()
                                        onUndo()
                                    },
                                    enabled = canUndo,
                                    modifier = Modifier.testTag("editor_undo_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                                        contentDescription = stringResource(R.string.cd_undo),
                                        modifier = Modifier.size(20.dp),
                                        tint = if (canUndo) cs.onSurface else colors.textMuted.copy(alpha = 0.35f),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        commitActiveEditAndClose()
                                        dismissQuickPickers()
                                        onRedo()
                                    },
                                    enabled = canRedo,
                                    modifier = Modifier.testTag("editor_redo_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Redo,
                                        contentDescription = stringResource(R.string.cd_redo),
                                        modifier = Modifier.size(20.dp),
                                        tint = if (canRedo) cs.onSurface else colors.textMuted.copy(alpha = 0.35f),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = cs.surfaceVariant.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, colors.borderSubtle),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .background(colors.success, CircleShape),
                                        )
                                        Text(
                                            text = countLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(end = 4.dp),
                            ) {
                                if (outlineEntries.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            focusManager.clearFocus()
                                            commitActiveEditAndClose()
                                            dismissQuickPickers()
                                            showFilterSheet = false
                                            showOutline = !showOutline
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (showOutline) cs.primaryContainer else Color.Transparent,
                                        border = if (showOutline) {
                                            BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
                                        } else {
                                            BorderStroke(1.dp, colors.borderSubtle)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("editor_outline_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Toc,
                                                contentDescription = stringResource(R.string.cd_open_outline),
                                                tint = if (showOutline) cs.primary else cs.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp),
                                            )
                                            if (isExpandedWidth) {
                                                Text(
                                                    text = stringResource(R.string.editor_outline_title),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = if (showOutline) cs.onPrimaryContainer else cs.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (items.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            commitActiveEditAndClose()
                                            dismissQuickPickers()
                                            showFilterSheet = false
                                            activeKindFilter = null
                                            selectionMode = true
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = cs.surface,
                                        border = BorderStroke(1.dp, cs.outline),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("editor_select_mode_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Checklist,
                                                contentDescription = stringResource(R.string.cd_select_blocks),
                                                tint = cs.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.editor_action_select),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = cs.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = cs.outline, thickness = 1.dp)
                }
            }

            // Active block-type filter indicator
            AnimatedVisibility(
                visible = activeKindFilter != null && !selectionMode,
                enter = expandVertically(spring()) + fadeIn(),
                exit = shrinkVertically(spring()) + fadeOut(),
            ) {
                val filterKind = activeKindFilter
                if (filterKind != null) {
                    Surface(
                        color = cs.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.editor_filter_showing,
                                        filterKind.pluralLabel,
                                        displayedItems.size,
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = cs.onSurface,
                                )
                                TextButton(
                                    onClick = { activeKindFilter = null },
                                    modifier = Modifier.testTag("editor_filter_show_all"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.editor_action_show_all),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = cs.primary,
                                    )
                                }
                            }
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                        }
                    }
                }
            }

            // Selection filter chips — shown only in Select mode
            AnimatedVisibility(
                visible = selectionMode && items.isNotEmpty(),
                enter = expandVertically(spring()) + fadeIn(),
                exit = shrinkVertically(spring()) + fadeOut(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EditorFilterChip(
                            label = "All (${items.size})",
                            selected = allSelected,
                            onClick = onSelectAll,
                            testTag = "filter_all",
                        )
                        availableKinds.forEach { kind ->
                            val kindCount = items.count { it.kind == kind }
                            val kindOnlySelected = kindCount > 0 &&
                                items.all { if (it.kind == kind) it.selected else !it.selected }
                            EditorFilterChip(
                                label = "${kind.pluralLabel} ($kindCount)",
                                selected = kindOnlySelected,
                                onClick = { onSelectByKind(kind) },
                                testTag = "filter_${kind.name.lowercase()}",
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = selectedCount > 0,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(120)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(cs.outline),
                            )
                            val clearHoverSource = remember { MutableInteractionSource() }
                            val isClearHovered by clearHoverSource.collectIsHoveredAsState()
                            val clearBorderColor = if (isClearHovered) {
                                colors.danger.copy(alpha = 0.65f)
                            } else {
                                cs.outline
                            }
                            Surface(
                                onClick = onClearSelection,
                                shape = RoundedCornerShape(9.dp),
                                color = if (isClearHovered) colors.dangerContainer else Color.Transparent,
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .hoverable(clearHoverSource)
                                    .drawBehind {
                                        val strokeWidth = 1.dp.toPx()
                                        val radiusPx = 9.dp.toPx()
                                        drawRoundRect(
                                            color = clearBorderColor,
                                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                                            style = Stroke(
                                                width = strokeWidth,
                                                pathEffect = PathEffect.dashPathEffect(
                                                    floatArrayOf(8f, 6f),
                                                    0f,
                                                ),
                                            ),
                                        )
                                    }
                                    .testTag("filter_clear"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = null,
                                        tint = if (isClearHovered) colors.danger else cs.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.clear_label),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = if (isClearHovered) colors.danger else cs.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Editable block list
            if (items.isEmpty()) {
                val emptyCanvasLabel = stringResource(R.string.editor_empty_canvas_hint)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            listTopRoot = pos.y
                            listBottomRoot = pos.y + coords.size.height
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClickLabel = emptyCanvasLabel,
                            onClick = { insertAndEdit(EditableItemKind.PARAGRAPH) },
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("editor_empty_canvas"),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 820.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val emptyGhostKind = draggingNewKind
                        AnimatedVisibility(
                            visible = emptyGhostKind != null &&
                                dropTarget == NewBlockDropTarget.InsertAt(0),
                            enter = expandVertically(
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ) + fadeIn(tween(120)),
                            exit = shrinkVertically(
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            ) + fadeOut(tween(90)),
                        ) {
                            GhostBlockSlot(
                                kind = emptyGhostKind ?: EditableItemKind.PARAGRAPH,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_ghost_slot_empty"),
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = emptyCanvasLabel,
                                            onClick = { insertAndEdit(EditableItemKind.PARAGRAPH) },
                                        )
                                        .padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 16.dp,
                                            bottom = 10.dp,
                                        )
                                        .testTag("editor_empty_start_paragraph"),
                                ) {
                                    Text(
                                        text = emptyCanvasLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                }
                                StarterBlockIconStrip(
                                    currentKind = EditableItemKind.PARAGRAPH,
                                    onSelectKind = { kind -> insertAndEdit(kind) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = editingItemId != null,
                            onClick = {
                                focusManager.clearFocus()
                                commitActiveEditAndClose()
                            },
                        )
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            listTopRoot = pos.y
                            listBottomRoot = pos.y + coords.size.height
                        },
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    itemsIndexed(
                        items = displayedItems,
                        key = { _, item -> item.id },
                    ) { index, item ->
                        val isDragging = draggingItemId == item.id
                        val isEditing = !selectionMode && editingItemId == item.id
                        val translation = if (isDragging) dragOffsetY else 0f
                        val realIndex = items.indexOfFirst { it.id == item.id }.coerceAtLeast(0)

                        val dragHandleModifier = Modifier
                            .pointerInput(item.id) {
                                detectDragGestures(
                                    onDragStart = {
                                        commitActiveEditAndClose()
                                        dismissQuickPickers()
                                        draggingItemId = item.id
                                        dragOffsetY = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestOnDragStart()
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val layoutInfo = listState.layoutInfo
                                        val visibleInfos = layoutInfo.visibleItemsInfo.filter { it.key is Long }
                                        val currentInfo = visibleInfos.firstOrNull { it.key == item.id }
                                            ?: return@detectDragGestures
                                        val draggedCenterY = currentInfo.offset + currentInfo.size / 2f + dragOffsetY

                                        val targetInfo = when {
                                            dragAmount.y > 0f -> visibleInfos.firstOrNull { candidate ->
                                                candidate.index > currentInfo.index &&
                                                    draggedCenterY > candidate.offset + candidate.size / 2f
                                            }
                                            dragAmount.y < 0f -> visibleInfos.lastOrNull { candidate ->
                                                candidate.index < currentInfo.index &&
                                                    draggedCenterY < candidate.offset + candidate.size / 2f
                                            }
                                            else -> null
                                        }

                                        if (targetInfo != null) {
                                            val fromReal = latestItems.indexOfFirst { it.id == item.id }
                                            val toReal = latestItems.indexOfFirst { it.id == targetInfo.key }
                                            if (fromReal >= 0 && toReal >= 0 && fromReal != toReal) {
                                                val delta = if (targetInfo.index > currentInfo.index) {
                                                    (targetInfo.offset + targetInfo.size - currentInfo.size) - currentInfo.offset
                                                } else {
                                                    targetInfo.offset - currentInfo.offset
                                                }
                                                dragOffsetY -= delta
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                latestOnDragMove(fromReal, toReal)
                                            }
                                        }

                                        // Edge auto-scroll
                                        val viewportStart = layoutInfo.viewportStartOffset.toFloat()
                                        val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
                                        val draggedTop = currentInfo.offset + dragOffsetY
                                        val draggedBottom = draggedTop + currentInfo.size
                                        when {
                                            draggedBottom > viewportEnd - edgeThresholdPx -> {
                                                scope.launch { listState.scrollBy(scrollStepPx) }
                                            }
                                            draggedTop < viewportStart + edgeThresholdPx -> {
                                                scope.launch { listState.scrollBy(-scrollStepPx) }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggingItemId = null
                                        dragOffsetY = 0f
                                        latestOnDragEnd()
                                    },
                                    onDragCancel = {
                                        draggingItemId = null
                                        dragOffsetY = 0f
                                        latestOnDragEnd()
                                    },
                                )
                            }
                            .semantics {
                                val actions = mutableListOf<CustomAccessibilityAction>()
                                if (realIndex > 0) {
                                    actions.add(
                                        CustomAccessibilityAction(moveUpLabel) {
                                            onMoveUp(item.id)
                                            true
                                        }
                                    )
                                }
                                if (realIndex in 0 until items.lastIndex) {
                                    actions.add(
                                        CustomAccessibilityAction(moveDownLabel) {
                                            onMoveDown(item.id)
                                            true
                                        }
                                    )
                                }
                                customActions = actions
                            }

                        val activeGhostKind = draggingNewKind.takeIf { activeKindFilter == null }
                        val showDropBefore = activeGhostKind != null &&
                            dropTarget == NewBlockDropTarget.InsertAt(index)
                        val showDropAfterLast = activeGhostKind != null &&
                            index == displayedItems.lastIndex &&
                            dropTarget == NewBlockDropTarget.InsertAt(items.size)
                        val convertHoverKind = activeGhostKind?.takeIf {
                            dropTarget == NewBlockDropTarget.ConvertItem(item.id)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 820.dp)
                                .zIndex(if (isDragging) 1f else 0f)
                                .then(if (isDragging) Modifier else Modifier.animateItem()),
                        ) {
                            if (activeGhostKind != null) {
                                AnimatedVisibility(
                                    visible = showDropBefore,
                                    enter = expandVertically(
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    ) + fadeIn(tween(120)),
                                    exit = shrinkVertically(
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    ) + fadeOut(tween(90)),
                                ) {
                                    GhostBlockSlot(
                                        kind = activeGhostKind,
                                        modifier = Modifier
                                            .padding(
                                                start = if (isExpandedWidth) 36.dp else 0.dp,
                                                bottom = 12.dp,
                                            )
                                            .testTag("editor_ghost_slot_$index"),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (isExpandedWidth) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .padding(top = 12.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Text(
                                            text = "%02d".format(realIndex + 1),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.5.sp,
                                            ),
                                            color = if (isEditing) cs.primary else colors.textMuted.copy(alpha = 0.65f),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                EditableBlockCard(
                                    item = item,
                                    isDragging = isDragging,
                                    isEditing = isEditing,
                                    isHighlighted = highlightedItemId == item.id,
                                    draftState = if (isEditing) activeDraftState else null,
                                    selectionMode = selectionMode,
                                    showDragHandle = !selectionMode && !isEditing && activeKindFilter == null && items.size > 1,
                                    dragHandleModifier = dragHandleModifier,
                                    convertHoverKind = convertHoverKind,
                                    showBorderEffect = showBorderEffect,
                                    shineProgress = { shineProgress?.value ?: 0f },
                                    onToggleSelect = { onToggleSelect(item.id) },
                                    onStartEdit = {
                                        if (item.kind != EditableItemKind.DIVIDER && editingItemId != item.id) {
                                            commitActiveEditAndClose()
                                            dismissQuickPickers()
                                            editingItemId = item.id
                                        } else if (item.kind == EditableItemKind.DIVIDER && editingItemId != null) {
                                            focusManager.clearFocus()
                                            commitActiveEditAndClose()
                                        }
                                    },
                                    onCommitEdit = { updatedKind, updatedBlocks ->
                                        val hasContent = updatedBlocks.isNotEmpty() &&
                                            !EditableItemHelper.isItemContentEmpty(
                                                item.copy(kind = updatedKind, blocks = updatedBlocks)
                                            )
                                        val wasNew = newlyAddedItemId == item.id
                                        if (hasContent && (updatedBlocks != item.blocks || updatedKind != item.kind)) {
                                            onSaveBlocks(item.id, updatedKind, updatedBlocks)
                                        }
                                        editingItemId = null
                                        newlyAddedItemId = null
                                        if (wasNew && !hasContent) {
                                            onDiscardEmptyBlock(item.id)
                                        }
                                    },
                                    onCancelEdit = {
                                        val wasNew = newlyAddedItemId == item.id
                                        editingItemId = null
                                        newlyAddedItemId = null
                                        if (wasNew) {
                                            onDiscardEmptyBlock(item.id)
                                        }
                                    },
                                    onDuplicate = {
                                        commitActiveEditAndClose()
                                        dismissQuickPickers()
                                        onDuplicate(item.id)
                                        onShowMessage(duplicatedMsg)
                                    },
                                    onInsertBelow = {
                                        val beforeId = items.getOrNull(realIndex + 1)?.id
                                        insertAndEdit(EditableItemKind.PARAGRAPH, beforeItemId = beforeId)
                                    },
                                    onDelete = {
                                        if (editingItemId == item.id) {
                                            editingItemId = null
                                            newlyAddedItemId = null
                                        } else if (editingItemId != null) {
                                            focusManager.clearFocus()
                                            commitActiveEditAndClose()
                                        }
                                        onDelete(item.id)
                                        triggerUndoableDelete(deletedBlockMsg)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            translationY = translation
                                            if (isDragging) {
                                                scaleX = 1.02f
                                                scaleY = 1.02f
                                                shadowElevation = 14f
                                            }
                                        },
                                )
                            }

                            if (activeGhostKind != null) {
                                AnimatedVisibility(
                                    visible = showDropAfterLast,
                                    enter = expandVertically(
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    ) + fadeIn(tween(120)),
                                    exit = shrinkVertically(
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    ) + fadeOut(tween(90)),
                                ) {
                                    GhostBlockSlot(
                                        kind = activeGhostKind,
                                        modifier = Modifier
                                            .padding(
                                                start = if (isExpandedWidth) 36.dp else 0.dp,
                                                top = 12.dp,
                                            )
                                            .testTag("editor_ghost_slot_${items.size}"),
                                    )
                                }
                            }
                        }
                    }

                    if (!selectionMode) {
                        item(key = "tap_to_add_paragraph") {
                            val dashedColor = cs.outline.copy(alpha = 0.8f)
                            Row(
                                modifier = Modifier
                                    .padding(top = 14.dp)
                                    .fillMaxWidth()
                                    .widthIn(max = 820.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (isExpandedWidth) {
                                    Spacer(modifier = Modifier.width(36.dp))
                                }
                                Surface(
                                    onClick = { insertAndEdit(EditableItemKind.PARAGRAPH) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .drawBehind {
                                            val strokeWidth = 1.dp.toPx()
                                            val radiusPx = 12.dp.toPx()
                                            drawRoundRect(
                                                color = dashedColor,
                                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                                style = Stroke(
                                                    width = strokeWidth,
                                                    pathEffect = PathEffect.dashPathEffect(
                                                        floatArrayOf(10f, 8f),
                                                        0f,
                                                    ),
                                                ),
                                            )
                                        }
                                        .testTag("editor_tap_add_paragraph"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.editor_tap_add_paragraph),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Docked bottom bar: compact formatting row above keyboard while editing, Export CTA otherwise
            Surface(
                color = colors.headerSurface,
                tonalElevation = 0.dp,
                modifier = Modifier.onSizeChanged { bottomBarHeightPx = it.height.toFloat() },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                ) {
                    HorizontalDivider(color = cs.outline, thickness = 1.dp)
                    AnimatedContent(
                        targetState = activeDraftState,
                        contentKey = { it != null },
                        transitionSpec = {
                            fadeIn(spring()) togetherWith fadeOut(spring())
                        },
                        label = "editor_bottom_bar",
                    ) { draft ->
                        if (draft != null) {
                            BlockFormatToolbarBar(
                                state = draft,
                                onInsertNextBlock = editingItem?.let { current ->
                                    { splitBlockAfter(current, draft) }
                                },
                                modifier = Modifier.testTag("editor_bottom_format_bar"),
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AnimatedVisibility(
                                    visible = selectionMode && items.isNotEmpty(),
                                    enter = expandVertically(spring()) + fadeIn(),
                                    exit = shrinkVertically(spring()) + fadeOut(),
                                ) {
                                    BulkSelectionActionBar(
                                        hasSelection = selectedCount > 0,
                                        canMoveUp = canMoveSelectedUp,
                                        canMoveDown = canMoveSelectedDown,
                                        onMoveUp = { onMoveSelectedUp() },
                                        onMoveDown = { onMoveSelectedDown() },
                                        onDuplicate = {
                                            val count = onDuplicateSelected()
                                            if (count > 0) {
                                                onShowMessage(
                                                    if (count == 1) dupSingleMsg else dupPluralFmt.format(count)
                                                )
                                            }
                                        },
                                        onDelete = {
                                            val count = onDeleteSelected()
                                            if (count > 0) {
                                                triggerUndoableDelete(
                                                    if (count == 1) delSingleMsg else delPluralFmt.format(count)
                                                )
                                            }
                                        },
                                    )
                                }
                                AnimatedVisibility(
                                    visible = !isExpandedWidth && !selectionMode && showHeaderQuickPicker,
                                    enter = expandVertically(spring()) + fadeIn(),
                                    exit = shrinkVertically(spring()) + fadeOut(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .hoverable(quickPickerHoverSource),
                                    ) {
                                        BlockQuickInsertBar(
                                            onInsertKind = { kind -> insertAndEdit(kind, beforeItemId = null) },
                                            testTagPrefix = "header_quick_add",
                                            draggingKind = draggingNewKind,
                                            showDragHint = true,
                                            onDragInsertStart = { kind, rootPos ->
                                                commitActiveEditAndClose()
                                                activeKindFilter = null
                                                showFilterSheet = false
                                                if (selectionMode) selectionMode = false
                                                draggingNewKind = kind
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                updateDropTarget(rootPos, kind)
                                            },
                                            onDragInsertMove = { rootPos ->
                                                updateDropTarget(rootPos)
                                            },
                                            onDragInsertEnd = {
                                                finishNewBlockDrag()
                                            },
                                            onDragInsertCancel = {
                                                clearNewBlockDrag()
                                            },
                                            modifier = Modifier.background(cs.surfaceVariant.copy(alpha = 0.45f)),
                                        )
                                        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                    }
                                }
                                val exportEnabled = if (selectionMode) selectedCount > 0 else items.isNotEmpty()
                                val exportLabel = if (selectionMode) {
                                    stringResource(R.string.editor_export_selected, selectedCount)
                                } else {
                                    stringResource(R.string.editor_export_all, items.size)
                                }
                                if (selectionMode) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Button(
                                            onClick = {
                                                commitActiveEditAndClose()
                                                dismissQuickPickers()
                                                onOpenExportStudio()
                                            },
                                            enabled = exportEnabled,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = cs.primary,
                                                contentColor = cs.onPrimary,
                                                disabledContainerColor = cs.primary.copy(alpha = 0.38f),
                                                disabledContentColor = cs.onPrimary.copy(alpha = 0.72f),
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .widthIn(max = 600.dp)
                                                .heightIn(min = 50.dp)
                                                .testTag("editor_export_cta"),
                                        ) {
                                            Text(
                                                text = exportLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 820.dp)
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Surface(
                                            onClick = {
                                                clearNewBlockDrag()
                                                showFilterSheet = false
                                                if (showHeaderQuickPicker && headerPickerPinnedByClick) {
                                                    dismissQuickPickers()
                                                } else {
                                                    commitActiveEditAndClose()
                                                    showHeaderQuickPicker = true
                                                    headerPickerPinnedByClick = true
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = when {
                                                draggingFromAddButton -> cs.primaryContainer
                                                showHeaderQuickPicker -> cs.primary
                                                else -> cs.surface
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    draggingFromAddButton || showHeaderQuickPicker -> cs.primary
                                                    else -> cs.outline
                                                },
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 50.dp)
                                                .alpha(if (draggingFromAddButton) 0.55f else 1f)
                                                .onGloballyPositioned { addBlockRootOrigin = it.positionInRoot() }
                                                .pointerInput(Unit) {
                                                    detectDragGestures(
                                                        onDragStart = { localOffset ->
                                                            commitActiveEditAndClose()
                                                            dismissQuickPickers()
                                                            activeKindFilter = null
                                                            showFilterSheet = false
                                                            if (isTitleExpanded) {
                                                                collapseTitleEditor()
                                                            }
                                                            if (selectionMode) selectionMode = false
                                                            draggingFromAddButton = true
                                                            draggingNewKind = EditableItemKind.PARAGRAPH
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            updateDropTarget(
                                                                addBlockRootOrigin + localOffset,
                                                                EditableItemKind.PARAGRAPH,
                                                            )
                                                        },
                                                        onDrag = { change, _ ->
                                                            change.consume()
                                                            updateDropTarget(addBlockRootOrigin + change.position)
                                                        },
                                                        onDragEnd = {
                                                            finishNewBlockDrag()
                                                        },
                                                        onDragCancel = {
                                                            clearNewBlockDrag()
                                                        },
                                                    )
                                                }
                                                .hoverable(addBlockHoverSource)
                                                .testTag("editor_add_block_button"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (showHeaderQuickPicker) {
                                                        Icons.Outlined.Close
                                                    } else {
                                                        Icons.Outlined.Add
                                                    },
                                                    contentDescription = stringResource(R.string.cd_add_block),
                                                    tint = if (showHeaderQuickPicker) cs.onPrimary else cs.onSurface,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Text(
                                                    text = stringResource(R.string.action_add_block_short),
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = if (showHeaderQuickPicker) cs.onPrimary else cs.onSurface,
                                                )
                                            }
                                        }

                                        val filterActive = activeKindFilter != null
                                        Surface(
                                            onClick = {
                                                commitActiveEditAndClose()
                                                dismissQuickPickers()
                                                showFilterSheet = !showFilterSheet
                                            },
                                            enabled = items.isNotEmpty(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (filterActive) cs.primaryContainer else cs.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (filterActive) cs.primary else cs.outline,
                                            ),
                                            modifier = Modifier
                                                .size(50.dp)
                                                .testTag("editor_filter_button"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.FilterList,
                                                    contentDescription = stringResource(R.string.editor_action_filter),
                                                    tint = when {
                                                        items.isEmpty() -> colors.textMuted.copy(alpha = 0.4f)
                                                        filterActive -> cs.primary
                                                        else -> cs.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                commitActiveEditAndClose()
                                                dismissQuickPickers()
                                                showFilterSheet = false
                                                if (!allSelected) {
                                                    onSelectAll()
                                                }
                                                onOpenExportStudio()
                                            },
                                            enabled = exportEnabled,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = cs.primary,
                                                contentColor = cs.onPrimary,
                                                disabledContainerColor = cs.primary.copy(alpha = 0.38f),
                                                disabledContentColor = cs.onPrimary.copy(alpha = 0.72f),
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 50.dp)
                                                .testTag("editor_export_cta"),
                                        ) {
                                            Text(
                                                text = exportLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Samsung Notes-style expandable title header overlay with dimmed scrim below
        AnimatedVisibility(
            visible = isTitleExpanded,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(8f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { collapseTitleEditor() },
                    )
                    .testTag("editor_title_scrim"),
            )
        }

        AnimatedVisibility(
            visible = isTitleExpanded,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeIn(tween(160)),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(9f),
        ) {
            ExpandedTitleHeaderPanel(
                value = titleDraft,
                onValueChange = { updated ->
                    titleDraft = updated
                    onUpdateTitle(updated)
                },
                onCollapse = { collapseTitleEditor() },
                focusRequester = titleFocusRequester,
                isPinned = isPinned,
                onTogglePin = onTogglePin,
                currentFolder = currentFolder,
                onOpenFolderPicker = onUpdateFolder?.let { { showFolderDialog = true } },
                metaLabel = countLabel,
            )
        }

        val activeDragKind = draggingNewKind
        if (activeDragKind != null) {
            val liftPx = with(density) { 44.dp.toPx() }
            val edgeMarginPx = with(density) { 8.dp.toPx() }
            BlockKindDragGhost(
                kind = activeDragKind,
                modifier = Modifier
                    .zIndex(10f)
                    .onSizeChanged { ghostSize = it }
                    .graphicsLayer {
                        val measured = ghostSize != IntSize.Zero
                        alpha = if (measured) 1f else 0f
                        val rawX = (dragPointerRoot.x - rootOrigin.x) - ghostSize.width / 2f
                        val maxX = (rootWidth - ghostSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                        translationX = if (rootWidth > 0f && measured) {
                            rawX.coerceIn(edgeMarginPx, maxX)
                        } else {
                            rawX
                        }
                        translationY = ((dragPointerRoot.y - rootOrigin.y) - ghostSize.height - liftPx)
                            .coerceAtLeast(edgeMarginPx)
                        scaleX = 1.05f
                        scaleY = 1.05f
                    }
                    .testTag("editor_block_drag_ghost"),
            )
        }

        if (isExpandedWidth) {
            NoteOutlineSideDrawer(
                visible = showOutline,
                entries = outlineEntries,
                activeItemId = activeOutlineItemId,
                onSelectEntry = { entry ->
                    showOutline = false
                    activeKindFilter = null
                    highlightedItemId = entry.itemId
                    scope.launch {
                        listState.animateScrollToItem(entry.itemIndex)
                    }
                },
                onDismiss = { showOutline = false },
                modifier = Modifier.zIndex(7f),
            )
        } else if (showOutline) {
            NoteOutlineModalSheet(
                entries = outlineEntries,
                activeItemId = activeOutlineItemId,
                onSelectEntry = { entry ->
                    showOutline = false
                    activeKindFilter = null
                    highlightedItemId = entry.itemId
                    scope.launch {
                        listState.animateScrollToItem(entry.itemIndex)
                    }
                },
                onDismiss = { showOutline = false },
            )
        }

        // Anchored Option A vertical Insert Block popover for landscape / expanded widths
        val popoverBottomDp = with(density) { bottomBarHeightPx.toDp() } + 6.dp
        val popoverStartDp = with(density) {
            (addBlockRootOrigin.x - rootOrigin.x).toDp()
        }.coerceIn(16.dp, (maxWidth - 248.dp).coerceAtLeast(16.dp))
        val popoverMaxHeight = (maxHeight - popoverBottomDp - 16.dp).coerceAtLeast(180.dp)
        AnimatedVisibility(
            visible = isExpandedWidth && !selectionMode && activeDraftState == null && showHeaderQuickPicker,
            enter = fadeIn(tween(150)) + slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
            exit = fadeOut(tween(120)) + slideOutVertically(
                targetOffsetY = { it / 6 },
                animationSpec = tween(130),
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = popoverStartDp, bottom = popoverBottomDp)
                .zIndex(7f),
        ) {
            BlockQuickInsertVerticalMenu(
                onInsertKind = { kind -> insertAndEdit(kind, beforeItemId = null) },
                testTagPrefix = "header_quick_add",
                draggingKind = draggingNewKind,
                maxHeight = popoverMaxHeight,
                onDragInsertStart = { kind, rootPos ->
                    commitActiveEditAndClose()
                    activeKindFilter = null
                    showFilterSheet = false
                    if (selectionMode) selectionMode = false
                    draggingNewKind = kind
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    updateDropTarget(rootPos, kind)
                },
                onDragInsertMove = { rootPos ->
                    updateDropTarget(rootPos)
                },
                onDragInsertEnd = {
                    finishNewBlockDrag()
                },
                onDragInsertCancel = {
                    clearNewBlockDrag()
                },
                modifier = Modifier
                    .hoverable(quickPickerHoverSource)
                    .alpha(if (draggingNewKind != null) 0.25f else 1f),
            )
        }

        // Filter by block type bottom sheet overlay
        AnimatedVisibility(
            visible = showFilterSheet,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(8f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showFilterSheet = false },
                    ),
            )
        }
        AnimatedVisibility(
            visible = showFilterSheet,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(tween(150)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(160),
            ) + fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(9f),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, colors.borderSubtle),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .testTag("editor_filter_sheet"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(cs.outline.copy(alpha = 0.7f)),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.editor_filter_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = cs.onSurface,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )

                    FilterSheetOptionRow(
                        label = stringResource(R.string.editor_filter_all_blocks),
                        count = items.size,
                        selected = activeKindFilter == null,
                        onClick = {
                            activeKindFilter = null
                            showFilterSheet = false
                        },
                        testTag = "filter_sheet_all",
                    )

                    availableKinds.forEach { kind ->
                        val count = items.count { it.kind == kind }
                        FilterSheetOptionRow(
                            label = kind.pluralLabel,
                            count = count,
                            selected = activeKindFilter == kind,
                            onClick = {
                                commitActiveEditAndClose()
                                activeKindFilter = kind
                                showFilterSheet = false
                            },
                            testTag = "filter_sheet_${kind.name.lowercase()}",
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }

    if (activeDraftState?.showSymbolPicker == true) {
        SymbolPickerSheet(
            onDismiss = { activeDraftState.showSymbolPicker = false },
            onInsertSymbol = { symbol ->
                activeDraftState.insertSymbol(symbol)
                activeDraftState.showSymbolPicker = false
            },
        )
    }

    if (showFolderDialog && onUpdateFolder != null) {
        FolderPickerDialog(
            currentFolder = currentFolder,
            existingFolders = existingFolders,
            onDismiss = { showFolderDialog = false },
            onSelectFolder = { chosen ->
                onUpdateFolder(chosen)
                showFolderDialog = false
                onShowMessage(
                    if (chosen.isBlank()) removedFolderMsg else movedFolderFmt.format(chosen)
                )
            },
        )
    }

    if (showDeleteNoteDialog && onDeleteNote != null) {
        AlertDialog(
            onDismissRequest = { showDeleteNoteDialog = false },
            containerColor = cs.surface,
            title = {
                Text(
                    text = stringResource(R.string.notes_delete_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.notes_delete_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteNoteDialog = false
                        onDeleteNote()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = cs.onError,
                    ),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.testTag("editor_delete_note_confirm"),
                ) {
                    Text(stringResource(R.string.notes_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteNoteDialog = false },
                    modifier = Modifier.testTag("editor_delete_note_cancel"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun EditorFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) cs.primaryContainer else cs.surface,
        border = BorderStroke(1.dp, if (selected) cs.primary.copy(alpha = 0.45f) else cs.outline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun EditableBlockCard(
    item: EditableItem,
    isDragging: Boolean,
    isEditing: Boolean,
    isHighlighted: Boolean = false,
    draftState: BlockEditorDraftState?,
    selectionMode: Boolean,
    showDragHandle: Boolean,
    dragHandleModifier: Modifier,
    convertHoverKind: EditableItemKind?,
    showBorderEffect: Boolean = true,
    shineProgress: () -> Float,
    onToggleSelect: () -> Unit,
    onStartEdit: () -> Unit,
    onCommitEdit: (EditableItemKind, List<NoteBlock>) -> Unit,
    onCancelEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onInsertBelow: () -> Unit = {},
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val shape = RoundedCornerShape(12.dp)
    val editBlockLabel = stringResource(R.string.editor_tap_to_edit)
    val displayKind = if (isEditing && draftState != null) draftState.kind else item.kind
    val isConvertTarget = convertHoverKind != null

    val borderColor by animateColorAsState(
        targetValue = when {
            isConvertTarget || isDragging || isEditing || isHighlighted -> cs.primary
            selectionMode && item.selected -> cs.primary.copy(alpha = 0.65f)
            else -> cs.outline
        },
        animationSpec = tween(220),
        label = "block_border_highlight",
    )
    val borderWidth = when {
        isConvertTarget || isHighlighted -> 2.dp
        isDragging -> 1.8.dp
        isEditing -> 1.5.dp
        selectionMode && item.selected -> 1.3.dp
        else -> 1.dp
    }
    val cardColor by animateColorAsState(
        targetValue = when {
            isConvertTarget -> cs.primaryContainer.copy(alpha = 0.34f)
            isHighlighted -> cs.primaryContainer.copy(alpha = 0.42f)
            isDragging || isEditing -> cs.surface
            selectionMode && item.selected -> cs.surface
            else -> cs.surface.copy(alpha = 0.88f)
        },
        animationSpec = tween(260),
        label = "block_card_highlight",
    )

    val badgeBg = when (displayKind) {
        EditableItemKind.HEADING -> cs.primaryContainer
        EditableItemKind.TABLE -> cs.primaryContainer.copy(alpha = 0.72f)
        EditableItemKind.EQUATION -> colors.mathBlockBg
        else -> cs.surfaceVariant
    }
    val badgeText = when (displayKind) {
        EditableItemKind.HEADING -> cs.onPrimaryContainer
        EditableItemKind.TABLE -> cs.onPrimaryContainer
        else -> cs.onSurfaceVariant
    }

    val isDarkMode = cs.background.luminance() < 0.5f
    val shineColor = if (isDarkMode) Color.White else Color.Black
    val isActiveBlock = isConvertTarget || isDragging || isEditing || isHighlighted || (selectionMode && item.selected)
    val shineWidth = if (isActiveBlock) 1.8.dp else 1.25.dp
    val shineAlpha = when {
        isActiveBlock && isDarkMode -> 0.96f
        isActiveBlock -> 0.85f
        isDarkMode -> 0.56f
        else -> 0.42f
    }
    val blockPhase = remember(item.id) {
        ((item.id.hashCode() and 0x7FFF) % 360) / 360f
    }

    Surface(
        modifier = modifier
            .then(
                if (selectionMode) {
                    Modifier
                        .clip(shape)
                        .clickable(onClick = onToggleSelect)
                } else {
                    Modifier
                }
            )
            .then(
                if (showBorderEffect) {
                    Modifier.shineBorder(
                        progress = shineProgress,
                        shineColor = shineColor,
                        cornerRadius = 12.dp,
                        borderWidth = shineWidth,
                        phaseOffset = blockPhase,
                        maxAlpha = shineAlpha,
                    )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = cardColor,
        tonalElevation = if (isEditing) 2.dp else 0.dp,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        AnimatedContent(
            targetState = if (isEditing) draftState else null,
            contentKey = { it != null },
            transitionSpec = {
                fadeIn(spring()) togetherWith fadeOut(spring())
            },
            label = "block_inline_edit",
        ) { activeDraft ->
            if (activeDraft != null) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (activeDraft.kind == EditableItemKind.IMAGE) {
                        // Image block editing keeps the exact previous header layout and controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (activeDraft.isCroppingImage) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.image_block_crop_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.6.sp,
                                            fontSize = 10.5.sp,
                                        ),
                                        color = badgeText,
                                    )
                                }
                            } else {
                                BlockKindBadge(
                                    kind = activeDraft.kind,
                                    badgeBg = badgeBg,
                                    badgeText = badgeText,
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    if (activeDraft.isCroppingImage) {
                                        activeDraft.cancelCropMode()
                                    } else {
                                        onCancelEdit()
                                    }
                                },
                                modifier = Modifier.testTag("block_inline_cancel_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_cancel_editing_block),
                                    modifier = Modifier.size(19.dp),
                                    tint = cs.onSurfaceVariant,
                                )
                            }
                            Surface(
                                onClick = {
                                    if (activeDraft.isCroppingImage) {
                                        activeDraft.applyCropMode()
                                    } else {
                                        val targetKind = activeDraft.kind
                                        val blocks = activeDraft.buildResultBlocks()
                                        val hasContent = blocks.isNotEmpty() &&
                                            !EditableItemHelper.isItemContentEmpty(
                                                item.copy(kind = targetKind, blocks = blocks)
                                            )
                                        if (hasContent) {
                                            onCommitEdit(targetKind, blocks)
                                        } else {
                                            onCancelEdit()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (activeDraft.isCroppingImage || activeDraft.canSave) cs.primary else cs.primary.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("block_inline_done_${item.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = stringResource(R.string.cd_done_editing_block),
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (activeDraft.isCroppingImage) {
                                                R.string.image_block_crop_apply
                                            } else {
                                                R.string.editor_action_done
                                            }
                                        ),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = cs.onPrimary,
                                    )
                                }
                            }
                        }
                    } else {
                        // Open Paper Workbench edit header for non-image blocks
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.headerSurface)
                                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                when (activeDraft.kind) {
                                    EditableItemKind.HEADING -> {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = cs.surfaceVariant,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                (1..4).forEach { lvl ->
                                                    val selected = activeDraft.headingLevel == lvl
                                                    Surface(
                                                        onClick = { activeDraft.headingLevel = lvl },
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (selected) cs.surface else Color.Transparent,
                                                        border = if (selected) {
                                                            BorderStroke(1.dp, cs.outline)
                                                        } else {
                                                            null
                                                        },
                                                        modifier = Modifier
                                                            .heightIn(min = 32.dp)
                                                            .testTag("heading_level_$lvl"),
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                        ) {
                                                            Text(
                                                                text = "H$lvl",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontFamily = JetBrainsMonoFamily,
                                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                                    fontSize = 11.sp,
                                                                ),
                                                                color = if (selected) cs.primary else cs.onSurfaceVariant,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    EditableItemKind.EQUATION -> {
                                        Text(
                                            text = "EQUATION",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.8.sp,
                                                fontSize = 10.sp,
                                            ),
                                            color = colors.textMuted,
                                        )
                                        BlockModeSegmentedToggle(
                                            editMode = activeDraft.editMode,
                                            onSelectMode = activeDraft::switchMode,
                                        )
                                    }
                                    EditableItemKind.TABLE -> {
                                        Text(
                                            text = "TABLE · ${activeDraft.tableHeaders.size}×${activeDraft.tableRows.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.8.sp,
                                                fontSize = 10.sp,
                                            ),
                                            color = colors.textMuted,
                                        )
                                        BlockModeSegmentedToggle(
                                            editMode = activeDraft.editMode,
                                            onSelectMode = activeDraft::switchMode,
                                        )
                                    }
                                    EditableItemKind.PARAGRAPH -> {
                                        Text(
                                            text = "TEXT",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.8.sp,
                                                fontSize = 10.sp,
                                            ),
                                            color = colors.textMuted,
                                        )
                                    }
                                    else -> {
                                        Text(
                                            text = activeDraft.kind.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.8.sp,
                                                fontSize = 10.sp,
                                            ),
                                            color = colors.textMuted,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = onCancelEdit,
                                modifier = Modifier.testTag("block_inline_cancel_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_cancel_editing_block),
                                    modifier = Modifier.size(19.dp),
                                    tint = cs.onSurfaceVariant,
                                )
                            }
                            Surface(
                                onClick = {
                                    val targetKind = activeDraft.kind
                                    val blocks = activeDraft.buildResultBlocks()
                                    val hasContent = blocks.isNotEmpty() &&
                                        !EditableItemHelper.isItemContentEmpty(
                                            item.copy(kind = targetKind, blocks = blocks)
                                        )
                                    if (hasContent) {
                                        onCommitEdit(targetKind, blocks)
                                    } else {
                                        onCancelEdit()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (activeDraft.canSave) cs.primary else cs.primary.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("block_inline_done_${item.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = stringResource(R.string.cd_done_editing_block),
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.editor_action_done),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = cs.onPrimary,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

                    BlockEditorBody(
                        state = activeDraft,
                        allowKindChange = false,
                        showModeHeader = false,
                        showHeadingLevelRow = false,
                        showHintText = false,
                        compactHeights = true,
                        autoFocus = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            } else if (item.kind == EditableItemKind.DIVIDER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (selectionMode) 4.dp else 14.dp,
                            end = 6.dp,
                            top = 6.dp,
                            bottom = 6.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedVisibility(visible = selectionMode) {
                        Checkbox(
                            checked = item.selected,
                            onCheckedChange = { onToggleSelect() },
                            colors = CheckboxDefaults.colors(
                                checkedColor = cs.primary,
                                checkmarkColor = cs.onPrimary,
                                uncheckedColor = cs.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("block_checkbox_${item.id}"),
                        )
                    }
                    HorizontalDivider(
                        color = colors.borderSubtle,
                        thickness = 1.dp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.editor_rule_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.sp,
                        ),
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    HorizontalDivider(
                        color = colors.borderSubtle,
                        thickness = 1.dp,
                        modifier = Modifier.weight(1f),
                    )
                    if (!selectionMode) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("block_delete_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_delete_block),
                                modifier = Modifier.size(16.dp),
                                tint = colors.textMuted,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            } else {
                var actionsMenuExpanded by remember { mutableStateOf(false) }
                val restingMicroLabel = when (item.kind) {
                    EditableItemKind.HEADING -> {
                        val lvl = (item.blocks.firstOrNull() as? NoteBlock.Heading)?.level?.coerceIn(1, 4) ?: 1
                        "H$lvl"
                    }
                    EditableItemKind.PARAGRAPH -> "TEXT"
                    else -> item.kind.badge
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Quiet single micro-header: checkbox in Select mode; mono micro-label; ··· menu + drag grip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (selectionMode) 4.dp else 14.dp,
                                end = 2.dp,
                                top = 2.dp,
                                bottom = 0.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedVisibility(visible = selectionMode) {
                            Checkbox(
                                checked = item.selected,
                                onCheckedChange = { onToggleSelect() },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = cs.primary,
                                    checkmarkColor = cs.onPrimary,
                                    uncheckedColor = cs.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("block_checkbox_${item.id}"),
                            )
                        }
                        Text(
                            text = restingMicroLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = if (item.kind == EditableItemKind.HEADING) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp,
                            ),
                            color = if (item.kind == EditableItemKind.HEADING) cs.primary else colors.textMuted,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                        if (convertHoverKind != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cs.primary,
                                modifier = Modifier.testTag("block_convert_hint_${item.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.editor_drop_turn_into,
                                            stringResource(quickBlockTitleRes(convertHoverKind)),
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = cs.onPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (!selectionMode) {
                            Box {
                                IconButton(
                                    onClick = { actionsMenuExpanded = true },
                                    modifier = Modifier.testTag("block_actions_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreHoriz,
                                        contentDescription = stringResource(R.string.cd_block_actions),
                                        modifier = Modifier.size(18.dp),
                                        tint = colors.textMuted,
                                    )
                                }
                                DropdownMenu(
                                    expanded = actionsMenuExpanded,
                                    onDismissRequest = { actionsMenuExpanded = false },
                                    containerColor = cs.surface,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.editor_action_edit)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            actionsMenuExpanded = false
                                            onStartEdit()
                                        },
                                        modifier = Modifier.testTag("block_menu_edit_${item.id}"),
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.cd_duplicate_block)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            actionsMenuExpanded = false
                                            onDuplicate()
                                        },
                                        modifier = Modifier.testTag("block_duplicate_${item.id}"),
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.editor_action_insert_below)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            actionsMenuExpanded = false
                                            onInsertBelow()
                                        },
                                        modifier = Modifier.testTag("block_insert_below_${item.id}"),
                                    )
                                    HorizontalDivider(color = colors.borderSubtle)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.cd_delete_block),
                                                color = colors.danger,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = null,
                                                tint = colors.danger,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            actionsMenuExpanded = false
                                            onDelete()
                                        },
                                        modifier = Modifier.testTag("block_delete_${item.id}"),
                                    )
                                }
                            }
                            if (showDragHandle) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = dragHandleModifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .testTag("block_drag_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DragIndicator,
                                        contentDescription = stringResource(R.string.cd_drag_handle),
                                        modifier = Modifier.size(18.dp),
                                        tint = if (isDragging) cs.primary else colors.textMuted.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                    }

                    // Live rendered block preview — tap directly to edit inline
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (!selectionMode) {
                                    Modifier
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = editBlockLabel,
                                            onClick = onStartEdit,
                                        )
                                        .testTag("block_edit_${item.id}")
                                } else {
                                    Modifier
                                }
                            )
                            .padding(
                                start = 14.dp,
                                end = 14.dp,
                                top = if (selectionMode) 4.dp else 0.dp,
                                bottom = if (selectionMode) 12.dp else 14.dp,
                            ),
                    ) {
                        if (EditableItemHelper.isItemContentEmpty(item)) {
                            Text(
                                text = stringResource(R.string.editor_empty_block_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        } else {
                            NotePreview(blocks = item.blocks)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSheetOptionRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) cs.primaryContainer else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                    ),
                    color = if (selected) cs.onPrimaryContainer else colors.textMuted,
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockKindBadge(
    kind: EditableItemKind,
    badgeBg: Color,
    badgeText: Color,
) {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(badgeBg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = kind.badge,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                fontSize = 10.5.sp,
            ),
            color = badgeText,
        )
    }
}

@Composable
private fun StarterBlockIconStrip(
    currentKind: EditableItemKind,
    onSelectKind: (EditableItemKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val alternatives = remember(currentKind) {
        listOf(
            EditableItemKind.PARAGRAPH,
            EditableItemKind.HEADING,
            EditableItemKind.QUOTE,
            EditableItemKind.TABLE,
            EditableItemKind.EQUATION,
            EditableItemKind.IMAGE,
            EditableItemKind.DIVIDER,
        ).filter { it != currentKind }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        alternatives.forEach { candidate ->
            val cd = stringResource(R.string.cd_switch_block_type, stringResource(quickBlockTitleRes(candidate)))
            Surface(
                onClick = { onSelectKind(candidate) },
                shape = RoundedCornerShape(10.dp),
                color = cs.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, colors.borderSubtle.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = cd
                    }
                    .testTag("starter_switch_${candidate.name.lowercase()}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    QuickBlockGlyphForKind(
                        kind = candidate,
                        tint = if (candidate == EditableItemKind.EQUATION) {
                            cs.primary.copy(alpha = 0.85f)
                        } else {
                            cs.onSurfaceVariant.copy(alpha = 0.85f)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedTitleHeaderPanel(
    value: String,
    onValueChange: (String) -> Unit,
    onCollapse: () -> Unit,
    focusRequester: FocusRequester,
    isPinned: Boolean,
    onTogglePin: (() -> Unit)?,
    currentFolder: String,
    onOpenFolderPicker: (() -> Unit)?,
    metaLabel: String,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val titleCd = stringResource(R.string.editor_inline_title_cd)
    val placeholder = stringResource(R.string.notes_title_placeholder)
    val textStyle = MaterialTheme.typography.headlineMedium.copy(
        fontWeight = FontWeight.SemiBold,
        color = cs.onSurface,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    )

    LaunchedEffect(Unit) {
        delay(60L)
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        color = cs.surface,
        tonalElevation = 1.dp,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .testTag("editor_title_expanded_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            // Top-left collapse chevron (matches Samsung Notes ^ handle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("editor_title_collapse"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_collapse_title_editor),
                        tint = cs.onSurface,
                    )
                }
            }

            // Large airy editable title input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = colors.textMuted.copy(alpha = 0.68f),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(cs.primary),
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onCollapse() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = titleCd }
                        .testTag("editor_title_expanded_input"),
                )
            }

            // Bottom metadata row: Pin | Folder + subtle block count
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 20.dp, bottom = 10.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onTogglePin != null) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.testTag("editor_title_pin_button"),
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = stringResource(
                                if (isPinned) R.string.notes_action_unpin else R.string.notes_action_pin
                            ),
                            modifier = Modifier.size(20.dp),
                            tint = if (isPinned) cs.primary else cs.onSurfaceVariant,
                        )
                    }
                }
                if (onTogglePin != null && onOpenFolderPicker != null) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(18.dp)
                            .background(colors.borderSubtle),
                    )
                }
                if (onOpenFolderPicker != null) {
                    val hasFolder = currentFolder.isNotBlank()
                    val folderLabel = if (hasFolder) currentFolder else stringResource(R.string.notes_folder_none)
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                role = Role.Button,
                                onClick = onOpenFolderPicker,
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("editor_title_folder_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                            tint = if (hasFolder) cs.primary else cs.onSurfaceVariant,
                        )
                        Text(
                            text = folderLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (hasFolder) FontWeight.Medium else FontWeight.Normal,
                            ),
                            color = if (hasFolder) cs.onSurface else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = metaLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                )
            }
            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
        }
    }
}

@Composable
private fun BulkSelectionActionBar(
    hasSelection: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BulkActionButton(
                icon = Icons.Outlined.ArrowUpward,
                label = stringResource(R.string.action_move_up),
                contentDescription = stringResource(R.string.cd_move_selected_up),
                enabled = hasSelection && canMoveUp,
                tint = cs.onSurface,
                onClick = onMoveUp,
                testTag = "bulk_move_up",
                modifier = Modifier.weight(1f),
            )
            BulkActionButton(
                icon = Icons.Outlined.ArrowDownward,
                label = stringResource(R.string.action_move_down),
                contentDescription = stringResource(R.string.cd_move_selected_down),
                enabled = hasSelection && canMoveDown,
                tint = cs.onSurface,
                onClick = onMoveDown,
                testTag = "bulk_move_down",
                modifier = Modifier.weight(1f),
            )
            BulkActionButton(
                icon = Icons.Outlined.ContentCopy,
                label = stringResource(R.string.action_duplicate),
                contentDescription = stringResource(R.string.cd_duplicate_selected),
                enabled = hasSelection,
                tint = cs.onSurface,
                onClick = onDuplicate,
                testTag = "bulk_duplicate",
                modifier = Modifier.weight(1f),
            )
            BulkActionButton(
                icon = Icons.Outlined.DeleteOutline,
                label = stringResource(R.string.action_delete_short),
                contentDescription = stringResource(R.string.cd_delete_selected),
                enabled = hasSelection,
                tint = colors.danger,
                onClick = onDelete,
                testTag = "bulk_delete",
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
    }
}

@Composable
private fun BulkActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val resolvedTint = if (enabled) tint else colors.textMuted.copy(alpha = 0.4f)

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) cs.surface else cs.surface.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, if (enabled) colors.borderSubtle else colors.borderSubtle.copy(alpha = 0.4f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                ),
                color = resolvedTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GhostBlockSlot(
    kind: EditableItemKind,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val dashBorderColor = cs.primary.copy(alpha = 0.55f)
    val fillTint = cs.primaryContainer.copy(alpha = 0.28f)
    val barColor = cs.primary.copy(alpha = 0.34f)
    val strongBarColor = cs.primary.copy(alpha = 0.5f)
    val labelRes = when (kind) {
        EditableItemKind.HEADING -> R.string.block_type_heading_title
        EditableItemKind.PARAGRAPH -> R.string.block_type_paragraph_title
        EditableItemKind.QUOTE -> R.string.block_type_quote_title
        EditableItemKind.TABLE -> R.string.block_type_table_title
        EditableItemKind.EQUATION -> R.string.block_type_equation_title
        EditableItemKind.IMAGE -> R.string.block_type_image_title
        EditableItemKind.DIVIDER -> R.string.block_type_divider_title
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(fillTint)
            .drawBehind {
                val strokePx = 1.5.dp.toPx()
                val radiusPx = 12.dp.toPx()
                val dashPx = 6.dp.toPx()
                val gapPx = 4.dp.toPx()
                drawRoundRect(
                    color = dashBorderColor,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), 0f),
                    ),
                )
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = cs.primary.copy(alpha = 0.78f),
            )
            when (kind) {
                EditableItemKind.HEADING -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(14.dp)
                            .background(strongBarColor, CircleShape),
                    )
                }

                EditableItemKind.PARAGRAPH -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.94f)
                                .height(7.dp)
                                .background(barColor, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(7.dp)
                                .background(barColor, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.48f)
                                .height(7.dp)
                                .background(barColor, CircleShape),
                        )
                    }
                }

                EditableItemKind.QUOTE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(28.dp)
                                .background(cs.primary.copy(alpha = 0.62f), CircleShape),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(7.dp)
                                    .background(barColor, CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.52f)
                                    .height(7.dp)
                                    .background(barColor, CircleShape),
                            )
                        }
                    }
                }

                EditableItemKind.TABLE -> {
                    val gridBorder = cs.primary.copy(alpha = 0.42f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(cs.surface.copy(alpha = 0.35f))
                            .drawBehind {
                                val stroke = 1.dp.toPx()
                                drawRoundRect(
                                    color = gridBorder,
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    style = Stroke(width = stroke),
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cs.primary.copy(alpha = 0.14f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(6.dp)
                                        .background(strongBarColor, CircleShape),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(gridBorder),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(6.dp)
                                        .background(strongBarColor, CircleShape),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(gridBorder),
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(5.dp)
                                        .background(barColor, CircleShape),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(19.dp)
                                    .background(gridBorder),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .height(5.dp)
                                        .background(barColor, CircleShape),
                                )
                            }
                        }
                    }
                }

                EditableItemKind.EQUATION -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(cs.surface.copy(alpha = 0.36f))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "∑  f(x) = a² + b²",
                            fontFamily = SourceSerifMathFamily,
                            fontSize = 15.sp,
                            color = cs.primary.copy(alpha = 0.62f),
                        )
                    }
                }

                EditableItemKind.IMAGE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(cs.surface.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(strongBarColor),
                        )
                    }
                }

                EditableItemKind.DIVIDER -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(strongBarColor, CircleShape),
                        )
                    }
                }
            }
        }
    }
}
