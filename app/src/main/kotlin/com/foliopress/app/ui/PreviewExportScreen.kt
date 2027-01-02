package com.foliopress.app.ui

import android.graphics.Paint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.domain.KindlePaperTheme
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.engine.BookPaginationEngine
import com.foliopress.app.engine.PrintPdfExportEngine
import com.foliopress.app.ui.theme.GoogleSansFontFamily
import com.foliopress.app.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import java.util.Locale

private val ExportDeskShape = RoundedCornerShape(22.dp)
private val ExportTileShape = RoundedCornerShape(14.dp)

private enum class PreviewMode(val label: String) {
    PRINT_PAGE("Print"),
    KINDLE_EBOOK("Kindle")
}

private enum class KindleTheme(
    val label: String,
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val border: Color,
    val badgeBg: Color
) {
    PAPERWHITE(
        label = "Paperwhite",
        bg = Color(0xFFFFFFFF),
        fg = Color(0xFF141416),
        muted = Color(0xFF6B6B73),
        border = Color(0xFFE4E4EA),
        badgeBg = Color(0xFFF3F3F6)
    ),
    SEPIA(
        label = "Sepia",
        bg = Color(0xFFF5EEDF),
        fg = Color(0xFF33291E),
        muted = Color(0xFF786855),
        border = Color(0xFFDDD0B8),
        badgeBg = Color(0xFFEAE0CB)
    ),
    NIGHT(
        label = "Night",
        bg = Color(0xFF131317),
        fg = Color(0xFFEBEBF0),
        muted = Color(0xFF94949E),
        border = Color(0xFF282832),
        badgeBg = Color(0xFF1F1F26)
    )
}

