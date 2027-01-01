package com.foliopress.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foliopress.app.BuildConfig
import com.foliopress.app.data.AppUpdateManager
import com.foliopress.app.domain.BookMetadata
import com.foliopress.app.domain.PublishingPreset
import java.io.File
import java.time.Year

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportManuscriptSheet(
    selectedPreset: PublishingPreset,
    autoFixOnImport: Boolean,
    onSelectPreset: (PublishingPreset) -> Unit,
    onToggleAutoFix: (Boolean) -> Unit,
    onChooseFile: () -> Unit,
    onLoadSample: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ModernSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { ModernDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Import manuscript", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Word (.docx), PDF, RTF, Markdown, or plain text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Format preset",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PublishingPreset.entries.forEach { preset ->
                        ModernPillChip(
                            label = preset.shortLabel,
                            selected = selectedPreset == preset,
                            onClick = { onSelectPreset(preset) }
                        )
                    }
                }
                Text(
                    text = selectedPreset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Proofread on import", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Fix typos, spacing, and smart quotes automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoFixOnImport,
                        onCheckedChange = onToggleAutoFix
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onChooseFile,
                    modifier = Modifier.fillMaxWidth(),
                    shape = ModernPillShape,
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Text("Choose file")
                }
                TextButton(
                    onClick = onLoadSample,
                    modifier = Modifier.fillMaxWidth(),
                    shape = ModernPillShape
                ) {
                    Text("Open sample manuscript", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetadataEditorSheet(
    metadata: BookMetadata,
    onDismiss: () -> Unit,
    onSave: (BookMetadata) -> Unit
) {
    var title by rememberSaveable(metadata) { mutableStateOf(metadata.title) }
    var subtitle by rememberSaveable(metadata) { mutableStateOf(metadata.subtitle) }
    var author by rememberSaveable(metadata) { mutableStateOf(metadata.author) }
    var publisher by rememberSaveable(metadata) { mutableStateOf(metadata.publisher) }
    var isbn by rememberSaveable(metadata) { mutableStateOf(metadata.isbn) }
    var year by rememberSaveable(metadata) { mutableStateOf(metadata.copyrightYear) }
    var language by rememberSaveable(metadata) { mutableStateOf(metadata.language) }
    var description by rememberSaveable(metadata) { mutableStateOf(metadata.description) }
    var showPublishingDetails by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ModernSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { ModernDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Book info", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Book title") },
                singleLine = true,
                shape = ModernInnerShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = author,
                onValueChange = { author = it },
                label = { Text("Author") },
                singleLine = true,
                shape = ModernInnerShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Subtitle (optional)") },
                singleLine = true,
                shape = ModernInnerShape,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPublishingDetails = !showPublishingDetails }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("Publishing details", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Publisher, ISBN, year, language, and blurb",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showPublishingDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showPublishingDetails) "Collapse details" else "Expand details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showPublishingDetails) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = publisher,
                                    onValueChange = { publisher = it },
                                    label = { Text("Publisher") },
                                    singleLine = true,
                                    shape = ModernInnerShape,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = year,
                                    onValueChange = { year = it },
                                    label = { Text("Year") },
                                    singleLine = true,
                                    shape = ModernInnerShape,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = isbn,
                                    onValueChange = { isbn = it },
                                    label = { Text("ISBN") },
                                    singleLine = true,
                                    shape = ModernInnerShape,
                                    modifier = Modifier.weight(1.3f)
                                )
                                OutlinedTextField(
                                    value = language,
                                    onValueChange = { language = it },
                                    label = { Text("Lang") },
                                    singleLine = true,
                                    shape = ModernInnerShape,
                                    modifier = Modifier.weight(0.7f)
                                )
                            }
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("Blurb") },
                                minLines = 3,
                                maxLines = 5,
                                shape = ModernInnerShape,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = ModernPillShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            BookMetadata(
                                title = title.trim().ifBlank { "Untitled Manuscript" },
                                subtitle = subtitle.trim(),
                                author = author.trim().ifBlank { "Author Name" },
                                publisher = publisher.trim(),
                                isbn = isbn.trim(),
                                language = language.trim().ifBlank { "en" },
                                copyrightYear = year.trim().ifBlank { Year.now().value.toString() },
                                description = description.trim()
                            )
                        )
                    },
                    modifier = Modifier.weight(1.3f),
                    shape = ModernPillShape
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndUpdatesSheet(
    state: FolioUiState,
    onDismiss: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: (File) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ModernSheetShape,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { ModernDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("FolioPress", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Updates", style = MaterialTheme.typography.titleMedium)
                    state.updateStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    state.availableUpdate?.let { update ->
                        if (update.releaseNotes.isNotBlank()) {
                            Text(
                                text = update.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        state.downloadProgress?.let { progress ->
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (state.downloadedUpdateFile != null) {
                            Button(
                                onClick = { onInstallUpdate(state.downloadedUpdateFile) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = ModernPillShape
                            ) {
                                Text("Install v${update.versionName}")
                            }
                        } else {
                            Button(
                                onClick = onDownloadUpdate,
                                enabled = state.downloadProgress == null,
                                modifier = Modifier.fillMaxWidth(),
                                shape = ModernPillShape
                            ) {
                                Text(
                                    if (state.downloadProgress != null) "Downloading..." else "Download v${update.versionName}"
                                )
                            }
                        }
                    } ?: run {
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !state.isCheckingUpdate,
                            shape = ModernPillShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(if (state.isCheckingUpdate) "Checking..." else "Check for updates")
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Release notes",
                    style = MaterialTheme.typography.titleMedium
                )
                AppUpdateManager.IN_APP_CHANGELOG.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "v${entry.version}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = entry.date,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        entry.highlights.forEach { bullet ->
                            Text(
                                text = "·  $bullet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
