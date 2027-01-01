package com.foliopress.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foliopress.app.BuildConfig
import com.foliopress.app.data.AppUpdateManager
import com.foliopress.app.data.ManuscriptRepository
import com.foliopress.app.domain.AppUpdateInfo
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookMetadata
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.domain.FormatSettings
import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.ManuscriptAnalysis
import com.foliopress.app.domain.ManuscriptChapter
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.ProofreadIssue
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.engine.BookPaginationEngine
import com.foliopress.app.engine.DocumentImportEngine
import com.foliopress.app.engine.ManuscriptAnalyzer
import com.foliopress.app.engine.ProofreadingEngine
import com.foliopress.app.engine.SampleManuscriptFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class MainTab(val label: String) {
    STUDIO("Studio"),
    PROOFREAD("Proofread"),
    EDITOR("Edit & Format"),
    PREVIEW("Preview")
}

data class FolioUiState(
    val activeTab: MainTab = MainTab.STUDIO,
    val projects: List<ManuscriptProject> = emptyList(),
    val activeProject: ManuscriptProject? = null,
    val analysis: ManuscriptAnalysis = ManuscriptAnalysis(),
    val pages: List<BookPaginationEngine.TypesetPage> = emptyList(),
    val selectedImportPreset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9,
    val autoFixOnImport: Boolean = true,
    val selectedChapterIndex: Int = 0,
    val selectedIssueCategory: IssueCategory? = null,
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val lastExport: ExportedArtifact? = null,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
    val showMetadataSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateStatusMessage: String? = null,
    val downloadProgress: Float? = null,
    val downloadedUpdateFile: File? = null
)

class FolioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ManuscriptRepository(application)
    private val importEngine = DocumentImportEngine(application)
    private val updateManager = AppUpdateManager(application)

    private val _uiState = MutableStateFlow(FolioUiState())
    val uiState: StateFlow<FolioUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<ManuscriptProject>()
    private val redoStack = ArrayDeque<ManuscriptProject>()

    init {
        loadSavedProjects()
    }

    private fun loadSavedProjects() {
        viewModelScope.launch {
            val saved = repository.loadProjects()
            if (saved.isNotEmpty()) {
                val first = saved.first()
                val (analysis, pages) = computeDerived(first)
                _uiState.update {
                    it.copy(
                        projects = saved,
                        activeProject = first,
                        analysis = analysis,
                        pages = pages,
                        selectedChapterIndex = 0
                    )
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setImportPreset(preset: PublishingPreset) {
        _uiState.update { it.copy(selectedImportPreset = preset) }
    }

    fun setAutoFixOnImport(enabled: Boolean) {
        _uiState.update { it.copy(autoFixOnImport = enabled) }
    }

    fun selectIssueCategory(category: IssueCategory?) {
        _uiState.update { it.copy(selectedIssueCategory = category) }
    }

    fun selectChapter(index: Int) {
        val count = _uiState.value.activeProject?.chapters?.size ?: return
        if (count == 0) return
        _uiState.update { it.copy(selectedChapterIndex = index.coerceIn(0, count - 1)) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null, errorMessage = null) }
    }

    fun setMetadataSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showMetadataSheet = visible) }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun importDocumentUri(uri: Uri) {
        val preset = _uiState.value.selectedImportPreset
        val autoFix = _uiState.value.autoFixOnImport

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyMessage = "Analyzing and formatting manuscript...",
                    errorMessage = null
                )
            }
            val result = importEngine.importFromUri(uri, preset)
            result.fold(
                onSuccess = { imported ->
                    val (finalProject, fixedCount) = withContext(Dispatchers.Default) {
                        if (autoFix) {
                            ProofreadingEngine.fixAllIssues(imported)
                        } else {
                            imported to 0
                        }
                    }
                    undoStack.clear()
                    redoStack.clear()
                    repository.saveProject(finalProject)
                    val refreshedList = repository.loadProjects()
                    val (analysis, pages) = computeDerived(finalProject)
                    val banner = if (autoFix && fixedCount > 0) {
                        "Imported & auto-fixed $fixedCount typos. Formatted for ${preset.shortLabel}."
                    } else {
                        "Imported \"${finalProject.metadata.title}\" — ${analysis.issues.size} issues detected."
                    }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = "",
                            projects = refreshedList,
                            activeProject = finalProject,
                            analysis = analysis,
                            pages = pages,
                            selectedChapterIndex = 0,
                            selectedIssueCategory = null,
                            canUndo = false,
                            canRedo = false,
                            lastExport = null,
                            activeTab = if (autoFix && analysis.issues.isEmpty()) MainTab.PREVIEW else MainTab.PROOFREAD,
                            statusBanner = banner
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = "",
                            errorMessage = err.message ?: "Could not import the selected file."
                        )
                    }
                }
            )
        }
    }

    fun loadSampleManuscript(autoFixImmediately: Boolean = false) {
        val preset = _uiState.value.selectedImportPreset
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Preparing sample manuscript...") }
            val sample = SampleManuscriptFactory.createSample(preset)
            val (finalProject, fixedCount) = withContext(Dispatchers.Default) {
                if (autoFixImmediately) ProofreadingEngine.fixAllIssues(sample) else sample to 0
            }
            undoStack.clear()
            redoStack.clear()
            repository.saveProject(finalProject)
            val refreshedList = repository.loadProjects()
            val (analysis, pages) = computeDerived(finalProject)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = "",
                    projects = refreshedList,
                    activeProject = finalProject,
                    analysis = analysis,
                    pages = pages,
                    selectedChapterIndex = 0,
                    selectedIssueCategory = null,
                    canUndo = false,
                    canRedo = false,
                    lastExport = null,
                    activeTab = if (autoFixImmediately) MainTab.PREVIEW else MainTab.PROOFREAD,
                    statusBanner = if (autoFixImmediately) {
                        "Sample loaded & fixed $fixedCount issues for ${preset.shortLabel}."
                    } else {
                        "Loaded sample draft with ${analysis.issues.size} typos ready to proofread."
                    }
                )
            }
        }
    }

    fun openProject(project: ManuscriptProject) {
        viewModelScope.launch {
            undoStack.clear()
            redoStack.clear()
            val (analysis, pages) = computeDerived(project)
            _uiState.update {
                it.copy(
                    activeProject = project,
                    analysis = analysis,
                    pages = pages,
                    selectedChapterIndex = 0,
                    selectedIssueCategory = null,
                    canUndo = false,
                    canRedo = false,
                    lastExport = null,
                    statusBanner = "Opened \"${project.metadata.title}\""
                )
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            val remaining = repository.loadProjects()
            val currentActive = _uiState.value.activeProject
            val nextActive = if (currentActive?.id == projectId) remaining.firstOrNull() else currentActive
            val (analysis, pages) = if (nextActive != null) {
                computeDerived(nextActive)
            } else {
                ManuscriptAnalysis() to emptyList()
            }
            _uiState.update {
                it.copy(
                    projects = remaining,
                    activeProject = nextActive,
                    analysis = analysis,
                    pages = pages,
                    selectedChapterIndex = 0,
                    lastExport = null
                )
            }
        }
    }

    fun applyIssueFix(issue: ProofreadIssue) {
        mutateActiveProject(banner = "Fixed: ${issue.title}") { current ->
            ProofreadingEngine.applySingleIssue(current, issue)
        }
    }

    fun ignoreIssue(issue: ProofreadIssue) {
        mutateActiveProject(banner = "Ignored suggestion") { current ->
            ProofreadingEngine.ignoreIssue(current, issue)
        }
    }

    fun fixAllIssues(category: IssueCategory? = null) {
        val current = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Fixing typographical errors...") }
            val (updated, count) = withContext(Dispatchers.Default) {
                ProofreadingEngine.fixAllIssues(current, category)
            }
            if (count > 0) {
                commitMutation(
                    previous = current,
                    updated = updated,
                    banner = if (category == null) {
                        "Fixed $count errors across your manuscript."
                    } else {
                        "Fixed $count ${category.label.lowercase()} issues."
                    }
                )
            } else {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        statusBanner = "No errors left to fix."
                    )
                }
            }
        }
    }

    fun autoProofreadAndFormat(preset: PublishingPreset) {
        val current = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Proofreading & formatting for ${preset.shortLabel}...") }
            val (updated, count) = withContext(Dispatchers.Default) {
                val withPreset = current.copy(formatSettings = preset.defaultSettings())
                ProofreadingEngine.fixAllIssues(withPreset)
            }
            commitMutation(
                previous = current,
                updated = updated,
                banner = "Fixed $count typos & formatted for ${preset.displayName}."
            )
            _uiState.update { it.copy(activeTab = MainTab.PREVIEW) }
        }
    }

    fun applyPreset(preset: PublishingPreset) {
        mutateActiveProject(banner = "Applied ${preset.displayName} format") { current ->
            current.copy(
                formatSettings = preset.defaultSettings(),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun updateFormatSettings(transform: (FormatSettings) -> FormatSettings) {
        mutateActiveProject { current ->
            current.copy(
                formatSettings = transform(current.formatSettings),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun updateMetadata(metadata: BookMetadata) {
        mutateActiveProject(banner = "Book metadata updated") { current ->
            current.copy(
                metadata = metadata,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
        setMetadataSheetVisible(false)
    }

    // --- Manual Chapter & Block Editing ---

    fun addChapter(title: String = "") {
        val current = _uiState.value.activeProject ?: return
        val chapterTitle = title.ifBlank { "Chapter ${current.chapters.size + 1}" }
        val newIndex = current.chapters.size
        mutateActiveProject(banner = "Added \"$chapterTitle\"") { proj ->
            proj.copy(
                chapters = proj.chapters + ManuscriptChapter(
                    title = chapterTitle,
                    blocks = listOf(ContentBlock(type = BlockType.PARAGRAPH, text = ""))
                ),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
        _uiState.update { it.copy(selectedChapterIndex = newIndex) }
    }

    fun updateChapterHeader(chapterIndex: Int, newTitle: String, newSubtitle: String) {
        mutateActiveProject(banner = "Updated chapter heading") { proj ->
            proj.copy(
                chapters = proj.chapters.mapIndexed { idx, ch ->
                    if (idx == chapterIndex) ch.copy(title = newTitle.ifBlank { ch.title }, subtitle = newSubtitle) else ch
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun moveChapter(chapterIndex: Int, delta: Int) {
        val current = _uiState.value.activeProject ?: return
        val target = chapterIndex + delta
        if (target !in current.chapters.indices) return
        mutateActiveProject { proj ->
            val list = proj.chapters.toMutableList()
            val item = list.removeAt(chapterIndex)
            list.add(target, item)
            proj.copy(chapters = list, updatedAtEpochMs = System.currentTimeMillis())
        }
        _uiState.update { it.copy(selectedChapterIndex = target) }
    }

    fun deleteChapter(chapterIndex: Int) {
        val current = _uiState.value.activeProject ?: return
        if (current.chapters.size <= 1) {
            _uiState.update { it.copy(errorMessage = "A manuscript must have at least one chapter.") }
            return
        }
        mutateActiveProject(banner = "Deleted chapter") { proj ->
            proj.copy(
                chapters = proj.chapters.filterIndexed { idx, _ -> idx != chapterIndex },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
        _uiState.update {
            it.copy(selectedChapterIndex = chapterIndex.coerceAtMost((current.chapters.size - 2).coerceAtLeast(0)))
        }
    }

    fun updateBlock(chapterIndex: Int, blockId: String, newText: String, newType: BlockType) {
        mutateActiveProject { proj ->
            proj.copy(
                chapters = proj.chapters.mapIndexed { idx, ch ->
                    if (idx != chapterIndex) return@mapIndexed ch
                    ch.copy(
                        blocks = ch.blocks.map { blk ->
                            if (blk.id == blockId) {
                                blk.copy(
                                    text = if (newType == BlockType.SCENE_BREAK) {
                                        proj.formatSettings.sceneBreakSymbol
                                    } else newText,
                                    type = newType
                                )
                            } else blk
                        }
                    )
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun addBlock(chapterIndex: Int, afterBlockId: String? = null, type: BlockType = BlockType.PARAGRAPH, initialText: String = "") {
        mutateActiveProject { proj ->
            val newBlock = ContentBlock(
                type = type,
                text = if (type == BlockType.SCENE_BREAK) proj.formatSettings.sceneBreakSymbol else initialText
            )
            proj.copy(
                chapters = proj.chapters.mapIndexed { idx, ch ->
                    if (idx != chapterIndex) return@mapIndexed ch
                    val list = ch.blocks.toMutableList()
                    val insertAt = if (afterBlockId == null) {
                        list.size
                    } else {
                        val pos = list.indexOfFirst { it.id == afterBlockId }
                        if (pos >= 0) pos + 1 else list.size
                    }
                    list.add(insertAt, newBlock)
                    ch.copy(blocks = list)
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun moveBlock(chapterIndex: Int, blockId: String, delta: Int) {
        mutateActiveProject { proj ->
            proj.copy(
                chapters = proj.chapters.mapIndexed { idx, ch ->
                    if (idx != chapterIndex) return@mapIndexed ch
                    val list = ch.blocks.toMutableList()
                    val pos = list.indexOfFirst { it.id == blockId }
                    val target = pos + delta
                    if (pos < 0 || target !in list.indices) return@mapIndexed ch
                    val item = list.removeAt(pos)
                    list.add(target, item)
                    ch.copy(blocks = list)
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun deleteBlock(chapterIndex: Int, blockId: String) {
        mutateActiveProject { proj ->
            proj.copy(
                chapters = proj.chapters.mapIndexed { idx, ch ->
                    if (idx != chapterIndex) return@mapIndexed ch
                    val remaining = ch.blocks.filterNot { it.id == blockId }
                    ch.copy(
                        blocks = remaining.ifEmpty {
                            listOf(ContentBlock(type = BlockType.PARAGRAPH, text = ""))
                        }
                    )
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun undo() {
        val current = _uiState.value.activeProject ?: return
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        redoStack.addLast(current)
        viewModelScope.launch {
            repository.saveProject(previous)
            val refreshedList = repository.loadProjects()
            val (analysis, pages) = computeDerived(previous)
            _uiState.update {
                it.copy(
                    projects = refreshedList,
                    activeProject = previous,
                    analysis = analysis,
                    pages = pages,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    statusBanner = "Undid last change"
                )
            }
        }
    }

    fun redo() {
        val current = _uiState.value.activeProject ?: return
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(current)
        viewModelScope.launch {
            repository.saveProject(next)
            val refreshedList = repository.loadProjects()
            val (analysis, pages) = computeDerived(next)
            _uiState.update {
                it.copy(
                    projects = refreshedList,
                    activeProject = next,
                    analysis = analysis,
                    pages = pages,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    statusBanner = "Redid change"
                )
            }
        }
    }

    // --- Exporting ---

    fun exportAs(format: ExportFormat) {
        val project = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyMessage = "Generating ${format.title}...",
                    errorMessage = null
                )
            }
            val result = repository.exportManuscript(project, format)
            result.fold(
                onSuccess = { artifact ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = "",
                            lastExport = artifact,
                            statusBanner = "Ready: ${artifact.fileName}"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = "",
                            errorMessage = err.message ?: "Export failed."
                        )
                    }
                }
            )
        }
    }

    fun saveArtifactToUri(artifact: ExportedArtifact, destUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val src = File(artifact.filePath)
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    src.inputStream().use { inp -> inp.copyTo(out) }
                } ?: error("Could not write to selected location.")
            }.fold(
                onSuccess = {
                    _uiState.update { it.copy(statusBanner = "Saved ${artifact.fileName} to device.") }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Failed to save file.") }
                }
            )
        }
    }

    fun createShareIntent(artifact: ExportedArtifact) = repository.createShareIntent(artifact)
    fun createViewIntent(artifact: ExportedArtifact) = repository.createViewIntent(artifact)

    // --- In-App Updater ---

    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true, updateStatusMessage = null) }
            val result = updateManager.checkForUpdate(BuildConfig.VERSION_NAME)
            result.fold(
                onSuccess = { info ->
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = info,
                            updateStatusMessage = if (info == null) {
                                "You are on the latest version (v${BuildConfig.VERSION_NAME})."
                            } else {
                                "Update v${info.versionName} available!"
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateStatusMessage = err.message ?: "Could not check for updates."
                        )
                    }
                }
            )
        }
    }

    fun downloadAvailableUpdate() {
        val update = _uiState.value.availableUpdate ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(downloadProgress = 0f, downloadedUpdateFile = null) }
            val result = updateManager.downloadUpdateApk(update) { progress ->
                _uiState.update { it.copy(downloadProgress = progress) }
            }
            result.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            downloadProgress = 1f,
                            downloadedUpdateFile = file,
                            updateStatusMessage = "Update downloaded. Tap Install to upgrade."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            downloadProgress = null,
                            updateStatusMessage = err.message ?: "Download failed."
                        )
                    }
                }
            )
        }
    }

    fun createInstallUpdateIntent(apkFile: File) = updateManager.createInstallIntent(apkFile)

    private fun mutateActiveProject(
        banner: String? = null,
        transform: (ManuscriptProject) -> ManuscriptProject
    ) {
        val current = _uiState.value.activeProject ?: return
        val updated = transform(current)
        if (updated == current) return
        viewModelScope.launch {
            commitMutation(previous = current, updated = updated, banner = banner)
        }
    }

    private suspend fun commitMutation(
        previous: ManuscriptProject,
        updated: ManuscriptProject,
        banner: String?
    ) {
        undoStack.addLast(previous)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()

        repository.saveProject(updated)
        val refreshedList = repository.loadProjects()
        val (analysis, pages) = computeDerived(updated)

        _uiState.update {
            it.copy(
                isBusy = false,
                busyMessage = "",
                projects = refreshedList,
                activeProject = updated,
                analysis = analysis,
                pages = pages,
                selectedChapterIndex = it.selectedChapterIndex.coerceIn(0, (updated.chapters.size - 1).coerceAtLeast(0)),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                lastExport = null,
                statusBanner = banner ?: it.statusBanner
            )
        }
    }

    private suspend fun computeDerived(
        project: ManuscriptProject
    ): Pair<ManuscriptAnalysis, List<BookPaginationEngine.TypesetPage>> = withContext(Dispatchers.Default) {
        val analysis = ManuscriptAnalyzer.analyze(project)
        val pages = BookPaginationEngine.paginate(project)
        analysis to pages
    }
}
