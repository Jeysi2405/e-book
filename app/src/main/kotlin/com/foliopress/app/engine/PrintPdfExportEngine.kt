package com.foliopress.app.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.foliopress.app.domain.BookFontFamily
import com.foliopress.app.domain.BookTextAlignment
import com.foliopress.app.domain.ManuscriptProject
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * Renders paginated book pages into a print-ready PDF matching exact KDP / standard
 * manuscript trim dimensions, mirrored gutter margins, justified book typography,
 * running headers, ornamental chapter rules, and centered page numbers.
 */
object PrintPdfExportEngine {

    fun exportToStream(project: ManuscriptProject, outputStream: OutputStream): Int {
        val baseTypeface = resolveTypeface(project.formatSettings.fontFamily)

        val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val measurer = BookPaginationEngine.TextMeasurer { text, fontSizePt, isBold, isItalic ->
            measurePaint.textSize = fontSizePt
            measurePaint.typeface = styledTypeface(baseTypeface, isBold, isItalic)
            measurePaint.measureText(text)
        }

        val pages = BookPaginationEngine.paginate(project, measurer)
        val pdf = PdfDocument()

        try {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(24, 24, 24)
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(105, 105, 105)
                typeface = baseTypeface
            }
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(145, 138, 128)
                strokeWidth = 0.75f
            }

            pages.forEach { page ->
                val pageInfo = PdfDocument.PageInfo.Builder(
                    page.pageWidthPt.roundToInt(),
                    page.pageHeightPt.roundToInt(),
                    page.pageNumber
                ).create()

                val pdfPage = pdf.startPage(pageInfo)
                val canvas = pdfPage.canvas
                canvas.drawColor(Color.WHITE)

                val textLeft = page.leftMarginPt
                val textRight = page.pageWidthPt - page.rightMarginPt
                val usableWidth = (textRight - textLeft).coerceAtLeast(80f)

                // Running header
                page.runningHeader?.takeIf { it.isNotBlank() }?.let { header ->
                    mutedPaint.textSize = 8.5f
                    mutedPaint.typeface = styledTypeface(baseTypeface, isBold = false, isItalic = true)
                    val headerW = mutedPaint.measureText(header)
                    val headerX = textLeft + (usableWidth - headerW) / 2f
                    val headerY = (page.topMarginPt * 0.62f).coerceAtLeast(18f)
                    canvas.drawText(header, headerX, headerY, mutedPaint)
                }

                // Body & structural lines
                for (line in page.lines) {
                    if (line.style == BookPaginationEngine.LineStyle.CHAPTER_RULE) {
                        val ruleWidth = usableWidth * 0.28f
                        val startX = textLeft + (usableWidth - ruleWidth) / 2f
                        canvas.drawLine(startX, line.yBaselinePt, startX + ruleWidth, line.yBaselinePt, rulePaint)
                        continue
                    }

                    textPaint.textSize = line.fontSizePt
                    textPaint.typeface = styledTypeface(baseTypeface, line.isBold, line.isItalic)
                    textPaint.color = when (line.style) {
                        BookPaginationEngine.LineStyle.CHAPTER_SUBTITLE,
                        BookPaginationEngine.LineStyle.BOOK_PUBLISHER -> Color.rgb(95, 95, 95)
                        else -> Color.rgb(24, 24, 24)
                    }

                    // TOC entry with dot leaders & right-aligned page number
                    if (line.style == BookPaginationEngine.LineStyle.TOC_ENTRY && line.rightColumnText != null) {
                        drawTocLine(canvas, line, textLeft, textRight, textPaint, mutedPaint)
                        continue
                    }

                    // Blockquote vertical accent bar
                    if (line.style == BookPaginationEngine.LineStyle.BLOCKQUOTE) {
                        val barX = textLeft + line.xOffsetPt - 9f
                        canvas.drawLine(barX, line.yBaselinePt - line.fontSizePt * 0.9f, barX, line.yBaselinePt + 2.5f, rulePaint)
                    }

                    val lineStartX = textLeft + line.xOffsetPt
                    val lineAvailW = (textRight - lineStartX).coerceAtLeast(40f)

                    if (line.justifyLine) {
                        drawJustifiedLine(canvas, line.text, lineStartX, line.yBaselinePt, lineAvailW, textPaint)
                    } else {
                        val measuredW = textPaint.measureText(line.text)
                        val drawX = when (line.alignment) {
                            BookTextAlignment.CENTER -> textLeft + (usableWidth - measuredW) / 2f
                            BookTextAlignment.RIGHT -> textRight - measuredW
                            BookTextAlignment.LEFT, BookTextAlignment.JUSTIFIED -> lineStartX
                        }
                        canvas.drawText(line.text, drawX, line.yBaselinePt, textPaint)
                    }
                }

                // Page number footer
                page.displayPageNumber?.let { num ->
                    mutedPaint.textSize = 9.2f
                    mutedPaint.typeface = baseTypeface
                    val label = num.toString()
                    val numW = mutedPaint.measureText(label)
                    val numX = textLeft + (usableWidth - numW) / 2f
                    val numY = page.pageHeightPt - (page.bottomMarginPt * 0.48f).coerceAtLeast(16f)
                    canvas.drawText(label, numX, numY, mutedPaint)
                }

                pdf.finishPage(pdfPage)
            }

