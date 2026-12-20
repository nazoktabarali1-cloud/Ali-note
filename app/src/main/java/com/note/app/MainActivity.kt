package com.note.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.note.app.audio.VoiceRecorderManager
import com.note.app.data.AppLanguage
import com.note.app.data.AppThemeMode
import com.note.app.data.NoteRepository
import com.note.app.data.PreferencesManager
import com.note.app.export.NoteExporter
import com.note.app.model.Note
import com.note.app.reminder.ReminderScheduler
import com.note.app.ui.i18n.stringsFor
import com.note.app.ui.screens.HomeScreen
import com.note.app.ui.screens.PinLockScreen
import com.note.app.ui.theme.NoteTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = PreferencesManager(this)
        val repository = NoteRepository(this)
        val reminderScheduler = ReminderScheduler(this)
        val voiceManager = VoiceRecorderManager(this)

        setContent {
            var language by remember { mutableStateOf(prefs.getLanguage()) }
            var themeMode by remember { mutableStateOf(prefs.getThemeMode()) }
            var notes by remember { mutableStateOf(repository.loadNotes()) }
            var isPinEnabled by remember { mutableStateOf(prefs.isPinEnabled()) }
            var isUnlocked by remember { mutableStateOf(!prefs.isPinEnabled()) }
            var isPinSetupOpen by remember { mutableStateOf(false) }
            var statusMessage by remember { mutableStateOf<String?>(null) }
            var pendingExportNotes by remember { mutableStateOf<List<Note>>(emptyList()) }

            val strings = remember(language) { stringsFor(language) }
            val isRtl = language == AppLanguage.FA
            val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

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
                    } catch (_: Exception) {
                        statusMessage = strings.exportSavedError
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
                    } catch (_: Exception) {
                        statusMessage = strings.exportSavedError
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
                    } catch (_: Exception) {
                        statusMessage = strings.backupSavedError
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
                    } catch (_: Exception) {
                        statusMessage = strings.restoreError
                    }
                }
            }

            NoteTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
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
                                strings = strings,
                                statusMessage = statusMessage,
                                onStatusMessageShown = { statusMessage = null },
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
                                },
                                onTogglePin = { noteId ->
                                    notes = repository.togglePin(notes, noteId)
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
                                        target.drawingPath?.let { path ->
                                            try { File(path).delete() } catch (_: Exception) {}
                                        }
                                        target.imagePaths.forEach { path ->
                                            try { File(path).delete() } catch (_: Exception) {}
                                        }
                                    }
                                    notes = repository.deletePermanently(notes, noteId)
                                },
                                onEmptyTrash = {
                                    notes.filter { it.isTrashed }.forEach { trashed ->
                                        reminderScheduler.cancel(trashed.id)
                                        voiceManager.deleteAudioFile(trashed.audioPath)
                                        trashed.drawingPath?.let { path ->
                                            try { File(path).delete() } catch (_: Exception) {}
                                        }
                                        trashed.imagePaths.forEach { path ->
                                            try { File(path).delete() } catch (_: Exception) {}
                                        }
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
                                onOpenPinSetup = {
                                    isPinSetupOpen = true
                                },
                                onDisablePin = {
                                    prefs.clearPin()
                                    isPinEnabled = false
                                    statusMessage = strings.pinDisabledMessage
                                }
                            )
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
