package com.foliopress.app.ui

import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.IssueSeverity
import com.foliopress.app.domain.ProofreadIssue
import org.junit.Assert.assertEquals
import org.junit.Test

class ProofreadFormattingTest {

    @Test
    fun shortCategoryLabelCoversAllCategories() {
        assertEquals("Spelling", shortCategoryLabel(IssueCategory.TYPO))
        assertEquals("Spacing", shortCategoryLabel(IssueCategory.SPACING))
        assertEquals("Typography", shortCategoryLabel(IssueCategory.PUNCTUATION))
        assertEquals("Grammar", shortCategoryLabel(IssueCategory.GRAMMAR))
        assertEquals("Repeated", shortCategoryLabel(IssueCategory.REPEATED))
    }

    @Test
    fun readabilityDescriptorClassifiesFleschBands() {
        assertEquals("Very easy", readabilityDescriptor(84f))
        assertEquals("Clear", readabilityDescriptor(70f))
        assertEquals("Standard", readabilityDescriptor(56f))
        assertEquals("Dense", readabilityDescriptor(38f))
        assertEquals("Academic", readabilityDescriptor(22f))
    }

    @Test
    fun formatVisibleDiffTextShowsMiddleDotsForSpacingAndBlankTokens() {
        assertEquals("··", formatVisibleDiffText("  ", isSpacingIssue = true))
        assertEquals("·,", formatVisibleDiffText(" ,", isSpacingIssue = true))
        assertEquals("·", formatVisibleDiffText(" ", isSpacingIssue = false))
        assertEquals("an apple", formatVisibleDiffText("an apple", isSpacingIssue = false))
        assertEquals("", formatVisibleDiffText("", isSpacingIssue = false))
    }

    @Test
    fun countAffectedChaptersDeduplicatesByChapterId() {
        val sample = listOf(
            sampleIssue("1", "ch-1"),
            sampleIssue("2", "ch-1"),
            sampleIssue("3", "ch-2")
        )
        assertEquals(2, countAffectedChapters(sample))
        assertEquals(0, countAffectedChapters(emptyList()))
    }

    private fun sampleIssue(id: String, chapterId: String) = ProofreadIssue(
        id = id,
        stableKey = id,
        chapterId = chapterId,
        chapterTitle = "Chapter",
        chapterIndex = 0,
        blockId = "b1",
        blockIndex = 0,
        startIndex = 0,
        endIndex = 3,
        originalText = "teh",
        replacementText = "the",
        category = IssueCategory.TYPO,
        severity = IssueSeverity.HIGH,
        title = "Spelling",
        explanation = "Common typo",
        contextBefore = "",
        contextAfter = "",
        ruleId = "typo"
    )
}
