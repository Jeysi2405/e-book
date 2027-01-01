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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spellcheck
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.ui.EditorFormatScreen
import com.foliopress.app.ui.FolioViewModel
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
        handleIncomingIntent(intent)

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolioPressApp(viewModel: FolioViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // File picker for Word (.docx/.doc), PDF (.pdf), RTF, and plain text
    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importDocumentUri(uri)
        }
    }

    // SAF save-as launcher for exported EPUB / PDF / DOCX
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
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "FolioPress",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        state.activeProject?.let { active ->
                            Text(
                                text = active.metadata.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (state.activeProject != null) {
                        IconButton(onClick = { viewModel.setMetadataSheetVisible(true) }) {
                            Icon(Icons.Outlined.Info, contentDescription = "Book metadata")
                        }
                    }
                    IconButton(onClick = { viewModel.setSettingsSheetVisible(true) }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings and updates")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                MainTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        MainTab.STUDIO -> Icons.AutoMirrored.Outlined.MenuBook
                        MainTab.PROOFREAD -> Icons.Outlined.Spellcheck
                        MainTab.EDITOR -> Icons.Outlined.EditNote
                        MainTab.PREVIEW -> Icons.Outlined.Book
                    }
                    NavigationBarItem(
                        selected = state.activeTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        icon = {
                            if (tab == MainTab.PROOFREAD && state.analysis.issues.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(state.analysis.issues.size.coerceAtMost(99).toString())
                                        }
                                    }
                                ) {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(icon, contentDescription = tab.label)
                            }
                        }
                    )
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
                    onImportDocument = {
                        openDocLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/msword",
                                "application/pdf",
                                "text/plain",
                                "text/markdown",
                                "application/rtf",
                                "text/rtf"
                            )
                        )
                    },
                    onLoadSample = { viewModel.loadSampleManuscript(autoFixImmediately = false) },
                    onSelectImportPreset = viewModel::setImportPreset,
                    onToggleAutoFixOnImport = viewModel::setAutoFixOnImport,
                    onOpenProject = viewModel::openProject,
                    onDeleteProject = viewModel::deleteProject,
                    onAutoFixAndFormat = viewModel::autoProofreadAndFormat,
                    onGoToTab = viewModel::selectTab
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
                    onOpenMetadata = { viewModel.setMetadataSheetVisible(true) },
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onGoToStudio = { viewModel.selectTab(MainTab.STUDIO) }
                )

                MainTab.PREVIEW -> PreviewExportScreen(
                    state = state,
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
                            // Ignore if no compatible share handler is available
                        }
                    },
                    onOpenExport = { artifact ->
                        try {
                            context.startActivity(viewModel.createViewIntent(artifact))
                        } catch (_: Exception) {
                            // Ignore if no compatible viewer app is installed
                        }
                    },
                    onGoToStudio = { viewModel.selectTab(MainTab.STUDIO) }
                )
            }

            if (state.isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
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
                    // Ignore if package installer cannot be launched
                }
            }
        )
    }
}
