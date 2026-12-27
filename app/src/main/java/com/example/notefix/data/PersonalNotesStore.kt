package com.example.notefix.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class PersonalNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val folder: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isEmpty: Boolean
        get() = title.isBlank() && content.isBlank()

    val wordCount: Int
        get() {
            val combined = "$title $content".trim()
            if (combined.isEmpty()) return 0
            return combined.split(Regex("\\s+")).count { it.isNotBlank() }
        }
}

class PersonalNotesStore(context: Context) {
    private val file = File(context.filesDir, FILE_NAME)

    fun loadNotes(): List<PersonalNote> {
        if (!file.exists()) return emptyList()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            val array = JSONArray(raw)
            val result = ArrayList<PersonalNote>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString(KEY_ID).ifBlank { UUID.randomUUID().toString() }
                val title = obj.optString(KEY_TITLE, "")
                val content = obj.optString(KEY_CONTENT, "")
                val folder = obj.optString(KEY_FOLDER, "").trim()
                val pinned = obj.optBoolean(KEY_PINNED, false)
                val createdAt = obj.optLong(KEY_CREATED_AT, 0L)
                val updatedAt = obj.optLong(KEY_UPDATED_AT, createdAt)
                result.add(
                    PersonalNote(
                        id = id,
                        title = title,
                        content = content,
                        folder = folder,
                        pinned = pinned,
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                    )
                )
            }
            sortNotes(result)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveNotes(notes: List<PersonalNote>) {
        try {
            val array = JSONArray()
            notes.forEach { note ->
                val obj = JSONObject()
                    .put(KEY_ID, note.id)
                    .put(KEY_TITLE, note.title)
                    .put(KEY_CONTENT, note.content)
                    .put(KEY_FOLDER, note.folder)
                    .put(KEY_PINNED, note.pinned)
                    .put(KEY_CREATED_AT, note.createdAt)
                    .put(KEY_UPDATED_AT, note.updatedAt)
                array.put(obj)
            }
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(array.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(array.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        } catch (_: Exception) {
            // Keep UI responsive even if storage write fails transiently
        }
    }

    companion object {
        private const val FILE_NAME = "personal_notes_v1.json"
        private const val KEY_ID = "id"
        private const val KEY_TITLE = "title"
        private const val KEY_CONTENT = "content"
        private const val KEY_FOLDER = "folder"
        private const val KEY_PINNED = "pinned"
        private const val KEY_CREATED_AT = "createdAt"
        private const val KEY_UPDATED_AT = "updatedAt"

        val suggestedFolders: List<String> = listOf(
            "Math",
            "Physics",
            "Biology",
            "Chemistry",
            "History",
            "Work",
            "Personal",
        )

        fun sortNotes(notes: List<PersonalNote>): List<PersonalNote> =
            notes.sortedWith(compareByDescending<PersonalNote> { it.pinned }.thenByDescending { it.updatedAt })
    }
}
