package com.example.ui.slides

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SpeakerNotes
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AssistantUiState
import com.example.data.DeskFileEntity
import com.example.data.DeskFileType
import com.example.engine.SlideDeck
import com.example.engine.SlideItem
import com.example.engine.SlideShapeType
import com.example.engine.SlideThemePreset
import com.example.ui.components.AssistantBottomSheet
import com.example.ui.theme.DocsIndigo
import com.example.ui.theme.SheetsEmerald
import com.example.ui.theme.SlidesAmber
import kotlinx.coroutines.delay
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlidesEditorScreen(
    file: DeskFileEntity,
    assistantState: AssistantUiState,
    onSave: (title: String, contentJson: String) -> Unit,
    onBack: () -> Unit,
    onAskAssistant: (prompt: String, contextSnippet: String) -> Unit,
    onClearAssistant: () -> Unit,
    onToast: (String) -> Unit,
) {
    var title by remember(file.id) { mutableStateOf(file.title) }
    var deck by remember(file.id) { mutableStateOf(SlideDeck.fromJson(file.contentJson)) }
    var activeIndex by remember(file.id) { mutableIntStateOf(0) }
    var presentMode by remember { mutableStateOf(false) }
    var showNotesInPresent by remember { mutableStateOf(false) }
    var showAssistant by remember { mutableStateOf(false) }
    var autosaveLabel by remember { mutableStateOf("Saved") }
    var editEpoch by remember { mutableIntStateOf(0) }

    val safeIndex = activeIndex.coerceIn(0, (deck.slides.size - 1).coerceAtLeast(0))
    val activeSlide = deck.slides[safeIndex]

    fun updateDeck(next: SlideDeck) {
        deck = next
        autosaveLabel = "Saving..."
        editEpoch++
    }

    fun updateActiveSlide(transform: (SlideItem) -> SlideItem) {
        val updated = deck.slides.mapIndexed { idx, s -> if (idx == safeIndex) transform(s) else s }
        updateDeck(deck.copy(slides = updated))
    }

    LaunchedEffect(editEpoch, title) {
        if (editEpoch == 0 && title == file.title) return@LaunchedEffect
        delay(450)
        onSave(title.ifBlank { "Untitled Deck" }, deck.toJson())
        autosaveLabel = "Saved"
    }

    BackHandler {
        if (presentMode) {
            presentMode = false
        } else {
            onSave(title.ifBlank { "Untitled Deck" }, deck.toJson())
            onBack()
        }
    }

    if (presentMode) {
        PresentModeOverlay(
            deck = deck,
            currentIndex = safeIndex,
            showNotes = showNotesInPresent,
            onToggleNotes = { showNotesInPresent = !showNotesInPresent },
            onPrev = { if (safeIndex > 0) activeIndex = safeIndex - 1 },
            onNext = { if (safeIndex < deck.slides.lastIndex) activeIndex = safeIndex + 1 },
            onExit = { presentMode = false },
        )
        return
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
                            onSave(title.ifBlank { "Untitled Deck" }, deck.toJson())
                            onBack()
                        },
                        modifier = Modifier.testTag("slides_back_button"),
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
                            cursorBrush = SolidColor(SlidesAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slides_title_input"),
                        )
                        Text(
                            text = "Slides • $autosaveLabel • Slide ${safeIndex + 1} of ${deck.slides.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlidesAmber,
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = { presentMode = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SlidesAmber, contentColor = Color.White),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("slides_present_button"),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Present")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAssistant = true },
                containerColor = SlidesAmber,
                contentColor = Color.White,
                icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                text = { Text(stringResource(R.string.assistant_name)) },
                modifier = Modifier.testTag("slides_assistant_fab"),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Live 16:9 Slide Canvas
                SlideCanvasCard(
                    slide = activeSlide,
                    themePreset = deck.themePreset,
                    slideNumber = safeIndex + 1,
                    totalSlides = deck.slides.size,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Thumbnail strip + slide controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    deck.slides.forEachIndexed { idx, s ->
                        val selected = idx == safeIndex
                        SlideThumbnail(
                            slide = s,
                            index = idx,
                            themePreset = deck.themePreset,
                            selected = selected,
                            onClick = { activeIndex = idx },
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .width(96.dp)
                            .height(62.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val nextSlide = SlideItem(
                                    title = "New Slide ${deck.slides.size + 1}",
                                    body = "• Key point one\n• Key point two",
                                )
                                updateDeck(deck.copy(slides = deck.slides + nextSlide))
                                activeIndex = deck.slides.lastIndex
                            }
                            .testTag("slides_add_slide_button"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add slide", tint = SlidesAmber)
                            Text("Add", style = MaterialTheme.typography.labelSmall, color = SlidesAmber)
                        }
                    }
                }

                // Reorder / Duplicate / Delete Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            if (safeIndex > 0) {
                                val list = deck.slides.toMutableList()
                                val item = list.removeAt(safeIndex)
                                list.add(safeIndex - 1, item)
                                updateDeck(deck.copy(slides = list))
                                activeIndex = safeIndex - 1
                            }
                        },
                        enabled = safeIndex > 0,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Move slide earlier")
                    }
                    IconButton(
                        onClick = {
                            if (safeIndex < deck.slides.lastIndex) {
                                val list = deck.slides.toMutableList()
                                val item = list.removeAt(safeIndex)
                                list.add(safeIndex + 1, item)
                                updateDeck(deck.copy(slides = list))
                                activeIndex = safeIndex + 1
                            }
                        },
                        enabled = safeIndex < deck.slides.lastIndex,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Move slide later")
                    }
                    TextButton(
                        onClick = {
                            val dup = activeSlide.copy(id = UUID.randomUUID().toString())
                            val list = deck.slides.toMutableList()
                            list.add(safeIndex + 1, dup)
                            updateDeck(deck.copy(slides = list))
                            activeIndex = safeIndex + 1
                        },
                        modifier = Modifier.testTag("slides_duplicate_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Duplicate")
                    }
                    TextButton(
                        onClick = {
                            if (deck.slides.size > 1) {
                                val list = deck.slides.filterIndexed { i, _ -> i != safeIndex }
                                updateDeck(deck.copy(slides = list))
                                activeIndex = (safeIndex - 1).coerceAtLeast(0)
                            }
                        },
                        enabled = deck.slides.size > 1,
                        modifier = Modifier.testTag("slides_delete_button"),
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }

                // Theme preset picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Deck Theme", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SlideThemePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = deck.themePreset == preset,
                                onClick = { updateDeck(deck.copy(themePreset = preset)) },
                                label = { Text(preset.label) },
                            )
                        }
                    }
                }

                // Slide Text & Shape Editor Form
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = activeSlide.title,
                            onValueChange = { valNext -> updateActiveSlide { it.copy(title = valNext) } },
                            label = { Text("Slide Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slides_active_title_input"),
                        )
                        OutlinedTextField(
                            value = activeSlide.body,
                            onValueChange = { valNext -> updateActiveSlide { it.copy(body = valNext) } },
                            label = { Text("Body / Bullet Points") },
                            minLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slides_active_body_input"),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Shape Element", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SlideShapeType.entries.forEach { shape ->
                                    FilterChip(
                                        selected = activeSlide.shapeType == shape,
                                        onClick = { updateActiveSlide { it.copy(shapeType = shape) } },
                                        label = { Text(shape.label, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }
                        if (activeSlide.shapeType != SlideShapeType.NONE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = activeSlide.shapeLabel,
                                    onValueChange = { valNext -> updateActiveSlide { it.copy(shapeLabel = valNext) } },
                                    label = { Text("Shape Label") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = activeSlide.shapeValue,
                                    onValueChange = { valNext -> updateActiveSlide { it.copy(shapeValue = valNext) } },
                                    label = { Text("Shape Value") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Speaker Notes
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.SpeakerNotes, contentDescription = null, tint = SlidesAmber, modifier = Modifier.size(18.dp))
                            Text("Speaker Notes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedTextField(
                            value = activeSlide.speakerNotes,
                            onValueChange = { notes -> updateActiveSlide { it.copy(speakerNotes = notes) } },
                            placeholder = { Text("Add talking points visible only during Present Mode notes peek...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }

    if (showAssistant) {
        AssistantBottomSheet(
            moduleType = DeskFileType.SLIDE,
            state = assistantState,
            onSubmitPrompt = { prompt ->
                onAskAssistant(prompt, "Deck: $title\nActive slide: ${activeSlide.title}\n\n${deck.toPlainSummary()}")
            },
            onApplyResult = { draft ->
                val sections = draft.split(Regex("\\n{2,}"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (sections.size >= 2) {
                    val generatedSlides = sections.map { block ->
                        val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        val sTitle = lines.first().removePrefix("#").trim().removePrefix("**").removeSuffix("**").take(64)
                        val sBody = lines.drop(1).joinToString("\n")
                        SlideItem(title = sTitle.ifBlank { "AI Slide" }, body = sBody)
                    }
                    updateDeck(deck.copy(slides = deck.slides + generatedSlides))
                    activeIndex = deck.slides.lastIndex
                    onToast("Added ${generatedSlides.size} slide(s) from Assistant")
                } else {
                    updateActiveSlide { current ->
                        current.copy(body = if (current.body.isBlank()) draft else "${current.body}\n\n$draft")
                    }
                    onToast("Appended Assistant bullets to active slide")
                }
                showAssistant = false
                onClearAssistant()
            },
            applyButtonLabel = "Apply to Deck",
            onCopyMessage = { onToast("Copied Assistant outline") },
            onClear = onClearAssistant,
            onDismiss = { showAssistant = false },
        )
    }
}

@Composable
private fun SlideCanvasCard(
    slide: SlideItem,
    themePreset: SlideThemePreset,
    slideNumber: Int,
    totalSlides: Int,
    modifier: Modifier = Modifier,
) {
    val bgBrush = when (themePreset) {
        SlideThemePreset.LIGHT -> Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0)))
        SlideThemePreset.DARK -> Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
        SlideThemePreset.GRADIENT_ACCENT -> Brush.linearGradient(
            listOf(Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF92400E))
        )
    }
    val titleColor = if (themePreset == SlideThemePreset.LIGHT) Color(0xFF0F172A) else Color.White
    val bodyColor = if (themePreset == SlideThemePreset.LIGHT) Color(0xFF334155) else Color(0xFFE2E8F0)
    val accentColor = when (themePreset) {
        SlideThemePreset.LIGHT -> DocsIndigo
        SlideThemePreset.DARK -> SlidesAmber
        SlideThemePreset.GRADIENT_ACCENT -> Color(0xFFFBBF24)
    }

    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = slide.title.ifBlank { "Slide Title" },
                    color = titleColor,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = slide.body,
                    color = bodyColor,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                when (slide.shapeType) {
                    SlideShapeType.NONE -> Spacer(modifier = Modifier.width(1.dp))
                    SlideShapeType.HIGHLIGHT_BAR -> Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.2f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(slide.shapeLabel, color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(slide.shapeValue, color = titleColor, fontSize = 10.sp)
                        }
                    }
                    SlideShapeType.STAT_BADGE -> Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.2f),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(slide.shapeValue, color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(slide.shapeLabel, color = bodyColor, fontSize = 9.5.sp)
                        }
                    }
                    SlideShapeType.CALLOUT -> Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SheetsEmerald.copy(alpha = 0.25f),
                    ) {
                        Text(
                            text = "${slide.shapeLabel}: ${slide.shapeValue}",
                            color = titleColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    SlideShapeType.QUOTE_FRAME -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.width(3.dp).height(24.dp).background(accentColor))
                        Text(
                            text = "\"${slide.shapeValue.ifBlank { slide.shapeLabel }}\"",
                            color = bodyColor,
                            fontSize = 11.sp,
                            fontStyle = FontStyle.Italic,
                        )
                    }
                }
                Text(
                    text = "$slideNumber / $totalSlides",
                    color = bodyColor.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun SlideThumbnail(
    slide: SlideItem,
    index: Int,
    themePreset: SlideThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = when (themePreset) {
        SlideThemePreset.LIGHT -> Color(0xFFE2E8F0)
        SlideThemePreset.DARK -> Color(0xFF1E293B)
        SlideThemePreset.GRADIENT_ACCENT -> Color(0xFF312E81)
    }
    val textColor = if (themePreset == SlideThemePreset.LIGHT) Color(0xFF0F172A) else Color.White

    Box(
        modifier = Modifier
            .width(104.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) SlidesAmber else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
            Text(
                text = slide.title,
                color = textColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "#${index + 1}",
                color = textColor.copy(alpha = 0.65f),
                fontSize = 8.5.sp,
            )
        }
    }
}

@Composable
private fun PresentModeOverlay(
    deck: SlideDeck,
    currentIndex: Int,
    showNotes: Boolean,
    onToggleNotes: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
) {
    val slide = deck.slides[currentIndex]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070D))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Present Mode  •  ${currentIndex + 1} / ${deck.slides.size}",
                color = Color(0xFFCBD5E1),
                style = MaterialTheme.typography.labelLarge,
            )
            Row {
                IconButton(onClick = onToggleNotes) {
                    Icon(
                        Icons.Outlined.SpeakerNotes,
                        contentDescription = "Toggle speaker notes",
                        tint = if (showNotes) SlidesAmber else Color.White,
                    )
                }
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("slides_exit_present_button"),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Exit present mode", tint = Color.White)
                }
            }
        }

        SlideCanvasCard(
            slide = slide,
            themePreset = deck.themePreset,
            slideNumber = currentIndex + 1,
            totalSlides = deck.slides.size,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(visible = showNotes && slide.speakerNotes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = slide.speakerNotes,
                        color = Color(0xFFE2E8F0),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(
                    onClick = onPrev,
                    enabled = currentIndex > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null)
                    Text("Prev")
                }
                Button(
                    onClick = onNext,
                    enabled = currentIndex < deck.slides.lastIndex,
                    colors = ButtonDefaults.buttonColors(containerColor = SlidesAmber),
                ) {
                    Text("Next")
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                }
            }
        }
    }
}
