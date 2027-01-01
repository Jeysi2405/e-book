package com.foliopress.app.engine

import com.foliopress.app.domain.BlockType
import com.foliopress.app.domain.BookMetadata
import com.foliopress.app.domain.ContentBlock
import com.foliopress.app.domain.ManuscriptChapter
import com.foliopress.app.domain.ManuscriptProject
import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.domain.SourceFormat
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Pure JVM/Android parsers for DOCX, TXT/Markdown, and RTF documents plus
 * shared chapter/block structure reconstruction (used by PDF extraction too).
 */
object DocumentStructureParser {

    private val chapterHeadingRegex = Regex(
        pattern = "^(?:chapter|ch\\.|part|book|section|prologue|epilogue|introduction|preface|foreword|afterword|acknowledgments|acknowledgements|appendix)(?:\\s+[0-9ivxlcdm]+|\\s+[a-z]+)?(?:\\s*[:\\-.–—]\\s*.*)?$",
        option = RegexOption.IGNORE_CASE
    )
    private val numericChapterRegex = Regex("^([0-9]{1,3}|[IVXLCDM]{1,6})\\s*[.:\\-–—]\\s+\\S.*$")
    private val sceneBreakRegex = Regex("^\\s*(?:\\*\\s*\\*\\s*\\*|\\*\\*\\*|---|—{2,}|###|#|~\\s*~\\s*~|§)\\s*$")
    private val pageNumberLineRegex = Regex("^\\s*(?:[-–—]\\s*)?(?:page\\s+)?\\d{1,4}(?:\\s+of\\s+\\d{1,4})?(?:\\s*[-–—])?\\s*$", RegexOption.IGNORE_CASE)
    private val listItemRegex = Regex("^\\s*(?:[•\\-*▪◦]|\\d+[.)]|[a-zA-Z][.)])\\s+(.+)$")

    data class RawParsedBlock(
        val text: String,
        val isChapterHeading: Boolean = false,
        val isDocumentTitle: Boolean = false,
        val isDocumentSubtitle: Boolean = false,
        val isSubheading: Boolean = false,
        val isBlockQuote: Boolean = false,
        val isListItem: Boolean = false,
        val isSceneBreak: Boolean = false,
        val hasPageBreakBefore: Boolean = false
    )

