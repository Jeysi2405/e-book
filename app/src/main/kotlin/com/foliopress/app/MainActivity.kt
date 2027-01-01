package com.foliopress.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foliopress.app.data.AppUpdateManager
import com.foliopress.app.domain.AppThemeMode
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.ui.EditorFormatScreen
import com.foliopress.app.ui.FolioViewModel
import com.foliopress.app.ui.ImportManuscriptSheet
import com.foliopress.app.ui.MainTab
import com.foliopress.app.ui.MetadataEditorSheet
import com.foliopress.app.ui.ModernCardShape
import com.foliopress.app.ui.ModernHairline
import com.foliopress.app.ui.ModernPillShape
import com.foliopress.app.ui.PreviewExportScreen
import com.foliopress.app.ui.ProofreadScreen
import com.foliopress.app.ui.SettingsScreen
import com.foliopress.app.ui.StudioScreen
import com.foliopress.app.ui.theme.FolioPressTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FolioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (state.appSettings.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            FolioPressTheme(darkTheme = darkTheme) {
                FolioPressApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> null
        }
        if (uri != null) {
            viewModel.importDocumentUri(uri)
        }
    }
}

private val IMPORT_MIME_TYPES = arrayOf(
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/msword",
    "application/pdf",
    "text/plain",
    "text/markdown",
    "application/rtf",
    "text/rtf"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolioPressApp(viewModel: FolioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val booksTopBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importDocumentUri(uri)
        }
    }

    var pendingSaveArtifact by remember { mutableStateOf<ExportedArtifact?>(null) }
    val saveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val artifact = pendingSaveArtifact
        pendingSaveArtifact = null
        if (destUri != null && artifact != null) {
            viewModel.saveArtifactToUri(artifact, destUri)
        }
    }

    LaunchedEffect(state.activeTab) {
        scrollBehavior.state.heightOffset = 0f
        scrollBehavior.state.contentOffset = 0f
        booksTopBarScrollBehavior.state.contentOffset = 0f
    }

    LaunchedEffect(state.statusBanner, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val activeScrollConnection = if (state.activeTab == MainTab.STUDIO) {
            booksTopBarScrollBehavior.nestedScrollConnection
        } else {
            scrollBehavior.nestedScrollConnection
        }
        Scaffold(
            modifier = Modifier.nestedScroll(activeScrollConnection),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                if (!state.showSettingsSheet) {
                    SnackbarHost(snackbarHostState)
                }
            },
        topBar = {
            if (state.activeTab == MainTab.STUDIO) {
                Column {
                    TopAppBar(
                        scrollBehavior = booksTopBarScrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = MainTab.STUDIO.label,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 22.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.projects.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = ModernPillShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = "${state.projects.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            if (state.projects.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = { viewModel.setImportSheetVisible(true) },
                                    shape = ModernPillShape,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Import", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            IconButton(onClick = { viewModel.setSettingsSheetVisible(true) }) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                                    if (state.availableUpdate != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onBackground)
                                        )
                                    }
                                }
                            }
                        }
                    )
                    ModernHairline(
                        modifier = Modifier.alpha(booksTopBarScrollBehavior.state.overlappedFraction.coerceIn(0f, 1f))
                    )
                }
            } else {
                val collapsedFraction = scrollBehavior.state.collapsedFraction.coerceIn(0f, 1f)
                val titleSize = lerp(27.sp, 19.sp, collapsedFraction)
                val titleLineHeight = lerp(33.sp, 24.sp, collapsedFraction)

                Column {
                    MediumTopAppBar(
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Column {
                                Text(
                                    text = state.activeTab.label,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = titleSize,
                                        lineHeight = titleLineHeight
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = state.activeProject?.metadata?.title
                                if (!subtitle.isNullOrBlank() && collapsedFraction < 0.7f) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.alpha((1f - collapsedFraction * 1.4f).coerceIn(0f, 1f))
                                    )
                                }
                            }
                        },
                        actions = {
                            if (state.activeProject != null) {
                                IconButton(onClick = { viewModel.setMetadataSheetVisible(true) }) {
                                    Icon(Icons.Rounded.Info, contentDescription = "Book info")
                                }
                            }
                            IconButton(onClick = { viewModel.setSettingsSheetVisible(true) }) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                                    if (state.availableUpdate != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onBackground)
                                        )
                                    }
                                }
                            }
                        }
                    )
                    ModernHairline(
                        modifier = Modifier.alpha(scrollBehavior.state.overlappedFraction.coerceIn(0f, 1f))
                    )
                }
            }
        },
        bottomBar = {
            Column {
                ModernHairline()
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        val icon = when (tab) {
                            MainTab.STUDIO -> Icons.AutoMirrored.Rounded.MenuBook
                            MainTab.PROOFREAD -> Icons.Rounded.Spellcheck
                            MainTab.EDITOR -> Icons.Rounded.EditNote
                            MainTab.PREVIEW -> Icons.Rounded.Book
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                            ),
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            icon = {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(23.dp)
                                    )
                                    if (tab == MainTab.PROOFREAD && state.analysis.issues.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 5.dp, y = (-2).dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onBackground)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(130))
                },
                label = "main_tab_transition"
            ) { tab ->
                when (tab) {
                    MainTab.STUDIO -> StudioScreen(
                        state = state,
                        onOpenImportSheet = { viewModel.setImportSheetVisible(true) },
                        onLoadSample = { viewModel.loadSampleManuscript(autoFixImmediately = false) },
                        onOpenProject = viewModel::openProject,
                        onOpenBookInfo = { proj ->
                            if (state.activeProject?.id != proj.id) {
                                viewModel.openProject(proj)
                            }
                            viewModel.setMetadataSheetVisible(true)
                        },
                        onDeleteProject = viewModel::deleteProject,
                        onAutoFixAndFormat = viewModel::autoProofreadAndFormat,
                        onOpenProofread = { viewModel.selectTab(MainTab.PROOFREAD) },
                        onOpenEditor = { viewModel.selectTab(MainTab.EDITOR) },
                        onGoToExport = { viewModel.selectTab(MainTab.PREVIEW) }
                    )

                    MainTab.PROOFREAD -> ProofreadScreen(
                        state = state,
                        onSelectCategory = viewModel::selectIssueCategory,
                        onApplyFix = viewModel::applyIssueFix,
                        onIgnoreIssue = viewModel::ignoreIssue,
                        onFixAll = viewModel::fixAllIssues,
                        onGoToStudio = { viewModel.selectTab(MainTab.STUDIO) },
                        onGoToPreview = { viewModel.selectTab(MainTab.PREVIEW) }
                    )

                    MainTab.EDITOR -> EditorFormatScreen(
                        state = state,
                        onSelectChapter = viewModel::selectChapter,
                        onAddChapter = { viewModel.addChapter() },
                        onUpdateChapterHeader = viewModel::updateChapterHeader,
                        onMoveChapter = viewModel::moveChapter,
                        onDeleteChapter = viewModel::deleteChapter,
                        onUpdateBlock = viewModel::updateBlock,
                        onAddBlock = { chIdx, afterId, type -> viewModel.addBlock(chIdx, afterId, type) },
                        onMoveBlock = viewModel::moveBlock,
                        onDeleteBlock = viewModel::deleteBlock,
                        onApplyPreset = viewModel::applyPreset,
                        onUpdateFormat = viewModel::updateFormatSettings,
                        onPreviewFormat = viewModel::previewFormatSettings,
                        onCommitFormatDrag = viewModel::commitFormatSliderDrag,
                        onUndo = viewModel::undo,
                        onRedo = viewModel::redo,
                        onGoToStudio = { viewModel.selectTab(MainTab.STUDIO) }
                    )

                    MainTab.PREVIEW -> PreviewExportScreen(
                        state = state,
                        onOpenExportSheet = { viewModel.setExportSheetVisible(true) },
                        onDismissExportSheet = { viewModel.setExportSheetVisible(false) },
                        onExport = viewModel::exportAs,
                        onToggleMarginGuides = viewModel::setDefaultShowMarginGuides,
                        onSelectKindlePaper = viewModel::setDefaultKindlePaper,
                        onSaveExport = { artifact ->
                            pendingSaveArtifact = artifact
                            saveDocLauncher.launch(artifact.fileName)
                        },
                        onShareExport = { artifact ->
                            try {
                                context.startActivity(
                                    Intent.createChooser(viewModel.createShareIntent(artifact), "Share ${artifact.fileName}")
                                )
                            } catch (_: Exception) {
                                viewModel.showError("No compatible app found to share this file.")
                            }
                        },
                        onOpenExport = { artifact ->
                            try {
                                context.startActivity(viewModel.createViewIntent(artifact))
                            } catch (_: Exception) {
                                viewModel.showError("No app installed to open .${artifact.format.extension} files.")
                            }
                        },
                        onGoToStudio = { viewModel.selectTab(MainTab.STUDIO) }
                    )
                }
            }

            if (state.isBusy) {
                val blockInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(
                            interactionSource = blockInteraction,
                            indication = null,
                            onClick = {}
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = ModernCardShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.2.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = state.busyMessage.ifBlank { "Working..." },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showImportSheet) {
        ImportManuscriptSheet(
            selectedPreset = state.selectedImportPreset,
            autoFixOnImport = state.autoFixOnImport,
            onSelectPreset = viewModel::setImportPreset,
            onToggleAutoFix = viewModel::setAutoFixOnImport,
            onChooseFile = {
                viewModel.setImportSheetVisible(false)
                openDocLauncher.launch(IMPORT_MIME_TYPES)
            },
            onLoadSample = { viewModel.loadSampleManuscript(autoFixImmediately = false) },
            onDismiss = { viewModel.setImportSheetVisible(false) }
        )
    }

    if (state.showMetadataSheet && state.activeProject != null) {
        val activeProj = state.activeProject!!
        MetadataEditorSheet(
            metadata = activeProj.metadata,
            onDismiss = { viewModel.setMetadataSheetVisible(false) },
            onSave = viewModel::updateMetadata,
            projectKey = activeProj.id,
            bookFont = activeProj.formatSettings.fontFamily,
            presetLabel = activeProj.formatSettings.preset.shortLabel
        )
    }

    AnimatedVisibility(
        visible = state.showSettingsSheet,
        enter = slideInVertically(
            animationSpec = tween(220),
            initialOffsetY = { it / 14 }
        ) + fadeIn(animationSpec = tween(200)),
        exit = slideOutVertically(
            animationSpec = tween(170),
            targetOffsetY = { it / 14 }
        ) + fadeOut(animationSpec = tween(150))
    ) {
        SettingsScreen(
            state = state,
            snackbarHostState = snackbarHostState,
            onClose = { viewModel.setSettingsSheetVisible(false) },
            onSelectThemeMode = viewModel::setThemeMode,
            onSelectDefaultPreset = viewModel::setImportPreset,
            onToggleAutoFixOnImport = viewModel::setAutoFixOnImport,
            onSaveAuthorPublisherDefaults = viewModel::setAuthorPublisherDefaults,
            onToggleDefaultMarginGuides = viewModel::setDefaultShowMarginGuides,
            onSelectDefaultKindlePaper = viewModel::setDefaultKindlePaper,
            onClearCache = viewModel::clearTemporaryCache,
            onResetPreferences = viewModel::resetPreferencesToDefaults,
            onCheckUpdates = viewModel::checkForUpdates,
            onDownloadUpdate = viewModel::downloadAvailableUpdate,
            onInstallUpdate = { apk ->
                try {
                    context.startActivity(viewModel.createInstallUpdateIntent(apk))
                } catch (_: Exception) {
                    viewModel.showError("Could not launch installer for update package.")
                }
            },
            onOpenGitHubReleases = {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, AppUpdateManager.RELEASES_PAGE_URL.toUri())
                    context.startActivity(intent)
                } catch (_: Exception) {
                    viewModel.showError("No browser app found to open GitHub Releases.")
                }
            }
        )
    }
    }
}
