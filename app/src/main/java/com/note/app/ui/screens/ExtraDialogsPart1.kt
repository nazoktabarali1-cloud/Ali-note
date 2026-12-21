package com.note.app.ui.screens

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.note.app.model.ChecklistItem
import com.note.app.model.Note
import com.note.app.model.NoteCategory
import com.note.app.model.NoteColor
import kotlinx.coroutines.delay
import java.io.File
import java.util.Calendar

@Composable
fun StatsDialog(
    notes: List<Note>,
    isRtl: Boolean,
    onDismiss: () -> Unit
) {
    val stats = remember(notes) {
        val active = notes.count { !it.isArchived && !it.isTrashed }
        val archived = notes.count { it.isArchived && !it.isTrashed }
        val trashed = notes.count { it.isTrashed }
        val pinned = notes.count { it.isPinned && !it.isTrashed }
        val locked = notes.count { it.isLocked && !it.isTrashed }
        val totalWords = notes.filter { !it.isTrashed }.sumOf { note ->
            note.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        }
        val allChecks = notes.filter { !it.isTrashed }.flatMap { it.checklist }
        val doneChecks = allChecks.count { it.isChecked }
        val checkProgress = if (allChecks.isEmpty()) 0f else doneChecks.toFloat() / allChecks.size

        var mediaBytes = 0L
        notes.forEach { note ->
            note.audioPath?.let { path -> val f = File(path); if (f.exists()) mediaBytes += f.length() }
            note.drawingPath?.let { path -> val f = File(path); if (f.exists()) mediaBytes += f.length() }
            note.imagePaths.forEach { path -> val f = File(path); if (f.exists()) mediaBytes += f.length() }
        }
        StatsData(notes.size, active, archived, trashed, pinned, locked, totalWords, doneChecks, allChecks.size, checkProgress, mediaBytes / (1024.0 * 1024.0))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = if (isRtl) "آمار یادداشت‌ها" else "Notes Statistics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(if (isRtl) "کل یادداشت‌ها" else "Total", stats.total.toString(), Modifier.weight(1f))
                    StatTile(if (isRtl) "فعال" else "Active", stats.active.toString(), Modifier.weight(1f))
                    StatTile(if (isRtl) "آرشیو" else "Archived", stats.archived.toString(), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(if (isRtl) "سنجاق‌شده" else "Pinned", stats.pinned.toString(), Modifier.weight(1f))
                    StatTile(if (isRtl) "قفل‌شده" else "Locked", stats.locked.toString(), Modifier.weight(1f))
                    StatTile(if (isRtl) "سطل زباله" else "Trash", stats.trashed.toString(), Modifier.weight(1f))
                }
                StatTile(if (isRtl) "مجموع کلمات" else "Total Words", stats.totalWords.toString(), Modifier.fillMaxWidth())
                if (stats.totalChecks > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isRtl) "پیشرفت چک‌لیست‌ها" else "Checklist Progress", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${stats.doneChecks}/${stats.totalChecks}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(progress = { stats.checkProgress }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    }
                }
                Text(
                    text = if (isRtl) "حجم فایل‌های صوتی و تصویری: %.2f مگابایت".format(stats.mediaMb) else "Media storage used: %.2f MB".format(stats.mediaMb),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "بستن" else "Close") }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.06f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class StatsData(
    val total: Int, val active: Int, val archived: Int, val trashed: Int,
    val pinned: Int, val locked: Int, val totalWords: Int, val doneChecks: Int,
    val totalChecks: Int, val checkProgress: Float, val mediaMb: Double
)

@Composable
fun LockedNotePromptDialog(
    isRtl: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                Text(if (isRtl) "یادداشت محافظت‌شده" else "Locked Note", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (isRtl) "برای مشاهده یا ویرایش این یادداشت رمز ۴ رقمی را وارد کن." else "Enter your 4-digit PIN to open this note.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) { pinInput = it; showError = false } },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text(if (isRtl) "رمز ۴ رقمی" else "4-digit PIN") },
                    isError = showError,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) Text(if (isRtl) "رمز واردشده اشتباه است." else "Incorrect PIN.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "انصراف" else "Cancel") }
                    Button(onClick = { if (onVerifyPin(pinInput)) onUnlocked() else { showError = true; pinInput = "" } }) {
                        Text(if (isRtl) "باز کردن" else "Unlock")
                    }
                }
            }
        }
    }
}

