package com.note.app.ui.screens

import androidx.compose.foundation.BorderStroke
import com.note.app.export.ShareCardHelper
import com.note.app.ui.components.SheetActionItem
import com.note.app.ui.components.ToolsBottomSheet
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.note.app.data.AppThemeMode
import com.note.app.export.ShareAsImageGenerator
import com.note.app.model.Note
import com.note.app.model.NoteCategory
import com.note.app.model.NoteColor
import com.note.app.model.NoteSection
import com.note.app.model.NoteSortOption
import com.note.app.model.NoteVersion
import com.note.app.ui.components.BulkSelectionBar
import com.note.app.ui.components.GlassButton
import com.note.app.ui.components.GlassFloatingButton
import com.note.app.ui.components.GlassIconButton
import com.note.app.ui.i18n.AppStrings
import com.note.app.util.QuickNoteUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val technicalPattern = Regex("""(https?://\S+|www\.\S+|`[^`]+`|[A-Za-z0-9._/-]+\.(kt|kts|yml|yaml|json|xml|apk|txt))""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    notes: List<Note>,
    themeMode: AppThemeMode,
    isPinEnabled: Boolean,
    isGridView: Boolean,
    fontScale: Float,
    autoLockMinutes: Int,
    strings: AppStrings,
    statusMessage: String?,
    onStatusMessageShown: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onToggleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    onToggleGridView: () -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onAutoLockMinutesChange: (Int) -> Unit,
    onSaveNote: (Note) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onDuplicateNote: (String) -> Unit,
    onRenameTag: (String, String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onRestoreVersion: (String, NoteVersion) -> Unit,
    onArchiveNote: (String, Boolean) -> Unit,
    onTrashNote: (String, Boolean) -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onShareNote: (Note) -> Unit,
    onShareMultipleNotes: (List<Note>) -> Unit,
    onExportAllText: (List<Note>) -> Unit,
    onExportAllJson: (List<Note>) -> Unit,
    onExportPdf: (List<Note>) -> Unit,
    onExportHtml: (List<Note>) -> Unit,
    onExportMarkdownZip: (List<Note>) -> Unit,
    onPrintNotes: (List<Note>) -> Unit,
    onBackupToFile: () -> Unit,
    onRestoreFromFile: () -> Unit,
    onOpenCloudSync: () -> Unit,
    onOpenPinSetup: () -> Unit,
    onDisablePin: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var activeSection by remember { mutableStateOf(NoteSection.ACTIVE) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<NoteCategory?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(NoteSortOption.UPDATED_DESC) }
    var dateFilter by remember { mutableStateOf(NoteDateFilter.ALL) }

    var editingNote by remember { mutableStateOf<Note?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var notePendingPermanentDelete by remember { mutableStateOf<Note?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var isToolsMenuOpen by remember { mutableStateOf(false) }
    var isSortMenuOpen by remember { mutableStateOf(false) }

    val selectedNoteIds = remember { mutableStateListOf<String>() }

    var showStatsDialog by remember { mutableStateOf(false) }
    var showPomodoroDialog by remember { mutableStateOf(false) }
    var showDateFilterDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showKanbanDialog by remember { mutableStateOf(false) }
    var showScratchpadDialog by remember { mutableStateOf(false) }
    var showTagManagerDialog by remember { mutableStateOf(false) }
    var showFontScaleDialog by remember { mutableStateOf(false) }
    var showDuplicateDetectorDialog by remember { mutableStateOf(false) }
    var showLinkVaultDialog by remember { mutableStateOf(false) }
    var showCountdownDialog by remember { mutableStateOf(false) }
    var showRandomNoteDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showPasswordGenDialog by remember { mutableStateOf(false) }

    var lockedNotePendingUnlock by remember { mutableStateOf<Note?>(null) }
    var readingModeNote by remember { mutableStateOf<Note?>(null) }
    var audioPlayerPath by remember { mutableStateOf<String?>(null) }

    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onStatusMessageShown()
        }
    }

    fun showToast(msg: String) {
        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val sectionNotes = remember(notes, activeSection) {
        when (activeSection) {
            NoteSection.ACTIVE -> notes.filter { !it.isArchived && !it.isTrashed }
            NoteSection.ARCHIVED -> notes.filter { it.isArchived && !it.isTrashed }
            NoteSection.TRASH -> notes.filter { it.isTrashed }
        }
    }

    val allTags = remember(sectionNotes) {
        sectionNotes.flatMap { it.tags }.distinct().sorted()
    }

    val filteredNotes = remember(sectionNotes, searchQuery, selectedCategory, selectedTag, sortOption, dateFilter) {
        val byDate = applyDateFilter(sectionNotes, dateFilter)
        val query = searchQuery.trim().removePrefix("#")
        val filtered = byDate.filter { note ->
            val matchesCategory = selectedCategory == null || note.category == selectedCategory
            val matchesTag = selectedTag == null || note.tags.contains(selectedTag)
            val matchesQuery = query.isEmpty() ||
                note.title.contains(query, ignoreCase = true) ||
                (!note.isLocked && note.content.contains(query, ignoreCase = true)) ||
                note.tags.any { it.contains(query, ignoreCase = true) }
            matchesCategory && matchesTag && matchesQuery
        }

        when (sortOption) {
            NoteSortOption.UPDATED_DESC -> filtered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }
            )
            NoteSortOption.CREATED_ASC -> filtered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenBy { it.createdAt }
            )
            NoteSortOption.TITLE_ASC -> filtered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenBy { it.title.lowercase(Locale.ROOT) }
            )
        }
    }

    fun openNoteSafe(note: Note) {
        if (activeSection == NoteSection.TRASH) return
        if (note.isLocked && isPinEnabled) {
            lockedNotePendingUnlock = note
        } else {
            editingNote = note
            isEditorOpen = true
        }
    }

    val themeIcon = when (themeMode) {
        AppThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
        AppThemeMode.LIGHT -> Icons.Outlined.LightMode
        AppThemeMode.DARK -> Icons.Outlined.DarkMode
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ali note",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.notesCountLabel(filteredNotes.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        GlassIconButton(onClick = onOpenCloudSync, size = 36.dp) {
                            Icon(
                                imageVector = Icons.Outlined.CloudSync,
                                contentDescription = "Cloud Sync",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        GlassIconButton(onClick = onToggleGridView, size = 36.dp) {
                            Icon(
                                imageVector = if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                                contentDescription = "Toggle View",
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        GlassIconButton(onClick = { showDateFilterDialog = true }, size = 36.dp) {
                            Icon(
                                imageVector = Icons.Outlined.FilterList,
                                contentDescription = "Date Filter",
                                modifier = Modifier.size(18.dp),
                                tint = if (dateFilter != NoteDateFilter.ALL) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Box {
                            GlassIconButton(onClick = { isSortMenuOpen = true }, size = 36.dp) {
                                Icon(
                                    imageVector = Icons.Outlined.Sort,
                                    contentDescription = strings.sortLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = isSortMenuOpen,
                                onDismissRequest = { isSortMenuOpen = false }
                            ) {
                                NoteSortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = strings.sortName(option),
                                                fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            sortOption = option
                                            isSortMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        GlassButton(onClick = onToggleLanguage, cornerRadius = 12.dp) {
                            Text(
                                text = strings.switchLanguage,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        GlassIconButton(onClick = onCycleTheme, size = 36.dp) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box {
                            GlassIconButton(onClick = { isToolsMenuOpen = true }, size = 36.dp) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = strings.exportAll,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = isToolsMenuOpen,
                                onDismissRequest = { isToolsMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "همگام‌سازی ابری (Render)" else "Cloud Sync (Render)") },
                                    onClick = { isToolsMenuOpen = false; onOpenCloudSync() }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "آمار یادداشت‌ها" else "Statistics") },
                                    onClick = { isToolsMenuOpen = false; showStatsDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "گالری قالب‌ها" else "Templates Gallery") },
                                    onClick = { isToolsMenuOpen = false; showTemplatesDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "نمای برد کانبان" else "Kanban Board") },
                                    onClick = { isToolsMenuOpen = false; showKanbanDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "چرک‌نویس سریع" else "Quick Scratchpad") },
                                    onClick = { isToolsMenuOpen = false; showScratchpadDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "تایمر تمرکز (Pomodoro)" else "Pomodoro Timer") },
                                    onClick = { isToolsMenuOpen = false; showPomodoroDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "گنجینه لینک‌ها" else "Links Vault") },
                                    onClick = { isToolsMenuOpen = false; showLinkVaultDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "شمارش معکوس یادآورها" else "Upcoming Reminders") },
                                    onClick = { isToolsMenuOpen = false; showCountdownDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "مدیریت برچسب‌ها" else "Tag Manager") },
                                    onClick = { isToolsMenuOpen = false; showTagManagerDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "تشخیص یادداشت تکراری" else "Duplicate Detector") },
                                    onClick = { isToolsMenuOpen = false; showDuplicateDetectorDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "مرور تصادفی یادداشت" else "Random Note") },
                                    onClick = { isToolsMenuOpen = false; showRandomNoteDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "تولیدکننده رمز قوی" else "Password Generator") },
                                    onClick = { isToolsMenuOpen = false; showPasswordGenDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "اندازه فونت" else "Font Size") },
                                    onClick = { isToolsMenuOpen = false; showFontScaleDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "قفل خودکار برنامه" else "Auto-Lock Timeout") },
                                    onClick = { isToolsMenuOpen = false; showAutoLockDialog = true }
                                )
                                HorizontalDivider()
                                if (activeSection == NoteSection.TRASH && sectionNotes.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(strings.emptyTrash, color = MaterialTheme.colorScheme.error) },
                                        onClick = { isToolsMenuOpen = false; showEmptyTrashConfirm = true }
                                    )
                                    HorizontalDivider()
                                }
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsPdf) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) showToast(strings.noNotesToExport) else onExportPdf(filteredNotes)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsHtml) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) showToast(strings.noNotesToExport) else onExportHtml(filteredNotes)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "خروجی ZIP (Markdown)" else "Export ZIP (Markdown)") },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) showToast(strings.noNotesToExport) else onExportMarkdownZip(filteredNotes)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.printNotes) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) showToast(strings.noNotesToExport) else onPrintNotes(filteredNotes)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsText) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) showToast(strings.noNotesToExport) else onExportAllText(filteredNotes)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsJson) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) showToast(strings.noNotesToExport) else onExportAllJson(filteredNotes)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(strings.backupToFile) },
                                    onClick = { isToolsMenuOpen = false; onBackupToFile() }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.restoreFromFile) },
                                    onClick = { isToolsMenuOpen = false; onRestoreFromFile() }
                                )
                                HorizontalDivider()
                                if (isPinEnabled) {
                                    DropdownMenuItem(
                                        text = { Text(strings.changePin) },
                                        onClick = { isToolsMenuOpen = false; onOpenPinSetup() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.disablePin) },
                                        onClick = { isToolsMenuOpen = false; onDisablePin() }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text(strings.enablePin) },
                                        onClick = { isToolsMenuOpen = false; onOpenPinSetup() }
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (activeSection == NoteSection.ACTIVE && selectedNoteIds.isEmpty()) {
                GlassFloatingButton(
                    onClick = {
                        editingNote = null
                        isEditorOpen = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = strings.addNote,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedNoteIds.isNotEmpty()) {
                BulkSelectionBar(
                    selectedCount = selectedNoteIds.size,
                    isRtl = isRtl,
                    onPinSelected = {
                        selectedNoteIds.toList().forEach { onTogglePin(it) }
                        selectedNoteIds.clear()
                    },
                    onArchiveSelected = {
                        selectedNoteIds.toList().forEach { onArchiveNote(it, true) }
                        selectedNoteIds.clear()
                    },
                    onShareSelected = {
                        val targets = notes.filter { selectedNoteIds.contains(it.id) }
                        if (targets.isNotEmpty()) onShareMultipleNotes(targets)
                        selectedNoteIds.clear()
                    },
                    onTrashSelected = {
                        selectedNoteIds.toList().forEach { onTrashNote(it, true) }
                        selectedNoteIds.clear()
                    },
                    onClearSelection = { selectedNoteIds.clear() }
                )
            }

            TabRow(
                selectedTabIndex = activeSection.ordinal,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                NoteSection.entries.forEach { section ->
                    Tab(
                        selected = activeSection == section,
                        onClick = {
                            activeSection = section
                            selectedTag = null
                            selectedNoteIds.clear()
                        },
                        text = { Text(strings.sectionName(section)) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = strings.clearSearch)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White,
                    unfocusedContainerColor = if (isDark) Color.White.copy(alpha = 0.04f) else Color.White,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(strings.allCategories) }
                )
                NoteCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = if (selectedCategory == category) null else category },
                        label = { Text(strings.categoryName(category)) }
                    )
                }
            }

            if (allTags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allTags.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) null else tag },
                            label = { Text("#$tag") }
                        )
                    }
                }
            }

            if (sectionNotes.isEmpty()) {
                when (activeSection) {
                    NoteSection.ACTIVE -> EmptyState(Icons.Outlined.EditNote, strings.emptyTitle, strings.emptySubtitle)
                    NoteSection.ARCHIVED -> EmptyState(Icons.Outlined.Archive, strings.emptyArchiveTitle, strings.emptyArchiveSubtitle)
                    NoteSection.TRASH -> EmptyState(Icons.Outlined.DeleteOutline, strings.emptyTrashTitle, strings.emptyTrashSubtitle)
                }
            } else if (filteredNotes.isEmpty()) {
                EmptyState(Icons.Outlined.SearchOff, strings.noSearchResultsTitle, strings.noSearchResultsSubtitle)
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    gridItems(items = filteredNotes, key = { it.id }) { note ->
                        val isSelected = selectedNoteIds.contains(note.id)
                        NoteCard(
                            note = note,
                            section = activeSection,
                            isDark = isDark,
                            isCompact = true,
                            isSelected = isSelected,
                            fontScale = fontScale,
                            isRtl = isRtl,
                            strings = strings,
                            onClick = {
                                if (selectedNoteIds.isNotEmpty()) {
                                    if (isSelected) selectedNoteIds.remove(note.id) else selectedNoteIds.add(note.id)
                                } else {
                                    openNoteSafe(note)
                                }
                            },
                            onLongClick = {
                                if (isSelected) selectedNoteIds.remove(note.id) else selectedNoteIds.add(note.id)
                            },
                            onTogglePinClick = { onTogglePin(note.id) },
                            onToggleLockClick = { onToggleLock(note.id) },
                            onCopyClick = {
                                val ok = QuickNoteUtils.copyNoteToClipboard(context, note, strings.untitledNote)
                                showToast(if (ok) (if (isRtl) "متن کپی شد." else "Copied!") else (if (isRtl) "خطا در کپی" else "Copy failed"))
                            },
                            onDuplicateClick = { onDuplicateNote(note.id) },
                            onReadModeClick = { readingModeNote = note },
                            onPlayAudioClick = { note.audioPath?.let { audioPlayerPath = it } },
                            onShareImageClick = {
                                val file = ShareAsImageGenerator.renderNoteCardToPng(context, note, strings.untitledNote, isDark)
                                showToast(
                                    if (file != null) (if (isRtl) "تصویر کارت ساخته شد: ${file.name}" else "Card saved: ${file.name}")
                                    else (if (isRtl) "خطا در ساخت تصویر" else "Image render failed")
                                )
                            },
                            onToggleChecklistItem = { itemId -> onToggleChecklistItem(note.id, itemId) },
                            onArchiveClick = { onArchiveNote(note.id, !note.isArchived) },
                            onShareClick = { onShareNote(note) },
                            onTrashOrDeleteClick = {
                                if (activeSection == NoteSection.TRASH) notePendingPermanentDelete = note else onTrashNote(note.id, true)
                            },
                            onRestoreClick = { onTrashNote(note.id, false) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = filteredNotes, key = { it.id }) { note ->
                        val isSelected = selectedNoteIds.contains(note.id)
                        NoteCard(
                            note = note,
                            section = activeSection,
                            isDark = isDark,
                            isCompact = false,
                            isSelected = isSelected,
                            fontScale = fontScale,
                            isRtl = isRtl,
                            strings = strings,
                            onClick = {
                                if (selectedNoteIds.isNotEmpty()) {
                                    if (isSelected) selectedNoteIds.remove(note.id) else selectedNoteIds.add(note.id)
                                } else {
                                    openNoteSafe(note)
                                }
                            },
                            onLongClick = {
                                if (isSelected) selectedNoteIds.remove(note.id) else selectedNoteIds.add(note.id)
                            },
                            onTogglePinClick = { onTogglePin(note.id) },
                            onToggleLockClick = { onToggleLock(note.id) },
                            onCopyClick = {
                                val ok = QuickNoteUtils.copyNoteToClipboard(context, note, strings.untitledNote)
                                showToast(if (ok) (if (isRtl) "متن کپی شد." else "Copied!") else (if (isRtl) "خطا در کپی" else "Copy failed"))
                            },
                            onDuplicateClick = { onDuplicateNote(note.id) },
                            onReadModeClick = { readingModeNote = note },
                            onPlayAudioClick = { note.audioPath?.let { audioPlayerPath = it } },
                            onShareImageClick = {
                                val file = ShareAsImageGenerator.renderNoteCardToPng(context, note, strings.untitledNote, isDark)
                                showToast(
                                    if (file != null) (if (isRtl) "تصویر کارت ساخته شد: ${file.name}" else "Card saved: ${file.name}")
                                    else (if (isRtl) "خطا در ساخت تصویر" else "Image render failed")
                                )
                            },
                            onToggleChecklistItem = { itemId -> onToggleChecklistItem(note.id, itemId) },
                            onArchiveClick = { onArchiveNote(note.id, !note.isArchived) },
                            onShareClick = { onShareNote(note) },
                            onTrashOrDeleteClick = {
                                if (activeSection == NoteSection.TRASH) notePendingPermanentDelete = note else onTrashNote(note.id, true)
                            },
                            onRestoreClick = { onTrashNote(note.id, false) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(78.dp)) }
                }
            }
        }
    }

    if (isEditorOpen) {
        NoteEditorDialog(
            initialNote = editingNote,
            themeMode = themeMode,
            strings = strings,
            onDismiss = { isEditorOpen = false },
            onSave = { savedNote ->
                onSaveNote(savedNote)
                isEditorOpen = false
            },
            onRestoreVersion = onRestoreVersion
        )
    }

    if (showStatsDialog) {
        StatsDialog(notes = notes, isRtl = isRtl, onDismiss = { showStatsDialog = false })
    }
    if (showPomodoroDialog) {
        PomodoroTimerDialog(isRtl = isRtl, onDismiss = { showPomodoroDialog = false })
    }
    if (showDateFilterDialog) {
        DateFilterDialog(
            selectedFilter = dateFilter,
            isRtl = isRtl,
            onSelectFilter = { dateFilter = it },
            onDismiss = { showDateFilterDialog = false }
        )
    }
    if (showTemplatesDialog) {
        NoteTemplatesDialog(
            isRtl = isRtl,
            onSelectTemplate = { template ->
                editingNote = template
                isEditorOpen = true
            },
            onDismiss = { showTemplatesDialog = false }
        )
    }
    if (showKanbanDialog) {
        KanbanBoardDialog(
            notes = notes,
            isRtl = isRtl,
            categoryLabel = strings.categoryName,
            untitledLabel = strings.untitledNote,
            onNoteClick = { openNoteSafe(it) },
            onDismiss = { showKanbanDialog = false }
        )
    }
    if (showScratchpadDialog) {
        QuickScratchpadDialog(
            isRtl = isRtl,
            onConvertToNote = { draft ->
                onSaveNote(Note(title = if (isRtl) "چرک‌نویس" else "Scratchpad", content = draft))
                showToast(if (isRtl) "به یادداشت تبدیل شد." else "Saved as note.")
            },
            onDismiss = { showScratchpadDialog = false }
        )
    }
    if (showTagManagerDialog) {
        TagManagerDialog(
            notes = notes,
            isRtl = isRtl,
            onRenameTag = onRenameTag,
            onDeleteTag = onDeleteTag,
            onDismiss = { showTagManagerDialog = false }
        )
    }
    if (showFontScaleDialog) {
        FontScaleSettingsDialog(
            initialScale = fontScale,
            isRtl = isRtl,
            onApplyScale = onFontScaleChange,
            onDismiss = { showFontScaleDialog = false }
        )
    }
    if (showDuplicateDetectorDialog) {
        DuplicateDetectorDialog(
            notes = notes,
            isRtl = isRtl,
            untitledLabel = strings.untitledNote,
            onSelectNote = { openNoteSafe(it) },
            onDismiss = { showDuplicateDetectorDialog = false }
        )
    }
    if (showLinkVaultDialog) {
        LinkVaultDialog(
            notes = notes,
            isRtl = isRtl,
            untitledLabel = strings.untitledNote,
            onDismiss = { showLinkVaultDialog = false }
        )
    }
    if (showCountdownDialog) {
        CountdownEventsDialog(
            notes = notes,
            isRtl = isRtl,
            untitledLabel = strings.untitledNote,
            onDismiss = { showCountdownDialog = false }
        )
    }
    if (showRandomNoteDialog) {
        RandomNoteDialog(
            notes = notes,
            isRtl = isRtl,
            untitledLabel = strings.untitledNote,
            onOpenNote = { openNoteSafe(it) },
            onDismiss = { showRandomNoteDialog = false }
        )
    }
    if (showAutoLockDialog) {
        AutoLockSettingsDialog(
            selectedMinutes = autoLockMinutes,
            isRtl = isRtl,
            onSelectMinutes = onAutoLockMinutesChange,
            onDismiss = { showAutoLockDialog = false }
        )
    }
    if (showPasswordGenDialog) {
        PasswordGeneratorDialog(
            isRtl = isRtl,
            onInsertPassword = { pwd ->
                onSaveNote(Note(title = if (isRtl) "رمز ذخیره‌شده" else "Saved Password", content = pwd, isLocked = isPinEnabled))
                showToast(if (isRtl) "رمز در یک یادداشت جدید ذخیره شد." else "Saved in a new note.")
            },
            onDismiss = { showPasswordGenDialog = false }
        )
    }

    lockedNotePendingUnlock?.let { target ->
        LockedNotePromptDialog(
            isRtl = isRtl,
            onVerifyPin = onVerifyPin,
            onUnlocked = {
                lockedNotePendingUnlock = null
                editingNote = target
                isEditorOpen = true
            },
            onDismiss = { lockedNotePendingUnlock = null }
        )
    }

    readingModeNote?.let { target ->
        ReadingModeDialog(
            note = target,
            untitledLabel = strings.untitledNote,
            isRtl = isRtl,
            onDismiss = { readingModeNote = null }
        )
    }

    audioPlayerPath?.let { path ->
        AudioPlayerDialog(
            audioPath = path,
            isRtl = isRtl,
            onDismiss = { audioPlayerPath = null }
        )
    }

    notePendingPermanentDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { notePendingPermanentDelete = null },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteForever(target.id)
                        notePendingPermanentDelete = null
                    }
                ) {
                    Text(strings.deleteForever, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { notePendingPermanentDelete = null }) { Text(strings.cancel) }
            }
        )
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text(strings.emptyTrashConfirmTitle) },
            text = { Text(strings.emptyTrashConfirmMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEmptyTrash()
                        showEmptyTrashConfirm = false
                    }
                ) {
                    Text(strings.emptyTrash, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: Note,
    section: NoteSection,
    isDark: Boolean,
    isCompact: Boolean,
    isSelected: Boolean,
    fontScale: Float,
    isRtl: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTogglePinClick: () -> Unit,
    onToggleLockClick: () -> Unit,
    onCopyClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    onReadModeClick: () -> Unit,
    onPlayAudioClick: () -> Unit,
    onShareImageClick: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onArchiveClick: () -> Unit,
    onShareClick: () -> Unit,
    onTrashOrDeleteClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    val displayTitle = note.title.ifBlank { strings.untitledNote }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    val formattedDate = remember(note.updatedAt) { dateFormat.format(Date(note.updatedAt)) }
    val contentLooksTechnical = remember(note.content) { technicalPattern.containsMatchIn(note.content) }

    var showCardMenu by remember { mutableStateOf(false) }

    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        note.color == NoteColor.DEFAULT && isDark -> Color.White.copy(alpha = 0.06f)
        note.color == NoteColor.DEFAULT && note.isPinned -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> Color(if (isDark) note.color.darkHex else note.color.lightHex)
    }

    val borderStroke = when {
        isSelected -> BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
        isDark -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (note.isPinned) 0.40f else 0.22f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        )
        else -> BorderStroke(
            width = 1.dp,
            color = if (note.isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 12.dp else 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (note.isLocked) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(end = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Text(
                    text = displayTitle,
                    fontSize = (if (isCompact) 14f else 16f * fontScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (section == NoteSection.ACTIVE && !isCompact) {
                    IconButton(onClick = onTogglePinClick, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (note.isPinned) strings.unpinNote else strings.pinNote,
                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                if (section != NoteSection.TRASH && !isCompact) {
                    IconButton(onClick = onCopyClick, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showCardMenu = true }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showCardMenu,
                        onDismissRequest = { showCardMenu = false }
                    ) {
                        if (section != NoteSection.TRASH) {
                            if (!note.isLocked) {
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "حالت مطالعه" else "Reading Mode") },
                                    leadingIcon = { Icon(Icons.Outlined.MenuBook, contentDescription = null) },
                                    onClick = { showCardMenu = false; onReadModeClick() }
                                )
                            }
                            if (!note.audioPath.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text(if (isRtl) "پخش یادداشت صوتی" else "Play Audio") },
                                    leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                                    onClick = { showCardMenu = false; onPlayAudioClick() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (note.isLocked) (if (isRtl) "باز کردن قفل یادداشت" else "Unlock note") else (if (isRtl) "قفل کردن یادداشت" else "Lock note")) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (note.isLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                        contentDescription = null
                                    )
                                },
                                onClick = { showCardMenu = false; onToggleLockClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isRtl) "کپی متن" else "Copy text") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                onClick = { showCardMenu = false; onCopyClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isRtl) "تکثیر یادداشت" else "Duplicate") },
                                onClick = { showCardMenu = false; onDuplicateClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isRtl) "ساخت کارت تصویری (PNG)" else "Render Card Image") },
                                onClick = { showCardMenu = false; onShareImageClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (note.isArchived) strings.unarchiveNote else strings.archiveNote) },
                                leadingIcon = { Icon(if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive, contentDescription = null) },
                                onClick = { showCardMenu = false; onArchiveClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.shareNote) },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                onClick = { showCardMenu = false; onShareClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.moveToTrash, color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { showCardMenu = false; onTrashOrDeleteClick() }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(strings.restoreNote) },
                                leadingIcon = { Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null) },
                                onClick = { showCardMenu = false; onRestoreClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.deleteForever, color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { showCardMenu = false; onTrashOrDeleteClick() }
                            )
                        }
                    }
                }
            }

            if (note.isLocked) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isRtl) "🔒 محتوای این یادداشت قفل است." else "🔒 Content is locked.",
                    fontSize = (12f * fontScale).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (note.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val targetDirection = if (contentLooksTechnical) LayoutDirection.Ltr else LocalLayoutDirection.current
                CompositionLocalProvider(LocalLayoutDirection provides targetDirection) {
                    Text(
                        text = note.content,
                        fontSize = (13.5f * fontScale).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (isCompact) 3 else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!note.isLocked && note.checklist.isNotEmpty() && !isCompact) {
                Spacer(modifier = Modifier.height(6.dp))
                note.checklist.take(4).forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = item.isChecked,
                            onCheckedChange = { onToggleChecklistItem(item.id) },
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.text,
                            fontSize = (12.5f * fontScale).sp,
                            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = strings.categoryName(note.category),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (!isCompact) {
                        note.tags.forEach { tag ->
                            Spacer(modifier = Modifier.width(5.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (note.reminderAt != null) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = strings.reminderLabel,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (!isCompact) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
