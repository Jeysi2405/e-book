package com.foliopress.app.ui

import android.graphics.Paint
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.engine.BookPaginationEngine
import com.foliopress.app.engine.PrintPdfExportEngine
import com.foliopress.app.ui.theme.GoogleSansFontFamily
import java.util.Locale

private enum class PreviewMode(val label: String) {
    PRINT_PAGE("Print"),
    KINDLE_EBOOK("Kindle")
}

private enum class KindleTheme(val label: String, val bg: Color, val fg: Color, val muted: Color) {
    PAPERWHITE("Paperwhite", Color(0xFFFAF9F5), Color(0xFF1A1A1A), Color(0xFF6B6B6B)),
    SEPIA("Sepia", Color(0xFFF3E9D2), Color(0xFF3A2E20), Color(0xFF7B6A55)),
    NIGHT("Night", Color(0xFF141619), Color(0xFFE6E2DA), Color(0xFF9198A4))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewExportScreen(
    state: FolioUiState,
    onOpenExportSheet: () -> Unit,
    onDismissExportSheet: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onSaveExport: (ExportedArtifact) -> Unit,
    onShareExport: (ExportedArtifact) -> Unit,
    onOpenExport: (ExportedArtifact) -> Unit,
    onGoToStudio: () -> Unit
) {
    val project = state.activeProject
    if (project == null) {
        EmptyManuscriptPlaceholder(
            title = "Nothing to Export",
            subtitle = "Open a manuscript in Books to preview print pages, Kindle layout, and export EPUB, PDF, or DOCX.",
            onAction = onGoToStudio
        )
        return
    }

    var previewModeIdx by rememberSaveable { mutableIntStateOf(0) }
    var showMarginGuides by rememberSaveable { mutableStateOf(true) }
    var pageIdx by rememberSaveable(project.id) { mutableIntStateOf(0) }
    var kindleThemeIdx by rememberSaveable { mutableIntStateOf(0) }
    var kindleChapterIdx by rememberSaveable(project.id) { mutableIntStateOf(0) }
    var jumpMenuOpen by remember { mutableStateOf(false) }

    val previewMode = PreviewMode.entries.getOrElse(previewModeIdx) { PreviewMode.PRINT_PAGE }
    val kindleTheme = KindleTheme.entries.getOrElse(kindleThemeIdx) { KindleTheme.PAPERWHITE }
    val safePageIdx = pageIdx.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0))
    val currentPage = state.pages.getOrNull(safePageIdx)
    val recommendedFormat = project.formatSettings.preset.recommendedExport

    val jumpTargets = remember(state.pages) {
        state.pages.mapIndexedNotNull { idx, p ->
            if (p.kind != BookPaginationEngine.PageKind.BODY) idx to p.chapterTitle else null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Preview Mode Header
        item(key = "mode_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    PreviewMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = previewMode == mode,
                            onClick = { previewModeIdx = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, PreviewMode.entries.size)
                        ) {
                            Text(mode.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (previewMode == PreviewMode.PRINT_PAGE) {
                    IconButton(onClick = { showMarginGuides = !showMarginGuides }) {
                        Icon(
                            imageVector = if (showMarginGuides) Icons.Filled.GridOn else Icons.Outlined.GridOn,
                            contentDescription = if (showMarginGuides) "Hide margin guides" else "Show margin guides",
                            tint = if (showMarginGuides) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        KindleTheme.entries.forEachIndexed { idx, t ->
                            val selected = kindleTheme == t
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { kindleThemeIdx = idx }
                                    .semantics { contentDescription = "${t.label} theme" },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(t.bg)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hero Preview Surface (Print Book or Kindle E-Reader)
        item(key = "preview_hero") {
            if (previewMode == PreviewMode.PRINT_PAGE && currentPage != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        PrintBookPageCanvas(
                            page = currentPage,
                            fontFamily = project.formatSettings.fontFamily,
                            showMarginGuides = showMarginGuides,
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .aspectRatio((currentPage.pageWidthPt / currentPage.pageHeightPt).coerceIn(0.55f, 0.85f))
                                .shadow(6.dp, RoundedCornerShape(6.dp))
                        )
                    }

                    // Clean Compact Page Stepper + Section Jump Dropdown
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { pageIdx = (safePageIdx - 1).coerceAtLeast(0) },
                                enabled = safePageIdx > 0
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous page")
                            }

                            Box {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = jumpTargets.isNotEmpty()) { jumpMenuOpen = true }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Page ${safePageIdx + 1} of ${state.pages.size}",
                                        style = MaterialTheme.typography.titleSmall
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
                                                imageVector = Icons.Filled.KeyboardArrowDown,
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
                                                pageIdx = targetIdx
                                                jumpMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { pageIdx = (safePageIdx + 1).coerceAtMost(state.pages.lastIndex) },
                                enabled = safePageIdx < state.pages.lastIndex
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next page")
                            }
                        }
                    }
                }
            } else {
                KindleReaderPreviewCard(
                    project = project,
                    theme = kindleTheme,
                    selectedChapterIdx = kindleChapterIdx,
                    onSelectChapter = { kindleChapterIdx = it }
                )
            }
        }

        // Focused Publish & Export Card
        item(key = "export_bar") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Export Book", style = MaterialTheme.typography.titleMedium)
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
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Text("Export ${recommendedFormat.extension.uppercase()}")
                        }
                        OutlinedButton(
                            onClick = onOpenExportSheet,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Text("All Formats")
                        }
                    }

                    state.lastExport?.let { artifact ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = artifact.fileName,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatBytes(artifact.fileSizeBytes)} · ${artifact.pageCountEstimate} pages",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onSaveExport(artifact) }) {
                                    Icon(Icons.Filled.Download, contentDescription = "Save to device")
                                }
                                IconButton(onClick = { onShareExport(artifact) }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share export")
                                }
                                IconButton(onClick = { onOpenExport(artifact) }) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open export")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Export Options & Ready Artifact Bottom Sheet
    if (state.showExportSheet) {
        ModalBottomSheet(onDismissRequest = onDismissExportSheet) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Export Formats", style = MaterialTheme.typography.headlineSmall)

                state.lastExport?.let { artifact ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column {
                                Text("Ready to Share", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                Text(artifact.fileName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${formatBytes(artifact.fileSizeBytes)} · ${artifact.pageCountEstimate} pages",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSaveExport(artifact) },
                                    modifier = Modifier.weight(1.2f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save")
                                }
                                OutlinedButton(
                                    onClick = { onShareExport(artifact) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Share")
                                }
                                OutlinedButton(
                                    onClick = { onOpenExport(artifact) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Open")
                                }
                            }
                        }
                    }
                }

                ExportFormatRow(
                    format = ExportFormat.EPUB,
                    icon = Icons.Filled.Book,
                    recommended = recommendedFormat == ExportFormat.EPUB,
                    onExport = { onExport(ExportFormat.EPUB) }
                )
                ExportFormatRow(
                    format = ExportFormat.PRINT_PDF,
                    icon = Icons.Filled.PictureAsPdf,
                    recommended = recommendedFormat == ExportFormat.PRINT_PDF,
                    onExport = { onExport(ExportFormat.PRINT_PDF) }
                )
                ExportFormatRow(
                    format = ExportFormat.FORMATTED_DOCX,
                    icon = Icons.Filled.Description,
                    recommended = recommendedFormat == ExportFormat.FORMATTED_DOCX,
                    onExport = { onExport(ExportFormat.FORMATTED_DOCX) }
                )

                Spacer(modifier = Modifier.height(18.dp))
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
            color = android.graphics.Color.rgb(24, 24, 24)
        }
    }
    val mutedPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(105, 105, 105)
        }
    }
    val rulePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(145, 138, 128)
        }
    }
    val guideStroke = remember {
        Stroke(
            width = 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )
    }

    Canvas(
        modifier = modifier.background(Color(0xFFFFFDF8), RoundedCornerShape(6.dp))
    ) {
        val scale = size.width / page.pageWidthPt

        if (showMarginGuides) {
            val leftPx = page.leftMarginPt * scale
            val rightPx = (page.pageWidthPt - page.rightMarginPt) * scale
            val topPx = page.topMarginPt * scale
            val botPx = (page.pageHeightPt - page.bottomMarginPt) * scale

            drawRect(
                color = Color(0x44B8532A),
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
private fun KindleReaderPreviewCard(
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF1E2127),
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.bg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy((cfg.paragraphSpacingPt.coerceAtLeast(6f)).dp)
                    ) {
                        Text(
                            text = project.metadata.title.uppercase(),
                            fontFamily = GoogleSansFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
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
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                                    )
                                    firstPara = true
                                }
                                BlockType.LIST_ITEM -> {
                                    Text(
                                        text = "•  ${block.text.trim()}",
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
                                text = "Ch ${safeChIdx + 1} of ${project.chapters.size}",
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
            }
        }

        // Clean Chapter Stepper for Kindle Preview
        if (project.chapters.size > 1) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onSelectChapter((safeChIdx - 1).coerceAtLeast(0)) },
                        enabled = safeChIdx > 0
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous chapter")
                    }
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = { onSelectChapter((safeChIdx + 1).coerceAtMost(project.chapters.lastIndex)) },
                        enabled = safeChIdx < project.chapters.lastIndex
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next chapter")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportFormatRow(
    format: ExportFormat,
    icon: ImageVector,
    recommended: Boolean,
    onExport: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (recommended) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (recommended) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(format.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (recommended) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Best Fit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = format.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onExport,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Build")
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576f)
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
    else -> "$bytes B"
}