@Composable
fun PomodoroTimerDialog(isRtl: Boolean, onDismiss: () -> Unit) {
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) { delay(1000L); remainingSeconds-- }
        else if (remainingSeconds == 0) { isRunning = false }
    }

    val formattedTime = "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60)

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(if (isRtl) "تایمر تمرکز (Pomodoro)" else "Focus Timer (Pomodoro)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(25, 5, 15).forEach { preset ->
                        FilterChip(
                            selected = selectedMinutes == preset,
                            onClick = { selectedMinutes = preset; remainingSeconds = preset * 60; isRunning = false },
                            label = { Text(if (isRtl) "$preset دقیقه" else "${preset}m") }
                        )
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(formattedTime, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = if (remainingSeconds == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { if (remainingSeconds == 0) remainingSeconds = selectedMinutes * 60; isRunning = !isRunning }, modifier = Modifier.weight(1f)) {
                        Text(if (isRunning) (if (isRtl) "توقف" else "Pause") else (if (isRtl) "شروع" else "Start"))
                    }
                    OutlinedButton(onClick = { isRunning = false; remainingSeconds = selectedMinutes * 60 }, modifier = Modifier.weight(1f)) {
                        Text(if (isRtl) "ریست" else "Reset")
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) { Text(if (isRtl) "بستن" else "Close") }
            }
        }
    }
}

enum class NoteDateFilter { ALL, TODAY, LAST_7_DAYS, LAST_30_DAYS, WITH_REMINDER }

fun applyDateFilter(notes: List<Note>, filter: NoteDateFilter): List<Note> {
    if (filter == NoteDateFilter.ALL) return notes
    val now = System.currentTimeMillis()
    val startOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return when (filter) {
        NoteDateFilter.ALL -> notes
        NoteDateFilter.TODAY -> notes.filter { it.updatedAt >= startOfToday }
        NoteDateFilter.LAST_7_DAYS -> notes.filter { it.updatedAt >= now - 7L * 24 * 60 * 60 * 1000 }
        NoteDateFilter.LAST_30_DAYS -> notes.filter { it.updatedAt >= now - 30L * 24 * 60 * 60 * 1000 }
        NoteDateFilter.WITH_REMINDER -> notes.filter { it.reminderAt != null }
    }
}

@Composable
fun DateFilterDialog(
    selectedFilter: NoteDateFilter,
    isRtl: Boolean,
    onSelectFilter: (NoteDateFilter) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isRtl) "فیلتر زمانی یادداشت‌ها" else "Filter Notes by Date", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
                NoteDateFilter.entries.forEach { option ->
                    val label = when (option) {
                        NoteDateFilter.ALL -> if (isRtl) "همه زمان‌ها" else "All time"
                        NoteDateFilter.TODAY -> if (isRtl) "امروز" else "Today"
                        NoteDateFilter.LAST_7_DAYS -> if (isRtl) "۷ روز گذشته" else "Last 7 days"
                        NoteDateFilter.LAST_30_DAYS -> if (isRtl) "۳۰ روز گذشته" else "Last 30 days"
                        NoteDateFilter.WITH_REMINDER -> if (isRtl) "فقط یادداشت‌های دارای یادآور" else "With reminders only"
                    }
                    Row(modifier = Modifier.fillMaxWidth().clickable { onSelectFilter(option); onDismiss() }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedFilter == option, onClick = { onSelectFilter(option); onDismiss() })
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "بستن" else "Close") }
                }
            }
        }
    }
}

@Composable
fun SearchReplaceDialog(
    sourceText: String,
    isRtl: Boolean,
    onApply: (updatedText: String, replacedCount: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var findQuery by remember { mutableStateOf("") }
    var replaceWith by remember { mutableStateOf("") }
    var matchCase by remember { mutableStateOf(false) }

    val matchCount = remember(sourceText, findQuery, matchCase) {
        if (findQuery.isEmpty()) 0
        else Regex(Regex.escape(findQuery), if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)).findAll(sourceText).count()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isRtl) "جستجو و جایگزینی" else "Find & Replace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = findQuery, onValueChange = { findQuery = it }, label = { Text(if (isRtl) "عبارت جستجو" else "Find") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = replaceWith, onValueChange = { replaceWith = it }, label = { Text(if (isRtl) "جایگزین با" else "Replace with") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = matchCase, onCheckedChange = { matchCase = it })
                    Text(if (isRtl) "حساس به حروف بزرگ/کوچک" else "Match case", style = MaterialTheme.typography.bodySmall)
                }
                if (findQuery.isNotEmpty()) {
                    Text(if (isRtl) "$matchCount مورد پیدا شد" else "$matchCount match(es) found", style = MaterialTheme.typography.labelSmall, color = if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "انصراف" else "Cancel") }
                    Button(
                        enabled = matchCount > 0,
                        onClick = {
                            val regex = Regex(Regex.escape(findQuery), if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE))
                            onApply(regex.replace(sourceText, Regex.escapeReplacement(replaceWith)), matchCount)
                            onDismiss()
                        }
                    ) { Text(if (isRtl) "جایگزینی همه" else "Replace all") }
                }
            }
        }
    }
}