            pdf.writeTo(outputStream)
            return pages.size
        } finally {
            pdf.close()
        }
    }

    private fun drawJustifiedLine(
        canvas: Canvas,
        text: String,
        startX: Float,
        baselineY: Float,
        targetWidth: Float,
        paint: Paint
    ) {
        val words = text.split(' ').filter { it.isNotEmpty() }
        if (words.size <= 1) {
            canvas.drawText(text, startX, baselineY, paint)
            return
        }
        val wordsWidth = words.sumOf { paint.measureText(it).toDouble() }.toFloat()
        val extraSpace = targetWidth - wordsWidth
        val gap = (extraSpace / (words.size - 1)).coerceIn(paint.measureText(" ") * 0.65f, paint.textSize * 2.2f)

        var x = startX
        for (word in words) {
            canvas.drawText(word, x, baselineY, paint)
            x += paint.measureText(word) + gap
        }
    }

    private fun drawTocLine(
        canvas: Canvas,
        line: BookPaginationEngine.TypesetLine,
        textLeft: Float,
        textRight: Float,
        textPaint: Paint,
        mutedPaint: Paint
    ) {
        val pageStr = line.rightColumnText.orEmpty()
        val pageW = textPaint.measureText(pageStr)
        canvas.drawText(line.text, textLeft, line.yBaselinePt, textPaint)
        canvas.drawText(pageStr, textRight - pageW, line.yBaselinePt, textPaint)

        // Subtle dotted leader between chapter title and page number
        val titleEnd = textLeft + textPaint.measureText(line.text) + 8f
        val dotsEnd = textRight - pageW - 8f
        if (dotsEnd > titleEnd + 12f) {
            mutedPaint.textSize = line.fontSizePt * 0.85f
            val dotStep = 6f
            var x = titleEnd
            while (x < dotsEnd) {
                canvas.drawText(".", x, line.yBaselinePt, mutedPaint)
                x += dotStep
            }
        }
    }

    private fun resolveTypeface(family: BookFontFamily): Typeface = when (family) {
        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> Typeface.SERIF
        BookFontFamily.MODERN_SANS -> Typeface.SANS_SERIF
        BookFontFamily.MANUSCRIPT_MONO -> Typeface.MONOSPACE
    }

    private fun styledTypeface(base: Typeface, isBold: Boolean, isItalic: Boolean): Typeface {
        val style = when {
            isBold && isItalic -> Typeface.BOLD_ITALIC
            isBold -> Typeface.BOLD
            isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }
}
