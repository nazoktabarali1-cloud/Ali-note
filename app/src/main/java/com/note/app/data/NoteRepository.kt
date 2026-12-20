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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class NoteRepository(context: Context) {
    private val storageFile = File(context.filesDir, FILE_NAME)

    fun loadNotes(): List<Note> {
        if (!storageFile.exists()) return emptyList()
        return try {
            val raw = storageFile.readText(Charsets.UTF_8)
            parseNotesJson(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveNotes(notes: List<Note>) {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(noteToJson(note))
        }
        storageFile.writeText(array.toString(), Charsets.UTF_8)
    }

    fun upsertNote(existing: List<Note>, note: Note): List<Note> {
        val updated = existing.toMutableList()
        val index = updated.indexOfFirst { it.id == note.id }
        val now = System.currentTimeMillis()

        if (index >= 0) {
            val previous = updated[index]
            val contentChanged = previous.title != note.title || previous.content != note.content
            val newVersions = if (contentChanged && (previous.title.isNotBlank() || previous.content.isNotBlank())) {
                (listOf(NoteVersion(previous.title, previous.content, previous.updatedAt)) + previous.versions)
                    .take(MAX_VERSIONS)
            } else {
                previous.versions
            }
            updated[index] = note.copy(
                versions = newVersions,
                updatedAt = now
            )
        } else {
            updated.add(0, note.copy(updatedAt = now))
        }

        val sorted = sortNotes(updated, NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted
    }

    fun togglePin(existing: List<Note>, noteId: String): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis())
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
                    isTrashed = false,
                    isPinned = if (archived) false else note.isPinned,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        saveNotes(updated)
        return updated
    }

    fun setTrashed(existing: List<Note>, noteId: String, trashed: Boolean): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                note.copy(
                    isTrashed = trashed,
                    isArchived = if (trashed) false else note.isArchived,
                    isPinned = if (trashed) false else note.isPinned,
                    reminderAt = if (trashed) null else note.reminderAt,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                note
            }
        }
        saveNotes(updated)
        return updated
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

    fun toggleChecklistItem(existing: List<Note>, noteId: String, itemId: String): List<Note> {
        val updated = existing.map { note ->
            if (note.id == noteId) {
                val updatedItems = note.checklist.map { item ->
                    if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
                }
                note.copy(checklist = updatedItems, updatedAt = System.currentTimeMillis())
            } else {
                note
            }
        }
        saveNotes(updated)
        return updated
    }

    fun restoreVersion(existing: List<Note>, noteId: String, version: NoteVersion): List<Note> {
        val target = existing.firstOrNull { it.id == noteId } ?: return existing
        val restored = target.copy(
            title = version.title,
            content = version.content
        )
        return upsertNote(existing, restored)
    }

    fun importNotesFromJson(existing: List<Note>, rawJson: String): Pair<List<Note>, Int>? {
        val imported = try {
            parseNotesJson(rawJson)
        } catch (_: Exception) {
            return null
        }
        if (imported.isEmpty() && rawJson.trim() != "[]") {
            return null
        }

        val mergedMap = LinkedHashMap<String, Note>()
        existing.forEach { mergedMap[it.id] = it }
        var addedOrUpdated = 0
        imported.forEach { incoming ->
            val current = mergedMap[incoming.id]
            if (current == null || incoming.updatedAt >= current.updatedAt) {
                mergedMap[incoming.id] = incoming
                addedOrUpdated++
            }
        }

        val sorted = sortNotes(mergedMap.values.toList(), NoteSortOption.UPDATED_DESC)
        saveNotes(sorted)
        return sorted to addedOrUpdated
    }

    fun exportNotesAsText(notes: List<Note>, untitledLabel: String): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return notes.joinToString(separator = "\n\n---\n\n") { note ->
            val title = note.title.ifBlank { untitledLabel }
            val pinMark = if (note.isPinned) "★ " else ""
            val date = dateFormat.format(Date(note.updatedAt))
            buildString {
                append("$pinMark$title\n")
                append("[${note.category.key}] | $date")
                if (note.tags.isNotEmpty()) {
                    append(" | ${note.tags.joinToString(" ") { "#$it" }}")
                }
                note.reminderAt?.let { reminder ->
                    append(" | ⏰ ${dateFormat.format(Date(reminder))}")
                }
                if (!note.audioPath.isNullOrBlank()) {
                    append(" | 🎤 Audio")
                }
                if (!note.drawingPath.isNullOrBlank()) {
                    append(" | ✏️ Drawing")
                }
                if (note.imagePaths.isNotEmpty()) {
                    append(" | 🖼 ${note.imagePaths.size} Image(s)")
                }
                if (note.content.isNotBlank()) {
                    append("\n\n${note.content}")
                }
                if (note.checklist.isNotEmpty()) {
                    append("\n\n")
                    note.checklist.forEach { item ->
                        val box = if (item.isChecked) "[x]" else "[ ]"
                        append("$box ${item.text}\n")
                    }
                }
            }.trimEnd()
        }
    }

    fun exportNotesAsJson(notes: List<Note>): String {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(noteToJson(note))
        }
        return array.toString(2)
    }

    fun sortNotes(notes: List<Note>, sortOption: NoteSortOption): List<Note> {
        return when (sortOption) {
            NoteSortOption.UPDATED_DESC -> notes.sortedWith(
                compareByDescending<Note> { it.isPinned }
                    .thenByDescending { it.updatedAt }
            )
            NoteSortOption.CREATED_ASC -> notes.sortedWith(
                compareByDescending<Note> { it.isPinned }
                    .thenBy { it.createdAt }
            )
            NoteSortOption.TITLE_ASC -> notes.sortedWith(
                compareByDescending<Note> { it.isPinned }
                    .thenBy { it.title.lowercase(Locale.ROOT) }
            )
        }
    }

    private fun noteToJson(note: Note): JSONObject {
        val tagsArray = JSONArray()
        note.tags.forEach { tagsArray.put(it) }

        val imagePathsArray = JSONArray()
        note.imagePaths.forEach { imagePathsArray.put(it) }

        val checklistArray = JSONArray()
        note.checklist.forEach { item ->
            checklistArray.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    .put("isChecked", item.isChecked)
            )
        }

        val versionsArray = JSONArray()
        note.versions.forEach { version ->
            versionsArray.put(
                JSONObject()
                    .put("title", version.title)
                    .put("content", version.content)
                    .put("savedAt", version.savedAt)
            )
        }

        return JSONObject()
            .put("id", note.id)
            .put("title", note.title)
            .put("content", note.content)
            .put("category", note.category.key)
            .put("color", note.color.key)
            .put("tags", tagsArray)
            .put("checklist", checklistArray)
            .put("versions", versionsArray)
            .put("audioPath", note.audioPath ?: JSONObject.NULL)
            .put("drawingPath", note.drawingPath ?: JSONObject.NULL)
            .put("imagePaths", imagePathsArray)
            .put("isPinned", note.isPinned)
            .put("isArchived", note.isArchived)
            .put("isTrashed", note.isTrashed)
            .put("reminderAt", note.reminderAt ?: JSONObject.NULL)
            .put("createdAt", note.createdAt)
            .put("updatedAt", note.updatedAt)
    }

    private fun parseNotesJson(raw: String): List<Note> {
        if (raw.isBlank()) return emptyList()
        val array = JSONArray(raw)
        val result = mutableListOf<Note>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)

            val tags = mutableListOf<String>()
            val tagsArray = obj.optJSONArray("tags")
            if (tagsArray != null) {
                for (t in 0 until tagsArray.length()) {
                    val value = tagsArray.optString(t, "").trim()
                    if (value.isNotEmpty()) tags.add(value)
                }
            }

            val imagePaths = mutableListOf<String>()
            val imagePathsArray = obj.optJSONArray("imagePaths")
            if (imagePathsArray != null) {
                for (img in 0 until imagePathsArray.length()) {
                    val value = imagePathsArray.optString(img, "").trim()
                    if (value.isNotEmpty()) imagePaths.add(value)
                }
            }

            val checklist = mutableListOf<ChecklistItem>()
            val checklistArray = obj.optJSONArray("checklist")
            if (checklistArray != null) {
                for (c in 0 until checklistArray.length()) {
                    val cObj = checklistArray.optJSONObject(c) ?: continue
                    val text = cObj.optString("text", "").trim()
                    if (text.isNotEmpty()) {
                        checklist.add(
                            ChecklistItem(
                                id = cObj.optString("id", UUID.randomUUID().toString()),
                                text = text,
                                isChecked = cObj.optBoolean("isChecked", false)
                            )
                        )
                    }
                }
            }

            val versions = mutableListOf<NoteVersion>()
            val versionsArray = obj.optJSONArray("versions")
            if (versionsArray != null) {
                for (v in 0 until versionsArray.length()) {
                    val vObj = versionsArray.optJSONObject(v) ?: continue
                    versions.add(
                        NoteVersion(
                            title = vObj.optString("title", ""),
                            content = vObj.optString("content", ""),
                            savedAt = vObj.optLong("savedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val audioPathValue = if (obj.isNull("audioPath")) {
                null
            } else {
                obj.optString("audioPath", "").takeIf { it.isNotBlank() }
            }

            val drawingPathValue = if (obj.isNull("drawingPath")) {
                null
            } else {
                obj.optString("drawingPath", "").takeIf { it.isNotBlank() }
            }

            val reminderValue = if (obj.isNull("reminderAt")) {
                null
            } else {
                obj.optLong("reminderAt", 0L).takeIf { it > 0L }
            }

            result.add(
                Note(
                    id = obj.getString("id"),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    category = NoteCategory.fromKey(obj.optString("category", NoteCategory.GENERAL.key)),
                    color = NoteColor.fromKey(obj.optString("color", NoteColor.DEFAULT.key)),
                    tags = tags,
                    checklist = checklist,
                    versions = versions,
                    audioPath = audioPathValue,
                    drawingPath = drawingPathValue,
                    imagePaths = imagePaths,
                    isPinned = obj.optBoolean("isPinned", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    isTrashed = obj.optBoolean("isTrashed", false),
                    reminderAt = reminderValue,
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return sortNotes(result, NoteSortOption.UPDATED_DESC)
    }

    companion object {
        private const val FILE_NAME = "notes_storage.json"
        private const val MAX_VERSIONS = 10
    }
}
