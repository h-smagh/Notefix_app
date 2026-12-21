package com.example.notefix.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.notefix.data.PreferencesStore
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.FixResult
import com.example.notefix.engine.LatexFixer
import com.example.notefix.engine.NotePresets
import com.example.notefix.engine.OutputMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppTab {
    CONVERTER,
    FIX_GUIDE,
    SYMBOLS,
}

enum class OutputViewMode {
    PREVIEW,
    SOURCE,
}

data class NoteFixUiState(
    val currentTab: AppTab = AppTab.CONVERTER,
    val rawInput: String = NotePresets.ALL.first().content,
    val options: FixOptions = FixOptions(),
    val darkMode: Boolean = false,
    val outputViewMode: OutputViewMode = OutputViewMode.PREVIEW,
    val result: FixResult = LatexFixer.fixNotebookNote(NotePresets.ALL.first().content, FixOptions()),
) {
    val activePresetId: String?
        get() = NotePresets.ALL.firstOrNull { it.content == rawInput }?.id

    val hasContent: Boolean
        get() = rawInput.isNotBlank()

    val lineCount: Int
        get() = if (hasContent) rawInput.split('\n').size else 0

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
                "<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\"><title>Fixed Note</title></head><body>${result.html}</body></html>"
            OutputMode.MARKDOWN -> result.markdown
            OutputMode.UNICODE -> result.plainText
        }
}

class NoteFixViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PreferencesStore(application)

    private val _uiState = MutableStateFlow(
        run {
            val savedInput = store.loadInput()
            val savedOptions = store.loadOptions()
            val savedDark = store.loadDarkMode()
            NoteFixUiState(
                rawInput = savedInput,
                options = savedOptions,
                darkMode = savedDark,
                result = LatexFixer.fixNotebookNote(savedInput, savedOptions),
            )
        }
    )
    val uiState: StateFlow<NoteFixUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun updateInput(newInput: String) {
        store.saveInput(newInput)
        _uiState.update { state ->
            state.copy(
                rawInput = newInput,
                result = LatexFixer.fixNotebookNote(newInput, state.options),
            )
        }
    }

    fun selectPreset(presetId: String) {
        val preset = NotePresets.ALL.firstOrNull { it.id == presetId } ?: return
        updateInput(preset.content)
    }

    fun clearInput() {
        updateInput("")
    }

    fun loadDefaultPreset() {
        updateInput(NotePresets.ALL.first().content)
    }

    fun updateOptions(newOptions: FixOptions) {
        store.saveOptions(newOptions)
        _uiState.update { state ->
            state.copy(
                options = newOptions,
                result = LatexFixer.fixNotebookNote(state.rawInput, newOptions),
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

    fun resetSampleAndOptions() {
        val defaultInput = NotePresets.ALL.first().content
        val defaultOptions = FixOptions()
        store.saveInput(defaultInput)
        store.saveOptions(defaultOptions)
        _uiState.update {
            it.copy(
                rawInput = defaultInput,
                options = defaultOptions,
                outputViewMode = OutputViewMode.PREVIEW,
                result = LatexFixer.fixNotebookNote(defaultInput, defaultOptions),
            )
        }
    }
}
