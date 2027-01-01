package com.example.notefix.data

import android.content.Context
import com.example.notefix.engine.FixOptions
import com.example.notefix.engine.OutputMode

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadInput(): String {
        return prefs.getString(KEY_INPUT, null) ?: ""
    }

    fun saveInput(value: String) {
        prefs.edit().putString(KEY_INPUT, value).apply()
    }

    fun loadOptions(): FixOptions {
        val modeName = prefs.getString(KEY_OUTPUT_MODE, OutputMode.UNICODE.name)
        val parsedMode = OutputMode.entries.firstOrNull { it.name == modeName } ?: OutputMode.UNICODE
        val mode = if (parsedMode == OutputMode.MARKDOWN) OutputMode.UNICODE else parsedMode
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

    fun loadThemeMode(): ThemeMode {
        val savedName = prefs.getString(KEY_THEME_MODE, null)
        if (savedName != null) {
            return ThemeMode.entries.firstOrNull { it.name == savedName } ?: ThemeMode.SYSTEM
        }
        return if (prefs.contains(KEY_DARK_MODE)) {
            if (prefs.getBoolean(KEY_DARK_MODE, false)) ThemeMode.DARK else ThemeMode.LIGHT
        } else {
            ThemeMode.SYSTEM
        }
    }

    fun saveThemeMode(mode: ThemeMode) {
        val editor = prefs.edit().putString(KEY_THEME_MODE, mode.name)
        when (mode) {
            ThemeMode.LIGHT -> editor.putBoolean(KEY_DARK_MODE, false)
            ThemeMode.DARK -> editor.putBoolean(KEY_DARK_MODE, true)
            ThemeMode.SYSTEM -> Unit
        }
        editor.apply()
    }

    fun loadDarkMode(): Boolean {
        return prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun saveDarkMode(darkMode: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, darkMode).apply()
    }

    fun loadThemeTransitionFromCenter(): Boolean {
        return prefs.getBoolean(KEY_THEME_TRANSITION_CENTER, false)
    }

    fun saveThemeTransitionFromCenter(fromCenter: Boolean) {
        prefs.edit().putBoolean(KEY_THEME_TRANSITION_CENTER, fromCenter).apply()
    }

    fun loadVerticalDockOnWide(): Boolean {
        return prefs.getBoolean(KEY_VERTICAL_DOCK_WIDE, true)
    }

    fun saveVerticalDockOnWide(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VERTICAL_DOCK_WIDE, enabled).apply()
    }

    fun loadBlockBorderEffectEnabled(): Boolean {
        return prefs.getBoolean(KEY_BLOCK_BORDER_EFFECT, true)
    }

    fun saveBlockBorderEffectEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_BORDER_EFFECT, enabled).apply()
    }

    fun loadExportConfig(): ExportConfig {
        val format = ExportFormat.entries.firstOrNull {
            it.name == prefs.getString(KEY_EXPORT_FORMAT, ExportFormat.PDF.name)
        } ?: ExportFormat.PDF
        val imageLayout = ExportImageLayout.entries.firstOrNull {
            it.name == prefs.getString(KEY_EXPORT_IMAGE_LAYOUT, ExportImageLayout.PAGED_CARDS.name)
        } ?: ExportImageLayout.PAGED_CARDS
        val pageSize = ExportPageSize.entries.firstOrNull {
            it.name == prefs.getString(KEY_EXPORT_PAGE_SIZE, ExportPageSize.A4.name)
        } ?: ExportPageSize.A4
        val paperStyle = ExportPaperStyle.entries.firstOrNull {
            it.name == prefs.getString(KEY_EXPORT_PAPER_STYLE, ExportPaperStyle.IVORY.name)
        } ?: ExportPaperStyle.IVORY
        val fontStyle = ExportFontStyle.entries.firstOrNull {
            it.name == prefs.getString(KEY_EXPORT_FONT_STYLE, ExportFontStyle.SANS.name)
        } ?: ExportFontStyle.SANS
        val textSize = ExportTextSize.entries.firstOrNull {
            it.name == prefs.getString(KEY_EXPORT_TEXT_SIZE, ExportTextSize.STANDARD.name)
        } ?: ExportTextSize.STANDARD
        return ExportConfig(
            format = format,
            imageLayout = imageLayout,
            pageSize = pageSize,
            paperStyle = paperStyle,
            fontStyle = fontStyle,
            textSize = textSize,
            showHeader = prefs.getBoolean(KEY_EXPORT_HEADER, true),
            showSourceCitations = prefs.getBoolean(KEY_EXPORT_CITATIONS, false),
            showTimestamps = prefs.getBoolean(KEY_EXPORT_TIMESTAMPS, true),
            showPageNumbers = prefs.getBoolean(KEY_EXPORT_PAGE_NUMBERS, true),
            showAccentBar = prefs.getBoolean(KEY_EXPORT_ACCENT_BAR, true),
        )
    }

    fun saveExportConfig(config: ExportConfig) {
        prefs.edit()
            .putString(KEY_EXPORT_FORMAT, config.format.name)
            .putString(KEY_EXPORT_IMAGE_LAYOUT, config.imageLayout.name)
            .putString(KEY_EXPORT_PAGE_SIZE, config.pageSize.name)
            .putString(KEY_EXPORT_PAPER_STYLE, config.paperStyle.name)
            .putString(KEY_EXPORT_FONT_STYLE, config.fontStyle.name)
            .putString(KEY_EXPORT_TEXT_SIZE, config.textSize.name)
            .putBoolean(KEY_EXPORT_HEADER, config.showHeader)
            .putBoolean(KEY_EXPORT_CITATIONS, config.showSourceCitations)
            .putBoolean(KEY_EXPORT_TIMESTAMPS, config.showTimestamps)
            .putBoolean(KEY_EXPORT_PAGE_NUMBERS, config.showPageNumbers)
            .putBoolean(KEY_EXPORT_ACCENT_BAR, config.showAccentBar)
            .apply()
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
        private const val KEY_THEME_MODE = "notefix_theme_mode_v1"
        private const val KEY_THEME_TRANSITION_CENTER = "notefix_theme_transition_center_v1"
        private const val KEY_VERTICAL_DOCK_WIDE = "notefix_vertical_dock_wide_v1"
        private const val KEY_BLOCK_BORDER_EFFECT = "notefix_block_border_effect_v1"

        private const val KEY_EXPORT_FORMAT = "notefix_export_format_v1"
        private const val KEY_EXPORT_IMAGE_LAYOUT = "notefix_export_image_layout_v1"
        private const val KEY_EXPORT_PAGE_SIZE = "notefix_export_page_size_v1"
        private const val KEY_EXPORT_PAPER_STYLE = "notefix_export_paper_style_v1"
        private const val KEY_EXPORT_FONT_STYLE = "notefix_export_font_style_v1"
        private const val KEY_EXPORT_TEXT_SIZE = "notefix_export_text_size_v1"
        private const val KEY_EXPORT_HEADER = "notefix_export_header_v1"
        private const val KEY_EXPORT_CITATIONS = "notefix_export_citations_v1"
        private const val KEY_EXPORT_TIMESTAMPS = "notefix_export_timestamps_v1"
        private const val KEY_EXPORT_PAGE_NUMBERS = "notefix_export_page_numbers_v1"
        private const val KEY_EXPORT_ACCENT_BAR = "notefix_export_accent_bar_v1"
    }
}
