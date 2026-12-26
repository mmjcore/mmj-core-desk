package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AssistantUiState
import com.example.data.DeskFileEntity
import com.example.data.DeskFileType
import com.example.engine.CellNumberFormat
import com.example.engine.ExportAndUpdateHelper
import com.example.engine.SpreadsheetData
import com.example.engine.TextAlignOption
import com.example.ui.components.AssistantBottomSheet
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SheetCellTintsLight
import com.example.ui.theme.SheetsEmerald
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetsEditorScreen(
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
    var sheet by remember(file.id) { mutableStateOf(SpreadsheetData.fromJson(file.contentJson)) }
    var selectedRow by remember(file.id) { mutableIntStateOf(0) }
    var selectedCol by remember(file.id) { mutableIntStateOf(0) }
    var autosaveLabel by remember { mutableStateOf("Saved") }
    var showMenu by remember { mutableStateOf(false) }
    var showAssistant by remember { mutableStateOf(false) }
    var editEpoch by remember { mutableIntStateOf(0) }

    val selectedCell = sheet.cellAt(selectedRow, selectedCol)
    val activeAddress = SpreadsheetData.cellKey(selectedRow, selectedCol)
    var formulaInput by remember(selectedRow, selectedCol, file.id) { mutableStateOf(selectedCell.raw) }

    fun updateSheet(next: SpreadsheetData) {
        sheet = next
        autosaveLabel = "Saving..."
        editEpoch++
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val csvText = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!csvText.isNullOrBlank()) {
                val imported = SpreadsheetData.fromCsv(csvText)
                updateSheet(imported)
                selectedRow = 0
                selectedCol = 0
                formulaInput = imported.cellAt(0, 0).raw
                onToast("Imported CSV (${imported.rows}×${imported.cols})")
            } else {
                onToast("Could not read CSV file")
            }
        }
    }

    LaunchedEffect(editEpoch, title) {
        if (editEpoch == 0 && title == file.title) return@LaunchedEffect
        delay(450)
        onSave(title.ifBlank { "Untitled Sheet" }, sheet.toJson())
        autosaveLabel = "Saved"
    }

    BackHandler {
        onSave(title.ifBlank { "Untitled Sheet" }, sheet.toJson())
        onBack()
    }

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
                            onSave(title.ifBlank { "Untitled Sheet" }, sheet.toJson())
                            onBack()
                        },
                        modifier = Modifier.testTag("sheets_back_button"),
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
                            cursorBrush = SolidColor(SheetsEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sheets_title_input"),
                        )
                        Text(
                            text = "Sheets • $autosaveLabel • ${sheet.rows}×${sheet.cols}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SheetsEmerald,
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("sheets_menu_button"),
                        ) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Sheet actions")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Import CSV") },
                                leadingIcon = { Icon(Icons.Outlined.FileUpload, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/*"))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export CSV") },
                                leadingIcon = { Icon(Icons.Outlined.FileDownload, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    val res = ExportAndUpdateHelper.shareExportFile(
                                        context = context,
                                        fileName = "${title.ifBlank { "sheet" }}.csv",
                                        mimeType = "text/csv",
                                        content = sheet.toCsv(),
                                    )
                                    onToast(if (res.isSuccess) "CSV ready to share" else "Export failed")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Row") },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    updateSheet(sheet.addRow())
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Remove Last Row") },
                                leadingIcon = { Icon(Icons.Outlined.Remove, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    updateSheet(sheet.removeLastRow())
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Add Column") },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    updateSheet(sheet.addCol())
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Remove Last Column") },
                                leadingIcon = { Icon(Icons.Outlined.Remove, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    updateSheet(sheet.removeLastCol())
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
                containerColor = SheetsEmerald,
                contentColor = Color.White,
                icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                text = { Text(stringResource(R.string.assistant_name)) },
                modifier = Modifier.testTag("sheets_assistant_fab"),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Formula Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SheetsEmerald.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = activeAddress,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = SheetsEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                        OutlinedTextField(
                            value = formulaInput,
                            onValueChange = { value ->
                                formulaInput = value
                                updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(raw = value) })
                            },
                            placeholder = { Text("Value or formula e.g. =SUM(B2:B5)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheets_formula_input"),
                        )
                    }

                    // Formatting & Formula Quick Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("=SUM(", "=AVERAGE(", "=COUNT(", "=MIN(", "=MAX(").forEach { fn ->
                            AssistChip(
                                onClick = {
                                    val nextVal = if (formulaInput.isBlank()) fn else formulaInput + fn
                                    formulaInput = nextVal
                                    updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(raw = nextVal) })
                                },
                                label = { Text(fn.removePrefix("="), style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                        IconButton(
                            onClick = {
                                updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(bold = !it.bold) })
                            },
                        ) {
                            Icon(
                                Icons.Outlined.FormatBold,
                                contentDescription = "Bold cell",
                                tint = if (selectedCell.bold) SheetsEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(align = TextAlignOption.START) })
                            },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.FormatAlignLeft,
                                contentDescription = "Align left",
                                tint = if (selectedCell.align == TextAlignOption.START) SheetsEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(align = TextAlignOption.CENTER) })
                            },
                        ) {
                            Icon(
                                Icons.Outlined.FormatAlignCenter,
                                contentDescription = "Align center",
                                tint = if (selectedCell.align == TextAlignOption.CENTER) SheetsEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(align = TextAlignOption.END) })
                            },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.FormatAlignRight,
                                contentDescription = "Align right",
                                tint = if (selectedCell.align == TextAlignOption.END) SheetsEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        CellNumberFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = selectedCell.format == fmt,
                                onClick = {
                                    updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(format = fmt) })
                                },
                                label = { Text(fmt.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                        SheetCellTintsLight.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (hex == 0L) MaterialTheme.colorScheme.surface else Color(hex))
                                    .border(
                                        width = if (selectedCell.bgColorHex == hex || (hex == 0L && selectedCell.bgColorHex == null)) 2.dp else 1.dp,
                                        color = if (selectedCell.bgColorHex == hex) SheetsEmerald else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        updateSheet(sheet.updateCell(selectedRow, selectedCol) {
                                            it.copy(bgColorHex = if (hex == 0L) null else hex)
                                        })
                                    },
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable Grid
            val hScroll = rememberScrollState()
            val vScroll = rememberScrollState()
            val colWidth = 118.dp
            val rowHeaderWidth = 44.dp
            val cellHeight = 46.dp

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Column(
                    modifier = Modifier
                        .horizontalScroll(hScroll)
                        .verticalScroll(vScroll)
                        .padding(bottom = 96.dp),
                ) {
                    // Column headers
                    Row {
                        Box(
                            modifier = Modifier
                                .width(rowHeaderWidth)
                                .height(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        )
                        for (c in 0 until sheet.cols) {
                            val colSelected = c == selectedCol
                            Box(
                                modifier = Modifier
                                    .width(colWidth)
                                    .height(36.dp)
                                    .background(
                                        if (colSelected) SheetsEmerald.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = SpreadsheetData.colLabel(c),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    fontWeight = if (colSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (colSelected) SheetsEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Rows
                    for (r in 0 until sheet.rows) {
                        val rowSelected = r == selectedRow
                        Row {
                            Box(
                                modifier = Modifier
                                    .width(rowHeaderWidth)
                                    .height(cellHeight)
                                    .background(
                                        if (rowSelected) SheetsEmerald.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${r + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (rowSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (rowSelected) SheetsEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            for (c in 0 until sheet.cols) {
                                val cell = sheet.cellAt(r, c)
                                val isActive = r == selectedRow && c == selectedCol
                                val display = sheet.displayValue(r, c)
                                val isError = display.startsWith("#")
                                val bgColor = when {
                                    cell.bgColorHex != null -> Color(cell.bgColorHex)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val textColor = when {
                                    isError -> MaterialTheme.colorScheme.error
                                    cell.bgColorHex != null -> Color(0xFF0F172A)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .width(colWidth)
                                        .height(cellHeight)
                                        .background(bgColor)
                                        .border(
                                            width = if (isActive) 2.dp else 0.5.dp,
                                            color = if (isActive) SheetsEmerald else MaterialTheme.colorScheme.outlineVariant,
                                        )
                                        .clickable {
                                            selectedRow = r
                                            selectedCol = c
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = when (cell.align) {
                                        TextAlignOption.START -> Alignment.CenterStart
                                        TextAlignOption.CENTER -> Alignment.Center
                                        TextAlignOption.END -> Alignment.CenterEnd
                                    },
                                ) {
                                    Text(
                                        text = display,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = if (cell.raw.startsWith("=") || cell.format != CellNumberFormat.AUTO) MonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                                            fontWeight = if (cell.bold) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = textColor,
                                        textAlign = when (cell.align) {
                                            TextAlignOption.START -> TextAlign.Start
                                            TextAlignOption.CENTER -> TextAlign.Center
                                            TextAlignOption.END -> TextAlign.End
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    // Bottom row/col quick controls
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(onClick = { updateSheet(sheet.addRow()) }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Row")
                        }
                        TextButton(onClick = { updateSheet(sheet.addCol()) }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Column")
                        }
                    }
                }
            }
        }
    }

    if (showAssistant) {
        AssistantBottomSheet(
            moduleType = DeskFileType.SHEET,
            state = assistantState,
            onSubmitPrompt = { prompt ->
                onAskAssistant(prompt, "Active cell: $activeAddress (raw: ${selectedCell.raw})\n\n${sheet.summaryForAssistant()}")
            },
            onApplyResult = { draft ->
                val formulaMatch = Regex("=[A-Z]+\\([^)]*\\)|=[A-Z0-9_+\\-*/().]+").find(draft)
                if (formulaMatch != null) {
                    val expr = formulaMatch.value
                    formulaInput = expr
                    updateSheet(sheet.updateCell(selectedRow, selectedCol) { it.copy(raw = expr) })
                    onToast("Applied formula $expr to $activeAddress")
                } else {
                    onToast("Copied hint — select a cell to paste")
                }
                showAssistant = false
                onClearAssistant()
            },
            applyButtonLabel = "Apply Formula to $activeAddress",
            onCopyMessage = { onToast("Copied Assistant reply") },
            onClear = onClearAssistant,
            onDismiss = { showAssistant = false },
        )
    }
}
