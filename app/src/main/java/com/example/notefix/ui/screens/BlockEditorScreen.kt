package com.example.notefix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.NoteBlock
import com.example.notefix.ui.EditableItem
import com.example.notefix.ui.EditableItemKind
import com.example.notefix.ui.components.BlockContentDialog
import com.example.notefix.ui.components.NotePreview
import com.example.notefix.ui.theme.LocalNoteFixColors

@Composable
fun BlockEditorScreen(
    documentTitle: String,
    items: List<EditableItem>,
    onBack: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onSelectByKind: (EditableItemKind) -> Unit,
    onMoveUp: (Long) -> Unit,
    onMoveDown: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onSaveBlocks: (id: Long, kind: EditableItemKind, blocks: List<NoteBlock>) -> Unit,
    onAddBlocks: (kind: EditableItemKind, blocks: List<NoteBlock>, beforeItemId: Long?) -> Unit,
    fixOptions: FixOptions,
    onOpenExportStudio: () -> Unit,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null,
    onCopyNote: (() -> Unit)? = null,
    onSendToHome: (() -> Unit)? = null,
    onDeleteNote: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    val selectedCount = items.count { it.selected }
    val allSelected = items.isNotEmpty() && selectedCount == items.size

    var showTitleDialog by remember { mutableStateOf(false) }
    var showDeleteNoteDialog by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<EditableItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var insertBeforeItemId by remember { mutableStateOf<Long?>(null) }

    val availableKinds = remember(items) {
        EditableItemKind.entries.filter { kind -> items.any { it.kind == kind } }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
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
                            onClick = onBack,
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
                                .clickable { showTitleDialog = true }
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
                                text = stringResource(R.string.editor_selected_count, selectedCount, items.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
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
                        IconButton(
                            onClick = { showTitleDialog = true },
                            modifier = Modifier.testTag("editor_rename_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.cd_rename_document),
                                modifier = Modifier.size(20.dp),
                                tint = cs.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                insertBeforeItemId = null
                                showAddDialog = true
                            },
                            modifier = Modifier.testTag("editor_add_block_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.cd_add_block),
                                tint = cs.onSurface,
                            )
                        }
                        if (onCopyNote != null || onSendToHome != null || onDeleteNote != null) {
                            Box {
                                IconButton(
                                    onClick = { overflowExpanded = true },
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
                                                onCopyNote()
                                            },
                                        )
                                    }
                                    if (onSendToHome != null) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.notes_action_send_home)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.OpenInNew,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            },
                                            onClick = {
                                                overflowExpanded = false
                                                onSendToHome()
                                            },
                                        )
                                    }
                                    if (onDeleteNote != null) {
                                        if (onCopyNote != null || onSendToHome != null) {
                                            HorizontalDivider(color = colors.borderSubtle)
                                        }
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
                    }
                    HorizontalDivider(color = cs.outline, thickness = 1.dp)
                }
            }

            // Selection filter chips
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

            // Editable block list
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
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
                        TextButton(
                            onClick = {
                                insertBeforeItemId = null
                                showAddDialog = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.editor_add_first_block))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 20.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    itemsIndexed(
                        items = items,
                        key = { _, item -> item.id },
                    ) { index, item ->
                        EditableBlockCard(
                            item = item,
                            canMoveUp = index > 0,
                            canMoveDown = index < items.lastIndex,
                            onToggleSelect = { onToggleSelect(item.id) },
                            onEdit = { editingItem = item },
                            onAddAbove = {
                                insertBeforeItemId = item.id
                                showAddDialog = true
                            },
                            onMoveUp = { onMoveUp(item.id) },
                            onMoveDown = { onMoveDown(item.id) },
                            onDelete = { onDelete(item.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 820.dp),
                        )
                    }
                }
            }

            // Sticky bottom CTA bar
            Surface(
                color = colors.headerSurface,
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    HorizontalDivider(color = cs.outline, thickness = 1.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Button(
                            onClick = onOpenExportStudio,
                            enabled = selectedCount > 0,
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
                                text = stringResource(R.string.editor_export_selected, selectedCount),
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

    val currentEdit = editingItem
    if (currentEdit != null) {
        BlockContentDialog(
            dialogTitle = stringResource(R.string.editor_edit_block_title),
            initialKind = currentEdit.kind,
            initialBlocks = currentEdit.blocks,
            fixOptions = fixOptions,
            allowKindChange = false,
            onDismiss = { editingItem = null },
            onSaveBlocks = { kind, blocks ->
                onSaveBlocks(currentEdit.id, kind, blocks)
                editingItem = null
            },
        )
    }

    if (showAddDialog) {
        val targetBeforeId = insertBeforeItemId
        BlockContentDialog(
            dialogTitle = stringResource(
                if (targetBeforeId != null) {
                    R.string.editor_add_block_above_title
                } else {
                    R.string.editor_add_block_title
                }
            ),
            initialKind = EditableItemKind.PARAGRAPH,
            initialBlocks = emptyList(),
            fixOptions = fixOptions,
            allowKindChange = true,
            onDismiss = {
                insertBeforeItemId = null
                showAddDialog = false
            },
            onSaveBlocks = { kind, blocks ->
                onAddBlocks(kind, blocks, targetBeforeId)
                insertBeforeItemId = null
                showAddDialog = false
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
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleSelect: () -> Unit,
    onEdit: () -> Unit,
    onAddAbove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    val shape = RoundedCornerShape(12.dp)

    val borderColor = if (item.selected) cs.primary.copy(alpha = 0.65f) else cs.outline
    val badgeBg = when (item.kind) {
        EditableItemKind.HEADING -> cs.primaryContainer
        EditableItemKind.LIST -> cs.surfaceVariant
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
        modifier = modifier,
        shape = shape,
        color = if (item.selected) cs.surface else cs.surface.copy(alpha = 0.85f),
        border = BorderStroke(if (item.selected) 1.3.dp else 1.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card header: checkbox + kind pill + edit pencil
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = item.kind.badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            fontSize = 10.5.sp,
                        ),
                        color = badgeText,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("block_edit_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.cd_edit_block),
                        modifier = Modifier.size(18.dp),
                        tint = cs.onSurfaceVariant,
                    )
                }
            }

            // Live rendered block preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                NotePreview(blocks = item.blocks)
            }

            // Bottom action row: add above on left; move up, move down, delete on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onAddAbove,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("block_add_above_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_block_above),
                        modifier = Modifier.size(16.dp),
                        tint = cs.primary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_add_above),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = cs.primary,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier.testTag("block_up_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowUpward,
                            contentDescription = stringResource(R.string.cd_move_up),
                            modifier = Modifier.size(18.dp),
                            tint = if (canMoveUp) cs.onSurfaceVariant else colors.textMuted.copy(alpha = 0.35f),
                        )
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier.testTag("block_down_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowDownward,
                            contentDescription = stringResource(R.string.cd_move_down),
                            modifier = Modifier.size(18.dp),
                            tint = if (canMoveDown) cs.onSurfaceVariant else colors.textMuted.copy(alpha = 0.35f),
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
                            tint = cs.onSurfaceVariant,
                        )
                    }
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
