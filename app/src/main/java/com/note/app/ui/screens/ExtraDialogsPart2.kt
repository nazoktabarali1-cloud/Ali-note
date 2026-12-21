package com.note.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.note.app.model.Note
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun TagManagerDialog(
    notes: List<Note>,
    isRtl: Boolean,
    onRenameTag: (oldTag: String, newTag: String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tagCounts = remember(notes) {
        notes.flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }
    }

    var editingTag by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isRtl) "مدیریت برچسب‌ها" else "Tag Manager",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                editingTag?.let { target ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = renameValue,
                            onValueChange = { renameValue = it },
                            singleLine = true,
                            label = { Text("#$target") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val cleaned = renameValue.trim().removePrefix("#")
                                if (cleaned.isNotEmpty() && cleaned != target) {
                                    onRenameTag(target, cleaned)
                                }
                                editingTag = null
                            }
                        ) {
                            Text(if (isRtl) "ذخیره" else "Save")
                        }
                    }
                }

                if (tagCounts.isEmpty()) {
                    Text(
                        text = if (isRtl) "هیچ برچسبی وجود ندارد." else "No tags yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tagCounts.forEach { (tag, count) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#$tag ($count)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { editingTag = tag; renameValue = tag }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null)
                                    }
                                    IconButton(onClick = { onDeleteTag(tag) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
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
fun FontScaleSettingsDialog(
    initialScale: Float,
    isRtl: Boolean,
    onApplyScale: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember(initialScale) { mutableFloatStateOf(initialScale.coerceIn(0.85f, 1.45f)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isRtl) "اندازه فونت یادداشت‌ها" else "Note Font Size",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = if (isRtl) "این یک متن نمونه برای بررسی خوانایی فونت است." else "Sample note text preview for readability.",
                        fontSize = (15f * scale).sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.85f..1.45f)

                Text(
                    text = "${(scale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "انصراف" else "Cancel") }
                    Button(onClick = { onApplyScale(scale); onDismiss() }) {
                        Text(if (isRtl) "اعمال" else "Apply")
                    }
                }
            }
        }
    }
}

@Composable
fun DuplicateDetectorDialog(
    notes: List<Note>,
    isRtl: Boolean,
    untitledLabel: String,
    onSelectNote: (Note) -> Unit,
    onDismiss: () -> Unit
) {
    val duplicateGroups = remember(notes) {
        notes
            .filter { !it.isTrashed }
            .groupBy { note ->
                val t = note.title.trim().lowercase()
                val c = note.content.trim().lowercase().take(120)
                "$t||$c"
            }
            .values
            .filter { it.size > 1 }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isRtl) "یادداشت‌های تکراری" else "Duplicate Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (duplicateGroups.isEmpty()) {
                    Text(
                        text = if (isRtl) "هیچ یادداشت تکراری پیدا نشد." else "No duplicate notes found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        duplicateGroups.forEachIndexed { idx, group ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isRtl) "گروه ${idx + 1} (${group.size} مورد)" else "Group ${idx + 1} (${group.size} notes)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    group.forEach { note ->
                                        Text(
                                            text = "• ${note.title.ifBlank { untitledLabel }}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSelectNote(note); onDismiss() }
                                                .padding(vertical = 2.dp)
                                        )
                                    }
                                }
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
fun ReadingModeDialog(
    note: Note,
    untitledLabel: String,
    isRtl: Boolean,
    onDismiss: () -> Unit
) {
    var fontSizeSp by remember { mutableFloatStateOf(17f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isRtl) "حالت مطالعه" else "Reading Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFB0BEC5)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = null, tint = Color.White)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15f to "A-", 18f to "A", 22f to "A+").forEach { (size, label) ->
                        FilterChip(
                            selected = fontSizeSp == size,
                            onClick = { fontSizeSp = size },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = note.title.ifBlank { untitledLabel },
                        fontSize = (fontSizeSp + 6f).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF90CAF9)
                    )
                    Text(
                        text = note.content,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.65f).sp,
                        color = Color(0xFFECEFF1)
                    )
                }
            }
        }
    }
}

@Composable
fun PasswordGeneratorDialog(
    isRtl: Boolean,
    onInsertPassword: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var length by remember { mutableIntStateOf(16) }
    var useUpper by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }

    fun generate(): String {
        val pool = buildString {
            append("abcdefghijklmnopqrstuvwxyz")
            if (useUpper) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (useDigits) append("0123456789")
            if (useSymbols) append("!@#$%^&*()-_=+[]{}?")
        }
        val random = SecureRandom()
        return (1..length).map { pool[random.nextInt(pool.length)] }.joinToString("")
    }

    var password by remember { mutableStateOf(generate()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isRtl) "تولیدکننده رمز قوی" else "Password Generator",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = password,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Text(
                    text = if (isRtl) "طول رمز: $length کاراکتر" else "Length: $length",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = length.toFloat(),
                    onValueChange = { length = it.toInt(); password = generate() },
                    valueRange = 8f..32f
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = useUpper, onCheckedChange = { useUpper = it; password = generate() })
                    Text("A-Z", style = MaterialTheme.typography.bodySmall)
                    Checkbox(checked = useDigits, onCheckedChange = { useDigits = it; password = generate() })
                    Text("0-9", style = MaterialTheme.typography.bodySmall)
                    Checkbox(checked = useSymbols, onCheckedChange = { useSymbols = it; password = generate() })
                    Text("!@#", style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { password = generate() }, modifier = Modifier.weight(1f)) {
                        Text(if (isRtl) "جدید" else "Regenerate")
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("password", password))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isRtl) "کپی" else "Copy")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "بستن" else "Close") }
                    Button(onClick = { onInsertPassword(password); onDismiss() }) {
                        Text(if (isRtl) "درج در یادداشت" else "Insert")
                    }
                }
            }
        }
    }
}

