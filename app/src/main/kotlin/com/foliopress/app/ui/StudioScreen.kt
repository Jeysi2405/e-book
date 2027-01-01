package com.foliopress.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset

@Composable
fun StudioScreen(
    state: FolioUiState,
    onOpenImportSheet: () -> Unit,
    onLoadSample: () -> Unit,
    onOpenProject: (ManuscriptProject) -> Unit,
    onOpenBookInfo: (ManuscriptProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAutoFixAndFormat: (PublishingPreset) -> Unit,
    onGoToExport: () -> Unit
) {
    var pendingDeleteProject by remember { mutableStateOf<ManuscriptProject?>(null) }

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        state.activeProject?.let { active ->
            item(key = "active_hero") {
                ActiveBookHeroCard(
                    project = active,
                    state = state,
                    onBookInfo = { onOpenBookInfo(active) },
                    onRequestDelete = { pendingDeleteProject = active },
                    onAutoFixAndFormat = { onAutoFixAndFormat(active.formatSettings.preset) },
                    onGoToExport = onGoToExport
                )
            }
        }

        if (otherProjects.isNotEmpty()) {
            item(key = "library_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Library (${otherProjects.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Surface(
                        shape = ModernCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            otherProjects.forEachIndexed { idx, proj ->
                                LibraryBookRow(
                                    project = proj,
                                    onOpen = { onOpenProject(proj) },
                                    onBookInfo = { onOpenBookInfo(proj) },
                                    onRequestDelete = { pendingDeleteProject = proj }
                                )
                                if (idx < otherProjects.lastIndex) {
                                    ModernHairline(modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteProject?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            shape = ModernDialogShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete manuscript?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "Remove \"${target.metadata.title}\" from FolioPress? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(target.id)
                        pendingDeleteProject = null
                    },
                    shape = ModernPillShape
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProject = null },
                    shape = ModernPillShape
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EmptyLibraryView(
    onImport: () -> Unit,
    onTrySample: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TypographicBookCover(
                title = "FolioPress",
                author = "Manuscript",
                bookFont = BookFontFamily.BOOK_SERIF,
                pageRatio = 0.67f,
                modifier = Modifier.width(78.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "No manuscripts yet",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Import a Word, PDF, RTF, Markdown, or plain text draft to proofread, typeset, and export for Kindle or print.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onImport,
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp)
                ) {
                    Text("Import manuscript")
                }
                FilledTonalButton(
                    onClick = onTrySample,
                    shape = ModernPillShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 13.dp)
                ) {
                    Text("Open sample")
                }
            }
        }
    }
}

@Composable
private fun ActiveBookHeroCard(
    project: ManuscriptProject,
    state: FolioUiState,
    onBookInfo: () -> Unit,
    onRequestDelete: () -> Unit,
    onAutoFixAndFormat: () -> Unit,
    onGoToExport: () -> Unit
) {
    val analysis = state.analysis
    val pageCount = if (state.pages.isNotEmpty()) state.pages.size else analysis.estimatedPrintPages
    val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches).coerceIn(0.60f, 0.78f)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = ModernCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                TypographicBookCover(
                    title = project.metadata.title,
                    author = project.metadata.author,
                    bookFont = project.formatSettings.fontFamily,
                    pageRatio = pageRatio,
                    modifier = Modifier.width(86.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = project.formatSettings.preset.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Manuscript options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Book info") },
                                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onBookInfo()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onRequestDelete()
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = project.metadata.title,
                        style = MaterialTheme.typography.titleLarge,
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

                    Text(
                        text = "${analysis.wordCount} words · ${analysis.chapterCount} ch · $pageCount pp",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (analysis.issues.isEmpty()) {
                            "Ready to export · ${analysis.readinessScore}% score"
                        } else {
                            "${analysis.issues.size} proofreading issues"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (analysis.issues.isEmpty()) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            if (analysis.issues.isNotEmpty()) {
                Button(
                    onClick = onAutoFixAndFormat,
                    modifier = Modifier.fillMaxWidth(),
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text("Proofread & format (${analysis.issues.size})")
                }
            } else {
                Button(
                    onClick = onGoToExport,
                    modifier = Modifier.fillMaxWidth(),
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text("Preview & export")
                }
            }
        }
    }
}

@Composable
private fun LibraryBookRow(
    project: ManuscriptProject,
    onOpen: () -> Unit,
    onBookInfo: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val pageRatio = (project.formatSettings.pageWidthInches / project.formatSettings.pageHeightInches).coerceIn(0.60f, 0.78f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TypographicBookCover(
            title = project.metadata.title,
            author = project.metadata.author,
            bookFont = project.formatSettings.fontFamily,
            pageRatio = pageRatio,
            compact = true,
            modifier = Modifier.width(38.dp)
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
                text = "${project.metadata.author} · ${project.chapters.size} ch · ${project.formatSettings.preset.shortLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Book options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Book info") },
                    leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onBookInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRequestDelete()
                    }
                )
            }
        }
    }
}
