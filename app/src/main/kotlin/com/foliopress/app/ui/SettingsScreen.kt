package com.foliopress.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foliopress.app.BuildConfig
import com.foliopress.app.data.AppUpdateManager
import com.foliopress.app.domain.AppThemeMode
import com.foliopress.app.domain.KindlePaperTheme
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.ui.theme.LocalIsDarkTheme
import java.io.File
import java.util.Locale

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
    var showDefaultsDialog by rememberSaveable { mutableStateOf(false) }
    var showReleaseHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showResetConfirmDialog by rememberSaveable { mutableStateOf(false) }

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
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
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
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Appearance
            SettingsSection(title = "Appearance") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(
                            icon = when (settings.themeMode) {
                                AppThemeMode.SYSTEM -> Icons.Rounded.Contrast
                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Theme", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = settings.themeMode.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    InlineSegmentedSelector(
                        options = AppThemeMode.entries.map { it.label },
                        selectedIndex = AppThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                        onSelect = { idx ->
                            onSelectThemeMode(AppThemeMode.entries[idx])
                        }
                    )
                }
            }

            // 2. Import & Publishing Defaults
            SettingsSection(title = "Import & publishing") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsNavigationRow(
                        icon = Icons.Rounded.AutoStories,
                        title = "Default format preset",
                        subtitle = settings.defaultImportPreset.shortLabel,
                        onClick = { showPresetSheet = true }
                    )
                    ModernHairline(modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                    SettingsToggleRow(
                        icon = Icons.Rounded.Spellcheck,
                        title = "Proofread on import",
                        subtitle = "Fix typos, spacing, and smart quotes automatically",
                        checked = settings.autoFixOnImport,
                        onCheckedChange = onToggleAutoFixOnImport
                    )
                    ModernHairline(modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                    val defaultsSummary = remember(settings.defaultAuthorName, settings.defaultPublisher) {
                        val parts = listOf(settings.defaultAuthorName, settings.defaultPublisher)
                            .filter { it.isNotBlank() }
                        if (parts.isEmpty()) "Not set" else parts.joinToString(" · ")
                    }
                    SettingsNavigationRow(
                        icon = Icons.Rounded.Person,
                        title = "Author & publisher defaults",
                        subtitle = defaultsSummary,
                        onClick = { showDefaultsDialog = true }
                    )
                }
            }

            // 3. Preview
            SettingsSection(title = "Preview") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.GridOn,
                        title = "Print margin guides",
                        subtitle = "Show trim and gutter lines on print pages",
                        checked = settings.defaultShowMarginGuides,
                        onCheckedChange = onToggleDefaultMarginGuides
                    )
                    ModernHairline(modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.Book)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("Kindle reading paper", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = settings.defaultKindlePaper.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KindlePaperTheme.entries.forEach { paper ->
                                val selected = settings.defaultKindlePaper == paper
                                val swatchColor = when (paper) {
                                    KindlePaperTheme.PAPERWHITE -> Color(0xFFFFFFFF)
                                    KindlePaperTheme.SEPIA -> Color(0xFFF4ECDC)
                                    KindlePaperTheme.NIGHT -> Color(0xFF141418)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { onSelectDefaultKindlePaper(paper) }
                                        .semantics { contentDescription = "${paper.label} paper" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (selected) 2.2.dp else 1.dp,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onBackground
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Storage
            SettingsSection(title = "Storage") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val bookWord = if (storage.manuscriptCount == 1) "manuscript" else "manuscripts"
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
                            Text("Saved library", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${storage.manuscriptCount} $bookWord · ${formatByteCount(storage.manuscriptBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    ModernHairline(modifier = Modifier.padding(start = 64.dp, end = 16.dp))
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
                            Text("Temporary cache", style = MaterialTheme.typography.titleSmall)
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 5. Updates & About
            SettingsSection(title = "Updates & about") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Identity & Update Status
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FolioPressMonochromeMark(modifier = Modifier.size(44.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text("FolioPress", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val statusPillText = when {
                                state.isCheckingUpdate -> "Checking"
                                state.availableUpdate != null -> "v${state.availableUpdate.versionName}"
                                state.updateStatusMessage?.contains("latest", ignoreCase = true) == true -> "Latest"
                                else -> null
                            }
                            if (statusPillText != null) {
                                val highlight = state.availableUpdate != null
                                Surface(
                                    shape = ModernPillShape,
                                    color = if (highlight) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    }
                                ) {
                                    Text(
                                        text = statusPillText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (highlight) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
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
                            FilledTonalButton(
                                onClick = onCheckUpdates,
                                enabled = !state.isCheckingUpdate,
                                modifier = Modifier.fillMaxWidth(),
                                shape = ModernPillShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                if (state.isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Checking for updates...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Check for updates")
                                }
                            }
                        }
                    }

                    ModernHairline(modifier = Modifier.padding(horizontal = 16.dp))

                    val latestEntry = AppUpdateManager.IN_APP_CHANGELOG.firstOrNull()
                    SettingsNavigationRow(
                        icon = Icons.Rounded.History,
                        title = "What's new",
                        subtitle = if (latestEntry != null) {
                            "v${latestEntry.version} · ${AppUpdateManager.IN_APP_CHANGELOG.size} releases"
                        } else {
                            "Release history"
                        },
                        onClick = { showReleaseHistorySheet = true }
                    )

                    ModernHairline(modifier = Modifier.padding(start = 64.dp, end = 16.dp))

                    SettingsNavigationRow(
                        icon = Icons.Rounded.Code,
                        title = "GitHub releases",
                        subtitle = "${AppUpdateManager.REPO_OWNER}/${AppUpdateManager.REPO_NAME}",
                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = onOpenGitHubReleases
                    )
                }
            }

            // Quiet Reset Action
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = { showResetConfirmDialog = true },
                    shape = ModernPillShape
                ) {
                    Text(
                        text = "Reset preferences",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Default Preset Picker Sheet
    if (showPresetSheet) {
        ModernModalSheet(
            title = "Default format preset",
            subtitle = "Applied automatically when importing new manuscripts",
            icon = Icons.Rounded.AutoStories,
            onDismiss = { showPresetSheet = false }
        ) {
            Surface(
                shape = ModernCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PublishingPreset.entries.forEachIndexed { idx, preset ->
                        val selected = settings.defaultImportPreset == preset
                        if (idx > 0) {
                            ModernHairline(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectDefaultPreset(preset)
                                    showPresetSheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
                                        color = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Text(
                                            text = preset.trimSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = ModernPillShape,
                                        color = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Text(
                                            text = preset.recommendedExport.extension.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (selected) 0.dp else 1.5.dp,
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
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Author & Publisher Defaults Dialog
    if (showDefaultsDialog) {
        var draftAuthor by rememberSaveable(showDefaultsDialog) { mutableStateOf(settings.defaultAuthorName) }
        var draftPublisher by rememberSaveable(showDefaultsDialog) { mutableStateOf(settings.defaultPublisher) }

        AlertDialog(
            onDismissRequest = { showDefaultsDialog = false },
            shape = ModernDialogShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Author & publisher defaults", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Used automatically when an imported manuscript does not specify author or imprint metadata.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = draftAuthor,
                        onValueChange = { draftAuthor = it },
                        label = { Text("Default author") },
                        placeholder = { Text("e.g. Jane Austen") },
                        singleLine = true,
                        shape = ModernInnerShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftPublisher,
                        onValueChange = { draftPublisher = it },
                        label = { Text("Default publisher") },
                        placeholder = { Text("e.g. Independent Press") },
                        singleLine = true,
                        shape = ModernInnerShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDefaultsDialog = false },
                    shape = ModernPillShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAuthorPublisherDefaults(draftAuthor.trim(), draftPublisher.trim())
                        showDefaultsDialog = false
                    },
                    shape = ModernPillShape
                ) {
                    Text("Save")
                }
            }
        )
    }

    // Release History Modal Sheet
    if (showReleaseHistorySheet) {
        var showOlderReleases by rememberSaveable { mutableStateOf(false) }
        val entries = AppUpdateManager.IN_APP_CHANGELOG
        val latest = entries.firstOrNull()
        val older = if (entries.size > 1) entries.drop(1) else emptyList()

        ModernModalSheet(
            title = "What's new",
            subtitle = "FolioPress v${BuildConfig.VERSION_NAME} · ${entries.size} releases",
            icon = Icons.Rounded.History,
            onDismiss = { showReleaseHistorySheet = false }
        ) {
            if (latest != null) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "v${latest.version}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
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
                                style = MaterialTheme.typography.bodySmall,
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
                    shape = ModernCardShape,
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
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Surface(
                                    shape = ModernPillShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Text(
                                        text = "${older.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showOlderReleases) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showOlderReleases) "Collapse previous releases" else "Expand previous releases",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = showOlderReleases) {
                            Column(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ModernHairline()
                                older.forEachIndexed { idx, entry ->
                                    if (idx > 0) ModernHairline()
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "v${entry.version}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = entry.date,
                                                style = MaterialTheme.typography.bodySmall,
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

    // Reset Preferences Confirm Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            shape = ModernDialogShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Reset preferences?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "Restores theme, import defaults, and preview settings to defaults. Your saved manuscripts are kept untouched.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showResetConfirmDialog = false },
                    shape = ModernPillShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetPreferences()
                        showResetConfirmDialog = false
                    },
                    shape = ModernPillShape
                ) {
                    Text("Reset")
                }
            }
        )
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
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = ModernCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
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
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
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
            Text(text = title, style = MaterialTheme.typography.titleSmall)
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

@Composable
private fun InlineSegmentedSelector(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    val isDark = LocalIsDarkTheme.current
    val thumbColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(ModernPillShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(3.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "settings_theme_thumb"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(ModernPillShape)
                .background(thumbColor)
                .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, ModernPillShape)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val selected = idx == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    label = "settings_theme_text"
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(ModernPillShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(idx) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Miniature monochrome badge echoing the Concept 5 Typeset Manuscript & Bookmark launcher icon.
 */
@Composable
private fun FolioPressMonochromeMark(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF141418),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Crisp white manuscript sheet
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

            // Dark-graphite notched bookmark ribbon at top-right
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

            // Bold heading pill + 3 typesetting lines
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

private fun formatByteCount(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
