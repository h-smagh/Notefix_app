package com.example.notefix.engine

enum class OutputMode {
    UNICODE,
    RICHTEXT,
    MARKDOWN,
}

data class FixOptions(
    val outputMode: OutputMode = OutputMode.UNICODE,
    val convertScripts: Boolean = true,
    val stripCitations: Boolean = true,
    val formatTables: Boolean = true,
    val preserveBoldItalic: Boolean = true,
)

data class FixStats(
    val formulasFixed: Int = 0,
    val greekConverted: Int = 0,
    val symbolsConverted: Int = 0,
    val tablesFormatted: Int = 0,
    val citationsRemoved: Int = 0,
)

enum class InlineKind {
    TEXT,
    BOLD,
    ITALIC,
    CODE,
    SUP,
    SUB,
}

data class InlineSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val sup: Boolean = false,
    val sub: Boolean = false,
)

enum class ImageAlign(val token: String) {
    LEFT("left"),
    CENTER("center"),
    RIGHT("right");

    companion object {
        fun fromToken(token: String?): ImageAlign = when (token?.trim()?.lowercase()) {
            "left" -> LEFT
            "right" -> RIGHT
            else -> CENTER
        }
    }
}

sealed interface NoteBlock {
    data class Heading(val level: Int, val spans: List<InlineSpan>) : NoteBlock
    data class Paragraph(val spans: List<InlineSpan>) : NoteBlock
    data class MathBlock(val spans: List<InlineSpan>) : NoteBlock
    data class Quote(val spans: List<InlineSpan>) : NoteBlock
    data class ListItem(
        val ordered: Boolean,
        val marker: String,
        val depth: Int,
        val spans: List<InlineSpan>,
    ) : NoteBlock
    data class Table(
        val headers: List<List<InlineSpan>>,
        val rows: List<List<List<InlineSpan>>>,
    ) : NoteBlock
    data class Image(
        val uri: String,
        val caption: String = "",
        val widthPct: Int = 100,
        val align: ImageAlign = ImageAlign.CENTER,
        val stretchY: Float = 1f,
        val cropLeft: Float = 0f,
        val cropTop: Float = 0f,
        val cropRight: Float = 1f,
        val cropBottom: Float = 1f,
    ) : NoteBlock
    data object Divider : NoteBlock
}

data class FixResult(
    val html: String,
    val plainText: String,
    val markdown: String,
    val blocks: List<NoteBlock>,
    val stats: FixStats,
)