@Composable
fun PreviewExportScreen(
    state: FolioUiState,
    onOpenExportSheet: () -> Unit,
    onDismissExportSheet: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onToggleMarginGuides: (Boolean) -> Unit,
    onSelectKindlePaper: (KindlePaperTheme) -> Unit,
    onSaveExport: (ExportedArtifact) -> Unit,
    onShareExport: (ExportedArtifact) -> Unit,
    onOpenExport: (ExportedArtifact) -> Unit,
    onGoToStudio: () -> Unit
) {
    val project = state.activeProject
    if (project == null) {
        EmptyManuscriptPlaceholder(
            title = "No manuscript open",
            subtitle = "Open a manuscript in Books to preview print pages, Kindle layout, and export EPUB, PDF, or DOCX.",
            onAction = onGoToStudio,
            icon = Icons.Rounded.Book
        )
        return
    }

    var previewModeIdx by rememberSaveable { mutableIntStateOf(0) }
    val showMarginGuides = state.appSettings.defaultShowMarginGuides
    val kindleTheme = when (state.appSettings.defaultKindlePaper) {
        KindlePaperTheme.PAPERWHITE -> KindleTheme.PAPERWHITE
        KindlePaperTheme.SEPIA -> KindleTheme.SEPIA
        KindlePaperTheme.NIGHT -> KindleTheme.NIGHT
    }
    var kindleChapterIdx by rememberSaveable(project.id) { mutableIntStateOf(0) }
    var sectionJumpSheetOpen by remember { mutableStateOf(false) }
    var kindleChapterSheetOpen by remember { mutableStateOf(false) }
    var fullscreenInspect by remember { mutableStateOf(false) }

    val previewMode = PreviewMode.entries.getOrElse(previewModeIdx) { PreviewMode.PRINT_PAGE }
    val recommendedFormat = project.formatSettings.preset.recommendedExport
    var selectedFormat by remember(project.id, recommendedFormat) { mutableStateOf(recommendedFormat) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { state.pages.size.coerceAtLeast(1) })
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(project.id) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    val safePageIdx = pagerState.currentPage.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0))
    val currentPage = state.pages.getOrNull(safePageIdx)

    val jumpTargets = remember(state.pages) {
        state.pages.mapIndexedNotNull { idx, p ->
            if (p.kind != BookPaginationEngine.PageKind.BODY) Triple(idx, p.chapterTitle, p.kind) else null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ModernSlidingSegmentedBar(
            tabs = PreviewMode.entries.map { it.label },
            selectedIndex = previewModeIdx,
            onSelect = { previewModeIdx = it },
            trailing = {
                if (previewMode == PreviewMode.PRINT_PAGE) {
                    ExportCircleActionButton(
                        icon = if (showMarginGuides) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                        contentDescription = if (showMarginGuides) "Hide margin guides" else "Show margin guides",
                        active = showMarginGuides,
                        onClick = { onToggleMarginGuides(!showMarginGuides) }
                    )
                } else {
                    KindlePaperSwatchTray(
                        selectedTheme = kindleTheme,
                        onSelectPaper = onSelectKindlePaper
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "preview_stage") {
                AnimatedContent(
                    targetState = previewMode,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(170)) togetherWith fadeOut(animationSpec = tween(120))
                    },
                    label = "preview_mode_transition"
                ) { mode ->
                    if (mode == PreviewMode.PRINT_PAGE && currentPage != null) {
                        PrintPreviewStage(
                            project = project,
                            pages = state.pages,
                            pagerState = pagerState,
                            safePageIdx = safePageIdx,
                            currentPage = currentPage,
                            showMarginGuides = showMarginGuides,
                            hasJumpTargets = jumpTargets.isNotEmpty(),
                            onOpenFullscreen = { fullscreenInspect = true },
                            onOpenJumpSheet = { sectionJumpSheetOpen = true },
                            onStepPage = { targetIdx ->
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(targetIdx)
                                }
                            }
                        )
                    } else {
                        KindleReaderPreview(
                            project = project,
                            theme = kindleTheme,
                            selectedChapterIdx = kindleChapterIdx,
                            onSelectChapter = { kindleChapterIdx = it },
                            onOpenChapterJump = { kindleChapterSheetOpen = true }
                        )
                    }
                }
            }

            item(key = "publish_hub") {
                PublishExportHubCard(
                    project = project,
                    pageCount = state.pages.size,
                    issueCount = state.analysis.issues.size,
                    recommendedFormat = recommendedFormat,
                    selectedFormat = selectedFormat,
                    onSelectFormat = { selectedFormat = it },
                    onExportFormat = onExport,
                    onOpenAllFormats = onOpenExportSheet
                )
            }

            state.lastExport?.let { artifact ->
                item(key = "latest_export") {
                    LatestExportArtifactCard(
                        artifact = artifact,
                        onSave = { onSaveExport(artifact) },
                        onShare = { onShareExport(artifact) },
                        onOpen = { onOpenExport(artifact) }
                    )
                }
            }
        }
    }

    // Jump to Print Section Bottom Sheet
    if (sectionJumpSheetOpen && jumpTargets.isNotEmpty()) {
        ModernModalSheet(
            title = "Jump to section",
            subtitle = "${state.pages.size} typeset pages · ${project.formatSettings.preset.shortLabel}",
            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            headerBadge = "${jumpTargets.size} marks",
            onDismiss = { sectionJumpSheetOpen = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSheetSectionLabel(text = "Sections & chapters")
                Surface(
                    shape = ModernGroupCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        jumpTargets.forEachIndexed { idx, (targetIdx, label, kind) ->
                            val isCurrent = targetIdx == safePageIdx
                            if (idx > 0) {
                                ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                            }
                            JumpDestinationRow(
                                badgeText = "p.${targetIdx + 1}",
                                title = label,
                                subtitle = pageKindSectionTag(kind),
                                selected = isCurrent,
                                onClick = {
                                    sectionJumpSheetOpen = false
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(targetIdx)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Jump to Kindle Chapter Bottom Sheet
    if (kindleChapterSheetOpen && project.chapters.size > 1) {
        val safeChIdx = kindleChapterIdx.coerceIn(0, project.chapters.lastIndex)
        ModernModalSheet(
            title = "Jump to chapter",
            subtitle = "${project.chapters.size} chapters · ${kindleTheme.label} preview",
            icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
            headerBadge = "${project.chapters.size} ch",
            onDismiss = { kindleChapterSheetOpen = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernSheetSectionLabel(text = "Table of contents")
                Surface(
                    shape = ModernGroupCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        project.chapters.forEachIndexed { idx, ch ->
                            val words = ch.blocks.sumOf { block ->
                                block.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                            }
                            if (idx > 0) {
                                ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                            }
                            JumpDestinationRow(
                                badgeText = String.format(Locale.US, "%02d", idx + 1),
                                title = ch.title.ifBlank { "Chapter ${idx + 1}" },
                                subtitle = if (ch.subtitle.isNotBlank()) ch.subtitle else "$words words",
                                selected = idx == safeChIdx,
                                onClick = {
                                    kindleChapterIdx = idx
                                    kindleChapterSheetOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Fullscreen Print Page Inspector Sub-Screen
    if (fullscreenInspect && state.pages.isNotEmpty()) {
        FullscreenPrintInspectorDialog(
            pages = state.pages,
            initialPageIndex = safePageIdx,
            presetSummary = "${project.formatSettings.preset.shortLabel} · ${project.formatSettings.preset.trimSummary}",
            fontFamily = project.formatSettings.fontFamily,
            showMarginGuides = showMarginGuides,
            jumpTargets = jumpTargets,
            onToggleMarginGuides = { onToggleMarginGuides(!showMarginGuides) },
            onSyncPage = { idx ->
                if (pagerState.currentPage != idx) {
                    pagerState.scrollToPage(idx)
                }
            },
            onDismiss = { fullscreenInspect = false }
        )
    }

    // Export Formats Bottom Sheet
    if (state.showExportSheet) {
        val coverTone = remember(project.id) { bookCoverToneFor(project.id) }
        val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches)
            .coerceIn(0.60f, 0.78f)
        val issueCount = state.analysis.issues.size

        ModernModalSheet(
            title = "Export manuscript",
            subtitle = "Compare print, e-book, and editable specs",
            icon = Icons.Rounded.Download,
            headerBadge = if (issueCount == 0) "Ready" else "$issueCount left",
            onDismiss = onDismissExportSheet
        ) {
            // Compact edition summary banner
            Surface(
                shape = ModernHeroCardShape,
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
                    TypographicBookCover(
                        title = project.metadata.title,
                        author = project.metadata.author,
                        bookFont = project.formatSettings.fontFamily,
                        pageRatio = pageRatio,
                        sizeVariant = BookCoverSize.COMPACT,
                        tone = coverTone,
                        modifier = Modifier.width(42.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = project.metadata.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatExportSpecSummary(
                                preset = project.formatSettings.preset,
                                pageCount = state.pages.size.coerceAtLeast(state.analysis.estimatedPrintPages)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ModernSheetSectionLabel(text = "Choose output format")

                val orderedFormats = remember(recommendedFormat) {
                    val all = listOf(
                        ExportFormat.EPUB to Icons.Rounded.Book,
                        ExportFormat.PRINT_PDF to Icons.Rounded.PictureAsPdf,
                        ExportFormat.FORMATTED_DOCX to Icons.Rounded.Description
                    )
                    val top = all.firstOrNull { it.first == recommendedFormat }
                    if (top != null) listOf(top) + all.filterNot { it.first == recommendedFormat } else all
                }

                orderedFormats.forEach { (fmt, icon) ->
                    ExportFormatCard(
                        format = fmt,
                        icon = icon,
                        recommended = fmt == recommendedFormat,
                        onExport = { onExport(fmt) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            active -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "export_circle_btn_bg"
    )
    val iconColor by animateColorAsState(
        targetValue = when {
            active -> MaterialTheme.colorScheme.onPrimary
            enabled -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        },
        label = "export_circle_btn_fg"
    )

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = if (active) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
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
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun KindlePaperSwatchTray(
    selectedTheme: KindleTheme,
    onSelectPaper: (KindlePaperTheme) -> Unit
) {
    Surface(
        shape = ModernPillShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            KindlePaperTheme.entries.forEach { paper ->
                val theme = when (paper) {
                    KindlePaperTheme.PAPERWHITE -> KindleTheme.PAPERWHITE
                    KindlePaperTheme.SEPIA -> KindleTheme.SEPIA
                    KindlePaperTheme.NIGHT -> KindleTheme.NIGHT
                }
                val selected = selectedTheme == theme
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onSelectPaper(paper) }
                        .semantics { contentDescription = "${theme.label} theme" },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 21.dp else 17.dp)
                            .clip(CircleShape)
                            .background(theme.bg)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
                                },
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun PrintPreviewStage(
    project: ManuscriptProject,
    pages: List<BookPaginationEngine.TypesetPage>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    safePageIdx: Int,
    currentPage: BookPaginationEngine.TypesetPage,
    showMarginGuides: Boolean,
    hasJumpTargets: Boolean,
    onOpenFullscreen: () -> Unit,
    onOpenJumpSheet: () -> Unit,
    onStepPage: (Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val paperShadowAlpha = if (isDark) 0.42f else 0.14f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Subtle edition telemetry strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatExportSpecSummary(project.formatSettings.preset, pages.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showMarginGuides) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = ModernPillShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Guides on",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { pageIndex ->
            val page = pages.getOrNull(pageIndex) ?: return@HorizontalPager
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ExportDeskShape)
                    .clickable(onClick = onOpenFullscreen),
                shape = ExportDeskShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = pageKindLabel(page.kind, page.pageNumber),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.2.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = "Inspect fullscreen",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    val pageShape = RoundedCornerShape(4.dp)
                    PrintBookPageCanvas(
                        page = page,
                        fontFamily = project.formatSettings.fontFamily,
                        showMarginGuides = showMarginGuides,
                        modifier = Modifier
                            .fillMaxWidth(0.90f)
                            .aspectRatio((page.pageWidthPt / page.pageHeightPt).coerceIn(0.55f, 0.85f))
                            .shadow(
                                elevation = if (isDark) 8.dp else 9.dp,
                                shape = pageShape,
                                ambientColor = Color.Black.copy(alpha = paperShadowAlpha),
                                spotColor = Color.Black.copy(alpha = paperShadowAlpha)
                            )
                            .border(0.75.dp, Color(0xFFD6D6DE), pageShape)
                    )
                }
            }
        }

        ExportNavigatorDock(
            primaryLabel = "Page ${safePageIdx + 1} of ${pages.size}",
            secondaryLabel = currentPage.chapterTitle,
            currentIndex = safePageIdx,
            totalCount = pages.size,
            canStepBack = safePageIdx > 0,
            canStepForward = safePageIdx < pages.lastIndex,
            canJump = hasJumpTargets,
            backDescription = "Previous page",
            forwardDescription = "Next page",
            onStepBack = { onStepPage((safePageIdx - 1).coerceAtLeast(0)) },
            onStepForward = { onStepPage((safePageIdx + 1).coerceAtMost(pages.lastIndex)) },
            onJumpClick = onOpenJumpSheet,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun ExportNavigatorDock(
    primaryLabel: String,
    secondaryLabel: String,
    currentIndex: Int,
    totalCount: Int,
    canStepBack: Boolean,
    canStepForward: Boolean,
    canJump: Boolean,
    backDescription: String,
    forwardDescription: String,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
    onJumpClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressTarget = if (totalCount > 0) {
        ((currentIndex + 1).toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 240),
        label = "preview_progress_bar"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ExportCircleActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = backDescription,
                    enabled = canStepBack,
                    onClick = onStepBack
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clip(ModernInnerShape)
                        .clickable(enabled = canJump, onClick = onJumpClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (canJump) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Jump to section",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (secondaryLabel.isNotBlank()) {
                        Text(
                            text = secondaryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                ExportCircleActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = forwardDescription,
                    enabled = canStepForward,
                    onClick = onStepForward
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .height(3.dp)
                    .clip(ModernPillShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(ModernPillShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f))
                )
            }
        }
    }
}

@Composable
private fun PublishExportHubCard(
    project: ManuscriptProject,
    pageCount: Int,
    issueCount: Int,
    recommendedFormat: ExportFormat,
    selectedFormat: ExportFormat,
    onSelectFormat: (ExportFormat) -> Unit,
    onExportFormat: (ExportFormat) -> Unit,
    onOpenAllFormats: () -> Unit
) {
    val coverTone = remember(project.id) { bookCoverToneFor(project.id) }
    val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches)
        .coerceIn(0.60f, 0.78f)
    val isClean = issueCount == 0

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = ExportDeskShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Manuscript & edition summary header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TypographicBookCover(
                    title = project.metadata.title,
                    author = project.metadata.author,
                    bookFont = project.formatSettings.fontFamily,
                    pageRatio = pageRatio,
                    sizeVariant = BookCoverSize.COMPACT,
                    tone = coverTone,
                    modifier = Modifier.width(38.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Publish edition",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${project.formatSettings.preset.displayName} · $pageCount pages",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = ModernPillShape,
                    color = if (isClean) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        0.75.dp,
                        if (isClean) {
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isClean) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                        )
                        Text(
                            text = if (isClean) "Ready" else "$issueCount left",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isClean) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            // Quick format picker row (EPUB / PDF / DOCX)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val formats = remember {
                    listOf(
                        ExportFormat.EPUB,
                        ExportFormat.PRINT_PDF,
                        ExportFormat.FORMATTED_DOCX
                    )
                }
                formats.forEach { fmt ->
                    QuickFormatTile(
                        format = fmt,
                        selected = fmt == selectedFormat,
                        recommended = fmt == recommendedFormat,
                        onClick = { onSelectFormat(fmt) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Primary export action + format comparison link
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = { onExportFormat(selectedFormat) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Export .${selectedFormat.extension.uppercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = onOpenAllFormats,
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Compare all format specs",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFormatTile(
    format: ExportFormat,
    selected: Boolean,
    recommended: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
        },
        label = "quick_format_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "quick_format_border"
    )

    Surface(
        modifier = modifier
            .clip(ExportTileShape)
            .clickable(onClick = onClick),
        shape = ExportTileShape,
        color = containerColor,
        border = BorderStroke(if (selected) 1.35.dp else 0.75.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = exportFormatIcon(format),
                        contentDescription = null,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(15.dp)
                    )
                }

                if (recommended) {
                    Surface(
                        shape = ModernPillShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = "Best",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = ".${format.extension.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = shortFormatRole(format),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LatestExportArtifactCard(
    artifact: ExportedArtifact,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = ModernCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = exportFormatIcon(artifact.format),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "LATEST EXPORT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        text = artifact.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatBytes(artifact.fileSizeBytes)} · ${artifact.pageCountEstimate} pages",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ModernHairline()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExportArtifactActionPill(
                    icon = Icons.Rounded.Download,
                    label = "Save",
                    onClick = onSave,
                    modifier = Modifier.weight(1f)
                )
                ExportArtifactActionPill(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    onClick = onShare,
                    modifier = Modifier.weight(1f)
                )
                ExportArtifactActionPill(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = "Open",
                    onClick = onOpen,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExportArtifactActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = ModernPillShape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun JumpDestinationRow(
    badgeText: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = ModernPillShape,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = if (selected) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                )
                .border(
                    width = if (selected) 0.dp else 1.25.dp,
                    color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Current location",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun FullscreenPrintInspectorDialog(
    pages: List<BookPaginationEngine.TypesetPage>,
    initialPageIndex: Int,
    presetSummary: String,
    fontFamily: BookFontFamily,
    showMarginGuides: Boolean,
    jumpTargets: List<Triple<Int, String, BookPaginationEngine.PageKind>>,
    onToggleMarginGuides: () -> Unit,
    onSyncPage: suspend (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val modalPagerState = rememberPagerState(
            initialPage = initialPageIndex,
            pageCount = { pages.size }
        )
        val modalScope = rememberCoroutineScope()
        val isDark = LocalIsDarkTheme.current
        val currentIdx = modalPagerState.currentPage.coerceIn(0, pages.lastIndex)
        val currentPage = pages.getOrNull(currentIdx)
        var zoomedIn by remember { mutableStateOf(false) }
        var showInspectorJumpSheet by remember { mutableStateOf(false) }
        val pageScale by animateFloatAsState(
            targetValue = if (zoomedIn) 1.18f else 1f,
            animationSpec = tween(220),
            label = "inspector_page_zoom"
        )

        LaunchedEffect(currentIdx) {
            onSyncPage(currentIdx)
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Studio inspector header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExportCircleActionButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close fullscreen preview",
                        onClick = onDismiss
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Print proof",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = buildString {
                                append("Page ${currentIdx + 1} of ${pages.size}")
                                if (currentPage != null && currentPage.chapterTitle.isNotBlank()) {
                                    append(" · ${currentPage.chapterTitle}")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportCircleActionButton(
                            icon = if (zoomedIn) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                            contentDescription = if (zoomedIn) "Reset page zoom" else "Zoom page",
                            active = zoomedIn,
                            onClick = { zoomedIn = !zoomedIn }
                        )
                        ExportCircleActionButton(
                            icon = if (showMarginGuides) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                            contentDescription = if (showMarginGuides) "Hide margin guides" else "Show margin guides",
                            active = showMarginGuides,
                            onClick = onToggleMarginGuides
                        )
                    }
                }

                ModernHairline()

                // Studio proof desk stage
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Subtle top telemetry bar on the proof desk
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = pageKindLabel(
                                    kind = currentPage?.kind ?: BookPaginationEngine.PageKind.BODY,
                                    pageNumber = currentIdx + 1
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = if (zoomedIn) "$presetSummary · 118%" else presetSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalPager(
                            state = modalPagerState,
                            contentPadding = PaddingValues(horizontal = if (zoomedIn) 8.dp else 18.dp),
                            pageSpacing = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { idx ->
                            val p = pages.getOrNull(idx) ?: return@HorizontalPager
                            val pageShape = RoundedCornerShape(4.dp)
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                PrintBookPageCanvas(
                                    page = p,
                                    fontFamily = fontFamily,
                                    showMarginGuides = showMarginGuides,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio((p.pageWidthPt / p.pageHeightPt).coerceIn(0.55f, 0.85f))
                                        .graphicsLayer {
                                            scaleX = pageScale
                                            scaleY = pageScale
                                        }
                                        .shadow(
                                            elevation = if (isDark) 12.dp else 14.dp,
                                            shape = pageShape,
                                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.16f),
                                            spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.16f)
                                        )
                                        .border(0.75.dp, Color(0xFFD6D6DE), pageShape)
                                )
                            }
                        }
                    }
                }

                ModernHairline()

                ExportNavigatorDock(
                    primaryLabel = pageKindLabel(
                        kind = currentPage?.kind ?: BookPaginationEngine.PageKind.BODY,
                        pageNumber = currentIdx + 1
                    ),
                    secondaryLabel = "${calculateReadingProgressPercent(currentIdx, pages.size)}% through book",
                    currentIndex = currentIdx,
                    totalCount = pages.size,
                    canStepBack = currentIdx > 0,
                    canStepForward = currentIdx < pages.lastIndex,
                    canJump = jumpTargets.isNotEmpty(),
                    backDescription = "Previous page",
                    forwardDescription = "Next page",
                    onStepBack = {
                        modalScope.launch {
                            modalPagerState.animateScrollToPage((currentIdx - 1).coerceAtLeast(0))
                        }
                    },
                    onStepForward = {
                        modalScope.launch {
                            modalPagerState.animateScrollToPage((currentIdx + 1).coerceAtMost(pages.lastIndex))
                        }
                    },
                    onJumpClick = { showInspectorJumpSheet = true },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }

            if (showInspectorJumpSheet && jumpTargets.isNotEmpty()) {
                ModernModalSheet(
                    title = "Jump to section",
                    subtitle = "${pages.size} typeset pages · $presetSummary",
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    headerBadge = "${jumpTargets.size} marks",
                    onDismiss = { showInspectorJumpSheet = false }
                ) {
                    Surface(
                        shape = ModernGroupCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            jumpTargets.forEachIndexed { idx, (targetIdx, label, kind) ->
                                if (idx > 0) {
                                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                                }
                                JumpDestinationRow(
                                    badgeText = "p.${targetIdx + 1}",
                                    title = label,
                                    subtitle = pageKindSectionTag(kind),
                                    selected = targetIdx == currentIdx,
                                    onClick = {
                                        showInspectorJumpSheet = false
                                        modalScope.launch {
                                            modalPagerState.animateScrollToPage(targetIdx)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrintBookPageCanvas(
    page: BookPaginationEngine.TypesetPage,
    fontFamily: BookFontFamily,
    showMarginGuides: Boolean,
    modifier: Modifier = Modifier
) {
    val variants = remember(fontFamily) {
        PrintPdfExportEngine.buildTypefaceVariants(PrintPdfExportEngine.resolveTypeface(fontFamily))
    }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(22, 22, 24)
        }
    }
    val mutedPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(106, 106, 114)
        }
    }
    val rulePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(160, 160, 168)
        }
    }
    val guideStroke = remember {
        Stroke(
            width = 1.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )
    }

    Canvas(
        modifier = modifier.background(Color(0xFFFFFFFF), RoundedCornerShape(4.dp))
    ) {
        val scale = size.width / page.pageWidthPt

        if (showMarginGuides) {
            val leftPx = page.leftMarginPt * scale
            val rightPx = (page.pageWidthPt - page.rightMarginPt) * scale
            val topPx = page.topMarginPt * scale
            val botPx = (page.pageHeightPt - page.bottomMarginPt) * scale

            drawRect(
                color = Color(0x38111113),
                topLeft = Offset(leftPx, topPx),
                size = Size((rightPx - leftPx).coerceAtLeast(1f), (botPx - topPx).coerceAtLeast(1f)),
                style = guideStroke
            )
        }

        drawIntoCanvas { canvas ->
            PrintPdfExportEngine.drawTypesetPage(
                canvas = canvas.nativeCanvas,
                page = page,
                scale = scale,
                variants = variants,
                textPaint = textPaint,
                mutedPaint = mutedPaint,
                rulePaint = rulePaint
            )
        }
    }
}

@Composable
private fun KindleReaderPreview(
    project: ManuscriptProject,
    theme: KindleTheme,
    selectedChapterIdx: Int,
    onSelectChapter: (Int) -> Unit,
    onOpenChapterJump: () -> Unit
) {
    val safeChIdx = selectedChapterIdx.coerceIn(0, (project.chapters.size - 1).coerceAtLeast(0))
    val chapter = project.chapters.getOrNull(safeChIdx) ?: return
    val cfg = project.formatSettings

    val fontFamily = when (cfg.fontFamily) {
        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
        BookFontFamily.MODERN_SANS -> GoogleSansFontFamily
        BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
    }
    val textAlign = when (cfg.textAlignment) {
        BookTextAlignment.JUSTIFIED -> TextAlign.Justify
        BookTextAlignment.LEFT -> TextAlign.Start
        BookTextAlignment.CENTER -> TextAlign.Center
        BookTextAlignment.RIGHT -> TextAlign.End
    }
    val bodySp = (cfg.fontSizePt + 2.5f).sp
    val lineHeightSp = ((cfg.fontSizePt + 2.5f) * cfg.lineSpacing).sp
    val indentSp = (cfg.firstLineIndentInches * 54f).sp
    val progressPct = calculateReadingProgressPercent(safeChIdx, project.chapters.size)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Subtle reflowable spec strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Reflowable EPUB 3 · ${cfg.fontFamily.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${theme.label} theme",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExportDeskShape,
            color = theme.bg,
            border = BorderStroke(0.75.dp, theme.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Reader header chrome
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = project.metadata.title.uppercase(),
                        fontFamily = GoogleSansFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = ModernPillShape,
                        color = theme.badgeBg
                    ) {
                        Text(
                            text = "Ch. ${safeChIdx + 1}/${project.chapters.size}",
                            fontFamily = GoogleSansFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = theme.muted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(theme.border)
                )

                // Chapter masthead
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "CHAPTER %02d", safeChIdx + 1),
                        fontFamily = GoogleSansFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.muted
                    )
                    Text(
                        text = chapter.title,
                        fontFamily = fontFamily,
                        fontSize = (cfg.fontSizePt + 7f).sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.fg,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (chapter.subtitle.isNotBlank()) {
                        Text(
                            text = chapter.subtitle,
                            fontFamily = fontFamily,
                            fontSize = (cfg.fontSizePt + 0.5f).sp,
                            fontStyle = FontStyle.Italic,
                            color = theme.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Typeset chapter body
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy((cfg.paragraphSpacingPt.coerceAtLeast(7f)).dp)
                ) {
                    var firstPara = true
                    chapter.blocks.forEach { block ->
                        when (block.type) {
                            BlockType.PARAGRAPH -> {
                                val trimmed = block.text.trim()
                                if (trimmed.isNotEmpty()) {
                                    val firstLineIndent = if (firstPara && cfg.noIndentFirstParagraph) 0.sp else indentSp
                                    Text(
                                        text = trimmed,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = fontFamily,
                                            fontSize = bodySp,
                                            lineHeight = lineHeightSp,
                                            color = theme.fg,
                                            textAlign = textAlign,
                                            textIndent = TextIndent(firstLine = firstLineIndent)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    firstPara = false
                                }
                            }
                            BlockType.SUBHEADING -> {
                                Text(
                                    text = block.text.trim(),
                                    fontFamily = fontFamily,
                                    fontSize = (cfg.fontSizePt + 4f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.fg,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                                firstPara = true
                            }
                            BlockType.BLOCKQUOTE -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .width(2.dp)
                                            .height(34.dp)
                                            .clip(ModernPillShape)
                                            .background(theme.border)
                                    )
                                    Text(
                                        text = block.text.trim(),
                                        fontFamily = fontFamily,
                                        fontSize = (cfg.fontSizePt + 2f).sp,
                                        lineHeight = lineHeightSp,
                                        fontStyle = FontStyle.Italic,
                                        color = theme.muted,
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
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(26.dp)
                                            .height(0.75.dp)
                                            .background(theme.border)
                                    )
                                    Text(
                                        text = cfg.sceneBreakSymbol.ifBlank { "* * *" },
                                        fontFamily = fontFamily,
                                        fontSize = 13.sp,
                                        color = theme.muted,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(26.dp)
                                            .height(0.75.dp)
                                            .background(theme.border)
                                    )
                                }
                                firstPara = true
                            }
                            BlockType.LIST_ITEM -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 9.dp)
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(theme.muted)
                                    )
                                    Text(
                                        text = block.text.trim(),
                                        fontFamily = fontFamily,
                                        fontSize = bodySp,
                                        lineHeight = lineHeightSp,
                                        color = theme.fg,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(theme.border)
                )

                // Reader footer chrome
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$progressPct% · Chapter ${safeChIdx + 1} of ${project.chapters.size}",
                        fontFamily = GoogleSansFontFamily,
                        fontSize = 10.sp,
                        color = theme.muted
                    )
                    Text(
                        text = "${theme.label} · Reflowable",
                        fontFamily = GoogleSansFontFamily,
                        fontSize = 10.sp,
                        color = theme.muted
                    )
                }
            }
        }

        if (project.chapters.size > 1) {
            ExportNavigatorDock(
                primaryLabel = "Chapter ${safeChIdx + 1} of ${project.chapters.size}",
                secondaryLabel = chapter.title,
                currentIndex = safeChIdx,
                totalCount = project.chapters.size,
                canStepBack = safeChIdx > 0,
                canStepForward = safeChIdx < project.chapters.lastIndex,
                canJump = true,
                backDescription = "Previous chapter",
                forwardDescription = "Next chapter",
                onStepBack = { onSelectChapter((safeChIdx - 1).coerceAtLeast(0)) },
                onStepForward = { onSelectChapter((safeChIdx + 1).coerceAtMost(project.chapters.lastIndex)) },
                onJumpClick = onOpenChapterJump
            )
        }
    }
}

@Composable
private fun ExportFormatCard(
    format: ExportFormat,
    icon: ImageVector,
    recommended: Boolean,
    onExport: () -> Unit
) {
    Surface(
        shape = ModernGroupCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (recommended) 1.25.dp else 0.75.dp,
            color = if (recommended) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(ModernGroupCardShape)
            .clickable(onClick = onExport)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (recommended) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = if (recommended) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (recommended) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = ".${format.extension.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = shortFormatRole(format),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (recommended) {
                            Surface(
                                shape = ModernPillShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Best",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = format.title.substringBefore(" (."),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = format.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!recommended) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .size(20.dp)
                    )
                }
            }

            if (recommended) {
                Button(
                    onClick = onExport,
                    modifier = Modifier.fillMaxWidth(),
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export .${format.extension}")
                }
            }
        }
    }
}

private fun exportFormatIcon(format: ExportFormat): ImageVector = when (format) {
    ExportFormat.EPUB -> Icons.Rounded.Book
    ExportFormat.PRINT_PDF -> Icons.Rounded.PictureAsPdf
    ExportFormat.FORMATTED_DOCX -> Icons.Rounded.Description
}

private fun pageKindSectionTag(kind: BookPaginationEngine.PageKind): String = when (kind) {
    BookPaginationEngine.PageKind.TITLE -> "Front matter · Title page"
    BookPaginationEngine.PageKind.COPYRIGHT -> "Front matter · Copyright"
    BookPaginationEngine.PageKind.TOC -> "Front matter · Table of contents"
    BookPaginationEngine.PageKind.CHAPTER_OPEN -> "Chapter opening"
    BookPaginationEngine.PageKind.BODY -> "Body page"
}

internal fun pageKindLabel(kind: BookPaginationEngine.PageKind, pageNumber: Int): String = when (kind) {
    BookPaginationEngine.PageKind.TITLE -> "Title page"
    BookPaginationEngine.PageKind.COPYRIGHT -> "Copyright"
    BookPaginationEngine.PageKind.TOC -> "Contents"
    BookPaginationEngine.PageKind.CHAPTER_OPEN -> "Chapter start"
    BookPaginationEngine.PageKind.BODY -> "Page $pageNumber"
}

internal fun shortFormatRole(format: ExportFormat): String = when (format) {
    ExportFormat.EPUB -> "E-Book"
    ExportFormat.PRINT_PDF -> "Print book"
    ExportFormat.FORMATTED_DOCX -> "Word doc"
}

internal fun formatExportSpecSummary(preset: PublishingPreset, pageCount: Int): String {
    val pagesLabel = if (pageCount == 1) "1 page" else "$pageCount pages"
    return "${preset.shortLabel} · ${preset.trimSummary} · $pagesLabel"
}

internal fun calculateReadingProgressPercent(currentIndex: Int, totalCount: Int): Int {
    if (totalCount <= 0) return 0
    val clamped = currentIndex.coerceIn(0, totalCount - 1)
    return (((clamped + 1).toFloat() / totalCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
}

internal fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576f)
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
    else -> "$bytes B"
}
