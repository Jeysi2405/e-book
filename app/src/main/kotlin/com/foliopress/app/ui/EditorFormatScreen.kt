package com.foliopress.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.FormatSettings
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.ui.theme.GoogleSansFontFamily
import com.foliopress.app.ui.theme.LocalIsDarkTheme
import java.util.Locale
import kotlin.math.roundToInt

private enum class EditorSubTab(val label: String) {
    MANUSCRIPT("Write"),
    LAYOUT("Layout")
}

@Composable
fun EditorFormatScreen(
    state: FolioUiState,
    onSelectChapter: (Int) -> Unit,
    onAddChapter: () -> Unit,
    onUpdateChapterHeader: (Int, String, String) -> Unit,
    onMoveChapter: (Int, Int) -> Unit,
    onDeleteChapter: (Int) -> Unit,
    onUpdateBlock: (Int, String, String, BlockType) -> Unit,
    onAddBlock: (Int, String?, BlockType) -> Unit,
    onMoveBlock: (Int, String, Int) -> Unit,
    onDeleteBlock: (Int, String) -> Unit,
    onApplyPreset: (PublishingPreset) -> Unit,
    onUpdateFormat: ((FormatSettings) -> FormatSettings) -> Unit,
    onPreviewFormat: ((FormatSettings) -> FormatSettings) -> Unit,
    onCommitFormatDrag: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onGoToStudio: () -> Unit
) {
    val project = state.activeProject
    if (project == null) {
        EmptyManuscriptPlaceholder(
            title = "No manuscript open",
            subtitle = "Open a manuscript in Books to edit chapters and adjust your book layout.",
            onAction = onGoToStudio
        )
        return
    }

    var subTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val subTab = EditorSubTab.entries.getOrElse(subTabIndex) { EditorSubTab.MANUSCRIPT }

    Column(modifier = Modifier.fillMaxSize()) {
        ModernSlidingSegmentedBar(
            tabs = EditorSubTab.entries.map { it.label },
            selectedIndex = subTabIndex,
            onSelect = { subTabIndex = it },
            trailing = {
                IconButton(onClick = onUndo, enabled = state.canUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = onRedo, enabled = state.canRedo) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                }
            }
        )

        AnimatedContent(
            targetState = subTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
            },
            label = "editor_subtab_transition"
        ) { target ->
            when (target) {
                EditorSubTab.MANUSCRIPT -> ManuscriptTextEditor(
                    project = project,
                    selectedChapterIndex = state.selectedChapterIndex,
                    onSelectChapter = onSelectChapter,
                    onAddChapter = onAddChapter,
                    onUpdateChapterHeader = onUpdateChapterHeader,
                    onMoveChapter = onMoveChapter,
                    onDeleteChapter = onDeleteChapter,
                    onUpdateBlock = onUpdateBlock,
                    onAddBlock = onAddBlock,
                    onMoveBlock = onMoveBlock,
                    onDeleteBlock = onDeleteBlock
                )
                EditorSubTab.LAYOUT -> FormatAndLayoutControls(
                    settings = project.formatSettings,
                    onApplyPreset = onApplyPreset,
                    onUpdateFormat = onUpdateFormat,
                    onPreviewFormat = onPreviewFormat,
                    onCommitFormatDrag = onCommitFormatDrag
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManuscriptTextEditor(
    project: ManuscriptProject,
    selectedChapterIndex: Int,
    onSelectChapter: (Int) -> Unit,
    onAddChapter: () -> Unit,
    onUpdateChapterHeader: (Int, String, String) -> Unit,
    onMoveChapter: (Int, Int) -> Unit,
    onDeleteChapter: (Int) -> Unit,
    onUpdateBlock: (Int, String, String, BlockType) -> Unit,
    onAddBlock: (Int, String?, BlockType) -> Unit,
    onMoveBlock: (Int, String, Int) -> Unit,
    onDeleteBlock: (Int, String) -> Unit
) {
    val safeIndex = selectedChapterIndex.coerceIn(0, (project.chapters.size - 1).coerceAtLeast(0))
    val chapter = project.chapters.getOrNull(safeIndex) ?: return

    var showChapterSheet by rememberSaveable { mutableStateOf(false) }
    var editingChapterHeader by rememberSaveable { mutableStateOf(false) }
    var editingBlockId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteChapterIdx by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteBlockId by remember { mutableStateOf<String?>(null) }

    val editingBlock = remember(chapter.blocks, editingBlockId) {
        editingBlockId?.let { id -> chapter.blocks.firstOrNull { it.id == id } }
    }

    val displayFont = when (project.formatSettings.fontFamily) {
        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
        BookFontFamily.MODERN_SANS -> GoogleSansFontFamily
        BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // Modern Pill Chapter Bar
        item(key = "chapter_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = ModernPillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(ModernPillShape)
                        .clickable { showChapterSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ch. ${safeIndex + 1} of ${project.chapters.size} · Chapters",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Switch chapters",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = { editingChapterHeader = true },
                    shape = ModernPillShape
                ) {
                    Text(
                        text = "Edit heading",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Seamless Crisp Reading Canvas
        item(key = "chapter_heading") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingChapterHeader = true }
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = displayFont),
                    textAlign = TextAlign.Center
                )
                if (chapter.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = chapter.subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = displayFont,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outline)
                )
            }
        }

        item(key = "chapter_blocks") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                chapter.blocks.forEach { block ->
                    ManuscriptBlockRow(
                        block = block,
                        displayFont = displayFont,
                        sceneBreakSymbol = project.formatSettings.sceneBreakSymbol,
                        onClick = { editingBlockId = block.id }
                    )
                }
            }
        }

        // Clean Pill Add-Block Row
        item(key = "add_block_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onAddBlock(safeIndex, null, BlockType.PARAGRAPH) },
                    modifier = Modifier.weight(1.2f),
                    shape = ModernPillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text("+ Paragraph", style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = { onAddBlock(safeIndex, null, BlockType.SUBHEADING) },
                    modifier = Modifier.weight(1f),
                    shape = ModernPillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text("+ Subhead", style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = { onAddBlock(safeIndex, null, BlockType.SCENE_BREAK) },
                    modifier = Modifier.weight(0.9f),
                    shape = ModernPillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text("+ Break", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    // Chapter Manager Bottom Sheet
    if (showChapterSheet) {
        ModernModalSheet(
            title = "Chapters",
            subtitle = "${project.chapters.size} ${if (project.chapters.size == 1) "chapter" else "chapters"} · Tap to jump or reorder",
            icon = Icons.Rounded.AutoStories,
            onDismiss = { showChapterSheet = false },
            footer = {
                Button(
                    onClick = {
                        onAddChapter()
                        showChapterSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New chapter")
                }
            }
        ) {
            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    project.chapters.forEachIndexed { idx, ch ->
                        val isCurrent = idx == safeIndex
                        val chapterWords = remember(ch) {
                            ch.blocks.sumOf { blk ->
                                blk.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectChapter(idx)
                                    showChapterSheet = false
                                }
                                .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ch.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isCurrent) {
                                        Surface(
                                            shape = ModernPillShape,
                                            color = MaterialTheme.colorScheme.surfaceContainer
                                        ) {
                                            Text(
                                                text = "Current",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${ch.blocks.size} blocks · ${formatCompactWordCount(chapterWords)} words",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx > 0) {
                                IconButton(
                                    onClick = { onMoveChapter(idx, -1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move chapter up",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (idx < project.chapters.lastIndex) {
                                IconButton(
                                    onClick = { onMoveChapter(idx, 1) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move chapter down",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (project.chapters.size > 1) {
                                IconButton(
                                    onClick = { pendingDeleteChapterIdx = idx },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete chapter",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        if (idx < project.chapters.lastIndex) {
                            ModernHairline(modifier = Modifier.padding(start = 56.dp, end = 14.dp))
                        }
                    }
                }
            }
        }
    }

    // Chapter Header Edit Dialog
    if (editingChapterHeader) {
        var titleDraft by rememberSaveable(chapter.id) { mutableStateOf(chapter.title) }
        var subDraft by rememberSaveable(chapter.id) { mutableStateOf(chapter.subtitle) }
        AlertDialog(
            onDismissRequest = { editingChapterHeader = false },
            shape = ModernDialogShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Chapter heading", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Title") },
                        singleLine = true,
                        shape = ModernInnerShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subDraft,
                        onValueChange = { subDraft = it },
                        label = { Text("Subtitle (optional)") },
                        singleLine = true,
                        shape = ModernInnerShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateChapterHeader(safeIndex, titleDraft.trim(), subDraft.trim())
                        editingChapterHeader = false
                    },
                    shape = ModernPillShape
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingChapterHeader = false },
                    shape = ModernPillShape
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Focused Block Editor Sheet
    editingBlock?.let { blk ->
        val blockIdx = chapter.blocks.indexOfFirst { it.id == blk.id }
        var textDraft by rememberSaveable(blk.id) { mutableStateOf(blk.text) }
        var typeDraftName by rememberSaveable(blk.id) { mutableStateOf(blk.type.name) }
        val typeDraft = BlockType.entries.firstOrNull { it.name == typeDraftName } ?: blk.type
        val draftWordCount = remember(textDraft) {
            textDraft.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        }

        ModernModalSheet(
            title = "Edit block",
            subtitle = "Block ${blockIdx + 1} of ${chapter.blocks.size} · ${typeDraft.label}",
            icon = Icons.Rounded.EditNote,
            onDismiss = { editingBlockId = null },
            footer = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { editingBlockId = null },
                        modifier = Modifier.weight(1f),
                        shape = ModernPillShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onUpdateBlock(safeIndex, blk.id, textDraft, typeDraft)
                            editingBlockId = null
                        },
                        modifier = Modifier.weight(1.35f),
                        shape = ModernPillShape,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save block")
                    }
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModernSheetSectionLabel(text = "Block style")

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlockType.entries.forEach { bt ->
                        ModernPillChip(
                            label = bt.label,
                            selected = typeDraft == bt,
                            onClick = { typeDraftName = bt.name }
                        )
                    }
                }
            }

            if (typeDraft != BlockType.SCENE_BREAK) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = textDraft,
                        onValueChange = { textDraft = it },
                        label = { Text("Content") },
                        minLines = 5,
                        maxLines = 12,
                        shape = ModernInnerShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$draftWordCount ${if (draftWordCount == 1) "word" else "words"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${textDraft.length} characters",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Surface(
                    shape = ModernCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .height(3.dp)
                                .clip(ModernPillShape)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Text(
                            text = project.formatSettings.sceneBreakSymbol,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.54f)
                                .height(3.dp)
                                .clip(ModernPillShape)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Text(
                            text = "Centered ornamental scene break in print & Kindle exports.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Quick structural actions bar
            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            onAddBlock(safeIndex, blk.id, BlockType.PARAGRAPH)
                            editingBlockId = null
                        },
                        shape = ModernPillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Insert below", style = MaterialTheme.typography.labelLarge)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                onMoveBlock(safeIndex, blk.id, -1)
                                editingBlockId = null
                            },
                            enabled = blockIdx > 0,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Move block up",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onMoveBlock(safeIndex, blk.id, 1)
                                editingBlockId = null
                            },
                            enabled = blockIdx in 0 until chapter.blocks.lastIndex,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "Move block down",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = { pendingDeleteBlockId = blk.id },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete block",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Delete Chapter Confirmation
    pendingDeleteChapterIdx?.let { delIdx ->
        val chTitle = project.chapters.getOrNull(delIdx)?.title ?: "this chapter"
        AlertDialog(
            onDismissRequest = { pendingDeleteChapterIdx = null },
            shape = ModernDialogShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete chapter?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "Remove \"$chTitle\" from this manuscript? You can undo right after.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChapter(delIdx)
                        pendingDeleteChapterIdx = null
                        showChapterSheet = false
                    },
                    shape = ModernPillShape
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteChapterIdx = null },
                    shape = ModernPillShape
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Block Confirmation
    pendingDeleteBlockId?.let { delBlockId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBlockId = null },
            shape = ModernDialogShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete block?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "Remove this paragraph or element from the chapter?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBlock(safeIndex, delBlockId)
                        pendingDeleteBlockId = null
                        editingBlockId = null
                    },
                    shape = ModernPillShape
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteBlockId = null },
                    shape = ModernPillShape
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ManuscriptBlockRow(
    block: ContentBlock,
    displayFont: FontFamily,
    sceneBreakSymbol: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ModernInnerShape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        when (block.type) {
            BlockType.SUBHEADING -> {
                Text(
                    text = block.text.ifBlank { "(Tap to add subheading...)" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            BlockType.BLOCKQUOTE -> {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .clip(ModernPillShape)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = block.text.ifBlank { "(Tap to write quote...)" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = displayFont,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            BlockType.SCENE_BREAK -> {
                Text(
                    text = sceneBreakSymbol.ifBlank { "* * *" },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = displayFont,
                        textAlign = TextAlign.Center
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                )
            }
            BlockType.LIST_ITEM -> {
                Text(
                    text = "·  ${block.text.ifBlank { "(Tap to write item...)" }}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = displayFont),
                    color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            BlockType.PARAGRAPH -> {
                Text(
                    text = block.text.ifBlank { "(Tap to write paragraph...)" },
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = displayFont),
                    color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FormatAndLayoutControls(
    settings: FormatSettings,
    onApplyPreset: (PublishingPreset) -> Unit,
    onUpdateFormat: ((FormatSettings) -> FormatSettings) -> Unit,
    onPreviewFormat: ((FormatSettings) -> FormatSettings) -> Unit,
    onCommitFormatDrag: () -> Unit
) {
    var showMargins by rememberSaveable { mutableStateOf(false) }
    var showStructure by rememberSaveable { mutableStateOf(false) }

    val marginsSummary = String.format(
        Locale.US,
        "%.2f\" inner · %.2f\" outer · %.2f\" indent",
        settings.marginInnerInches,
        settings.marginOuterInches,
        settings.firstLineIndentInches
    )
    val structureSummary = buildList {
        if (settings.includeTitlePage) add("Title")
        if (settings.includeCopyrightPage) add("Copyright")
        if (settings.includeTableOfContents) add("TOC")
        if (settings.showPageNumbers) add("Pages")
    }.joinToString(" · ").ifBlank { "Minimal" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Publishing Presets
        item(key = "presets") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Preset",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PublishingPreset.entries.forEach { preset ->
                        val selected = settings.preset == preset
                        Surface(
                            modifier = Modifier
                                .width(148.dp)
                                .clip(ModernInnerShape)
                                .clickable { onApplyPreset(preset) },
                            shape = ModernInnerShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = if (selected) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = preset.shortLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = preset.trimSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Typography Tonal Card
        item(key = "typography") {
            Surface(
                modifier = Modifier.padding(horizontal = 20.dp),
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Typography", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookFontFamily.entries.forEach { family ->
                            val specimenFont = when (family) {
                                BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
                                BookFontFamily.MODERN_SANS -> GoogleSansFontFamily
                                BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
                            }
                            ModernPillChip(
                                label = family.displayName,
                                selected = settings.fontFamily == family,
                                onClick = { onUpdateFormat { it.copy(fontFamily = family) } },
                                fontFamily = specimenFont
                            )
                        }
                    }

                    SlidingAlignmentSelector(
                        selected = settings.textAlignment,
                        onSelect = { align -> onUpdateFormat { it.copy(textAlignment = align) } }
                    )

                    LabeledSlider(
                        label = "Font size",
                        valueText = String.format(Locale.US, "%.1f pt", settings.fontSizePt),
                        value = settings.fontSizePt,
                        range = 9f..16f,
                        onChange = { v -> onPreviewFormat { it.copy(fontSizePt = (v * 2f).roundToInt() / 2f) } },
                        onChangeFinished = onCommitFormatDrag
                    )

                    LabeledSlider(
                        label = "Line spacing",
                        valueText = String.format(Locale.US, "%.2f×", settings.lineSpacing),
                        value = settings.lineSpacing,
                        range = 1.0f..2.2f,
                        onChange = { v -> onPreviewFormat { it.copy(lineSpacing = (v * 20f).roundToInt() / 20f) } },
                        onChangeFinished = onCommitFormatDrag
                    )
                }
            }
        }

        // 3. Collapsible Margins & Indentation Card
        item(key = "margins_accordion") {
            ModernExpandableCard(
                title = "Margins & indentation",
                summary = marginsSummary,
                expanded = showMargins,
                onToggle = { showMargins = !showMargins },
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "Trim size: ${String.format(Locale.US, "%.2f", settings.pageWidthInches)}\" × ${String.format(Locale.US, "%.2f", settings.pageHeightInches)}\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LabeledSlider(
                    label = "Inner / gutter margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginInnerInches),
                    value = settings.marginInnerInches,
                    range = 0.25f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginInnerInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Outer margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginOuterInches),
                    value = settings.marginOuterInches,
                    range = 0.25f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginOuterInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Top margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginTopInches),
                    value = settings.marginTopInches,
                    range = 0.30f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginTopInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Bottom margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginBottomInches),
                    value = settings.marginBottomInches,
                    range = 0.30f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginBottomInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "First-line indent",
                    valueText = String.format(Locale.US, "%.2f in", settings.firstLineIndentInches),
                    value = settings.firstLineIndentInches,
                    range = 0.0f..0.60f,
                    onChange = { v -> onPreviewFormat { it.copy(firstLineIndentInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Paragraph spacing",
                    valueText = String.format(Locale.US, "%.0f pt", settings.paragraphSpacingPt),
                    value = settings.paragraphSpacingPt,
                    range = 0f..14f,
                    onChange = { v -> onPreviewFormat { it.copy(paragraphSpacingPt = v.roundToInt().toFloat()) } },
                    onChangeFinished = onCommitFormatDrag
                )
                SettingToggleRow(
                    title = "Mirror margins",
                    subtitle = "Swap inner and outer gutters on odd and even print pages",
                    checked = settings.mirrorMargins,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(mirrorMargins = c) } }
                )
                SettingToggleRow(
                    title = "Flush opening paragraph",
                    subtitle = "Remove first-line indent right after headings and breaks",
                    checked = settings.noIndentFirstParagraph,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(noIndentFirstParagraph = c) } }
                )
            }
        }

        // 4. Collapsible Book Structure & Front Matter Card
        item(key = "structure_accordion") {
            ModernExpandableCard(
                title = "Book structure & front matter",
                summary = structureSummary,
                expanded = showStructure,
                onToggle = { showStructure = !showStructure },
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                SettingToggleRow(
                    title = "Title page",
                    subtitle = "Book title, author, and publisher page",
                    checked = settings.includeTitlePage,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeTitlePage = c) } }
                )
                SettingToggleRow(
                    title = "Copyright page",
                    subtitle = "Publishing rights and ISBN notice",
                    checked = settings.includeCopyrightPage,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeCopyrightPage = c) } }
                )
                SettingToggleRow(
                    title = "Table of contents",
                    subtitle = "Hyperlinked EPUB contents and print contents page",
                    checked = settings.includeTableOfContents,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeTableOfContents = c) } }
                )
                SettingToggleRow(
                    title = "Running headers",
                    subtitle = "Title and chapter headers on body pages",
                    checked = settings.showRunningHeaders,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(showRunningHeaders = c) } }
                )
                SettingToggleRow(
                    title = "Page numbers",
                    subtitle = "Centered footer numbering on print pages",
                    checked = settings.showPageNumbers,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(showPageNumbers = c) } }
                )
                SettingToggleRow(
                    title = "Smart typography",
                    subtitle = "Curly quotes, em dashes, and ellipses",
                    checked = settings.useSmartTypography,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(useSmartTypography = c) } }
                )
                SettingToggleRow(
                    title = "Chapter drop caps (EPUB)",
                    subtitle = "Opening letter styling in reflowable e-books",
                    checked = settings.useDropCaps,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(useDropCaps = c) } }
                )

                Text(
                    text = "Scene break ornament",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("* * *", "#", "§", "—").forEach { sym ->
                        ModernPillChip(
                            label = sym,
                            selected = settings.sceneBreakSymbol == sym,
                            onClick = { onUpdateFormat { it.copy(sceneBreakSymbol = sym) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlidingAlignmentSelector(
    selected: BookTextAlignment,
    onSelect: (BookTextAlignment) -> Unit
) {
    val entries = BookTextAlignment.entries
    val selectedIndex = entries.indexOf(selected).coerceAtLeast(0)
    val isDark = LocalIsDarkTheme.current
    val thumbColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(ModernPillShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / entries.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "align_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(ModernPillShape)
                .background(thumbColor)
                .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, ModernPillShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            entries.forEach { align ->
                val isSelected = align == selected
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(ModernPillShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(align) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (align) {
                            BookTextAlignment.JUSTIFIED -> Icons.Rounded.FormatAlignJustify
                            BookTextAlignment.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                            BookTextAlignment.CENTER -> Icons.Rounded.FormatAlignCenter
                            BookTextAlignment.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                        },
                        contentDescription = align.label,
                        modifier = Modifier.size(18.dp),
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernExpandableCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = ModernCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModernHairline()
                    Spacer(modifier = Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onChangeFinished: () -> Unit
) {
    val clampedValue = value.coerceIn(range.start, range.endInclusive)
    val sliderState = rememberSliderState(
        value = clampedValue,
        steps = 0,
        trackRange = range
    )
    LaunchedEffect(clampedValue) {
        if (!sliderState.isDragging && sliderState.value != clampedValue) {
            sliderState.value = clampedValue
        }
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Slider(
            state = sliderState,
            onValueChange = { newValue ->
                sliderState.value = newValue
                onChange(newValue)
            },
            onValueChangeFinished = onChangeFinished
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
