package com.note.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.note.app.model.Note

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleOrCancel(note: Note) {
        val triggerAt = note.reminderAt
        if (triggerAt == null || triggerAt <= System.currentTimeMillis()) {
            cancel(note.id)
            return
        }

        val pendingIntent = buildPendingIntent(
            noteId = note.id,
            title = note.title,
            content = note.content
        )

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }

    fun cancel(noteId: String) {
        val pendingIntent = buildPendingIntent(
            noteId = noteId,
            title = "",
            content = ""
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(
        noteId: String,
        title: String,
        content: String
    ): PendingIntent {
        val intent = Intent(context, NoteReminderReceiver::class.java).apply {
            putExtra(NoteReminderReceiver.EXTRA_NOTE_ID, noteId)
            putExtra(NoteReminderReceiver.EXTRA_NOTE_TITLE, title)
            putExtra(NoteReminderReceiver.EXTRA_NOTE_CONTENT, content)
        }
        return PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
