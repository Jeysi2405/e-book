package com.foliopress.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.ui.theme.LocalIsDarkTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HeroShowcaseShape = RoundedCornerShape(22.dp)
private val ShelfStageShape = RoundedCornerShape(18.dp)

@Composable
fun StudioScreen(
    state: FolioUiState,
    onOpenImportSheet: () -> Unit,
    onLoadSample: () -> Unit,
    onOpenProject: (ManuscriptProject) -> Unit,
    onOpenBookInfo: (ManuscriptProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAutoFixAndFormat: (PublishingPreset) -> Unit,
    onOpenProofread: () -> Unit,
    onOpenEditor: () -> Unit,
    onGoToExport: () -> Unit
) {
    var optionsSheetProject by remember { mutableStateOf<ManuscriptProject?>(null) }
    var pendingDeleteProject by remember { mutableStateOf<ManuscriptProject?>(null) }
    var isShelfGrid by rememberSaveable { mutableStateOf(true) }
    var isSearchVisible by rememberSaveable { mutableStateOf(false) }
    val searchFieldState = rememberTextFieldState()
    val searchQuery = searchFieldState.text.toString()

    if (state.projects.isEmpty()) {
        EmptyLibraryView(
            onImport = onOpenImportSheet,
            onTrySample = onLoadSample
        )
        return
    }

    val otherProjects = remember(state.projects, state.activeProject?.id) {
        state.projects.filterNot { it.id == state.activeProject?.id }
    }
    val filteredOtherProjects = remember(otherProjects, searchQuery) {
        filterLibraryProjects(otherProjects, searchQuery)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        state.activeProject?.let { active ->
            item(key = "active_hero") {
                AnimatedContent(
                    targetState = active,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(140))
                    },
                    contentKey = { it.id },
                    label = "active_book_hero_transition"
                ) { currentActive ->
                    ActiveBookShowcaseCard(
                        project = currentActive,
                        state = state,
                        onOpenEditor = onOpenEditor,
                        onOpenProofread = onOpenProofread,
                        onOpenOptions = { optionsSheetProject = currentActive },
                        onAutoFixAndFormat = { onAutoFixAndFormat(currentActive.formatSettings.preset) },
                        onGoToExport = onGoToExport
                    )
                }
            }
        }

        if (otherProjects.isNotEmpty()) {
            item(key = "library_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Library",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = ModernPillShape,
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Text(
                                    text = "${otherProjects.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (otherProjects.size >= 2 || isSearchVisible) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSearchVisible) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            isSearchVisible = !isSearchVisible
                                            if (!isSearchVisible) searchFieldState.clearText()
                                        }
                                        .semantics { contentDescription = "Search library" }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isSearchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = if (isSearchVisible) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            LibraryViewModeToggle(
                                isGrid = isShelfGrid,
                                onSelectGrid = { isShelfGrid = it }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isSearchVisible,
                        enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(180)),
                        exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(130))
                    ) {
                        LibrarySearchBar(
                            state = searchFieldState,
                            onClear = { searchFieldState.clearText() }
                        )
                    }
                }
            }

            item(key = "library_collection") {
                if (filteredOtherProjects.isEmpty()) {
                    Surface(
                        shape = ModernCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No matching manuscripts",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Try a different title, author, or format name.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = { searchFieldState.clearText() },
                                shape = ModernPillShape
                            ) {
                                Text("Clear search")
                            }
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = isShelfGrid,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                        },
                        label = "library_layout_mode"
                    ) { gridMode ->
                        if (gridMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                filteredOtherProjects.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        pair.forEach { proj ->
                                            ShelfBookCard(
                                                project = proj,
                                                onOpen = { onOpenProject(proj) },
                                                onOpenOptions = { optionsSheetProject = proj },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = ModernCardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    filteredOtherProjects.forEachIndexed { idx, proj ->
                                        LibraryBookRow(
                                            project = proj,
                                            onOpen = { onOpenProject(proj) },
                                            onOpenOptions = { optionsSheetProject = proj }
                                        )
                                        if (idx < filteredOtherProjects.lastIndex) {
                                            ModernHairline(modifier = Modifier.padding(start = 74.dp, end = 16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "quick_import_card") {
            QuickImportFooterCard(
                hasOtherBooks = otherProjects.isNotEmpty(),
                onImport = onOpenImportSheet
            )
        }
    }

    optionsSheetProject?.let { target ->
        val isActiveBook = state.activeProject?.id == target.id
        ManuscriptOptionsSheet(
            project = target,
            isActiveBook = isActiveBook,
            onDismiss = { optionsSheetProject = null },
            onPrimaryAction = {
                optionsSheetProject = null
                if (isActiveBook) {
                    onOpenEditor()
                } else {
                    onOpenProject(target)
                }
            },
            onProofread = if (isActiveBook) {
                {
                    optionsSheetProject = null
                    onOpenProofread()
                }
            } else {
                null
            },
            onExport = if (isActiveBook) {
                {
                    optionsSheetProject = null
                    onGoToExport()
                }
            } else {
                null
            },
            onBookInfo = {
                optionsSheetProject = null
                onOpenBookInfo(target)
            },
            onDelete = {
                optionsSheetProject = null
                pendingDeleteProject = target
            }
        )
    }

    pendingDeleteProject?.let { target ->
        val words = remember(target) { countProjectWords(target) }
        val pageRatio = (target.formatSettings.pageWidthInches / target.formatSettings.pageHeightInches)
            .coerceIn(0.60f, 0.78f)
        val coverTone = remember(target.id) { bookCoverToneFor(target.id) }

        ModernConfirmationSheet(
            title = "Delete manuscript?",
            subtitle = "Permanent action · Cannot be undone",
            icon = Icons.Rounded.DeleteOutline,
            confirmLabel = "Delete manuscript",
            confirmIcon = Icons.Rounded.DeleteOutline,
            destructive = true,
            onConfirm = {
                onDeleteProject(target.id)
                pendingDeleteProject = null
            },
            onDismiss = { pendingDeleteProject = null }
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
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TypographicBookCover(
                        title = target.metadata.title,
                        author = target.metadata.author,
                        bookFont = target.formatSettings.fontFamily,
                        pageRatio = pageRatio,
                        sizeVariant = BookCoverSize.COMPACT,
                        tone = coverTone,
                        modifier = Modifier.width(46.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = target.metadata.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = target.metadata.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${target.chapters.size} ${if (target.chapters.size == 1) "chapter" else "chapters"} · ${formatCompactWordCount(words)} words · ${target.formatSettings.preset.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "This removes the manuscript and its local project files from FolioPress. Exported files already saved to your device will not be affected.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyLibraryView(
    onImport: () -> Unit,
    onTrySample: () -> Unit
) {
    val supportedFormats = remember { listOf("DOCX", "PDF", "RTF", "MD", "TXT") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Sculptural fanned archival book trio
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp),
            contentAlignment = Alignment.Center
        ) {
            TypographicBookCover(
                title = "Collected Essays",
                author = "Archival",
                bookFont = BookFontFamily.BOOK_SERIF,
                pageRatio = 0.67f,
                sizeVariant = BookCoverSize.SHELF,
                tone = BookCoverTone.STONE,
                editionLabel = "KDP 6×9",
                modifier = Modifier
                    .width(92.dp)
                    .offset(x = (-62).dp, y = 10.dp)
                    .graphicsLayer { rotationZ = -10f }
            )
            TypographicBookCover(
                title = "Field Notes",
                author = "Press Edition",
                bookFont = BookFontFamily.MODERN_SANS,
                pageRatio = 0.67f,
                sizeVariant = BookCoverSize.SHELF,
                tone = BookCoverTone.ALABASTER,
                editionLabel = "EPUB 3",
                modifier = Modifier
                    .width(92.dp)
                    .offset(x = 62.dp, y = 10.dp)
                    .graphicsLayer { rotationZ = 10f }
            )
            TypographicBookCover(
                title = "FolioPress",
                author = "Studio Edition",
                bookFont = BookFontFamily.BOOK_SERIF,
                pageRatio = 0.67f,
                sizeVariant = BookCoverSize.HERO,
                tone = BookCoverTone.OBSIDIAN,
                editionLabel = "FIRST DRAFT",
                modifier = Modifier.width(106.dp)
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Start your first book",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Import a manuscript to proofread, typeset for Kindle or print, and export ready-to-publish editions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            supportedFormats.forEach { ext ->
                Surface(
                    shape = ModernPillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = ext,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onImport,
                modifier = Modifier.fillMaxWidth(),
                shape = ModernPillShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import manuscript")
            }

            FilledTonalButton(
                onClick = onTrySample,
                modifier = Modifier.fillMaxWidth(),
                shape = ModernPillShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open sample manuscript")
            }
        }
    }
}

@Composable
private fun ActiveBookShowcaseCard(
    project: ManuscriptProject,
    state: FolioUiState,
    onOpenEditor: () -> Unit,
    onOpenProofread: () -> Unit,
    onOpenOptions: () -> Unit,
    onAutoFixAndFormat: () -> Unit,
    onGoToExport: () -> Unit
) {
    val analysis = state.analysis
    val pageCount = if (state.pages.isNotEmpty()) state.pages.size else analysis.estimatedPrintPages
    val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches)
        .coerceIn(0.60f, 0.78f)
    val coverTone = remember(project.id) { bookCoverToneFor(project.id) }
    val updatedLabel = remember(project.updatedAtEpochMs) {
        formatRelativeUpdatedDate(project.updatedAtEpochMs)
    }
    val isReady = analysis.issues.isEmpty()
    val readinessFraction = (analysis.readinessScore.coerceIn(0, 100)) / 100f

    Surface(
        shape = HeroShowcaseShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top eyebrow row: live status indicator + updated time + menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (isReady) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                    )
                    Text(
                        text = if (isReady) "READY · $updatedLabel" else "CURRENTLY EDITING · $updatedLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.65.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ModernCircleIconButton(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "Manuscript options",
                    onClick = onOpenOptions,
                    size = 32.dp,
                    iconSize = 18.dp
                )
            }

            // Centerpiece split: tactile hardcover + editorial title block & readiness
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.Top
            ) {
                TypographicBookCover(
                    title = project.metadata.title,
                    author = project.metadata.author,
                    bookFont = project.formatSettings.fontFamily,
                    pageRatio = pageRatio,
                    sizeVariant = BookCoverSize.HERO,
                    tone = coverTone,
                    editionLabel = project.formatSettings.preset.shortLabel,
                    modifier = Modifier
                        .width(106.dp)
                        .clickable(onClick = onOpenEditor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = ModernPillShape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = "${project.formatSettings.preset.shortLabel} · ${project.formatSettings.preset.trimSummary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = project.metadata.title,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = project.metadata.author,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Readiness status + crisp progress track
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(ModernInnerShape)
                            .clickable(onClick = onOpenProofread)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isReady) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (isReady) {
                                        "Ready to export"
                                    } else {
                                        "${analysis.issues.size} ${if (analysis.issues.size == 1) "issue" else "issues"} to review"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isReady) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${analysis.readinessScore}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isReady) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(ModernPillShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(readinessFraction.coerceAtLeast(0.04f))
                                    .fillMaxHeight()
                                    .clip(ModernPillShape)
                                    .background(
                                        if (isReady) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            // Editorial 3-column metrics strip
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ModernHairline()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroMetricCell(
                        value = formatCompactWordCount(analysis.wordCount),
                        label = "Words",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    HeroMetricCell(
                        value = "${analysis.chapterCount}",
                        label = if (analysis.chapterCount == 1) "Chapter" else "Chapters",
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        thickness = 0.75.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    HeroMetricCell(
                        value = "$pageCount",
                        label = "Pages · ~${analysis.estimatedReadingMinutes.coerceAtLeast(1)}m",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Dual action footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isReady) {
                    Button(
                        onClick = onAutoFixAndFormat,
                        modifier = Modifier.weight(1.45f),
                        shape = ModernPillShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Fix & format",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Button(
                        onClick = onGoToExport,
                        modifier = Modifier.weight(1.45f),
                        shape = ModernPillShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Preview & export",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onOpenEditor,
                    modifier = Modifier.weight(1f),
                    shape = ModernPillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }
            }
        }
    }
}

@Composable
private fun HeroMetricCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LibraryViewModeToggle(
    isGrid: Boolean,
    onSelectGrid: (Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val activeBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        shape = ModernPillShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ViewModeIconPill(
                icon = Icons.Rounded.GridView,
                contentDesc = "Shelf grid view",
                selected = isGrid,
                activeBg = activeBg,
                onClick = { onSelectGrid(true) }
            )
            ViewModeIconPill(
                icon = Icons.Rounded.ViewAgenda,
                contentDesc = "List view",
                selected = !isGrid,
                activeBg = activeBg,
                onClick = { onSelectGrid(false) }
            )
        }
    }
}

@Composable
private fun ViewModeIconPill(
    icon: ImageVector,
    contentDesc: String,
    selected: Boolean,
    activeBg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else androidx.compose.ui.graphics.Color.Transparent,
        label = "view_mode_bg"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "view_mode_tint"
    )

    Box(
        modifier = Modifier
            .size(width = 34.dp, height = 28.dp)
            .clip(ModernPillShape)
            .background(bg)
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun LibrarySearchBar(
    state: TextFieldState,
    onClear: () -> Unit
) {
    val isEmpty = state.text.isEmpty()

    Surface(
        shape = ModernPillShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (isEmpty) {
                    Text(
                        text = "Search by title, author, or preset",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    state = state,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!isEmpty) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClear)
                )
            }
        }
    }
}

@Composable
private fun ShelfBookCard(
    project: ManuscriptProject,
    onOpen: () -> Unit,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches)
        .coerceIn(0.60f, 0.78f)
    val coverTone = remember(project.id) { bookCoverToneFor(project.id) }
    val wordCount = remember(project) { countProjectWords(project) }
    val updatedLabel = remember(project.updatedAtEpochMs) {
        formatRelativeUpdatedDate(project.updatedAtEpochMs)
    }

    Column(
        modifier = modifier
            .clip(ShelfStageShape)
            .clickable(onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Gallery plinth holding the sculptural book cover
        Surface(
            shape = ShelfStageShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                TypographicBookCover(
                    title = project.metadata.title,
                    author = project.metadata.author,
                    bookFont = project.formatSettings.fontFamily,
                    pageRatio = pageRatio,
                    sizeVariant = BookCoverSize.SHELF,
                    tone = coverTone,
                    editionLabel = project.formatSettings.preset.shortLabel,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 24.dp, bottom = 18.dp, start = 16.dp, end = 16.dp)
                        .width(92.dp)
                )

                IconButton(
                    onClick = onOpenOptions,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Book options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = project.metadata.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = project.metadata.author,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatCompactWordCount(wordCount)} w · ${project.chapters.size} ch · $updatedLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LibraryBookRow(
    project: ManuscriptProject,
    onOpen: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches)
        .coerceIn(0.60f, 0.78f)
    val coverTone = remember(project.id) { bookCoverToneFor(project.id) }
    val wordCount = remember(project) { countProjectWords(project) }
    val updatedLabel = remember(project.updatedAtEpochMs) {
        formatRelativeUpdatedDate(project.updatedAtEpochMs)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 6.dp, top = 13.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TypographicBookCover(
            title = project.metadata.title,
            author = project.metadata.author,
            bookFont = project.formatSettings.fontFamily,
            pageRatio = pageRatio,
            sizeVariant = BookCoverSize.COMPACT,
            tone = coverTone,
            modifier = Modifier.width(44.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = project.metadata.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${project.metadata.author} · $updatedLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${project.formatSettings.preset.shortLabel} · ${formatCompactWordCount(wordCount)} words · ${project.chapters.size} ch",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onOpenOptions) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = "Book options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickImportFooterCard(
    hasOtherBooks: Boolean,
    onImport: () -> Unit
) {
    Surface(
        shape = ModernCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(ModernCardShape)
            .clickable(onClick = onImport)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (hasOtherBooks) "Import another manuscript" else "Add another manuscript",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Word (.docx), PDF, RTF, Markdown, or plain text",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ManuscriptOptionsSheet(
    project: ManuscriptProject,
    isActiveBook: Boolean,
    onDismiss: () -> Unit,
    onPrimaryAction: () -> Unit,
    onProofread: (() -> Unit)?,
    onExport: (() -> Unit)?,
    onBookInfo: () -> Unit,
    onDelete: () -> Unit
) {
    val wordCount = remember(project) { countProjectWords(project) }
    val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches)
        .coerceIn(0.60f, 0.78f)
    val coverTone = remember(project.id) { bookCoverToneFor(project.id) }
    val updatedLabel = remember(project.updatedAtEpochMs) {
        formatRelativeUpdatedDate(project.updatedAtEpochMs)
    }

    ModernModalSheet(
        title = "Manuscript options",
        subtitle = if (isActiveBook) "Active workspace · Updated $updatedLabel" else "Library · Updated $updatedLabel",
        icon = Icons.Rounded.AutoStories,
        onDismiss = onDismiss
    ) {
        // Book identity card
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
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TypographicBookCover(
                    title = project.metadata.title,
                    author = project.metadata.author,
                    bookFont = project.formatSettings.fontFamily,
                    pageRatio = pageRatio,
                    sizeVariant = BookCoverSize.COMPACT,
                    tone = coverTone,
                    modifier = Modifier.width(48.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = project.metadata.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = project.metadata.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.formatSettings.preset.shortLabel} · ${project.chapters.size} ch · ${formatCompactWordCount(wordCount)} words",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Workspace actions group
        Surface(
            shape = ModernGroupCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ModernSheetActionRow(
                    icon = if (isActiveBook) Icons.Rounded.EditNote else Icons.Rounded.AutoStories,
                    title = if (isActiveBook) "Edit manuscript" else "Open in workspace",
                    subtitle = if (isActiveBook) "Write chapters and adjust book layout" else "Make this your active book",
                    onClick = onPrimaryAction
                )
                if (onProofread != null) {
                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                    ModernSheetActionRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Proofread & review",
                        subtitle = "Inspect typos, spacing, and typography",
                        onClick = onProofread
                    )
                }
                if (onExport != null) {
                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                    ModernSheetActionRow(
                        icon = Icons.Rounded.Book,
                        title = "Preview & export",
                        subtitle = "Print PDF, Kindle EPUB, or Word DOCX",
                        onClick = onExport
                    )
                }
                ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                ModernSheetActionRow(
                    icon = Icons.Rounded.Info,
                    title = "Book info",
                    subtitle = "Title, author, copyright, ISBN, and blurb",
                    onClick = onBookInfo
                )
            }
        }

        // Destructive action group
        Surface(
            shape = ModernGroupCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            ModernSheetActionRow(
                icon = Icons.Rounded.DeleteOutline,
                title = "Delete manuscript",
                subtitle = "Remove permanently from FolioPress",
                destructive = true,
                onClick = onDelete
            )
        }
    }
}

internal fun countProjectWords(project: ManuscriptProject): Int {
    var total = 0
    project.chapters.forEach { chapter ->
        chapter.blocks.forEach { block ->
            val trimmed = block.text.trim()
            if (trimmed.isNotEmpty()) {
                var inWord = false
                for (ch in trimmed) {
                    if (ch.isWhitespace()) {
                        inWord = false
                    } else if (!inWord) {
                        inWord = true
                        total++
                    }
                }
            }
        }
    }
    return total
}

internal fun formatCompactWordCount(words: Int): String {
    val safe = words.coerceAtLeast(0)
    return when {
        safe < 1_000 -> safe.toString()
        safe < 10_000 -> String.format(Locale.US, "%.1fk", safe / 1_000.0)
        safe < 1_000_000 -> "${safe / 1_000}k"
        else -> String.format(Locale.US, "%.1fM", safe / 1_000_000.0)
    }
}

private val ShortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)

internal fun formatRelativeUpdatedDate(
    updatedAtEpochMs: Long,
    nowEpochMs: Long = System.currentTimeMillis()
): String {
    if (updatedAtEpochMs <= 0L) return "Recently"
    val diffMs = (nowEpochMs - updatedAtEpochMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        hours < 24L -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7L -> "${days}d ago"
        else -> Instant.ofEpochMilli(updatedAtEpochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(ShortDateFormatter)
    }
}

internal fun filterLibraryProjects(
    projects: List<ManuscriptProject>,
    query: String
): List<ManuscriptProject> {
    val normalized = query.trim()
    if (normalized.isEmpty()) return projects
    return projects.filter { proj ->
        proj.metadata.title.contains(normalized, ignoreCase = true) ||
            proj.metadata.author.contains(normalized, ignoreCase = true) ||
            proj.formatSettings.preset.shortLabel.contains(normalized, ignoreCase = true) ||
            proj.sourceFileName.contains(normalized, ignoreCase = true)
    }
}
