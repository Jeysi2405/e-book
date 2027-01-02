package com.foliopress.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.ShortText
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.FormatSettings
import com.foliopress.app.domain.ManuscriptChapter
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.ui.theme.GoogleSansFontFamily
import com.foliopress.app.ui.theme.LocalIsDarkTheme
import java.util.Locale
import kotlin.math.roundToInt

private val EditorCanvasShape = RoundedCornerShape(22.dp)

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
            onAction = onGoToStudio,
            icon = Icons.Rounded.EditNote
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EditorHistoryButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        enabled = state.canUndo,
                        onClick = onUndo
                    )
                    EditorHistoryButton(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        enabled = state.canRedo,
                        onClick = onRedo
                    )
                }
            }
        )

        AnimatedContent(
            targetState = subTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(170)) togetherWith fadeOut(animationSpec = tween(120))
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

@Composable
private fun EditorHistoryButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
                },
                modifier = Modifier.size(18.dp)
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
    val chapterWords = remember(chapter) { countChapterWords(chapter) }

    val displayFont = remember(project.formatSettings.fontFamily) {
        resolveBookDisplayFont(project.formatSettings.fontFamily)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Unified Chapter Navigator Strip
        item(key = "chapter_navigator") {
            ChapterNavigatorStrip(
                chapterIndex = safeIndex,
                totalChapters = project.chapters.size,
                chapterTitle = chapter.title,
                wordCount = chapterWords,
                blockCount = chapter.blocks.size,
                onOpenChapterSheet = { showChapterSheet = true },
                onPreviousChapter = if (safeIndex > 0) {
                    { onSelectChapter(safeIndex - 1) }
                } else {
                    null
                },
                onNextChapter = if (safeIndex < project.chapters.lastIndex) {
                    { onSelectChapter(safeIndex + 1) }
                } else {
                    null
                }
            )
        }

        // Tactile Editorial Paper Sheet
        item(key = "manuscript_sheet") {
            Surface(
                shape = EditorCanvasShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    // Chapter Heading Section
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ModernInnerShape)
                            .clickable { editingChapterHeader = true }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "CHAPTER ${formatChapterBadgeNumber(safeIndex)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit chapter heading",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier.size(12.dp)
                            )
                        }

                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = displayFont),
                            textAlign = TextAlign.Center
                        )

                        if (chapter.subtitle.isNotBlank()) {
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

                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (chapter.blocks.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Blank chapter",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Use the dock below to add your opening paragraph or subheading.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chapter.blocks.forEachIndexed { idx, block ->
                                val prevType = chapter.blocks.getOrNull(idx - 1)?.type
                                val shouldIndent = block.type == BlockType.PARAGRAPH &&
                                    project.formatSettings.firstLineIndentInches > 0.04f &&
                                    !(project.formatSettings.noIndentFirstParagraph &&
                                        (idx == 0 || prevType == BlockType.SUBHEADING || prevType == BlockType.SCENE_BREAK))

                                ManuscriptBlockRow(
                                    block = block,
                                    displayFont = displayFont,
                                    sceneBreakSymbol = project.formatSettings.sceneBreakSymbol,
                                    applyFirstLineIndent = shouldIndent,
                                    onClick = { editingBlockId = block.id }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Modern Quick-Insert Block Dock
        item(key = "add_block_dock") {
            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ADD TO CHAPTER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickInsertChip(
                            label = "Paragraph",
                            icon = Icons.AutoMirrored.Rounded.ShortText,
                            onClick = { onAddBlock(safeIndex, null, BlockType.PARAGRAPH) }
                        )
                        QuickInsertChip(
                            label = "Subhead",
                            icon = Icons.Rounded.Title,
                            onClick = { onAddBlock(safeIndex, null, BlockType.SUBHEADING) }
                        )
                        QuickInsertChip(
                            label = "Quote",
                            icon = Icons.Rounded.FormatQuote,
                            onClick = { onAddBlock(safeIndex, null, BlockType.BLOCKQUOTE) }
                        )
                        QuickInsertChip(
                            label = "Scene break",
                            icon = Icons.Rounded.HorizontalRule,
                            onClick = { onAddBlock(safeIndex, null, BlockType.SCENE_BREAK) }
                        )
                    }
                }
            }
        }
    }

    // Chapter Manager Bottom Sheet
    if (showChapterSheet) {
        val totalBookWords = remember(project.chapters) {
            project.chapters.sumOf { countChapterWords(it) }
        }
        val totalBookBlocks = remember(project.chapters) {
            project.chapters.sumOf { it.blocks.size }
        }

        ModernModalSheet(
            title = "Chapters",
            subtitle = "Tap any chapter to jump, or reorder structure",
            icon = Icons.Rounded.AutoStories,
            headerBadge = "${project.chapters.size} total",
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
            // Book structure telemetry bar
            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChapterSheetMetric(
                        value = "${project.chapters.size}",
                        label = if (project.chapters.size == 1) "Chapter" else "Chapters",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(22.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    ChapterSheetMetric(
                        value = formatCompactWordCount(totalBookWords),
                        label = "Words",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(22.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    ChapterSheetMetric(
                        value = "$totalBookBlocks",
                        label = "Blocks",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSheetSectionLabel(text = "Manuscript outline")

                Surface(
                    shape = ModernGroupCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        project.chapters.forEachIndexed { idx, ch ->
                            val isCurrent = idx == safeIndex
                            val chWords = remember(ch) { countChapterWords(ch) }
                            val indexLabel = String.format(Locale.US, "%02d", idx + 1)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    )
                                    .clickable {
                                        onSelectChapter(idx)
                                        showChapterSheet = false
                                    }
                                    .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrent) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .border(
                                            width = if (isCurrent) 0.dp else 0.75.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = indexLabel,
                                        style = MaterialTheme.typography.labelSmall,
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
                                            text = ch.title.ifBlank { "Untitled Chapter" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isCurrent) {
                                            Surface(
                                                shape = ModernPillShape,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = "Active",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${ch.blocks.size} ${if (ch.blocks.size == 1) "block" else "blocks"} · ${formatCompactWordCount(chWords)} words",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (idx > 0) {
                                        ModernCircleIconButton(
                                            icon = Icons.Rounded.ArrowUpward,
                                            contentDescription = "Move chapter up",
                                            onClick = { onMoveChapter(idx, -1) },
                                            size = 30.dp,
                                            iconSize = 15.dp
                                        )
                                    }
                                    if (idx < project.chapters.lastIndex) {
                                        ModernCircleIconButton(
                                            icon = Icons.Rounded.ArrowDownward,
                                            contentDescription = "Move chapter down",
                                            onClick = { onMoveChapter(idx, 1) },
                                            size = 30.dp,
                                            iconSize = 15.dp
                                        )
                                    }
                                    if (project.chapters.size > 1) {
                                        ModernCircleIconButton(
                                            icon = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete chapter",
                                            destructive = true,
                                            onClick = { pendingDeleteChapterIdx = idx },
                                            size = 30.dp,
                                            iconSize = 15.dp
                                        )
                                    }
                                }
                            }
                            if (idx < project.chapters.lastIndex) {
                                ModernHairline(modifier = Modifier.padding(start = 58.dp, end = 14.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Chapter Heading Bottom Sheet
    if (editingChapterHeader) {
        var titleDraft by rememberSaveable(chapter.id) { mutableStateOf(chapter.title) }
        var subDraft by rememberSaveable(chapter.id) { mutableStateOf(chapter.subtitle) }
        val focusManager = LocalFocusManager.current
        val textFieldColors = modernOutlinedTextFieldColors()
        val chapterOrdinal = String.format(Locale.US, "%02d", safeIndex + 1)

        ModernModalSheet(
            title = "Chapter heading",
            subtitle = "Chapter ${safeIndex + 1} of ${project.chapters.size}",
            icon = Icons.Rounded.Title,
            onDismiss = { editingChapterHeader = false },
            footer = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { editingChapterHeader = false },
                        modifier = Modifier.weight(1f),
                        shape = ModernPillShape,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onUpdateChapterHeader(safeIndex, titleDraft.trim(), subDraft.trim())
                            editingChapterHeader = false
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
                        Text("Save heading")
                    }
                }
            }
        ) {
            // Live typeset chapter masthead preview
            Surface(
                shape = ModernHeroCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "CHAPTER $chapterOrdinal",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = titleDraft.trim().ifBlank { "Untitled Chapter" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = displayFont,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subDraft.isNotBlank()) {
                        Text(
                            text = subDraft.trim(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = displayFont,
                                fontStyle = FontStyle.Italic
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModernSheetSectionLabel(text = "Heading text")
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Chapter title") },
                    singleLine = true,
                    shape = ModernInnerShape,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(titleDraft.length)
                )
                OutlinedTextField(
                    value = subDraft,
                    onValueChange = { subDraft = it },
                    label = { Text("Subtitle (optional)") },
                    singleLine = true,
                    shape = ModernInnerShape,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(subDraft.length)
                )
            }
        }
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
        val textFieldColors = modernOutlinedTextFieldColors()

        ModernModalSheet(
            title = "Edit block",
            subtitle = "Block ${blockIdx + 1} of ${chapter.blocks.size} · ${typeDraft.label}",
            icon = Icons.Rounded.EditNote,
            headerBadge = if (typeDraft == BlockType.SCENE_BREAK) "Ornament" else "${draftWordCount}w",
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
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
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
                        BlockTypeStyleChip(
                            type = bt,
                            selected = typeDraft == bt,
                            onClick = { typeDraftName = bt.name }
                        )
                    }
                }
            }

            if (typeDraft != BlockType.SCENE_BREAK) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = textDraft,
                        onValueChange = { textDraft = it },
                        label = { Text("Content") },
                        minLines = 5,
                        maxLines = 12,
                        shape = ModernInnerShape,
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewOnFocus(textDraft.length)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "$draftWordCount ${if (draftWordCount == 1) "word" else "words"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "${textDraft.length} characters",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = ModernHeroCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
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
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = displayFont),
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
                shape = ModernGroupCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Insert below", style = MaterialTheme.typography.labelLarge)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ModernCircleIconButton(
                            icon = Icons.Rounded.ArrowUpward,
                            contentDescription = "Move block up",
                            enabled = blockIdx > 0,
                            onClick = {
                                onMoveBlock(safeIndex, blk.id, -1)
                                editingBlockId = null
                            }
                        )
                        ModernCircleIconButton(
                            icon = Icons.Rounded.ArrowDownward,
                            contentDescription = "Move block down",
                            enabled = blockIdx in 0 until chapter.blocks.lastIndex,
                            onClick = {
                                onMoveBlock(safeIndex, blk.id, 1)
                                editingBlockId = null
                            }
                        )
                        ModernCircleIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete block",
                            destructive = true,
                            onClick = { pendingDeleteBlockId = blk.id }
                        )
                    }
                }
            }
        }
    }

    // Delete Chapter Confirmation Sheet
    pendingDeleteChapterIdx?.let { delIdx ->
        val targetChapter = project.chapters.getOrNull(delIdx)
        val chTitle = targetChapter?.title?.ifBlank { "Untitled Chapter" } ?: "this chapter"
        val chWords = remember(targetChapter) { targetChapter?.let { countChapterWords(it) } ?: 0 }
        val chBlocks = targetChapter?.blocks?.size ?: 0

        ModernConfirmationSheet(
            title = "Delete chapter?",
            subtitle = "You can undo right after deleting",
            icon = Icons.Rounded.DeleteOutline,
            confirmLabel = "Delete chapter",
            confirmIcon = Icons.Rounded.DeleteOutline,
            destructive = true,
            onConfirm = {
                onDeleteChapter(delIdx)
                pendingDeleteChapterIdx = null
                showChapterSheet = false
            },
            onDismiss = { pendingDeleteChapterIdx = null }
        ) {
            Surface(
                shape = ModernGroupCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = String.format(Locale.US, "%02d", delIdx + 1),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = chTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$chBlocks ${if (chBlocks == 1) "block" else "blocks"} · ${formatCompactWordCount(chWords)} words",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Delete Block Confirmation Sheet
    pendingDeleteBlockId?.let { delBlockId ->
        val targetBlock = remember(chapter.blocks, delBlockId) {
            chapter.blocks.firstOrNull { it.id == delBlockId }
        }

        ModernConfirmationSheet(
            title = "Delete block?",
            subtitle = "You can undo right after deleting",
            icon = Icons.Rounded.DeleteOutline,
            confirmLabel = "Delete block",
            confirmIcon = Icons.Rounded.DeleteOutline,
            destructive = true,
            onConfirm = {
                onDeleteBlock(safeIndex, delBlockId)
                pendingDeleteBlockId = null
                editingBlockId = null
            },
            onDismiss = { pendingDeleteBlockId = null }
        ) {
            Surface(
                shape = ModernGroupCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (targetBlock != null) {
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = targetBlock.type.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = if (targetBlock.type == BlockType.SCENE_BREAK) {
                                "Ornamental scene break (${project.formatSettings.sceneBreakSymbol})"
                            } else {
                                targetBlock.text.trim().ifBlank { "Empty block" }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Remove this paragraph or element from the chapter?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterSheetMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun BlockTypeStyleChip(
    type: BlockType,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon = when (type) {
        BlockType.PARAGRAPH -> Icons.AutoMirrored.Rounded.ShortText
        BlockType.SUBHEADING -> Icons.Rounded.Title
        BlockType.BLOCKQUOTE -> Icons.Rounded.FormatQuote
        BlockType.SCENE_BREAK -> Icons.Rounded.HorizontalRule
        BlockType.LIST_ITEM -> Icons.AutoMirrored.Rounded.FormatListBulleted
    }
    Surface(
        shape = ModernPillShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (selected) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clip(ModernPillShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = type.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun ChapterNavigatorStrip(
    chapterIndex: Int,
    totalChapters: Int,
    chapterTitle: String,
    wordCount: Int,
    blockCount: Int,
    onOpenChapterSheet: () -> Unit,
    onPreviousChapter: (() -> Unit)?,
    onNextChapter: (() -> Unit)?
) {
    Surface(
        shape = ModernCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(ModernInnerShape)
                    .clickable(onClick = onOpenChapterSheet)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${chapterIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = chapterTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Open chapter list",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "Ch. ${chapterIndex + 1} of $totalChapters · ${formatCompactWordCount(wordCount)} words · $blockCount blocks",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (totalChapters > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = onPreviousChapter != null) { onPreviousChapter?.invoke() }
                            .semantics { contentDescription = "Previous chapter" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = if (onPreviousChapter != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = onNextChapter != null) { onNextChapter?.invoke() }
                            .semantics { contentDescription = "Next chapter" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = if (onNextChapter != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickInsertChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = ModernPillShape,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clip(ModernPillShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ManuscriptBlockRow(
    block: ContentBlock,
    displayFont: FontFamily,
    sceneBreakSymbol: String,
    applyFirstLineIndent: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ModernInnerShape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp)
    ) {
        when (block.type) {
            BlockType.SUBHEADING -> {
                Text(
                    text = block.text.ifBlank { "(Tap to add subheading…)" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = displayFont,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
            BlockType.BLOCKQUOTE -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .clip(ModernPillShape)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = block.text.ifBlank { "(Tap to write quote…)" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = displayFont,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 23.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            BlockType.SCENE_BREAK -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModernHairline(modifier = Modifier.weight(1f))
                    Text(
                        text = sceneBreakSymbol.ifBlank { "* * *" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = displayFont,
                            letterSpacing = 1.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ModernHairline(modifier = Modifier.weight(1f))
                }
            }
            BlockType.LIST_ITEM -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 9.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Text(
                        text = block.text.ifBlank { "(Tap to write item…)" },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = displayFont,
                            lineHeight = 25.sp
                        ),
                        color = if (block.text.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            BlockType.PARAGRAPH -> {
                val content = block.text.ifBlank { "(Tap to write paragraph…)" }
                val paragraphText = remember(content, applyFirstLineIndent) {
                    buildAnnotatedString {
                        withStyle(
                            ParagraphStyle(
                                textIndent = if (applyFirstLineIndent) TextIndent(firstLine = 18.sp) else TextIndent.None
                            )
                        ) {
                            append(content)
                        }
                    }
                }
                Text(
                    text = paragraphText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = displayFont,
                        lineHeight = 26.sp
                    ),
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

    val marginsSummary = remember(settings) { formatMarginsSummary(settings) }
    val structureSummary = remember(settings) { formatStructureSummary(settings) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live Typography & Page Specimen Card
        item(key = "live_specimen") {
            LiveTypographySpecimenCard(
                settings = settings,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // 2. Publishing Presets Carousel
        item(key = "presets") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "PUBLISHING PRESET",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 22.dp)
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
                                .width(156.dp)
                                .clip(ModernCardShape)
                                .clickable { onApplyPreset(preset) },
                            shape = ModernCardShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = if (selected) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = ModernPillShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        }
                                    ) {
                                        Text(
                                            text = preset.recommendedExport.extension.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected preset",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = preset.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
        }

        // 3. Typography Tonal Card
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
                    verticalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LayoutCardIconBadge(icon = Icons.Rounded.FormatSize)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Typography",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${settings.fontFamily.displayName} · ${String.format(Locale.US, "%.1f pt", settings.fontSizePt)} · ${String.format(Locale.US, "%.2f×", settings.lineSpacing)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookFontFamily.entries.forEach { family ->
                            ModernPillChip(
                                label = family.displayName,
                                selected = settings.fontFamily == family,
                                onClick = { onUpdateFormat { it.copy(fontFamily = family) } },
                                fontFamily = resolveBookDisplayFont(family)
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

        // 4. Collapsible Margins & Indentation Card
        item(key = "margins_accordion") {
            ModernExpandableCard(
                title = "Margins & indentation",
                summary = marginsSummary,
                icon = Icons.Rounded.SpaceBar,
                expanded = showMargins,
                onToggle = { showMargins = !showMargins },
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Surface(
                    shape = ModernPillShape,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Text(
                        text = "Trim ${String.format(Locale.US, "%.2f", settings.pageWidthInches)}\" × ${String.format(Locale.US, "%.2f", settings.pageHeightInches)}\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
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
                ModernHairline()
                SettingToggleRow(
                    title = "Mirror margins",
                    subtitle = "Swap inner and outer gutters on odd and even print pages",
                    checked = settings.mirrorMargins,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(mirrorMargins = c) } }
                )
                ModernHairline()
                SettingToggleRow(
                    title = "Flush opening paragraph",
                    subtitle = "Remove first-line indent right after headings and breaks",
                    checked = settings.noIndentFirstParagraph,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(noIndentFirstParagraph = c) } }
                )
            }
        }

        // 5. Collapsible Book Structure & Front Matter Card
        item(key = "structure_accordion") {
            ModernExpandableCard(
                title = "Book structure & front matter",
                summary = structureSummary,
                icon = Icons.Rounded.AutoStories,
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
                ModernHairline()
                SettingToggleRow(
                    title = "Copyright page",
                    subtitle = "Publishing rights and ISBN notice",
                    checked = settings.includeCopyrightPage,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeCopyrightPage = c) } }
                )
                ModernHairline()
                SettingToggleRow(
                    title = "Table of contents",
                    subtitle = "Hyperlinked EPUB contents and print contents page",
                    checked = settings.includeTableOfContents,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(includeTableOfContents = c) } }
                )
                ModernHairline()
                SettingToggleRow(
                    title = "Running headers",
                    subtitle = "Title and chapter headers on body pages",
                    checked = settings.showRunningHeaders,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(showRunningHeaders = c) } }
                )
                ModernHairline()
                SettingToggleRow(
                    title = "Page numbers",
                    subtitle = "Centered footer numbering on print pages",
                    checked = settings.showPageNumbers,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(showPageNumbers = c) } }
                )
                ModernHairline()
                SettingToggleRow(
                    title = "Smart typography",
                    subtitle = "Curly quotes, em dashes, and ellipses",
                    checked = settings.useSmartTypography,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(useSmartTypography = c) } }
                )
                ModernHairline()
                SettingToggleRow(
                    title = "Chapter drop caps (EPUB)",
                    subtitle = "Opening letter styling in reflowable e-books",
                    checked = settings.useDropCaps,
                    onCheckedChange = { c -> onUpdateFormat { it.copy(useDropCaps = c) } }
                )

                ModernHairline()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Scene break ornament",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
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
}

@Composable
private fun LiveTypographySpecimenCard(
    settings: FormatSettings,
    modifier: Modifier = Modifier
) {
    val specimenFont = remember(settings.fontFamily) { resolveBookDisplayFont(settings.fontFamily) }
    val specimenAlign = when (settings.textAlignment) {
        BookTextAlignment.JUSTIFIED -> TextAlign.Justify
        BookTextAlignment.LEFT -> TextAlign.Start
        BookTextAlignment.CENTER -> TextAlign.Center
        BookTextAlignment.RIGHT -> TextAlign.End
    }
    val previewFontSize = (settings.fontSizePt * 1.12f).coerceIn(11f, 17f).sp
    val previewLineHeight = (previewFontSize.value * settings.lineSpacing).sp
    val indentSp = (settings.firstLineIndentInches * 54f).coerceIn(0f, 32f).sp
    val secondPara = remember(indentSp) {
        buildAnnotatedString {
            withStyle(
                ParagraphStyle(
                    textIndent = if (indentSp.value > 0f) TextIndent(firstLine = indentSp) else TextIndent.None
                )
            ) {
                append("Every margin, indent, and line measure updates immediately before you export.")
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = EditorCanvasShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE SPECIMEN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = ModernPillShape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = settings.preset.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = ModernPillShape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", settings.fontSizePt)} pt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Surface(
                shape = ModernInnerShape,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(
                        (settings.paragraphSpacingPt * 0.55f).coerceIn(2f, 10f).dp
                    )
                ) {
                    Text(
                        text = if (settings.useSmartTypography) {
                            "“The press stood quiet at dawn”—ink drying across crisp folio sheets."
                        } else {
                            "\"The press stood quiet at dawn\"--ink drying across crisp folio sheets."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = specimenFont,
                            fontSize = previewFontSize,
                            lineHeight = previewLineHeight,
                            textAlign = specimenAlign
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = secondPara,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = specimenFont,
                            fontSize = previewFontSize,
                            lineHeight = previewLineHeight,
                            textAlign = specimenAlign
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = settings.sceneBreakSymbol.ifBlank { "* * *" },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = specimenFont,
                            letterSpacing = 1.4.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LayoutCardIconBadge(icon: ImageVector) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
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
    icon: ImageVector,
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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LayoutCardIconBadge(icon = icon)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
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
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(200)) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(160)) + fadeOut(animationSpec = tween(130))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModernHairline()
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

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Surface(
                shape = ModernPillShape,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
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
            .clip(ModernInnerShape)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun resolveBookDisplayFont(family: BookFontFamily): FontFamily = when (family) {
    BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
    BookFontFamily.MODERN_SANS -> GoogleSansFontFamily
    BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
}

internal fun countChapterWords(chapter: ManuscriptChapter): Int =
    chapter.blocks.sumOf { blk ->
        blk.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }

internal fun formatChapterBadgeNumber(index: Int): String =
    String.format(Locale.US, "%02d", (index + 1).coerceAtLeast(1))

internal fun formatMarginsSummary(settings: FormatSettings): String = String.format(
    Locale.US,
    "%.2f\" inner · %.2f\" outer · %.2f\" indent",
    settings.marginInnerInches,
    settings.marginOuterInches,
    settings.firstLineIndentInches
)

internal fun formatStructureSummary(settings: FormatSettings): String = buildList {
    if (settings.includeTitlePage) add("Title")
    if (settings.includeCopyrightPage) add("Copyright")
    if (settings.includeTableOfContents) add("TOC")
    if (settings.showPageNumbers) add("Pages")
}.joinToString(" · ").ifBlank { "Minimal" }
