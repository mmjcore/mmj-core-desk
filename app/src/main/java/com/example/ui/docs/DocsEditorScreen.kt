package com.example.ui.docs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AssistantUiState
import com.example.data.DeskFileEntity
import com.example.data.DeskFileType
import com.example.engine.DocBlock
import com.example.engine.DocBlockType
import com.example.engine.ExportAndUpdateHelper
import com.example.engine.RichDocument
import com.example.engine.TextAlignOption
import com.example.ui.components.AssistantBottomSheet
import com.example.ui.theme.DocSwatchColors
import com.example.ui.theme.DocsIndigo
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocsEditorScreen(
    file: DeskFileEntity,
    assistantState: AssistantUiState,
    onSave: (title: String, contentJson: String) -> Unit,
    onBack: () -> Unit,
    onAskAssistant: (prompt: String, contextSnippet: String) -> Unit,
    onClearAssistant: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var title by remember(file.id) { mutableStateOf(file.title) }
    var doc by remember(file.id) { mutableStateOf(RichDocument.fromJson(file.contentJson)) }
    val undoStack = remember(file.id) { mutableStateListOf<RichDocument>() }
    val redoStack = remember(file.id) { mutableStateListOf<RichDocument>() }
    var activeBlockId by remember(file.id) { mutableStateOf(doc.blocks.firstOrNull()?.id) }
    var autosaveLabel by remember { mutableStateOf("Saved") }

    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var matchCase by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showAssistant by remember { mutableStateOf(false) }
    var editEpoch by remember { mutableIntStateOf(0) }

    fun pushChange(newDoc: RichDocument, recordUndo: Boolean = true) {
        if (recordUndo && newDoc != doc) {
            undoStack.add(doc)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        doc = newDoc
        autosaveLabel = "Saving..."
        editEpoch++
    }

    LaunchedEffect(editEpoch, title) {
        if (editEpoch == 0 && title == file.title) return@LaunchedEffect
        delay(450)
        onSave(title.ifBlank { "Untitled Doc" }, doc.toJson())
        autosaveLabel = "Saved"
    }

    BackHandler {
        onSave(title.ifBlank { "Untitled Doc" }, doc.toJson())
        onBack()
    }

    val activeBlock = doc.blocks.firstOrNull { it.id == activeBlockId } ?: doc.blocks.firstOrNull()
    val words = remember(doc) { doc.wordCount() }
    val chars = remember(doc) { doc.charCount() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onSave(title.ifBlank { "Untitled Doc" }, doc.toJson())
                            onBack()
                        },
                        modifier = Modifier.testTag("docs_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Hub")
                    }
                },
                title = {
                    Column {
                        BasicTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                autosaveLabel = "Saving..."
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            ),
                            cursorBrush = SolidColor(DocsIndigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("docs_title_input"),
                        )
                        Text(
                            text = "Docs • $autosaveLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = DocsIndigo,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showFindReplace = !showFindReplace },
                        modifier = Modifier.testTag("docs_find_button"),
                    ) {
                        Icon(Icons.Outlined.FindReplace, contentDescription = "Find and Replace")
                    }
                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            modifier = Modifier.testTag("docs_export_menu_button"),
                        ) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Export options")
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Print / Save as PDF") },
                                leadingIcon = { Icon(Icons.Outlined.Print, contentDescription = null) },
                                onClick = {
                                    showExportMenu = false
                                    ExportAndUpdateHelper.printHtmlDocument(
                                        context = context,
                                        jobTitle = title.ifBlank { "Document" },
                                        html = doc.toHtml(title.ifBlank { "Document" }),
                                    )
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export HTML (.html)") },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                onClick = {
                                    showExportMenu = false
                                    val res = ExportAndUpdateHelper.shareExportFile(
                                        context = context,
                                        fileName = "${title.ifBlank { "document" }}.html",
                                        mimeType = "text/html",
                                        content = doc.toHtml(title.ifBlank { "Document" }),
                                    )
                                    onToast(if (res.isSuccess) "HTML ready to share" else "Export failed")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export Word (.doc)") },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                onClick = {
                                    showExportMenu = false
                                    val res = ExportAndUpdateHelper.shareExportFile(
                                        context = context,
                                        fileName = "${title.ifBlank { "document" }}.doc",
                                        mimeType = "application/msword",
                                        content = doc.toHtml(title.ifBlank { "Document" }, forWordDoc = true),
                                    )
                                    onToast(if (res.isSuccess) ".doc ready to share" else "Export failed")
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAssistant = true },
                containerColor = DocsIndigo,
                contentColor = Color.White,
                icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                text = { Text(stringResource(R.string.assistant_name)) },
                modifier = Modifier.testTag("docs_assistant_fab"),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$words words  •  $chars chars  •  ${doc.blocks.size} blocks",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                val newBlock = DocBlock(type = DocBlockType.PARAGRAPH, text = "")
                                pushChange(doc.copy(blocks = doc.blocks + newBlock))
                                activeBlockId = newBlock.id
                            },
                            modifier = Modifier.testTag("docs_add_block_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Block")
                        }
                        TextButton(
                            onClick = {
                                val tableBlock = DocBlock(
                                    type = DocBlockType.TABLE,
                                    tableRows = listOf(
                                        listOf("Header 1", "Header 2", "Header 3"),
                                        listOf("Item A", "Value", "Note"),
                                    ),
                                )
                                pushChange(doc.copy(blocks = doc.blocks + tableBlock))
                                activeBlockId = tableBlock.id
                            },
                            modifier = Modifier.testTag("docs_add_table_button"),
                        ) {
                            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Table")
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Formatting Toolbar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(doc)
                                    doc = undoStack.removeAt(undoStack.lastIndex)
                                    editEpoch++
                                }
                            },
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.testTag("docs_undo_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                        }
                        IconButton(
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(doc)
                                    doc = redoStack.removeAt(redoStack.lastIndex)
                                    editEpoch++
                                }
                            },
                            enabled = redoStack.isNotEmpty(),
                            modifier = Modifier.testTag("docs_redo_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                        }

                        if (activeBlock != null && activeBlock.type != DocBlockType.TABLE) {
                            IconButton(
                                onClick = {
                                    pushChange(doc.updateBlock(activeBlock.id) { it.copy(bold = !it.bold) })
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.FormatBold,
                                    contentDescription = "Bold",
                                    tint = if (activeBlock.bold) DocsIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    pushChange(doc.updateBlock(activeBlock.id) { it.copy(italic = !it.italic) })
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.FormatItalic,
                                    contentDescription = "Italic",
                                    tint = if (activeBlock.italic) DocsIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    pushChange(doc.updateBlock(activeBlock.id) { it.copy(underline = !it.underline) })
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.FormatUnderlined,
                                    contentDescription = "Underline",
                                    tint = if (activeBlock.underline) DocsIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { showColorPicker = !showColorPicker }
                            ) {
                                Icon(
                                    Icons.Outlined.FormatColorText,
                                    contentDescription = "Text color",
                                    tint = activeBlock.colorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    pushChange(doc.updateBlock(activeBlock.id) { it.copy(align = TextAlignOption.START) })
                                }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.FormatAlignLeft,
                                    contentDescription = "Align left",
                                    tint = if (activeBlock.align == TextAlignOption.START) DocsIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    pushChange(doc.updateBlock(activeBlock.id) { it.copy(align = TextAlignOption.CENTER) })
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.FormatAlignCenter,
                                    contentDescription = "Align center",
                                    tint = if (activeBlock.align == TextAlignOption.CENTER) DocsIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    pushChange(doc.updateBlock(activeBlock.id) { it.copy(align = TextAlignOption.END) })
                                }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.FormatAlignRight,
                                    contentDescription = "Align right",
                                    tint = if (activeBlock.align == TextAlignOption.END) DocsIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (activeBlock != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            listOf(
                                DocBlockType.H1,
                                DocBlockType.H2,
                                DocBlockType.H3,
                                DocBlockType.PARAGRAPH,
                                DocBlockType.BULLET,
                                DocBlockType.NUMBERED,
                                DocBlockType.QUOTE,
                            ).forEach { bType ->
                                FilterChip(
                                    selected = activeBlock.type == bType,
                                    onClick = {
                                        if (activeBlock.type != DocBlockType.TABLE) {
                                            pushChange(doc.updateBlock(activeBlock.id) { it.copy(type = bType) })
                                        }
                                    },
                                    label = { Text(bType.label, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = when (bType) {
                                        DocBlockType.BULLET -> ({ Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, null, Modifier.size(14.dp)) })
                                        DocBlockType.NUMBERED -> ({ Icon(Icons.Outlined.FormatListNumbered, null, Modifier.size(14.dp)) })
                                        DocBlockType.QUOTE -> ({ Icon(Icons.Outlined.FormatQuote, null, Modifier.size(14.dp)) })
                                        else -> null
                                    },
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showColorPicker && activeBlock != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Color:", style = MaterialTheme.typography.labelSmall)
                            DocSwatchColors.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (activeBlock?.colorHex == hex) 2.dp else 0.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            activeBlock?.let { b ->
                                                pushChange(doc.updateBlock(b.id) { it.copy(colorHex = hex) })
                                            }
                                            showColorPicker = false
                                        },
                                )
                            }
                            TextButton(
                                onClick = {
                                    activeBlock?.let { b ->
                                        pushChange(doc.updateBlock(b.id) { it.copy(colorHex = null) })
                                    }
                                    showColorPicker = false
                                }
                            ) {
                                Text("Default")
                            }
                        }
                    }

                    AnimatedVisibility(visible = showFindReplace) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = findQuery,
                                        onValueChange = { findQuery = it },
                                        placeholder = { Text("Find") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = replaceQuery,
                                        onValueChange = { replaceQuery = it },
                                        placeholder = { Text("Replace") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = matchCase, onCheckedChange = { matchCase = it })
                                        Text("Match case", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { showFindReplace = false }) { Text("Close") }
                                        OutlinedButton(
                                            onClick = {
                                                val (updated, count) = doc.findAndReplace(findQuery, replaceQuery, matchCase)
                                                if (count > 0) pushChange(updated)
                                                onToast(if (count > 0) "Replaced $count match(es)" else "No matches found")
                                            },
                                            enabled = findQuery.isNotEmpty(),
                                        ) {
                                            Text("Replace All")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Document Canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                var numIndex = 0
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(doc.blocks, key = { _, b -> b.id }) { idx, block ->
                        if (block.type == DocBlockType.NUMBERED) numIndex++ else numIndex = 0
                        val displayNum = numIndex
                        val isActive = block.id == activeBlockId

                        DocBlockCard(
                            block = block,
                            listNumber = displayNum,
                            isActive = isActive,
                            canDelete = doc.blocks.size > 1,
                            onFocus = { activeBlockId = block.id },
                            onTextChange = { newText ->
                                pushChange(doc.updateBlock(block.id) { it.copy(text = newText) }, recordUndo = false)
                            },
                            onTableCellChange = { r, c, value ->
                                val newRows = block.tableRows.mapIndexed { ri, row ->
                                    if (ri == r) row.mapIndexed { ci, cell -> if (ci == c) value else cell } else row
                                }
                                pushChange(doc.updateBlock(block.id) { it.copy(tableRows = newRows) }, recordUndo = false)
                            },
                            onAddTableRow = {
                                val cols = block.tableRows.firstOrNull()?.size ?: 3
                                val newRows = block.tableRows + listOf(List(cols) { "" })
                                pushChange(doc.updateBlock(block.id) { it.copy(tableRows = newRows) })
                            },
                            onDelete = {
                                val remaining = doc.blocks.filterNot { it.id == block.id }
                                if (remaining.isNotEmpty()) {
                                    pushChange(doc.copy(blocks = remaining))
                                    activeBlockId = remaining.getOrNull((idx - 1).coerceAtLeast(0))?.id
                                }
                            },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        }
    }

    if (showAssistant) {
        AssistantBottomSheet(
            moduleType = DeskFileType.DOC,
            state = assistantState,
            onSubmitPrompt = { prompt ->
                onAskAssistant(prompt, "Title: $title\n\n${doc.toPlainText()}")
            },
            onApplyResult = { draft ->
                val newBlocks = draft.split(Regex("\\n{2,}"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { para ->
                        when {
                            para.startsWith("# ") -> DocBlock(type = DocBlockType.H1, text = para.removePrefix("# ").trim(), bold = true)
                            para.startsWith("## ") -> DocBlock(type = DocBlockType.H2, text = para.removePrefix("## ").trim(), bold = true)
                            para.startsWith("- ") || para.startsWith("• ") -> DocBlock(type = DocBlockType.BULLET, text = para.removePrefix("- ").removePrefix("• ").trim())
                            else -> DocBlock(type = DocBlockType.PARAGRAPH, text = para)
                        }
                    }
                if (newBlocks.isNotEmpty()) {
                    pushChange(doc.copy(blocks = doc.blocks + newBlocks))
                    activeBlockId = newBlocks.last().id
                    onToast("Inserted ${newBlocks.size} block(s) from Assistant")
                }
                showAssistant = false
                onClearAssistant()
            },
            applyButtonLabel = "Insert into Doc",
            onCopyMessage = { onToast("Copied draft to clipboard") },
            onClear = onClearAssistant,
            onDismiss = { showAssistant = false },
        )
    }
}

private fun RichDocument.updateBlock(id: String, transform: (DocBlock) -> DocBlock): RichDocument =
    copy(blocks = blocks.map { if (it.id == id) transform(it) else it })

@Composable
private fun DocBlockCard(
    block: DocBlock,
    listNumber: Int,
    isActive: Boolean,
    canDelete: Boolean,
    onFocus: () -> Unit,
    onTextChange: (String) -> Unit,
    onTableCellChange: (row: Int, col: Int, value: String) -> Unit,
    onAddTableRow: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor = if (isActive) DocsIndigo.copy(alpha = 0.65f) else Color.Transparent
    val bgColor = when (block.type) {
        DocBlockType.QUOTE -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> if (isActive) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onFocus)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (block.type == DocBlockType.TABLE) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Table", style = MaterialTheme.typography.labelSmall, color = DocsIndigo)
                    Row {
                        TextButton(onClick = onAddTableRow) {
                            Text("+ Row", style = MaterialTheme.typography.labelSmall)
                        }
                        if (canDelete && isActive) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete block", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                block.tableRows.forEachIndexed { rIdx, row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEachIndexed { cIdx, cell ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .background(
                                        if (rIdx == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .padding(8.dp),
                            ) {
                                BasicTextField(
                                    value = cell,
                                    onValueChange = { onTableCellChange(rIdx, cIdx, it) },
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(DocsIndigo),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { if (it.isFocused) onFocus() },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (block.type) {
                    DocBlockType.BULLET -> Text(
                        text = "•",
                        style = MaterialTheme.typography.titleLarge,
                        color = DocsIndigo,
                        modifier = Modifier.padding(top = 0.dp),
                    )
                    DocBlockType.NUMBERED -> Text(
                        text = "$listNumber.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = DocsIndigo,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DocBlockType.QUOTE -> Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(DocsIndigo),
                    )
                    else -> Unit
                }

                val fontSize = when (block.type) {
                    DocBlockType.H1 -> 24.sp
                    DocBlockType.H2 -> 19.sp
                    DocBlockType.H3 -> 16.sp
                    else -> 15.sp
                }
                val textColor = block.colorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.onSurface
                val textStyle = TextStyle(
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.42f,
                    fontWeight = if (block.bold || block.type == DocBlockType.H1 || block.type == DocBlockType.H2) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (block.italic || block.type == DocBlockType.QUOTE) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (block.underline) TextDecoration.Underline else TextDecoration.None,
                    textAlign = when (block.align) {
                        TextAlignOption.START -> TextAlign.Start
                        TextAlignOption.CENTER -> TextAlign.Center
                        TextAlignOption.END -> TextAlign.End
                    },
                    color = textColor,
                )

                BasicTextField(
                    value = block.text,
                    onValueChange = onTextChange,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(DocsIndigo),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (block.text.isEmpty()) {
                                Text(
                                    text = when (block.type) {
                                        DocBlockType.H1 -> "Heading 1"
                                        DocBlockType.H2 -> "Heading 2"
                                        DocBlockType.H3 -> "Heading 3"
                                        DocBlockType.QUOTE -> "Add a quote..."
                                        else -> "Start typing..."
                                    },
                                    style = textStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)),
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { if (it.isFocused) onFocus() },
                )

                if (isActive && canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete block",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
