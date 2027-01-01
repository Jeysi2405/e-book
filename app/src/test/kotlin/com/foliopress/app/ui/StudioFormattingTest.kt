package com.foliopress.app.ui

import com.foliopress.app.domain.BookMetadata
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.ManuscriptChapter
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioFormattingTest {

    @Test
    fun formatCompactWordCount_formatsRangesCleanly() {
        assertEquals("0", formatCompactWordCount(-10))
        assertEquals("0", formatCompactWordCount(0))
        assertEquals("842", formatCompactWordCount(842))
        assertEquals("1.3k", formatCompactWordCount(1260))
        assertEquals("9.9k", formatCompactWordCount(9940))
        assertEquals("12k", formatCompactWordCount(12480))
        assertEquals("1.2M", formatCompactWordCount(1_200_000))
    }

    @Test
    fun formatRelativeUpdatedDate_handlesRecencyAndFallbackDates() {
        val now = 1_800_000_000_000L
        assertEquals("Recently", formatRelativeUpdatedDate(0L, now))
        assertEquals("Just now", formatRelativeUpdatedDate(now - 20_000L, now))
        assertEquals("15m ago", formatRelativeUpdatedDate(now - 15 * 60_000L, now))
        assertEquals("4h ago", formatRelativeUpdatedDate(now - 4 * 3_600_000L, now))
        assertEquals("Yesterday", formatRelativeUpdatedDate(now - 30 * 3_600_000L, now))
        assertEquals("5d ago", formatRelativeUpdatedDate(now - 5 * 86_400_000L, now))
        val older = formatRelativeUpdatedDate(now - 20 * 86_400_000L, now)
        assertTrue("Expected formatted month/day date, got: $older", older.matches(Regex("[A-Z][a-z]{2} \\d{1,2}")))
    }

    @Test
    fun countProjectWords_countsAcrossChaptersAndBlocks() {
        val project = ManuscriptProject(
            chapters = listOf(
                ManuscriptChapter(
                    title = "One",
                    blocks = listOf(
                        ContentBlock(text = "Hello   world\tfrom FolioPress"),
                        ContentBlock(text = "   ")
                    )
                ),
                ManuscriptChapter(
                    title = "Two",
                    blocks = listOf(
                        ContentBlock(text = "Final line here.")
                    )
                )
            )
        )
        assertEquals(7, countProjectWords(project))
    }

    @Test
    fun filterLibraryProjects_matchesTitleAuthorPresetAndFileName() {
        val p1 = ManuscriptProject(
            sourceFileName = "atlas_draft.docx",
            metadata = BookMetadata(title = "The Clockmaker's Atlas", author = "Elena Vance"),
            formatSettings = PublishingPreset.KDP_PRINT_6X9.defaultSettings()
        )
        val p2 = ManuscriptProject(
            sourceFileName = "field_notes.md",
            metadata = BookMetadata(title = "Coastal Field Notes", author = "Marcus Reid"),
            formatSettings = PublishingPreset.KINDLE_KDP_EBOOK.defaultSettings()
        )
        val all = listOf(p1, p2)

        assertEquals(2, filterLibraryProjects(all, "   ").size)
        assertEquals(listOf(p1), filterLibraryProjects(all, "clockmaker"))
        assertEquals(listOf(p2), filterLibraryProjects(all, "marcus"))
        assertEquals(listOf(p2), filterLibraryProjects(all, "kindle"))
        assertEquals(listOf(p1), filterLibraryProjects(all, "atlas_draft"))
        assertTrue(filterLibraryProjects(all, "nonexistent").isEmpty())
    }

    @Test
    fun bookCoverToneFor_isDeterministicForProjectKeys() {
        val first = bookCoverToneFor("project-abc-123")
        val second = bookCoverToneFor("project-abc-123")
        assertEquals(first, second)
        assertTrue(BookCoverTone.entries.contains(first))
    }
}
