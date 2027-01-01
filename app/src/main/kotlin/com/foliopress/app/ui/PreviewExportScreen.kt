package com.foliopress.app.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.engine.BookPaginationEngine
import java.util.Locale

private enum class PreviewMode(val label: String) {
    PRINT_PAGE("Print Book View"),
    KINDLE_EBOOK("Kindle E-Reader")
}

private enum class KindleTheme(val label: String, val bg: Color, val fg: Color, val muted: Color) {
    PAPERWHITE("Paperwhite", Color(0xFFFAF9F5), Color(0xFF1A1A1A), Color(0xFF6B6B6B)),
    SEPIA("Sepia", Color(0xFFF3E9D2), Color(0xFF3A2E20), Color(0xFF7B6A55)),
    NIGHT("Night", Color(0xFF141619), Color(0xFFE6E2DA), Color(0xFF9198A4))
}

@Composable
fun PreviewExportScreen(
    state: FolioUiState,
    onExport: (ExportFormat) -> Unit,
    onSaveExport: (ExportedArtifact) -> Unit,
    onShareExport: (ExportedArtifact) -> Unit,
    onOpenExport: (ExportedArtifact) -> Unit,
    onGoToStudio: () -> Unit
) {
    val project = state.activeProject
    if (project == null) {
        EmptyManuscriptPlaceholder(
            title = "No Formatted Book Yet",
            subtitle = "Import a manuscript in Studio to preview print pages, Kindle layout, and export EPUB, PDF, or DOCX files.",
            onAction = onGoToStudio
        )
        return
    }

    var previewMode by remember { mutableStateOf(PreviewMode.PRINT_PAGE) }
    var showMarginGuides by remember { mutableStateOf(true) }
    var pageIdx by remember(project.id, state.pages.size) { mutableIntStateOf(0) }
    var kindleTheme by remember { mutableStateOf(KindleTheme.PAPERWHITE) }
    var kindleChapterIdx by remember(project.id) { mutableIntStateOf(0) }

    val safePageIdx = pageIdx.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0))
    val currentPage = state.pages.getOrNull(safePageIdx)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Preview Mode Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    PreviewMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = previewMode == mode,
                            onClick = { previewMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(idx, PreviewMode.entries.size)
                        ) {
                            Text(mode.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (previewMode == PreviewMode.PRINT_PAGE) {
                    FilterChip(
                        selected = showMarginGuides,
                        onClick = { showMarginGuides = !showMarginGuides },
                        label = { Text("Guides") },
                        leadingIcon = { Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Live Book Canvas or Kindle E-Reader Preview
        item {
            if (previewMode == PreviewMode.PRINT_PAGE && currentPage != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Page sheet preview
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
                                .shadow(8.dp, RoundedCornerShape(6.dp))
                        )
                    }

                    // Page stepper bar
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { pageIdx = (safePageIdx - 1).coerceAtLeast(0) },
                                enabled = safePageIdx > 0
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous page")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Page ${safePageIdx + 1} of ${state.pages.size}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${currentPage.chapterTitle} · ${String.format(Locale.US, "%.2f", project.formatSettings.pageWidthInches)}×${String.format(Locale.US, "%.2f", project.formatSettings.pageHeightInches)} in",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { pageIdx = (safePageIdx + 1).coerceAtMost(state.pages.lastIndex) },
                                enabled = safePageIdx < state.pages.lastIndex
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next page")
                            }
                        }
                    }

                    // Quick jump chips for front-matter & chapter starts
                    val jumpTargets = remember(state.pages) {
                        state.pages.mapIndexedNotNull { idx, p ->
                            if (p.kind != BookPaginationEngine.PageKind.BODY) idx to p.chapterTitle else null
                        }
                    }
                    if (jumpTargets.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            jumpTargets.forEach { (idx, label) ->
                                FilterChip(
                                    selected = idx == safePageIdx,
                                    onClick = { pageIdx = idx },
                                    label = { Text(label.take(22)) }
                                )
                            }
                        }
                    }
                }
            } else {
                KindleReaderPreviewCard(
                    project = project,
                    theme = kindleTheme,
                    selectedChapterIdx = kindleChapterIdx,
                    onSelectTheme = { kindleTheme = it },
                    onSelectChapter = { kindleChapterIdx = it }
                )
            }
        }

        // Last Exported Artifact Banner (Save / Share / Open)
        state.lastExport?.let { artifact ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Export Ready", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${artifact.fileName} (${formatBytes(artifact.fileSizeBytes)} · ${artifact.pageCountEstimate} pages)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveExport(artifact) },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save")
                            }
                            OutlinedButton(
                                onClick = { onShareExport(artifact) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share")
                            }
                            OutlinedButton(
                                onClick = { onOpenExport(artifact) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Open")
                            }
                        }
                    }
                }
            }
        }

        // Export Format Cards
        item {
            Text("Publish & Export", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExportActionCard(
                    format = ExportFormat.EPUB,
                    icon = Icons.Outlined.Book,
                    recommended = project.formatSettings.preset.recommendedExport == ExportFormat.EPUB,
                    onExport = { onExport(ExportFormat.EPUB) }
                )
                ExportActionCard(
                    format = ExportFormat.PRINT_PDF,
                    icon = Icons.Outlined.PictureAsPdf,
                    recommended = project.formatSettings.preset.recommendedExport == ExportFormat.PRINT_PDF,
                    onExport = { onExport(ExportFormat.PRINT_PDF) }
                )
                ExportActionCard(
                    format = ExportFormat.FORMATTED_DOCX,
                    icon = Icons.Outlined.Description,
                    recommended = project.formatSettings.preset.recommendedExport == ExportFormat.FORMATTED_DOCX,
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
    val baseTypeface = remember(fontFamily) {
        when (fontFamily) {
            BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> Typeface.SERIF
            BookFontFamily.MODERN_SANS -> Typeface.SANS_SERIF
            BookFontFamily.MANUSCRIPT_MONO -> Typeface.MONOSPACE
        }
    }

    Canvas(
        modifier = modifier.background(Color(0xFFFFFDF8), RoundedCornerShape(6.dp))
    ) {
        val scale = size.width / page.pageWidthPt

        // Optional margin & gutter overlay guides
        if (showMarginGuides) {
            val leftPx = page.leftMarginPt * scale
            val rightPx = (page.pageWidthPt - page.rightMarginPt) * scale
            val topPx = page.topMarginPt * scale
            val botPx = (page.pageHeightPt - page.bottomMarginPt) * scale

            drawRect(
                color = Color(0x55B8532A),
                topLeft = Offset(leftPx, topPx),
                size = Size((rightPx - leftPx).coerceAtLeast(1f), (botPx - topPx).coerceAtLeast(1f)),
                style = Stroke(
                    width = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            )
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(26, 26, 26)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(112, 108, 102)
            typeface = baseTypeface
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(155, 145, 134)
            strokeWidth = 0.8f * scale
        }

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val textLeft = page.leftMarginPt * scale
            val textRight = (page.pageWidthPt - page.rightMarginPt) * scale
            val usableW = (textRight - textLeft).coerceAtLeast(20f)

            // Running header
            page.runningHeader?.takeIf { it.isNotBlank() }?.let { header ->
                mutedPaint.textSize = 8.2f * scale
                mutedPaint.typeface = Typeface.create(baseTypeface, Typeface.ITALIC)
                val w = mutedPaint.measureText(header)
                val x = textLeft + (usableW - w) / 2f
                val y = (page.topMarginPt * 0.62f * scale).coerceAtLeast(12f * scale)
                nc.drawText(header, x, y, mutedPaint)
            }

            // Lines
            for (line in page.lines) {
                val yPx = line.yBaselinePt * scale
                if (line.style == BookPaginationEngine.LineStyle.CHAPTER_RULE) {
                    val rw = usableW * 0.28f
                    val sx = textLeft + (usableW - rw) / 2f
                    nc.drawLine(sx, yPx, sx + rw, yPx, rulePaint)
                    continue
                }

                val styleFlag = when {
                    line.isBold && line.isItalic -> Typeface.BOLD_ITALIC
                    line.isBold -> Typeface.BOLD
                    line.isItalic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                textPaint.typeface = Typeface.create(baseTypeface, styleFlag)
                textPaint.textSize = line.fontSizePt * scale

                if (line.style == BookPaginationEngine.LineStyle.TOC_ENTRY && line.rightColumnText != null) {
                    val pgW = textPaint.measureText(line.rightColumnText)
                    nc.drawText(line.text, textLeft, yPx, textPaint)
                    nc.drawText(line.rightColumnText, textRight - pgW, yPx, textPaint)
                    continue
                }

                val startX = textLeft + line.xOffsetPt * scale
                val lineAvail = (textRight - startX).coerceAtLeast(20f)

                if (line.justifyLine) {
                    val words = line.text.split(' ').filter { it.isNotEmpty() }
                    if (words.size > 1) {
                        val wordsW = words.sumOf { textPaint.measureText(it).toDouble() }.toFloat()
                        val gap = ((lineAvail - wordsW) / (words.size - 1))
                            .coerceIn(textPaint.measureText(" ") * 0.6f, textPaint.textSize * 2.2f)
                        var x = startX
                        for (word in words) {
                            nc.drawText(word, x, yPx, textPaint)
                            x += textPaint.measureText(word) + gap
                        }
                    } else {
                        nc.drawText(line.text, startX, yPx, textPaint)
                    }
                } else {
                    val w = textPaint.measureText(line.text)
                    val x = when (line.alignment) {
                        BookTextAlignment.CENTER -> textLeft + (usableW - w) / 2f
                        BookTextAlignment.RIGHT -> textRight - w
                        BookTextAlignment.LEFT, BookTextAlignment.JUSTIFIED -> startX
                    }
                    nc.drawText(line.text, x, yPx, textPaint)
                }
            }

            // Page number footer
            page.displayPageNumber?.let { num ->
                mutedPaint.textSize = 9f * scale
                mutedPaint.typeface = baseTypeface
                val label = num.toString()
                val w = mutedPaint.measureText(label)
                val x = textLeft + (usableW - w) / 2f
                val y = (page.pageHeightPt - page.bottomMarginPt * 0.48f) * scale
                nc.drawText(label, x, y, mutedPaint)
            }
        }
    }
}

@Composable
private fun KindleReaderPreviewCard(
    project: ManuscriptProject,
    theme: KindleTheme,
    selectedChapterIdx: Int,
    onSelectTheme: (KindleTheme) -> Unit,
    onSelectChapter: (Int) -> Unit
) {
    val safeChIdx = selectedChapterIdx.coerceIn(0, (project.chapters.size - 1).coerceAtLeast(0))
    val chapter = project.chapters.getOrNull(safeChIdx) ?: return
    val cfg = project.formatSettings

    val fontFamily = when (cfg.fontFamily) {
        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> FontFamily.Serif
        BookFontFamily.MODERN_SANS -> FontFamily.SansSerif
        BookFontFamily.MANUSCRIPT_MONO -> FontFamily.Monospace
    }
    val textAlign = when (cfg.textAlignment) {
        BookTextAlignment.JUSTIFIED -> TextAlign.Justify
        BookTextAlignment.LEFT -> TextAlign.Start
        BookTextAlignment.CENTER -> TextAlign.Center
        BookTextAlignment.RIGHT -> TextAlign.End
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                KindleTheme.entries.forEach { t ->
                    FilterChip(
                        selected = theme == t,
                        onClick = { onSelectTheme(t) },
                        label = { Text(t.label) }
                    )
                }
            }
        }

        // Kindle bezel + viewport
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF1F2227),
            shadowElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.bg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = project.metadata.title.uppercase(),
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = theme.muted,
                            textAlign = TextAlign.Center,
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
                        Spacer(modifier = Modifier.height(4.dp))

                        var firstPara = true
                        chapter.blocks.take(8).forEach { block ->
                            when (block.type) {
                                BlockType.PARAGRAPH -> {
                                    val indentPrefix = if (firstPara && cfg.noIndentFirstParagraph) "" else "\u2003\u2003"
                                    Text(
                                        text = indentPrefix + block.text,
                                        fontFamily = fontFamily,
                                        fontSize = (cfg.fontSizePt + 2.5f).sp,
                                        lineHeight = ((cfg.fontSizePt + 2.5f) * cfg.lineSpacing).sp,
                                        color = theme.fg,
                                        textAlign = textAlign,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    firstPara = false
                                }
                                BlockType.SUBHEADING -> {
                                    Text(
                                        text = block.text,
                                        fontFamily = fontFamily,
                                        fontSize = (cfg.fontSizePt + 4f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.fg
                                    )
                                    firstPara = true
                                }
                                BlockType.BLOCKQUOTE -> {
                                    Text(
                                        text = block.text,
                                        fontFamily = fontFamily,
                                        fontSize = (cfg.fontSizePt + 2f).sp,
                                        fontStyle = FontStyle.Italic,
                                        color = theme.muted,
                                        modifier = Modifier.padding(start = 16.dp, end = 8.dp)
                                    )
                                }
                                BlockType.SCENE_BREAK -> {
                                    Text(
                                        text = cfg.sceneBreakSymbol,
                                        fontFamily = fontFamily,
                                        fontSize = 14.sp,
                                        color = theme.muted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    )
                                    firstPara = true
                                }
                                BlockType.LIST_ITEM -> {
                                    Text(
                                        text = "•  ${block.text}",
                                        fontFamily = fontFamily,
                                        fontSize = (cfg.fontSizePt + 2.5f).sp,
                                        color = theme.fg
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Ch ${safeChIdx + 1} of ${project.chapters.size}",
                                fontSize = 10.sp,
                                color = theme.muted
                            )
                            Text(
                                text = "Kindle Reflowable Preview",
                                fontSize = 10.sp,
                                color = theme.muted
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            project.chapters.forEachIndexed { idx, ch ->
                FilterChip(
                    selected = idx == safeChIdx,
                    onClick = { onSelectChapter(idx) },
                    label = { Text(ch.title.take(20)) }
                )
            }
        }
    }
}

@Composable
private fun ExportActionCard(
    format: ExportFormat,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    recommended: Boolean,
    onExport: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (recommended) 1.5.dp else 1.dp,
            color = if (recommended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(format.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (recommended) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Best Fit",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Text(
                    format.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onExport,
                shape = RoundedCornerShape(10.dp),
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
