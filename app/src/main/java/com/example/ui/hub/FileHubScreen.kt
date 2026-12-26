package com.example.ui.hub

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.DeskFileEntity
import com.example.data.DeskFileType
import com.example.data.DeskFolderEntity
import com.example.ui.UpdateDialogState
import com.example.ui.components.AboutLegalDialog
import com.example.ui.components.CheckUpdatesDialog
import com.example.ui.components.ModuleIconBadge
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.DocsIndigo
import com.example.ui.theme.SheetsEmerald
import com.example.ui.theme.SlidesAmber
import com.example.ui.theme.StarGold
import com.example.ui.theme.ThemeMode

private enum class HubTab(val label: String) {
    HOME("Home"),
    STARRED("Starred"),
    TRASH("Trash"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileHubScreen(
    files: List<DeskFileEntity>,
    folders: List<DeskFolderEntity>,
    themeMode: ThemeMode,
    githubOwner: String,
    githubRepo: String,
    updateState: UpdateDialogState,
    onCreateFile: (DeskFileType, String?) -> Unit,
    onOpenFile: (DeskFileEntity) -> Unit,
    onRenameFile: (String, String) -> Unit,
    onToggleStar: (DeskFileEntity) -> Unit,
    onMoveToTrash: (DeskFileEntity) -> Unit,
    onRestoreFile: (DeskFileEntity) -> Unit,
    onDeletePermanently: (DeskFileEntity) -> Unit,
    onEmptyTrash: () -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSaveGitHubRepo: (String, String) -> Unit,
    onCheckForUpdates: (String, String) -> Unit,
    onResetUpdateState: () -> Unit,
    onExportBackupJson: () -> Unit,
    onRestoreBackupJson: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(HubTab.HOME) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showUpdatesDialog by remember { mutableStateOf(false) }
    var fileToRename by remember { mutableStateOf<DeskFileEntity?>(null) }
    var fileToMove by remember { mutableStateOf<DeskFileEntity?>(null) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let(onRestoreBackupJson)
        }
    }

    val visibleFiles = remember(files, activeTab, selectedFolderId, searchQuery) {
        files.filter { file ->
            val tabMatches = when (activeTab) {
                HubTab.HOME -> !file.isTrashed && (selectedFolderId == null || file.folderId == selectedFolderId)
                HubTab.STARRED -> !file.isTrashed && file.isStarred
                HubTab.TRASH -> file.isTrashed
            }
            val queryMatches = searchQuery.isBlank() ||
                file.title.contains(searchQuery, ignoreCase = true) ||
                file.fileType.displayName.contains(searchQuery, ignoreCase = true)
            tabMatches && queryMatches
        }
    }

    val activeCount = remember(files) { files.count { !it.isTrashed } }
    val starredCount = remember(files) { files.count { !it.isTrashed && it.isStarred } }
    val trashedCount = remember(files) { files.count { it.isTrashed } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    header = {
                        Spacer(modifier = Modifier.height(8.dp))
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier.testTag("rail_settings_button"),
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                        }
                    },
                ) {
                    HubTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val icon = when (tab) {
                            HubTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                            HubTab.STARRED -> if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline
                            HubTab.TRASH -> Icons.Outlined.Delete
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                activeTab = tab
                                if (tab != HubTab.HOME) selectedFolderId = null
                            },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(DocsIndigo, SheetsEmerald, SlidesAmber)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "M",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.ecosystem_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                                    onSetThemeMode(next)
                                },
                                modifier = Modifier.testTag("toggle_theme_button"),
                            ) {
                                Icon(
                                    imageVector = if (themeMode == ThemeMode.DARK) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Toggle light or dark mode",
                                )
                            }
                            IconButton(
                                onClick = { showUpdatesDialog = true },
                                modifier = Modifier.testTag("open_updates_button"),
                            ) {
                                Icon(Icons.Outlined.SystemUpdate, contentDescription = "Check for updates")
                            }
                            IconButton(
                                onClick = { showSettingsDialog = true },
                                modifier = Modifier.testTag("open_settings_button"),
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Workspace settings")
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!isWide) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            HubTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val icon = when (tab) {
                                    HubTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                    HubTab.STARRED -> if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline
                                    HubTab.TRASH -> Icons.Outlined.Delete
                                }
                                val countLabel = when (tab) {
                                    HubTab.HOME -> if (activeCount > 0) "${tab.label} ($activeCount)" else tab.label
                                    HubTab.STARRED -> if (starredCount > 0) "${tab.label} ($starredCount)" else tab.label
                                    HubTab.TRASH -> if (trashedCount > 0) "${tab.label} ($trashedCount)" else tab.label
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        activeTab = tab
                                        if (tab != HubTab.HOME) selectedFolderId = null
                                    },
                                    icon = { Icon(icon, contentDescription = tab.label) },
                                    label = { Text(countLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 880.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (activeTab == HubTab.HOME) {
                            item {
                                HubHeroBanner(
                                    activeCount = activeCount,
                                    folderCount = folders.size,
                                )
                            }
                            item {
                                QuickCreateRow(
                                    onCreate = { type -> onCreateFile(type, selectedFolderId) }
                                )
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search Docs, Sheets, and Slides...") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hub_search_input"),
                            )
                        }

                        if (activeTab == HubTab.HOME) {
                            item {
                                FoldersRow(
                                    folders = folders,
                                    selectedFolderId = selectedFolderId,
                                    onSelectFolder = { selectedFolderId = it },
                                    onAddFolder = { showCreateFolderDialog = true },
                                    onDeleteFolder = onDeleteFolder,
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = when (activeTab) {
                                        HubTab.HOME -> {
                                            val fName = folders.firstOrNull { it.id == selectedFolderId }?.name
                                            if (fName != null) fName else "Recent Files"
                                        }
                                        HubTab.STARRED -> "Starred Files"
                                        HubTab.TRASH -> "Trash"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                AnimatedVisibility(visible = activeTab == HubTab.TRASH && trashedCount > 0) {
                                    TextButton(
                                        onClick = onEmptyTrash,
                                        modifier = Modifier.testTag("empty_trash_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteSweep,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Empty Trash")
                                    }
                                }
                            }
                        }

                        if (visibleFiles.isEmpty()) {
                            item {
                                EmptyHubCard(
                                    tab = activeTab,
                                    hasSearch = searchQuery.isNotBlank(),
                                )
                            }
                        } else {
                            items(visibleFiles, key = { it.id }) { file ->
                                val folderName = remember(folders, file.folderId) {
                                    folders.firstOrNull { it.id == file.folderId }?.name
                                }
                                FileItemCard(
                                    file = file,
                                    folderName = folderName,
                                    inTrash = activeTab == HubTab.TRASH,
                                    onOpen = { if (!file.isTrashed) onOpenFile(file) },
                                    onToggleStar = { onToggleStar(file) },
                                    onRename = { fileToRename = file },
                                    onMove = { fileToMove = file },
                                    onTrash = { onMoveToTrash(file) },
                                    onRestore = { onRestoreFile(file) },
                                    onDeleteForever = { onDeletePermanently(file) },
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onCreate = { name, colorKey ->
                onCreateFolder(name, colorKey)
                showCreateFolderDialog = false
            },
            onDismiss = { showCreateFolderDialog = false },
        )
    }

    fileToRename?.let { target ->
        RenameFileDialog(
            currentTitle = target.title,
            onConfirm = { newTitle ->
                onRenameFile(target.id, newTitle)
                fileToRename = null
            },
            onDismiss = { fileToRename = null },
        )
    }

    fileToMove?.let { target ->
        MoveToFolderDialog(
            folders = folders,
            currentFolderId = target.folderId,
            onSelect = { folderId ->
                onMoveToFolder(target.id, folderId)
                fileToMove = null
            },
            onDismiss = { fileToMove = null },
        )
    }

    if (showSettingsDialog) {
        WorkspaceSettingsDialog(
            themeMode = themeMode,
            onSetThemeMode = onSetThemeMode,
            onExportBackup = onExportBackupJson,
            onRestoreBackup = {
                restoreLauncher.launch(arrayOf("application/json", "text/*"))
            },
            onOpenUpdates = {
                showSettingsDialog = false
                showUpdatesDialog = true
            },
            onOpenAbout = {
                showSettingsDialog = false
                showAboutDialog = true
            },
            onDismiss = { showSettingsDialog = false },
        )
    }

    if (showAboutDialog) {
        AboutLegalDialog(onDismiss = { showAboutDialog = false })
    }

    if (showUpdatesDialog) {
        CheckUpdatesDialog(
            currentOwner = githubOwner,
            currentRepo = githubRepo,
            updateState = updateState,
            onSaveRepo = onSaveGitHubRepo,
            onCheckNow = onCheckForUpdates,
            onDismiss = {
                onResetUpdateState()
                showUpdatesDialog = false
            },
        )
    }
}

@Composable
private fun HubHeroBanner(
    activeCount: Int,
    folderCount: Int,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hub_hero)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(22.dp),
            ),
    ) {
        AsyncImage(
            model = R.drawable.img_hub_hero,
            contentDescription = "MMJ Core Desk 27 workspace banner",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xE6090E1A),
                            Color(0x990F172A),
                            Color(0x330F172A),
                        )
                    )
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Offline-First • Autosave",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Your Desk, Anywhere.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "$activeCount files  •  $folderCount folders  •  Gemini Assistant ready",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1),
                )
            }
        }
    }
}

