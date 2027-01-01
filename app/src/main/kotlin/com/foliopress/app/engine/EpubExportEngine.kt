package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.ManuscriptProject
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a standards-compliant EPUB 3.0 (+ EPUB 2 NCX fallback) package ready for
 * Amazon KDP / Kindle, Apple Books, Kobo, and Google Play Books.
 */
object EpubExportEngine {

    fun exportToBytes(project: ManuscriptProject): ByteArray {
        val baos = ByteArrayOutputStream()
        exportToStream(project, baos)
        return baos.toByteArray()
    }

    fun exportToStream(project: ManuscriptProject, outputStream: OutputStream) {
        val bookUid = "urn:uuid:${UUID.nameUUIDFromBytes(project.id.toByteArray())}"
        val modifiedIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(project.updatedAtEpochMs))

        val cfg = project.formatSettings

        ZipOutputStream(outputStream).use { zos ->
            // 1. EPUB spec requires uncompressed mimetype as the very first ZIP entry
            val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
            val crc = CRC32().apply { update(mimeBytes) }.value
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimeBytes.size.toLong()
                compressedSize = mimeBytes.size.toLong()
                this.crc = crc
            }
            zos.putNextEntry(mimeEntry)
            zos.write(mimeBytes)
            zos.closeEntry()

            // 2. META-INF/container.xml
            writeUtf8Entry(zos, "META-INF/container.xml", buildContainerXml())

            // 3. CSS Stylesheet reflecting manual typography & layout settings
            writeUtf8Entry(zos, "OEBPS/styles/book.css", buildStylesheet(project))

            // 4. Front matter XHTML files
            if (cfg.includeTitlePage) {
                writeUtf8Entry(zos, "OEBPS/title.xhtml", buildTitleXhtml(project))
            }
            if (cfg.includeCopyrightPage) {
                writeUtf8Entry(zos, "OEBPS/copyright.xhtml", buildCopyrightXhtml(project))
            }

            // 5. Chapters XHTML files
            project.chapters.forEachIndexed { idx, chapter ->
                val fileName = chapterFileName(idx)
                writeUtf8Entry(
                    zos,
                    "OEBPS/$fileName",
                    buildChapterXhtml(project, chapter.title, chapter.subtitle, chapter.blocks)
                )
            }

            // 6. EPUB 3 Navigation document & EPUB 2 NCX TOC
            writeUtf8Entry(zos, "OEBPS/nav.xhtml", buildNavXhtml(project))
            writeUtf8Entry(zos, "OEBPS/toc.ncx", buildTocNcx(project, bookUid))

