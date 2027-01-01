package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.IssueCategory
import com.foliopress.app.domain.IssueSeverity
import com.foliopress.app.domain.ManuscriptAnalysis
import com.foliopress.app.domain.ManuscriptProject
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Analyzes manuscript length, readability, publishing layout geometry (KDP gutter
 * rules, estimated print page count), and proofreading health.
 */
object ManuscriptAnalyzer {

    private val wordRegex = Regex("[A-Za-z0-9'’\\-]+")
    private val sentenceEndRegex = Regex("[.!?]+(?:\\s|$|[”\"')\\]])")
    private val vowelGroupRegex = Regex("[aeiouy]+", RegexOption.IGNORE_CASE)

    fun analyze(project: ManuscriptProject): ManuscriptAnalysis {
        val issues = ProofreadingEngine.scanManuscript(project)
        val categoryCounts = IssueCategory.entries.associateWith { cat ->
            issues.count { it.category == cat }
        }

        var wordCount = 0
        var charCount = 0
        var sentenceCount = 0
        var syllableCount = 0
        var paragraphCount = 0

        for (chapter in project.chapters) {
            for (block in chapter.blocks) {
                if (block.type == BlockType.SCENE_BREAK) continue
                val trimmed = block.text.trim()
                if (trimmed.isEmpty()) continue
                paragraphCount++
                charCount += trimmed.length

                val words = wordRegex.findAll(trimmed).map { it.value }.toList()
                wordCount += words.size
                words.forEach { syllableCount += estimateSyllables(it) }

                val blockSentences = sentenceEndRegex.findAll(trimmed).count()
                sentenceCount += if (blockSentences > 0) blockSentences else 1
            }
        }

        val safeWords = wordCount.coerceAtLeast(1)
        val safeSentences = sentenceCount.coerceAtLeast(1)
        val avgSentenceLen = wordCount.toFloat() / safeSentences.toFloat()
        val syllablesPerWord = syllableCount.toFloat() / safeWords.toFloat()

        val fleschEase = if (wordCount == 0) 0f else {
            (206.835f - 1.015f * avgSentenceLen - 84.6f * syllablesPerWord).coerceIn(0f, 100f)
        }
        val gradeLevel = if (wordCount == 0) 0f else {
            (0.39f * avgSentenceLen + 11.8f * syllablesPerWord - 15.59f).coerceIn(1f, 18f)
        }

        val readingMinutes = if (wordCount == 0) 0 else ceil(wordCount / 250.0).toInt().coerceAtLeast(1)
        val printPages = estimatePrintPageCount(project, wordCount)

        // Publishing readiness score (0..100)
        val weightedPenalty = issues.sumOf { issue ->
            when (issue.severity) {
                IssueSeverity.HIGH -> 5
                IssueSeverity.MEDIUM -> 3
                IssueSeverity.LOW -> 1
            }
        }
        val normalizedPenalty = if (wordCount == 0) 20 else {
            ((weightedPenalty.toFloat() / (wordCount / 40f).coerceAtLeast(1f)) * 12f).roundToInt()
        }
        val metadataPenalty = buildList {
            if (project.metadata.title.isBlank() || project.metadata.title == "Untitled Manuscript") add(6)
            if (project.metadata.author.isBlank() || project.metadata.author == "Author Name") add(5)
        }.sum()

        val readiness = (100 - normalizedPenalty - metadataPenalty).coerceIn(12, 100)

        val notes = buildStyleNotes(project, wordCount, printPages, issues.size)

        return ManuscriptAnalysis(
            wordCount = wordCount,
            characterCount = charCount,
            sentenceCount = sentenceCount,
            paragraphCount = paragraphCount,
            chapterCount = project.chapters.size,
            estimatedReadingMinutes = readingMinutes,
            estimatedPrintPages = printPages,
            averageSentenceWords = avgSentenceLen,
            fleschReadingEase = fleschEase,
            gradeLevel = gradeLevel,
            readinessScore = readiness,
            issues = issues,
            categoryCounts = categoryCounts,
            styleNotes = notes
        )
    }

    /**
     * Estimates physical book pages using the active trim width/height, margins,
     * font size, line spacing, and front matter pages.
     */
    fun estimatePrintPageCount(project: ManuscriptProject, wordCount: Int): Int {
        val cfg = project.formatSettings
        val textWidthIn = (cfg.pageWidthInches - cfg.marginInnerInches - cfg.marginOuterInches).coerceAtLeast(2.0f)
        val textHeightIn = (cfg.pageHeightInches - cfg.marginTopInches - cfg.marginBottomInches).coerceAtLeast(3.0f)

        val charsPerLine = ((textWidthIn * 72f) / (cfg.fontSizePt * 0.52f)).coerceAtLeast(24f)
        val linesPerPage = ((textHeightIn * 72f) / (cfg.fontSizePt * cfg.lineSpacing)).coerceAtLeast(12f)
        val wordsPerPage = ((charsPerLine * linesPerPage) / 6.1f).coerceAtLeast(80f)

        val bodyPages = if (wordCount == 0) 1 else ceil(wordCount / wordsPerPage).toInt().coerceAtLeast(1)
        val chapterOpenOverhead = (project.chapters.size * 0.35f).roundToInt()
        val frontMatter = (if (cfg.includeTitlePage) 1 else 0) +
            (if (cfg.includeCopyrightPage) 1 else 0) +
            (if (cfg.includeTableOfContents) 1 else 0)

        return (frontMatter + bodyPages + chapterOpenOverhead).coerceAtLeast(1)
    }

    private fun buildStyleNotes(
        project: ManuscriptProject,
        wordCount: Int,
        estimatedPages: Int,
        issueCount: Int
    ): List<String> {
        val notes = mutableListOf<String>()
        val cfg = project.formatSettings

        if (issueCount == 0) {
            notes.add("Clean proofread pass: no spelling, spacing, or typography errors remaining.")
        } else {
            notes.add("$issueCount proofreading fixes ready for one-tap cleanup.")
        }

        // KDP gutter recommendation check
        val recommendedGutter = when {
            estimatedPages <= 150 -> 0.375f
            estimatedPages <= 300 -> 0.50f
            estimatedPages <= 500 -> 0.625f
            else -> 0.75f
        }
        if (cfg.marginInnerInches < recommendedGutter) {
            notes.add("Increase inner gutter margin to at least ${String.format(Locale.US, "%.2f", recommendedGutter)}\" for KDP binding.")
        } else {
            notes.add("Margins (${String.format(Locale.US, "%.2f", cfg.marginInnerInches)}\" inner / ${String.format(Locale.US, "%.2f", cfg.marginOuterInches)}\" outer) meet KDP print guidelines.")
        }

        if (project.metadata.author.isBlank() || project.metadata.author == "Author Name") {
            notes.add("Set the author name in Book Metadata before exporting to Kindle/KDP.")
        }
        if (wordCount > 0 && project.chapters.size == 1 && wordCount > 3500) {
            notes.add("Long single chapter detected — consider splitting into chapters in the Manual Editor.")
        }
        return notes
    }

    private fun estimateSyllables(rawWord: String): Int {
        val word = rawWord.lowercase().filter { it.isLetter() }
        if (word.length <= 3) return 1
        val trimmed = if (word.endsWith("e") && !word.endsWith("le")) word.dropLast(1) else word
        val groups = vowelGroupRegex.findAll(trimmed).count()
        return groups.coerceAtLeast(1)
    }
}
