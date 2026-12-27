package com.example.notefix.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.data.ClipboardHelper
import com.example.notefix.data.PersonalNote
import com.example.notefix.ui.components.FolderPickerDialog
import com.example.notefix.ui.theme.LocalNoteFixColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NotesFilter {
    ALL,
    PINNED,
}

@Composable
fun PersonalNotesScreen(
    notes: List<PersonalNote>,
    onCreateNote: (initialFolder: String) -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onUpdateFolder: (id: String, folder: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSendToHome: (PersonalNote) -> Unit,
    onOpenExportStudio: (PersonalNote) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(NotesFilter.ALL) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var notePendingDelete by remember { mutableStateOf<PersonalNote?>(null) }
    var notePendingFolder by remember { mutableStateOf<PersonalNote?>(null) }

    val existingFolders = remember(notes) {
        notes.mapNotNull { it.folder.trim().ifEmpty { null } }
            .distinctBy { it.lowercase() }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    // If the currently filtered folder no longer exists, reset it cleanly.
    val activeFolder = selectedFolder?.takeIf { sel ->
        existingFolders.any { it.equals(sel, ignoreCase = true) }
    }

    val pinnedCount = remember(notes) { notes.count { it.pinned } }
    val filteredNotes = remember(notes, query, filter, activeFolder) {
        val q = query.trim().lowercase()
        notes.filter { note ->
            if (filter == NotesFilter.PINNED && !note.pinned) return@filter false
            if (activeFolder != null && !note.folder.equals(activeFolder, ignoreCase = true)) {
                return@filter false
            }
            if (q.isEmpty()) return@filter true
            note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                note.folder.lowercase().contains(q)
        }
    }

    val copiedMsg = stringResource(R.string.snackbar_note_copied)
    val deletedMsg = stringResource(R.string.snackbar_note_deleted)
    val pinnedMsg = stringResource(R.string.snackbar_note_pinned)
    val unpinnedMsg = stringResource(R.string.snackbar_note_unpinned)
    val movedFolderFmt = stringResource(R.string.snackbar_note_moved_folder)
    val removedFolderMsg = stringResource(R.string.snackbar_note_removed_folder)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "notes_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.notes_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = cs.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.notes_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }

                        if (notes.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cs.surfaceVariant,
                                border = BorderStroke(1.dp, cs.outline),
                            ) {
                                Text(
                                    text = if (notes.size == 1) {
                                        stringResource(R.string.notes_count_single)
                                    } else {
                                        stringResource(R.string.notes_count_plural, notes.size)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    if (notes.isNotEmpty()) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notes_search_input"),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.notes_search_hint),
                                    color = colors.textMuted,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                )
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { query = "" },
                                        modifier = Modifier.testTag("notes_search_clear"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.clear_label),
                                            tint = colors.textMuted,
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = cs.outline,
                                focusedContainerColor = cs.surface,
                                unfocusedContainerColor = cs.surface,
                                cursorColor = cs.primary,
                            ),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NotesFilterPill(
                                label = stringResource(R.string.notes_filter_all),
                                selected = filter == NotesFilter.ALL && activeFolder == null,
                                onClick = {
                                    filter = NotesFilter.ALL
                                    selectedFolder = null
                                },
                                testTag = "notes_filter_all",
                            )
                            NotesFilterPill(
                                label = if (pinnedCount > 0) {
                                    "${stringResource(R.string.notes_filter_pinned)} ($pinnedCount)"
                                } else {
                                    stringResource(R.string.notes_filter_pinned)
                                },
                                selected = filter == NotesFilter.PINNED,
                                onClick = {
                                    filter = if (filter == NotesFilter.PINNED) {
                                        NotesFilter.ALL
                                    } else {
                                        NotesFilter.PINNED
                                    }
                                },
                                testTag = "notes_filter_pinned",
                            )
                            existingFolders.forEach { folderName ->
                                val count = notes.count { it.folder.equals(folderName, ignoreCase = true) }
                                val isSelected = activeFolder?.equals(folderName, ignoreCase = true) == true
                                NotesFilterPill(
                                    label = "$folderName ($count)",
                                    selected = isSelected,
                                    showFolderIcon = true,
                                    onClick = {
                                        selectedFolder = if (isSelected) null else folderName
                                    },
                                    testTag = "notes_folder_filter_${folderName.lowercase()}",
                                )
                            }
                        }
                    }
                }
            }

            if (notes.isEmpty()) {
                item(key = "notes_empty") {
                    NotesEmptyState(
                        title = stringResource(R.string.notes_empty_title),
                        body = stringResource(R.string.notes_empty_body),
                        actionLabel = stringResource(R.string.notes_new),
                        onAction = { onCreateNote("") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .padding(top = 24.dp),
                    )
                }
            } else if (filteredNotes.isEmpty()) {
                item(key = "notes_search_empty") {
                    NotesEmptyState(
                        title = stringResource(R.string.notes_search_empty_title),
                        body = stringResource(R.string.notes_search_empty_body),
                        actionLabel = stringResource(R.string.notes_clear_filters),
                        onAction = {
                            query = ""
                            filter = NotesFilter.ALL
                            selectedFolder = null
                        },
                        isSecondary = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .padding(top = 16.dp),
                    )
                }
            } else {
                items(
                    items = filteredNotes,
                    key = { it.id },
                ) { note ->
                    PersonalNoteCard(
                        note = note,
                        onOpen = { onOpenNote(note.id) },
                        onTogglePin = {
                            onTogglePin(note.id)
                            onShowMessage(if (note.pinned) unpinnedMsg else pinnedMsg)
                        },
                        onRequestMoveFolder = { notePendingFolder = note },
                        onCopy = {
                            val combined = listOf(note.title.trim(), note.content.trim())
                                .filter { it.isNotEmpty() }
                                .joinToString("\n\n")
                            if (ClipboardHelper.copyPlainText(context, combined, note.title.ifBlank { "NoteFix Note" })) {
                                onShowMessage(copiedMsg)
                            }
                        },
                        onSendToHome = { onSendToHome(note) },
                        onExportStudio = { onOpenExportStudio(note) },
                        onRequestDelete = { notePendingDelete = note },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { onCreateNote(activeFolder.orEmpty()) },
            containerColor = cs.primary,
            contentColor = cs.onPrimary,
            shape = RoundedCornerShape(14.dp),
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp, pressedElevation = 4.dp),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.notes_new),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("notes_new_fab"),
        )
    }

    notePendingFolder?.let { target ->
        FolderPickerDialog(
            currentFolder = target.folder,
            existingFolders = existingFolders,
            onDismiss = { notePendingFolder = null },
            onSelectFolder = { chosen ->
                onUpdateFolder(target.id, chosen)
                notePendingFolder = null
                onShowMessage(
                    if (chosen.isBlank()) removedFolderMsg else movedFolderFmt.format(chosen)
                )
            },
        )
    }

    notePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { notePendingDelete = null },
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
                        onDeleteNote(target.id)
                        notePendingDelete = null
                        onShowMessage(deletedMsg)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.danger,
                        contentColor = cs.onError,
                    ),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.testTag("notes_delete_confirm_button"),
                ) {
                    Text(stringResource(R.string.notes_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { notePendingDelete = null },
                    modifier = Modifier.testTag("notes_delete_cancel_button"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun NotesFilterPill(
    label: String,
    selected: Boolean,
    showFolderIcon: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) cs.primaryContainer else cs.surface,
        border = BorderStroke(
            1.dp,
            if (selected) cs.primary.copy(alpha = 0.25f) else cs.outline,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (showFolderIcon) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 13.sp,
                    ),
                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PersonalNoteCard(
    note: PersonalNote,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestMoveFolder: () -> Unit,
    onCopy: () -> Unit,
    onSendToHome: () -> Unit,
    onExportStudio: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    val displayTitle = note.title.trim().ifEmpty { stringResource(R.string.notes_untitled) }
    val snippet = note.content.trim().replace(Regex("\\s+"), " ")
    val timeLabel = formatRelativeTime(note.updatedAt)
    val wordsLabel = if (note.wordCount == 1) {
        stringResource(R.string.notes_words_single)
    } else {
        stringResource(R.string.notes_words_plural, note.wordCount)
    }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(12.dp),
        color = cs.surface,
        border = BorderStroke(
            1.dp,
            if (note.pinned) cs.primary.copy(alpha = 0.32f) else cs.outline,
        ),
        modifier = modifier.testTag("note_card_${note.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (note.pinned) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = stringResource(R.string.notes_filter_pinned),
                        tint = cs.primary,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(15.dp),
                    )
                }

                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("note_menu_${note.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.notes_action_more),
                            tint = colors.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = cs.surface,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (note.pinned) R.string.notes_action_unpin else R.string.notes_action_pin
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            },
                        )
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
                                menuExpanded = false
                                onRequestMoveFolder()
                            },
                        )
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
                                menuExpanded = false
                                onCopy()
                            },
                        )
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
                                menuExpanded = false
                                onSendToHome()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.notes_action_export)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onExportStudio()
                            },
                        )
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
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = colors.danger,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRequestDelete()
                            },
                        )
                    }
                }
            }

            if (snippet.isNotEmpty()) {
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                    ),
                    color = colors.textBody,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 12.dp, bottom = 10.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.padding(end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (note.folder.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(cs.primaryContainer.copy(alpha = 0.72f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = note.folder,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                            ),
                            color = cs.onPrimaryContainer,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                Text(
                    text = wordsLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun NotesEmptyState(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    isSecondary: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (isSecondary) {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("notes_empty_action"),
                ) {
                    Text(actionLabel)
                }
            } else {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("notes_empty_action"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
internal fun formatRelativeTime(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    return when {
        mins < 1L -> stringResource(R.string.notes_time_just_now)
        mins < 60L -> stringResource(R.string.notes_time_mins_ago, mins.toInt())
        hours < 24L -> stringResource(R.string.notes_time_hours_ago, hours.toInt())
        else -> remember(timestampMs) {
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMs))
        }
    }
}
