package com.foliopress.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
    ) {
        state.activeProject?.let { active ->
            item(key = "active_folio") {
                ActiveFolioSection(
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
            item(key = "library_divider") {
                EditorialHairline()
            }
            item(key = "library_header") {
                Text(
                    text = "Library (${otherProjects.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp)
                )
            }
            itemsIndexed(otherProjects, key = { _, proj -> proj.id }) { idx, proj ->
                LibraryIndexRow(
                    project = proj,
                    onOpen = { onOpenProject(proj) },
                    onBookInfo = { onOpenBookInfo(proj) },
                    onRequestDelete = { pendingDeleteProject = proj }
                )
                if (idx < otherProjects.lastIndex) {
                    EditorialHairline(modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }

    pendingDeleteProject?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            shape = EditorialPanelShape,
            containerColor = MaterialTheme.colorScheme.background,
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
                    shape = EditorialControlShape
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProject = null },
                    shape = EditorialControlShape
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = "No manuscripts yet",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Import a Word, PDF, RTF, Markdown, or plain text draft to proofread, typeset, and export for Kindle or print.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onImport,
                    shape = EditorialControlShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text("Import manuscript")
                }
                OutlinedButton(
                    onClick = onTrySample,
                    shape = EditorialControlShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("Open sample")
                }
            }
        }
    }
}

@Composable
private fun ActiveFolioSection(
    project: ManuscriptProject,
    state: FolioUiState,
    onBookInfo: () -> Unit,
    onRequestDelete: () -> Unit,
    onAutoFixAndFormat: () -> Unit,
    onGoToExport: () -> Unit
) {
    val analysis = state.analysis
    val pageCount = if (state.pages.isNotEmpty()) state.pages.size else analysis.estimatedPrintPages
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = project.formatSettings.preset.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Manuscript options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Book info") },
                        leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onBookInfo()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Delete,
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

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = project.metadata.title,
                style = MaterialTheme.typography.headlineLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = project.metadata.author,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "${analysis.wordCount} words  ·  ${analysis.chapterCount} ch  ·  $pageCount pages",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (analysis.issues.isEmpty()) {
                    "Ready to export · ${analysis.readinessScore}% score"
                } else {
                    "${analysis.issues.size} proofreading issues to review"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (analysis.issues.isEmpty()) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (analysis.issues.isNotEmpty()) {
            Button(
                onClick = onAutoFixAndFormat,
                modifier = Modifier.fillMaxWidth(),
                shape = EditorialControlShape,
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Text("Proofread & format (${analysis.issues.size})")
            }
        } else {
            Button(
                onClick = onGoToExport,
                modifier = Modifier.fillMaxWidth(),
                shape = EditorialControlShape,
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Text("Preview & export")
            }
        }
    }
}

@Composable
private fun LibraryIndexRow(
    project: ManuscriptProject,
    onOpen: () -> Unit,
    onBookInfo: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
                text = "${project.metadata.author}  ·  ${project.chapters.size} ch  ·  ${project.formatSettings.preset.shortLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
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
                    leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onBookInfo()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Delete,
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
