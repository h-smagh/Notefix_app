package com.example.notefix.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.notefix.data.PersonalNotesStore
import com.example.notefix.ui.theme.LocalNoteFixColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderPickerDialog(
    currentFolder: String,
    existingFolders: List<String>,
    onDismiss: () -> Unit,
    onSelectFolder: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = LocalNoteFixColors.current
    var draft by remember(currentFolder) { mutableStateOf(currentFolder) }

    val quickSuggestions = remember(existingFolders) {
        val lowerExisting = existingFolders.map { it.lowercase() }.toSet()
        PersonalNotesStore.suggestedFolders.filterNot { it.lowercase() in lowerExisting }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        title = {
            Text(
                text = stringResource(R.string.notes_folder_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 32) draft = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.notes_folder_custom_hint),
                            color = colors.textMuted,
                        )
                    },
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
                        .testTag("folder_picker_input"),
                )

                // None option
                FolderOptionChip(
                    label = stringResource(R.string.notes_folder_none),
                    selected = draft.isBlank(),
                    isNone = true,
                    testTag = "folder_option_none",
                    onClick = { draft = "" },
                )

                if (existingFolders.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.notes_folder_existing),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        existingFolders.forEach { name ->
                            FolderOptionChip(
                                label = name,
                                selected = draft.equals(name, ignoreCase = true),
                                isNone = false,
                                testTag = "folder_option_${name.lowercase()}",
                                onClick = { draft = name },
                            )
                        }
                    }
                }

                if (quickSuggestions.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.notes_folder_suggestions),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        quickSuggestions.forEach { name ->
                            FolderOptionChip(
                                label = name,
                                selected = draft.equals(name, ignoreCase = true),
                                isNone = false,
                                testTag = "folder_suggestion_${name.lowercase()}",
                                onClick = { draft = name },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelectFolder(draft.trim()) },
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("folder_picker_save"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("folder_picker_cancel"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun FolderOptionChip(
    label: String,
    selected: Boolean,
    isNone: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) cs.primaryContainer else cs.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) cs.primary.copy(alpha = 0.4f) else cs.outline,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (isNone) Icons.Outlined.FolderOff else Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.5.sp,
                    ),
                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                )
            }
        }
    }
}