@Composable
private fun QuickCreateRow(onCreate: (DeskFileType) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickCreateCard(
            title = "New Doc",
            subtitle = "Rich text & PDF",
            accent = DocsIndigo,
            icon = Icons.Outlined.Description,
            tag = "quick_create_doc",
            modifier = Modifier.weight(1f),
            onClick = { onCreate(DeskFileType.DOC) },
        )
        QuickCreateCard(
            title = "New Sheet",
            subtitle = "Formulas & CSV",
            accent = SheetsEmerald,
            icon = Icons.Outlined.GridOn,
            tag = "quick_create_sheet",
            modifier = Modifier.weight(1f),
            onClick = { onCreate(DeskFileType.SHEET) },
        )
        QuickCreateCard(
            title = "New Deck",
            subtitle = "Slides & Present",
            accent = SlidesAmber,
            icon = Icons.Outlined.Slideshow,
            tag = "quick_create_slide",
            modifier = Modifier.weight(1f),
            onClick = { onCreate(DeskFileType.SLIDE) },
        )
    }
}

@Composable
private fun QuickCreateCard(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    ElevatedCard(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.surfaceContainer,
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FoldersRow(
    folders: List<DeskFolderEntity>,
    selectedFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    onAddFolder: () -> Unit,
    onDeleteFolder: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = selectedFolderId == null,
            onClick = { onSelectFolder(null) },
            label = { Text("All Files") },
            modifier = Modifier.testTag("folder_chip_all"),
        )
        folders.forEach { folder ->
            var showDeleteMenu by remember { mutableStateOf(false) }
            Box {
                FilterChip(
                    selected = selectedFolderId == folder.id,
                    onClick = {
                        if (selectedFolderId == folder.id) showDeleteMenu = true else onSelectFolder(folder.id)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (selectedFolderId == folder.id) Icons.Filled.Folder else Icons.Outlined.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(folder.name) },
                )
                DropdownMenu(
                    expanded = showDeleteMenu,
                    onDismissRequest = { showDeleteMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Show all files") },
                        onClick = {
                            showDeleteMenu = false
                            onSelectFolder(null)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete folder") },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = {
                            showDeleteMenu = false
                            onDeleteFolder(folder.id)
                            onSelectFolder(null)
                        },
                    )
                }
            }
        }
        FilterChip(
            selected = false,
            onClick = onAddFolder,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.CreateNewFolder,
                    contentDescription = "Create folder",
                    modifier = Modifier.size(16.dp),
                )
            },
            label = { Text("Folder") },
            modifier = Modifier.testTag("add_folder_chip"),
        )
    }
}