@Composable
fun NoteTemplatesDialog(
    isRtl: Boolean,
    onSelectTemplate: (Note) -> Unit,
    onDismiss: () -> Unit
) {
    val templates = remember(isRtl) {
        listOf(
            Note(title = if (isRtl) "صورتجلسه کاری" else "Meeting Notes", content = if (isRtl) "## موضوع جلسه\n- شرکت‌کنندگان:\n- نکات کلیدی:\n- تصمیمات نهایی:\n- اقدام بعدی:" else "## Agenda\n- Attendees:\n- Key points:\n- Decisions:\n- Next steps:", category = NoteCategory.WORK, color = NoteColor.BLUE, tags = listOf(if (isRtl) "جلسه" else "meeting")),
            Note(title = if (isRtl) "برنامه مطالعه / دانشگاه" else "Study Plan", content = if (isRtl) "## مبحث امروز\n- هدف مطالعه:\n- خلاصه نکات:\n- سوالات برای مرور:" else "## Topic\n- Goal:\n- Summary:\n- Questions to review:", category = NoteCategory.PERSONAL, color = NoteColor.PURPLE, tags = listOf(if (isRtl) "مطالعه" else "study")),
            Note(title = if (isRtl) "چک‌لیست سفر" else "Travel Checklist", content = "", category = NoteCategory.PERSONAL, color = NoteColor.GREEN, tags = listOf(if (isRtl) "سفر" else "travel"), checklist = listOf(ChecklistItem(text = if (isRtl) "کارت شناسایی / گذرنامه" else "ID / Passport"), ChecklistItem(text = if (isRtl) "شارژر و پاوربانک" else "Charger & powerbank"), ChecklistItem(text = if (isRtl) "لباس مناسب" else "Clothes"))),
            Note(title = if (isRtl) "گزارش باگ / پروژه" else "Bug Report", content = if (isRtl) "## شرح مشکل\n- نسخه اپ:\n- مراحل بازتولید:\n- نتیجه مورد انتظار:\n- نتیجه فعلی:" else "## Issue\n- Version:\n- Steps to reproduce:\n- Expected:\n- Actual:", category = NoteCategory.WORK, color = NoteColor.CORAL, tags = listOf("bug", "dev")),
            Note(title = if (isRtl) "خاطره و جمع‌بندی روز" else "Daily Journal", content = if (isRtl) "## امروز چطور گذشت؟\n- ۳ اتفاق خوب امروز:\n- درسی که گرفتم:\n- اولویت فردا:" else "## Reflection\n- 3 good things today:\n- Lesson learned:\n- Tomorrow's focus:", category = NoteCategory.PERSONAL, color = NoteColor.AMBER, tags = listOf(if (isRtl) "روزانه" else "daily")),
            Note(title = if (isRtl) "ایده جدید" else "Quick Idea", content = if (isRtl) "## ایده\n- چه مشکلی را حل می‌کند؟\n- مخاطب هدف:\n- اولین قدم کوچک:" else "## Idea\n- Problem solved:\n- Target audience:\n- First small step:", category = NoteCategory.IDEAS, color = NoteColor.DEFAULT, tags = listOf(if (isRtl) "ایده" else "idea"))
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isRtl) "گالری قالب‌های آماده" else "Template Gallery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEach { template ->
                        Surface(modifier = Modifier.fillMaxWidth().clickable { onSelectTemplate(template); onDismiss() }, shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.06f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(template.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                Text(if (template.checklist.isNotEmpty()) template.checklist.joinToString(" • ") { it.text } else template.content.lines().firstOrNull().orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "بستن" else "Close") }
                }
            }
        }
    }
}