            // 7. Package OPF manifest & spine
            writeUtf8Entry(zos, "OEBPS/content.opf", buildContentOpf(project, bookUid, modifiedIso))
        }
    }

    private fun chapterFileName(index: Int): String =
        "chapter_${(index + 1).toString().padStart(3, '0')}.xhtml"

    private fun writeUtf8Entry(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.trimStart().toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildContainerXml(): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
          <rootfiles>
            <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
          </rootfiles>
        </container>
    """.trimIndent()

    private fun buildStylesheet(project: ManuscriptProject): String {
        val cfg = project.formatSettings
        val indentEm = String.format(Locale.US, "%.2f", cfg.firstLineIndentInches * 5.0f)
        val lineHeight = String.format(Locale.US, "%.2f", cfg.lineSpacing)
        val paraGapEm = String.format(Locale.US, "%.2f", cfg.paragraphSpacingPt / 12f)
        val marginVEm = String.format(Locale.US, "%.2f", cfg.marginTopInches * 1.4f)
        val marginHEm = String.format(Locale.US, "%.2f", cfg.marginOuterInches * 1.5f)
        val chapterDropEm = String.format(Locale.US, "%.1f", (cfg.chapterDropLines * 0.9f).coerceAtLeast(1.2f))

        return """
            @page {
              margin: ${marginVEm}em ${marginHEm}em;
            }
            body {
              font-family: ${cfg.fontFamily.cssStack};
              font-size: ${String.format(Locale.US, "%.1f", cfg.fontSizePt)}pt;
              line-height: $lineHeight;
              text-align: ${cfg.textAlignment.cssValue};
              color: #1A1A1A;
              margin: 0;
              padding: 0;
              widows: 2;
              orphans: 2;
            }
            p {
              margin-top: 0;
              margin-bottom: ${paraGapEm}em;
              text-indent: ${indentEm}em;
            }
            p.first-para {
              text-indent: ${if (cfg.noIndentFirstParagraph) "0" else "${indentEm}em"};
            }
            p.drop-cap::first-letter {
              float: left;
              font-size: 3.1em;
              line-height: 0.85;
              padding-right: 0.08em;
              padding-top: 0.04em;
              font-weight: bold;
            }
            h1.chapter-title {
              font-size: 1.65em;
              line-height: 1.25;
              text-align: center;
              font-weight: bold;
              margin-top: ${chapterDropEm}em;
              margin-bottom: 0.45em;
              text-indent: 0;
              page-break-after: avoid;
              break-after: avoid;
            }
            p.chapter-subtitle {
              font-size: 0.95em;
              font-style: italic;
              text-align: center;
              text-indent: 0;
              color: #555555;
              margin-top: 0;
              margin-bottom: 1.4em;
            }
            hr.chapter-rule {
              border: none;
              border-top: 1px solid #888888;
              width: 30%;
              margin: 0 auto 1.6em auto;
            }
            h2.subheading {
              font-size: 1.2em;
              font-weight: bold;
              text-align: left;
              text-indent: 0;
              margin-top: 1.4em;
              margin-bottom: 0.5em;
              page-break-after: avoid;
            }
            blockquote {
              margin: 1em 1.6em;
              padding-left: 0.9em;
              border-left: 2px solid #888888;
              font-style: italic;
              text-indent: 0;
            }
            blockquote p {
              text-indent: 0;
            }
            p.scene-break {
              text-align: center;
              text-indent: 0;
              letter-spacing: 0.3em;
              margin: 1.4em 0;
              page-break-before: avoid;
            }
            ul.manuscript-list {
              margin: 0.7em 0 0.9em 1.5em;
              padding: 0;
            }
            ul.manuscript-list li {
              margin-bottom: 0.35em;
              text-indent: 0;
            }
            .title-page {
              text-align: center;
              margin-top: 22%;
            }
            .title-page h1 {
              font-size: 2.1em;
              line-height: 1.2;
              margin-bottom: 0.4em;
            }
            .title-page .subtitle {
              font-size: 1.15em;
              font-style: italic;
              margin-bottom: 2em;
              text-indent: 0;
            }
            .title-page .author {
              font-size: 1.2em;
              letter-spacing: 0.08em;
              text-transform: uppercase;
              margin-top: 2.5em;
              text-indent: 0;
            }
            .title-page .publisher {
              font-size: 0.9em;
              margin-top: 4em;
              color: #555555;
              text-indent: 0;
            }
            .copyright-page {
              margin-top: 45%;
              font-size: 0.85em;
              line-height: 1.5;
              text-align: left;
            }
            .copyright-page p {
              text-indent: 0;
              margin-bottom: 0.7em;
            }
            nav#toc ol {
              list-style-type: none;
              padding-left: 0;
              margin-top: 1em;
            }
            nav#toc li {
              margin-bottom: 0.55em;
              text-align: left;
            }
            nav#toc a {
              text-decoration: none;
              color: #1A1A1A;
            }
        """.trimIndent()
    }

    private fun buildTitleXhtml(project: ManuscriptProject): String {
        val m = project.metadata
        val subtitleHtml = if (m.subtitle.isNotBlank()) {
            "<p class=\"subtitle\">${xmlEscape(m.subtitle)}</p>"
        } else ""
        val publisherHtml = if (m.publisher.isNotBlank()) {
            "<p class=\"publisher\">${xmlEscape(m.publisher)}</p>"
        } else ""

        return wrapXhtml(
            title = m.title,
            lang = m.language,
            body = """
                <section epub:type="titlepage" class="title-page">
                  <h1>${xmlEscape(m.title)}</h1>
                  $subtitleHtml
                  <p class="author">${xmlEscape(m.author)}</p>
                  $publisherHtml
                </section>
            """.trimIndent()
        )
    }

    private fun buildCopyrightXhtml(project: ManuscriptProject): String {
        val m = project.metadata
        val isbnLine = if (m.isbn.isNotBlank()) "<p>ISBN: ${xmlEscape(m.isbn)}</p>" else ""
        val pubLine = if (m.publisher.isNotBlank()) "<p>Published by ${xmlEscape(m.publisher)}</p>" else ""
        return wrapXhtml(
            title = "Copyright",
            lang = m.language,
            body = """
                <section epub:type="copyright-page" class="copyright-page">
                  <p><strong>${xmlEscape(m.title)}</strong></p>
                  <p>Copyright © ${xmlEscape(m.copyrightYear.ifBlank { "2027" })} by ${xmlEscape(m.author)}</p>
                  <p>All rights reserved. No part of this book may be reproduced in any form without written permission from the publisher or author.</p>
                  $pubLine
                  $isbnLine
                  <p>Formatted with FolioPress Publishing Studio.</p>
                </section>
            """.trimIndent()
        )
    }

    private fun buildChapterXhtml(
        project: ManuscriptProject,
        title: String,
        subtitle: String,
        blocks: List<com.foliopress.app.domain.ContentBlock>
    ): String {
        val cfg = project.formatSettings
        val sb = StringBuilder()
        sb.append("<section epub:type=\"chapter\">\n")
        sb.append("  <h1 class=\"chapter-title\">${xmlEscape(title)}</h1>\n")
        if (subtitle.isNotBlank()) {
            sb.append("  <p class=\"chapter-subtitle\">${xmlEscape(subtitle)}</p>\n")
        }
        sb.append("  <hr class=\"chapter-rule\"/>\n")

        var nextIsOpeningPara = true
        var inList = false

        fun closeListIfOpen() {
            if (inList) {
                sb.append("  </ul>\n")
                inList = false
            }
        }

        for (block in blocks) {
            if (block.type != BlockType.LIST_ITEM) {
                closeListIfOpen()
            }
            when (block.type) {
                BlockType.PARAGRAPH -> {
                    val trimmed = block.text.trim()
                    if (trimmed.isEmpty()) continue
                    val classes = buildList {
                        if (nextIsOpeningPara) add("first-para")
                        if (nextIsOpeningPara && cfg.useDropCaps && trimmed.length >= 20 && trimmed.first().isLetter()) {
                            add("drop-cap")
                        }
                    }
                    val classAttr = if (classes.isNotEmpty()) " class=\"${classes.joinToString(" ")}\"" else ""
                    sb.append("  <p$classAttr>${xmlEscape(trimmed)}</p>\n")
                    nextIsOpeningPara = false
                }
                BlockType.SUBHEADING -> {
                    sb.append("  <h2 class=\"subheading\">${xmlEscape(block.text.trim())}</h2>\n")
                    nextIsOpeningPara = true
                }
                BlockType.BLOCKQUOTE -> {
                    sb.append("  <blockquote><p>${xmlEscape(block.text.trim())}</p></blockquote>\n")
                    nextIsOpeningPara = false
                }
                BlockType.SCENE_BREAK -> {
                    sb.append("  <p class=\"scene-break\">${xmlEscape(cfg.sceneBreakSymbol.ifBlank { "* * *" })}</p>\n")
                    nextIsOpeningPara = true
                }
                BlockType.LIST_ITEM -> {
                    if (!inList) {
                        sb.append("  <ul class=\"manuscript-list\">\n")
                        inList = true
                    }
                    sb.append("    <li>${xmlEscape(block.text.trim())}</li>\n")
                }
            }
        }
        closeListIfOpen()
        sb.append("</section>")

        return wrapXhtml(title = title, lang = project.metadata.language, body = sb.toString())
    }

    private fun buildNavXhtml(project: ManuscriptProject): String {
        val items = project.chapters.mapIndexed { idx, ch ->
            "      <li><a href=\"${chapterFileName(idx)}\">${xmlEscape(ch.title)}</a></li>"
        }.joinToString("\n")

        return wrapXhtml(
            title = "Table of Contents",
            lang = project.metadata.language,
            body = """
                <nav epub:type="toc" id="toc">
                  <h1 class="chapter-title">Table of Contents</h1>
                  <hr class="chapter-rule"/>
                  <ol>
                $items
                  </ol>
                </nav>
            """.trimIndent()
        )
    }

    private fun buildTocNcx(project: ManuscriptProject, bookUid: String): String {
        val navPoints = project.chapters.mapIndexed { idx, ch ->
            """
                <navPoint id="navPoint-${idx + 1}" playOrder="${idx + 1}">
                  <navLabel><text>${xmlEscape(ch.title)}</text></navLabel>
                  <content src="${chapterFileName(idx)}"/>
                </navPoint>
            """.trimIndent()
        }.joinToString("\n")

        return """
            <?xml version="1.0" encoding="UTF-8"?>
            <ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">
              <head>
                <meta name="dtb:uid" content="${xmlEscape(bookUid)}"/>
                <meta name="dtb:depth" content="1"/>
                <meta name="dtb:totalPageCount" content="0"/>
                <meta name="dtb:maxPageNumber" content="0"/>
              </head>
              <docTitle><text>${xmlEscape(project.metadata.title)}</text></docTitle>
              <navMap>
            $navPoints
              </navMap>
            </ncx>
        """.trimIndent()
    }

    private fun buildContentOpf(
        project: ManuscriptProject,
        bookUid: String,
        modifiedIso: String
    ): String {
        val m = project.metadata
        val cfg = project.formatSettings

        val manifestItems = mutableListOf<String>()
        manifestItems.add("    <item id=\"css\" href=\"styles/book.css\" media-type=\"text/css\"/>")
        manifestItems.add("    <item id=\"nav\" href=\"nav.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>")
        manifestItems.add("    <item id=\"ncx\" href=\"toc.ncx\" media-type=\"application/x-dtbncx+xml\"/>")

        val spineItems = mutableListOf<String>()
        if (cfg.includeTitlePage) {
            manifestItems.add("    <item id=\"title\" href=\"title.xhtml\" media-type=\"application/xhtml+xml\"/>")
            spineItems.add("    <itemref idref=\"title\"/>")
        }
        if (cfg.includeCopyrightPage) {
            manifestItems.add("    <item id=\"copyright\" href=\"copyright.xhtml\" media-type=\"application/xhtml+xml\"/>")
            spineItems.add("    <itemref idref=\"copyright\"/>")
        }
        if (cfg.includeTableOfContents) {
            spineItems.add("    <itemref idref=\"nav\"/>")
        }

        project.chapters.forEachIndexed { idx, _ ->
            val id = "ch_${idx + 1}"
            manifestItems.add("    <item id=\"$id\" href=\"${chapterFileName(idx)}\" media-type=\"application/xhtml+xml\"/>")
            spineItems.add("    <itemref idref=\"$id\"/>")
        }

        val descTag = if (m.description.isNotBlank()) {
            "    <dc:description>${xmlEscape(m.description)}</dc:description>"
        } else ""
        val pubTag = if (m.publisher.isNotBlank()) {
            "    <dc:publisher>${xmlEscape(m.publisher)}</dc:publisher>"
        } else ""

        return """
            <?xml version="1.0" encoding="UTF-8"?>
            <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="BookId" xml:lang="${xmlEscape(m.language.ifBlank { "en" })}">
              <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                <dc:identifier id="BookId">${xmlEscape(bookUid)}</dc:identifier>
                <dc:title>${xmlEscape(m.title)}</dc:title>
                <dc:creator>${xmlEscape(m.author)}</dc:creator>
                <dc:language>${xmlEscape(m.language.ifBlank { "en" })}</dc:language>
                $pubTag
                $descTag
                <meta property="dcterms:modified">$modifiedIso</meta>
              </metadata>
              <manifest>
            ${manifestItems.joinToString("\n")}
              </manifest>
              <spine toc="ncx">
            ${spineItems.joinToString("\n")}
              </spine>
            </package>
        """.trimIndent()
    }

    private fun wrapXhtml(title: String, lang: String, body: String): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <!DOCTYPE html>
        <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="${xmlEscape(lang.ifBlank { "en" })}">
        <head>
          <meta charset="UTF-8"/>
          <title>${xmlEscape(title)}</title>
          <link rel="stylesheet" type="text/css" href="styles/book.css"/>
        </head>
        <body>
        $body
        </body>
        </html>
    """.trimIndent()

    internal fun xmlEscape(value: String): String = buildString(value.length + 16) {
        for (c in value) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(c)
            }
        }
    }
}
