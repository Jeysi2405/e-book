package com.foliopress.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookMetadata
import com.foliopress.app.domain.PublishingPreset
import java.time.Year
import java.util.Locale

private val SupportedImportFormats = listOf("DOCX", "PDF", "RTF", "MD", "TXT")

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
    val presetSettings = remember(selectedPreset) { selectedPreset.defaultSettings() }

    ModernModalSheet(
        title = "Import manuscript",
        subtitle = "Auto-detects chapters, headings, and book typography",
        icon = Icons.Rounded.UploadFile,
        onDismiss = onDismiss,
        footer = {
            Button(
                onClick = onChooseFile,
                modifier = Modifier.fillMaxWidth(),
                shape = ModernPillShape,
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choose file from device")
            }
            FilledTonalButton(
                onClick = onLoadSample,
                modifier = Modifier.fillMaxWidth(),
                shape = ModernPillShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(vertical = 12.dp)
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
    ) {
        // Supported formats strip
        Surface(
            shape = ModernCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ACCEPTED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    SupportedImportFormats.forEach { ext ->
                        Surface(
                            shape = ModernPillShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = ext,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Format preset selector + visual trim spec card
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ModernSheetSectionLabel(text = "Format preset")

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

            Surface(
                shape = ModernHeroCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PresetTrimGlyph(
                            preset = selectedPreset,
                            selected = true
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = selectedPreset.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = ModernPillShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = ".${selectedPreset.recommendedExport.extension.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = selectedPreset.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 3-column live typography spec strip
                    Surface(
                        shape = ModernInnerShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PresetSpecColumn(
                                label = "Trim",
                                value = selectedPreset.trimSummary.substringBefore(" ("),
                                modifier = Modifier.weight(1.1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .height(22.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            PresetSpecColumn(
                                label = "Typeface",
                                value = presetSettings.fontFamily.displayName,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .height(22.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            PresetSpecColumn(
                                label = "Leading",
                                value = String.format(
                                    Locale.US,
                                    "%.0fpt · %.2f×",
                                    presetSettings.fontSizePt,
                                    presetSettings.lineSpacing
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Proofread on import option card
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ModernSheetSectionLabel(text = "Import cleanup")

            Surface(
                shape = ModernGroupCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleAutoFix(!autoFixOnImport) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Proofread on import",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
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
        }
    }
}

@Composable
private fun PresetSpecColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
fun MetadataEditorSheet(
    metadata: BookMetadata,
    onDismiss: () -> Unit,
    onSave: (BookMetadata) -> Unit,
    projectKey: String = "",
    bookFont: BookFontFamily = BookFontFamily.BOOK_SERIF,
    presetLabel: String? = null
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

    val previewTitle = title.trim().ifBlank { "Untitled Manuscript" }
    val previewAuthor = author.trim().ifBlank { "Author Name" }
    val coverTone = remember(projectKey, metadata.title) {
        bookCoverToneFor(projectKey.ifBlank { metadata.title })
    }
    val completenessBadge = remember(title, author, publisher, isbn, year, description) {
        formatMetadataCompletenessLabel(
            title = title,
            author = author,
            publisher = publisher,
            isbn = isbn,
            year = year,
            description = description
        )
    }
    val colophonLine = remember(year, publisher, language) {
        buildColophonPreviewLine(year = year, publisher = publisher, language = language)
    }
    val focusManager = LocalFocusManager.current
    val textFieldColors = modernOutlinedTextFieldColors()

    ModernModalSheet(
        title = "Book info",
        subtitle = "Title page, copyright, and export metadata",
        icon = Icons.Rounded.Info,
        headerBadge = completenessBadge,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = ModernPillShape,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(vertical = 12.dp)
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
                    Text("Save changes")
                }
            }
        }
    ) {
        // Live hardcover & colophon preview hero card
        Surface(
            shape = ModernHeroCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TypographicBookCover(
                        title = previewTitle,
                        author = previewAuthor,
                        bookFont = bookFont,
                        pageRatio = 0.67f,
                        sizeVariant = BookCoverSize.COMPACT,
                        tone = coverTone,
                        modifier = Modifier.width(54.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (!presetLabel.isNullOrBlank()) {
                            Surface(
                                shape = ModernPillShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = presetLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.6.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = previewTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle.trim(),
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = previewAuthor,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                ModernHairline()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = colophonLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isbn.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ISBN ${isbn.trim()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Core title & author inputs
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ModernSheetSectionLabel(text = "Title & authorship")

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Book title") },
                singleLine = true,
                shape = ModernInnerShape,
                colors = textFieldColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(title.length)
            )
            OutlinedTextField(
                value = author,
                onValueChange = { author = it },
                label = { Text("Author") },
                singleLine = true,
                shape = ModernInnerShape,
                colors = textFieldColors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(author.length)
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Subtitle (optional)") },
                singleLine = true,
                shape = ModernInnerShape,
                colors = textFieldColors,
                keyboardOptions = KeyboardOptions(
                    imeAction = if (showPublishingDetails) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    onDone = { focusManager.clearFocus() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(subtitle.length)
            )
        }

        // Collapsible publishing & imprint details
        Surface(
            shape = ModernGroupCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val summaryParts = remember(publisher, year, language, isbn) {
                    listOf(publisher.trim(), year.trim(), language.trim(), isbn.trim())
                        .filter { it.isNotEmpty() }
                        .take(3)
                        .joinToString(" · ")
                        .ifBlank { "Publisher, ISBN, year, language, and blurb" }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPublishingDetails = !showPublishingDetails }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Publishing details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = summaryParts,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (showPublishingDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showPublishingDetails) "Collapse details" else "Expand details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = showPublishingDetails,
                    enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(180)),
                    exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(130))
                ) {
                    Column(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModernHairline()
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = publisher,
                                onValueChange = { publisher = it },
                                label = { Text("Publisher") },
                                singleLine = true,
                                shape = ModernInnerShape,
                                colors = textFieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .bringIntoViewOnFocus(publisher.length)
                            )
                            OutlinedTextField(
                                value = year,
                                onValueChange = { year = it },
                                label = { Text("Year") },
                                singleLine = true,
                                shape = ModernInnerShape,
                                colors = textFieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier
                                    .weight(0.6f)
                                    .bringIntoViewOnFocus(year.length)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = isbn,
                                onValueChange = { isbn = it },
                                label = { Text("ISBN") },
                                singleLine = true,
                                shape = ModernInnerShape,
                                colors = textFieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .bringIntoViewOnFocus(isbn.length)
                            )
                            OutlinedTextField(
                                value = language,
                                onValueChange = { language = it },
                                label = { Text("Lang") },
                                singleLine = true,
                                shape = ModernInnerShape,
                                colors = textFieldColors,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .bringIntoViewOnFocus(language.length)
                            )
                        }
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Blurb") },
                            minLines = 3,
                            maxLines = 5,
                            shape = ModernInnerShape,
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewOnFocus(description.length)
                        )
                    }
                }
            }
        }
    }
}

internal fun formatMetadataCompletenessLabel(
    title: String,
    author: String,
    publisher: String,
    isbn: String,
    year: String,
    description: String
): String {
    val filled = listOf(title, author, publisher, isbn, year, description).count { it.trim().isNotEmpty() }
    return if (filled >= 6) "Complete" else "$filled/6 fields"
}

internal fun buildColophonPreviewLine(
    year: String,
    publisher: String,
    language: String
): String {
    val cleanYear = year.trim().ifBlank { Year.now().value.toString() }
    val cleanPub = publisher.trim().ifBlank { "Independent Press" }
    val cleanLang = language.trim().ifBlank { "en" }.uppercase(Locale.US)
    return "© $cleanYear · $cleanPub · $cleanLang"
}
