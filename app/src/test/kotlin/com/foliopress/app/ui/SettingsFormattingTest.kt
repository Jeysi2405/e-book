package com.foliopress.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsFormattingTest {

    @Test
    fun formatAuthorPublisherSummaryHandlesEmptySingleAndBothValues() {
        assertEquals("Not set", formatAuthorPublisherSummary("", "   "))
        assertEquals("Jane Austen", formatAuthorPublisherSummary(" Jane Austen ", ""))
        assertEquals("Independent Press", formatAuthorPublisherSummary("", "Independent Press"))
        assertEquals("Jane Austen · Independent Press", formatAuthorPublisherSummary("Jane Austen", "Independent Press"))
    }

    @Test
    fun formatManuscriptCountLabelHandlesSingularAndPlural() {
        assertEquals("0 manuscripts", formatManuscriptCountLabel(0))
        assertEquals("1 manuscript", formatManuscriptCountLabel(1))
        assertEquals("5 manuscripts", formatManuscriptCountLabel(5))
    }

    @Test
    fun calculateLibraryStorageShareHandlesZeroAndProportionalSplit() {
        assertEquals(0f, calculateLibraryStorageShare(0L, 0L), 0.0001f)
        assertEquals(1f, calculateLibraryStorageShare(4096L, 0L), 0.0001f)
        assertEquals(0f, calculateLibraryStorageShare(0L, 4096L), 0.0001f)
        assertEquals(0.75f, calculateLibraryStorageShare(300L, 100L), 0.0001f)
    }

    @Test
    fun formatByteCountFormatsZeroBytesKilobytesAndMegabytes() {
        assertEquals("0 B", formatByteCount(0L))
        assertEquals("0 B", formatByteCount(-12L))
        assertEquals("500 B", formatByteCount(500L))
        assertEquals("1.5 KB", formatByteCount(1536L))
        assertEquals("2.50 MB", formatByteCount(2_621_440L))
    }
}
