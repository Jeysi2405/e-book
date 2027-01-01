package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.ManuscriptProject
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Generates a valid, ready-to-print OOXML Word manuscript (.docx) with exact
 * publishing page dimensions, mirrored/standard margins, font family & size,
 * alignment, line spacing, paragraph indents, running header, and page numbers.
 */
object DocxExportEngine {

    fun exportToBytes(project: ManuscriptProject): ByteArray {
        val baos = ByteArrayOutputStream()
        exportToStream(project, baos)
        return baos.toByteArray()
    }

    fun exportToStream(project: ManuscriptProject, outputStream: OutputStream) {
        ZipOutputStream(outputStream).use { zos ->
            writeUtf8(zos, "[Content_Types].xml", buildContentTypesXml())
            writeUtf8(zos, "_rels/.rels", buildRootRelsXml())
            writeUtf8(zos, "docProps/core.xml", buildCorePropsXml(project))
            writeUtf8(zos, "word/_rels/document.xml.rels", buildDocumentRelsXml())
            writeUtf8(zos, "word/settings.xml", buildSettingsXml(project))
            writeUtf8(zos, "word/styles.xml", buildStylesXml(project))
            writeUtf8(zos, "word/header1.xml", buildHeaderXml(project))
            writeUtf8(zos, "word/footer1.xml", buildFooterXml(project))
            writeUtf8(zos, "word/document.xml", buildDocumentXml(project))
        }
    }

    private fun writeUtf8(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.trimStart().toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun inchesToTwips(inches: Float): Int = (inches * 1440f).roundToInt().coerceAtLeast(0)
    private fun ptToTwips(pt: Float): Int = (pt * 20f).roundToInt().coerceAtLeast(0)
    private fun ptToHalfPt(pt: Float): Int = (pt * 2f).roundToInt().coerceAtLeast(12)

    private fun buildContentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
          <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
          <Default Extension="xml" ContentType="application/xml"/>
          <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
          <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
          <Override PartName="/word/settings.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml"/>
          <Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>
          <Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>
          <Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
        </Types>
    """.trimIndent()

    private fun buildRootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildDocumentRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
          <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
          <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings" Target="settings.xml"/>
          <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>
          <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildCorePropsXml(project: ManuscriptProject): String {
        val m = project.metadata
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties"
                               xmlns:dc="http://purl.org/dc/elements/1.1/">
              <dc:title>${EpubExportEngine.xmlEscape(m.title)}</dc:title>
              <dc:creator>${EpubExportEngine.xmlEscape(m.author)}</dc:creator>
              <dc:description>${EpubExportEngine.xmlEscape(m.description)}</dc:description>
            </cp:coreProperties>
        """.trimIndent()
    }

