package com.foliopress.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.BuildConfig
import com.foliopress.app.data.AppUpdateManager
import com.foliopress.app.domain.AppThemeMode
import com.foliopress.app.domain.KindlePaperTheme
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.ui.theme.LocalIsDarkTheme
import java.io.File
import java.time.Year
import java.util.Locale

private val SettingsHeroShape = RoundedCornerShape(22.dp)
private val SettingsGroupShape = RoundedCornerShape(18.dp)
private val SettingsTileShape = RoundedCornerShape(14.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: FolioUiState,
    snackbarHostState: SnackbarHostState,
    onClose: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectDefaultPreset: (PublishingPreset) -> Unit,
    onToggleAutoFixOnImport: (Boolean) -> Unit,
    onSaveAuthorPublisherDefaults: (String, String) -> Unit,
    onToggleDefaultMarginGuides: (Boolean) -> Unit,
    onSelectDefaultKindlePaper: (KindlePaperTheme) -> Unit,
    onClearCache: () -> Unit,
    onResetPreferences: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: (File) -> Unit,
    onOpenGitHubReleases: () -> Unit
) {
    BackHandler(onBack = onClose)

    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 8 } }
    val hairlineAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        label = "settings_topbar_hairline"
    )

    var showPresetSheet by rememberSaveable { mutableStateOf(false) }
    var showDefaultsSheet by rememberSaveable { mutableStateOf(false) }
    var showReleaseHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showResetConfirmSheet by rememberSaveable { mutableStateOf(false) }

    val settings = state.appSettings
    val storage = state.storageStats

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    navigationIcon = {
                        Box(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onClose)
                                    .semantics { contentDescription = "Back" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    },
                    title = {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                ModernHairline(modifier = Modifier.alpha(hairlineAlpha))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. FolioPress Identity & Live Updates Hero Card
            SettingsIdentityHeroCard(
                state = state,
                onCheckUpdates = onCheckUpdates,
                onDownloadUpdate = onDownloadUpdate,
                onInstallUpdate = onInstallUpdate,
                onOpenWhatsNew = { showReleaseHistorySheet = true }
            )

            // 2. Appearance (Visual Theme Cards)
            SettingsSection(title = "Appearance") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "App theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = settings.themeMode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            ThemePreviewTile(
                                mode = mode,
                                selected = settings.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Publishing Defaults
            SettingsSection(title = "Publishing defaults") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsNavigationRow(
                        icon = Icons.Rounded.AutoStories,
                        title = "Default format preset",
                        subtitle = settings.defaultImportPreset.trimSummary,
                        trailingBadge = settings.defaultImportPreset.shortLabel,
                        onClick = { showPresetSheet = true }
                    )
                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                    SettingsToggleRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Proofread on import",
                        subtitle = "Fix typos, spacing, and smart quotes automatically",
                        checked = settings.autoFixOnImport,
                        onCheckedChange = onToggleAutoFixOnImport
                    )
                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                    val defaultsSummary = remember(settings.defaultAuthorName, settings.defaultPublisher) {
                        formatAuthorPublisherSummary(
                            author = settings.defaultAuthorName,
                            publisher = settings.defaultPublisher
                        )
                    }
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Person,
                        title = "Author & publisher",
                        subtitle = defaultsSummary,
                        onClick = { showDefaultsSheet = true }
                    )
                }
            }

            // 4. Preview & Reader
            SettingsSection(title = "Preview & reader") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.GridOn,
                        title = "Print margin guides",
                        subtitle = "Show trim and gutter lines on print pages",
                        checked = settings.defaultShowMarginGuides,
                        onCheckedChange = onToggleDefaultMarginGuides
                    )
                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIconBadge(icon = Icons.Rounded.Book)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Kindle reading paper",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Default surface tone for reflowable preview",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KindlePaperTheme.entries.forEach { paper ->
                                KindlePaperSpecimenTile(
                                    paper = paper,
                                    selected = settings.defaultKindlePaper == paper,
                                    onClick = { onSelectDefaultKindlePaper(paper) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Storage & Cache
            SettingsSection(title = "Storage & cache") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val totalBytes = storage.manuscriptBytes + storage.cacheBytes
                    val libraryShare = calculateLibraryStorageShare(storage.manuscriptBytes, storage.cacheBytes)
                    val animatedShare by animateFloatAsState(
                        targetValue = libraryShare,
                        animationSpec = tween(durationMillis = 320),
                        label = "storage_share_bar"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Local footprint",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatByteCount(totalBytes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(ModernPillShape)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            if (totalBytes > 0L) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (animatedShare > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(animatedShare.coerceIn(0.02f, 1f))
                                                .background(MaterialTheme.colorScheme.onSurface)
                                        )
                                    }
                                    val cacheShare = (1f - animatedShare).coerceAtLeast(0f)
                                    if (cacheShare > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(cacheShare.coerceIn(0.02f, 1f))
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ModernHairline(modifier = Modifier.padding(horizontal = 16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.FolderCopy)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Saved library",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${formatManuscriptCountLabel(storage.manuscriptCount)} · ${formatByteCount(storage.manuscriptBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.CleaningServices)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Temporary cache",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (storage.cacheBytes > 0L) {
                                    "${storage.cacheFileCount} cached files · ${formatByteCount(storage.cacheBytes)}"
                                } else {
                                    "No cached exports or downloads"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onClearCache,
                            enabled = storage.cacheBytes > 0L,
                            shape = ModernPillShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 6. About & Maintenance
            SettingsSection(title = "About & maintenance") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val latestEntry = AppUpdateManager.IN_APP_CHANGELOG.firstOrNull()
                    SettingsNavigationRow(
                        icon = Icons.Rounded.History,
                        title = "What's new",
                        subtitle = if (latestEntry != null) {
                            "${AppUpdateManager.IN_APP_CHANGELOG.size} releases in history"
                        } else {
                            "Release history"
                        },
                        trailingBadge = latestEntry?.let { "v${it.version}" },
                        onClick = { showReleaseHistorySheet = true }
                    )
                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Code,
                        title = "GitHub releases",
                        subtitle = "${AppUpdateManager.REPO_OWNER}/${AppUpdateManager.REPO_NAME}",
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = onOpenGitHubReleases
                    )
                    ModernHairline(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
                    SettingsNavigationRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = "Reset preferences",
                        subtitle = "Restore theme, import, and preview defaults",
                        onClick = { showResetConfirmSheet = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    // Default Preset Picker Sheet
    if (showPresetSheet) {
        ModernModalSheet(
            title = "Default format preset",
            subtitle = "Applied automatically when importing new manuscripts",
            icon = Icons.Rounded.AutoStories,
            headerBadge = settings.defaultImportPreset.shortLabel,
            onDismiss = { showPresetSheet = false }
        ) {
            Surface(
                shape = ModernGroupCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PublishingPreset.entries.forEachIndexed { idx, preset ->
                        val selected = settings.defaultImportPreset == preset
                        if (idx > 0) {
                            ModernHairline(modifier = Modifier.padding(start = 68.dp, end = 16.dp))
                        }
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
                                .clickable {
                                    onSelectDefaultPreset(preset)
                                    showPresetSheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PresetTrimGlyph(
                                preset = preset,
                                selected = selected
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = preset.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                    Surface(
                                        shape = ModernPillShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = preset.trimSummary.substringBefore(" ("),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = ModernPillShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        }
                                    ) {
                                        Text(
                                            text = ".${preset.recommendedExport.extension.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Transparent
                                        }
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
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Author & Publisher Defaults Sheet
    if (showDefaultsSheet) {
        var draftAuthor by rememberSaveable(showDefaultsSheet) { mutableStateOf(settings.defaultAuthorName) }
        var draftPublisher by rememberSaveable(showDefaultsSheet) { mutableStateOf(settings.defaultPublisher) }
        val focusManager = LocalFocusManager.current
        val textFieldColors = modernOutlinedTextFieldColors()
        val currentYear = remember { Year.now().value }

        ModernModalSheet(
            title = "Author & publisher",
            subtitle = "Auto-filled when imported manuscripts omit metadata",
            icon = Icons.Rounded.Person,
            onDismiss = { showDefaultsSheet = false },
            footer = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDefaultsSheet = false },
                        modifier = Modifier.weight(1f),
                        shape = ModernPillShape,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onSaveAuthorPublisherDefaults(draftAuthor.trim(), draftPublisher.trim())
                            showDefaultsSheet = false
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
                        Text("Save defaults")
                    }
                }
            }
        ) {
            // Editorial colophon preview card
            Surface(
                shape = ModernHeroCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "TITLE PAGE IMPRINT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = draftAuthor.trim().ifBlank { "Author Name" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    )
                    Text(
                        text = "© $currentYear · ${draftPublisher.trim().ifBlank { "Independent Press" }}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModernSheetSectionLabel(text = "Default metadata")
                OutlinedTextField(
                    value = draftAuthor,
                    onValueChange = { draftAuthor = it },
                    label = { Text("Default author") },
                    placeholder = { Text("e.g. Jane Austen") },
                    singleLine = true,
                    shape = ModernInnerShape,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(draftAuthor.length)
                )
                OutlinedTextField(
                    value = draftPublisher,
                    onValueChange = { draftPublisher = it },
                    label = { Text("Default publisher") },
                    placeholder = { Text("e.g. Independent Press") },
                    singleLine = true,
                    shape = ModernInnerShape,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(draftPublisher.length)
                )
            }
        }
    }

    // Release History Modal Sheet
    if (showReleaseHistorySheet) {
        var showOlderReleases by rememberSaveable { mutableStateOf(false) }
        val entries = AppUpdateManager.IN_APP_CHANGELOG
        val latest = entries.firstOrNull()
        val older = if (entries.size > 1) entries.drop(1) else emptyList()

        ModernModalSheet(
            title = "What's new",
            subtitle = "FolioPress release history · ${entries.size} releases",
            icon = Icons.Rounded.History,
            headerBadge = "v${BuildConfig.VERSION_NAME}",
            onDismiss = { showReleaseHistorySheet = false }
        ) {
            if (latest != null) {
                Surface(
                    shape = ModernHeroCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "v${latest.version}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = ModernPillShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Current",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = latest.date,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ModernHairline()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            latest.highlights.forEach { bullet ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurface)
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (older.isNotEmpty()) {
                Surface(
                    shape = ModernGroupCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOlderReleases = !showOlderReleases }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Previous releases",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Surface(
                                    shape = ModernPillShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "${older.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showOlderReleases) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showOlderReleases) "Collapse previous releases" else "Expand previous releases",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(
                            visible = showOlderReleases,
                            enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(130))
                        ) {
                            Column(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ModernHairline()
                                older.forEachIndexed { idx, entry ->
                                    if (idx > 0) ModernHairline()
                                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = ModernPillShape,
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Text(
                                                    text = "v${entry.version}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = entry.date,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        entry.highlights.forEach { bullet ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 6.dp)
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                                )
                                                Text(
                                                    text = bullet,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Reset Preferences Sheet
    if (showResetConfirmSheet) {
        val resetItems = remember {
            listOf(
                "App appearance (System)",
                "Default format preset & auto-proofread",
                "Default author & publisher imprint",
                "Print margin guides & Kindle reading paper"
            )
        }
        ModernConfirmationSheet(
            title = "Reset preferences?",
            subtitle = "Restore app settings to factory defaults",
            icon = Icons.Rounded.RestartAlt,
            confirmLabel = "Reset defaults",
            confirmIcon = Icons.Rounded.RestartAlt,
            destructive = false,
            onConfirm = {
                onResetPreferences()
                showResetConfirmSheet = false
            },
            onDismiss = { showResetConfirmSheet = false }
        ) {
            // Reassuring green safety banner
            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Your saved manuscripts and chapters will remain untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            // What resets summary card
            Surface(
                shape = ModernGroupCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "WILL BE RESET",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    resetItems.forEach { item ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsIdentityHeroCard(
    state: FolioUiState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: (File) -> Unit,
    onOpenWhatsNew: () -> Unit
) {
    val storage = state.storageStats
    val totalStorage = storage.manuscriptBytes + storage.cacheBytes
    val isUpToDate = state.updateStatusMessage?.contains("latest", ignoreCase = true) == true
    val availableUpdate = state.availableUpdate
    val hasUpdate = availableUpdate != null

    Surface(
        shape = SettingsHeroShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // App identity + live update badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FolioPressMonochromeMark(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(13.dp),
                            ambientColor = Color.Black.copy(alpha = 0.22f),
                            spotColor = Color.Black.copy(alpha = 0.22f)
                        )
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "FolioPress",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val statusText = when {
                    state.isCheckingUpdate -> "Checking"
                    availableUpdate != null -> "v${availableUpdate.versionName}"
                    isUpToDate -> "Up to date"
                    else -> null
                }
                if (statusText != null) {
                    Surface(
                        shape = ModernPillShape,
                        color = when {
                            hasUpdate -> MaterialTheme.colorScheme.primary
                            isUpToDate -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = if (isUpToDate && !hasUpdate) {
                            BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f))
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isUpToDate && !hasUpdate) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary)
                                )
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    hasUpdate -> MaterialTheme.colorScheme.onPrimary
                                    isUpToDate -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // 3-column studio telemetry strip
            Surface(
                shape = ModernInnerShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsHeroMetric(
                        value = "${storage.manuscriptCount}",
                        label = if (storage.manuscriptCount == 1) "Book" else "Books",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(24.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    SettingsHeroMetric(
                        value = formatByteCount(totalStorage),
                        label = "Storage",
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(24.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    SettingsHeroMetric(
                        value = state.appSettings.defaultImportPreset.shortLabel,
                        label = "Preset",
                        modifier = Modifier.weight(1.15f)
                    )
                }
            }

            state.updateStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            state.availableUpdate?.let { update ->
                if (update.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = ModernInnerShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = update.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }

                state.downloadProgress?.let { progress ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (state.downloadedUpdateFile != null) "Ready to install" else "Downloading update",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${(progress * 100f).toInt().coerceIn(0, 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(ModernPillShape),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                if (state.downloadedUpdateFile != null) {
                    Button(
                        onClick = { onInstallUpdate(state.downloadedUpdateFile) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = ModernPillShape,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Install v${update.versionName}")
                    }
                } else {
                    Button(
                        onClick = onDownloadUpdate,
                        enabled = state.downloadProgress == null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = ModernPillShape,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (state.downloadProgress != null) {
                                "Downloading v${update.versionName}..."
                            } else {
                                "Download v${update.versionName}"
                            }
                        )
                    }
                }
            } ?: run {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCheckUpdates,
                        enabled = !state.isCheckingUpdate,
                        modifier = Modifier.weight(1.2f),
                        shape = ModernPillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (state.isCheckingUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text("Checking...", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check updates", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    FilledTonalButton(
                        onClick = onOpenWhatsNew,
                        modifier = Modifier.weight(1f),
                        shape = ModernPillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("What's new", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHeroMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ThemePreviewTile(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
        label = "theme_tile_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
        },
        label = "theme_tile_bg"
    )
    val icon = when (mode) {
        AppThemeMode.SYSTEM -> Icons.Rounded.Contrast
        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
        AppThemeMode.DARK -> Icons.Rounded.DarkMode
    }

    Surface(
        modifier = modifier
            .clip(SettingsTileShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "${mode.label} theme" },
        shape = SettingsTileShape,
        color = bgColor,
        border = BorderStroke(if (selected) 1.4.dp else 0.75.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Miniature UI window graphic
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            ) {
                when (mode) {
                    AppThemeMode.LIGHT -> {
                        ThemeWindowHalf(isDark = false, modifier = Modifier.fillMaxSize())
                    }
                    AppThemeMode.DARK -> {
                        ThemeWindowHalf(isDark = true, modifier = Modifier.fillMaxSize())
                    }
                    AppThemeMode.SYSTEM -> {
                        Row(modifier = Modifier.fillMaxSize()) {
                            ThemeWindowHalf(isDark = false, modifier = Modifier.weight(1f).fillMaxHeight())
                            ThemeWindowHalf(isDark = true, modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ThemeWindowHalf(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isDark) Color(0xFF121216) else Color(0xFFFFFFFF)
    val card = if (isDark) Color(0xFF202027) else Color(0xFFF1F1F5)
    val ink = if (isDark) Color(0xFFE4E4EC) else Color(0xFF1B1B1F)
    val muted = if (isDark) Color(0xFF5A5A66) else Color(0xFFB8B8C2)

    Column(
        modifier = modifier
            .background(bg)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(4.dp)
                .clip(ModernPillShape)
                .background(ink)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(card)
                .padding(4.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(3.dp)
                        .clip(ModernPillShape)
                        .background(muted)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(3.dp)
                        .clip(ModernPillShape)
                        .background(muted.copy(alpha = 0.65f))
                )
            }
        }
    }
}

@Composable
private fun KindlePaperSpecimenTile(
    paper: KindlePaperTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, fg, subtleBorder) = when (paper) {
        KindlePaperTheme.PAPERWHITE -> Triple(Color(0xFFFFFFFF), Color(0xFF141416), Color(0xFFDCDCE3))
        KindlePaperTheme.SEPIA -> Triple(Color(0xFFF5EEDF), Color(0xFF33291E), Color(0xFFD7C8AE))
        KindlePaperTheme.NIGHT -> Triple(Color(0xFF131317), Color(0xFFEBEBF0), Color(0xFF2D2D37))
    }
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else subtleBorder,
        label = "paper_specimen_border"
    )

    Surface(
        modifier = modifier
            .clip(SettingsTileShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "${paper.label} reading paper" },
        shape = SettingsTileShape,
        color = bg,
        border = BorderStroke(if (selected) 1.6.dp else 0.9.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Aa",
                    fontFamily = FontFamily.Serif,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg
                )
                Text(
                    text = paper.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(fg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = bg,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.85.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = SettingsGroupShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.size(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String? = null,
    trailingIcon: ImageVector = Icons.Rounded.ChevronRight,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon = icon)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = ModernPillShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon = icon)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

/**
 * Miniature monochrome badge echoing the Concept 5 Typeset Manuscript & Bookmark launcher icon.
 */
@Composable
private fun FolioPressMonochromeMark(modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = Color(0xFF141418),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isDark) Color(0xFF343440) else Color(0xFF282832)
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val pageLeft = w * 0.24f
            val pageTop = h * 0.18f
            val pageW = w * 0.52f
            val pageH = h * 0.64f
            drawRoundRect(
                color = Color(0xFFFAFAFC),
                topLeft = Offset(pageLeft, pageTop),
                size = Size(pageW, pageH),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )

            val ribLeft = pageLeft + pageW * 0.68f
            val ribRight = pageLeft + pageW * 0.87f
            val ribTop = pageTop - h * 0.02f
            val ribBottom = pageTop + pageH * 0.28f
            val ribMidX = (ribLeft + ribRight) / 2f
            val ribPath = Path().apply {
                moveTo(ribLeft, ribTop)
                lineTo(ribRight, ribTop)
                lineTo(ribRight, ribBottom)
                lineTo(ribMidX, ribBottom - pageH * 0.06f)
                lineTo(ribLeft, ribBottom)
                close()
            }
            drawPath(path = ribPath, color = Color(0xFF202026))

            val lineLeft = pageLeft + pageW * 0.16f
            drawRoundRect(
                color = Color(0xFF16161B),
                topLeft = Offset(lineLeft, pageTop + pageH * 0.34f),
                size = Size(pageW * 0.44f, pageH * 0.065f),
                cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
            )
            listOf(0.49f to 0.66f, 0.59f to 0.66f, 0.69f to 0.50f).forEach { (yFrac, wFrac) ->
                drawRoundRect(
                    color = Color(0xFFACACB6),
                    topLeft = Offset(lineLeft, pageTop + pageH * yFrac),
                    size = Size(pageW * wFrac, pageH * 0.045f),
                    cornerRadius = CornerRadius(h * 0.03f, h * 0.03f)
                )
            }
        }
    }
}

internal fun formatAuthorPublisherSummary(author: String, publisher: String): String {
    val parts = listOf(author.trim(), publisher.trim()).filter { it.isNotEmpty() }
    return if (parts.isEmpty()) "Not set" else parts.joinToString(" · ")
}

internal fun formatManuscriptCountLabel(count: Int): String =
    if (count == 1) "1 manuscript" else "$count manuscripts"

internal fun calculateLibraryStorageShare(manuscriptBytes: Long, cacheBytes: Long): Float {
    val safeLib = manuscriptBytes.coerceAtLeast(0L)
    val safeCache = cacheBytes.coerceAtLeast(0L)
    val total = safeLib + safeCache
    if (total <= 0L) return 0f
    return (safeLib.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

internal fun formatByteCount(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
