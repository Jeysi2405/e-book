package com.foliopress.app.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class SourceFormat(val label: String, val extension: String) {
    DOCX("Word (.docx)", "docx"),
    PDF("PDF (.pdf)", "pdf"),
    TXT("Text / Markdown", "txt"),
    RTF("Rich Text (.rtf)", "rtf"),
    SAMPLE("Sample Manuscript", "docx")
}

@Serializable
enum class BlockType(val label: String) {
    PARAGRAPH("Body Paragraph"),
    SUBHEADING("Subheading"),
    BLOCKQUOTE("Block Quote"),
    SCENE_BREAK("Scene Break"),
    LIST_ITEM("List Item")
}

@Serializable
enum class BookFontFamily(
    val displayName: String,
    val subtitle: String,
    val cssStack: String,
    val docxFontName: String
) {
    BOOK_SERIF(
        displayName = "Book Serif",
        subtitle = "Garamond / Georgia style for print & Kindle",
        cssStack = "Georgia, 'Palatino Linotype', 'Book Antiqua', Palatino, serif",
        docxFontName = "Georgia"
    ),
    CLASSIC_TIMES(
        displayName = "Classic Times",
        subtitle = "Traditional book & standard manuscript serif",
        cssStack = "'Times New Roman', Times, Georgia, serif",
        docxFontName = "Times New Roman"
    ),
    MODERN_SANS(
        displayName = "Modern Sans",
        subtitle = "Clean sans-serif for guides & non-fiction",
        cssStack = "'Helvetica Neue', Helvetica, Arial, sans-serif",
        docxFontName = "Calibri"
    ),
    MANUSCRIPT_MONO(
        displayName = "Manuscript Mono",
        subtitle = "Courier style for classic publisher submissions",
        cssStack = "'Courier New', Courier, monospace",
        docxFontName = "Courier New"
    )
}

@Serializable
enum class BookTextAlignment(val label: String, val cssValue: String, val docxValue: String) {
    JUSTIFIED("Justified", "justify", "both"),
    LEFT("Left", "left", "left"),
    CENTER("Center", "center", "center"),
    RIGHT("Right", "right", "right")
}

