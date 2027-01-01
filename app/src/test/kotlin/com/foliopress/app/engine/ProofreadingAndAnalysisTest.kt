package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.ManuscriptChapter
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProofreadingAndAnalysisTest {

    @Test
    fun sampleManuscript_detectsMultipleErrorCategoriesAndFixesCleanly() {
        val sample = SampleManuscriptFactory.createSample(PublishingPreset.KDP_PRINT_6X9)
        val initialAnalysis = ManuscriptAnalyzer.analyze(sample)

        assertTrue("Expected typos detected", (initialAnalysis.categoryCounts[IssueCategory.TYPO] ?: 0) >= 8)
        assertTrue("Expected repeated words detected", (initialAnalysis.categoryCounts[IssueCategory.REPEATED] ?: 0) >= 2)
        assertTrue("Expected spacing issues detected", (initialAnalysis.categoryCounts[IssueCategory.SPACING] ?: 0) >= 3)
        assertTrue("Expected grammar/caps issues detected", (initialAnalysis.categoryCounts[IssueCategory.GRAMMAR] ?: 0) >= 4)
        assertTrue("Expected typography issues detected", (initialAnalysis.categoryCounts[IssueCategory.PUNCTUATION] ?: 0) >= 4)

        val (fixedProject, fixedCount) = ProofreadingEngine.fixAllIssues(sample)
        assertTrue("Expected substantial fixes applied", fixedCount >= 20)

        val finalAnalysis = ManuscriptAnalyzer.analyze(fixedProject)
        assertEquals("Expected zero remaining issues after auto-fix", 0, finalAnalysis.issues.size)
        assertTrue(
            "Expected readiness score to improve (${initialAnalysis.readinessScore} -> ${finalAnalysis.readinessScore})",
            finalAnalysis.readinessScore > initialAnalysis.readinessScore
        )

        val allText = fixedProject.chapters.flatMap { it.blocks }.joinToString("\n") { it.text }
        assertTrue("Typo 'teh' should be corrected", !allText.contains(" teh "))
        assertTrue("Typo 'manusript' should be corrected", allText.contains("manuscript"))
        assertTrue("Repeated word 'the the' should be removed", !allText.contains("the the"))
        assertTrue("Double hyphen should become em-dash", allText.contains("—"))
        assertTrue("Curly quotes should be applied", allText.contains("“") && allText.contains("”"))
        assertTrue("Article 'a oil' should become 'an oil'", allText.contains("an oil lamp"))
        assertTrue("Article 'A honest' should become 'An honest'", allText.contains("An honest sailor"))
        assertTrue("Double cap 'THe' should become 'The'", allText.contains("The gears"))
    }

    @Test
    fun articleExceptions_doNotTriggerFalsePositives() {
        val project = ManuscriptProject(
            chapters = listOf(
                ManuscriptChapter(
                    title = "Chapter 1",
                    blocks = listOf(
                        ContentBlock(
                            type = BlockType.PARAGRAPH,
                            text = "She attended a university for an hour and met a European author with an honest smile."
                        )
                    )
                )
            ),
            formatSettings = PublishingPreset.KDP_PRINT_6X9.defaultSettings()
        )
        val issues = ProofreadingEngine.scanManuscript(project)
        assertTrue("Valid a/an exceptions should produce zero issues, got: $issues", issues.isEmpty())
    }

    @Test
    fun ignoreIssue_persistsAcrossRescans() {
        val sample = SampleManuscriptFactory.createSample()
        val firstIssue = ProofreadingEngine.scanManuscript(sample).first()
        val afterIgnore = ProofreadingEngine.ignoreIssue(sample, firstIssue)
        val remainingKeys = ProofreadingEngine.scanManuscript(afterIgnore).map { it.stableKey }
        assertTrue("Ignored issue key should not reappear", firstIssue.stableKey !in remainingKeys)
    }

    @Test
    fun analyzer_flagsTightGutterForKdp() {
        val sample = SampleManuscriptFactory.createSample().let {
            it.copy(formatSettings = it.formatSettings.copy(marginInnerInches = 0.25f))
        }
        val analysis = ManuscriptAnalyzer.analyze(sample)
        assertTrue(
            "Expected KDP gutter guidance note",
            analysis.styleNotes.any { it.contains("gutter", ignoreCase = true) }
        )
    }
}
