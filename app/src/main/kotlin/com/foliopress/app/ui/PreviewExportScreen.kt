package com.foliopress.app.ui

import android.graphics.Paint
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Book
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
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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
import com.foliopress.app.engine.BookPaginationEngine
import com.foliopress.app.engine.PrintPdfExportEngine
import com.foliopress.app.ui.theme.GoogleSansFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PreviewMode(val label: String) {
    PRINT_PAGE("Print"),
    KINDLE_EBOOK("Kindle")
}

private enum class KindleTheme(
    val label: String,
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val border: Color
) {
    PAPERWHITE("Paperwhite", Color(0xFFFFFFFF), Color(0xFF141416), Color(0xFF6B6B73), Color(0xFFE4E4EA)),
    SEPIA("Sepia", Color(0xFFF4ECDC), Color(0xFF33291E), Color(0xFF786855), Color(0xFFDDD0B8)),
    NIGHT("Night", Color(0xFF121215), Color(0xFFEBEBF0), Color(0xFF94949E), Color(0xFF282830))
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
            onAction = onGoToStudio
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
    var jumpMenuOpen by remember { mutableStateOf(false) }
    var fullscreenInspect by remember { mutableStateOf(false) }

    val previewMode = PreviewMode.entries.getOrElse(previewModeIdx) { PreviewMode.PRINT_PAGE }
    val recommendedFormat = project.formatSettings.preset.recommendedExport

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
            if (p.kind != BookPaginationEngine.PageKind.BODY) idx to p.chapterTitle else null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ModernSlidingSegmentedBar(
            tabs = PreviewMode.entries.map { it.label },
            selectedIndex = previewModeIdx,
            onSelect = { previewModeIdx = it },
            trailing = {
                if (previewMode == PreviewMode.PRINT_PAGE) {
                    IconButton(onClick = { onToggleMarginGuides(!showMarginGuides) }) {
                        Icon(
                            imageVector = if (showMarginGuides) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                            contentDescription = if (showMarginGuides) "Hide margin guides" else "Show margin guides",
                            tint = if (showMarginGuides) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        KindlePaperTheme.entries.forEach { paper ->
                            val t = when (paper) {
                                KindlePaperTheme.PAPERWHITE -> KindleTheme.PAPERWHITE
                                KindlePaperTheme.SEPIA -> KindleTheme.SEPIA
                                KindlePaperTheme.NIGHT -> KindleTheme.NIGHT
                            }
                            val selected = kindleTheme == t
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectKindlePaper(paper) }
                                    .semantics { contentDescription = "${t.label} theme" },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(t.bg)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 34.dp),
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
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                pageSpacing = 14.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) { pageIndex ->
                                val page = state.pages.getOrNull(pageIndex) ?: return@HorizontalPager
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ModernCardShape)
                                        .clickable { fullscreenInspect = true },
                                    shape = ModernCardShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PrintBookPageCanvas(
                                            page = page,
                                            fontFamily = project.formatSettings.fontFamily,
                                            showMarginGuides = showMarginGuides,
                                            modifier = Modifier
                                                .fillMaxWidth(0.92f)
                                                .aspectRatio((page.pageWidthPt / page.pageHeightPt).coerceIn(0.55f, 0.85f))
                                                .border(0.75.dp, Color(0xFFD4D4DC), RoundedCornerShape(4.dp))
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInFull,
                                            contentDescription = "Inspect fullscreen",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(16.dp)
                                        )
                                    }
                                }
                            }

                            // Pill Page Stepper + Jump Menu
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                shape = ModernPillShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage((safePageIdx - 1).coerceAtLeast(0))
                                            }
                                        },
                                        enabled = safePageIdx > 0
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                                    }

                                    Box {
                                        Column(
                                            modifier = Modifier
                                                .clip(ModernPillShape)
                                                .clickable(enabled = jumpTargets.isNotEmpty()) { jumpMenuOpen = true }
                                                .padding(horizontal = 14.dp, vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "Page ${safePageIdx + 1} of ${state.pages.size}",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = currentPage.chapterTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (jumpTargets.isNotEmpty()) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                                        contentDescription = "Jump to section",
                                                        modifier = Modifier.size(14.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = jumpMenuOpen,
                                            onDismissRequest = { jumpMenuOpen = false }
                                        ) {
                                            jumpTargets.forEach { (targetIdx, label) ->
                                                DropdownMenuItem(
                                                    text = { Text("${targetIdx + 1}. $label", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                    onClick = {
                                                        jumpMenuOpen = false
                                                        coroutineScope.launch {
                                                            pagerState.animateScrollToPage(targetIdx)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage((safePageIdx + 1).coerceAtMost(state.pages.lastIndex))
                                            }
                                        },
                                        enabled = safePageIdx < state.pages.lastIndex
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                                    }
                                }
                            }
                        }
                    } else {
                        KindleReaderSheet(
                            project = project,
                            theme = kindleTheme,
                            selectedChapterIdx = kindleChapterIdx,
                            onSelectChapter = { kindleChapterIdx = it }
                        )
                    }
                }
            }

            // Modern Tonal Export Card (Single latest-export location)
            item(key = "export_card") {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Export", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${project.formatSettings.preset.displayName} · Recommended: ${recommendedFormat.extension.uppercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onExport(recommendedFormat) },
                                modifier = Modifier.weight(1.35f),
                                shape = ModernPillShape,
                                contentPadding = PaddingValues(vertical = 13.dp)
                            ) {
                                Text("Export ${recommendedFormat.extension.uppercase()}")
                            }
                            OutlinedButton(
                                onClick = onOpenExportSheet,
                                modifier = Modifier.weight(1f),
                                shape = ModernPillShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(vertical = 13.dp)
                            ) {
                                Text("All formats")
                            }
                        }

                        state.lastExport?.let { artifact ->
                            ModernHairline()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Latest export",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = artifact.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatBytes(artifact.fileSizeBytes)} · ${artifact.pageCountEstimate} pages",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onSaveExport(artifact) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Save to device")
                                    }
                                    IconButton(onClick = { onShareExport(artifact) }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share export")
                                    }
                                    IconButton(onClick = { onOpenExport(artifact) }) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open export")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Fullscreen Print Page Inspector
    if (fullscreenInspect && state.pages.isNotEmpty()) {
        Dialog(
            onDismissRequest = { fullscreenInspect = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val modalPagerState = rememberPagerState(
                initialPage = safePageIdx,
                pageCount = { state.pages.size }
            )
            val modalScope = rememberCoroutineScope()

            LaunchedEffect(modalPagerState.currentPage) {
                if (pagerState.currentPage != modalPagerState.currentPage) {
                    pagerState.scrollToPage(modalPagerState.currentPage)
                }
            }

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { fullscreenInspect = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close fullscreen preview")
                        }
                        Text(
                            text = "Page ${modalPagerState.currentPage + 1} of ${state.pages.size}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        IconButton(onClick = { onToggleMarginGuides(!showMarginGuides) }) {
                            Icon(
                                imageVector = if (showMarginGuides) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                                contentDescription = if (showMarginGuides) "Hide margin guides" else "Show margin guides"
                            )
                        }
                    }
                    ModernHairline()

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalPager(
                            state = modalPagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { idx ->
                            val p = state.pages.getOrNull(idx) ?: return@HorizontalPager
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                PrintBookPageCanvas(
                                    page = p,
                                    fontFamily = project.formatSettings.fontFamily,
                                    showMarginGuides = showMarginGuides,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio((p.pageWidthPt / p.pageHeightPt).coerceIn(0.55f, 0.85f))
                                        .border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                modalScope.launch {
                                    modalPagerState.animateScrollToPage((modalPagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            },
                            enabled = modalPagerState.currentPage > 0
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                        }
                        Text(
                            text = state.pages.getOrNull(modalPagerState.currentPage)?.chapterTitle.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        IconButton(
                            onClick = {
                                modalScope.launch {
                                    modalPagerState.animateScrollToPage((modalPagerState.currentPage + 1).coerceAtMost(state.pages.lastIndex))
                                }
                            },
                            enabled = modalPagerState.currentPage < state.pages.lastIndex
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                        }
                    }
                }
            }
        }
    }

    // Export Formats Bottom Sheet
    if (state.showExportSheet) {
        ModernModalSheet(
            title = "Export manuscript",
            subtitle = "${project.metadata.title} · ${project.formatSettings.preset.shortLabel}",
            icon = Icons.Rounded.Download,
            onDismiss = onDismissExportSheet
        ) {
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
private fun KindleReaderSheet(
    project: ManuscriptProject,
    theme: KindleTheme,
    selectedChapterIdx: Int,
    onSelectChapter: (Int) -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ModernCardShape,
            color = theme.bg,
            border = BorderStroke(0.75.dp, theme.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy((cfg.paragraphSpacingPt.coerceAtLeast(6f)).dp)
            ) {
                Text(
                    text = project.metadata.title,
                    fontFamily = GoogleSansFontFamily,
                    fontSize = 11.sp,
                    color = theme.muted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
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
                Spacer(modifier = Modifier.height(6.dp))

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
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            firstPara = true
                        }
                        BlockType.BLOCKQUOTE -> {
                            Text(
                                text = block.text.trim(),
                                fontFamily = fontFamily,
                                fontSize = (cfg.fontSizePt + 2f).sp,
                                lineHeight = lineHeightSp,
                                fontStyle = FontStyle.Italic,
                                color = theme.muted,
                                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                            )
                        }
                        BlockType.SCENE_BREAK -> {
                            Text(
                                text = cfg.sceneBreakSymbol.ifBlank { "* * *" },
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = theme.muted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            )
                            firstPara = true
                        }
                        BlockType.LIST_ITEM -> {
                            Text(
                                text = "·  ${block.text.trim()}",
                                fontFamily = fontFamily,
                                fontSize = bodySp,
                                lineHeight = lineHeightSp,
                                color = theme.fg
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ch. ${safeChIdx + 1} of ${project.chapters.size}",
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
            Surface(
                shape = ModernPillShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onSelectChapter((safeChIdx - 1).coerceAtLeast(0)) },
                        enabled = safeChIdx > 0
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous chapter")
                    }
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = { onSelectChapter((safeChIdx + 1).coerceAtMost(project.chapters.lastIndex)) },
                        enabled = safeChIdx < project.chapters.lastIndex
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next chapter")
                    }
                }
            }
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
        shape = ModernCardShape,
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
            .clip(ModernCardShape)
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
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (recommended) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (recommended) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(20.dp)
                    )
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
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = ".${format.extension.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (recommended) {
                            Surface(
                                shape = ModernPillShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Recommended",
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
                            .padding(top = 8.dp)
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

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576f)
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
    else -> "$bytes B"
}
