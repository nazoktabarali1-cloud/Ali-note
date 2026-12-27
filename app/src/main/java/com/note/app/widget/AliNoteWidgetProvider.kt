package com.note.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.note.app.MainActivity
import com.note.app.R
import com.note.app.data.NoteRepository

class AliNoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val repo = NoteRepository(context)
        val notes = repo.loadNotes().filter { !it.isTrashed && !it.isArchived }
        val target = notes.firstOrNull { it.isPinned } ?: notes.maxByOrNull { it.updatedAt }

        val title = when {
            target == null -> "ali note"
            target.isLocked -> "🔒 ${target.title.ifBlank { "یادداشت قفل‌شده" }}"
            else -> target.title.ifBlank { "بدون عنوان" }
        }
        val body = when {
            target == null -> "برای ثبت اولین یادداشت ضربه بزنید."
            target.isLocked -> "محتوای این یادداشت قفل است."
            else -> target.content.ifBlank { "چک‌لیست یا پیوست دارد." }
        }

        val openIntent = Intent(context, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickNewIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_QUICK_NEW_NOTE
        }
        val quickNewPending = PendingIntent.getActivity(
            context,
            1,
            quickNewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_ali_note).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_content, body)
                setOnClickPendingIntent(R.id.widget_root, openPending)
                setOnClickPendingIntent(R.id.widget_new_btn, quickNewPending)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    companion object {
        const val ACTION_QUICK_NEW_NOTE = "com.note.app.ACTION_QUICK_NEW_NOTE"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, AliNoteWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                val intent = Intent(context, AliNoteWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
