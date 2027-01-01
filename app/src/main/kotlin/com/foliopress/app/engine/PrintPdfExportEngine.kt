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

    /**
     * Returns an Android Paint-backed TextMeasurer matching PDF rendering 1:1.
     * Falls back cleanly to analytical measurement in pure JVM unit tests.
     */
    fun createTextMeasurer(fontFamily: BookFontFamily): BookPaginationEngine.TextMeasurer {
        val baseTypeface = resolveTypeface(fontFamily)
        val probePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12f
            typeface = baseTypeface
        }
        if (probePaint.measureText("M") <= 0f) {
            return BookPaginationEngine.fallbackMeasurer
        }
        val variants = buildTypefaceVariants(baseTypeface)
        val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        return BookPaginationEngine.TextMeasurer { text, fontSizePt, isBold, isItalic ->
            measurePaint.textSize = fontSizePt
            measurePaint.typeface = variants.resolve(isBold, isItalic)
            measurePaint.measureText(text)
        }
    }

    fun exportToStream(project: ManuscriptProject, outputStream: OutputStream): Int {
        val fontFamily = project.formatSettings.fontFamily
        val measurer = createTextMeasurer(fontFamily)
        val pages = BookPaginationEngine.paginate(project, measurer)
        val pdf = PdfDocument()

        try {
            val baseTypeface = resolveTypeface(fontFamily)
            val variants = buildTypefaceVariants(baseTypeface)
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

                drawTypesetPage(
                    canvas = canvas,
                    page = page,
                    scale = 1f,
                    variants = variants,
                    textPaint = textPaint,
                    mutedPaint = mutedPaint,
                    rulePaint = rulePaint
                )

                pdf.finishPage(pdfPage)
            }

            pdf.writeTo(outputStream)
            return pages.size
        } finally {
            pdf.close()
        }
    }

    internal data class TypefaceVariants(
        val normal: Typeface,
        val bold: Typeface,
        val italic: Typeface,
        val boldItalic: Typeface
    ) {
        fun resolve(isBold: Boolean, isItalic: Boolean): Typeface = when {
            isBold && isItalic -> boldItalic
            isBold -> bold
            isItalic -> italic
            else -> normal
        }
    }

    internal fun buildTypefaceVariants(base: Typeface): TypefaceVariants = TypefaceVariants(
        normal = Typeface.create(base, Typeface.NORMAL),
        bold = Typeface.create(base, Typeface.BOLD),
        italic = Typeface.create(base, Typeface.ITALIC),
        boldItalic = Typeface.create(base, Typeface.BOLD_ITALIC)
    )

    internal fun resolveTypeface(family: BookFontFamily): Typeface = when (family) {
        BookFontFamily.BOOK_SERIF, BookFontFamily.CLASSIC_TIMES -> Typeface.SERIF
        BookFontFamily.MODERN_SANS -> Typeface.SANS_SERIF
        BookFontFamily.MANUSCRIPT_MONO -> Typeface.MONOSPACE
    }

    /**
     * Shared native canvas renderer used by both PrintPdfExportEngine (scale = 1f)
     * and the live PrintBookPageCanvas preview so preview and PDF output stay 1:1.
     */
    internal fun drawTypesetPage(
        canvas: Canvas,
        page: BookPaginationEngine.TypesetPage,
        scale: Float,
        variants: TypefaceVariants,
        textPaint: Paint,
        mutedPaint: Paint,
        rulePaint: Paint
    ) {
        val textLeft = page.leftMarginPt * scale
        val textRight = (page.pageWidthPt - page.rightMarginPt) * scale
        val usableWidth = (textRight - textLeft).coerceAtLeast(40f * scale)
        rulePaint.strokeWidth = (0.75f * scale).coerceAtLeast(0.75f)

        // Running header (ellipsized so long titles never bleed into margins)
        page.runningHeader?.takeIf { it.isNotBlank() }?.let { header ->
            mutedPaint.textSize = 8.5f * scale
            mutedPaint.typeface = variants.italic
            val fitted = ellipsizeToWidth(header, usableWidth, mutedPaint)
            val headerW = mutedPaint.measureText(fitted)
            val headerX = textLeft + (usableWidth - headerW) / 2f
            val headerY = (page.topMarginPt * 0.62f * scale).coerceAtLeast(14f * scale)
            canvas.drawText(fitted, headerX, headerY, mutedPaint)
        }

        // Body & structural lines
        for (line in page.lines) {
            val yPx = line.yBaselinePt * scale

            if (line.style == BookPaginationEngine.LineStyle.CHAPTER_RULE) {
                val ruleWidth = usableWidth * 0.28f
                val startX = textLeft + (usableWidth - ruleWidth) / 2f
                canvas.drawLine(startX, yPx, startX + ruleWidth, yPx, rulePaint)
                continue
            }

            textPaint.textSize = line.fontSizePt * scale
            textPaint.typeface = variants.resolve(line.isBold, line.isItalic)
            textPaint.color = when (line.style) {
                BookPaginationEngine.LineStyle.CHAPTER_SUBTITLE,
                BookPaginationEngine.LineStyle.BOOK_PUBLISHER -> Color.rgb(95, 95, 95)
                else -> Color.rgb(24, 24, 24)
            }

            // TOC entry with dot leaders & right-aligned page number
            if (line.style == BookPaginationEngine.LineStyle.TOC_ENTRY && line.rightColumnText != null) {
                drawTocLine(canvas, line, yPx, scale, textLeft, textRight, textPaint, mutedPaint)
                continue
            }

            // Blockquote vertical accent bar
            if (line.style == BookPaginationEngine.LineStyle.BLOCKQUOTE) {
                val barX = textLeft + (line.xOffsetPt - 9f) * scale
                canvas.drawLine(
                    barX,
                    yPx - line.fontSizePt * 0.9f * scale,
                    barX,
                    yPx + 2.5f * scale,
                    rulePaint
                )
            }

            val lineStartX = textLeft + line.xOffsetPt * scale
            val rightInsetPx = if (line.style == BookPaginationEngine.LineStyle.BLOCKQUOTE) {
                line.xOffsetPt * 0.6f * scale
            } else {
                0f
            }
            val lineAvailW = (textRight - rightInsetPx - lineStartX).coerceAtLeast(30f * scale)

            if (line.justifyLine) {
                drawJustifiedLine(canvas, line.text, lineStartX, yPx, lineAvailW, textPaint)
            } else {
                val measuredW = textPaint.measureText(line.text)
                val drawX = when (line.alignment) {
                    BookTextAlignment.CENTER -> textLeft + (usableWidth - measuredW) / 2f
                    BookTextAlignment.RIGHT -> textRight - rightInsetPx - measuredW
                    BookTextAlignment.LEFT, BookTextAlignment.JUSTIFIED -> lineStartX
                }
                canvas.drawText(line.text, drawX, yPx, textPaint)
            }
        }

        // Page number footer
        page.displayPageNumber?.let { num ->
            mutedPaint.textSize = 9.2f * scale
            mutedPaint.typeface = variants.normal
            val label = num.toString()
            val numW = mutedPaint.measureText(label)
            val numX = textLeft + (usableWidth - numW) / 2f
            val numY = (page.pageHeightPt - (page.bottomMarginPt * 0.48f).coerceAtLeast(16f)) * scale
            canvas.drawText(label, numX, numY, mutedPaint)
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
        baselineY: Float,
        scale: Float,
        textLeft: Float,
        textRight: Float,
        textPaint: Paint,
        mutedPaint: Paint
    ) {
        val pageStr = line.rightColumnText.orEmpty()
        val pageW = textPaint.measureText(pageStr)
        val maxTitleW = (textRight - textLeft - pageW - 14f * scale).coerceAtLeast(24f * scale)
        val fittedTitle = ellipsizeToWidth(line.text, maxTitleW, textPaint)

        canvas.drawText(fittedTitle, textLeft, baselineY, textPaint)
        canvas.drawText(pageStr, textRight - pageW, baselineY, textPaint)

        val titleEnd = textLeft + textPaint.measureText(fittedTitle) + 8f * scale
        val dotsEnd = textRight - pageW - 8f * scale
        if (dotsEnd > titleEnd + 10f * scale) {
            mutedPaint.textSize = line.fontSizePt * 0.85f * scale
            val dotStep = 6f * scale
            var x = titleEnd
            while (x < dotsEnd) {
                canvas.drawText(".", x, baselineY, mutedPaint)
                x += dotStep
            }
        }
    }

    private fun ellipsizeToWidth(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + ellipsis
    }
}
