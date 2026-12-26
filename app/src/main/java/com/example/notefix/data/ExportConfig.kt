package com.example.notefix.data

enum class ExportFormat(val label: String, val badge: String) {
    PDF("PDF", "Multi-Page PDF"),
    PNG("PNG", "High-Res PNG"),
    NOTE("Note", "Text / Code"),
}

enum class ExportImageLayout(val label: String) {
    LONG_IMAGE("Long Image"),
    PAGED_CARDS("Paged Cards"),
}

enum class ExportPageSize(val label: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    US_LETTER("US Letter", 612, 792),
}

enum class ExportPaperStyle(val label: String, val subtitle: String) {
    IVORY("Ivory Paper", "Editorial cream"),
    STUDY_MARGIN("Study Margin", "Dot notes band"),
    CRISP_WHITE("Crisp White", "Studio clean"),
    LINED_GRID("Dot Grid", "Subtle dots"),
    ECLIPSE("Eclipse", "Night slate"),
    MIDNIGHT("Midnight", "Dark navy"),
    NOTEBOOKLM("NotebookLM", "Dark charcoal"),
}

enum class ExportFontStyle(val label: String) {
    SANS("Sans"),
    GEOMETRIC("Geometric"),
    JAKARTA("Jakarta"),
    DM_SANS("DM Sans"),
    JOST("Jost"),
    SPACE("Grotesk"),
    OLYMPUS("Olympus"),
    EDITORIAL("Lora"),
    SERIF("Serif"),
    MONO("Mono"),
}

enum class ExportTextSize(val label: String, val scale: Float) {
    COMPACT("Compact", 0.90f),
    STANDARD("Standard", 1.0f),
    COMFORT("Large", 1.12f),
}

data class ExportConfig(
    val format: ExportFormat = ExportFormat.PDF,
    val imageLayout: ExportImageLayout = ExportImageLayout.PAGED_CARDS,
    val pageSize: ExportPageSize = ExportPageSize.A4,
    val paperStyle: ExportPaperStyle = ExportPaperStyle.IVORY,
    val fontStyle: ExportFontStyle = ExportFontStyle.SANS,
    val textSize: ExportTextSize = ExportTextSize.STANDARD,
    val showHeader: Boolean = true,
    val showSourceCitations: Boolean = false,
    val showTimestamps: Boolean = true,
    val showPageNumbers: Boolean = true,
    val showAccentBar: Boolean = true,
)
