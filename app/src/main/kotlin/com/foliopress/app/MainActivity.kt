package com.foliopress.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.ui.EditorialControlShape
import com.foliopress.app.ui.EditorialHairline
import com.foliopress.app.ui.EditorialPanelShape
import com.foliopress.app.ui.EditorFormatScreen
import com.foliopress.app.ui.FolioViewModel
import com.foliopress.app.ui.ImportManuscriptSheet
import com.foliopress.app.ui.MainTab
import com.foliopress.app.ui.MetadataEditorSheet
import com.foliopress.app.ui.PreviewExportScreen
import com.foliopress.app.ui.ProofreadScreen
import com.foliopress.app.ui.SettingsAndUpdatesSheet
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
            FolioPressTheme {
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

    LaunchedEffect(state.statusBanner, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    title = {
                        Column {
                            Text(
                                text = if (state.activeTab == MainTab.STUDIO) "FolioPress" else state.activeTab.label,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            val subtitle = if (state.activeTab != MainTab.STUDIO) {
                                state.activeProject?.metadata?.title
                            } else {
                                null
                            }
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (state.activeTab == MainTab.STUDIO && state.projects.isNotEmpty()) {
                            TextButton(
                                onClick = { viewModel.setImportSheetVisible(true) },
                                shape = EditorialControlShape,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Import", style = MaterialTheme.typography.labelLarge)
                            }
                        } else if (state.activeProject != null && state.activeTab != MainTab.STUDIO) {
                            IconButton(onClick = { viewModel.setMetadataSheetVisible(true) }) {
                                Icon(Icons.Filled.Info, contentDescription = "Book info")
                            }
                        }
                        IconButton(onClick = { viewModel.setSettingsSheetVisible(true) }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings and updates")
                        }
                    }
                )
                EditorialHairline()
            }
        },
        bottomBar = {
            Column {
                EditorialHairline()
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        val icon = when (tab) {
                            MainTab.STUDIO -> if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
                            MainTab.PROOFREAD -> if (selected) Icons.Filled.Spellcheck else Icons.Outlined.Spellcheck
                            MainTab.EDITOR -> if (selected) Icons.Filled.EditNote else Icons.Outlined.EditNote
                            MainTab.PREVIEW -> if (selected) Icons.Filled.Book else Icons.Outlined.Book
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            icon = {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = tab.label)
                                    if (tab == MainTab.PROOFREAD && state.analysis.issues.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 4.dp, y = (-2).dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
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
            when (state.activeTab) {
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
                        shape = EditorialPanelShape,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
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
        MetadataEditorSheet(
            metadata = state.activeProject!!.metadata,
            onDismiss = { viewModel.setMetadataSheetVisible(false) },
            onSave = viewModel::updateMetadata
        )
    }

    if (state.showSettingsSheet) {
        SettingsAndUpdatesSheet(
            state = state,
            onDismiss = { viewModel.setSettingsSheetVisible(false) },
            onCheckUpdates = viewModel::checkForUpdates,
            onDownloadUpdate = viewModel::downloadAvailableUpdate,
            onInstallUpdate = { apk ->
                try {
                    context.startActivity(viewModel.createInstallUpdateIntent(apk))
                } catch (_: Exception) {
                    viewModel.showError("Could not launch installer for update package.")
                }
            }
        )
    }
}
