package com.foliopress.app.engine

import com.foliopress.app.domain.PublishingPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class DocumentParsingAndExportTest {

    @Test
    fun epubExport_hasStrictUncompressedMimetypeFirstAndValidStructure() {
        val sample = SampleManuscriptFactory.createSample(PublishingPreset.KINDLE_KDP_EBOOK)
        val (clean, _) = ProofreadingEngine.fixAllIssues(sample)

        val epubBytes = EpubExportEngine.exportToBytes(clean)
        assertTrue("EPUB should be non-empty", epubBytes.size > 1500)

        val entries = mutableListOf<Pair<String, Int>>()
        val contents = mutableMapOf<String, String>()

        ZipInputStream(ByteArrayInputStream(epubBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val text = zis.readBytes().toString(Charsets.UTF_8)
                entries.add(entry.name to entry.method)
                contents[entry.name] = text
                zis.closeEntry()
            }
        }

        assertEquals("First ZIP entry must be mimetype", "mimetype", entries.first().first)
        assertEquals("mimetype must be STORED uncompressed", ZipEntry.STORED, entries.first().second)
        assertEquals("application/epub+zip", contents["mimetype"])
        assertTrue("Must contain META-INF/container.xml", contents.containsKey("META-INF/container.xml"))
        assertTrue("Must contain OEBPS/content.opf", contents.containsKey("OEBPS/content.opf"))
        assertTrue("Must contain OEBPS/nav.xhtml", contents.containsKey("OEBPS/nav.xhtml"))
        assertTrue("Must contain OEBPS/toc.ncx", contents.containsKey("OEBPS/toc.ncx"))
        assertTrue("Must contain OEBPS/styles/book.css", contents.containsKey("OEBPS/styles/book.css"))
        assertTrue("Must contain chapter 1", contents.containsKey("OEBPS/chapter_001.xhtml"))
        assertTrue("Must contain chapter 3", contents.containsKey("OEBPS/chapter_003.xhtml"))
        assertTrue(
            "OPF should carry metadata title",
            contents["OEBPS/content.opf"]!!.contains("The Clockmaker&#39;s Atlas")
        )
        assertTrue(
            "CSS should contain justify alignment",
            contents["OEBPS/styles/book.css"]!!.contains("text-align: justify;")
        )

        // Verify every XML/XHTML/OPF/NCX file inside the EPUB is strictly well-formed XML
        val dbFactory = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        contents.filterKeys {
            it.endsWith(".xml") || it.endsWith(".xhtml") || it.endsWith(".opf") || it.endsWith(".ncx")
        }.forEach { (path, xml) ->
            assertTrue("$path must start directly with <?xml", xml.startsWith("<?xml"))
            dbFactory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun docxExportAndImport_roundTripsChaptersMetadataAndMargins() {
        val sample = SampleManuscriptFactory.createSample(PublishingPreset.KDP_PRINT_6X9)
        val (clean, _) = ProofreadingEngine.fixAllIssues(sample)

        val docxBytes = DocxExportEngine.exportToBytes(clean)
        assertTrue("DOCX bytes should be non-empty", docxBytes.size > 1500)

        // Inspect XML formatting metadata inside exported DOCX
        val xmlFiles = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(docxBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                xmlFiles[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
            }
        }
        assertTrue("Must enable mirrorMargins for KDP 6x9", xmlFiles["word/settings.xml"]!!.contains("<w:mirrorMargins/>"))
        assertTrue("Must set 6x9 trim size (8640x12960 twips)", xmlFiles["word/document.xml"]!!.contains("w:w=\"8640\" w:h=\"12960\""))

        // Re-import the exported DOCX through our DOCX parser
        val reimported = DocumentStructureParser.parseDocx(
            inputStream = ByteArrayInputStream(docxBytes),
            fileName = "Exported_Book.docx",
            preset = PublishingPreset.STANDARD_MANUSCRIPT
        )

        assertEquals("The Clockmaker's Atlas", reimported.metadata.title)
        assertEquals("Elena Vance", reimported.metadata.author)
        assertTrue("Should recover all chapters", reimported.chapters.size >= 3)
        val joined = reimported.chapters.flatMap { it.blocks }.joinToString(" ") { it.text }
        assertTrue("Body text must survive DOCX round-trip", joined.contains("harbor bells"))
    }

    @Test
    fun pdfTextReconstruction_rejoinsHyphensAndStripsPageNumbers() {
        val rawPdf = """
            The Midnight Archive
            By Jordan Reid

            Chapter 1: Paper and Ink
            The young archivist studied the pub-
            lishing ledger carefully as twilight
            settled over the reading room.

            1

            Chapter 2: The Binding
            Every margin had been measured to
            the fraction of an inch.

            - 2 -
        """.trimIndent()

        val project = DocumentStructureParser.parseExtractedPdfText(
            rawPdfText = rawPdf,
            fileName = "Midnight_Archive.pdf",
            preset = PublishingPreset.KDP_PRINT_5X8
        )

        assertEquals("The Midnight Archive", project.metadata.title)
        assertEquals("Jordan Reid", project.metadata.author)
        assertEquals(2, project.chapters.size)

        val ch1Text = project.chapters[0].blocks.joinToString(" ") { it.text }
        assertTrue("Hyphenated line break should rejoin cleanly", ch1Text.contains("publishing ledger"))
        assertTrue("Page number lines should be removed", !ch1Text.contains("\n1\n"))
    }

    @Test
    fun rtfParser_extractsReadableTextAndChapters() {
        val rtf = """{\rtf1\ansi{\fonttbl\f0 Georgia;}Chapter 1: Dawn\par It was a bright morning.\par}"""
        val project = DocumentStructureParser.parseRtf(rtf, "Draft.rtf")
        assertEquals(1, project.chapters.size)
        assertTrue(project.chapters[0].title.contains("Chapter 1"))
        assertTrue(project.chapters[0].blocks.first().text.contains("bright morning"))
    }
}
