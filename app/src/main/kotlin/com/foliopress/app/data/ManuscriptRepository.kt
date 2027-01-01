package com.foliopress.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.ExportedArtifact
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.engine.DocxExportEngine
import com.foliopress.app.engine.EpubExportEngine
import com.foliopress.app.engine.ManuscriptAnalyzer
import com.foliopress.app.engine.PrintPdfExportEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

/**
 * Local storage for saved manuscripts and cached export artifacts (EPUB, PDF, DOCX).
 */
class ManuscriptRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val manuscriptsDir: File
        get() = File(context.filesDir, "manuscripts").apply { mkdirs() }

    private val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun loadProjects(): List<ManuscriptProject> = withContext(Dispatchers.IO) {
        manuscriptsDir.listFiles { file -> file.extension == "json" }
            .orEmpty()
            .mapNotNull { file ->
                runCatching {
                    json.decodeFromString<ManuscriptProject>(file.readText(Charsets.UTF_8))
                }.getOrNull()
            }
            .sortedByDescending { it.updatedAtEpochMs }
    }

    suspend fun saveProject(project: ManuscriptProject) = withContext(Dispatchers.IO) {
        val file = File(manuscriptsDir, "${project.id}.json")
        file.writeText(json.encodeToString(project), Charsets.UTF_8)
    }

    suspend fun deleteProject(projectId: String) = withContext(Dispatchers.IO) {
        File(manuscriptsDir, "$projectId.json").delete()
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

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
        return cleaned.take(42).ifBlank { "FolioPress_Book" }
    }
}
