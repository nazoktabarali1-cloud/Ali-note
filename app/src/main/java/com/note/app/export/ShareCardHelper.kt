package com.note.app.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.note.app.model.Note

object ShareCardHelper {
    fun shareNoteAsImage(
        context: Context,
        note: Note,
        untitledLabel: String,
        isDark: Boolean,
        chooserTitle: String
    ): Boolean {
        val file = ShareAsImageGenerator.renderNoteCardToPng(
            context = context,
            note = note,
            untitledLabel = untitledLabel,
            isDark = isDark
        ) ?: return false

        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, note.title.ifBlank { untitledLabel })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        } catch (_: Exception) {
            false
        }
    }
}