@Composable
private fun FileItemCard(
    file: DeskFileEntity,
    folderName: String?,
    inTrash: Boolean,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !inTrash, onClick = onOpen)
            .testTag("file_card_${file.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModuleIconBadge(type = file.fileType, sizeDp = 44)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = file.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = file.fileType.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!folderName.isNullOrBlank()) {
                        Text(
                            text = "• $folderName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "• ${formatRelativeTime(file.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!inTrash) {
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier.testTag("star_file_${file.id}"),
                ) {
                    Icon(
                        imageVector = if (file.isStarred) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (file.isStarred) "Unstar" else "Star",
                        tint = if (file.isStarred) StarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("menu_file_${file.id}"),
                ) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "File options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    if (inTrash) {
                        DropdownMenuItem(
                            text = { Text("Restore") },
                            leadingIcon = { Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRestore()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete permanently") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteForever, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDeleteForever()
                            },
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Move to folder") },
                            leadingIcon = { Icon(Icons.Outlined.DriveFileMove, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onMove()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Move to trash") },
                            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onTrash()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHubCard(tab: HubTab, hasSearch: Boolean) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_workspace)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_workspace,
                contentDescription = "Empty workspace illustration",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(180.dp)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Text(
                text = when {
                    hasSearch -> "No matching files found"
                    tab == HubTab.STARRED -> "No starred files yet"
                    tab == HubTab.TRASH -> "Trash is clean"
                    else -> "Create your first file above"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = when {
                    hasSearch -> "Try a different title or module keyword."
                    tab == HubTab.STARRED -> "Tap the star icon on any file to pin it here."
                    tab == HubTab.TRASH -> "Deleted files stay here until you restore or empty them."
                    else -> "Start with a Doc, Sheet, or Slide deck — everything autosaves locally."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CreateFolderDialog(
    onCreate: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var colorKey by remember { mutableStateOf("indigo") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("indigo" to DocsIndigo, "emerald" to SheetsEmerald, "amber" to SlidesAmber).forEach { (key, color) ->
                        val selected = colorKey == key
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorKey = key },
                        )
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onCreate(name, colorKey) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_folder_button"),
            ) {
                Text("Create")
            }
        },
    )
}

@Composable
private fun RenameFileDialog(
    currentTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename File") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onConfirm(title) },
                enabled = title.isNotBlank(),
            ) {
                Text("Save")
            }
        },
    )
}

@Composable
private fun MoveToFolderDialog(
    folders: List<DeskFolderEntity>,
    currentFolderId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move to Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (currentFolderId == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(null) },
                ) {
                    Text("No folder (Root)", modifier = Modifier.padding(12.dp))
                }
                folders.forEach { folder ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (currentFolderId == folder.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(folder.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(folder.name)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkspaceSettingsDialog(
    themeMode: ThemeMode,
    onSetThemeMode: (ThemeMode) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenAbout: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Workspace Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                label = { Text(mode.label, maxLines = 1) },
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Offline Backup & Restore", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_backup_button"),
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export JSON Backup")
                    }
                    OutlinedButton(
                        onClick = onRestoreBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_backup_button"),
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restore from JSON")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = onOpenUpdates,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check for Updates (v${BuildConfig.VERSION_NAME})", modifier = Modifier.weight(1f))
                    }
                    TextButton(
                        onClick = onOpenAbout,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("About & Legal", modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}