@Serializable
enum class PublishingPreset(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val trimSummary: String,
    val recommendedExport: ExportFormat
) {
    KINDLE_KDP_EBOOK(
        displayName = "Kindle / KDP E-Book",
        shortLabel = "Kindle KDP",
        description = "Reflowable EPUB 3 built for Amazon KDP, Kindle Paperwhite & Kindle App.",
        trimSummary = "Reflowable E-Book",
        recommendedExport = ExportFormat.EPUB
    ),
    KDP_PRINT_6X9(
        displayName = "KDP Print 6\" × 9\"",
        shortLabel = "KDP 6×9",
        description = "Industry-standard Amazon KDP trade paperback with gutter margins & justified serif body.",
        trimSummary = "6.0 × 9.0 in",
        recommendedExport = ExportFormat.PRINT_PDF
    ),
    KDP_PRINT_5X8(
        displayName = "KDP Novel 5\" × 8\"",
        shortLabel = "KDP 5×8",
        description = "Compact fiction paperback trim with classic book indentation & running headers.",
        trimSummary = "5.0 × 8.0 in",
        recommendedExport = ExportFormat.PRINT_PDF
    ),
    KDP_PRINT_5_5X8_5(
        displayName = "KDP Digest 5.5\" × 8.5\"",
        shortLabel = "KDP 5.5×8.5",
        description = "Popular memoir & non-fiction paperback format with balanced print margins.",
        trimSummary = "5.5 × 8.5 in",
        recommendedExport = ExportFormat.PRINT_PDF
    ),
    STANDARD_MANUSCRIPT(
        displayName = "Standard Print Manuscript",
        shortLabel = "Manuscript",
        description = "Traditional publishing format: 8.5\" × 11\", 1\" margins, 12pt Times, double-spaced, ragged right.",
        trimSummary = "8.5 × 11.0 in",
        recommendedExport = ExportFormat.FORMATTED_DOCX
    ),
    STANDARD_EBOOK_A5(
        displayName = "Universal E-Book / A5",
        shortLabel = "Universal / A5",
        description = "Clean EPUB 3 & international A5 print format for Apple Books, Kobo & Google Play Books.",
        trimSummary = "5.83 × 8.27 in (A5)",
        recommendedExport = ExportFormat.EPUB
    );

    fun defaultSettings(): FormatSettings = when (this) {
        KINDLE_KDP_EBOOK -> FormatSettings(
            preset = this,
            pageWidthInches = 5.5f,
            pageHeightInches = 8.5f,
            marginTopInches = 0.65f,
            marginBottomInches = 0.65f,
            marginInnerInches = 0.60f,
            marginOuterInches = 0.60f,
            mirrorMargins = false,
            fontFamily = BookFontFamily.BOOK_SERIF,
            fontSizePt = 11f,
            lineSpacing = 1.45f,
            textAlignment = BookTextAlignment.JUSTIFIED,
            firstLineIndentInches = 0.30f,
            paragraphSpacingPt = 0f,
            noIndentFirstParagraph = true,
            chapterDropLines = 3,
            includeTitlePage = true,
            includeCopyrightPage = true,
            includeTableOfContents = true,
            showRunningHeaders = false,
            showPageNumbers = false,
            useSmartTypography = true,
            useDropCaps = true,
            sceneBreakSymbol = "* * *"
        )
        KDP_PRINT_6X9 -> FormatSettings(
            preset = this,
            pageWidthInches = 6.0f,
            pageHeightInches = 9.0f,
            marginTopInches = 0.75f,
            marginBottomInches = 0.75f,
            marginInnerInches = 0.80f,
            marginOuterInches = 0.55f,
            mirrorMargins = true,
            fontFamily = BookFontFamily.BOOK_SERIF,
            fontSizePt = 11f,
            lineSpacing = 1.38f,
            textAlignment = BookTextAlignment.JUSTIFIED,
            firstLineIndentInches = 0.30f,
            paragraphSpacingPt = 0f,
            noIndentFirstParagraph = true,
            chapterDropLines = 4,
            includeTitlePage = true,
            includeCopyrightPage = true,
            includeTableOfContents = true,
            showRunningHeaders = true,
            showPageNumbers = true,
            useSmartTypography = true,
            useDropCaps = true,
            sceneBreakSymbol = "* * *"
        )
        KDP_PRINT_5X8 -> FormatSettings(
            preset = this,
            pageWidthInches = 5.0f,
            pageHeightInches = 8.0f,
            marginTopInches = 0.65f,
            marginBottomInches = 0.65f,
            marginInnerInches = 0.75f,
            marginOuterInches = 0.50f,
            mirrorMargins = true,
            fontFamily = BookFontFamily.BOOK_SERIF,
            fontSizePt = 10.5f,
            lineSpacing = 1.34f,
            textAlignment = BookTextAlignment.JUSTIFIED,
            firstLineIndentInches = 0.25f,
            paragraphSpacingPt = 0f,
            noIndentFirstParagraph = true,
            chapterDropLines = 3,
            includeTitlePage = true,
            includeCopyrightPage = true,
            includeTableOfContents = true,
            showRunningHeaders = true,
            showPageNumbers = true,
            useSmartTypography = true,
            useDropCaps = true,
            sceneBreakSymbol = "* * *"
        )
        KDP_PRINT_5_5X8_5 -> FormatSettings(
            preset = this,
            pageWidthInches = 5.5f,
            pageHeightInches = 8.5f,
            marginTopInches = 0.70f,
            marginBottomInches = 0.70f,
            marginInnerInches = 0.75f,
            marginOuterInches = 0.50f,
            mirrorMargins = true,
            fontFamily = BookFontFamily.BOOK_SERIF,
            fontSizePt = 11f,
            lineSpacing = 1.40f,
            textAlignment = BookTextAlignment.JUSTIFIED,
            firstLineIndentInches = 0.28f,
            paragraphSpacingPt = 0f,
            noIndentFirstParagraph = true,
            chapterDropLines = 3,
            includeTitlePage = true,
            includeCopyrightPage = true,
            includeTableOfContents = true,
            showRunningHeaders = true,
            showPageNumbers = true,
            useSmartTypography = true,
            useDropCaps = false,
            sceneBreakSymbol = "* * *"
        )
        STANDARD_MANUSCRIPT -> FormatSettings(
            preset = this,
            pageWidthInches = 8.5f,
            pageHeightInches = 11.0f,
            marginTopInches = 1.0f,
            marginBottomInches = 1.0f,
            marginInnerInches = 1.0f,
            marginOuterInches = 1.0f,
            mirrorMargins = false,
            fontFamily = BookFontFamily.CLASSIC_TIMES,
            fontSizePt = 12f,
            lineSpacing = 2.0f,
            textAlignment = BookTextAlignment.LEFT,
            firstLineIndentInches = 0.50f,
            paragraphSpacingPt = 0f,
            noIndentFirstParagraph = false,
            chapterDropLines = 5,
            includeTitlePage = true,
            includeCopyrightPage = false,
            includeTableOfContents = false,
            showRunningHeaders = true,
            showPageNumbers = true,
            useSmartTypography = true,
            useDropCaps = false,
            sceneBreakSymbol = "#"
        )
        STANDARD_EBOOK_A5 -> FormatSettings(
            preset = this,
            pageWidthInches = 5.83f,
            pageHeightInches = 8.27f,
            marginTopInches = 0.70f,
            marginBottomInches = 0.70f,
            marginInnerInches = 0.72f,
            marginOuterInches = 0.55f,
            mirrorMargins = true,
            fontFamily = BookFontFamily.BOOK_SERIF,
            fontSizePt = 11f,
            lineSpacing = 1.40f,
            textAlignment = BookTextAlignment.JUSTIFIED,
            firstLineIndentInches = 0.30f,
            paragraphSpacingPt = 0f,
            noIndentFirstParagraph = true,
            chapterDropLines = 3,
            includeTitlePage = true,
            includeCopyrightPage = true,
            includeTableOfContents = true,
            showRunningHeaders = true,
            showPageNumbers = true,
            useSmartTypography = true,
            useDropCaps = false,
            sceneBreakSymbol = "* * *"
        )
    }
}

