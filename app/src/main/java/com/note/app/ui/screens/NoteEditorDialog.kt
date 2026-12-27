package com.note.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.note.app.audio.VoiceRecorderManager
import com.note.app.data.AppThemeMode
import com.note.app.model.ChecklistItem
import com.note.app.model.Note
import com.note.app.model.NoteCategory
import com.note.app.model.NoteColor
import com.note.app.model.NoteVersion
import com.note.app.ui.components.MarkdownText
import com.note.app.ui.i18n.AppStrings
import com.note.app.util.QuickNoteUtils
import com.note.app.util.SmartQuickParser
import com.note.app.util.SpeechToTextHelper
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun NoteEditorDialog(
    initialNote: Note?,
    themeMode: AppThemeMode,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (Note) -> Unit,
    onRestoreVersion: (String, NoteVersion) -> Unit
) {
    val context = LocalContext.current
    val voiceManager = remember(context) { VoiceRecorderManager(context) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var title by remember(initialNote) { mutableStateOf(initialNote?.title ?: "") }
    var contentValue by remember(initialNote) {
        val text = initialNote?.content ?: ""
        mutableStateOf(TextFieldValue(text = text, selection = TextRange(text.length)))
    }
    val content: String get() = contentValue.text

    val undoStack = remember(initialNote) { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember(initialNote) { mutableStateListOf<TextFieldValue>() }

    fun updateContentValue(newValue: TextFieldValue) {
        if (newValue.text != contentValue.text) {
            undoStack.add(contentValue)
            if (undoStack.size > 30) undoStack.removeAt(0)
            redoStack.clear()
        }
        contentValue = newValue
    }

    fun updateContentText(newText: String) {
        updateContentValue(TextFieldValue(text = newText, selection = TextRange(newText.length)))
    }

    fun wrapSelection(prefix: String, suffix: String = prefix, placeholder: String = "text") {
        val raw = contentValue.text
        val sel = contentValue.selection
        val start = sel.min.coerceIn(0, raw.length)
        val end = sel.max.coerceIn(0, raw.length)
        val selected = if (start < end) raw.substring(start, end) else placeholder
        val replacement = "$prefix$selected$suffix"
        val updated = raw.substring(0, start) + replacement + raw.substring(end)
        val newStart = start + prefix.length
        val newEnd = newStart + selected.length
        updateContentValue(TextFieldValue(text = updated, selection = TextRange(newStart, newEnd)))
    }

    fun insertAtCursor(snippet: String) {
        val raw = contentValue.text
        val sel = contentValue.selection
        val start = sel.min.coerceIn(0, raw.length)
        val end = sel.max.coerceIn(0, raw.length)
        val updated = raw.substring(0, start) + snippet + raw.substring(end)
        val cursor = start + snippet.length
        updateContentValue(TextFieldValue(text = updated, selection = TextRange(cursor)))
    }

    var tagsInput by remember(initialNote) { mutableStateOf(initialNote?.tags?.joinToString(", ") ?: "") }
    var category by remember(initialNote) { mutableStateOf(initialNote?.category ?: NoteCategory.GENERAL) }
    var selectedColor by remember(initialNote) { mutableStateOf(initialNote?.color ?: NoteColor.DEFAULT) }
    var isPinned by remember(initialNote) { mutableStateOf(initialNote?.isPinned ?: false) }
    var reminderAt by remember(initialNote) { mutableStateOf(initialNote?.reminderAt) }
    var audioPath by remember(initialNote) { mutableStateOf(initialNote?.audioPath) }
    var drawingPath by remember(initialNote) { mutableStateOf(initialNote?.drawingPath) }
    val imagePaths = remember(initialNote) {
        mutableStateListOf<String>().apply {
            initialNote?.imagePaths?.let { addAll(it) }
        }
    }
    var showDrawingDialog by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var audioError by remember { mutableStateOf<String?>(null) }

    var newChecklistText by remember { mutableStateOf("") }
    val checklist = remember(initialNote) {
        mutableStateListOf<ChecklistItem>().apply {
            initialNote?.checklist?.let { addAll(it) }
        }
    }
    var showError by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var isPreviewMode by remember { mutableStateOf(false) }
    var isFocusMode by remember { mutableStateOf(false) }

    var showSearchReplaceDialog by remember { mutableStateOf(false) }
    var showChecklistImporterDialog by remember { mutableStateOf(false) }
    var showTextCaseDialog by remember { mutableStateOf(false) }
    var editorNotice by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = SpeechToTextHelper.extractText(result.data)
            if (!spoken.isNullOrBlank()) {
                val spacer = if (contentValue.text.isEmpty() || contentValue.text.endsWith(" ") || contentValue.text.endsWith("\n")) "" else " "
                insertAtCursor(spacer + spoken)
                showError = false
                editorNotice = if (isRtl) "گفتار به متن تبدیل شد." else "Speech inserted."
            }
        }
    }

    val drawingBitmap = remember(drawingPath) {
        drawingPath?.let { path ->
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(path)?.asImageBitmap() else null
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyImageToInternalStorage(context, uri)
            if (savedPath != null) {
                imagePaths.add(savedPath)
                showError = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.releaseAll()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            audioError = null
            val started = voiceManager.startRecording()
            if (started != null) {
                isRecording = true
                isPlaying = false
                showError = false
            } else {
                audioError = strings.audioRecordError
            }
        } else {
            audioError = strings.micPermissionDenied
        }
    }

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    val metrics = remember(content) { QuickNoteUtils.analyzeText(content) }
    val parsedHints = remember(content) { SmartQuickParser.parse(content) }

    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val surfaceColor = Color(if (isDark) selectedColor.darkHex else selectedColor.lightHex)

    Dialog(
        onDismissRequest = {
            voiceManager.releaseAll()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = if (isFocusMode) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            },
            shape = if (isFocusMode) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp),
            color = surfaceColor,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialNote == null) strings.addNote else strings.editNote,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { isPreviewMode = !isPreviewMode }) {
                            Icon(
                                imageVector = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                                contentDescription = if (isPreviewMode) strings.writeMode else strings.previewMarkdown,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { isFocusMode = !isFocusMode }) {
                            Icon(
                                imageVector = if (isFocusMode) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                                contentDescription = if (isFocusMode) strings.exitFocusMode else strings.focusMode,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (initialNote != null && initialNote.versions.isNotEmpty()) {
                            IconButton(onClick = { showHistoryDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = strings.historyLabel,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (!isFocusMode && initialNote == null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.templatesLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = strings.templateMeeting
                                updateContentText("## ${strings.templateMeeting}\n- تاریخ و ساعت:\n- شرکت‌کنندگان:\n- موضوعات:\n- تصمیمات:")
                                category = NoteCategory.WORK
                                tagsInput = "جلسه, کار"
                            },
                            label = { Text(strings.templateMeeting) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = strings.templateProject
                                updateContentText("## ${strings.templateProject}\n- هدف:\n- مراحل اجرا:\n- مهلت تحویل:")
                                category = NoteCategory.WORK
                                tagsInput = "پروژه"
                            },
                            label = { Text(strings.templateProject) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = strings.templateShopping
                                category = NoteCategory.PERSONAL
                                tagsInput = "خرید"
                                if (checklist.isEmpty()) {
                                    checklist.add(ChecklistItem(text = "نان"))
                                    checklist.add(ChecklistItem(text = "میوه"))
                                }
                            },
                            label = { Text(strings.templateShopping) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = strings.templateDaily
                                updateContentText("## ${strings.templateDaily}\n- ۳ اولویت امروز:\n- یادداشت مهم:\n- جمع‌بندی شب:")
                                category = NoteCategory.PERSONAL
                                tagsInput = "روزانه"
                            },
                            label = { Text(strings.templateDaily) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (showError) showError = false
                    },
                    label = { Text(strings.titleHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (!isPreviewMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = undoStack.isNotEmpty(),
                            onClick = {
                                redoStack.add(contentValue)
                                contentValue = undoStack.removeAt(undoStack.lastIndex)
                            }
                        ) { Text(if (isRtl) "برگشت" else "Undo") }

                        TextButton(
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                undoStack.add(contentValue)
                                contentValue = redoStack.removeAt(redoStack.lastIndex)
                            }
                        ) { Text(if (isRtl) "تکرار" else "Redo") }

                        IconButton(
                            onClick = {
                                try {
                                    speechLauncher.launch(SpeechToTextHelper.buildIntent(isRtl))
                                } catch (_: Exception) {
                                    editorNotice = if (isRtl) {
                                        "سرویس تبدیل گفتار به متن روی این گوشی فعال نیست."
                                    } else {
                                        "Speech recognition is not available on this device."
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RecordVoiceOver,
                                contentDescription = if (isRtl) "تبدیل صدا به متن" else "Voice to Text",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(onClick = { wrapSelection("**", "**", "bold") }) {
                            Icon(Icons.Outlined.FormatBold, contentDescription = "Bold")
                        }
                        IconButton(onClick = { wrapSelection("*", "*", "italic") }) {
                            Icon(Icons.Outlined.FormatItalic, contentDescription = "Italic")
                        }
                        IconButton(
                            onClick = {
                                val raw = contentValue.text
                                val pos = contentValue.selection.min.coerceIn(0, raw.length)
                                val prefix = if (pos == 0 || raw[pos - 1] == '\n') "- " else "\n- "
                                insertAtCursor(prefix)
                            }
                        ) {
                            Icon(Icons.Outlined.FormatListBulleted, contentDescription = "List")
                        }
                        IconButton(onClick = { wrapSelection("\n```\n", "\n```\n", "code") }) {
                            Icon(Icons.Outlined.Code, contentDescription = "Code block")
                        }
                        TextButton(
                            onClick = {
                                val raw = contentValue.text
                                val pos = contentValue.selection.min.coerceIn(0, raw.length)
                                val prefix = if (pos == 0 || raw[pos - 1] == '\n') "## " else "\n## "
                                insertAtCursor(prefix)
                            }
                        ) {
                            Text("H2")
                        }
                        IconButton(onClick = { showSearchReplaceDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.FindReplace,
                                contentDescription = if (isRtl) "جستجو و جایگزینی" else "Find & Replace",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { showTextCaseDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.TextFields,
                                contentDescription = if (isRtl) "تبدیل و مرتب‌سازی متن" else "Text Transformers",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { showChecklistImporterDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Checklist,
                                contentDescription = if (isRtl) "تبدیل متن به چک‌لیست" else "Import Checklist",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                val existingTags = tagsInput
                                    .split(",", "،")
                                    .map { it.trim().removePrefix("#") }
                                    .filter { it.isNotEmpty() }
                                val mergedTags = (existingTags + parsedHints.hashtags).distinct()
                                if (parsedHints.hashtags.isNotEmpty()) {
                                    tagsInput = mergedTags.joinToString(", ")
                                }
                                var addedTodos = 0
                                parsedHints.todoLines.forEach { todo ->
                                    if (checklist.none { it.text == todo }) {
                                        checklist.add(ChecklistItem(text = todo))
                                        addedTodos++
                                    }
                                }
                                editorNotice = if (isRtl) {
                                    "استخراج هوشمند: ${parsedHints.hashtags.size} برچسب، $addedTodos کار، ${metrics.links.size} لینک، ${parsedHints.emails.size} ایمیل."
                                } else {
                                    "Parsed: ${parsedHints.hashtags.size} tag(s), $addedTodos task(s), ${metrics.links.size} link(s), ${parsedHints.emails.size} email(s)."
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = if (isRtl) "استخراج هوشمند هشتگ و کارها" else "Smart Parse",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = contentValue,
                        onValueChange = {
                            updateContentValue(it)
                            if (showError) showError = false
                        },
                        label = { Text(strings.contentHint) },
                        minLines = if (isFocusMode) 14 else 5,
                        maxLines = if (isFocusMode) 30 else 12,
                        supportingText = {
                            val infoText = if (isRtl) {
                                "${metrics.words} کلمه • ${metrics.chars} کاراکتر • ${metrics.lines} خط • ~${metrics.readingMinutes} دقیقه مطالعه"
                            } else {
                                "${metrics.words} words • ${metrics.chars} chars • ${metrics.lines} lines • ~${metrics.readingMinutes} min read"
                            }
                            Text(infoText)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    editorNotice?.let { notice ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ) {
                        Box(modifier = Modifier.padding(14.dp)) {
                            MarkdownText(markdown = content.ifBlank { strings.contentHint })
                        }
                    }
                }

                if (!isFocusMode) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isRtl) "تصاویر پیوست‌شده" else "Attached Images",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = { imagePickerLauncher.launch("image/*") }) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRtl) "افزودن عکس از گالری" else "Add image from gallery")
                    }

                    if (imagePaths.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            imagePaths.toList().forEach { path ->
                                val bitmap = remember(path) {
                                    decodeSampledBitmap(path, 360)?.asImageBitmap()
                                }
                                if (bitmap != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(112.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                RoundedCornerShape(12.dp)
                                            )
                                    ) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(26.dp)
                                                .clickable {
                                                    imagePaths.remove(path)
                                                    try { File(path).delete() } catch (_: Exception) {}
                                                },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = strings.delete,
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (isRtl) "نقاشی و دست‌نویس" else "Drawing & Handwriting",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { showDrawingDialog = true }) {
                            Icon(Icons.Outlined.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (drawingPath == null) {
                                    if (isRtl) "رسم نقاشی جدید" else "New drawing"
                                } else {
                                    if (isRtl) "رسم مجدد" else "Replace drawing"
                                }
                            )
                        }
                        if (drawingPath != null) {
                            IconButton(
                                onClick = {
                                    drawingPath?.let { path ->
                                        try { File(path).delete() } catch (_: Exception) {}
                                    }
                                    drawingPath = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    if (drawingBitmap != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Image(
                            bitmap = drawingBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .background(Color.White)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = strings.voiceNoteLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isRecording) {
                            OutlinedButton(
                                onClick = {
                                    audioError = null
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val started = voiceManager.startRecording()
                                        if (started != null) {
                                            isRecording = true
                                            isPlaying = false
                                            showError = false
                                        } else {
                                            audioError = strings.audioRecordError
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.recordAudio)
                            }
                        } else {
                            Button(
                                onClick = {
                                    val savedPath = voiceManager.stopRecording()
                                    isRecording = false
                                    if (savedPath != null) {
                                        if (!audioPath.isNullOrBlank() && audioPath != savedPath) {
                                            voiceManager.deleteAudioFile(audioPath)
                                        }
                                        audioPath = savedPath
                                        showError = false
                                    } else {
                                        audioError = strings.audioRecordError
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.stopRecording)
                            }
                        }

                        audioPath?.let { path ->
                            if (!isRecording) {
                                OutlinedButton(
                                    onClick = {
                                        isPlaying = voiceManager.togglePlayback(path) {
                                            isPlaying = false
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isPlaying) strings.stopAudio else strings.playAudio)
                                }
                                IconButton(
                                    onClick = {
                                        voiceManager.deleteAudioFile(path)
                                        audioPath = null
                                        isPlaying = false
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = strings.removeAudio,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    if (!audioError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = audioError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = strings.colorLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NoteColor.entries.forEach { colorItem ->
                            val dotColor = Color(if (isDark) colorItem.darkHex else colorItem.lightHex)
                            val isSelected = selectedColor == colorItem
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = colorItem }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text(strings.tagsLabel) },
                        placeholder = { Text(strings.tagsHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.checklistLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { showChecklistImporterDialog = true }) {
                            Text(if (isRtl) "افزودن گروهی از متن" else "Bulk import")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newChecklistText,
                            onValueChange = { newChecklistText = it },
                            placeholder = { Text(strings.checklistItemHint) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.padding(4.dp))
                        IconButton(
                            onClick = {
                                val trimmed = newChecklistText.trim()
                                if (trimmed.isNotEmpty()) {
                                    checklist.add(ChecklistItem(text = trimmed))
                                    newChecklistText = ""
                                    showError = false
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = strings.addChecklistItem,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    checklist.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isChecked,
                                onCheckedChange = { checked ->
                                    checklist[index] = item.copy(isChecked = checked)
                                }
                            )
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (item.isChecked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { checklist.removeAt(index) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.delete,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = strings.categoryLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NoteCategory.entries.forEach { item ->
                            FilterChip(
                                selected = category == item,
                                onClick = { category = item },
                                label = { Text(strings.categoryName(item)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = strings.reminderLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = reminderAt == null,
                            onClick = { reminderAt = null },
                            label = { Text(strings.reminderNone) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                reminderAt = System.currentTimeMillis() + 60L * 60L * 1000L
                            },
                            label = { Text(strings.reminderIn1Hour) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_YEAR, 1)
                                    set(Calendar.HOUR_OF_DAY, 9)
                                    set(Calendar.MINUTE, 0)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                reminderAt = cal.timeInMillis
                            },
                            label = { Text(strings.reminderTomorrowMorning) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                reminderAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                            },
                            label = { Text(strings.reminderTomorrowSameTime) }
                        )
                    }

                    reminderAt?.let { scheduled ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.reminderScheduledPrefix,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = dateFormatter.format(Date(scheduled)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.pinNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = isPinned,
                            onCheckedChange = { isPinned = it }
                        )
                    }
                }

                if (showError) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.emptyFieldError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            voiceManager.releaseAll()
                            onDismiss()
                        }
                    ) {
                        Text(strings.cancel)
                    }
                    Spacer(modifier = Modifier.padding(4.dp))
                    Button(
                        onClick = {
                            if (isRecording) {
                                val savedPath = voiceManager.stopRecording()
                                isRecording = false
                                if (savedPath != null) audioPath = savedPath
                            }
                            voiceManager.stopPlayback()
                            isPlaying = false

                            val trimmedTitle = title.trim()
                            val trimmedContent = content.trim()
                            val pendingItem = newChecklistText.trim()
                            val finalChecklist = checklist.toMutableList().apply {
                                if (pendingItem.isNotEmpty()) {
                                    add(ChecklistItem(text = pendingItem))
                                }
                            }
                            if (
                                trimmedTitle.isEmpty() &&
                                trimmedContent.isEmpty() &&
                                finalChecklist.isEmpty() &&
                                audioPath.isNullOrBlank() &&
                                drawingPath.isNullOrBlank() &&
                                imagePaths.isEmpty()
                            ) {
                                showError = true
                            } else {
                                val parsedTags = tagsInput
                                    .split(",", "،")
                                    .map { it.trim().removePrefix("#") }
                                    .filter { it.isNotEmpty() }
                                    .distinct()

                                val note = (initialNote ?: Note(title = "", content = "")).copy(
                                    title = trimmedTitle,
                                    content = trimmedContent,
                                    category = category,
                                    color = selectedColor,
                                    tags = parsedTags,
                                    checklist = finalChecklist,
                                    audioPath = audioPath,
                                    drawingPath = drawingPath,
                                    imagePaths = imagePaths.toList(),
                                    isPinned = isPinned,
                                    reminderAt = reminderAt,
                                    updatedAt = System.currentTimeMillis()
                                )
                                onSave(note)
                            }
                        }
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }

    if (showSearchReplaceDialog) {
        SearchReplaceDialog(
            sourceText = content,
            isRtl = isRtl,
            onApply = { updated, count ->
                updateContentText(updated)
                editorNotice = if (isRtl) "$count مورد جایگزین شد." else "Replaced $count occurrence(s)."
            },
            onDismiss = { showSearchReplaceDialog = false }
        )
    }

    if (showChecklistImporterDialog) {
        ChecklistImporterDialog(
            isRtl = isRtl,
            onImportItems = { items ->
                checklist.addAll(items)
                showError = false
                editorNotice = if (isRtl) "${items.size} مورد به چک‌لیست اضافه شد." else "Added ${items.size} checklist item(s)."
            },
            onDismiss = { showChecklistImporterDialog = false }
        )
    }

    if (showTextCaseDialog) {
        TextCaseConverterDialog(
            sourceText = content,
            isRtl = isRtl,
            onApply = { updated ->
                updateContentText(updated)
                editorNotice = if (isRtl) "تغییر متن اعمال شد." else "Text transform applied."
            },
            onDismiss = { showTextCaseDialog = false }
        )
    }

    if (showDrawingDialog) {
        DrawingCanvasDialog(
            title = if (isRtl) "بوم نقاشی" else "Drawing Canvas",
            saveLabel = strings.save,
            clearLabel = if (isRtl) "پاک کردن" else "Clear",
            eraserLabel = if (isRtl) "پاک‌کن" else "Eraser",
            penLabel = if (isRtl) "قلم" else "Pen",
            onDismiss = { showDrawingDialog = false },
            onSaveDrawing = { savedPath ->
                if (!drawingPath.isNullOrBlank() && drawingPath != savedPath) {
                    try { File(drawingPath!!).delete() } catch (_: Exception) {}
                }
                drawingPath = savedPath
                showError = false
                showDrawingDialog = false
            }
        )
    }

    if (showHistoryDialog && initialNote != null) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text(strings.historyLabel) },
            text = {
                if (initialNote.versions.isEmpty()) {
                    Text(strings.historyEmpty)
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        initialNote.versions.forEach { version ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = dateFormatter.format(Date(version.savedAt)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = version.title.ifBlank { strings.untitledNote },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (version.content.isNotBlank()) {
                                        Text(
                                            text = version.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onRestoreVersion(initialNote.id, version)
                                            showHistoryDialog = false
                                            onDismiss()
                                        }
                                    ) {
                                        Text(strings.restoreVersion)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

private fun copyImageToInternalStorage(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "note_images").apply {
            if (!exists()) mkdirs()
        }
        val outputFile = File(dir, "img_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outputFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        if (outputFile.exists() && outputFile.length() > 0L) {
            outputFile.absolutePath
        } else {
            outputFile.delete()
            null
        }
    } catch (_: Exception) {
        null
    }
}

private fun decodeSampledBitmap(path: String, reqSize: Int): android.graphics.Bitmap? {
    return try {
        val file = File(path)
        if (!file.exists()) return null
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(path, options)
        var inSampleSize = 1
        while (options.outHeight / inSampleSize > reqSize || options.outWidth / inSampleSize > reqSize) {
            inSampleSize *= 2
        }
        BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        )
    } catch (_: Exception) {
        null
    }
}
