package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.FormatSettings
import com.foliopress.app.domain.ManuscriptProject
import kotlin.math.ceil

/**
 * Pure Kotlin typographic pagination engine shared by both the live book preview
 * and the native print-ready PDF exporter. Computes exact line breaks, mirrored
 * margins, chapter starts, running headers, and TOC page numbers.
 */
object BookPaginationEngine {

    enum class PageKind {
        TITLE,
        COPYRIGHT,
        TOC,
        CHAPTER_OPEN,
        BODY
    }

    enum class LineStyle {
        BODY,
        BOOK_TITLE,
        BOOK_SUBTITLE,
        BOOK_AUTHOR,
        BOOK_PUBLISHER,
        COPYRIGHT,
        CHAPTER_TITLE,
        CHAPTER_SUBTITLE,
        CHAPTER_RULE,
        SUBHEADING,
        BLOCKQUOTE,
        SCENE_BREAK,
        LIST_ITEM,
        TOC_ENTRY
    }

    data class TypesetLine(
        val text: String,
        val style: LineStyle,
        val xOffsetPt: Float = 0f,
        val yBaselinePt: Float,
        val fontSizePt: Float,
        val alignment: BookTextAlignment = BookTextAlignment.LEFT,
        val justifyLine: Boolean = false,
        val isBold: Boolean = false,
        val isItalic: Boolean = false,
        val rightColumnText: String? = null
    )

    data class TypesetPage(
        val pageNumber: Int, // 1-based physical page index
        val displayPageNumber: Int?, // null on front-matter / title pages
        val kind: PageKind,
        val chapterTitle: String,
        val runningHeader: String?,
        val pageWidthPt: Float,
        val pageHeightPt: Float,
        val leftMarginPt: Float,
        val rightMarginPt: Float,
        val topMarginPt: Float,
        val bottomMarginPt: Float,
        val lines: List<TypesetLine>
    )

    /**
     * Text measurement callback so the engine works identically on pure JVM tests
     * (analytical font width approximation) and Android Canvas/PdfDocument (exact Paint.measureText).
     */
    fun interface TextMeasurer {
        fun measureWidth(text: String, fontSizePt: Float, isBold: Boolean, isItalic: Boolean): Float
    }

    val fallbackMeasurer = TextMeasurer { text, fontSizePt, isBold, _ ->
        val factor = if (isBold) 0.55f else 0.51f
        text.length * fontSizePt * factor
    }

