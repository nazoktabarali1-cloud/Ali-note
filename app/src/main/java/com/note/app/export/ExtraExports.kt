package com.note.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import com.note.app.model.Note
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ShareAsImageGenerator {
    fun renderNoteCardToPng(
        context: Context,
        note: Note,
        untitledLabel: String,
        isDark: Boolean = true
    ): File? {
        return try {
            val width = 1080
            val padding = 72f
            val bgColor = if (isDark) Color.BLACK else Color.rgb(245, 247, 252)
            val cardColor = if (isDark) Color.rgb(18, 22, 30) else Color.WHITE
            val titleColor = if (isDark) Color.rgb(100, 181, 246) else Color.rgb(30, 90, 168)
            val bodyColor = if (isDark) Color.rgb(235, 240, 248) else Color.rgb(30, 35, 42)
            val metaColor = if (isDark) Color.rgb(150, 162, 180) else Color.rgb(100, 112, 128)

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = titleColor
                textSize = 48f
                isFakeBoldText = true
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bodyColor
                textSize = 34f
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = metaColor
                textSize = 26f
            }

            val maxTextWidth = width - padding * 2 - 48f
            val title = note.title.ifBlank { untitledLabel }
            val bodyLines = note.content.lines().flatMap { wrapLine(it, bodyPaint, maxTextWidth) }.take(28)
            val height = (280 + bodyLines.size * 48 + 140).coerceAtLeast(560)

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(bgColor)

            val cardRect = RectF(padding, padding, width - padding, height - padding)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
            canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

            var y = padding + 90f
            canvas.drawText(title, padding + 32f, y, titlePaint)
            y += 72f

            bodyLines.forEach { line ->
                canvas.drawText(line, padding + 32f, y, bodyPaint)
                y += 48f
            }

            val footer = buildString {
                append("ali note")
                if (note.tags.isNotEmpty()) {
                    append("  •  ")
                    append(note.tags.joinToString(" ") { "#$it" })
                }
            }
            canvas.drawText(footer, padding + 32f, height - padding - 36f, metaPaint)

            val dir = File(context.cacheDir, "shared_cards").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "note_card_${UUID.randomUUID()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
            bitmap.recycle()
            outFile
        } catch (_: Exception) {
            null
        }
    }

    private fun wrapLine(text: String, paint: TextPaint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }
}

object ExportMarkdownZipUtil {
    fun writeNotesAsMarkdownZip(
        notes: List<Note>,
        outputStream: OutputStream,
        untitledLabel: String
    ): Int {
        var count = 0
        ZipOutputStream(outputStream).use { zip ->
            val usedNames = mutableSetOf<String>()
            notes.forEachIndexed { index, note ->
                val rawTitle = note.title.ifBlank { "${untitledLabel}_${index + 1}" }
                val safeTitle = rawTitle
                    .replace(Regex("""[\\/:*?"<>|]"""), "_")
                    .trim()
                    .take(48)
                    .ifBlank { "note_${index + 1}" }

                var fileName = "$safeTitle.md"
                var suffix = 2
                while (!usedNames.add(fileName)) {
                    fileName = "${safeTitle}_$suffix.md"
                    suffix++
                }

                val mdContent = buildString {
                    append("# ${note.title.ifBlank { untitledLabel }}\n\n")
                    append("- Category: `${note.category.key}`\n")
                    if (note.tags.isNotEmpty()) {
                        append("- Tags: ${note.tags.joinToString(" ") { "#$it" }}\n")
                    }
                    if (note.content.isNotBlank()) {
                        append("\n${note.content}\n")
                    }
                    if (note.checklist.isNotEmpty()) {
                        append("\n## Checklist\n")
                        note.checklist.forEach { item ->
                            val mark = if (item.isChecked) "x" else " "
                            append("- [$mark] ${item.text}\n")
                        }
                    }
                }

                zip.putNextEntry(ZipEntry(fileName))
                zip.write(mdContent.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                count++
            }
        }
        return count
    }
}
