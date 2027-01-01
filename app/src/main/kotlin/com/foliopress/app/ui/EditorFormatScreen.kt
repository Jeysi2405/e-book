package com.foliopress.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignJustify
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.FormatSettings
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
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
            title = "Nothing to Edit",
            subtitle = "Open a manuscript in Books to write chapters and customize your book typography.",
            onAction = onGoToStudio
        )
        return
    }

    var subTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val subTab = EditorSubTab.entries.getOrElse(subTabIndex) { EditorSubTab.MANUSCRIPT }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                EditorSubTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = subTab == tab,
                        onClick = { subTabIndex = index },
                        shape = SegmentedButtonDefaults.itemShape(index, EditorSubTab.entries.size)
                    ) {
                        Text(tab.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            IconButton(onClick = onUndo, enabled = state.canUndo) {
                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = onRedo, enabled = state.canRedo) {
                Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
            }
        }

        when (subTab) {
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
        BookFontFamily.MODERN_SANS -> FontFamily.SansSerif
        BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Single Clean Chapter Picker Bar
        item(key = "chapter_picker") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showChapterSheet = true }
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CHAPTER ${safeIndex + 1} OF ${project.chapters.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Switch chapters",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(onClick = { editingChapterHeader = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit chapter heading")
                    }
                }
            }
        }

        // Paper-Style Chapter Sheet (Tap any block to edit)
        item(key = "chapter_paper") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingChapterHeader = true }
                            .padding(bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = displayFont),
                            textAlign = TextAlign.Center
                        )
                        if (chapter.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = chapter.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = displayFont,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    chapter.blocks.forEachIndexed { idx, block ->
                        ManuscriptBlockRow(
                            block = block,
                            displayFont = displayFont,
                            sceneBreakSymbol = project.formatSettings.sceneBreakSymbol,
                            onClick = { editingBlockId = block.id }
                        )
                        if (idx < chapter.blocks.lastIndex) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        // Quiet Add-Block Actions
        item(key = "add_block_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddBlock(safeIndex, null, BlockType.PARAGRAPH) },
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Paragraph")
                }
                OutlinedButton(
                    onClick = { onAddBlock(safeIndex, null, BlockType.SUBHEADING) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Subhead")
                }
                OutlinedButton(
                    onClick = { onAddBlock(safeIndex, null, BlockType.SCENE_BREAK) },
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Break")
                }
            }
        }
    }

    // Chapter Manager Bottom Sheet
    if (showChapterSheet) {
        ModalBottomSheet(onDismissRequest = { showChapterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Chapters (${project.chapters.size})", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(4.dp))

                project.chapters.forEachIndexed { idx, ch ->
                    val isCurrent = idx == safeIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectChapter(idx)
                                showChapterSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ch.blocks.size} blocks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveChapter(idx, -1) }) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move chapter up")
                                }
                            }
                            if (idx < project.chapters.lastIndex) {
                                IconButton(onClick = { onMoveChapter(idx, 1) }) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move chapter down")
                                }
                            }
                            if (project.chapters.size > 1) {
                                IconButton(onClick = { pendingDeleteChapterIdx = idx }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete chapter",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        onAddChapter()
                        showChapterSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Chapter")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Chapter Header Edit Dialog
    if (editingChapterHeader) {
        var titleDraft by rememberSaveable(chapter.id) { mutableStateOf(chapter.title) }
        var subDraft by rememberSaveable(chapter.id) { mutableStateOf(chapter.subtitle) }
        AlertDialog(
            onDismissRequest = { editingChapterHeader = false },
            title = { Text("Chapter Heading") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subDraft,
                        onValueChange = { subDraft = it },
                        label = { Text("Subtitle (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateChapterHeader(safeIndex, titleDraft.trim(), subDraft.trim())
                    editingChapterHeader = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingChapterHeader = false }) { Text("Cancel") }
            }
        )
    }

    // Focused Block Editor Sheet
    editingBlock?.let { blk ->
        val blockIdx = chapter.blocks.indexOfFirst { it.id == blk.id }
        var textDraft by rememberSaveable(blk.id) { mutableStateOf(blk.text) }
        var typeDraftName by rememberSaveable(blk.id) { mutableStateOf(blk.type.name) }
        val typeDraft = BlockType.entries.firstOrNull { it.name == typeDraftName } ?: blk.type

        ModalBottomSheet(onDismissRequest = { editingBlockId = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit Block", style = MaterialTheme.typography.headlineSmall)

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BlockType.entries.forEach { bt ->
                        FilterChip(
                            selected = typeDraft == bt,
                            onClick = { typeDraftName = bt.name },
                            label = { Text(bt.label) }
                        )
                    }
                }

                if (typeDraft != BlockType.SCENE_BREAK) {
                    OutlinedTextField(
                        value = textDraft,
                        onValueChange = { textDraft = it },
                        label = { Text("Text") },
                        minLines = 5,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Text(
                            text = "Renders as centered \"${project.formatSettings.sceneBreakSymbol}\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { editingBlockId = null },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onUpdateBlock(safeIndex, blk.id, textDraft, typeDraft)
                            editingBlockId = null
                        },
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onAddBlock(safeIndex, blk.id, BlockType.PARAGRAPH)
                            editingBlockId = null
                        }
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Insert Below")
                    }
                    Row {
                        IconButton(
                            onClick = {
                                onMoveBlock(safeIndex, blk.id, -1)
                                editingBlockId = null
                            },
                            enabled = blockIdx > 0
                        ) {
                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move block up")
                        }
                        IconButton(
                            onClick = {
                                onMoveBlock(safeIndex, blk.id, 1)
                                editingBlockId = null
                            },
                            enabled = blockIdx in 0 until chapter.blocks.lastIndex
                        ) {
                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move block down")
                        }
                        IconButton(onClick = { pendingDeleteBlockId = blk.id }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete block",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Delete Chapter Confirmation
    pendingDeleteChapterIdx?.let { delIdx ->
        val chTitle = project.chapters.getOrNull(delIdx)?.title ?: "this chapter"
        AlertDialog(
            onDismissRequest = { pendingDeleteChapterIdx = null },
            title = { Text("Delete chapter?") },
            text = { Text("Remove \"$chTitle\" from this manuscript? You can undo right after.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteChapter(delIdx)
                    pendingDeleteChapterIdx = null
                    showChapterSheet = false
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteChapterIdx = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Block Confirmation
    pendingDeleteBlockId?.let { delBlockId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBlockId = null },
            title = { Text("Delete block?") },
            text = { Text("Remove this paragraph or element from the chapter?") },
            confirmButton = {
                Button(onClick = {
                    onDeleteBlock(safeIndex, delBlockId)
                    pendingDeleteBlockId = null
                    editingBlockId = null
                }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBlockId = null }) { Text("Cancel") }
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
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        when (block.type) {
            BlockType.SUBHEADING -> {
                Text(
                    text = block.text.ifBlank { "(Tap to add subheading...)" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            BlockType.BLOCKQUOTE -> {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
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
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }
            BlockType.LIST_ITEM -> {
                Text(
                    text = "•  ${block.text.ifBlank { "(Tap to write item...)" }}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = displayFont),
                    color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            BlockType.PARAGRAPH -> {
                Text(
                    text = block.text.ifBlank { "(Tap to write paragraph...)" },
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = displayFont),
                    color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Publishing Presets (Always visible)
        item(key = "presets") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Preset",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PublishingPreset.entries.forEach { preset ->
                        val selected = settings.preset == preset
                        Surface(
                            modifier = Modifier
                                .width(148.dp)
                                .clickable { onApplyPreset(preset) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            shadowElevation = if (selected) 0.dp else 1.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = preset.shortLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = preset.trimSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Typography Essentials (Always visible)
        item(key = "typography") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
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
                            FilterChip(
                                selected = settings.fontFamily == family,
                                onClick = { onUpdateFormat { it.copy(fontFamily = family) } },
                                label = {
                                    Text(
                                        text = family.displayName,
                                        fontFamily = when (family) {
                                            BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
                                            BookFontFamily.MODERN_SANS -> FontFamily.SansSerif
                                            BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
                                        }
                                    )
                                }
                            )
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        BookTextAlignment.entries.forEachIndexed { idx, align ->
                            SegmentedButton(
                                selected = settings.textAlignment == align,
                                onClick = { onUpdateFormat { it.copy(textAlignment = align) } },
                                shape = SegmentedButtonDefaults.itemShape(idx, BookTextAlignment.entries.size),
                                icon = {}
                            ) {
                                Icon(
                                    imageVector = when (align) {
                                        BookTextAlignment.JUSTIFIED -> Icons.Outlined.FormatAlignJustify
                                        BookTextAlignment.LEFT -> Icons.AutoMirrored.Outlined.FormatAlignLeft
                                        BookTextAlignment.CENTER -> Icons.Outlined.FormatAlignCenter
                                        BookTextAlignment.RIGHT -> Icons.AutoMirrored.Outlined.FormatAlignRight
                                    },
                                    contentDescription = align.label,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    LabeledSlider(
                        label = "Font Size",
                        valueText = String.format(Locale.US, "%.1f pt", settings.fontSizePt),
                        value = settings.fontSizePt,
                        range = 9f..16f,
                        onChange = { v -> onPreviewFormat { it.copy(fontSizePt = (v * 2f).roundToInt() / 2f) } },
                        onChangeFinished = onCommitFormatDrag
                    )

                    LabeledSlider(
                        label = "Line Spacing",
                        valueText = String.format(Locale.US, "%.2f×", settings.lineSpacing),
                        value = settings.lineSpacing,
                        range = 1.0f..2.2f,
                        onChange = { v -> onPreviewFormat { it.copy(lineSpacing = (v * 20f).roundToInt() / 20f) } },
                        onChangeFinished = onCommitFormatDrag
                    )
                }
            }
        }

        // 3. Expandable Margins & Indentation
        item(key = "margins_accordion") {
            ExpandableSettingsSection(
                title = "Margins & Indentation",
                summary = marginsSummary,
                expanded = showMargins,
                onToggle = { showMargins = !showMargins }
            ) {
                Text(
                    text = "Trim size: ${String.format(Locale.US, "%.2f", settings.pageWidthInches)}\" × ${String.format(Locale.US, "%.2f", settings.pageHeightInches)}\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LabeledSlider(
                    label = "Inner / Gutter Margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginInnerInches),
                    value = settings.marginInnerInches,
                    range = 0.25f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginInnerInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Outer Margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginOuterInches),
                    value = settings.marginOuterInches,
                    range = 0.25f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginOuterInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Top Margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginTopInches),
                    value = settings.marginTopInches,
                    range = 0.30f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginTopInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Bottom Margin",
                    valueText = String.format(Locale.US, "%.2f in", settings.marginBottomInches),
                    value = settings.marginBottomInches,
                    range = 0.30f..1.50f,
                    onChange = { v -> onPreviewFormat { it.copy(marginBottomInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "First-Line Indent",
                    valueText = String.format(Locale.US, "%.2f in", settings.firstLineIndentInches),
                    value = settings.firstLineIndentInches,
                    range = 0.0f..0.60f,
                    onChange = { v -> onPreviewFormat { it.copy(firstLineIndentInches = (v * 20f).roundToInt() / 20f) } },
                    onChangeFinished = onCommitFormatDrag
                )
                LabeledSlider(
                    label = "Paragraph Spacing",
                    valueText = String.format(Locale.US, "%.0f pt", settings.paragraphSpacingPt),
                    value = settings.paragraphSpacingPt,
                    range = 0f..14f,
                    onChange = { v -> onPreviewFormat { it.copy(paragraphSpacingPt = v.roundToInt().toFloat()) } },
                    onChangeFinished = onCommitFormatDrag
                )
                SettingToggleRow(
                    title = "Mirror Margins",
                    subtitle = "Swap inner/outer gutters on odd & even print pages",
                    checked = settings.mirrorMargins,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(mirrorMargins = c) } }
                )
                SettingToggleRow(
                    title = "No Indent on Opening Paragraph",
                    subtitle = "Flush-left first paragraph after headings and breaks",
                    checked = settings.noIndentFirstParagraph,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(noIndentFirstParagraph = c) } }
                )
            }
        }

        // 4. Expandable Book Structure & Extras
        item(key = "structure_accordion") {
            ExpandableSettingsSection(
                title = "Book Structure & Front Matter",
                summary = structureSummary,
                expanded = showStructure,
                onToggle = { showStructure = !showStructure }
            ) {
                SettingToggleRow(
                    title = "Title Page",
                    subtitle = "Book title, author, and publisher page",
                    checked = settings.includeTitlePage,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeTitlePage = c) } }
                )
                SettingToggleRow(
                    title = "Copyright Page",
                    subtitle = "Publishing rights and ISBN notice",
                    checked = settings.includeCopyrightPage,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeCopyrightPage = c) } }
                )
                SettingToggleRow(
                    title = "Table of Contents",
                    subtitle = "Hyperlinked EPUB TOC and print contents page",
                    checked = settings.includeTableOfContents,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeTableOfContents = c) } }
                )
                SettingToggleRow(
                    title = "Running Headers",
                    subtitle = "Title and chapter headers on body pages",
                    checked = settings.showRunningHeaders,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(showRunningHeaders = c) } }
                )
                SettingToggleRow(
                    title = "Page Numbers",
                    subtitle = "Centered footer numbering on print pages",
                    checked = settings.showPageNumbers,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(showPageNumbers = c) } }
                )
                SettingToggleRow(
                    title = "Smart Book Typography",
                    subtitle = "Curly quotes, em-dashes, and ellipses",
                    checked = settings.useSmartTypography,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(useSmartTypography = c) } }
                )
                SettingToggleRow(
                    title = "Chapter Drop Caps (EPUB)",
                    subtitle = "Decorative opening letter in e-books",
                    checked = settings.useDropCaps,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(useDropCaps = c) } }
                )

                Text("Scene Break Ornament", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("* * *", "#", "§", "—").forEach { sym ->
                        FilterChip(
                            selected = settings.sceneBreakSymbol == sym,
                            onClick = { onUpdateFormat { it.copy(sceneBreakSymbol = sym) } },
                            label = { Text(sym) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableSettingsSection(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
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
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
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
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                color = MaterialTheme.colorScheme.primary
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
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