private data class SavedLinkItem(val url: String, val noteTitle: String)

@Composable
fun LinkVaultDialog(
    notes: List<Note>,
    isRtl: Boolean,
    untitledLabel: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val urlRegex = remember { Regex("""https?://[^\s<>"']+""") }

    val links = remember(notes) {
        notes.filter { !it.isTrashed }.flatMap { note ->
            urlRegex.findAll(note.content).map { match ->
                SavedLinkItem(url = match.value, noteTitle = note.title.ifBlank { untitledLabel })
            }.toList()
        }.distinctBy { it.url }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isRtl) "گنجینه لینک‌ها (${links.size})" else "Links Vault (${links.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (links.isEmpty()) {
                    Text(
                        text = if (isRtl) "هنوز لینکی در یادداشت‌ها ثبت نشده است." else "No links found in your notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        links.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                                    } catch (_: Exception) {
                                    }
                                }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = item.noteTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = item.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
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
fun CountdownEventsDialog(
    notes: List<Note>,
    isRtl: Boolean,
    untitledLabel: String,
    onDismiss: () -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val upcoming = remember(notes, now) {
        notes
            .filter { !it.isTrashed && it.reminderAt != null && it.reminderAt > now }
            .sortedBy { it.reminderAt }
    }

    fun remainingText(target: Long): String {
        val diff = (target - now).coerceAtLeast(0L)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
        val mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
        return if (isRtl) {
            when {
                days > 0 -> "$days روز و $hours ساعت دیگر"
                hours > 0 -> "$hours ساعت و $mins دقیقه دیگر"
                else -> "$mins دقیقه دیگر"
            }
        } else {
            when {
                days > 0 -> "in ${days}d ${hours}h"
                hours > 0 -> "in ${hours}h ${mins}m"
                else -> "in ${mins}m"
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isRtl) "شمارش معکوس یادآورها" else "Upcoming Reminders",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (upcoming.isEmpty()) {
                    Text(
                        text = if (isRtl) "یادآور فعالی برای آینده وجود ندارد." else "No upcoming reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        upcoming.forEach { note ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = note.title.ifBlank { untitledLabel },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = remainingText(note.reminderAt ?: now),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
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
fun TextCaseConverterDialog(
    sourceText: String,
    isRtl: Boolean,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isRtl) "ابزارهای تبدیل متن" else "Text Transformers",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onApply(sourceText.uppercase(Locale.getDefault())); onDismiss() }
                ) { Text(if (isRtl) "حروف بزرگ (UPPERCASE)" else "UPPERCASE") }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onApply(sourceText.lowercase(Locale.getDefault())); onDismiss() }
                ) { Text(if (isRtl) "حروف کوچک (lowercase)" else "lowercase") }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onApply(sourceText.lines().distinct().joinToString("\n")); onDismiss() }
                ) { Text(if (isRtl) "حذف خطوط تکراری" else "Remove duplicate lines") }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onApply(sourceText.lines().sorted().joinToString("\n")); onDismiss() }
                ) { Text(if (isRtl) "مرتب‌سازی خطوط (A-Z)" else "Sort lines (A-Z)") }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val numbered = sourceText.lines()
                            .filter { it.isNotBlank() }
                            .mapIndexed { idx, line -> "${idx + 1}. $line" }
                            .joinToString("\n")
                        onApply(numbered)
                        onDismiss()
                    }
                ) { Text(if (isRtl) "شماره‌گذاری خطوط" else "Number lines") }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(if (isRtl) "بستن" else "Close") }
                }
            }
        }
    }
}

@Composable
fun RandomNoteDialog(
    notes: List<Note>,
    isRtl: Boolean,
    untitledLabel: String,
    onOpenNote: (Note) -> Unit,
    onDismiss: () -> Unit
) {
    val candidates = remember(notes) { notes.filter { !it.isTrashed && !it.isLocked } }
    var current by remember(candidates) { mutableStateOf(candidates.randomOrNull()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isRtl) "مرور تصادفی یادداشت" else "Random Note Flashback",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                val note = current
                if (note == null) {
                    Text(
                        text = if (isRtl) "یادداشتی برای نمایش وجود ندارد." else "No unlocked notes available.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = note.title.ifBlank { untitledLabel },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = note.content.ifBlank { if (isRtl) "(بدون متن)" else "(Empty content)" },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { current = candidates.randomOrNull() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isRtl) "یکی دیگه" else "Shuffle")
                        }
                        Button(
                            onClick = { onOpenNote(note); onDismiss() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isRtl) "باز کردن" else "Open")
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
fun AutoLockSettingsDialog(
    selectedMinutes: Int,
    isRtl: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(0, 1, 5, 15, 30)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isRtl) "قفل خودکار برنامه" else "Auto-Lock Timeout",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                options.forEach { mins ->
                    val label = when {
                        mins == 0 && isRtl -> "غیرفعال (فقط موقع باز کردن برنامه)"
                        mins == 0 -> "Disabled (only on app launch)"
                        isRtl -> "بعد از $mins دقیقه بی‌کاری"
                        else -> "After $mins minute(s)"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMinutes(mins); onDismiss() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedMinutes == mins,
                            onClick = { onSelectMinutes(mins); onDismiss() }
                        )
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
