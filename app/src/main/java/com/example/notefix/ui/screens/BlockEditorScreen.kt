package com.example.notefix.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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
import com.example.notefix.ui.components.BlockQuickInsertBar
import com.example.notefix.ui.components.FolderPickerDialog
import com.example.notefix.ui.components.NotePreview
import com.example.notefix.ui.components.QuickBlockGlyphForKind
import com.example.notefix.ui.components.SymbolPickerSheet
import com.example.notefix.ui.components.quickBlockTitleRes
import com.example.notefix.ui.components.rememberBlockEditorDraftState
import com.example.notefix.ui.theme.LocalNoteFixColors
import com.example.notefix.ui.theme.SourceSerifMathFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BlockEditorScreen(
    documentTitle: String,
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
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val edgeThresholdPx = with(density) { 56.dp.toPx() }
    val scrollStepPx = with(density) { 12.dp.toPx() }

    val selectedCount = items.count { it.selected }
    val allSelected = items.isNotEmpty() && selectedCount == items.size

    var selectionMode by remember { mutableStateOf(false) }
    var editingItemId by remember { mutableStateOf<Long?>(null) }
    var newlyAddedItemId by remember { mutableStateOf<Long?>(null) }

    val editingItem = if (selectionMode) null else items.firstOrNull { it.id == editingItemId }
    val activeDraftState = editingItem?.let { item ->
        rememberBlockEditorDraftState(
            key = item.id,
            initialKind = item.kind,
            initialBlocks = item.blocks,
            fixOptions = fixOptions,
        )
    }

    var showTitleDialog by remember { mutableStateOf(false) }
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

    // Drag-to-insert new block from quick-insert bar
    var draggingNewKind by remember { mutableStateOf<EditableItemKind?>(null) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var dropTargetIndex by remember { mutableStateOf<Int?>(null) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var rootWidth by remember { mutableFloatStateOf(0f) }
    var listTopRoot by remember { mutableFloatStateOf(0f) }
    var listBottomRoot by remember { mutableFloatStateOf(0f) }
    var ghostSize by remember { mutableStateOf(IntSize.Zero) }

    val latestItems by rememberUpdatedState(items)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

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
        dropTargetIndex = null
    }

    fun computeDropTarget(pointerRoot: Offset): Int? {
        val cancelThresholdPx = with(density) { 12.dp.toPx() }
        if (pointerRoot.y < listTopRoot - cancelThresholdPx) return null
        val currentItems = latestItems
        if (currentItems.isEmpty()) return 0
        val layoutInfo = listState.layoutInfo
        val visible = layoutInfo.visibleItemsInfo.filter { it.key is Long }
        if (visible.isEmpty()) return currentItems.size
        val pointerInViewport = pointerRoot.y - listTopRoot + layoutInfo.viewportStartOffset
        val firstAfter = visible.firstOrNull { info ->
            pointerInViewport < info.offset + info.size / 2f
        }
        return (firstAfter?.index ?: (visible.last().index + 1)).coerceIn(0, currentItems.size)
    }

    fun updateDropTarget(pointerRoot: Offset) {
        dragPointerRoot = pointerRoot
        val next = computeDropTarget(pointerRoot)
        if (next != dropTargetIndex) {
            dropTargetIndex = next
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
            val blocks = draft.buildResultBlocks()
            hasContent = blocks.isNotEmpty() &&
                !EditableItemHelper.isItemContentEmpty(activeItem.copy(blocks = blocks))
            if (hasContent && blocks != activeItem.blocks) {
                onSaveBlocks(activeItem.id, activeItem.kind, blocks)
            }
        }
        editingItemId = null
        newlyAddedItemId = null
        if (wasNew && !hasContent) {
            onDiscardEmptyBlock(activeItem.id)
        }
    }

    fun insertAndEdit(kind: EditableItemKind, beforeItemId: Long? = null) {
        commitActiveEditAndClose()
        dismissQuickPickers()
        val newId = onInsertEmptyBlock(kind, beforeItemId)
        if (kind != EditableItemKind.DIVIDER) {
            newlyAddedItemId = newId
            editingItemId = newId
        }
    }

    fun finishNewBlockDrag() {
        val kind = draggingNewKind
        val targetIdx = dropTargetIndex
        val currentItems = latestItems
        clearNewBlockDrag()
        if (kind != null && targetIdx != null) {
            val beforeId = currentItems.getOrNull(targetIdx)?.id
            insertAndEdit(kind, beforeItemId = beforeId)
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

    // Clear inline editor if its block disappeared (e.g., deleted or undone)
    LaunchedEffect(items, editingItemId) {
        val currentId = editingItemId
        if (currentId != null && items.none { it.id == currentId }) {
            editingItemId = null
            newlyAddedItemId = null
        }
        if (items.isEmpty() && selectionMode) {
            selectionMode = false
        }
    }

    // Smoothly bring the actively edited block into view
    LaunchedEffect(editingItemId) {
        val id = editingItemId ?: return@LaunchedEffect
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    // Intercept back press for drag-insert, inline editing, quick-insert bar, or Select mode
    BackHandler(enabled = draggingNewKind != null) {
        clearNewBlockDrag()
    }
    BackHandler(enabled = draggingNewKind == null && editingItemId != null) {
        commitActiveEditAndClose()
    }
    BackHandler(enabled = draggingNewKind == null && editingItemId == null && showHeaderQuickPicker) {
        dismissQuickPickers()
    }
    BackHandler(enabled = draggingNewKind == null && editingItemId == null && !showHeaderQuickPicker && selectionMode) {
        selectionMode = false
    }

    val availableKinds = remember(items) {
        EditableItemKind.entries.filter { kind -> items.any { it.kind == kind } }
    }

    val duplicatedMsg = stringResource(R.string.snackbar_block_duplicated)
    val movedFolderFmt = stringResource(R.string.snackbar_note_moved_folder)
    val removedFolderMsg = stringResource(R.string.snackbar_note_removed_folder)
    val moveUpLabel = stringResource(R.string.cd_move_up)
    val moveDownLabel = stringResource(R.string.cd_move_down)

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .onGloballyPositioned { coords ->
                rootOrigin = coords.positionInRoot()
                rootWidth = coords.size.width.toFloat()
            },
    ) {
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
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    commitActiveEditAndClose()
                                    dismissQuickPickers()
                                    showTitleDialog = true
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = documentTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = cs.onSurface,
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
                                        commitActiveEditAndClose()
                                        showTitleDialog = true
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
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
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

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(end = 4.dp),
                            ) {
                                if (items.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            commitActiveEditAndClose()
                                            dismissQuickPickers()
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
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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

                                Surface(
                                    onClick = {
                                        clearNewBlockDrag()
                                        if (showHeaderQuickPicker && headerPickerPinnedByClick) {
                                            dismissQuickPickers()
                                        } else {
                                            commitActiveEditAndClose()
                                            showHeaderQuickPicker = true
                                            headerPickerPinnedByClick = true
                                        }
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (showHeaderQuickPicker) cs.primary else cs.primaryContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (showHeaderQuickPicker) cs.primary else cs.primary.copy(alpha = 0.35f),
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .hoverable(addBlockHoverSource)
                                        .testTag("editor_add_block_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (showHeaderQuickPicker) {
                                                Icons.Outlined.Close
                                            } else {
                                                Icons.Outlined.Add
                                            },
                                            contentDescription = stringResource(R.string.cd_add_block),
                                            tint = if (showHeaderQuickPicker) cs.onPrimary else cs.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.action_add_block_short),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = if (showHeaderQuickPicker) cs.onPrimary else cs.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }

                        // Compact 6-icon quick-insert row right below the + Block button
                        AnimatedVisibility(
                            visible = showHeaderQuickPicker,
                            enter = expandVertically(spring()) + fadeIn(),
                            exit = shrinkVertically(spring()) + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hoverable(quickPickerHoverSource),
                            ) {
                                HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                                BlockQuickInsertBar(
                                    onInsertKind = { kind -> insertAndEdit(kind, beforeItemId = null) },
                                    testTagPrefix = "header_quick_add",
                                    draggingKind = draggingNewKind,
                                    showDragHint = true,
                                    onDragInsertStart = { kind, rootPos ->
                                        commitActiveEditAndClose()
                                        if (selectionMode) selectionMode = false
                                        draggingNewKind = kind
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        updateDropTarget(rootPos)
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
                            }
                        }
                    }

                    HorizontalDivider(color = cs.outline, thickness = 1.dp)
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    if (selectedCount > 0) {
                        EditorFilterChip(
                            label = stringResource(R.string.clear_label),
                            selected = false,
                            onClick = onClearSelection,
                            testTag = "filter_clear",
                        )
                    }
                }
            }

            // Editable block list
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            listTopRoot = pos.y
                            listBottomRoot = pos.y + coords.size.height
                        }
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val emptyGhostKind = draggingNewKind
                        AnimatedVisibility(
                            visible = emptyGhostKind != null && dropTargetIndex == 0,
                            enter = expandVertically(
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ) + fadeIn(tween(120)),
                            exit = shrinkVertically(
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium),
                            ) + fadeOut(tween(90)),
                        ) {
                            GhostBlockSlot(
                                kind = emptyGhostKind ?: EditableItemKind.PARAGRAPH,
                                modifier = Modifier
                                    .widthIn(max = 420.dp)
                                    .testTag("editor_ghost_slot_empty"),
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = colors.textMuted,
                        )
                        Text(
                            text = stringResource(R.string.editor_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        Button(
                            onClick = {
                                showHeaderQuickPicker = true
                                headerPickerPinnedByClick = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("editor_empty_add_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.editor_add_first_block))
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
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
                        items = items,
                        key = { _, item -> item.id },
                    ) { index, item ->
                        val isDragging = draggingItemId == item.id
                        val isEditing = !selectionMode && editingItemId == item.id
                        val translation = if (isDragging) dragOffsetY else 0f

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
                                        val visible = layoutInfo.visibleItemsInfo
                                        val currentInfo = visible.firstOrNull { it.key == item.id }
                                            ?: return@detectDragGestures
                                        val currentIdx = currentInfo.index
                                        val draggedCenterY = currentInfo.offset + currentInfo.size / 2f + dragOffsetY

                                        val target = when {
                                            dragAmount.y > 0f -> visible.firstOrNull { candidate ->
                                                candidate.index > currentIdx &&
                                                    draggedCenterY > candidate.offset + candidate.size / 2f
                                            }
                                            dragAmount.y < 0f -> visible.lastOrNull { candidate ->
                                                candidate.index < currentIdx &&
                                                    draggedCenterY < candidate.offset + candidate.size / 2f
                                            }
                                            else -> null
                                        }

                                        if (target != null && target.index in latestItems.indices) {
                                            val delta = if (target.index > currentIdx) {
                                                (target.offset + target.size - currentInfo.size) - currentInfo.offset
                                            } else {
                                                target.offset - currentInfo.offset
                                            }
                                            dragOffsetY -= delta
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            latestOnDragMove(currentIdx, target.index)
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
                                if (index > 0) {
                                    actions.add(
                                        CustomAccessibilityAction(moveUpLabel) {
                                            onMoveUp(item.id)
                                            true
                                        }
                                    )
                                }
                                if (index < items.lastIndex) {
                                    actions.add(
                                        CustomAccessibilityAction(moveDownLabel) {
                                            onMoveDown(item.id)
                                            true
                                        }
                                    )
                                }
                                customActions = actions
                            }

                        val activeGhostKind = draggingNewKind
                        val showDropBefore = activeGhostKind != null && dropTargetIndex == index
                        val showDropAfterLast = activeGhostKind != null &&
                            index == items.lastIndex &&
                            dropTargetIndex == items.size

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
                                            .padding(bottom = 12.dp)
                                            .testTag("editor_ghost_slot_$index"),
                                    )
                                }
                            }

                            EditableBlockCard(
                                item = item,
                                isDragging = isDragging,
                                isEditing = isEditing,
                                draftState = if (isEditing) activeDraftState else null,
                                selectionMode = selectionMode,
                                isSingleBlock = items.size == 1,
                                showDragHandle = !selectionMode && !isEditing && items.size > 1,
                                dragHandleModifier = dragHandleModifier,
                                onToggleSelect = { onToggleSelect(item.id) },
                                onStartEdit = {
                                    if (item.kind != EditableItemKind.DIVIDER && editingItemId != item.id) {
                                        commitActiveEditAndClose()
                                        dismissQuickPickers()
                                        editingItemId = item.id
                                    }
                                },
                                onCommitEdit = { updatedBlocks ->
                                    val hasContent = updatedBlocks.isNotEmpty() &&
                                        !EditableItemHelper.isItemContentEmpty(item.copy(blocks = updatedBlocks))
                                    val wasNew = newlyAddedItemId == item.id
                                    if (hasContent && updatedBlocks != item.blocks) {
                                        onSaveBlocks(item.id, item.kind, updatedBlocks)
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
                                onChangeKind = { newKind ->
                                    if (newKind != item.kind) {
                                        dismissQuickPickers()
                                        val emptyBlocks = EditableItemHelper.createEmptyBlocks(newKind)
                                        onSaveBlocks(item.id, newKind, emptyBlocks)
                                        if (newKind == EditableItemKind.DIVIDER) {
                                            editingItemId = null
                                            newlyAddedItemId = null
                                        } else {
                                            editingItemId = item.id
                                        }
                                    }
                                },
                                onDuplicate = {
                                    commitActiveEditAndClose()
                                    dismissQuickPickers()
                                    onDuplicate(item.id)
                                    onShowMessage(duplicatedMsg)
                                },
                                onDelete = {
                                    if (editingItemId == item.id) {
                                        editingItemId = null
                                        newlyAddedItemId = null
                                    }
                                    onDelete(item.id)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationY = translation
                                        if (isDragging) {
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                            shadowElevation = 14f
                                        }
                                    },
                            )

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
                                            .padding(top = 12.dp)
                                            .testTag("editor_ghost_slot_${items.size}"),
                                    )
                                }
                            }
                        }
                    }

                    if (!selectionMode) {
                        item(key = "tap_to_add_paragraph") {
                            Surface(
                                onClick = { insertAndEdit(EditableItemKind.PARAGRAPH) },
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surface.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .padding(top = 14.dp)
                                    .fillMaxWidth()
                                    .widthIn(max = 820.dp)
                                    .heightIn(min = 52.dp)
                                    .testTag("editor_tap_add_paragraph"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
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

            // Docked bottom bar: compact formatting row above keyboard while editing, Export CTA otherwise
            Surface(
                color = colors.headerSurface,
                tonalElevation = 0.dp,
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
                                modifier = Modifier.testTag("editor_bottom_format_bar"),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val exportEnabled = if (selectionMode) selectedCount > 0 else items.isNotEmpty()
                                val exportLabel = if (selectionMode) {
                                    stringResource(R.string.editor_export_selected, selectedCount)
                                } else {
                                    stringResource(R.string.editor_export_all, items.size)
                                }
                                Button(
                                    onClick = {
                                        commitActiveEditAndClose()
                                        dismissQuickPickers()
                                        if (!selectionMode && !allSelected) {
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
                        }
                    }
                }
            }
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

    if (showTitleDialog) {
        RenameDocumentDialog(
            currentTitle = documentTitle,
            onDismiss = { showTitleDialog = false },
            onConfirm = { newTitle ->
                onUpdateTitle(newTitle)
                showTitleDialog = false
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
    draftState: BlockEditorDraftState?,
    selectionMode: Boolean,
    isSingleBlock: Boolean,
    showDragHandle: Boolean,
    dragHandleModifier: Modifier,
    onToggleSelect: () -> Unit,
    onStartEdit: () -> Unit,
    onCommitEdit: (List<NoteBlock>) -> Unit,
    onCancelEdit: () -> Unit,
    onChangeKind: (EditableItemKind) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val shape = RoundedCornerShape(12.dp)
    val editBlockLabel = stringResource(R.string.editor_tap_to_edit)

    val borderColor = when {
        isDragging || isEditing -> cs.primary
        selectionMode && item.selected -> cs.primary.copy(alpha = 0.65f)
        else -> cs.outline
    }
    val borderWidth = when {
        isDragging -> 1.8.dp
        isEditing -> 1.5.dp
        selectionMode && item.selected -> 1.3.dp
        else -> 1.dp
    }
    val cardColor = when {
        isDragging || isEditing -> cs.surface
        selectionMode && item.selected -> cs.surface
        else -> cs.surface.copy(alpha = 0.88f)
    }

    val badgeBg = when (item.kind) {
        EditableItemKind.HEADING -> cs.primaryContainer
        EditableItemKind.TABLE -> cs.primaryContainer.copy(alpha = 0.72f)
        EditableItemKind.EQUATION -> colors.mathBlockBg
        else -> cs.surfaceVariant
    }
    val badgeText = when (item.kind) {
        EditableItemKind.HEADING -> cs.onPrimaryContainer
        EditableItemKind.TABLE -> cs.onPrimaryContainer
        else -> cs.onSurfaceVariant
    }

    Surface(
        modifier = modifier.then(
            if (selectionMode) {
                Modifier
                    .clip(shape)
                    .clickable(onClick = onToggleSelect)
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
                    // Inline editor header: kind badge on left; Cancel & Done on right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BlockKindBadge(
                            kind = item.kind,
                            badgeBg = badgeBg,
                            badgeText = badgeText,
                        )
                        Spacer(modifier = Modifier.weight(1f))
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
                                val blocks = activeDraft.buildResultBlocks()
                                val hasContent = blocks.isNotEmpty() &&
                                    !EditableItemHelper.isItemContentEmpty(item.copy(blocks = blocks))
                                if (hasContent) {
                                    onCommitEdit(blocks)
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

                    HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)

                    BlockEditorBody(
                        state = activeDraft,
                        allowKindChange = false,
                        showModeHeader = false,
                        showHintText = false,
                        compactHeights = true,
                        autoFocus = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                    AnimatedVisibility(
                        visible = isSingleBlock &&
                            item.kind == EditableItemKind.PARAGRAPH &&
                            !activeDraft.canSave,
                        enter = expandVertically(spring()) + fadeIn(),
                        exit = shrinkVertically(spring()) + fadeOut(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = colors.borderSubtle, thickness = 1.dp)
                            StarterBlockIconStrip(
                                currentKind = item.kind,
                                onSelectKind = onChangeKind,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Clean compact header: checkbox only in Select mode; kind pill; Duplicate/Delete/Drag when writing
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (selectionMode) 4.dp else 14.dp,
                                end = 2.dp,
                                top = if (selectionMode) 4.dp else 2.dp,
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
                        BlockKindBadge(
                            kind = item.kind,
                            badgeBg = badgeBg,
                            badgeText = badgeText,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (!selectionMode) {
                            IconButton(
                                onClick = onDuplicate,
                                modifier = Modifier.testTag("block_duplicate_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_duplicate_block),
                                    modifier = Modifier.size(17.dp),
                                    tint = colors.textMuted,
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("block_delete_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_block),
                                    modifier = Modifier.size(18.dp),
                                    tint = colors.textMuted,
                                )
                            }
                            if (showDragHandle) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = dragHandleModifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .testTag("block_drag_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DragIndicator,
                                        contentDescription = stringResource(R.string.cd_drag_handle),
                                        modifier = Modifier.size(20.dp),
                                        tint = if (isDragging) cs.primary else colors.textMuted,
                                    )
                                }
                            }
                        }
                    }

                    // Live rendered block preview — tap directly to edit inline
                    val canEditInline = !selectionMode && item.kind != EditableItemKind.DIVIDER
                    val isEmptyStarter = isSingleBlock &&
                        !selectionMode &&
                        item.kind == EditableItemKind.PARAGRAPH &&
                        EditableItemHelper.isItemContentEmpty(item)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (canEditInline) {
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
                                start = 16.dp,
                                end = 16.dp,
                                top = if (selectionMode) 6.dp else 2.dp,
                                bottom = when {
                                    selectionMode -> 12.dp
                                    isEmptyStarter -> 4.dp
                                    else -> 14.dp
                                },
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
                    if (isEmptyStarter) {
                        StarterBlockIconStrip(
                            currentKind = item.kind,
                            onSelectKind = onChangeKind,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                        )
                    }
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
private fun RenameDocumentDialog(
    currentTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var draft by remember(currentTitle) { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.editor_rename_title)) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.editor_title_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(draft.trim()) },
                enabled = draft.isNotBlank(),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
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
