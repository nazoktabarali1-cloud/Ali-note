package com.note.app.model

import java.util.UUID

enum class NoteCategory(val key: String) {
    GENERAL("general"),
    WORK("work"),
    PERSONAL("personal"),
    IDEAS("ideas");

    companion object {
        fun fromKey(key: String?): NoteCategory {
            return entries.firstOrNull { it.key == key } ?: GENERAL
        }
    }
}

enum class NoteColor(val key: String, val lightHex: Long, val darkHex: Long) {
    DEFAULT("default", 0xFFFFFFFF, 0xFF171C26),
    BLUE("blue", 0xFFE8F0FE, 0xFF1B2B44),
    GREEN("green", 0xFFE6F4EA, 0xFF1B3326),
    AMBER("amber", 0xFFFEF7E0, 0xFF3A311B),
    PURPLE("purple", 0xFFF3E8FD, 0xFF2D213B),
    CORAL("coral", 0xFFFCE8E6, 0xFF3B2222);

    companion object {
        fun fromKey(key: String?): NoteColor {
            return entries.firstOrNull { it.key == key } ?: DEFAULT
        }
    }
}

enum class NoteSection(val key: String) {
    ACTIVE("active"),
    ARCHIVED("archived"),
    TRASH("trash")
}

enum class NoteSortOption(val key: String) {
    UPDATED_DESC("updated_desc"),
    CREATED_ASC("created_asc"),
    TITLE_ASC("title_asc")
}

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isChecked: Boolean = false
)

data class NoteVersion(
    val title: String,
    val content: String,
    val savedAt: Long = System.currentTimeMillis()
)

data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val category: NoteCategory = NoteCategory.GENERAL,
    val color: NoteColor = NoteColor.DEFAULT,
    val tags: List<String> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val versions: List<NoteVersion> = emptyList(),
    val audioPath: String? = null,
    val drawingPath: String? = null,
    val imagePaths: List<String> = emptyList(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val isLocked: Boolean = false,
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
