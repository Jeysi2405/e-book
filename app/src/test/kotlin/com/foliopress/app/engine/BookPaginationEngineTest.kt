package com.foliopress.app.engine

import com.foliopress.app.domain.PublishingPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookPaginationEngineTest {

    @Test
    fun kdpPrint6x9_paginatesFrontMatterTocAndMirroredMargins() {
        val project = SampleManuscriptFactory.createSample(PublishingPreset.KDP_PRINT_6X9)
        val pages = BookPaginationEngine.paginate(project)

        assertTrue("Expected at least 6 pages (Title, Copyright, TOC, 3 chapters)", pages.size >= 6)
        assertEquals(BookPaginationEngine.PageKind.TITLE, pages[0].kind)
        assertEquals(BookPaginationEngine.PageKind.COPYRIGHT, pages[1].kind)
        assertEquals(BookPaginationEngine.PageKind.TOC, pages[2].kind)

        // Front matter has no body page numbers
        assertNull(pages[0].displayPageNumber)
        assertNull(pages[1].displayPageNumber)
        assertNull(pages[2].displayPageNumber)

        // First chapter page starts body numbering at 1 and suppresses running header
        val firstChapterPage = pages[3]
        assertEquals(BookPaginationEngine.PageKind.CHAPTER_OPEN, firstChapterPage.kind)
        assertEquals(1, firstChapterPage.displayPageNumber)
        assertNull("Running header must be suppressed on chapter start page", firstChapterPage.runningHeader)

        // Mirrored margins swap left/right on odd vs even physical pages
        val oddPage = pages.first { it.pageNumber % 2 == 1 }
        val evenPage = pages.first { it.pageNumber % 2 == 0 }
        assertTrue("Odd page should have wider inner gutter on left", oddPage.leftMarginPt > oddPage.rightMarginPt)
        assertTrue("Even page should have wider inner gutter on right", evenPage.rightMarginPt > evenPage.leftMarginPt)

        // TOC entries point to exact chapter page numbers
        val tocEntries = pages[2].lines.filter { it.style == BookPaginationEngine.LineStyle.TOC_ENTRY }
        assertEquals(3, tocEntries.size)
        assertEquals("1", tocEntries[0].rightColumnText)
    }

    @Test
    fun standardManuscript_usesUsLetterAndUniformOneInchMargins() {
        val project = SampleManuscriptFactory.createSample(PublishingPreset.STANDARD_MANUSCRIPT)
        val pages = BookPaginationEngine.paginate(project)

        assertTrue(pages.isNotEmpty())
        val p = pages.first()
        assertEquals(612f, p.pageWidthPt, 0.5f)
        assertEquals(792f, p.pageHeightPt, 0.5f)
        assertEquals(72f, p.leftMarginPt, 0.5f)
        assertEquals(72f, p.rightMarginPt, 0.5f)
        assertEquals(72f, p.topMarginPt, 0.5f)
        assertEquals(72f, p.bottomMarginPt, 0.5f)
    }
}