    fun paginate(
        project: ManuscriptProject,
        measurer: TextMeasurer = fallbackMeasurer
    ): List<TypesetPage> {
        val cfg = project.formatSettings
        val pageW = (cfg.pageWidthInches * 72f).coerceIn(288f, 720f)
        val pageH = (cfg.pageHeightInches * 72f).coerceIn(432f, 936f)
        val topM = (cfg.marginTopInches * 72f).coerceIn(24f, pageH * 0.25f)
        val botM = (cfg.marginBottomInches * 72f).coerceIn(24f, pageH * 0.25f)
        val innerM = (cfg.marginInnerInches * 72f).coerceIn(24f, pageW * 0.30f)
        val outerM = (cfg.marginOuterInches * 72f).coerceIn(24f, pageW * 0.30f)

        fun marginsForPage(physicalPageNum: Int): Pair<Float, Float> {
            return if (!cfg.mirrorMargins) {
                innerM to outerM
            } else if (physicalPageNum % 2 == 1) {
                // Odd (recto / right-hand) page: inner gutter on left
                innerM to outerM
            } else {
                // Even (verso / left-hand) page: inner gutter on right
                outerM to innerM
            }
        }

        // Compute how many front-matter pages precede chapters
        val titlePages = if (cfg.includeTitlePage) 1 else 0
        val copyrightPages = if (cfg.includeCopyrightPage) 1 else 0
        val tocPageCount = if (cfg.includeTableOfContents) {
            val contentH = pageH - topM - botM - 90f
            val entriesPerPage = (contentH / (cfg.fontSizePt * 1.85f)).toInt().coerceAtLeast(10)
            ceil(project.chapters.size.toDouble() / entriesPerPage).toInt().coerceAtLeast(1)
        } else 0
        val frontMatterTotal = titlePages + copyrightPages + tocPageCount

        // First lay out all chapters so we know exact start page numbers for the TOC
        val chapterPages = mutableListOf<TypesetPage>()
        val chapterStartNumbers = mutableListOf<Int>()
        var nextPhysicalPage = frontMatterTotal + 1
        var nextBodyPageNumber = 1

        val bodyFontSize = cfg.fontSizePt
        val lineLeading = bodyFontSize * cfg.lineSpacing
        val paraGapPt = cfg.paragraphSpacingPt
        val indentPt = cfg.firstLineIndentInches * 72f

        for (chapter in project.chapters) {
            chapterStartNumbers.add(nextBodyPageNumber)
            var isFirstPageOfChapter = true
            var currentLines = mutableListOf<TypesetLine>()
            var (curLeft, curRight) = marginsForPage(nextPhysicalPage)
            var textWidth = (pageW - curLeft - curRight).coerceAtLeast(120f)
            var cursorY = topM + bodyFontSize

            fun commitPage() {
                val kind = if (isFirstPageOfChapter) PageKind.CHAPTER_OPEN else PageKind.BODY
                val header = if (cfg.showRunningHeaders && !isFirstPageOfChapter) {
                    if (nextPhysicalPage % 2 == 0) project.metadata.title else chapter.title
                } else null
                chapterPages.add(
                    TypesetPage(
                        pageNumber = nextPhysicalPage,
                        displayPageNumber = if (cfg.showPageNumbers) nextBodyPageNumber else null,
                        kind = kind,
                        chapterTitle = chapter.title,
                        runningHeader = header,
                        pageWidthPt = pageW,
                        pageHeightPt = pageH,
                        leftMarginPt = curLeft,
                        rightMarginPt = curRight,
                        topMarginPt = topM,
                        bottomMarginPt = botM,
                        lines = currentLines.toList()
                    )
                )
                nextPhysicalPage++
                nextBodyPageNumber++
                isFirstPageOfChapter = false
                currentLines = mutableListOf()
                val nextMargins = marginsForPage(nextPhysicalPage)
                curLeft = nextMargins.first
                curRight = nextMargins.second
                textWidth = (pageW - curLeft - curRight).coerceAtLeast(120f)
                cursorY = topM + bodyFontSize
            }

            fun ensureSpace(neededPt: Float) {
                val maxY = pageH - botM - (if (cfg.showPageNumbers) 14f else 0f)
                if (cursorY + neededPt > maxY && currentLines.isNotEmpty()) {
                    commitPage()
                }
            }

            // Chapter top drop
            cursorY += cfg.chapterDropLines * lineLeading * 0.72f

            // Chapter title
            val chTitleSize = bodyFontSize + 5.5f
            val chTitleLines = wrapText(chapter.title, textWidth, chTitleSize, isBold = true, isItalic = false, measurer = measurer)
            for (lineText in chTitleLines) {
                ensureSpace(chTitleSize * 1.25f)
                currentLines.add(
                    TypesetLine(
                        text = lineText,
                        style = LineStyle.CHAPTER_TITLE,
                        yBaselinePt = cursorY,
                        fontSizePt = chTitleSize,
                        alignment = BookTextAlignment.CENTER,
                        isBold = true
                    )
                )
                cursorY += chTitleSize * 1.28f
            }

            if (chapter.subtitle.isNotBlank()) {
                val subSize = bodyFontSize - 0.5f
                val subLines = wrapText(chapter.subtitle, textWidth * 0.85f, subSize, isBold = false, isItalic = true, measurer = measurer)
                for (lineText in subLines) {
                    ensureSpace(subSize * 1.3f)
                    currentLines.add(
                        TypesetLine(
                            text = lineText,
                            style = LineStyle.CHAPTER_SUBTITLE,
                            yBaselinePt = cursorY,
                            fontSizePt = subSize,
                            alignment = BookTextAlignment.CENTER,
                            isItalic = true
                        )
                    )
                    cursorY += subSize * 1.35f
                }
            }

            // Ornamental rule below chapter title
            cursorY += 4f
            currentLines.add(
                TypesetLine(
                    text = "",
                    style = LineStyle.CHAPTER_RULE,
                    yBaselinePt = cursorY,
                    fontSizePt = bodyFontSize,
                    alignment = BookTextAlignment.CENTER
                )
            )
            cursorY += lineLeading * 1.15f

            var nextIsOpeningPara = true

            for (block in chapter.blocks) {
                when (block.type) {
                    BlockType.PARAGRAPH -> {
                        val text = block.text.trim()
                        if (text.isEmpty()) continue
                        val firstIndent = if (nextIsOpeningPara && cfg.noIndentFirstParagraph) 0f else indentPt
                        val wrapped = wrapParagraphWithIndent(
                            text = text,
                            firstLineWidth = (textWidth - firstIndent).coerceAtLeast(80f),
                            otherLineWidth = textWidth,
                            fontSizePt = bodyFontSize,
                            isBold = false,
                            isItalic = false,
                            measurer = measurer
                        )
                        wrapped.forEachIndexed { idx, lineText ->
                            ensureSpace(lineLeading)
                            val isLast = idx == wrapped.lastIndex
                            val shouldJustify = cfg.textAlignment == BookTextAlignment.JUSTIFIED && !isLast && lineText.contains(' ')
                            currentLines.add(
                                TypesetLine(
                                    text = lineText,
                                    style = LineStyle.BODY,
                                    xOffsetPt = if (idx == 0) firstIndent else 0f,
                                    yBaselinePt = cursorY,
                                    fontSizePt = bodyFontSize,
                                    alignment = if (shouldJustify) BookTextAlignment.JUSTIFIED else cfg.textAlignment,
                                    justifyLine = shouldJustify
                                )
                            )
                            cursorY += lineLeading
                        }
                        cursorY += paraGapPt
                        nextIsOpeningPara = false
                    }
                    BlockType.SUBHEADING -> {
                        val subSize = bodyFontSize + 2f
                        cursorY += lineLeading * 0.55f
                        val wrapped = wrapText(block.text.trim(), textWidth, subSize, isBold = true, isItalic = false, measurer = measurer)
                        ensureSpace(wrapped.size * subSize * 1.3f + lineLeading)
                        for (lineText in wrapped) {
                            currentLines.add(
                                TypesetLine(
                                    text = lineText,
                                    style = LineStyle.SUBHEADING,
                                    yBaselinePt = cursorY,
                                    fontSizePt = subSize,
                                    alignment = BookTextAlignment.LEFT,
                                    isBold = true
                                )
                            )
                            cursorY += subSize * 1.35f
                        }
                        cursorY += lineLeading * 0.25f
                        nextIsOpeningPara = true
                    }
                    BlockType.BLOCKQUOTE -> {
                        val quoteIndent = 24f
                        val quoteWidth = (textWidth - quoteIndent * 1.6f).coerceAtLeast(80f)
                        val quoteSize = (bodyFontSize - 0.5f).coerceAtLeast(8.5f)
                        val quoteLeading = quoteSize * cfg.lineSpacing
                        cursorY += lineLeading * 0.35f
                        val wrapped = wrapText(block.text.trim(), quoteWidth, quoteSize, isBold = false, isItalic = true, measurer = measurer)
                        wrapped.forEachIndexed { idx, lineText ->
                            ensureSpace(quoteLeading)
                            val isLast = idx == wrapped.lastIndex
                            val shouldJustify = cfg.textAlignment == BookTextAlignment.JUSTIFIED && !isLast && lineText.contains(' ')
                            currentLines.add(
                                TypesetLine(
                                    text = lineText,
                                    style = LineStyle.BLOCKQUOTE,
                                    xOffsetPt = quoteIndent,
                                    yBaselinePt = cursorY,
                                    fontSizePt = quoteSize,
                                    alignment = if (shouldJustify) BookTextAlignment.JUSTIFIED else cfg.textAlignment,
                                    justifyLine = shouldJustify,
                                    isItalic = true
                                )
                            )
                            cursorY += quoteLeading
                        }
                        cursorY += lineLeading * 0.45f
                        nextIsOpeningPara = false
                    }
                    BlockType.SCENE_BREAK -> {
                        cursorY += lineLeading * 0.45f
                        ensureSpace(lineLeading)
                        currentLines.add(
                            TypesetLine(
                                text = cfg.sceneBreakSymbol.ifBlank { "* * *" },
                                style = LineStyle.SCENE_BREAK,
                                yBaselinePt = cursorY,
                                fontSizePt = bodyFontSize,
                                alignment = BookTextAlignment.CENTER
                            )
                        )
                        cursorY += lineLeading * 1.15f
                        nextIsOpeningPara = true
                    }
                    BlockType.LIST_ITEM -> {
                        val bulletIndent = 16f
                        val wrapped = wrapText("•  ${block.text.trim()}", (textWidth - bulletIndent).coerceAtLeast(80f), bodyFontSize, isBold = false, isItalic = false, measurer = measurer)
                        for (lineText in wrapped) {
                            ensureSpace(lineLeading)
                            currentLines.add(
                                TypesetLine(
                                    text = lineText,
                                    style = LineStyle.LIST_ITEM,
                                    xOffsetPt = bulletIndent,
                                    yBaselinePt = cursorY,
                                    fontSizePt = bodyFontSize,
                                    alignment = BookTextAlignment.LEFT
                                )
                            )
                            cursorY += lineLeading
                        }
                        cursorY += lineLeading * 0.2f
                    }
                }
            }

            if (currentLines.isNotEmpty()) {
                commitPage()
            }
        }

        // Now assemble front matter pages with exact TOC page numbers
        val allPages = mutableListOf<TypesetPage>()
        var fmPageNum = 1

        if (cfg.includeTitlePage) {
            val (lM, rM) = marginsForPage(fmPageNum)
            val usableW = (pageW - lM - rM).coerceAtLeast(120f)
            val lines = mutableListOf<TypesetLine>()
            var y = pageH * 0.30f
            val titleSize = (bodyFontSize + 11f).coerceAtMost(26f)
            for (tLine in wrapText(project.metadata.title, usableW, titleSize, isBold = true, isItalic = false, measurer = measurer)) {
                lines.add(TypesetLine(tLine, LineStyle.BOOK_TITLE, yBaselinePt = y, fontSizePt = titleSize, alignment = BookTextAlignment.CENTER, isBold = true))
                y += titleSize * 1.3f
            }
            if (project.metadata.subtitle.isNotBlank()) {
                y += 10f
                val subSize = bodyFontSize + 1.5f
                for (sLine in wrapText(project.metadata.subtitle, usableW * 0.88f, subSize, isBold = false, isItalic = true, measurer = measurer)) {
                    lines.add(TypesetLine(sLine, LineStyle.BOOK_SUBTITLE, yBaselinePt = y, fontSizePt = subSize, alignment = BookTextAlignment.CENTER, isItalic = true))
                    y += subSize * 1.4f
                }
            }
            y = (y + 56f).coerceAtMost(pageH * 0.68f)
            lines.add(TypesetLine(project.metadata.author.uppercase(), LineStyle.BOOK_AUTHOR, yBaselinePt = y, fontSizePt = bodyFontSize + 2f, alignment = BookTextAlignment.CENTER))
            if (project.metadata.publisher.isNotBlank()) {
                lines.add(TypesetLine(project.metadata.publisher, LineStyle.BOOK_PUBLISHER, yBaselinePt = pageH - botM - 18f, fontSizePt = bodyFontSize - 1f, alignment = BookTextAlignment.CENTER))
            }
            allPages.add(
                TypesetPage(
                    pageNumber = fmPageNum++,
                    displayPageNumber = null,
                    kind = PageKind.TITLE,
                    chapterTitle = "Title Page",
                    runningHeader = null,
                    pageWidthPt = pageW,
                    pageHeightPt = pageH,
                    leftMarginPt = lM,
                    rightMarginPt = rM,
                    topMarginPt = topM,
                    bottomMarginPt = botM,
                    lines = lines
                )
            )
        }

        if (cfg.includeCopyrightPage) {
            val (lM, rM) = marginsForPage(fmPageNum)
            val usableW = (pageW - lM - rM).coerceAtLeast(120f)
            val smallPt = (bodyFontSize - 1.5f).coerceAtLeast(8.5f)
            val smallLead = smallPt * 1.5f
            val lines = mutableListOf<TypesetLine>()
            var y = pageH * 0.56f
            val copyrightParas = buildList {
                add(project.metadata.title)
                add("Copyright © ${project.metadata.copyrightYear.ifBlank { "2027" }} by ${project.metadata.author}")
                add("All rights reserved. No part of this book may be reproduced in any manner without written permission from the publisher or author.")
                if (project.metadata.publisher.isNotBlank()) add("Published by ${project.metadata.publisher}")
                if (project.metadata.isbn.isNotBlank()) add("ISBN: ${project.metadata.isbn}")
                add("Typeset with FolioPress Studio.")
            }
            copyrightParas.forEachIndexed { idx, para ->
                for (l in wrapText(para, usableW, smallPt, isBold = idx == 0, isItalic = false, measurer = measurer)) {
                    lines.add(TypesetLine(l, LineStyle.COPYRIGHT, yBaselinePt = y, fontSizePt = smallPt, alignment = BookTextAlignment.LEFT, isBold = idx == 0))
                    y += smallLead
                }
                y += smallLead * 0.5f
            }
            allPages.add(
                TypesetPage(
                    pageNumber = fmPageNum++,
                    displayPageNumber = null,
                    kind = PageKind.COPYRIGHT,
                    chapterTitle = "Copyright",
                    runningHeader = null,
                    pageWidthPt = pageW,
                    pageHeightPt = pageH,
                    leftMarginPt = lM,
                    rightMarginPt = rM,
                    topMarginPt = topM,
                    bottomMarginPt = botM,
                    lines = lines
                )
            )
        }

        if (cfg.includeTableOfContents) {
            val entriesPerPage = ((pageH - topM - botM - 90f) / (bodyFontSize * 1.85f)).toInt().coerceAtLeast(10)
            val chunks = project.chapters.indices.chunked(entriesPerPage)
            chunks.forEachIndexed { chunkIdx, chapterIndices ->
                val (lM, rM) = marginsForPage(fmPageNum)
                val lines = mutableListOf<TypesetLine>()
                var y = topM + bodyFontSize * 2.8f
                if (chunkIdx == 0) {
                    val headingSize = bodyFontSize + 4.5f
                    lines.add(TypesetLine("Contents", LineStyle.CHAPTER_TITLE, yBaselinePt = y, fontSizePt = headingSize, alignment = BookTextAlignment.CENTER, isBold = true))
                    y += headingSize * 1.1f
                    lines.add(TypesetLine("", LineStyle.CHAPTER_RULE, yBaselinePt = y, fontSizePt = bodyFontSize, alignment = BookTextAlignment.CENTER))
                    y += bodyFontSize * 2.0f
                }
                for (chIdx in chapterIndices) {
                    val ch = project.chapters[chIdx]
                    val startNum = chapterStartNumbers.getOrElse(chIdx) { 1 }
                    lines.add(
                        TypesetLine(
                            text = ch.title,
                            style = LineStyle.TOC_ENTRY,
                            yBaselinePt = y,
                            fontSizePt = bodyFontSize,
                            alignment = BookTextAlignment.LEFT,
                            rightColumnText = startNum.toString()
                        )
                    )
                    y += bodyFontSize * 1.85f
                }
                allPages.add(
                    TypesetPage(
                        pageNumber = fmPageNum++,
                        displayPageNumber = null,
                        kind = PageKind.TOC,
                        chapterTitle = "Contents",
                        runningHeader = null,
                        pageWidthPt = pageW,
                        pageHeightPt = pageH,
                        leftMarginPt = lM,
                        rightMarginPt = rM,
                        topMarginPt = topM,
                        bottomMarginPt = botM,
                        lines = lines
                    )
                )
            }
        }

        allPages.addAll(chapterPages)
        return allPages
    }

    internal fun wrapText(
        text: String,
        maxWidthPt: Float,
        fontSizePt: Float,
        isBold: Boolean,
        isItalic: Boolean,
        measurer: TextMeasurer
    ): List<String> = wrapParagraphWithIndent(text, maxWidthPt, maxWidthPt, fontSizePt, isBold, isItalic, measurer)

    private fun wrapParagraphWithIndent(
        text: String,
        firstLineWidth: Float,
        otherLineWidth: Float,
        fontSizePt: Float,
        isBold: Boolean,
        isItalic: Boolean,
        measurer: TextMeasurer
    ): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()

        val result = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            val limit = if (result.isEmpty()) firstLineWidth else otherLineWidth
            val candidate = if (currentLine.isEmpty()) word else "${currentLine} $word"
            val width = measurer.measureWidth(candidate, fontSizePt, isBold, isItalic)
            if (width <= limit || currentLine.isEmpty()) {
                currentLine = StringBuilder(candidate)
            } else {
                result.add(currentLine.toString())
                currentLine = StringBuilder(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            result.add(currentLine.toString())
        }
        return result
    }
}
