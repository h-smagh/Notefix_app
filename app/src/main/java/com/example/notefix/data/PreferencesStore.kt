package com.example.notefix.data

import android.content.Context
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.NotePresets
import com.example.notefix.engine.OutputMode

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadInput(): String {
        return prefs.getString(KEY_INPUT, null) ?: NotePresets.ALL.first().content
    }

    fun saveInput(value: String) {
        prefs.edit().putString(KEY_INPUT, value).apply()
    }

    fun loadOptions(): FixOptions {
        val modeName = prefs.getString(KEY_OUTPUT_MODE, OutputMode.UNICODE.name)
        val mode = OutputMode.entries.firstOrNull { it.name == modeName } ?: OutputMode.UNICODE
        return FixOptions(
            outputMode = mode,
            convertScripts = prefs.getBoolean(KEY_CONVERT_SCRIPTS, true),
            stripCitations = prefs.getBoolean(KEY_STRIP_CITATIONS, true),
            formatTables = prefs.getBoolean(KEY_FORMAT_TABLES, true),
            preserveBoldItalic = prefs.getBoolean(KEY_PRESERVE_STYLES, true),
        )
    }

    fun saveOptions(options: FixOptions) {
        prefs.edit()
            .putString(KEY_OUTPUT_MODE, options.outputMode.name)
            .putBoolean(KEY_CONVERT_SCRIPTS, options.convertScripts)
            .putBoolean(KEY_STRIP_CITATIONS, options.stripCitations)
            .putBoolean(KEY_FORMAT_TABLES, options.formatTables)
            .putBoolean(KEY_PRESERVE_STYLES, options.preserveBoldItalic)
            .apply()
    }

    fun loadDarkMode(): Boolean {
        return prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun saveDarkMode(darkMode: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, darkMode).apply()
    }

    companion object {
        private const val PREFS_NAME = "notefix_prefs_v1"
        private const val KEY_INPUT = "notefix_draft_v1"
        private const val KEY_OUTPUT_MODE = "notefix_output_mode_v1"
        private const val KEY_CONVERT_SCRIPTS = "notefix_convert_scripts_v1"
        private const val KEY_STRIP_CITATIONS = "notefix_strip_citations_v1"
        private const val KEY_FORMAT_TABLES = "notefix_format_tables_v1"
        private const val KEY_PRESERVE_STYLES = "notefix_preserve_styles_v1"
        private const val KEY_DARK_MODE = "notefix_theme_v1"
    }
}
