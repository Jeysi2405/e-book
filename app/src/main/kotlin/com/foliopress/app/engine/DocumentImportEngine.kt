package com.foliopress.app.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.domain.SourceFormat
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.nio.charset.Charset

/**
 * Android ContentResolver-backed importer for Word (.docx/.doc), PDF (.pdf),
 * RTF (.rtf), and plain text/Markdown (.txt/.md) manuscripts.
 */
class DocumentImportEngine(private val context: Context) {

    @Volatile
    private var pdfBoxReady = false

    suspend fun importFromUri(
        uri: Uri,
        preset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9
    ): Result<ManuscriptProject> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveFileName(uri)
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val extension = fileName.substringAfterLast('.', "").lowercase()

            when {
                extension == "docx" || mimeType.contains("wordprocessingml") -> {
                    openStream(uri).use { stream ->
                        DocumentStructureParser.parseDocx(stream, fileName, preset)
                    }
                }
                extension == "pdf" || mimeType == "application/pdf" -> {
                    extractFromPdf(uri, fileName, preset)
                }
                extension == "rtf" || mimeType.contains("rtf") -> {
                    val content = openStream(uri).use { it.bufferedReader(Charsets.UTF_8).readText() }
                    DocumentStructureParser.parseRtf(content, fileName, preset)
                }
                extension == "doc" || mimeType == "application/msword" -> {
                    extractLegacyDoc(uri, fileName, preset)
                }
                else -> {
                    val content = openStream(uri).use { it.bufferedReader(Charsets.UTF_8).readText() }
                    DocumentStructureParser.parsePlainText(content, fileName, SourceFormat.TXT, preset)
                }
            }
        }
    }

    private fun extractFromPdf(
        uri: Uri,
        fileName: String,
        preset: PublishingPreset
    ): ManuscriptProject {
        if (!pdfBoxReady) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxReady = true
        }
        val extractedText = openStream(uri).use { stream ->
            PDDocument.load(stream).use { pdDoc ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                    lineSeparator = "\n"
                    paragraphEnd = "\n\n"
                }
                stripper.getText(pdDoc)
            }
        }
        if (extractedText.isBlank()) {
            throw IllegalStateException(
                "No selectable text was found in this PDF. Scanned image-only PDFs must have OCR text first."
            )
        }
        return DocumentStructureParser.parseExtractedPdfText(extractedText, fileName, preset)
    }

    /**
     * Best-effort fallback for older binary Word 97-2003 (.doc) files by scanning
     * readable text runs; users get a helpful message if the binary has no extractable text.
     */
    private fun extractLegacyDoc(
        uri: Uri,
        fileName: String,
        preset: PublishingPreset
    ): ManuscriptProject {
        val bytes = openStream(uri).use { it.readBytes() }
        // First check if a .doc file is actually a renamed ZIP/DOCX
        if (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            return DocumentStructureParser.parseDocx(bytes.inputStream(), fileName, preset)
        }
        val text = extractReadableRuns(bytes)
        if (text.length < 40) {
            throw IllegalArgumentException(
                "Legacy binary .doc files have limited support. Please save as .docx or .pdf and re-import."
            )
        }
        return DocumentStructureParser.parsePlainText(text, fileName, SourceFormat.DOCX, preset)
    }

    private fun extractReadableRuns(bytes: ByteArray): String {
        val decoded = String(bytes, Charset.forName("ISO-8859-1"))
        val chunks = Regex("[\\x20-\\x7E\\r\\n\\t]{24,}")
            .findAll(decoded)
            .map { it.value.trim() }
            .filter { chunk ->
                val letters = chunk.count { it.isLetter() }
                letters.toFloat() / chunk.length.coerceAtLeast(1) > 0.62f &&
                    !chunk.contains("Microsoft Word") &&
                    !chunk.contains("Root Entry") &&
                    !chunk.contains("Normal.dot")
            }
            .toList()
        return chunks.joinToString("\n\n")
    }

    private fun openStream(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open selected document.")

    private fun resolveFileName(uri: Uri): String {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
        } catch (_: Exception) {
            // Fall back to URI path segment
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "Imported_Manuscript.docx"
    }
}