@Serializable
enum class ExportFormat(
    val title: String,
    val subtitle: String,
    val extension: String,
    val mimeType: String
) {
    EPUB(
        title = "Kindle / KDP E-Book (.epub)",
        subtitle = "EPUB 3.0 + NCX ready for Amazon KDP, Kindle, Apple Books & Kobo",
        extension = "epub",
        mimeType = "application/epub+zip"
    ),
    PRINT_PDF(
        title = "Print-Ready Book (.pdf)",
        subtitle = "Exact trim size, mirrored gutter margins, justified text, TOC & page numbers",
        extension = "pdf",
        mimeType = "application/pdf"
    ),
    FORMATTED_DOCX(
        title = "Formatted Manuscript (.docx)",
        subtitle = "Editable Word manuscript with publishing margins, font, alignment & chapter breaks",
        extension = "docx",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    )
}

@Serializable
data class BookMetadata(
    val title: String = "Untitled Manuscript",
    val subtitle: String = "",
    val author: String = "Author Name",
    val publisher: String = "Independent Press",
    val isbn: String = "",
    val language: String = "en",
    val copyrightYear: String = "2027",
    val description: String = ""
)

@Serializable
data class ContentBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType = BlockType.PARAGRAPH,
    val text: String
)

@Serializable
data class ManuscriptChapter(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String = "",
    val blocks: List<ContentBlock> = emptyList()
)

