package com.foliopress.app.ui

import com.foliopress.app.domain.ExportFormat
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.engine.BookPaginationEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportFormattingTest {

    @Test
    fun pageKindLabelMapsFrontMatterChapterStartAndBodyPages() {
        assertEquals("Title page", pageKindLabel(BookPaginationEngine.PageKind.TITLE, 1))
        assertEquals("Copyright", pageKindLabel(BookPaginationEngine.PageKind.COPYRIGHT, 2))
        assertEquals("Contents", pageKindLabel(BookPaginationEngine.PageKind.TOC, 3))
        assertEquals("Chapter start", pageKindLabel(BookPaginationEngine.PageKind.CHAPTER_OPEN, 4))
        assertEquals("Page 12", pageKindLabel(BookPaginationEngine.PageKind.BODY, 12))
    }

    @Test
    fun shortFormatRoleReturnsConciseLabels() {
        assertEquals("E-Book", shortFormatRole(ExportFormat.EPUB))
        assertEquals("Print book", shortFormatRole(ExportFormat.PRINT_PDF))
        assertEquals("Word doc", shortFormatRole(ExportFormat.FORMATTED_DOCX))
    }

    @Test
    fun formatExportSpecSummaryHandlesSingularAndPluralPageCounts() {
        assertEquals(
            "KDP 6×9 · 6.0 × 9.0 in · 1 page",
            formatExportSpecSummary(PublishingPreset.KDP_PRINT_6X9, 1)
        )
        assertEquals(
            "Kindle KDP · Reflowable E-Book · 48 pages",
            formatExportSpecSummary(PublishingPreset.KINDLE_KDP_EBOOK, 48)
        )
    }

    @Test
    fun calculateReadingProgressPercentClampsBoundsSafely() {
        assertEquals(0, calculateReadingProgressPercent(0, 0))
        assertEquals(25, calculateReadingProgressPercent(0, 4))
        assertEquals(100, calculateReadingProgressPercent(3, 4))
        assertEquals(100, calculateReadingProgressPercent(99, 4))
        assertEquals(20, calculateReadingProgressPercent(-5, 5))
    }

    @Test
    fun formatBytesFormatsBytesKilobytesAndMegabytes() {
        assertEquals("512 B", formatBytes(512L))
        assertEquals("1.5 KB", formatBytes(1536L))
        assertEquals("2.0 MB", formatBytes(2_097_152L))
    }
}
