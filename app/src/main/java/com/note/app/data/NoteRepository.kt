package com.note.app.data

import android.content.Context
import com.note.app.model.ChecklistItem
import com.note.app.model.Note
import com.note.app.model.NoteCategory
import com.note.app.model.NoteColor
import com.note.app.model.NoteSortOption
import com.note.app.model.NoteVersion
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID

class NoteRepository(private val context: Context) {
    private val storageFile: File
        get() = File(context.filesDir, STORAGE_FILE_NAME)

    fun loadNotes(): List<Note> {
        return try {
            if (!storageFile.exists()) return emptyList()
            val raw = storageFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            sortNotes(parseNotesJson(raw), NoteSortOption.UPDATED_DESC)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveNotes(notes: List<Note>) {
        try {
            val array = JSONArray()
            notes.forEach { array.put(noteToJson(it)) }
            storageFile.writeText(array.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    fun upsertNote(existing: List<Note>, note: Note): List<Note> {
        val now = System.currentTimeMillis()
        val oldNote = existing.firstOrNull { it.id == note.id }
        val updated = if (oldNote == null) {
            listOf(note.copy(createdAt = now, updatedAt = now)) + existing
        } else {
            existing.map { current ->
                if (current.id == note.id) {
                    val changedText = current.title != note.title || current.content != note.content
                    val newVersions = if (changedText && (current.title.isNotBlank() || current.content.isNotBlank())) {
                        (listOf(NoteVersion(current.title, current.content, current.updatedAt)) + current.versions).take(MAX_VERSIONS)
                    } else {
                        current.versions
                    }
                    note.copy(
                        createdAt = current.createdAt,
                        updatedAt = now,
                        versions = newVersions
                    )
                } else {
                    current
                }
            }
        }
        val sorted = sortNotes(updated, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun togglePin(existing: List<Note>, noteId: String): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()) else note
        }
        val sorted = sortNotes(updated, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun toggleLock(existing: List<Note>, noteId: String): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                note.copy(isLocked = !note.isLocked, updatedAt = System.currentTimeMillis())
            } else {
                note
            }
        }
        saveNotes(updated)
        return updated
    }

    fun duplicateNote(existing: List<Note>, noteId: String): List<Note> {
        val target = existing.firstOrNull { it.id == noteId } ?: return existing
        val now = System.currentTimeMillis()
        val copy = target.copy(
            id = UUID.randomUUID().toString(),
            title = if (target.title.isBlank()) "" else "${target.title} (Copy)",
            isPinned = false,
            isTrashed = false,
            reminderAt = null,
            versions = emptyList(),
            checklist = target.checklist.map { it.copy(id = UUID.randomUUID().toString()) },
            createdAt = now,
            updatedAt = now
        )
        val sorted = sortNotes(listOf(copy) + existing, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun renameTag(existing: List<Note>, oldTag: String, newTag: String): List<Note> {
        val cleaned = newTag.trim().removePrefix("#")
        if (cleaned.isEmpty()) return existing
        val updated = existing.map { note ->
            if (note.tags.contains(oldTag)) {
                note.copy(
                    tags = note.tags.map { if (it == oldTag) cleaned else it }.distinct(),
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        saveNotes(updated)
        return updated
    }

    fun deleteTag(existing: List<Note>, tag: String): List<Note> {
        val updated = existing.map { note ->
            if (note.tags.contains(tag)) {
                note.copy(
                    tags = note.tags.filterNot { it == tag },
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        saveNotes(updated)
        return updated
    }

    fun toggleChecklistItem(existing: List<Note>, noteId: String, itemId: String): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                note.copy(
                    checklist = note.checklist.map { item ->
                        if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
                    },
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        val sorted = sortNotes(updated, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun restoreVersion(existing: List<Note>, noteId: String, version: NoteVersion): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                note.copy(
                    title = version.title,
                    content = version.content,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        val sorted = sortNotes(updated, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun setArchived(existing: List<Note>, noteId: String, archived: Boolean): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                note.copy(
                    isArchived = archived,
                    isPinned = if (archived) false else note.isPinned,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        val sorted = sortNotes(updated, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun setTrashed(existing: List<Note>, noteId: String, trashed: Boolean): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                note.copy(
                    isTrashed = trashed,
                    isPinned = if (trashed) false else note.isPinned,
                    reminderAt = if (trashed) null else note.reminderAt,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        val sorted = sortNotes(updated, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun deletePermanently(existing: List<Note>, noteId: String): List<Note> {
        val updated = existing.filterNot { it.id == noteId }
        saveNotes(updated)
        return updated
    }

    fun emptyTrash(existing: List<Note>): List<Note> {
        val updated = existing.filterNot { it.isTrashed }
        saveNotes(updated)
        return updated
    }

    fun exportNotesAsJson(notes: List<Note>): String {
        val array = JSONArray()
        notes.forEach { array.put(noteToJson(it)) }
        return array.toString(2)
    }

    fun exportNotesAsText(notes: List<Note>, untitledLabel: String): String {
        return notes.joinToString("\n\n---\n\n") { note ->
            buildString {
                append(note.title.ifBlank { untitledLabel })
                if (note.tags.isNotEmpty()) {
                    append("\nTags: ")
                    append(note.tags.joinToString(" ") { "#$it" })
                }
                if (note.content.isNotBlank()) {
                    append("\n\n")
                    append(note.content)
                }
                if (note.checklist.isNotEmpty()) {
                    append("\n\n")
                    note.checklist.forEach { item ->
                        append(if (item.isChecked) "[x] " else "[ ] ")
                        append(item.text)
                        append("\n")
                    }
                }
            }.trimEnd()
        }
    }

    fun importNotesFromJson(existing: List<Note>, rawJson: String): Pair<List<Note>, Int>? {
        return try {
            val imported = parseNotesJson(rawJson)
            val byId = existing.associateBy { it.id }.toMutableMap()
            var mergedCount = 0
            imported.forEach { incoming ->
                val current = byId[incoming.id]
                if (current == null || incoming.updatedAt >= current.updatedAt) {
                    byId[incoming.id] = incoming
                    mergedCount++
                }
            }
            val sorted = sortNotes(byId.values.toList(), NoteSortOption.UPDATED_DESC)
            saveNotes(sorted)
            Pair(sorted, mergedCount)
        } catch (_: Exception) {
            null
        }
    }

    private fun sortNotes(notes: List<Note>, option: NoteSortOption): List<Note> {
        return when (option) {
            NoteSortOption.UPDATED_DESC -> notes.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }
            )
            NoteSortOption.CREATED_ASC -> notes.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenBy { it.createdAt }
            )
            NoteSortOption.TITLE_ASC -> notes.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenBy { it.title.lowercase(Locale.ROOT) }
            )
        }
    }

    private fun noteToJson(note: Note): JSONObject {
        val tagsArr = JSONArray().apply { note.tags.forEach { put(it) } }
        val imagesArr = JSONArray().apply { note.imagePaths.forEach { put(it) } }
        val checklistArr = JSONArray().apply {
            note.checklist.forEach { item ->
                put(
                    JSONObject()
                        .put("id", item.id)
                        .put("text", item.text)
                        .put("isChecked", item.isChecked)
                )
            }
        }
        val versionsArr = JSONArray().apply {
            note.versions.forEach { v ->
                put(
                    JSONObject()
                        .put("title", v.title)
                        .put("content", v.content)
                        .put("savedAt", v.savedAt)
                )
            }
        }

        return JSONObject()
            .put("id", note.id)
            .put("title", note.title)
            .put("content", note.content)
            .put("category", note.category.key)
            .put("color", note.color.key)
            .put("tags", tagsArr)
            .put("checklist", checklistArr)
            .put("versions", versionsArr)
            .put("audioPath", note.audioPath ?: JSONObject.NULL)
            .put("drawingPath", note.drawingPath ?: JSONObject.NULL)
            .put("imagePaths", imagesArr)
            .put("isPinned", note.isPinned)
            .put("isArchived", note.isArchived)
            .put("isTrashed", note.isTrashed)
            .put("isLocked", note.isLocked)
            .put("reminderAt", note.reminderAt ?: JSONObject.NULL)
            .put("createdAt", note.createdAt)
            .put("updatedAt", note.updatedAt)
    }

    private fun parseNotesJson(raw: String): List<Note> {
        val array = try {
            JSONArray(raw)
        } catch (_: Exception) {
            val obj = JSONObject(raw)
            obj.optJSONArray("notes") ?: obj.optJSONArray("data") ?: JSONArray()
        }

        val result = mutableListOf<Note>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val tags = mutableListOf<String>()
            obj.optJSONArray("tags")?.let { arr ->
                for (j in 0 until arr.length()) {
                    val t = arr.optString(j).trim()
                    if (t.isNotEmpty()) tags.add(t)
                }
            }
            val images = mutableListOf<String>()
            obj.optJSONArray("imagePaths")?.let { arr ->
                for (j in 0 until arr.length()) {
                    val p = arr.optString(j).trim()
                    if (p.isNotEmpty()) images.add(p)
                }
            }
            val checklist = mutableListOf<ChecklistItem>()
            obj.optJSONArray("checklist")?.let { arr ->
                for (j in 0 until arr.length()) {
                    val c = arr.optJSONObject(j) ?: continue
                    checklist.add(
                        ChecklistItem(
                            id = c.optString("id").ifBlank { UUID.randomUUID().toString() },
                            text = c.optString("text"),
                            isChecked = c.optBoolean("isChecked", false)
                        )
                    )
                }
            }
            val versions = mutableListOf<NoteVersion>()
            obj.optJSONArray("versions")?.let { arr ->
                for (j in 0 until arr.length()) {
                    val v = arr.optJSONObject(j) ?: continue
                    versions.add(
                        NoteVersion(
                            title = v.optString("title"),
                            content = v.optString("content"),
                            savedAt = v.optLong("savedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val audioPath = if (obj.isNull("audioPath")) null else obj.optString("audioPath").ifBlank { null }
            val drawingPath = if (obj.isNull("drawingPath")) null else obj.optString("drawingPath").ifBlank { null }
            val reminderAt = if (obj.isNull("reminderAt")) null else obj.optLong("reminderAt").takeIf { it > 0L }

            result.add(
                Note(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    title = obj.optString("title"),
                    content = obj.optString("content"),
                    category = NoteCategory.fromKey(obj.optString("category")),
                    color = NoteColor.fromKey(obj.optString("color")),
                    tags = tags,
                    checklist = checklist,
                    versions = versions,
                    audioPath = audioPath,
                    drawingPath = drawingPath,
                    imagePaths = images,
                    isPinned = obj.optBoolean("isPinned", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    isTrashed = obj.optBoolean("isTrashed", false),
                    isLocked = obj.optBoolean("isLocked", false),
                    reminderAt = reminderAt,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return result
    }

    companion object {
        private const val STORAGE_FILE_NAME = "notes_storage.json"
        private const val MAX_VERSIONS = 12
    }
}
