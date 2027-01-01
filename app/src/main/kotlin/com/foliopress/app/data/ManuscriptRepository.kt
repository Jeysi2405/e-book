package com.foliopress.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.StorageStats
import com.foliopress.app.engine.DocxExportEngine
import com.foliopress.app.engine.EpubExportEngine
import com.foliopress.app.engine.ManuscriptAnalyzer
import com.foliopress.app.engine.PrintPdfExportEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Local storage for saved manuscripts (with atomic JSON writes) and cached export
 * artifacts (EPUB, PDF, DOCX).
 */
class ManuscriptRepository(private val context: Context) {

    private val manuscriptsDir: File
        get() = File(context.filesDir, "manuscripts").apply { mkdirs() }

    private val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    private val updatesCacheDir: File
        get() = File(context.cacheDir, "updates")

    suspend fun loadProjects(): List<ManuscriptProject> = withContext(Dispatchers.IO) {
        readProjectsFromDirectory(manuscriptsDir).first
    }

    suspend fun saveProject(project: ManuscriptProject) = withContext(Dispatchers.IO) {
        saveProjectToDirectory(manuscriptsDir, project)
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        File(manuscriptsDir, "$projectId.json").delete()
        File(manuscriptsDir, "$projectId.json.tmp").delete()
    }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        computeStorageStats(manuscriptsDir, listOf(exportsDir, updatesCacheDir))
    }

    suspend fun clearTemporaryCache(): Long = withContext(Dispatchers.IO) {
        clearDirectories(listOf(exportsDir, updatesCacheDir))
    }

    suspend fun exportManuscript(
        project: ManuscriptProject,
        format: ExportFormat
    ): Result<ExportedArtifact> = withContext(Dispatchers.IO) {
        runCatching {
            val baseName = sanitizeFileName(project.metadata.title)
            val suffix = when (format) {
                ExportFormat.EPUB -> "Kindle_KDP"
                ExportFormat.PRINT_PDF -> project.formatSettings.preset.shortLabel.replace(" ", "_").replace("×", "x")
                ExportFormat.FORMATTED_DOCX -> "Manuscript"
            }
            val fileName = "${baseName}_${suffix}.${format.extension}"
            val outFile = File(exportsDir, fileName)

            val pageEstimate = when (format) {
                ExportFormat.EPUB -> {
                    FileOutputStream(outFile).use { fos ->
                        EpubExportEngine.exportToStream(project, fos)
                    }
                    ManuscriptAnalyzer.analyze(project).estimatedPrintPages
                }
                ExportFormat.PRINT_PDF -> {
                    FileOutputStream(outFile).use { fos ->
                        PrintPdfExportEngine.exportToStream(project, fos)
                    }
                }
                ExportFormat.FORMATTED_DOCX -> {
                    FileOutputStream(outFile).use { fos ->
                        DocxExportEngine.exportToStream(project, fos)
                    }
                    ManuscriptAnalyzer.analyze(project).estimatedPrintPages
                }
            }

            ExportedArtifact(
                format = format,
                fileName = fileName,
                filePath = outFile.absolutePath,
                fileSizeBytes = outFile.length(),
                pageCountEstimate = pageEstimate
            )
        }
    }

    fun createShareIntent(artifact: ExportedArtifact): Intent {
        val file = File(artifact.filePath)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = artifact.format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, artifact.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createViewIntent(artifact: ExportedArtifact): Intent {
        val file = File(artifact.filePath)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, artifact.format.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            encodeDefaults = true
        }

        internal fun saveProjectToDirectory(dir: File, project: ManuscriptProject) {
            dir.mkdirs()
            val target = File(dir, "${project.id}.json")
            val serialized = json.encodeToString(ManuscriptProject.serializer(), project)
            writeTextAtomically(target, serialized)
        }

        internal fun readProjectsFromDirectory(dir: File): Pair<List<ManuscriptProject>, Int> {
            if (!dir.exists()) return emptyList<ManuscriptProject>() to 0
            var corruptedCount = 0
            val projects = dir.listFiles { file -> file.isFile && file.extension == "json" }
                .orEmpty()
                .mapNotNull { file ->
                    try {
                        json.decodeFromString(ManuscriptProject.serializer(), file.readText(Charsets.UTF_8))
                    } catch (_: Exception) {
                        corruptedCount++
                        null
                    }
                }
                .sortedByDescending { it.updatedAtEpochMs }
            return projects to corruptedCount
        }

        internal fun writeTextAtomically(target: File, content: String) {
            val parent = target.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val tmpFile = File(parent, "${target.name}.tmp")
            FileOutputStream(tmpFile).use { fos ->
                fos.write(content.toByteArray(Charsets.UTF_8))
                fos.fd.sync()
            }
            try {
                Files.move(
                    tmpFile.toPath(),
                    target.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (_: Exception) {
                Files.move(
                    tmpFile.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }
        }

        internal fun sanitizeFileName(raw: String): String {
            val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
            return cleaned.take(42).ifBlank { "FolioPress_Book" }
        }

        internal fun computeStorageStats(manuscriptsDir: File, cacheDirs: List<File>): StorageStats {
            val manuscriptFiles = manuscriptsDir.takeIf { it.exists() }
                ?.listFiles { f -> f.isFile && f.extension == "json" }
                .orEmpty()
            var cacheCount = 0
            var cacheBytes = 0L
            cacheDirs.forEach { dir ->
                if (dir.exists()) {
                    dir.walkTopDown().filter { it.isFile }.forEach { file ->
                        cacheCount++
                        cacheBytes += file.length()
                    }
                }
            }
            return StorageStats(
                manuscriptCount = manuscriptFiles.size,
                manuscriptBytes = manuscriptFiles.sumOf { it.length() },
                cacheFileCount = cacheCount,
                cacheBytes = cacheBytes
            )
        }

        internal fun clearDirectories(dirs: List<File>): Long {
            var freed = 0L
            dirs.forEach { dir ->
                if (dir.exists()) {
                    dir.listFiles().orEmpty().forEach { child ->
                        freed += deleteRecursivelyAndCountBytes(child)
                    }
                }
            }
            return freed
        }

        private fun deleteRecursivelyAndCountBytes(file: File): Long {
            if (!file.exists()) return 0L
            if (file.isDirectory) {
                var sum = 0L
                file.listFiles().orEmpty().forEach { sum += deleteRecursivelyAndCountBytes(it) }
                file.delete()
                return sum
            }
            val size = file.length()
            return if (file.delete()) size else 0L
        }
    }
}
