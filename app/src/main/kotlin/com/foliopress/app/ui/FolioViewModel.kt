package com.foliopress.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foliopress.app.BuildConfig
import com.foliopress.app.data.AppPreferences
import com.foliopress.app.data.AppUpdateManager
import com.foliopress.app.data.ManuscriptRepository
import com.foliopress.app.domain.AppSettingsSnapshot
import com.foliopress.app.domain.AppThemeMode
import com.foliopress.app.domain.AppUpdateInfo
import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookMetadata
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.domain.FormatSettings
import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.KindlePaperTheme
import com.foliopress.app.domain.ManuscriptAnalysis
import com.foliopress.app.domain.ManuscriptChapter
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.ProofreadIssue
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.domain.StorageStats
import com.foliopress.app.engine.BookPaginationEngine
import com.foliopress.app.engine.DocumentImportEngine
import com.foliopress.app.engine.ManuscriptAnalyzer
import com.foliopress.app.engine.PrintPdfExportEngine
import com.foliopress.app.engine.ProofreadingEngine
import com.foliopress.app.engine.SampleManuscriptFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

enum class MainTab(val label: String) {
    STUDIO("Books"),
    PROOFREAD("Proofread"),
    EDITOR("Edit"),
    PREVIEW("Export")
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
    val showImportSheet: Boolean = false,
    val showExportSheet: Boolean = false,
    val showMetadataSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateStatusMessage: String? = null,
    val downloadProgress: Float? = null,
    val downloadedUpdateFile: File? = null,
    val appSettings: AppSettingsSnapshot = AppSettingsSnapshot(),
    val storageStats: StorageStats = StorageStats()
)

class FolioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ManuscriptRepository(application)
    private val importEngine = DocumentImportEngine(application)
    private val updateManager = AppUpdateManager(application)
    private val appPrefs = AppPreferences(application)

    private val initialSettings = appPrefs.load()
    private val _uiState = MutableStateFlow(
        FolioUiState(
            selectedImportPreset = initialSettings.defaultImportPreset,
            autoFixOnImport = initialSettings.autoFixOnImport,
            appSettings = initialSettings
        )
    )
    val uiState: StateFlow<FolioUiState> = _uiState.asStateFlow()

    private val mutationMutex = Mutex()
    private val undoStack = ArrayDeque<ManuscriptProject>()
    private val redoStack = ArrayDeque<ManuscriptProject>()

    private var sliderPreDragSnapshot: ManuscriptProject? = null
    private var sliderDebounceJob: Job? = null

    init {
        loadSavedProjects()
    }

    private fun loadSavedProjects() {
        viewModelScope.launch {
            mutationMutex.withLock {
                val saved = repository.loadProjects()
                val storage = repository.getStorageStats()
                if (saved.isNotEmpty()) {
                    val first = saved.first()
                    val (analysis, pages) = computeDerived(first)
                    _uiState.update {
                        it.copy(
                            projects = saved,
                            activeProject = first,
                            analysis = analysis,
                            pages = pages,
                            selectedChapterIndex = 0,
                            storageStats = storage
                        )
                    }
                } else {
                    _uiState.update { it.copy(storageStats = storage) }
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setImportPreset(preset: PublishingPreset) {
        updateAppSettings { it.copy(defaultImportPreset = preset) }
    }

    fun setAutoFixOnImport(enabled: Boolean) {
        updateAppSettings { it.copy(autoFixOnImport = enabled) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        updateAppSettings { it.copy(themeMode = mode) }
    }

    fun setDefaultShowMarginGuides(enabled: Boolean) {
        updateAppSettings { it.copy(defaultShowMarginGuides = enabled) }
    }

    fun setDefaultKindlePaper(paper: KindlePaperTheme) {
        updateAppSettings { it.copy(defaultKindlePaper = paper) }
    }

    fun setAuthorPublisherDefaults(author: String, publisher: String) {
        updateAppSettings(banner = "Defaults saved") {
            it.copy(
                defaultAuthorName = author.trim(),
                defaultPublisher = publisher.trim()
            )
        }
    }

    fun resetPreferencesToDefaults() {
        val defaults = AppSettingsSnapshot()
        appPrefs.save(defaults)
        _uiState.update {
            it.copy(
                appSettings = defaults,
                selectedImportPreset = defaults.defaultImportPreset,
                autoFixOnImport = defaults.autoFixOnImport,
                statusBanner = "Preferences reset to defaults"
            )
        }
    }

    fun clearTemporaryCache() {
        viewModelScope.launch {
            val freedBytes = repository.clearTemporaryCache()
            val stats = repository.getStorageStats()
            _uiState.update {
                it.copy(
                    storageStats = stats,
                    lastExport = null,
                    downloadedUpdateFile = null,
                    downloadProgress = null,
                    statusBanner = if (freedBytes > 0L) {
                        "Cleared ${formatStorageBannerBytes(freedBytes)} of cached files."
                    } else {
                        "Cache is already empty."
                    }
                )
            }
        }
    }

    private fun updateAppSettings(
        banner: String? = null,
        transform: (AppSettingsSnapshot) -> AppSettingsSnapshot
    ) {
        val updated = transform(_uiState.value.appSettings)
        appPrefs.save(updated)
        _uiState.update {
            it.copy(
                appSettings = updated,
                selectedImportPreset = updated.defaultImportPreset,
                autoFixOnImport = updated.autoFixOnImport,
                statusBanner = banner ?: it.statusBanner
            )
        }
    }

    private fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = repository.getStorageStats()
            _uiState.update { it.copy(storageStats = stats) }
        }
    }

    private fun formatStorageBannerBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        return String.format(java.util.Locale.US, "%.2f MB", kb / 1024.0)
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

    fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun setImportSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showImportSheet = visible) }
    }

    fun setExportSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showExportSheet = visible) }
    }

    fun setMetadataSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showMetadataSheet = visible) }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
        if (visible) {
            refreshStorageStats()
        }
    }

    fun importDocumentUri(uri: Uri) {
        val currentSettings = _uiState.value.appSettings
        val preset = _uiState.value.selectedImportPreset
        val autoFix = _uiState.value.autoFixOnImport

        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                _uiState.update {
                    it.copy(
                        showImportSheet = false,
                        isBusy = true,
                        busyMessage = "Importing and formatting...",
                        errorMessage = null
                    )
                }
                val result = importEngine.importFromUri(uri, preset)
                result.fold(
                    onSuccess = { rawImported ->
                        val imported = applyMetadataDefaults(rawImported, currentSettings)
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
                        val storage = repository.getStorageStats()
                        val (analysis, pages) = computeDerived(finalProject)
                        val banner = if (autoFix && fixedCount > 0) {
                            "Imported & fixed $fixedCount issues for ${preset.shortLabel}."
                        } else {
                            "Imported \"${finalProject.metadata.title}\" (${analysis.issues.size} issues)."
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
                                storageStats = storage,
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
    }

    fun loadSampleManuscript(autoFixImmediately: Boolean = false) {
        val preset = _uiState.value.selectedImportPreset
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                _uiState.update {
                    it.copy(
                        showImportSheet = false,
                        isBusy = true,
                        busyMessage = "Preparing sample draft..."
                    )
                }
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
                            "Sample loaded & fixed $fixedCount issues."
                        } else {
                            "Loaded sample draft (${analysis.issues.size} issues to proofread)."
                        }
                    )
                }
            }
        }
    }

    fun openProject(project: ManuscriptProject) {
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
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
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                repository.deleteProject(projectId)
                val remaining = repository.loadProjects()
                val storage = repository.getStorageStats()
                val currentActive = _uiState.value.activeProject
                val wasActive = currentActive?.id == projectId
                val nextActive = if (wasActive) remaining.firstOrNull() else currentActive
                if (wasActive) {
                    undoStack.clear()
                    redoStack.clear()
                }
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
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        lastExport = null,
                        storageStats = storage,
                        statusBanner = "Deleted manuscript"
                    )
                }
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
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                val current = _uiState.value.activeProject ?: return@withLock
                _uiState.update { it.copy(isBusy = true, busyMessage = "Fixing manuscript issues...") }
                val (updated, count) = withContext(Dispatchers.Default) {
                    ProofreadingEngine.fixAllIssues(current, category)
                }
                if (count > 0) {
                    commitMutationLocked(
                        previous = current,
                        updated = updated,
                        banner = if (category == null) {
                            "Fixed $count issues across your manuscript."
                        } else {
                            "Fixed $count ${category.label.lowercase()} issues."
                        }
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = "",
                            statusBanner = "No issues left to fix."
                        )
                    }
                }
            }
        }
    }

    fun autoProofreadAndFormat(preset: PublishingPreset) {
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                val current = _uiState.value.activeProject ?: return@withLock
                _uiState.update { it.copy(isBusy = true, busyMessage = "Proofreading & formatting...") }
                val (updated, count) = withContext(Dispatchers.Default) {
                    val withPreset = current.copy(formatSettings = preset.defaultSettings())
                    ProofreadingEngine.fixAllIssues(withPreset)
                }
                commitMutationLocked(
                    previous = current,
                    updated = updated,
                    banner = "Fixed $count issues for ${preset.shortLabel}."
                )
                _uiState.update { it.copy(activeTab = MainTab.PREVIEW) }
            }
        }
    }

    fun applyPreset(preset: PublishingPreset) {
        mutateActiveProject(banner = "Applied ${preset.shortLabel} preset") { current ->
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

    /**
     * Immediate UI update for continuous slider drags without flooding disk I/O
     * or undo history. Call [commitFormatSliderDrag] when the drag ends.
     */
    fun previewFormatSettings(transform: (FormatSettings) -> FormatSettings) {
        val current = _uiState.value.activeProject ?: return
        if (sliderPreDragSnapshot == null) {
            sliderPreDragSnapshot = current
        }
        val nextSettings = transform(current.formatSettings)
        if (nextSettings == current.formatSettings) return

        val updated = current.copy(
            formatSettings = nextSettings,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        _uiState.update { it.copy(activeProject = updated, lastExport = null) }

        sliderDebounceJob?.cancel()
        sliderDebounceJob = viewModelScope.launch {
            delay(220L)
            commitFormatSliderDragInternal()
        }
    }

    fun commitFormatSliderDrag() {
        sliderDebounceJob?.cancel()
        sliderDebounceJob = null
        viewModelScope.launch {
            commitFormatSliderDragInternal()
        }
    }

    private suspend fun commitFormatSliderDragInternal() {
        mutationMutex.withLock {
            val previous = sliderPreDragSnapshot ?: return@withLock
            val current = _uiState.value.activeProject ?: return@withLock
            sliderPreDragSnapshot = null
            if (current.formatSettings == previous.formatSettings) return@withLock
            commitMutationLocked(previous = previous, updated = current, banner = null)
        }
    }

    private fun cancelPendingSliderCommit() {
        sliderDebounceJob?.cancel()
        sliderDebounceJob = null
        sliderPreDragSnapshot = null
    }

    fun updateMetadata(metadata: BookMetadata) {
        mutateActiveProject(banner = "Book info saved") { current ->
            current.copy(
                metadata = metadata,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
        setMetadataSheetVisible(false)
    }

    // --- Manual Chapter & Block Editing ---

    fun addChapter(title: String = "") {
        mutateActiveProject(
            banner = null,
            selectChapter = { proj -> proj.chapters.lastIndex.coerceAtLeast(0) }
        ) { proj ->
            val chapterTitle = title.ifBlank { "Chapter ${proj.chapters.size + 1}" }
            proj.copy(
                chapters = proj.chapters + ManuscriptChapter(
                    title = chapterTitle,
                    blocks = listOf(ContentBlock(type = BlockType.PARAGRAPH, text = ""))
                ),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun updateChapterHeader(chapterIndex: Int, newTitle: String, newSubtitle: String) {
        mutateActiveProject(banner = "Chapter updated") { proj ->
            proj.copy(
                chapters = proj.chapters.mapIndexed { idx, ch ->
                    if (idx == chapterIndex) ch.copy(title = newTitle.ifBlank { ch.title }, subtitle = newSubtitle) else ch
                },
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun moveChapter(chapterIndex: Int, delta: Int) {
        mutateActiveProject(
            selectChapter = { proj -> (chapterIndex + delta).coerceIn(0, (proj.chapters.size - 1).coerceAtLeast(0)) }
        ) { proj ->
            val target = chapterIndex + delta
            if (chapterIndex !in proj.chapters.indices || target !in proj.chapters.indices) return@mutateActiveProject proj
            val list = proj.chapters.toMutableList()
            val item = list.removeAt(chapterIndex)
            list.add(target, item)
            proj.copy(chapters = list, updatedAtEpochMs = System.currentTimeMillis())
        }
    }

    fun deleteChapter(chapterIndex: Int) {
        val current = _uiState.value.activeProject ?: return
        if (current.chapters.size <= 1) {
            _uiState.update { it.copy(errorMessage = "A manuscript needs at least one chapter.") }
            return
        }
        mutateActiveProject(
            banner = "Chapter deleted",
            selectChapter = { proj -> chapterIndex.coerceIn(0, (proj.chapters.size - 1).coerceAtLeast(0)) }
        ) { proj ->
            if (proj.chapters.size <= 1 || chapterIndex !in proj.chapters.indices) return@mutateActiveProject proj
            proj.copy(
                chapters = proj.chapters.filterIndexed { idx, _ -> idx != chapterIndex },
                updatedAtEpochMs = System.currentTimeMillis()
            )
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
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                val current = _uiState.value.activeProject ?: return@withLock
                if (undoStack.isEmpty()) return@withLock
                val previous = undoStack.removeLast()
                redoStack.addLast(current)
                repository.saveProject(previous)
                val refreshedList = repository.loadProjects()
                val (analysis, pages) = computeDerived(previous)
                _uiState.update {
                    it.copy(
                        projects = refreshedList,
                        activeProject = previous,
                        analysis = analysis,
                        pages = pages,
                        selectedChapterIndex = it.selectedChapterIndex.coerceIn(0, (previous.chapters.size - 1).coerceAtLeast(0)),
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        lastExport = null,
                        statusBanner = "Undid last change"
                    )
                }
            }
        }
    }

    fun redo() {
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                val current = _uiState.value.activeProject ?: return@withLock
                if (redoStack.isEmpty()) return@withLock
                val next = redoStack.removeLast()
                undoStack.addLast(current)
                repository.saveProject(next)
                val refreshedList = repository.loadProjects()
                val (analysis, pages) = computeDerived(next)
                _uiState.update {
                    it.copy(
                        projects = refreshedList,
                        activeProject = next,
                        analysis = analysis,
                        pages = pages,
                        selectedChapterIndex = it.selectedChapterIndex.coerceIn(0, (next.chapters.size - 1).coerceAtLeast(0)),
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        lastExport = null,
                        statusBanner = "Redid change"
                    )
                }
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
                    busyMessage = "Building ${format.extension.uppercase()}...",
                    errorMessage = null
                )
            }
            val result = repository.exportManuscript(project, format)
            result.fold(
                onSuccess = { artifact ->
                    val storage = repository.getStorageStats()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyMessage = "",
                            lastExport = artifact,
                            showExportSheet = false,
                            storageStats = storage,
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
        selectChapter: ((ManuscriptProject) -> Int)? = null,
        transform: (ManuscriptProject) -> ManuscriptProject
    ) {
        viewModelScope.launch {
            cancelPendingSliderCommit()
            mutationMutex.withLock {
                val current = _uiState.value.activeProject ?: return@withLock
                val updated = transform(current)
                if (updated == current) return@withLock
                commitMutationLocked(
                    previous = current,
                    updated = updated,
                    banner = banner,
                    selectChapter = selectChapter
                )
            }
        }
    }

    private suspend fun commitMutationLocked(
        previous: ManuscriptProject,
        updated: ManuscriptProject,
        banner: String?,
        selectChapter: ((ManuscriptProject) -> Int)? = null
    ) {
        undoStack.addLast(previous)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()

        repository.saveProject(updated)
        val refreshedList = repository.loadProjects()
        val (analysis, pages) = computeDerived(updated)

        _uiState.update {
            val desiredChapter = selectChapter?.invoke(updated) ?: it.selectedChapterIndex
            it.copy(
                isBusy = false,
                busyMessage = "",
                projects = refreshedList,
                activeProject = updated,
                analysis = analysis,
                pages = pages,
                selectedChapterIndex = desiredChapter.coerceIn(0, (updated.chapters.size - 1).coerceAtLeast(0)),
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                lastExport = null,
                statusBanner = banner ?: it.statusBanner
            )
        }
    }

    private fun applyMetadataDefaults(
        project: ManuscriptProject,
        settings: AppSettingsSnapshot
    ): ManuscriptProject {
        val currentMeta = project.metadata
        val resolvedAuthor = if (
            settings.defaultAuthorName.isNotBlank() &&
            (currentMeta.author.isBlank() || currentMeta.author.equals("Author Name", ignoreCase = true))
        ) {
            settings.defaultAuthorName
        } else {
            currentMeta.author
        }
        val resolvedPublisher = if (
            settings.defaultPublisher.isNotBlank() &&
            (currentMeta.publisher.isBlank() || currentMeta.publisher.equals("Independent Press", ignoreCase = true))
        ) {
            settings.defaultPublisher
        } else {
            currentMeta.publisher
        }
        if (resolvedAuthor == currentMeta.author && resolvedPublisher == currentMeta.publisher) {
            return project
        }
        return project.copy(
            metadata = currentMeta.copy(
                author = resolvedAuthor,
                publisher = resolvedPublisher
            )
        )
    }

    private suspend fun computeDerived(
        project: ManuscriptProject
    ): Pair<ManuscriptAnalysis, List<BookPaginationEngine.TypesetPage>> = withContext(Dispatchers.Default) {
        val analysis = ManuscriptAnalyzer.analyze(project)
        val measurer = PrintPdfExportEngine.createTextMeasurer(project.formatSettings.fontFamily)
        val pages = BookPaginationEngine.paginate(project, measurer)
        analysis to pages
    }
}
