package com.example.notefix.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.notefix.data.ExportConfig
import com.example.notefix.data.ExportFormat
import com.example.notefix.data.PersonalNote
import com.example.notefix.data.PersonalNotesStore
import com.example.notefix.data.PreferencesStore
import com.example.notefix.data.ThemeMode
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.FixResult
import com.example.notefix.engine.LatexFixer
import com.example.notefix.engine.NoteBlock
import com.example.notefix.engine.OutputMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab {
    CONVERTER,
    NOTES,
    SETTINGS,
}

enum class AppOverlay {
    NONE,
    EDITOR,
    EXPORT_STUDIO,
}

enum class OutputViewMode {
    PREVIEW,
    SOURCE,
}

data class NoteFixUiState(
    val currentTab: AppTab = AppTab.CONVERTER,
    val overlay: AppOverlay = AppOverlay.NONE,
    val returnToEditorFromStudio: Boolean = false,
    val rawInput: String = "",
    val options: FixOptions = FixOptions(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeTransitionFromCenter: Boolean = false,
    val verticalDockOnWide: Boolean = true,
    val blockBorderEffectEnabled: Boolean = true,
    val outputViewMode: OutputViewMode = OutputViewMode.PREVIEW,
    val result: FixResult = LatexFixer.fixNotebookNote("", FixOptions()),
    val documentTitle: String = "Fixed Note",
    val editableItems: List<EditableItem> = emptyList(),
    val hasCustomEdits: Boolean = false,
    val exportConfig: ExportConfig = ExportConfig(),
    val personalNotes: List<PersonalNote> = emptyList(),
    val activeNoteDraft: PersonalNote? = null,
    val noteEditorTitle: String = "",
    val noteEditorItems: List<EditableItem> = emptyList(),
    val exportFromPersonalNote: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isInitialStateLoaded: Boolean = false,
) {

    val isEditingPersonalNote: Boolean
        get() = activeNoteDraft != null

    val hasContent: Boolean
        get() = rawInput.isNotBlank() || editableItems.isNotEmpty()

    val lineCount: Int
        get() = if (rawInput.isNotBlank()) rawInput.split('\n').size else 0

    val selectedItemCount: Int
        get() = editableItems.count { it.selected }

    val activeEditorTitle: String
        get() = if (isEditingPersonalNote) noteEditorTitle.ifBlank { "Untitled note" } else documentTitle

    val rawActiveEditorTitle: String
        get() = if (isEditingPersonalNote) noteEditorTitle else documentTitle

    val activeEditorItems: List<EditableItem>
        get() = if (isEditingPersonalNote) noteEditorItems else editableItems

    val activeExportTitle: String
        get() = if (exportFromPersonalNote) noteEditorTitle.ifBlank { "Untitled note" } else documentTitle

    val activeExportItemCount: Int
        get() = if (exportFromPersonalNote) {
            noteEditorItems.count { it.selected }
        } else if (editableItems.isNotEmpty()) {
            selectedItemCount
        } else {
            activeExportBlocks.size
        }

    val activeExportBlocks: List<NoteBlock>
        get() = if (exportFromPersonalNote) {
            noteEditorItems.filter { it.selected }.flatMap { it.blocks }
        } else if (editableItems.isNotEmpty()) {
            editableItems.filter { it.selected }.flatMap { it.blocks }
        } else {
            result.blocks
        }

    val activeExportSourceText: String
        get() = if (exportFromPersonalNote) {
            noteEditorItems.filter { it.selected }.joinToString("\n\n") {
                EditableItemHelper.serializeToMarkdown(it)
            }
        } else {
            sourceText
        }

    val activeExportExtension: String
        get() = if (exportFromPersonalNote) "md" else exportExtension

    val activeExportMimeType: String
        get() = if (exportFromPersonalNote) "text/markdown" else exportMimeType

    val activeExportPayload: String
        get() = if (exportFromPersonalNote) activeExportSourceText else exportPayload

    val safeFileBaseName: String
        get() {
            val cleaned = activeExportTitle
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .take(48)
            return cleaned.ifEmpty { "notefix-note" }
        }

    val sourceText: String
        get() = when (options.outputMode) {
            OutputMode.MARKDOWN -> result.markdown
            OutputMode.RICHTEXT -> result.html
            OutputMode.UNICODE -> result.plainText
        }

    val exportExtension: String
        get() = when (options.outputMode) {
            OutputMode.RICHTEXT -> "html"
            OutputMode.MARKDOWN -> "md"
            OutputMode.UNICODE -> "txt"
        }

    val exportMimeType: String
        get() = when (options.outputMode) {
            OutputMode.RICHTEXT -> "text/html"
            OutputMode.MARKDOWN -> "text/markdown"
            OutputMode.UNICODE -> "text/plain"
        }

    val exportPayload: String
        get() = when (options.outputMode) {
            OutputMode.RICHTEXT ->
                "<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\"><title>${documentTitle.replace("<", "&lt;")}</title></head><body>${result.html}</body></html>"
            OutputMode.MARKDOWN -> result.markdown
            OutputMode.UNICODE -> result.plainText
        }
}

class NoteFixViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PreferencesStore(application)
    private val personalNotesStore = PersonalNotesStore(application)
    private var itemIdCounter = 1L
    private val undoStack = ArrayDeque<List<EditableItem>>()
    private val redoStack = ArrayDeque<List<EditableItem>>()
    private var dragSnapshotBeforeReorder: List<EditableItem>? = null
    private var dragChanged = false

    private fun clearHistory() {
        undoStack.clear()
        redoStack.clear()
        dragSnapshotBeforeReorder = null
        dragChanged = false
    }

    private fun recordUndoSnapshot(previous: List<EditableItem>) {
        if (undoStack.size >= MAX_HISTORY_SIZE) {
            undoStack.removeFirst()
        }
        undoStack.addLast(previous)
        redoStack.clear()
    }

    private val _uiState = MutableStateFlow(
        run {
            val savedInput = store.loadInput()
            val savedOptions = store.loadOptions()
            val savedThemeMode = store.loadThemeMode()
            val savedFromCenter = store.loadThemeTransitionFromCenter()
            val savedVerticalDockOnWide = store.loadVerticalDockOnWide()
            val savedBlockBorderEffect = store.loadBlockBorderEffectEnabled()
            val savedExportConfig = store.loadExportConfig()
            val savedPersonalNotes = personalNotesStore.loadNotes()
            val initialResult = LatexFixer.fixNotebookNote(savedInput, savedOptions)
            NoteFixUiState(
                rawInput = savedInput,
                options = savedOptions,
                themeMode = savedThemeMode,
                themeTransitionFromCenter = savedFromCenter,
                verticalDockOnWide = savedVerticalDockOnWide,
                blockBorderEffectEnabled = savedBlockBorderEffect,
                result = initialResult,
                documentTitle = EditableItemHelper.deriveTitle(initialResult.blocks),
                exportConfig = savedExportConfig,
                personalNotes = savedPersonalNotes,
                isInitialStateLoaded = true,
            )
        }
    )
    val uiState: StateFlow<NoteFixUiState> = _uiState.asStateFlow()

    private val _launchScreenCompleted = MutableStateFlow(false)
    val launchScreenCompleted: StateFlow<Boolean> = _launchScreenCompleted.asStateFlow()

    fun markLaunchScreenCompleted() {
        _launchScreenCompleted.value = true
    }

    private fun nextItemId(): Long = itemIdCounter++

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                currentTab = tab,
                overlay = AppOverlay.NONE,
                activeNoteDraft = null,
                exportFromPersonalNote = false,
            )
        }
    }

    fun updateInput(newInput: String) {
        store.saveInput(newInput)
        _uiState.update { state ->
            val updatedResult = LatexFixer.fixNotebookNote(newInput, state.options)
            state.copy(
                rawInput = newInput,
                result = updatedResult,
                editableItems = emptyList(),
                hasCustomEdits = false,
                documentTitle = EditableItemHelper.deriveTitle(updatedResult.blocks),
            )
        }
    }

    fun clearInput() {
        updateInput("")
    }

    fun updateOptions(newOptions: FixOptions) {
        store.saveOptions(newOptions)
        _uiState.update { state ->
            val updatedResult = LatexFixer.fixNotebookNote(state.rawInput, newOptions)
            state.copy(
                options = newOptions,
                result = updatedResult,
                editableItems = if (state.hasCustomEdits) state.editableItems else emptyList(),
            )
        }
    }

    fun setOutputMode(mode: OutputMode) {
        updateOptions(_uiState.value.options.copy(outputMode = mode))
    }

    fun setOutputViewMode(viewMode: OutputViewMode) {
        _uiState.update { it.copy(outputViewMode = viewMode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        store.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun toggleDarkMode(currentIsDark: Boolean) {
        setThemeMode(if (currentIsDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun setThemeTransitionFromCenter(fromCenter: Boolean) {
        store.saveThemeTransitionFromCenter(fromCenter)
        _uiState.update { it.copy(themeTransitionFromCenter = fromCenter) }
    }

    fun setVerticalDockOnWide(enabled: Boolean) {
        store.saveVerticalDockOnWide(enabled)
        _uiState.update { it.copy(verticalDockOnWide = enabled) }
    }

    fun setBlockBorderEffectEnabled(enabled: Boolean) {
        store.saveBlockBorderEffectEnabled(enabled)
        _uiState.update { it.copy(blockBorderEffectEnabled = enabled) }
    }

    fun resetOptions() {
        val defaultOptions = FixOptions()
        store.saveOptions(defaultOptions)
        _uiState.update {
            val updatedResult = LatexFixer.fixNotebookNote(it.rawInput, defaultOptions)
            it.copy(
                options = defaultOptions,
                outputViewMode = OutputViewMode.PREVIEW,
                result = updatedResult,
                editableItems = if (it.hasCustomEdits) it.editableItems else emptyList(),
            )
        }
    }

    // ---- Block Editor & Export Studio Actions ----

    private fun ensureItemsPopulated(state: NoteFixUiState): List<EditableItem> {
        return if (state.editableItems.isNotEmpty() || state.hasCustomEdits) {
            state.editableItems
        } else {
            EditableItemHelper.groupBlocks(state.result.blocks, ::nextItemId)
        }
    }

    fun openEditor() {
        clearHistory()
        _uiState.update { state ->
            val items = ensureItemsPopulated(state)
            val title = if (state.documentTitle.isBlank()) {
                EditableItemHelper.deriveTitle(state.result.blocks)
            } else {
                state.documentTitle
            }
            state.copy(
                overlay = AppOverlay.EDITOR,
                returnToEditorFromStudio = false,
                activeNoteDraft = null,
                exportFromPersonalNote = false,
                editableItems = items,
                documentTitle = title,
                canUndo = false,
                canRedo = false,
            )
        }
    }

    fun openExportStudio(fromEditor: Boolean = false, preferredFormat: ExportFormat? = null) {
        _uiState.update { state ->
            val fromPersonal = fromEditor && state.isEditingPersonalNote
            val items = if (fromPersonal) state.editableItems else ensureItemsPopulated(state)
            val title = if (state.documentTitle.isBlank()) {
                EditableItemHelper.deriveTitle(state.result.blocks)
            } else {
                state.documentTitle
            }
            val nextConfig = if (preferredFormat != null) {
                state.exportConfig.copy(format = preferredFormat).also(store::saveExportConfig)
            } else {
                state.exportConfig
            }
            state.copy(
                overlay = AppOverlay.EXPORT_STUDIO,
                returnToEditorFromStudio = fromEditor,
                exportFromPersonalNote = fromPersonal,
                editableItems = items,
                documentTitle = title,
                exportConfig = nextConfig,
            )
        }
    }

    fun navigateBackFromOverlay() {
        _uiState.update { state ->
            when (state.overlay) {
                AppOverlay.EXPORT_STUDIO -> {
                    if (state.returnToEditorFromStudio) {
                        state.copy(overlay = AppOverlay.EDITOR, returnToEditorFromStudio = false)
                    } else {
                        state.copy(
                            overlay = AppOverlay.NONE,
                            returnToEditorFromStudio = false,
                            activeNoteDraft = if (state.exportFromPersonalNote) null else state.activeNoteDraft,
                            exportFromPersonalNote = false,
                        )
                    }
                }
                AppOverlay.EDITOR -> state.copy(
                    overlay = AppOverlay.NONE,
                    returnToEditorFromStudio = false,
                    activeNoteDraft = null,
                    exportFromPersonalNote = false,
                )
                AppOverlay.NONE -> state
            }
        }
    }

    private fun serializeBlocks(items: List<EditableItem>): String {
        return items.joinToString("\n\n") { EditableItemHelper.serializeToMarkdown(it) }
    }

    private fun persistPersonalNoteState(
        state: NoteFixUiState,
        title: String,
        items: List<EditableItem>,
    ): NoteFixUiState {
        val draft = state.activeNoteDraft ?: return state
        val trimmedTitle = title.trim()
        val content = serializeBlocks(items)
        val exists = state.personalNotes.any { it.id == draft.id }
        if (trimmedTitle.isEmpty() && content.isBlank() && !exists) {
            return state.copy(
                noteEditorTitle = trimmedTitle,
                noteEditorItems = items,
            )
        }
        val updatedNote = draft.copy(
            title = trimmedTitle,
            content = content,
            updatedAt = System.currentTimeMillis(),
        )
        val updatedList = PersonalNotesStore.sortNotes(
            if (exists) {
                state.personalNotes.map { if (it.id == updatedNote.id) updatedNote else it }
            } else {
                state.personalNotes + updatedNote
            }
        )
        personalNotesStore.saveNotes(updatedList)
        return state.copy(
            personalNotes = updatedList,
            activeNoteDraft = updatedNote,
            noteEditorTitle = trimmedTitle,
            noteEditorItems = items,
        )
    }

    fun updateDocumentTitle(title: String) {
        _uiState.update { state ->
            if (state.isEditingPersonalNote) {
                persistPersonalNoteState(state, title, state.noteEditorItems)
            } else {
                state.copy(documentTitle = title.ifBlank { "Fixed Note" })
            }
        }
    }

    fun toggleItemSelection(id: Long) {
        _uiState.update { state ->
            if (state.isEditingPersonalNote) {
                state.copy(
                    noteEditorItems = state.noteEditorItems.map { item ->
                        if (item.id == id) item.copy(selected = !item.selected) else item
                    }
                )
            } else {
                state.copy(
                    editableItems = state.editableItems.map { item ->
                        if (item.id == id) item.copy(selected = !item.selected) else item
                    }
                )
            }
        }
    }

    fun selectAllItems() {
        _uiState.update { state ->
            if (state.isEditingPersonalNote) {
                state.copy(noteEditorItems = state.noteEditorItems.map { it.copy(selected = true) })
            } else {
                state.copy(editableItems = state.editableItems.map { it.copy(selected = true) })
            }
        }
    }

    fun clearItemSelection() {
        _uiState.update { state ->
            if (state.isEditingPersonalNote) {
                state.copy(noteEditorItems = state.noteEditorItems.map { it.copy(selected = false) })
            } else {
                state.copy(editableItems = state.editableItems.map { it.copy(selected = false) })
            }
        }
    }

    fun selectItemsByKind(kind: EditableItemKind) {
        _uiState.update { state ->
            if (state.isEditingPersonalNote) {
                state.copy(
                    noteEditorItems = state.noteEditorItems.map { item ->
                        item.copy(selected = item.kind == kind)
                    }
                )
            } else {
                state.copy(
                    editableItems = state.editableItems.map { item ->
                        item.copy(selected = item.kind == kind)
                    }
                )
            }
        }
    }

    private fun applyEditorItems(
        state: NoteFixUiState,
        items: List<EditableItem>,
    ): NoteFixUiState {
        return if (state.isEditingPersonalNote) {
            persistPersonalNoteState(state, state.noteEditorTitle, items).copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        } else {
            state.copy(
                editableItems = items,
                hasCustomEdits = true,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun undoEditorAction() {
        if (undoStack.isEmpty()) return
        _uiState.update { state ->
            val previous = undoStack.removeLast()
            redoStack.addLast(state.activeEditorItems)
            applyEditorItems(state, previous)
        }
    }

    fun redoEditorAction() {
        if (redoStack.isEmpty()) return
        _uiState.update { state ->
            val next = redoStack.removeLast()
            if (undoStack.size >= MAX_HISTORY_SIZE) {
                undoStack.removeFirst()
            }
            undoStack.addLast(state.activeEditorItems)
            applyEditorItems(state, next)
        }
    }

    fun beginDragReorder() {
        dragSnapshotBeforeReorder = _uiState.value.activeEditorItems
        dragChanged = false
    }

    fun moveItemInDrag(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        _uiState.update { state ->
            val list = state.activeEditorItems.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices) return@update state
            val moved = list.removeAt(fromIndex)
            list.add(toIndex, moved)
            dragChanged = true
            applyEditorItems(state, list)
        }
    }

    fun endDragReorder() {
        val snapshot = dragSnapshotBeforeReorder
        val didChange = dragChanged
        dragSnapshotBeforeReorder = null
        dragChanged = false
        if (didChange && snapshot != null && snapshot != _uiState.value.activeEditorItems) {
            recordUndoSnapshot(snapshot)
            _uiState.update {
                it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
            }
        }
    }

    fun moveItemUp(id: Long) {
        _uiState.update { state ->
            val current = state.activeEditorItems
            val list = current.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx <= 0) return@update state
            recordUndoSnapshot(current)
            val moved = list.removeAt(idx)
            list.add(idx - 1, moved)
            applyEditorItems(state, list)
        }
    }

    fun moveItemDown(id: Long) {
        _uiState.update { state ->
            val current = state.activeEditorItems
            val list = current.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx !in 0 until list.lastIndex) return@update state
            recordUndoSnapshot(current)
            val moved = list.removeAt(idx)
            list.add(idx + 1, moved)
            applyEditorItems(state, list)
        }
    }

    fun duplicateItem(id: Long) {
        _uiState.update { state ->
            val current = state.activeEditorItems
            val idx = current.indexOfFirst { it.id == id }
            if (idx < 0) return@update state
            recordUndoSnapshot(current)
            val original = current[idx]
            val copy = original.copy(id = nextItemId())
            val list = current.toMutableList()
            list.add(idx + 1, copy)
            applyEditorItems(state, list)
        }
    }

    fun deleteItem(id: Long) {
        _uiState.update { state ->
            val current = state.activeEditorItems
            val filtered = current.filterNot { it.id == id }
            if (filtered.size == current.size) return@update state
            recordUndoSnapshot(current)
            applyEditorItems(state, filtered)
        }
    }

    fun convertItemKind(id: Long, targetKind: EditableItemKind): Boolean {
        var converted = false
        _uiState.update { state ->
            val current = state.activeEditorItems
            val idx = current.indexOfFirst { it.id == id }
            if (idx < 0) return@update state
            val updatedItem = EditableItemHelper.convertItemKind(current[idx], targetKind)
                ?: return@update state
            recordUndoSnapshot(current)
            val list = current.toMutableList()
            list[idx] = updatedItem
            converted = true
            applyEditorItems(state, list)
        }
        return converted
    }

    fun duplicateSelectedItems(): Int {
        var count = 0
        _uiState.update { state ->
            val current = state.activeEditorItems
            val selectedItems = current.filter { it.selected }
            if (selectedItems.isEmpty()) return@update state
            val lastSelectedIdx = current.indexOfLast { it.selected }
            if (lastSelectedIdx < 0) return@update state
            recordUndoSnapshot(current)
            val copies = selectedItems.map { it.copy(id = nextItemId(), selected = true) }
            val list = current.map { it.copy(selected = false) }.toMutableList()
            list.addAll(lastSelectedIdx + 1, copies)
            count = copies.size
            applyEditorItems(state, list)
        }
        return count
    }

    fun deleteSelectedItems(): Int {
        var count = 0
        _uiState.update { state ->
            val current = state.activeEditorItems
            val filtered = current.filterNot { it.selected }
            count = current.size - filtered.size
            if (count <= 0) return@update state
            recordUndoSnapshot(current)
            applyEditorItems(state, filtered)
        }
        return count
    }

    fun moveSelectedItemsUp(): Boolean {
        var moved = false
        _uiState.update { state ->
            val current = state.activeEditorItems
            if (current.none { it.selected }) return@update state
            val list = current.toMutableList()
            for (i in 1 until list.size) {
                if (list[i].selected && !list[i - 1].selected) {
                    val tmp = list[i - 1]
                    list[i - 1] = list[i]
                    list[i] = tmp
                    moved = true
                }
            }
            if (!moved) return@update state
            recordUndoSnapshot(current)
            applyEditorItems(state, list)
        }
        return moved
    }

    fun moveSelectedItemsDown(): Boolean {
        var moved = false
        _uiState.update { state ->
            val current = state.activeEditorItems
            if (current.none { it.selected }) return@update state
            val list = current.toMutableList()
            for (i in list.lastIndex - 1 downTo 0) {
                if (list[i].selected && !list[i + 1].selected) {
                    val tmp = list[i + 1]
                    list[i + 1] = list[i]
                    list[i] = tmp
                    moved = true
                }
            }
            if (!moved) return@update state
            recordUndoSnapshot(current)
            applyEditorItems(state, list)
        }
        return moved
    }

    fun updateItem(id: Long, kind: EditableItemKind, rawText: String) {
        val parsedBlocks = EditableItemHelper.parseEditedText(kind, rawText, _uiState.value.options)
        updateItemBlocks(id, kind, parsedBlocks)
    }

    fun updateItemBlocks(id: Long, kind: EditableItemKind, blocks: List<NoteBlock>) {
        if (blocks.isEmpty()) return
        _uiState.update { state ->
            val current = state.activeEditorItems
            recordUndoSnapshot(current)
            val updated = current.map { item ->
                if (item.id == id) {
                    item.copy(kind = kind, blocks = blocks)
                } else {
                    item
                }
            }
            applyEditorItems(state, updated)
        }
    }

    fun addItem(kind: EditableItemKind, rawText: String, beforeItemId: Long? = null) {
        val parsedBlocks = EditableItemHelper.parseEditedText(kind, rawText, _uiState.value.options)
        addItemBlocks(kind, parsedBlocks, beforeItemId)
    }

    fun addItemBlocks(kind: EditableItemKind, blocks: List<NoteBlock>, beforeItemId: Long? = null) {
        if (blocks.isEmpty()) return
        _uiState.update { state ->
            val current = state.activeEditorItems
            recordUndoSnapshot(current)
            val newItem = EditableItem(
                id = nextItemId(),
                kind = kind,
                blocks = blocks,
                selected = true,
            )
            val updatedList = current.toMutableList()
            val targetIdx = if (beforeItemId != null) {
                updatedList.indexOfFirst { it.id == beforeItemId }
            } else {
                -1
            }
            if (targetIdx >= 0) {
                updatedList.add(targetIdx, newItem)
            } else {
                updatedList.add(newItem)
            }
            applyEditorItems(state, updatedList)
        }
    }

    fun addEmptyBlock(kind: EditableItemKind, beforeItemId: Long? = null): Long {
        val newId = nextItemId()
        val blocks = EditableItemHelper.createEmptyBlocks(kind)
        _uiState.update { state ->
            val current = state.activeEditorItems
            recordUndoSnapshot(current)
            val newItem = EditableItem(
                id = newId,
                kind = kind,
                blocks = blocks,
                selected = true,
            )
            val updatedList = current.toMutableList()
            val targetIdx = if (beforeItemId != null) {
                updatedList.indexOfFirst { it.id == beforeItemId }
            } else {
                -1
            }
            if (targetIdx >= 0) {
                updatedList.add(targetIdx, newItem)
            } else {
                updatedList.add(newItem)
            }
            applyEditorItems(state, updatedList)
        }
        return newId
    }

    fun discardEmptyNewItem(id: Long) {
        _uiState.update { state ->
            val current = state.activeEditorItems
            val target = current.firstOrNull { it.id == id } ?: return@update state
            if (!EditableItemHelper.isItemContentEmpty(target)) return@update state
            val filtered = current.filterNot { it.id == id }
            if (undoStack.isNotEmpty() && undoStack.last() == filtered) {
                undoStack.removeLast()
            }
            applyEditorItems(state, filtered)
        }
    }

    fun updateExportConfig(config: ExportConfig) {
        store.saveExportConfig(config)
        _uiState.update { it.copy(exportConfig = config) }
    }

    // ---- Personal Notes Actions ----

    fun openNewPersonalNote(initialFolder: String = "") {
        clearHistory()
        val fresh = PersonalNote(folder = initialFolder.trim())
        _uiState.update {
            it.copy(
                activeNoteDraft = fresh,
                noteEditorTitle = "",
                noteEditorItems = emptyList(),
                overlay = AppOverlay.EDITOR,
                returnToEditorFromStudio = false,
                exportFromPersonalNote = false,
                canUndo = false,
                canRedo = false,
            )
        }
    }

    fun saveConverterNoteToLibrary(): String? {
        val state = _uiState.value
        if (!state.hasContent) return null
        val blocks = if (state.hasCustomEdits && state.editableItems.isNotEmpty()) {
            state.editableItems.flatMap { it.blocks }
        } else {
            state.result.blocks
        }
        if (blocks.isEmpty()) return null
        val content = EditableItemHelper.serializeBlocksToMarkdown(blocks).trim()
        if (content.isEmpty()) return null
        val title = state.documentTitle.trim().ifEmpty { EditableItemHelper.deriveTitle(blocks) }
        val now = System.currentTimeMillis()
        val newNote = PersonalNote(
            title = title,
            content = content,
            createdAt = now,
            updatedAt = now,
        )
        val updatedList = PersonalNotesStore.sortNotes(listOf(newNote) + state.personalNotes)
        personalNotesStore.saveNotes(updatedList)
        _uiState.update { it.copy(personalNotes = updatedList) }
        return newNote.id
    }

    fun openPersonalNote(id: String) {
        val note = _uiState.value.personalNotes.firstOrNull { it.id == id } ?: return
        clearHistory()
        val parsedBlocks = if (note.content.isNotBlank()) {
            LatexFixer.fixNotebookNote(note.content, _uiState.value.options).blocks
        } else {
            emptyList()
        }
        val items = if (parsedBlocks.isNotEmpty()) {
            EditableItemHelper.groupBlocks(parsedBlocks, ::nextItemId)
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                activeNoteDraft = note,
                noteEditorTitle = note.title,
                noteEditorItems = items,
                overlay = AppOverlay.EDITOR,
                returnToEditorFromStudio = false,
                exportFromPersonalNote = false,
                canUndo = false,
                canRedo = false,
            )
        }
    }

    fun updatePersonalNoteFolder(id: String, folder: String) {
        val cleaned = folder.trim().take(32)
        _uiState.update { state ->
            val exists = state.personalNotes.any { it.id == id }
            val updatedList = if (exists) {
                PersonalNotesStore.sortNotes(
                    state.personalNotes.map { note ->
                        if (note.id == id) note.copy(folder = cleaned) else note
                    }
                ).also(personalNotesStore::saveNotes)
            } else {
                state.personalNotes
            }
            val active = state.activeNoteDraft?.let { draft ->
                if (draft.id == id) {
                    updatedList.firstOrNull { it.id == id } ?: draft.copy(folder = cleaned)
                } else {
                    draft
                }
            }
            state.copy(personalNotes = updatedList, activeNoteDraft = active)
        }
    }

    fun togglePinPersonalNote(id: String) {
        _uiState.update { state ->
            val updatedList = PersonalNotesStore.sortNotes(
                state.personalNotes.map { note ->
                    if (note.id == id) note.copy(pinned = !note.pinned) else note
                }
            )
            personalNotesStore.saveNotes(updatedList)
            val active = state.activeNoteDraft?.let { draft ->
                if (draft.id == id) {
                    updatedList.firstOrNull { it.id == id } ?: draft.copy(pinned = !draft.pinned)
                } else {
                    draft
                }
            }
            state.copy(personalNotes = updatedList, activeNoteDraft = active)
        }
    }

    fun deletePersonalNote(id: String) {
        _uiState.update { state ->
            val updatedList = state.personalNotes.filterNot { it.id == id }
            personalNotesStore.saveNotes(updatedList)
            val closeOverlay = state.activeNoteDraft?.id == id
            state.copy(
                personalNotes = updatedList,
                activeNoteDraft = if (closeOverlay) null else state.activeNoteDraft,
                noteEditorTitle = if (closeOverlay) "" else state.noteEditorTitle,
                noteEditorItems = if (closeOverlay) emptyList() else state.noteEditorItems,
                exportFromPersonalNote = if (closeOverlay) false else state.exportFromPersonalNote,
                overlay = if (closeOverlay) AppOverlay.NONE else state.overlay,
            )
        }
    }

    fun activePersonalNoteText(): String {
        val state = _uiState.value
        val title = state.noteEditorTitle.trim()
        val body = serializeBlocks(state.noteEditorItems).trim()
        return listOf(title, body).filter { it.isNotEmpty() }.joinToString("\n\n")
    }

    fun sendActivePersonalNoteToHome() {
        val state = _uiState.value
        val body = serializeBlocks(state.noteEditorItems)
        sendPersonalNoteToHome(state.noteEditorTitle, body)
    }

    private fun composeNoteInput(title: String, content: String): String {
        val cleanTitle = title.trim()
        val cleanBody = content.trim()
        return when {
            cleanBody.isEmpty() -> cleanTitle
            cleanTitle.isEmpty() || cleanBody.startsWith("#") -> content
            else -> "# $cleanTitle\n\n$content"
        }
    }

    fun sendPersonalNoteToHome(title: String, content: String) {
        val payload = composeNoteInput(title, content)
        store.saveInput(payload)
        _uiState.update { state ->
            val updatedResult = LatexFixer.fixNotebookNote(payload, state.options)
            val derivedTitle = title.trim().ifEmpty { EditableItemHelper.deriveTitle(updatedResult.blocks) }
            state.copy(
                currentTab = AppTab.CONVERTER,
                overlay = AppOverlay.NONE,
                activeNoteDraft = null,
                exportFromPersonalNote = false,
                rawInput = payload,
                result = updatedResult,
                editableItems = emptyList(),
                hasCustomEdits = false,
                documentTitle = derivedTitle,
            )
        }
    }

    fun exportPersonalNote(title: String, content: String) {
        val payload = composeNoteInput(title, content)
        val parsedBlocks = if (payload.isNotBlank()) {
            LatexFixer.fixNotebookNote(payload, _uiState.value.options).blocks
        } else {
            emptyList()
        }
        val items = EditableItemHelper.groupBlocks(parsedBlocks, ::nextItemId)
        _uiState.update { state ->
            state.copy(
                overlay = AppOverlay.EXPORT_STUDIO,
                returnToEditorFromStudio = false,
                activeNoteDraft = null,
                exportFromPersonalNote = true,
                noteEditorTitle = title.trim(),
                noteEditorItems = items,
            )
        }
    }

    companion object {
        private const val MAX_HISTORY_SIZE = 30
    }
}
