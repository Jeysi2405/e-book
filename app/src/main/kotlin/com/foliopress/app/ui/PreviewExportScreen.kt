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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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

private enum class KindleTheme(
    val label: String,
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val border: Color
) {
    PAPERWHITE("Paperwhite", Color(0xFFFAF9F5), Color(0xFF1A1917), Color(0xFF6B6760), Color(0xFFDCD5C9)),
    SEPIA("Sepia", Color(0xFFF2E8D3), Color(0xFF3A2E20), Color(0xFF7A6955), Color(0xFFD5C4A6)),
    NIGHT("Night", Color(0xFF161513), Color(0xFFE7E2DA), Color(0xFF979087), Color(0xFF322D28))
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
            title = "No manuscript open",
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

    Column(modifier = Modifier.fillMaxSize()) {
        EditorialUnderlineTabBar(
            tabs = PreviewMode.entries.map { it.label },
            selectedIndex = previewModeIdx,
            onSelect = { previewModeIdx = it },
            trailing = {
                if (previewMode == PreviewMode.PRINT_PAGE) {
                    IconButton(onClick = { showMarginGuides = !showMarginGuides }) {
                        Icon(
                            imageVector = if (showMarginGuides) Icons.Filled.GridOn else Icons.Outlined.GridOn,
                            contentDescription = if (showMarginGuides) "Hide margin guides" else "Show margin guides",
                            tint = if (showMarginGuides) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        KindleTheme.entries.forEachIndexed { idx, t ->
                            val selected = kindleTheme == t
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { kindleThemeIdx = idx }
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
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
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
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Print Proof Desk or Clean Kindle Reading Sheet
            item(key = "preview_stage") {
                if (previewMode == PreviewMode.PRINT_PAGE && currentPage != null) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                                .clip(EditorialPanelShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, EditorialPanelShape)
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PrintBookPageCanvas(
                                page = currentPage,
                                fontFamily = project.formatSettings.fontFamily,
                                showMarginGuides = showMarginGuides,
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .aspectRatio((currentPage.pageWidthPt / currentPage.pageHeightPt).coerceIn(0.55f, 0.85f))
                                    .border(1.dp, Color(0xFFCBC1B1), RoundedCornerShape(2.dp))
                            )
                        }

                        // Minimal Flat Page Stepper + Section Jump Menu
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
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
                                        .clip(EditorialControlShape)
                                        .clickable(enabled = jumpTargets.isNotEmpty()) { jumpMenuOpen = true }
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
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

                        EditorialHairline()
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

            // Flat Editorial Export Section (Single latest-export location)
            item(key = "export_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Export", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${project.formatSettings.preset.displayName}  ·  Recommended: ${recommendedFormat.extension.uppercase()}",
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
                            shape = EditorialControlShape,
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Text("Export ${recommendedFormat.extension.uppercase()}")
                        }
                        OutlinedButton(
                            onClick = onOpenExportSheet,
                            modifier = Modifier.weight(1f),
                            shape = EditorialControlShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Text("All formats")
                        }
                    }

                    state.lastExport?.let { artifact ->
                        Spacer(modifier = Modifier.height(2.dp))
                        EditorialHairline()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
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
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = artifact.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatBytes(artifact.fileSizeBytes)}  ·  ${artifact.pageCountEstimate} pages",
                                    style = MaterialTheme.typography.bodySmall,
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

    // Hairline-Divided Export Formats Sheet
    if (state.showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = onDismissExportSheet,
            shape = EditorialSheetShape,
            containerColor = MaterialTheme.colorScheme.background,
            dragHandle = { EditorialDragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 26.dp)
            ) {
                Text(
                    text = "Export formats",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                EditorialHairline()

                ExportFormatRow(
                    format = ExportFormat.EPUB,
                    icon = Icons.Filled.Book,
                    recommended = recommendedFormat == ExportFormat.EPUB,
                    onExport = { onExport(ExportFormat.EPUB) }
                )
                EditorialHairline(modifier = Modifier.padding(horizontal = 20.dp))
                ExportFormatRow(
                    format = ExportFormat.PRINT_PDF,
                    icon = Icons.Filled.PictureAsPdf,
                    recommended = recommendedFormat == ExportFormat.PRINT_PDF,
                    onExport = { onExport(ExportFormat.PRINT_PDF) }
                )
                EditorialHairline(modifier = Modifier.padding(horizontal = 20.dp))
                ExportFormatRow(
                    format = ExportFormat.FORMATTED_DOCX,
                    icon = Icons.Filled.Description,
                    recommended = recommendedFormat == ExportFormat.FORMATTED_DOCX,
                    onExport = { onExport(ExportFormat.FORMATTED_DOCX) }
                )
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
        modifier = modifier.background(Color(0xFFFFFDF8), RoundedCornerShape(2.dp))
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

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            shape = EditorialControlShape,
            color = theme.bg,
            border = BorderStroke(1.dp, theme.border)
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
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

        EditorialHairline()
    }
}

@Composable
private fun ExportFormatRow(
    format: ExportFormat,
    icon: ImageVector,
    recommended: Boolean,
    onExport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (recommended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = format.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                if (recommended) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Recommended",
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
        Spacer(modifier = Modifier.width(10.dp))
        if (recommended) {
            Button(
                onClick = onExport,
                shape = EditorialControlShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Export")
            }
        } else {
            OutlinedButton(
                onClick = onExport,
                shape = EditorialControlShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("Export")
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576f)
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
    else -> "$bytes B"
}
