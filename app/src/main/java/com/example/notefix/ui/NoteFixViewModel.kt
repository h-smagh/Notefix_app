package com.example.notefix.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.notefix.data.ExportConfig
import com.example.notefix.data.ExportFormat
import com.example.notefix.data.PreferencesStore
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.FixResult
import com.example.notefix.engine.LatexFixer
import com.example.notefix.engine.NoteBlock
import com.example.notefix.engine.OutputMode
import com.example.notefix.ui.components.ThemeTransitionVariant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab {
    CONVERTER,
    SYMBOLS,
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
    val darkMode: Boolean = false,
    val themeTransitionVariant: ThemeTransitionVariant = ThemeTransitionVariant.CIRCLE,
    val themeTransitionFromCenter: Boolean = false,
    val outputViewMode: OutputViewMode = OutputViewMode.PREVIEW,
    val result: FixResult = LatexFixer.fixNotebookNote("", FixOptions()),
    val documentTitle: String = "Fixed Note",
    val editableItems: List<EditableItem> = emptyList(),
    val hasCustomEdits: Boolean = false,
    val exportConfig: ExportConfig = ExportConfig(),
) {

    val hasContent: Boolean
        get() = rawInput.isNotBlank() || editableItems.isNotEmpty()

    val lineCount: Int
        get() = if (rawInput.isNotBlank()) rawInput.split('\n').size else 0

    val selectedItemCount: Int
        get() = editableItems.count { it.selected }

    val activeExportBlocks: List<NoteBlock>
        get() = if (editableItems.isNotEmpty()) {
            editableItems.filter { it.selected }.flatMap { it.blocks }
        } else {
            result.blocks
        }

    val safeFileBaseName: String
        get() {
            val cleaned = documentTitle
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
    private var itemIdCounter = 1L

    private val _uiState = MutableStateFlow(
        run {
            val savedInput = store.loadInput()
            val savedOptions = store.loadOptions()
            val savedDark = store.loadDarkMode()
            val savedVariant = store.loadThemeTransitionVariant()
            val savedFromCenter = store.loadThemeTransitionFromCenter()
            val savedExportConfig = store.loadExportConfig()
            val initialResult = LatexFixer.fixNotebookNote(savedInput, savedOptions)
            NoteFixUiState(
                rawInput = savedInput,
                options = savedOptions,
                darkMode = savedDark,
                themeTransitionVariant = savedVariant,
                themeTransitionFromCenter = savedFromCenter,
                result = initialResult,
                documentTitle = EditableItemHelper.deriveTitle(initialResult.blocks),
                exportConfig = savedExportConfig,
            )
        }
    )
    val uiState: StateFlow<NoteFixUiState> = _uiState.asStateFlow()

    private fun nextItemId(): Long = itemIdCounter++

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab, overlay = AppOverlay.NONE) }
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

    fun toggleDarkMode() {
        val next = !_uiState.value.darkMode
        store.saveDarkMode(next)
        _uiState.update { it.copy(darkMode = next) }
    }

    fun setThemeTransitionVariant(variant: ThemeTransitionVariant) {
        store.saveThemeTransitionVariant(variant)
        _uiState.update { it.copy(themeTransitionVariant = variant) }
    }

    fun setThemeTransitionFromCenter(fromCenter: Boolean) {
        store.saveThemeTransitionFromCenter(fromCenter)
        _uiState.update { it.copy(themeTransitionFromCenter = fromCenter) }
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
                editableItems = items,
                documentTitle = title,
            )
        }
    }

    fun openExportStudio(fromEditor: Boolean = false, preferredFormat: ExportFormat? = null) {
        _uiState.update { state ->
            val items = ensureItemsPopulated(state)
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
                        state.copy(overlay = AppOverlay.NONE, returnToEditorFromStudio = false)
                    }
                }
                AppOverlay.EDITOR -> state.copy(overlay = AppOverlay.NONE, returnToEditorFromStudio = false)
                AppOverlay.NONE -> state
            }
        }
    }

    fun updateDocumentTitle(title: String) {
        _uiState.update { it.copy(documentTitle = title.ifBlank { "Fixed Note" }) }
    }

    fun toggleItemSelection(id: Long) {
        _uiState.update { state ->
            state.copy(
                editableItems = state.editableItems.map { item ->
                    if (item.id == id) item.copy(selected = !item.selected) else item
                }
            )
        }
    }

    fun selectAllItems() {
        _uiState.update { state ->
            state.copy(editableItems = state.editableItems.map { it.copy(selected = true) })
        }
    }

    fun clearItemSelection() {
        _uiState.update { state ->
            state.copy(editableItems = state.editableItems.map { it.copy(selected = false) })
        }
    }

    fun selectItemsByKind(kind: EditableItemKind) {
        _uiState.update { state ->
            state.copy(
                editableItems = state.editableItems.map { item ->
                    item.copy(selected = item.kind == kind)
                }
            )
        }
    }

    fun moveItemUp(id: Long) {
        _uiState.update { state ->
            val list = state.editableItems.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx > 0) {
                val moved = list.removeAt(idx)
                list.add(idx - 1, moved)
            }
            state.copy(editableItems = list, hasCustomEdits = true)
        }
    }

    fun moveItemDown(id: Long) {
        _uiState.update { state ->
            val list = state.editableItems.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx in 0 until list.lastIndex) {
                val moved = list.removeAt(idx)
                list.add(idx + 1, moved)
            }
            state.copy(editableItems = list, hasCustomEdits = true)
        }
    }

    fun deleteItem(id: Long) {
        _uiState.update { state ->
            state.copy(
                editableItems = state.editableItems.filterNot { it.id == id },
                hasCustomEdits = true,
            )
        }
    }

    fun updateItem(id: Long, kind: EditableItemKind, rawText: String) {
        _uiState.update { state ->
            val parsedBlocks = EditableItemHelper.parseEditedText(kind, rawText, state.options)
            if (parsedBlocks.isEmpty()) return@update state
            state.copy(
                editableItems = state.editableItems.map { item ->
                    if (item.id == id) {
                        item.copy(kind = kind, blocks = parsedBlocks)
                    } else {
                        item
                    }
                },
                hasCustomEdits = true,
            )
        }
    }

    fun addItem(kind: EditableItemKind, rawText: String, beforeItemId: Long? = null) {
        _uiState.update { state ->
            val parsedBlocks = EditableItemHelper.parseEditedText(kind, rawText, state.options)
            if (parsedBlocks.isEmpty()) return@update state
            val newItem = EditableItem(
                id = nextItemId(),
                kind = kind,
                blocks = parsedBlocks,
                selected = true,
            )
            val updatedList = state.editableItems.toMutableList()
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
            state.copy(
                editableItems = updatedList,
                hasCustomEdits = true,
            )
        }
    }

    fun updateExportConfig(config: ExportConfig) {
        store.saveExportConfig(config)
        _uiState.update { it.copy(exportConfig = config) }
    }
}
