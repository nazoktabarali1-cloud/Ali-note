package com.note.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Unarchive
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.note.app.data.AppThemeMode
import com.note.app.model.Note
import com.note.app.model.NoteCategory
import com.note.app.model.NoteColor
import com.note.app.model.NoteSection
import com.note.app.model.NoteSortOption
import com.note.app.model.NoteVersion
import com.note.app.ui.components.GlassButton
import com.note.app.ui.components.GlassFloatingButton
import com.note.app.ui.components.GlassIconButton
import com.note.app.ui.i18n.AppStrings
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
    strings: AppStrings,
    statusMessage: String?,
    onStatusMessageShown: () -> Unit,
    onToggleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    onSaveNote: (Note) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onRestoreVersion: (String, NoteVersion) -> Unit,
    onArchiveNote: (String, Boolean) -> Unit,
    onTrashNote: (String, Boolean) -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onShareNote: (Note) -> Unit,
    onExportAllText: (List<Note>) -> Unit,
    onExportAllJson: (List<Note>) -> Unit,
    onExportPdf: (List<Note>) -> Unit,
    onExportHtml: (List<Note>) -> Unit,
    onPrintNotes: (List<Note>) -> Unit,
    onBackupToFile: () -> Unit,
    onRestoreFromFile: () -> Unit,
    onOpenPinSetup: () -> Unit,
    onDisablePin: () -> Unit
) {
    var activeSection by remember { mutableStateOf(NoteSection.ACTIVE) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<NoteCategory?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(NoteSortOption.UPDATED_DESC) }

    var editingNote by remember { mutableStateOf<Note?>(null) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var notePendingPermanentDelete by remember { mutableStateOf<Note?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var isToolsMenuOpen by remember { mutableStateOf(false) }
    var isSortMenuOpen by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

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

    val filteredNotes = remember(sectionNotes, searchQuery, selectedCategory, selectedTag, sortOption) {
        val query = searchQuery.trim().removePrefix("#")
        val filtered = sectionNotes.filter { note ->
            val matchesCategory = selectedCategory == null || note.category == selectedCategory
            val matchesTag = selectedTag == null || note.tags.contains(selectedTag)
            val matchesQuery = query.isEmpty() ||
                note.title.contains(query, ignoreCase = true) ||
                note.content.contains(query, ignoreCase = true) ||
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

    val themeIcon = when (themeMode) {
        AppThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
        AppThemeMode.LIGHT -> Icons.Outlined.LightMode
        AppThemeMode.DARK -> Icons.Outlined.DarkMode
    }

    val themeDescription = when (themeMode) {
        AppThemeMode.SYSTEM -> strings.themeSystem
        AppThemeMode.LIGHT -> strings.themeLight
        AppThemeMode.DARK -> strings.themeDark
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Box {
                            GlassIconButton(
                                onClick = { isSortMenuOpen = true },
                                size = 38.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Sort,
                                    contentDescription = strings.sortLabel,
                                    modifier = Modifier.size(19.dp)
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

                        GlassButton(
                            onClick = onToggleLanguage,
                            cornerRadius = 12.dp
                        ) {
                            Text(
                                text = strings.switchLanguage,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        GlassIconButton(
                            onClick = onCycleTheme,
                            size = 38.dp
                        ) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = themeDescription,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Box {
                            GlassIconButton(
                                onClick = { isToolsMenuOpen = true },
                                size = 38.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = strings.exportAll,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = isToolsMenuOpen,
                                onDismissRequest = { isToolsMenuOpen = false }
                            ) {
                                if (activeSection == NoteSection.TRASH && sectionNotes.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = strings.emptyTrash,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            isToolsMenuOpen = false
                                            showEmptyTrashConfirm = true
                                        }
                                    )
                                    HorizontalDivider()
                                }
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsPdf) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) {
                                            coroutineScope.launch { snackbarHostState.showSnackbar(strings.noNotesToExport) }
                                        } else {
                                            onExportPdf(filteredNotes)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsHtml) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) {
                                            coroutineScope.launch { snackbarHostState.showSnackbar(strings.noNotesToExport) }
                                        } else {
                                            onExportHtml(filteredNotes)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.printNotes) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) {
                                            coroutineScope.launch { snackbarHostState.showSnackbar(strings.noNotesToExport) }
                                        } else {
                                            onPrintNotes(filteredNotes)
                                        }
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsText) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) {
                                            coroutineScope.launch { snackbarHostState.showSnackbar(strings.noNotesToExport) }
                                        } else {
                                            onExportAllText(filteredNotes)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.exportAsJson) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        if (filteredNotes.isEmpty()) {
                                            coroutineScope.launch { snackbarHostState.showSnackbar(strings.noNotesToExport) }
                                        } else {
                                            onExportAllJson(filteredNotes)
                                        }
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(strings.backupToFile) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        onBackupToFile()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.restoreFromFile) },
                                    onClick = {
                                        isToolsMenuOpen = false
                                        onRestoreFromFile()
                                    }
                                )
                                HorizontalDivider()
                                if (isPinEnabled) {
                                    DropdownMenuItem(
                                        text = { Text(strings.changePin) },
                                        onClick = {
                                            isToolsMenuOpen = false
                                            onOpenPinSetup()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.disablePin) },
                                        onClick = {
                                            isToolsMenuOpen = false
                                            onDisablePin()
                                        }
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text(strings.enablePin) },
                                        onClick = {
                                            isToolsMenuOpen = false
                                            onOpenPinSetup()
                                        }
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
            if (activeSection == NoteSection.ACTIVE) {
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
                        },
                        text = { Text(strings.sectionName(section)) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = strings.clearSearch
                            )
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
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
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
                            onClick = {
                                selectedTag = if (selectedTag == tag) null else tag
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }
            }

            if (sectionNotes.isEmpty()) {
                when (activeSection) {
                    NoteSection.ACTIVE -> EmptyState(
                        icon = Icons.Outlined.EditNote,
                        title = strings.emptyTitle,
                        subtitle = strings.emptySubtitle
                    )
                    NoteSection.ARCHIVED -> EmptyState(
                        icon = Icons.Outlined.Archive,
                        title = strings.emptyArchiveTitle,
                        subtitle = strings.emptyArchiveSubtitle
                    )
                    NoteSection.TRASH -> EmptyState(
                        icon = Icons.Outlined.DeleteOutline,
                        title = strings.emptyTrashTitle,
                        subtitle = strings.emptyTrashSubtitle
                    )
                }
            } else if (filteredNotes.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.SearchOff,
                    title = strings.noSearchResultsTitle,
                    subtitle = strings.noSearchResultsSubtitle
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = filteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            section = activeSection,
                            isDark = isDark,
                            strings = strings,
                            onClick = {
                                if (activeSection != NoteSection.TRASH) {
                                    editingNote = note
                                    isEditorOpen = true
                                }
                            },
                            onTogglePinClick = { onTogglePin(note.id) },
                            onToggleChecklistItem = { itemId ->
                                onToggleChecklistItem(note.id, itemId)
                            },
                            onArchiveClick = {
                                onArchiveNote(note.id, !note.isArchived)
                            },
                            onShareClick = { onShareNote(note) },
                            onTrashOrDeleteClick = {
                                if (activeSection == NoteSection.TRASH) {
                                    notePendingPermanentDelete = note
                                } else {
                                    onTrashNote(note.id, true)
                                }
                            },
                            onRestoreClick = {
                                onTrashNote(note.id, false)
                            }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(78.dp))
                    }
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
                    Text(
                        text = strings.deleteForever,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { notePendingPermanentDelete = null }) {
                    Text(strings.cancel)
                }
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
                    Text(
                        text = strings.emptyTrash,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text(strings.cancel)
                }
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    section: NoteSection,
    isDark: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
    onTogglePinClick: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onArchiveClick: () -> Unit,
    onShareClick: () -> Unit,
    onTrashOrDeleteClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    val displayTitle = note.title.ifBlank { strings.untitledNote }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    val formattedDate = remember(note.updatedAt) {
        dateFormat.format(Date(note.updatedAt))
    }
    val contentLooksTechnical = remember(note.content) {
        technicalPattern.containsMatchIn(note.content)
    }

    val containerColor = when {
        note.color == NoteColor.DEFAULT && isDark -> Color.White.copy(alpha = 0.06f)
        note.color == NoteColor.DEFAULT && note.isPinned -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> Color(if (isDark) note.color.darkHex else note.color.lightHex)
    }

    val borderStroke = if (isDark) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (note.isPinned) 0.40f else 0.22f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        )
    } else {
        BorderStroke(
            width = 1.dp,
            color = if (note.isPinned) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (section == NoteSection.ACTIVE) {
                    IconButton(
                        onClick = onTogglePinClick,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (note.isPinned) strings.unpinNote else strings.pinNote,
                            tint = if (note.isPinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (section != NoteSection.TRASH) {
                    IconButton(
                        onClick = onArchiveClick,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = if (note.isArchived) strings.unarchiveNote else strings.archiveNote,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = strings.shareNote,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onRestoreClick,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestoreFromTrash,
                            contentDescription = strings.restoreNote,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onTrashOrDeleteClick,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (section == NoteSection.TRASH) {
                            Icons.Outlined.DeleteForever
                        } else {
                            Icons.Outlined.DeleteOutline
                        },
                        contentDescription = if (section == NoteSection.TRASH) {
                            strings.deleteForever
                        } else {
                            strings.moveToTrash
                        },
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (note.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val targetDirection = if (contentLooksTechnical) {
                    LayoutDirection.Ltr
                } else {
                    LocalLayoutDirection.current
                }
                CompositionLocalProvider(LocalLayoutDirection provides targetDirection) {
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (note.checklist.isNotEmpty()) {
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
                            style = MaterialTheme.typography.bodySmall,
                            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (item.isChecked) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    note.tags.forEach { tag ->
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (note.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = strings.pinnedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (note.reminderAt != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = strings.reminderLabel,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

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