    fun parseDocx(
        inputStream: InputStream,
        fileName: String,
        preset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9
    ): ManuscriptProject {
        var documentXmlBytes: ByteArray? = null
        var coreXmlBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val normalizedName = entry.name.replace("\\", "/")
                when {
                    normalizedName.equals("word/document.xml", ignoreCase = true) -> {
                        documentXmlBytes = zis.readBytes()
                    }
                    normalizedName.equals("docProps/core.xml", ignoreCase = true) -> {
                        coreXmlBytes = zis.readBytes()
                    }
                }
                zis.closeEntry()
            }
        }

        val docBytes = documentXmlBytes
            ?: throw IllegalArgumentException("Invalid DOCX file: word/document.xml not found.")

        val coreMeta = coreXmlBytes?.let { parseCoreMetadata(it) } ?: BookMetadata()
        val rawBlocks = parseWordDocumentXml(docBytes)

        return buildManuscriptProject(
            rawBlocks = rawBlocks,
            initialMetadata = coreMeta,
            fileName = fileName,
            sourceFormat = SourceFormat.DOCX,
            preset = preset
        )
    }

    fun parsePlainText(
        text: String,
        fileName: String,
        sourceFormat: SourceFormat = SourceFormat.TXT,
        preset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9
    ): ManuscriptProject {
        val cleaned = text
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .trim()

        val rawParagraphs = splitIntoParagraphs(cleaned, fromPdf = false)
        val rawBlocks = rawParagraphs.map { classifyPlainLine(it) }
        return buildManuscriptProject(
            rawBlocks = rawBlocks,
            initialMetadata = BookMetadata(),
            fileName = fileName,
            sourceFormat = sourceFormat,
            preset = preset
        )
    }

    fun parseExtractedPdfText(
        rawPdfText: String,
        fileName: String,
        preset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9
    ): ManuscriptProject {
        val cleaned = cleanPdfRawText(rawPdfText)
        val rawParagraphs = splitIntoParagraphs(cleaned, fromPdf = true)
        val rawBlocks = rawParagraphs.map { classifyPlainLine(it) }
        return buildManuscriptProject(
            rawBlocks = rawBlocks,
            initialMetadata = BookMetadata(),
            fileName = fileName,
            sourceFormat = SourceFormat.PDF,
            preset = preset
        )
    }

    fun parseRtf(
        rtfContent: String,
        fileName: String,
        preset: PublishingPreset = PublishingPreset.KDP_PRINT_6X9
    ): ManuscriptProject {
        val stripped = stripRtfToPlainText(rtfContent)
        return parsePlainText(
            text = stripped,
            fileName = fileName,
            sourceFormat = SourceFormat.RTF,
            preset = preset
        )
    }

    internal fun cleanPdfRawText(rawPdfText: String): String {
        val normalized = rawPdfText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace("\u000C", "\n\n") // Form feed between PDF pages

        val lines = normalized.split("\n")
        val filtered = mutableListOf<String>()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                filtered.add("")
                continue
            }
            // Drop isolated PDF page number markers
            if (pageNumberLineRegex.matches(trimmed) && trimmed.length <= 16) {
                continue
            }
            filtered.add(trimmed)
        }

        // Rejoin hyphenated line wraps ("pub-\nlishing" -> "publishing")
        val rejoined = StringBuilder()
        var i = 0
        while (i < filtered.size) {
            val current = filtered[i]
            if (current.isEmpty()) {
                rejoined.append("\n\n")
                i++
                continue
            }
            if (
                current.endsWith("-") &&
                current.length >= 3 &&
                !current.endsWith("--") &&
                i + 1 < filtered.size &&
                filtered[i + 1].isNotEmpty() &&
                filtered[i + 1][0].isLowerCase()
            ) {
                val merged = current.dropLast(1) + filtered[i + 1]
                filtered[i + 1] = merged
                i++
                continue
            }
            rejoined.append(current).append("\n")
            i++
        }
        return rejoined.toString()
    }

    private fun splitIntoParagraphs(text: String, fromPdf: Boolean): List<String> {
        val lines = text.split("\n")
        val paragraphs = mutableListOf<String>()
        val buffer = StringBuilder()

        fun flush() {
            val value = buffer.toString().trim()
            if (value.isNotEmpty()) {
                paragraphs.add(value)
            }
            buffer.clear()
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                flush()
                continue
            }
            if (isStandaloneStructuralLine(line)) {
                flush()
                paragraphs.add(line)
                continue
            }

            if (buffer.isEmpty()) {
                buffer.append(line)
            } else {
                val prev = buffer.toString()
                val shouldJoin = if (fromPdf) {
                    // Join wrapped lines inside a PDF paragraph unless previous line clearly ended a short heading/sentence
                    val prevEndedSentence = prev.endsWith(".") || prev.endsWith("!") || prev.endsWith("?") || prev.endsWith("\"") || prev.endsWith("”")
                    val looksLikeContinuation = line[0].isLowerCase() || !prevEndedSentence || prev.length > 52
                    looksLikeContinuation && !listItemRegex.matches(line)
                } else {
                    false
                }
                if (shouldJoin) {
                    buffer.append(" ").append(line)
                } else {
                    flush()
                    buffer.append(line)
                }
            }
        }
        flush()
        return paragraphs
    }

    private fun isStandaloneStructuralLine(line: String): Boolean {
        if (sceneBreakRegex.matches(line)) return true
        if (line.startsWith("#")) return true
        if (line.length <= 60 && line.startsWith("by ", ignoreCase = true) && !line.endsWith(".")) return true
        if (line.length <= 80 && (chapterHeadingRegex.matches(line) || numericChapterRegex.matches(line))) return true
        return false
    }

    private fun classifyPlainLine(line: String): RawParsedBlock {
        val trimmed = line.trim()
        return when {
            sceneBreakRegex.matches(trimmed) -> RawParsedBlock(text = "* * *", isSceneBreak = true)
            trimmed.startsWith("# ") -> RawParsedBlock(text = trimmed.removePrefix("# ").trim(), isChapterHeading = true)
            trimmed.startsWith("## ") -> RawParsedBlock(text = trimmed.removePrefix("## ").trim(), isSubheading = true)
            trimmed.startsWith("### ") -> RawParsedBlock(text = trimmed.removePrefix("### ").trim(), isSubheading = true)
            trimmed.startsWith("> ") -> RawParsedBlock(text = trimmed.removePrefix("> ").trim(), isBlockQuote = true)
            trimmed.length <= 85 && (chapterHeadingRegex.matches(trimmed) || numericChapterRegex.matches(trimmed)) -> {
                RawParsedBlock(text = trimmed, isChapterHeading = true)
            }
            listItemRegex.matches(trimmed) -> {
                val match = listItemRegex.find(trimmed)
                RawParsedBlock(text = match?.groupValues?.getOrNull(1)?.trim() ?: trimmed, isListItem = true)
            }
            else -> RawParsedBlock(text = trimmed)
        }
    }

    private fun parseCoreMetadata(xmlBytes: ByteArray): BookMetadata {
        return runCatching {
            val doc = newSafeDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
            val title = firstTagText(doc, "title")
            val creator = firstTagText(doc, "creator")
            val description = firstTagText(doc, "description")
            BookMetadata(
                title = title.ifBlank { "Untitled Manuscript" },
                author = creator.ifBlank { "Author Name" },
                description = description
            )
        }.getOrDefault(BookMetadata())
    }

    private fun parseWordDocumentXml(xmlBytes: ByteArray): List<RawParsedBlock> {
        val doc = newSafeDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val bodyNodes = doc.getElementsByTagNameNS("*", "body")
        val body = if (bodyNodes.length > 0) bodyNodes.item(0) else doc.documentElement
        val result = mutableListOf<RawParsedBlock>()

        fun extractParagraph(pElement: Element) {
            var styleId = ""
            var isList = false
            var hasPageBreak = false
            var allRunsBold = true
            var sawNonEmptyRun = false
            var maxHalfPtSize = 0
            val textBuilder = StringBuilder()

            val children = pElement.childNodes
            for (i in 0 until children.length) {
                val child = children.item(i)
                if (child.nodeType != Node.ELEMENT_NODE) continue
                val el = child as Element
                val local = localName(el)

                when (local) {
                    "pPr" -> {
                        val pPrChildren = el.childNodes
                        for (j in 0 until pPrChildren.length) {
                            val pChild = pPrChildren.item(j)
                            if (pChild.nodeType != Node.ELEMENT_NODE) continue
                            val pEl = pChild as Element
                            when (localName(pEl)) {
                                "pStyle" -> styleId = attrValue(pEl, "val")
                                "numPr" -> isList = true
                                "pageBreakBefore" -> hasPageBreak = true
                            }
                        }
                    }
                    "r" -> {
                        val runInfo = extractRun(el)
                        if (runInfo.hasPageBreak) hasPageBreak = true
                        if (runInfo.text.isNotEmpty()) {
                            textBuilder.append(runInfo.text)
                            if (runInfo.text.isNotBlank()) {
                                sawNonEmptyRun = true
                                if (!runInfo.isBold) allRunsBold = false
                                if (runInfo.halfPtSize > maxHalfPtSize) {
                                    maxHalfPtSize = runInfo.halfPtSize
                                }
                            }
                        }
                    }
                    "hyperlink", "ins", "smartTag" -> {
                        val nestedRuns = el.getElementsByTagNameNS("*", "r")
                        for (rIdx in 0 until nestedRuns.length) {
                            val runEl = nestedRuns.item(rIdx) as? Element ?: continue
                            val runInfo = extractRun(runEl)
                            if (runInfo.hasPageBreak) hasPageBreak = true
                            if (runInfo.text.isNotEmpty()) {
                                textBuilder.append(runInfo.text)
                                if (runInfo.text.isNotBlank()) {
                                    sawNonEmptyRun = true
                                    if (!runInfo.isBold) allRunsBold = false
                                    if (runInfo.halfPtSize > maxHalfPtSize) {
                                        maxHalfPtSize = runInfo.halfPtSize
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val text = textBuilder.toString().trim()
            if (text.isEmpty()) return

            val lowerStyle = styleId.lowercase()
            val isTitleStyle = lowerStyle == "title" || lowerStyle.contains("booktitle")
            val isSubtitleStyle = lowerStyle == "subtitle"
            val isHeading1 = lowerStyle == "heading1" || lowerStyle == "heading 1" || lowerStyle == "chaptertitle" || lowerStyle == "chapter"
            val isHeading2Plus = lowerStyle.startsWith("heading") && !isHeading1
            val isQuoteStyle = lowerStyle.contains("quote") || lowerStyle.contains("citation")
            val isScene = sceneBreakRegex.matches(text)
            val looksLikeChapterByText = text.length <= 85 && (chapterHeadingRegex.matches(text) || numericChapterRegex.matches(text))
            val looksLikeLargeBoldHeading = sawNonEmptyRun && allRunsBold && maxHalfPtSize >= 28 && text.length <= 90

            result.add(
                RawParsedBlock(
                    text = if (isScene) "* * *" else text,
                    isChapterHeading = isHeading1 || looksLikeChapterByText || looksLikeLargeBoldHeading,
                    isDocumentTitle = isTitleStyle,
                    isDocumentSubtitle = isSubtitleStyle,
                    isSubheading = isHeading2Plus && !looksLikeChapterByText,
                    isBlockQuote = isQuoteStyle,
                    isListItem = isList || lowerStyle.contains("list"),
                    isSceneBreak = isScene,
                    hasPageBreakBefore = hasPageBreak
                )
            )
        }

        val bodyChildren = body.childNodes
        for (i in 0 until bodyChildren.length) {
            val node = bodyChildren.item(i)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            val el = node as Element
            when (localName(el)) {
                "p" -> extractParagraph(el)
                "tbl" -> {
                    // Extract paragraphs inside Word tables cleanly
                    val tableParagraphs = el.getElementsByTagNameNS("*", "p")
                    for (tIdx in 0 until tableParagraphs.length) {
                        val pEl = tableParagraphs.item(tIdx) as? Element ?: continue
                        extractParagraph(pEl)
                    }
                }
            }
        }

        return result
    }

    private data class RunExtraction(
        val text: String,
        val isBold: Boolean,
        val halfPtSize: Int,
        val hasPageBreak: Boolean
    )

    private fun extractRun(runEl: Element): RunExtraction {
        var isBold = false
        var halfPtSize = 0
        var hasPageBreak = false
        val sb = StringBuilder()

        val children = runEl.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child.nodeType != Node.ELEMENT_NODE) continue
            val el = child as Element
            when (localName(el)) {
                "rPr" -> {
                    val props = el.childNodes
                    for (j in 0 until props.length) {
                        val prop = props.item(j)
                        if (prop.nodeType != Node.ELEMENT_NODE) continue
                        val pEl = prop as Element
                        when (localName(pEl)) {
                            "b" -> {
                                val v = attrValue(pEl, "val")
                                isBold = v.isEmpty() || v == "1" || v.equals("true", ignoreCase = true)
                            }
                            "sz" -> {
                                halfPtSize = attrValue(pEl, "val").toIntOrNull() ?: 0
                            }
                        }
                    }
                }
                "t" -> sb.append(el.textContent)
                "tab" -> sb.append(" ")
                "br" -> {
                    val brType = attrValue(el, "type")
                    if (brType.equals("page", ignoreCase = true)) {
                        hasPageBreak = true
                    } else {
                        sb.append(" ")
                    }
                }
                "cr" -> sb.append(" ")
            }
        }

        return RunExtraction(
            text = sb.toString(),
            isBold = isBold,
            halfPtSize = halfPtSize,
            hasPageBreak = hasPageBreak
        )
    }

    private fun buildManuscriptProject(
        rawBlocks: List<RawParsedBlock>,
        initialMetadata: BookMetadata,
        fileName: String,
        sourceFormat: SourceFormat,
        preset: PublishingPreset
    ): ManuscriptProject {
        val defaultTitle = fileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "Untitled Manuscript" }

        var title = initialMetadata.title.takeUnless { it == "Untitled Manuscript" || it.isBlank() } ?: ""
        var subtitle = initialMetadata.subtitle
        var author = initialMetadata.author

        val remaining = rawBlocks.toMutableList()

        // Extract front-matter title / subtitle / "By Author" lines before first chapter
        if (remaining.isNotEmpty() && remaining.first().isDocumentTitle) {
            title = remaining.removeAt(0).text
        } else if (
            title.isBlank() &&
            remaining.size >= 2 &&
            !remaining[0].isChapterHeading &&
            remaining[0].text.length in 3..70 &&
            !remaining[0].text.endsWith(".") &&
            (remaining[1].isChapterHeading || remaining[1].text.startsWith("by ", ignoreCase = true))
        ) {
            title = remaining.removeAt(0).text
        }

        if (remaining.isNotEmpty() && remaining.first().isDocumentSubtitle) {
            subtitle = remaining.removeAt(0).text
        }

        if (remaining.isNotEmpty() && remaining.first().text.startsWith("by ", ignoreCase = true) && remaining.first().text.length <= 60) {
            val extractedAuthor = remaining.removeAt(0).text.removePrefix("by ").removePrefix("By ").removePrefix("BY ").trim()
            if (extractedAuthor.isNotBlank()) {
                author = extractedAuthor
            }
        }

        val finalMetadata = initialMetadata.copy(
            title = title.ifBlank { defaultTitle },
            subtitle = subtitle,
            author = author.ifBlank { "Author Name" }
        )

        val chapters = mutableListOf<ManuscriptChapter>()
        var currentTitle: String? = null
        var currentBlocks = mutableListOf<ContentBlock>()

        fun commitChapter() {
            if (currentTitle != null || currentBlocks.isNotEmpty()) {
                chapters.add(
                    ManuscriptChapter(
                        title = currentTitle ?: "Chapter ${chapters.size + 1}",
                        blocks = currentBlocks.toList()
                    )
                )
                currentTitle = null
                currentBlocks = mutableListOf()
            }
        }

        for (raw in remaining) {
            if (raw.isChapterHeading) {
                commitChapter()
                currentTitle = raw.text
                continue
            }

            if (raw.hasPageBreakBefore && currentBlocks.isNotEmpty() && raw.text.length <= 75 && !raw.text.endsWith(".")) {
                commitChapter()
                currentTitle = raw.text
                continue
            }

            val blockType = when {
                raw.isSceneBreak -> BlockType.SCENE_BREAK
                raw.isSubheading -> BlockType.SUBHEADING
                raw.isBlockQuote -> BlockType.BLOCKQUOTE
                raw.isListItem -> BlockType.LIST_ITEM
                else -> BlockType.PARAGRAPH
            }
            currentBlocks.add(ContentBlock(type = blockType, text = raw.text))
        }
        commitChapter()

        val safeChapters = if (chapters.isEmpty()) {
            listOf(
                ManuscriptChapter(
                    title = "Chapter 1",
                    blocks = listOf(ContentBlock(type = BlockType.PARAGRAPH, text = ""))
                )
            )
        } else {
            chapters
        }

        return ManuscriptProject(
            sourceFileName = fileName,
            sourceFormat = sourceFormat,
            metadata = finalMetadata,
            chapters = safeChapters,
            formatSettings = preset.defaultSettings()
        )
    }

    private fun stripRtfToPlainText(rtf: String): String {
        val sb = StringBuilder()
        var i = 0
        var skipGroupDepth = 0
        var depth = 0
        val skipDestinations = setOf("fonttbl", "colortbl", "stylesheet", "info", "pict", "header", "footer")

        while (i < rtf.length) {
            val c = rtf[i]
            when (c) {
                '{' -> {
                    depth++
                    i++
                }
                '}' -> {
                    if (skipGroupDepth == depth) skipGroupDepth = 0
                    depth = (depth - 1).coerceAtLeast(0)
                    i++
                }
                '\\' -> {
                    if (i + 1 >= rtf.length) break
                    val next = rtf[i + 1]
                    when (next) {
                        '\\', '{', '}' -> {
                            if (skipGroupDepth == 0) sb.append(next)
                            i += 2
                        }
                        '\'' -> {
                            val hex = rtf.substring((i + 2).coerceAtMost(rtf.length), (i + 4).coerceAtMost(rtf.length))
                            val byteVal = hex.toIntOrNull(16)
                            if (skipGroupDepth == 0 && byteVal != null) {
                                sb.append(byteVal.toChar())
                            }
                            i += 4
                        }
                        '~' -> {
                            if (skipGroupDepth == 0) sb.append(' ')
                            i += 2
                        }
                        '\n', '\r' -> {
                            if (skipGroupDepth == 0) sb.append("\n")
                            i += 2
                        }
                        '*' -> {
                            if (skipGroupDepth == 0) skipGroupDepth = depth
                            i += 2
                        }
                        else -> {
                            val start = i + 1
                            var end = start
                            while (end < rtf.length && rtf[end].isLetter()) end++
                            val word = rtf.substring(start, end)
                            while (end < rtf.length && (rtf[end].isDigit() || rtf[end] == '-')) end++
                            if (end < rtf.length && rtf[end] == ' ') end++

                            if (word in skipDestinations && skipGroupDepth == 0) {
                                skipGroupDepth = depth
                            } else if (skipGroupDepth == 0) {
                                when (word) {
                                    "par", "line" -> sb.append("\n\n")
                                    "tab" -> sb.append(" ")
                                    "emdash" -> sb.append("—")
                                    "endash" -> sb.append("–")
                                    "lquote" -> sb.append("‘")
                                    "rquote" -> sb.append("’")
                                    "ldblquote" -> sb.append("“")
                                    "rdblquote" -> sb.append("”")
                                }
                            }
                            i = end
                        }
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (skipGroupDepth == 0) sb.append(c)
                    i++
                }
            }
        }
        return sb.toString()
    }

    private fun newSafeDocumentBuilder() = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        fun trySetFeature(name: String, enabled: Boolean) {
            try {
                setFeature(name, enabled)
            } catch (_: Exception) {
                // Feature may not be supported on all XML parsers
            }
        }
        trySetFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        trySetFeature("http://xml.org/sax/features/external-general-entities", false)
        trySetFeature("http://xml.org/sax/features/external-parameter-entities", false)
    }.newDocumentBuilder()

    private fun localName(el: Element): String =
        el.localName ?: el.tagName.substringAfter(':')

    private fun attrValue(el: Element, localAttrName: String): String {
        val attrs = el.attributes ?: return ""
        for (i in 0 until attrs.length) {
            val attr = attrs.item(i)
            val name = attr.localName ?: attr.nodeName.substringAfter(':')
            if (name == localAttrName) return attr.nodeValue.orEmpty()
        }
        return ""
    }

    private fun firstTagText(doc: org.w3c.dom.Document, localTag: String): String {
        val nodes = doc.getElementsByTagNameNS("*", localTag)
        return if (nodes.length > 0) nodes.item(0).textContent?.trim().orEmpty() else ""
    }
}
