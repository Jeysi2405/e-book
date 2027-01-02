package com.foliopress.app.ui

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.FormatSettings
import com.foliopress.app.domain.ManuscriptChapter
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorFormattingTest {

    @Test
    fun countChapterWordsIgnoresBlankBlocksAndExtraSpaces() {
        val chapter = ManuscriptChapter(
            title = "Chapter One",
            blocks = listOf(
                ContentBlock(type = BlockType.PARAGRAPH, text = "  The press   stood quiet. "),
                ContentBlock(type = BlockType.SCENE_BREAK, text = ""),
                ContentBlock(type = BlockType.BLOCKQUOTE, text = "Ink and paper")
            )
        )
        assertEquals(7, countChapterWords(chapter))
    }

    @Test
    fun formatChapterBadgeNumberZeroPadsSingleDigits() {
        assertEquals("01", formatChapterBadgeNumber(0))
        assertEquals("09", formatChapterBadgeNumber(8))
        assertEquals("12", formatChapterBadgeNumber(11))
    }

    @Test
    fun formatMarginsSummaryFormatsInchesConsistently() {
        val settings = FormatSettings(
            marginInnerInches = 0.80f,
            marginOuterInches = 0.55f,
            firstLineIndentInches = 0.30f
        )
        assertEquals("0.80\" inner · 0.55\" outer · 0.30\" indent", formatMarginsSummary(settings))
    }

    @Test
    fun formatStructureSummaryReturnsMinimalWhenAllDisabled() {
        val full = FormatSettings(
            includeTitlePage = true,
            includeCopyrightPage = true,
            includeTableOfContents = true,
            showPageNumbers = true
        )
        assertEquals("Title · Copyright · TOC · Pages", formatStructureSummary(full))

        val minimal = FormatSettings(
            includeTitlePage = false,
            includeCopyrightPage = false,
            includeTableOfContents = false,
            showPageNumbers = false
        )
        assertEquals("Minimal", formatStructureSummary(minimal))
    }
}