    private fun buildSettingsXml(project: ManuscriptProject): String {
        val mirrorTag = if (project.formatSettings.mirrorMargins) "<w:mirrorMargins/>" else ""
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:settings xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              $mirrorTag
              <w:widowControl/>
            </w:settings>
        """.trimIndent()
    }

    private fun buildStylesXml(project: ManuscriptProject): String {
        val cfg = project.formatSettings
        val font = EpubExportEngine.xmlEscape(cfg.fontFamily.docxFontName)
        val halfPt = ptToHalfPt(cfg.fontSizePt)
        val heading1HalfPt = ptToHalfPt(cfg.fontSizePt + 5f)
        val heading2HalfPt = ptToHalfPt(cfg.fontSizePt + 2f)
        val lineVal = (cfg.lineSpacing * 240f).roundToInt().coerceAtLeast(240)
        val afterGap = ptToTwips(cfg.paragraphSpacingPt)
        val indentTwips = inchesToTwips(cfg.firstLineIndentInches)

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:docDefaults>
                <w:rPrDefault>
                  <w:rPr>
                    <w:rFonts w:ascii="$font" w:hAnsi="$font" w:cs="$font"/>
                    <w:sz w:val="$halfPt"/>
                    <w:szCs w:val="$halfPt"/>
                  </w:rPr>
                </w:rPrDefault>
              </w:docDefaults>
              <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                <w:name w:val="Normal"/>
                <w:pPr>
                  <w:widowControl/>
                  <w:spacing w:after="$afterGap" w:line="$lineVal" w:lineRule="auto"/>
                  <w:ind w:firstLine="$indentTwips"/>
                  <w:jc w:val="${cfg.textAlignment.docxValue}"/>
                </w:pPr>
                <w:rPr>
                  <w:rFonts w:ascii="$font" w:hAnsi="$font" w:cs="$font"/>
                  <w:sz w:val="$halfPt"/>
                  <w:szCs w:val="$halfPt"/>
                </w:rPr>
              </w:style>
              <w:style w:type="paragraph" w:styleId="Heading1">
                <w:name w:val="heading 1"/>
                <w:basedOn w:val="Normal"/>
                <w:pPr>
                  <w:keepNext/>
                  <w:spacing w:before="${(cfg.chapterDropLines * 240).coerceAtLeast(240)}" w:after="240" w:line="280" w:lineRule="auto"/>
                  <w:ind w:firstLine="0"/>
                  <w:jc w:val="center"/>
                </w:pPr>
                <w:rPr>
                  <w:b/>
                  <w:sz w:val="$heading1HalfPt"/>
                  <w:szCs w:val="$heading1HalfPt"/>
                </w:rPr>
              </w:style>
              <w:style w:type="paragraph" w:styleId="Heading2">
                <w:name w:val="heading 2"/>
                <w:basedOn w:val="Normal"/>
                <w:pPr>
                  <w:keepNext/>
                  <w:spacing w:before="240" w:after="120" w:line="260" w:lineRule="auto"/>
                  <w:ind w:firstLine="0"/>
                  <w:jc w:val="left"/>
                </w:pPr>
                <w:rPr>
                  <w:b/>
                  <w:sz w:val="$heading2HalfPt"/>
                  <w:szCs w:val="$heading2HalfPt"/>
                </w:rPr>
              </w:style>
              <w:style w:type="paragraph" w:styleId="Quote">
                <w:name w:val="Quote"/>
                <w:basedOn w:val="Normal"/>
                <w:pPr>
                  <w:spacing w:before="140" w:after="140" w:line="$lineVal" w:lineRule="auto"/>
                  <w:ind w:left="540" w:right="540" w:firstLine="0"/>
                  <w:jc w:val="${cfg.textAlignment.docxValue}"/>
                </w:pPr>
                <w:rPr>
                  <w:i/>
                </w:rPr>
              </w:style>
            </w:styles>
        """.trimIndent()
    }

    private fun buildHeaderXml(project: ManuscriptProject): String {
        val cfg = project.formatSettings
        val font = EpubExportEngine.xmlEscape(cfg.fontFamily.docxFontName)
        val headerText = if (cfg.showRunningHeaders) {
            "${project.metadata.author.uppercase()}  /  ${project.metadata.title.uppercase()}"
        } else ""
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:hdr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:p>
                <w:pPr>
                  <w:ind w:firstLine="0"/>
                  <w:jc w:val="center"/>
                </w:pPr>
                <w:r>
                  <w:rPr>
                    <w:rFonts w:ascii="$font" w:hAnsi="$font"/>
                    <w:color w:val="666666"/>
                    <w:sz w:val="18"/>
                  </w:rPr>
                  <w:t xml:space="preserve">${EpubExportEngine.xmlEscape(headerText)}</w:t>
                </w:r>
              </w:p>
            </w:hdr>
        """.trimIndent()
    }

    private fun buildFooterXml(project: ManuscriptProject): String {
        val cfg = project.formatSettings
        val font = EpubExportEngine.xmlEscape(cfg.fontFamily.docxFontName)
        val pageField = if (cfg.showPageNumbers) {
            """
                <w:r><w:fldChar w:fldCharType="begin"/></w:r>
                <w:r><w:instrText xml:space="preserve"> PAGE </w:instrText></w:r>
                <w:r><w:fldChar w:fldCharType="separate"/></w:r>
                <w:r>
                  <w:rPr>
                    <w:rFonts w:ascii="$font" w:hAnsi="$font"/>
                    <w:sz w:val="19"/>
                  </w:rPr>
                  <w:t>1</w:t>
                </w:r>
                <w:r><w:fldChar w:fldCharType="end"/></w:r>
            """.trimIndent()
        } else ""

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:p>
                <w:pPr>
                  <w:ind w:firstLine="0"/>
                  <w:jc w:val="center"/>
                </w:pPr>
                $pageField
              </w:p>
            </w:ftr>
        """.trimIndent()
    }

