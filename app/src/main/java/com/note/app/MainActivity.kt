package com.note.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import com.note.app.audio.VoiceRecorderManager
import com.note.app.data.AppLanguage
import com.note.app.data.AppThemeMode
import com.note.app.data.NoteRepository
import com.note.app.data.PreferencesManager
import com.note.app.export.ExportMarkdownZipUtil
import com.note.app.export.NoteExporter
import com.note.app.model.Note
import com.note.app.reminder.ReminderScheduler
import com.note.app.sync.CloudSyncManager
import com.note.app.ui.i18n.stringsFor
import com.note.app.ui.screens.CloudSyncDialog
import com.note.app.ui.screens.HomeScreen
import com.note.app.ui.screens.PinLockScreen
import com.note.app.ui.theme.NoteTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private companion object {
        const val CRASH_PREFS = "app_crash_log"
        const val KEY_LAST_CRASH = "last_crash_trace"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ثبت خودکار خطای کرش برای نمایش در اجرای بعدی
        val crashPrefs = getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val trace = throwable.stackTraceToString().take(3500)
                crashPrefs.edit().putString(KEY_LAST_CRASH, trace).commit()
            } catch (_: Exception) {
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }

        enableEdgeToEdge()

        val prefs = PreferencesManager(this)
        val repository = NoteRepository(this)
        val reminderScheduler = ReminderScheduler(this)
        val voiceManager = VoiceRecorderManager(this)

        setContent {
            var crashLogText by remember { mutableStateOf(crashPrefs.getString(KEY_LAST_CRASH, null)) }
            var language by remember { mutableStateOf(prefs.getLanguage()) }
            var themeMode by remember { mutableStateOf(prefs.getThemeMode()) }
            var notes by remember { mutableStateOf(repository.loadNotes()) }
            var isPinEnabled by remember { mutableStateOf(prefs.isPinEnabled()) }
            var isUnlocked by remember { mutableStateOf(!prefs.isPinEnabled()) }
            var isPinSetupOpen by remember { mutableStateOf(false) }
            var statusMessage by remember { mutableStateOf<String?>(null) }
            var pendingExportNotes by remember { mutableStateOf<List<Note>>(emptyList()) }

            var isCloudSyncOpen by remember { mutableStateOf(false) }
            var isSyncing by remember { mutableStateOf(false) }
            var syncServerUrl by remember { mutableStateOf(prefs.getSyncServerUrl()) }
            var syncApiKey by remember { mutableStateOf(prefs.getSyncApiKey()) }
            var syncUserId by remember { mutableStateOf(prefs.getSyncUserId()) }
            var autoSyncEnabled by remember { mutableStateOf(prefs.isAutoSyncEnabled()) }
            var lastSyncAt by remember { mutableLongStateOf(prefs.getLastSyncAt()) }

            var isGridView by remember { mutableStateOf(prefs.isGridView()) }
            var fontScale by remember { mutableFloatStateOf(prefs.getFontScale()) }
            var autoLockMinutes by remember { mutableIntStateOf(prefs.getAutoLockMinutes()) }
            var lastBackgroundAt by remember { mutableLongStateOf(0L) }

            val strings = remember(language) { stringsFor(language) }
            val isRtl = language == AppLanguage.FA
            val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            // قفل خودکار برنامه هنگام بازگشت از پس‌زمینه
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, isPinEnabled, autoLockMinutes) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            lastBackgroundAt = System.currentTimeMillis()
                        }
                        Lifecycle.Event.ON_START -> {
                            if (isPinEnabled && autoLockMinutes > 0 && lastBackgroundAt > 0L) {
                                val elapsed = System.currentTimeMillis() - lastBackgroundAt
                                if (elapsed >= autoLockMinutes * 60L * 1000L) {
                                    isUnlocked = false
                                }
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            fun formatError(prefix: String, e: Throwable): String {
                val detail = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                return "$prefix (${e.javaClass.simpleName}: $detail)"
            }

            fun triggerAutoSyncIfEnabled(currentNotes: List<Note>) {
                if (!prefs.isAutoSyncEnabled()) return
                val snapshot = repository.exportNotesAsJson(currentNotes)
                lifecycleScope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) {
                            CloudSyncManager.pushNotes(
                                serverUrl = prefs.getSyncServerUrl(),
                                apiKey = prefs.getSyncApiKey(),
                                userId = prefs.getSyncUserId(),
                                notesJson = snapshot
                            )
                        }
                        if (result.success) {
                            val now = System.currentTimeMillis()
                            prefs.setLastSyncAt(now)
                            lastSyncAt = now
                        } else {
                            statusMessage = "Auto-Sync: ${result.message}"
                        }
                    } catch (e: Exception) {
                        statusMessage = formatError("Auto-Sync", e)
                    }
                }
            }

            // دریافت متن و لینک اشتراک‌گذاری‌شده از برنامه‌های دیگر (ACTION_SEND)
            LaunchedEffect(Unit) {
                if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                    val sharedTitle = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
                    if (sharedText.isNotEmpty() || sharedTitle.isNotEmpty()) {
                        val incoming = Note(
                            title = sharedTitle.ifBlank { if (isRtl) "متن اشتراک‌گذاری‌شده" else "Shared Note" },
                            content = sharedText
                        )
                        notes = repository.upsertNote(notes, incoming)
                        triggerAutoSyncIfEnabled(notes)
                        statusMessage = if (isRtl) "متن در یادداشت جدید ذخیره شد." else "Shared text saved as a new note."
                        intent.action = null
                    }
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ -> }

            val exportPdfLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/pdf")
            ) { uri ->
                if (uri != null) {
                    try {
                        contentResolver.openOutputStream(uri)?.use { stream ->
                            NoteExporter.writeNotesToPdf(
                                notes = pendingExportNotes.ifEmpty { notes },
                                outputStream = stream,
                                untitledLabel = strings.untitledNote
                            )
                        }
                        statusMessage = strings.exportSavedSuccess
                    } catch (e: Exception) {
                        statusMessage = formatError(strings.exportSavedError, e)
                    }
                }
            }

            val exportHtmlLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/html")
            ) { uri ->
                if (uri != null) {
                    try {
                        val html = NoteExporter.buildHtmlDocument(
                            notes = pendingExportNotes.ifEmpty { notes },
                            documentTitle = strings.appTitle,
                            untitledLabel = strings.untitledNote,
                            isRtl = isRtl
                        )
                        contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(html.toByteArray(Charsets.UTF_8))
                        }
                        statusMessage = strings.exportSavedSuccess
                    } catch (e: Exception) {
                        statusMessage = formatError(strings.exportSavedError, e)
                    }
                }
            }

            val exportZipLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/zip")
            ) { uri ->
                if (uri != null) {
                    try {
                        var count = 0
                        contentResolver.openOutputStream(uri)?.use { stream ->
                            count = ExportMarkdownZipUtil.writeNotesAsMarkdownZip(
                                notes = pendingExportNotes.ifEmpty { notes },
                                outputStream = stream,
                                untitledLabel = strings.untitledNote
                            )
                        }
                        statusMessage = if (isRtl) "$count فایل Markdown در ZIP ذخیره شد." else "Exported $count Markdown file(s) to ZIP."
                    } catch (e: Exception) {
                        statusMessage = formatError(strings.exportSavedError, e)
                    }
                }
            }

            val backupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    try {
                        val json = repository.exportNotesAsJson(notes)
                        contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                        statusMessage = strings.backupSavedSuccess
                    } catch (e: Exception) {
                        statusMessage = formatError(strings.backupSavedError, e)
                    }
                }
            }

            val restoreLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    try {
                        val raw = contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).readText()
                        }.orEmpty()
                        val result = repository.importNotesFromJson(notes, raw)
                        if (result != null) {
                            notes = result.first
                            notes.forEach { reminderScheduler.scheduleOrCancel(it) }
                            statusMessage = strings.restoreSuccess(result.second)
                        } else {
                            statusMessage = strings.restoreError
                        }
                    } catch (e: Exception) {
                        statusMessage = formatError(strings.restoreError, e)
                    }
                }
            }

            NoteTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    if (!crashLogText.isNullOrBlank()) {
                        val trace = crashLogText.orEmpty()
                        AlertDialog(
                            onDismissRequest = {
                                crashPrefs.edit().remove(KEY_LAST_CRASH).apply()
                                crashLogText = null
                            },
                            title = { Text(if (isRtl) "خطای ثبت‌شده برنامه" else "App Error Log") },
                            text = {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = trace,
                                        modifier = Modifier.verticalScroll(rememberScrollState())
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("ali_note_error", trace))
                                        statusMessage = if (isRtl) "متن خطا کپی شد." else "Error log copied."
                                    }
                                ) {
                                    Text(if (isRtl) "کپی خطا" else "Copy")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        crashPrefs.edit().remove(KEY_LAST_CRASH).apply()
                                        crashLogText = null
                                    }
                                ) {
                                    Text(if (isRtl) "بستن و پاک کردن" else "Dismiss")
                                }
                            }
                        )
                    }

                    when {
                        !isUnlocked -> {
                            PinLockScreen(
                                strings = strings,
                                isSetupMode = false,
                                onVerifyPin = { pin -> prefs.verifyPin(pin) },
                                onUnlockSuccess = { isUnlocked = true }
                            )
                        }

                        isPinSetupOpen -> {
                            PinLockScreen(
                                strings = strings,
                                isSetupMode = true,
                                onPinConfigured = { newPin ->
                                    prefs.setPin(newPin)
                                    isPinEnabled = true
                                    isPinSetupOpen = false
                                    statusMessage = strings.pinEnabledMessage
                                },
                                onCancelSetup = { isPinSetupOpen = false }
                            )
                        }

                        else -> {
                            HomeScreen(
                                notes = notes,
                                themeMode = themeMode,
                                isPinEnabled = isPinEnabled,
                                isGridView = isGridView,
                                fontScale = fontScale,
                                autoLockMinutes = autoLockMinutes,
                                strings = strings,
                                statusMessage = statusMessage,
                                onStatusMessageShown = { statusMessage = null },
                                onVerifyPin = { pin -> prefs.verifyPin(pin) },
                                onToggleLanguage = {
                                    val next = if (language == AppLanguage.FA) AppLanguage.EN else AppLanguage.FA
                                    language = next
                                    prefs.setLanguage(next)
                                },
                                onCycleTheme = {
                                    val next = when (themeMode) {
                                        AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
                                        AppThemeMode.LIGHT -> AppThemeMode.DARK
                                        AppThemeMode.DARK -> AppThemeMode.SYSTEM
                                    }
                                    themeMode = next
                                    prefs.setThemeMode(next)
                                },
                                onToggleGridView = {
                                    isGridView = !isGridView
                                    prefs.setGridView(isGridView)
                                },
                                onFontScaleChange = { newScale ->
                                    fontScale = newScale
                                    prefs.setFontScale(newScale)
                                },
                                onAutoLockMinutesChange = { mins ->
                                    autoLockMinutes = mins
                                    prefs.setAutoLockMinutes(mins)
                                    statusMessage = if (isRtl) "زمان قفل خودکار ذخیره شد." else "Auto-lock updated."
                                },
                                onSaveNote = { note ->
                                    if (note.reminderAt != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            this,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (!granted) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    notes = repository.upsertNote(notes, note)
                                    reminderScheduler.scheduleOrCancel(note)
                                    triggerAutoSyncIfEnabled(notes)
                                },
                                onTogglePin = { noteId ->
                                    notes = repository.togglePin(notes, noteId)
                                },
                                onToggleLock = { noteId ->
                                    if (!isPinEnabled) {
                                        statusMessage = if (isRtl) "ابتدا قفل امنیتی (PIN) را فعال کنید." else "Enable PIN lock first."
                                    } else {
                                        notes = repository.toggleLock(notes, noteId)
                                    }
                                },
                                onDuplicateNote = { noteId ->
                                    notes = repository.duplicateNote(notes, noteId)
                                    statusMessage = if (isRtl) "نسخه کپی یادداشت ساخته شد." else "Note duplicated."
                                },
                                onRenameTag = { oldTag, newTag ->
                                    notes = repository.renameTag(notes, oldTag, newTag)
                                },
                                onDeleteTag = { tag ->
                                    notes = repository.deleteTag(notes, tag)
                                },
                                onToggleChecklistItem = { noteId, itemId ->
                                    notes = repository.toggleChecklistItem(notes, noteId, itemId)
                                },
                                onRestoreVersion = { noteId, version ->
                                    notes = repository.restoreVersion(notes, noteId, version)
                                },
                                onArchiveNote = { noteId, archived ->
                                    notes = repository.setArchived(notes, noteId, archived)
                                },
                                onTrashNote = { noteId, trashed ->
                                    if (trashed) reminderScheduler.cancel(noteId)
                                    notes = repository.setTrashed(notes, noteId, trashed)
                                },
                                onDeleteForever = { noteId ->
                                    reminderScheduler.cancel(noteId)
                                    notes.firstOrNull { it.id == noteId }?.let { target ->
                                        voiceManager.deleteAudioFile(target.audioPath)
                                        target.drawingPath?.let { path -> try { File(path).delete() } catch (_: Exception) {} }
                                        target.imagePaths.forEach { path -> try { File(path).delete() } catch (_: Exception) {} }
                                    }
                                    notes = repository.deletePermanently(notes, noteId)
                                },
                                onEmptyTrash = {
                                    notes.filter { it.isTrashed }.forEach { trashed ->
                                        reminderScheduler.cancel(trashed.id)
                                        voiceManager.deleteAudioFile(trashed.audioPath)
                                        trashed.drawingPath?.let { path -> try { File(path).delete() } catch (_: Exception) {} }
                                        trashed.imagePaths.forEach { path -> try { File(path).delete() } catch (_: Exception) {} }
                                    }
                                    notes = repository.emptyTrash(notes)
                                },
                                onShareNote = { note ->
                                    val exported = repository.exportNotesAsText(listOf(note), strings.untitledNote)
                                    sharePlainText(
                                        subject = note.title.ifBlank { strings.untitledNote },
                                        content = exported,
                                        chooserTitle = strings.shareNote
                                    )
                                },
                                onShareMultipleNotes = { list ->
                                    val exported = repository.exportNotesAsText(list, strings.untitledNote)
                                    sharePlainText(
                                        subject = strings.appTitle,
                                        content = exported,
                                        chooserTitle = strings.shareNote
                                    )
                                },
                                onExportAllText = { targetNotes ->
                                    val exported = repository.exportNotesAsText(targetNotes, strings.untitledNote)
                                    sharePlainText(
                                        subject = strings.appTitle,
                                        content = exported,
                                        chooserTitle = strings.exportAsText
                                    )
                                },
                                onExportAllJson = { targetNotes ->
                                    val exported = repository.exportNotesAsJson(targetNotes)
                                    sharePlainText(
                                        subject = "${strings.appTitle}.json",
                                        content = exported,
                                        chooserTitle = strings.exportAsJson
                                    )
                                },
                                onExportPdf = { targetNotes ->
                                    pendingExportNotes = targetNotes
                                    exportPdfLauncher.launch("notes-export.pdf")
                                },
                                onExportHtml = { targetNotes ->
                                    pendingExportNotes = targetNotes
                                    exportHtmlLauncher.launch("notes-export.html")
                                },
                                onExportMarkdownZip = { targetNotes ->
                                    pendingExportNotes = targetNotes
                                    exportZipLauncher.launch("notes-markdown.zip")
                                },
                                onPrintNotes = { targetNotes ->
                                    NoteExporter.printNotes(
                                        context = this,
                                        notes = targetNotes,
                                        documentTitle = strings.appTitle,
                                        untitledLabel = strings.untitledNote,
                                        isRtl = isRtl
                                    )
                                },
                                onBackupToFile = {
                                    backupLauncher.launch("note-backup.json")
                                },
                                onRestoreFromFile = {
                                    restoreLauncher.launch(arrayOf("application/json", "text/*"))
                                },
                                onOpenCloudSync = {
                                    isCloudSyncOpen = true
                                },
                                onOpenPinSetup = {
                                    isPinSetupOpen = true
                                },
                                onDisablePin = {
                                    prefs.clearPin()
                                    isPinEnabled = false
                                    statusMessage = strings.pinDisabledMessage
                                }
                            )

                            if (isCloudSyncOpen) {
                                CloudSyncDialog(
                                    initialServerUrl = syncServerUrl,
                                    initialApiKey = syncApiKey,
                                    initialUserId = syncUserId,
                                    initialAutoSync = autoSyncEnabled,
                                    lastSyncAt = lastSyncAt,
                                    isSyncing = isSyncing,
                                    isRtl = isRtl,
                                    onDismiss = { isCloudSyncOpen = false },
                                    onAutoSyncChange = { enabled ->
                                        autoSyncEnabled = enabled
                                        prefs.setAutoSyncEnabled(enabled)
                                    },
                                    onSaveConfig = { url, apiKey, userId ->
                                        prefs.setSyncServerUrl(url)
                                        prefs.setSyncApiKey(apiKey)
                                        prefs.setSyncUserId(userId)
                                        syncServerUrl = prefs.getSyncServerUrl()
                                        syncApiKey = prefs.getSyncApiKey()
                                        syncUserId = prefs.getSyncUserId()
                                        isCloudSyncOpen = false
                                        statusMessage = if (isRtl) "تنظیمات سرور ذخیره شد." else "Server settings saved."
                                    },
                                    onPushToCloud = { url, apiKey, userId ->
                                        prefs.setSyncServerUrl(url)
                                        prefs.setSyncApiKey(apiKey)
                                        prefs.setSyncUserId(userId)
                                        syncServerUrl = prefs.getSyncServerUrl()
                                        syncApiKey = prefs.getSyncApiKey()
                                        syncUserId = prefs.getSyncUserId()

                                        val notesSnapshot = repository.exportNotesAsJson(notes)
                                        isSyncing = true
                                        lifecycleScope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    CloudSyncManager.pushNotes(
                                                        serverUrl = syncServerUrl,
                                                        apiKey = syncApiKey,
                                                        userId = syncUserId,
                                                        notesJson = notesSnapshot
                                                    )
                                                }
                                                isSyncing = false
                                                if (result.success) {
                                                    val now = System.currentTimeMillis()
                                                    prefs.setLastSyncAt(now)
                                                    lastSyncAt = now
                                                    isCloudSyncOpen = false
                                                }
                                                statusMessage = result.message
                                            } catch (e: Exception) {
                                                isSyncing = false
                                                statusMessage = formatError("Push Error", e)
                                            }
                                        }
                                    },
                                    onPullFromCloud = { url, apiKey, userId ->
                                        prefs.setSyncServerUrl(url)
                                        prefs.setSyncApiKey(apiKey)
                                        prefs.setSyncUserId(userId)
                                        syncServerUrl = prefs.getSyncServerUrl()
                                        syncApiKey = prefs.getSyncApiKey()
                                        syncUserId = prefs.getSyncUserId()

                                        isSyncing = true
                                        lifecycleScope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    CloudSyncManager.pullNotes(
                                                        serverUrl = syncServerUrl,
                                                        apiKey = syncApiKey,
                                                        userId = syncUserId
                                                    )
                                                }
                                                isSyncing = false
                                                if (result.success && !result.remoteNotesJson.isNullOrBlank()) {
                                                    val merged = repository.importNotesFromJson(notes, result.remoteNotesJson)
                                                    if (merged != null) {
                                                        notes = merged.first
                                                        notes.forEach { reminderScheduler.scheduleOrCancel(it) }
                                                        val now = System.currentTimeMillis()
                                                        prefs.setLastSyncAt(now)
                                                        lastSyncAt = now
                                                        isCloudSyncOpen = false
                                                        statusMessage = strings.restoreSuccess(merged.second)
                                                    } else {
                                                        statusMessage = strings.restoreError
                                                    }
                                                } else {
                                                    statusMessage = result.message
                                                }
                                            } catch (e: Exception) {
                                                isSyncing = false
                                                statusMessage = formatError("Pull Error", e)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun sharePlainText(subject: String, content: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