@Composable
fun KanbanBoardDialog(
    notes: List<Note>,
    isRtl: Boolean,
    categoryLabel: (NoteCategory) -> String,
    untitledLabel: String,
    onNoteClick: (Note) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isRtl) "نمای برد کانبان" else "Kanban Board", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = null) }
                }
                Row(modifier = Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NoteCategory.entries.forEach { category ->
                        val columnNotes = notes.filter { !it.isTrashed && !it.isArchived && it.category == category }
                        Surface(modifier = Modifier.width(240.dp), shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = 0.05f), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))) {
                            Column(modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(categoryLabel(category), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(columnNotes.size.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (columnNotes.isEmpty()) {
                                    Text(if (isRtl) "خالی" else "Empty", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    columnNotes.forEach { note ->
                                        Surface(modifier = Modifier.fillMaxWidth().clickable { onNoteClick(note); onDismiss() }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(note.title.ifBlank { untitledLabel }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (note.content.isNotBlank() && !note.isLocked) {
                                                    Text(note.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChecklistImporterDialog(
    isRtl: Boolean,
    onImportItems: (List<ChecklistItem>) -> Unit,
    onDismiss: () -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    val parsedPreview = remember(rawText) {
        rawText.lines().mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val checked = trimmed.startsWith("[x] ", ignoreCase = true) || trimmed.startsWith("- [x] ", ignoreCase = true)
            val cleaned = trimmed.removePrefix("- [x] ").removePrefix("- [X] ").removePrefix("- [ ] ").removePrefix("[x] ").removePrefix("[X] ").removePrefix("[ ] ").removePrefix("- ").removePrefix("* ").trim()
            if (cleaned.isEmpty()) null else ChecklistItem(text = cleaned, isChecked = checked)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isRtl) "تبدیل متن به چک‌لیست" else "Import Text to Checklist", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (isRtl) "هر خط به یک مورد چک‌لیست تبدیل می‌شود." else "Each line becomes a checklist item.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = rawText, onValueChange = { rawText = it }, minLines = 5, maxLines = 10, placeholder = { Text("- Item 1\n- Item 2\n[x] Done item") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Text(if (isRtl) "${parsedPreview.size} مورد آماده افزودن" else "${parsedPreview.size} item(s) ready", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "انصراف" else "Cancel") }
                    Button(enabled = parsedPreview.isNotEmpty(), onClick = { onImportItems(parsedPreview); onDismiss() }) { Text(if (isRtl) "افزودن" else "Add") }
                }
            }
        }
    }
}

@Composable
fun AudioPlayerDialog(audioPath: String, isRtl: Boolean, onDismiss: () -> Unit) {
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1.0f) }

    val player = remember(audioPath) {
        try {
            val file = File(audioPath)
            if (file.exists()) MediaPlayer().apply { setDataSource(file.absolutePath); prepare() } else null
        } catch (_: Exception) { null }
    }

    DisposableEffect(player) {
        durationMs = player?.duration ?: 0
        player?.setOnCompletionListener { isPlaying = false; positionMs = 0 }
        onDispose { try { player?.stop(); player?.release() } catch (_: Exception) {} }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) { positionMs = player.currentPosition; delay(200L) }
    }

    fun formatMs(ms: Int): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(totalSec / 60, totalSec % 60)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isRtl) "پخش یادداشت صوتی" else "Voice Note Player", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Slider(value = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f, onValueChange = { f -> val t = (f * durationMs).toInt(); player?.seekTo(t); positionMs = t }, enabled = player != null && durationMs > 0)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatMs(positionMs), style = MaterialTheme.typography.labelSmall)
                        Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.0f, 1.5f, 2.0f).forEach { s ->
                        FilterChip(selected = speed == s, onClick = {
                            speed = s
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && player != null) {
                                try { player.playbackParams = player.playbackParams.setSpeed(s) } catch (_: Exception) {}
                            }
                        }, label = { Text("${s}x") })
                    }
                }
                Button(enabled = player != null, onClick = {
                    if (player != null) {
                        if (isPlaying) { player.pause(); isPlaying = false } else { player.start(); isPlaying = true }
                    }
                }) {
                    Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null)
                    Text(if (isPlaying) (if (isRtl) " توقف" else " Pause") else (if (isRtl) " پخش" else " Play"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "بستن" else "Close") }
                }
            }
        }
    }
}

@Composable
fun QuickScratchpadDialog(
    isRtl: Boolean,
    onConvertToNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("scratchpad_prefs", Context.MODE_PRIVATE) }
    var text by remember { mutableStateOf(prefs.getString("draft", "").orEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isRtl) "چرک‌نویس سریع" else "Quick Scratchpad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = text, onValueChange = { text = it; prefs.edit().putString("draft", it).apply() }, minLines = 6, maxLines = 12, placeholder = { Text(if (isRtl) "هر چیزی که می‌خوای سریع بنویس..." else "Jot anything down quickly...") }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { text = ""; prefs.edit().remove("draft").apply() }) { Text(if (isRtl) "پاک کردن" else "Clear", color = MaterialTheme.colorScheme.error) }
                    Row {
                        TextButton(onClick = onDismiss) { Text(if (isRtl) "بستن" else "Close") }
                        Button(enabled = text.isNotBlank(), onClick = { onConvertToNote(text.trim()); text = ""; prefs.edit().remove("draft").apply(); onDismiss() }) {
                            Text(if (isRtl) "تبدیل به یادداشت" else "Save as Note")
                        }
                    }
                }
            }
        }
    }
}
