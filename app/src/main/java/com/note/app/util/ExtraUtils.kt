package com.note.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.note.app.model.Note
import kotlin.math.ceil

data class NoteTextMetrics(
    val words: Int,
    val chars: Int,
    val lines: Int,
    val readingMinutes: Int,
    val links: List<String>
)

object QuickNoteUtils {
    private val urlRegex = Regex("""https?://[^\s<>"']+""")

    fun copyNoteToClipboard(context: Context, note: Note, untitledLabel: String): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = buildString {
                append(note.title.ifBlank { untitledLabel })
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
            clipboard.setPrimaryClip(ClipData.newPlainText("ali note", text))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun analyzeText(content: String): NoteTextMetrics {
        val trimmed = content.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
        val chars = content.length
        val lines = if (content.isEmpty()) 0 else content.lines().size
        val readingMinutes = if (words == 0) 0 else ceil(words / 200.0).toInt().coerceAtLeast(1)
        val links = urlRegex.findAll(content).map { it.value }.distinct().toList()
        return NoteTextMetrics(
            words = words,
            chars = chars,
            lines = lines,
            readingMinutes = readingMinutes,
            links = links
        )
    }
}

data class ParsedNoteHints(
    val hashtags: List<String>,
    val todoLines: List<String>,
    val emails: List<String>
)

object SmartQuickParser {
    private val tagRegex = Regex("""#([\p{L}\p{N}_-]+)""")
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")

    fun parse(content: String): ParsedNoteHints {
        val hashtags = tagRegex.findAll(content)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()

        val todoLines = content.lines()
            .map { it.trim() }
            .filter {
                it.startsWith("[ ] ") ||
                    it.startsWith("- [ ] ") ||
                    it.startsWith("TODO:", ignoreCase = true)
            }
            .map {
                it.removePrefix("- [ ] ")
                    .removePrefix("[ ] ")
                    .removePrefix("TODO:")
                    .removePrefix("todo:")
                    .trim()
            }
            .filter { it.isNotEmpty() }

        val emails = emailRegex.findAll(content)
            .map { it.value }
            .distinct()
            .toList()

        return ParsedNoteHints(
            hashtags = hashtags,
            todoLines = todoLines,
            emails = emails
        )
    }
}