    private fun buildDocumentXml(project: ManuscriptProject): String {
        val cfg = project.formatSettings
        val m = project.metadata
        val sb = StringBuilder()
        var needsPageBreak = false

        fun appendParagraph(
            text: String,
            styleId: String? = null,
            align: String? = null,
            firstLineIndent: Int? = null,
            spaceBefore: Int? = null,
            spaceAfter: Int? = null,
            bold: Boolean = false,
            italic: Boolean = false,
            halfPtSize: Int? = null,
            pageBreakBefore: Boolean = false
        ) {
            sb.append("    <w:p>\n")
            sb.append("      <w:pPr>\n")
            if (styleId != null) sb.append("        <w:pStyle w:val=\"$styleId\"/>\n")
            if (pageBreakBefore) sb.append("        <w:pageBreakBefore/>\n")
            if (spaceBefore != null || spaceAfter != null) {
                val b = spaceBefore?.let { " w:before=\"$it\"" }.orEmpty()
                val a = spaceAfter?.let { " w:after=\"$it\"" }.orEmpty()
                sb.append("        <w:spacing$b$a/>\n")
            }
            if (firstLineIndent != null) {
                sb.append("        <w:ind w:firstLine=\"$firstLineIndent\"/>\n")
            }
            if (align != null) {
                sb.append("        <w:jc w:val=\"$align\"/>\n")
            }
            sb.append("      </w:pPr>\n")
            sb.append("      <w:r>\n")
            if (bold || italic || halfPtSize != null) {
                sb.append("        <w:rPr>")
                if (bold) sb.append("<w:b/>")
                if (italic) sb.append("<w:i/>")
                if (halfPtSize != null) sb.append("<w:sz w:val=\"$halfPtSize\"/><w:szCs w:val=\"$halfPtSize\"/>")
                sb.append("</w:rPr>\n")
            }
            sb.append("        <w:t xml:space=\"preserve\">${EpubExportEngine.xmlEscape(text)}</w:t>\n")
            sb.append("      </w:r>\n")
            sb.append("    </w:p>\n")
        }

        // Title Page
        if (cfg.includeTitlePage) {
            appendParagraph(
                text = m.title,
                align = "center",
                firstLineIndent = 0,
                spaceBefore = 2800,
                spaceAfter = 240,
                bold = true,
                halfPtSize = ptToHalfPt(cfg.fontSizePt + 10f)
            )
            if (m.subtitle.isNotBlank()) {
                appendParagraph(
                    text = m.subtitle,
                    align = "center",
                    firstLineIndent = 0,
                    spaceAfter = 600,
                    italic = true,
                    halfPtSize = ptToHalfPt(cfg.fontSizePt + 2f)
                )
            }
            appendParagraph(
                text = m.author,
                align = "center",
                firstLineIndent = 0,
                spaceBefore = 1000,
                spaceAfter = 200,
                halfPtSize = ptToHalfPt(cfg.fontSizePt + 3f)
            )
            if (m.publisher.isNotBlank()) {
                appendParagraph(
                    text = m.publisher,
                    align = "center",
                    firstLineIndent = 0,
                    spaceBefore = 1800,
                    halfPtSize = ptToHalfPt(cfg.fontSizePt - 1f)
                )
            }
            needsPageBreak = true
        }

        // Copyright Page
        if (cfg.includeCopyrightPage) {
            appendParagraph(
                text = m.title,
                align = "left",
                firstLineIndent = 0,
                spaceBefore = 3200,
                spaceAfter = 140,
                bold = true,
                halfPtSize = ptToHalfPt(cfg.fontSizePt - 1f),
                pageBreakBefore = needsPageBreak
            )
            appendParagraph(
                text = "Copyright © ${m.copyrightYear.ifBlank { "2027" }} by ${m.author}",
                align = "left",
                firstLineIndent = 0,
                spaceAfter = 140,
                halfPtSize = ptToHalfPt(cfg.fontSizePt - 1.5f)
            )
            appendParagraph(
                text = "All rights reserved. No part of this publication may be reproduced without written permission.",
                align = "left",
                firstLineIndent = 0,
                spaceAfter = 140,
                halfPtSize = ptToHalfPt(cfg.fontSizePt - 1.5f)
            )
            if (m.isbn.isNotBlank()) {
                appendParagraph(
                    text = "ISBN: ${m.isbn}",
                    align = "left",
                    firstLineIndent = 0,
                    spaceAfter = 140,
                    halfPtSize = ptToHalfPt(cfg.fontSizePt - 1.5f)
                )
            }
            needsPageBreak = true
        }

        // Table of Contents outline
        if (cfg.includeTableOfContents) {
            appendParagraph(
                text = "Table of Contents",
                styleId = "Heading1",
                pageBreakBefore = needsPageBreak
            )
            project.chapters.forEachIndexed { idx, ch ->
                appendParagraph(
                    text = "${idx + 1}.  ${ch.title}",
                    align = "left",
                    firstLineIndent = 0,
                    spaceAfter = 120
                )
            }
            needsPageBreak = true
        }

        // Manuscript Chapters
        project.chapters.forEachIndexed { chapterIdx, chapter ->
            appendParagraph(
                text = chapter.title,
                styleId = "Heading1",
                pageBreakBefore = needsPageBreak || chapterIdx > 0
            )
            if (chapter.subtitle.isNotBlank()) {
                appendParagraph(
                    text = chapter.subtitle,
                    align = "center",
                    firstLineIndent = 0,
                    spaceAfter = 320,
                    italic = true
                )
            }

            var nextIsOpening = true
            for (block in chapter.blocks) {
                when (block.type) {
                    BlockType.PARAGRAPH -> {
                        val trimmed = block.text.trim()
                        if (trimmed.isEmpty()) continue
                        val indentOverride = if (nextIsOpening && cfg.noIndentFirstParagraph) 0 else null
                        appendParagraph(
                            text = trimmed,
                            styleId = "Normal",
                            firstLineIndent = indentOverride
                        )
                        nextIsOpening = false
                    }
                    BlockType.SUBHEADING -> {
                        appendParagraph(
                            text = block.text.trim(),
                            styleId = "Heading2"
                        )
                        nextIsOpening = true
                    }
                    BlockType.BLOCKQUOTE -> {
                        appendParagraph(
                            text = block.text.trim(),
                            styleId = "Quote"
                        )
                        nextIsOpening = false
                    }
                    BlockType.SCENE_BREAK -> {
                        appendParagraph(
                            text = cfg.sceneBreakSymbol.ifBlank { "* * *" },
                            align = "center",
                            firstLineIndent = 0,
                            spaceBefore = 220,
                            spaceAfter = 220
                        )
                        nextIsOpening = true
                    }
                    BlockType.LIST_ITEM -> {
                        appendParagraph(
                            text = "•  ${block.text.trim()}",
                            align = "left",
                            firstLineIndent = 0,
                            spaceAfter = 80
                        )
                    }
                }
            }
            needsPageBreak = true
        }

        val pgW = inchesToTwips(cfg.pageWidthInches)
        val pgH = inchesToTwips(cfg.pageHeightInches)
        val mTop = inchesToTwips(cfg.marginTopInches)
        val mBot = inchesToTwips(cfg.marginBottomInches)
        val mLeft = inchesToTwips(cfg.marginInnerInches)
        val mRight = inchesToTwips(cfg.marginOuterInches)

        val headerRef = if (cfg.showRunningHeaders) {
            "<w:headerReference w:type=\"default\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" r:id=\"rId3\"/>"
        } else ""
        val footerRef = if (cfg.showPageNumbers) {
            "<w:footerReference w:type=\"default\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" r:id=\"rId4\"/>"
        } else ""

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
                        xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <w:body>
            $sb
                <w:sectPr>
                  $headerRef
                  $footerRef
                  <w:pgSz w:w="$pgW" w:h="$pgH"/>
                  <w:pgMar w:top="$mTop" w:right="$mRight" w:bottom="$mBot" w:left="$mLeft" w:header="432" w:footer="432" w:gutter="0"/>
                  <w:titlePg/>
                </w:sectPr>
              </w:body>
            </w:document>
        """.trimIndent()
    }
}