@Serializable
data class FormatSettings(
    val preset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9,
    val pageWidthInches: Float = 6.0f,
    val pageHeightInches: Float = 9.0f,
    val marginTopInches: Float = 0.75f,
    val marginBottomInches: Float = 0.75f,
    val marginInnerInches: Float = 0.80f,
    val marginOuterInches: Float = 0.55f,
    val mirrorMargins: Boolean = true,
    val fontFamily: BookFontFamily = BookFontFamily.BOOK_SERIF,
    val fontSizePt: Float = 11f,
    val lineSpacing: Float = 1.38f,
    val textAlignment: BookTextAlignment = BookTextAlignment.JUSTIFIED,
    val firstLineIndentInches: Float = 0.30f,
    val paragraphSpacingPt: Float = 0f,
    val noIndentFirstParagraph: Boolean = true,
    val chapterDropLines: Int = 4,
    val includeTitlePage: Boolean = true,
    val includeCopyrightPage: Boolean = true,
    val includeTableOfContents: Boolean = true,
    val showRunningHeaders: Boolean = true,
    val showPageNumbers: Boolean = true,
    val useSmartTypography: Boolean = true,
    val useDropCaps: Boolean = true,
    val sceneBreakSymbol: String = "* * *"
)

@Serializable
data class ManuscriptProject(
    val id: String = UUID.randomUUID().toString(),
    val sourceFileName: String = "Manuscript.docx",
    val sourceFormat: SourceFormat = SourceFormat.DOCX,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val metadata: BookMetadata = BookMetadata(),
    val chapters: List<ManuscriptChapter> = emptyList(),
    val formatSettings: FormatSettings = PublishingPreset.KDP_PRINT_6X9.defaultSettings(),
    val fixedIssueCount: Int = 0,
    val ignoredIssueKeys: Set<String> = emptySet()
)

enum class IssueCategory(val label: String) {
    TYPO("Spelling & Typos"),
    SPACING("Spacing"),
    PUNCTUATION("Typography & Quotes"),
    GRAMMAR("Capitalization & Grammar"),
    REPEATED("Repeated Words")
}

enum class IssueSeverity {
    HIGH,
    MEDIUM,
    LOW
}

data class ProofreadIssue(
    val id: String,
    val stableKey: String,
    val chapterId: String,
    val chapterTitle: String,
    val chapterIndex: Int,
    val blockId: String,
    val blockIndex: Int,
    val startIndex: Int,
    val endIndex: Int,
    val originalText: String,
    val replacementText: String,
    val category: IssueCategory,
    val severity: IssueSeverity,
    val title: String,
    val explanation: String,
    val contextBefore: String,
    val contextAfter: String,
    val ruleId: String
)

data class ManuscriptAnalysis(
    val wordCount: Int = 0,
    val characterCount: Int = 0,
    val sentenceCount: Int = 0,
    val paragraphCount: Int = 0,
    val chapterCount: Int = 0,
    val estimatedReadingMinutes: Int = 0,
    val estimatedPrintPages: Int = 0,
    val averageSentenceWords: Float = 0f,
    val fleschReadingEase: Float = 0f,
    val gradeLevel: Float = 0f,
    val readinessScore: Int = 100,
    val issues: List<ProofreadIssue> = emptyList(),
    val categoryCounts: Map<IssueCategory, Int> = emptyMap(),
    val styleNotes: List<String> = emptyList()
)

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val assetName: String,
    val releaseUrl: String
)

data class ReleaseLogEntry(
    val version: String,
    val date: String,
    val highlights: List<String>
)

data class ExportedArtifact(
    val format: ExportFormat,
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val pageCountEstimate: Int
)

enum class AppThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Matches your device appearance"),
    LIGHT("Light", "Crisp white monochrome surfaces"),
    DARK("Dark", "Deep obsidian dark surfaces")
}

enum class KindlePaperTheme(val label: String) {
    PAPERWHITE("Paperwhite"),
    SEPIA("Sepia"),
    NIGHT("Night")
}

data class AppSettingsSnapshot(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultImportPreset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9,
    val autoFixOnImport: Boolean = true,
    val defaultShowMarginGuides: Boolean = true,
    val defaultKindlePaper: KindlePaperTheme = KindlePaperTheme.PAPERWHITE,
    val defaultAuthorName: String = "",
    val defaultPublisher: String = ""
)

data class StorageStats(
    val manuscriptCount: Int = 0,
    val manuscriptBytes: Long = 0L,
    val cacheFileCount: Int = 0,
    val cacheBytes: Long = 0L
)
