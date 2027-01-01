package com.foliopress.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignJustify
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    MANUSCRIPT("Manuscript Text"),
    LAYOUT("Format & Margins")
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
    onOpenMetadata: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onGoToStudio: () -> Unit
) {
    val project = state.activeProject
    if (project == null) {
        EmptyManuscriptPlaceholder(
            title = "Nothing to Edit Yet",
            subtitle = "Import a document or load the sample manuscript first to manually edit chapters, text, margins, alignment, and fonts.",
            onAction = onGoToStudio
        )
        return
    }

    var subTab by remember { mutableStateOf(EditorSubTab.MANUSCRIPT) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tab switcher + Undo/Redo + Metadata
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                EditorSubTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = subTab == tab,
                        onClick = { subTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index, EditorSubTab.entries.size)
                    ) {
                        Text(tab.label, style = MaterialTheme.typography.labelMedium)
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
                onDeleteBlock = onDeleteBlock,
                onOpenMetadata = onOpenMetadata
            )
            EditorSubTab.LAYOUT -> FormatAndLayoutControls(
                settings = project.formatSettings,
                onApplyPreset = onApplyPreset,
                onUpdateFormat = onUpdateFormat
            )
        }
    }
}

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
    onDeleteBlock: (Int, String) -> Unit,
    onOpenMetadata: () -> Unit
) {
    val safeIndex = selectedChapterIndex.coerceIn(0, (project.chapters.size - 1).coerceAtLeast(0))
    val chapter = project.chapters.getOrNull(safeIndex) ?: return

    var editingBlock by remember { mutableStateOf<ContentBlock?>(null) }
    var editingChapterHeader by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Chapter selector bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenMetadata,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Book Info")
                }

                project.chapters.forEachIndexed { idx, ch ->
                    FilterChip(
                        selected = idx == safeIndex,
                        onClick = { onSelectChapter(idx) },
                        label = { Text("Ch ${idx + 1}") }
                    )
                }

                OutlinedButton(
                    onClick = onAddChapter,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chapter")
                }
            }
        }

        // Active Chapter Header Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CHAPTER ${safeIndex + 1} OF ${project.chapters.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text = chapter.title, style = MaterialTheme.typography.titleLarge)
                        if (chapter.subtitle.isNotBlank()) {
                            Text(
                                text = chapter.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { editingChapterHeader = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit chapter title")
                    }
                    if (safeIndex > 0) {
                        IconButton(onClick = { onMoveChapter(safeIndex, -1) }) {
                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move chapter earlier")
                        }
                    }
                    if (safeIndex < project.chapters.lastIndex) {
                        IconButton(onClick = { onMoveChapter(safeIndex, 1) }) {
                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move chapter later")
                        }
                    }
                    if (project.chapters.size > 1) {
                        IconButton(onClick = { onDeleteChapter(safeIndex) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete chapter")
                        }
                    }
                }
            }
        }

        // Content Blocks (Tap to manually edit)
        itemsIndexed(chapter.blocks, key = { _, b -> b.id }) { idx, block ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingBlock = block },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${block.type.label} · #${idx + 1}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            if (idx > 0) {
                                IconButton(
                                    onClick = { onMoveBlock(safeIndex, block.id, -1) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                }
                            }
                            if (idx < chapter.blocks.lastIndex) {
                                IconButton(
                                    onClick = { onMoveBlock(safeIndex, block.id, 1) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(
                                onClick = { editingBlock = block },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit text", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onDeleteBlock(safeIndex, block.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete block", modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    val displayFont = when (project.formatSettings.fontFamily) {
                        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
                        BookFontFamily.MODERN_SANS -> FontFamily.SansSerif
                        BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
                    }
                    Text(
                        text = block.text.ifBlank { "(Tap to write text...)" },
                        style = when (block.type) {
                            BlockType.SUBHEADING -> MaterialTheme.typography.titleMedium.copy(fontFamily = displayFont, fontWeight = FontWeight.Bold)
                            BlockType.BLOCKQUOTE -> MaterialTheme.typography.bodyMedium.copy(fontFamily = displayFont, fontStyle = FontStyle.Italic)
                            BlockType.SCENE_BREAK -> MaterialTheme.typography.titleMedium.copy(fontFamily = displayFont, textAlign = TextAlign.Center)
                            else -> MaterialTheme.typography.bodyMedium.copy(fontFamily = displayFont)
                        },
                        color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Quick Add Block bar at bottom of chapter
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddBlock(safeIndex, null, BlockType.PARAGRAPH) },
                    modifier = Modifier.weight(1f),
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
                    modifier = Modifier.weight(0.95f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Break")
                }
            }
        }
    }

    // Chapter Header Edit Dialog
    if (editingChapterHeader) {
        var titleDraft by remember(chapter) { mutableStateOf(chapter.title) }
        var subDraft by remember(chapter) { mutableStateOf(chapter.subtitle) }
        AlertDialog(
            onDismissRequest = { editingChapterHeader = false },
            title = { Text("Edit Chapter Heading") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Chapter Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subDraft,
                        onValueChange = { subDraft = it },
                        label = { Text("Chapter Subtitle (optional)") },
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

    // Block Text & Type Editor Dialog
    editingBlock?.let { blk ->
        var textDraft by remember(blk) { mutableStateOf(blk.text) }
        var typeDraft by remember(blk) { mutableStateOf(blk.type) }
        AlertDialog(
            onDismissRequest = { editingBlock = null },
            title = { Text("Edit Manuscript Block") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BlockType.entries.forEach { bt ->
                            FilterChip(
                                selected = typeDraft == bt,
                                onClick = { typeDraft = bt },
                                label = { Text(bt.label) }
                            )
                        }
                    }
                    if (typeDraft != BlockType.SCENE_BREAK) {
                        OutlinedTextField(
                            value = textDraft,
                            onValueChange = { textDraft = it },
                            label = { Text("Text Content") },
                            minLines = 5,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Scene break renders as centered \"${project.formatSettings.sceneBreakSymbol}\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateBlock(safeIndex, blk.id, textDraft, typeDraft)
                    editingBlock = null
                }) {
                    Text("Apply Edit")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onAddBlock(safeIndex, blk.id, BlockType.PARAGRAPH)
                        editingBlock = null
                    }) {
                        Text("+ Insert Below")
                    }
                    TextButton(onClick = { editingBlock = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun FormatAndLayoutControls(
    settings: FormatSettings,
    onApplyPreset: (PublishingPreset) -> Unit,
    onUpdateFormat: ((FormatSettings) -> FormatSettings) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Publishing Presets
        item {
            SettingsCard(
                title = "Publishing Presets",
                subtitle = "Switch instantly between Kindle/KDP e-book, paperback trims, and standard print manuscript."
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PublishingPreset.entries.forEach { preset ->
                        val selected = settings.preset == preset
                        Surface(
                            modifier = Modifier
                                .width(158.dp)
                                .clickable { onApplyPreset(preset) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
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
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Font & Alignment
        item {
            SettingsCard(
                title = "Font & Text Alignment",
                subtitle = "Customize typeface, size, line spacing, and paragraph justification."
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Font Family Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Font Family", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BookFontFamily.entries.forEach { family ->
                                val selected = settings.fontFamily == family
                                FilterChip(
                                    selected = selected,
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
                    }

                    // Alignment Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Paragraph Alignment", style = MaterialTheme.typography.labelMedium)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            BookTextAlignment.entries.forEachIndexed { idx, align ->
                                SegmentedButton(
                                    selected = settings.textAlignment == align,
                                    onClick = { onUpdateFormat { it.copy(textAlignment = align) } },
                                    shape = SegmentedButtonDefaults.itemShape(idx, BookTextAlignment.entries.size),
                                    icon = {
                                        Icon(
                                            imageVector = when (align) {
                                                BookTextAlignment.JUSTIFIED -> Icons.Outlined.FormatAlignJustify
                                                BookTextAlignment.LEFT -> Icons.AutoMirrored.Outlined.FormatAlignLeft
                                                BookTextAlignment.CENTER -> Icons.Outlined.FormatAlignCenter
                                                BookTextAlignment.RIGHT -> Icons.AutoMirrored.Outlined.FormatAlignRight
                                            },
                                            contentDescription = align.label,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                ) {
                                    Text(align.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    LabeledSlider(
                        label = "Font Size",
                        valueText = String.format(Locale.US, "%.1f pt", settings.fontSizePt),
                        value = settings.fontSizePt,
                        range = 9f..16f,
                        onChange = { v -> onUpdateFormat { it.copy(fontSizePt = (v * 2f).roundToInt() / 2f) } }
                    )

                    LabeledSlider(
                        label = "Line Spacing",
                        valueText = String.format(Locale.US, "%.2f×", settings.lineSpacing),
                        value = settings.lineSpacing,
                        range = 1.0f..2.2f,
                        onChange = { v -> onUpdateFormat { it.copy(lineSpacing = (v * 20f).roundToInt() / 20f) } }
                    )
                }
            }
        }

        // 3. Margins & Page Geometry
        item {
            SettingsCard(
                title = "Margins & Indentation",
                subtitle = "Trim: ${String.format(Locale.US, "%.2f", settings.pageWidthInches)}\" × ${String.format(Locale.US, "%.2f", settings.pageHeightInches)}\""
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledSlider(
                        label = "Inner / Gutter Margin",
                        valueText = String.format(Locale.US, "%.2f in", settings.marginInnerInches),
                        value = settings.marginInnerInches,
                        range = 0.25f..1.50f,
                        onChange = { v -> onUpdateFormat { it.copy(marginInnerInches = (v * 20f).roundToInt() / 20f) } }
                    )
                    LabeledSlider(
                        label = "Outer Margin",
                        valueText = String.format(Locale.US, "%.2f in", settings.marginOuterInches),
                        value = settings.marginOuterInches,
                        range = 0.25f..1.50f,
                        onChange = { v -> onUpdateFormat { it.copy(marginOuterInches = (v * 20f).roundToInt() / 20f) } }
                    )
                    LabeledSlider(
                        label = "Top Margin",
                        valueText = String.format(Locale.US, "%.2f in", settings.marginTopInches),
                        value = settings.marginTopInches,
                        range = 0.30f..1.50f,
                        onChange = { v -> onUpdateFormat { it.copy(marginTopInches = (v * 20f).roundToInt() / 20f) } }
                    )
                    LabeledSlider(
                        label = "Bottom Margin",
                        valueText = String.format(Locale.US, "%.2f in", settings.marginBottomInches),
                        value = settings.marginBottomInches,
                        range = 0.30f..1.50f,
                        onChange = { v -> onUpdateFormat { it.copy(marginBottomInches = (v * 20f).roundToInt() / 20f) } }
                    )
                    LabeledSlider(
                        label = "First-Line Indent",
                        valueText = String.format(Locale.US, "%.2f in", settings.firstLineIndentInches),
                        value = settings.firstLineIndentInches,
                        range = 0.0f..0.60f,
                        onChange = { v -> onUpdateFormat { it.copy(firstLineIndentInches = (v * 20f).roundToInt() / 20f) } }
                    )
                    LabeledSlider(
                        label = "Paragraph Spacing",
                        valueText = String.format(Locale.US, "%.0f pt", settings.paragraphSpacingPt),
                        value = settings.paragraphSpacingPt,
                        range = 0f..14f,
                        onChange = { v -> onUpdateFormat { it.copy(paragraphSpacingPt = v.roundToInt().toFloat()) } }
                    )

                    SettingToggleRow(
                        title = "Mirror Margins (KDP Print Gutter)",
                        subtitle = "Swap inner/outer margins on odd & even pages for binding",
                        checked = settings.mirrorMargins,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(mirrorMargins = c) } }
                    )
                    SettingToggleRow(
                        title = "No Indent on Opening Paragraph",
                        subtitle = "Standard book style removes indent right after headings & breaks",
                        checked = settings.noIndentFirstParagraph,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(noIndentFirstParagraph = c) } }
                    )
                }
            }
        }

        // 4. Book Front Matter & Publishing Extras
        item {
            SettingsCard(
                title = "Book Publishing Structure",
                subtitle = "Configure front matter, running headers, page numbers, and typography rules."
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingToggleRow(
                        title = "Include Title Page",
                        subtitle = "Dedicated half/full title page with author & publisher",
                        checked = settings.includeTitlePage,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(includeTitlePage = c) } }
                    )
                    SettingToggleRow(
                        title = "Include Copyright Page",
                        subtitle = "Standard publishing rights & ISBN notice",
                        checked = settings.includeCopyrightPage,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(includeCopyrightPage = c) } }
                    )
                    SettingToggleRow(
                        title = "Include Table of Contents",
                        subtitle = "Hyperlinked EPUB TOC & numbered print Contents page",
                        checked = settings.includeTableOfContents,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(includeTableOfContents = c) } }
                    )
                    SettingToggleRow(
                        title = "Running Headers",
                        subtitle = "Book title & chapter title in page header (suppressed on chapter starts)",
                        checked = settings.showRunningHeaders,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(showRunningHeaders = c) } }
                    )
                    SettingToggleRow(
                        title = "Page Numbers",
                        subtitle = "Centered footer page numbering on print pages",
                        checked = settings.showPageNumbers,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(showPageNumbers = c) } }
                    )
                    SettingToggleRow(
                        title = "Smart Book Typography",
                        subtitle = "Detect & convert straight quotes, double hyphens, and ellipses",
                        checked = settings.useSmartTypography,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(useSmartTypography = c) } }
                    )
                    SettingToggleRow(
                        title = "Chapter Drop Caps (EPUB)",
                        subtitle = "Large decorative first letter on chapter opening paragraphs",
                        checked = settings.useDropCaps,
                        onCheckedChange = { c -> onUpdateFormat { it.copy(useDropCaps = c) } }
                    )

                    Spacer(modifier = Modifier.height(4.dp))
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
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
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
                valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            state = sliderState,
            onValueChange = { newValue ->
                sliderState.value = newValue
                onChange(newValue)
            }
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
