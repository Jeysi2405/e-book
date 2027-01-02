package com.foliopress.app.ui

import com.foliopress.app.domain.PublishingPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetsFormattingTest {

    @Test
    fun presetTrimAspectRatioCoversAllPresetsInEditorialBounds() {
        PublishingPreset.entries.forEach { preset ->
            val ratio = presetTrimAspectRatio(preset)
            assertTrue("Expected $preset ratio $ratio in 0.55..0.85", ratio in 0.55f..0.85f)
        }
        assertTrue(
            presetTrimAspectRatio(PublishingPreset.KDP_PRINT_5X8) <
                presetTrimAspectRatio(PublishingPreset.STANDARD_MANUSCRIPT)
        )
    }

    @Test
    fun formatMetadataCompletenessLabelCountsFilledFields() {
        assertEquals(
            "0/6 fields",
            formatMetadataCompletenessLabel("", " ", "", "", "", "")
        )
        assertEquals(
            "3/6 fields",
            formatMetadataCompletenessLabel("Dune", "Frank Herbert", "", "", "1965", "")
        )
        assertEquals(
            "Complete",
            formatMetadataCompletenessLabel(
                title = "Dune",
                author = "Frank Herbert",
                publisher = "Chilton",
                isbn = "978-0441172719",
                year = "1965",
                description = "A desert planet epic."
            )
        )
    }

    @Test
    fun buildColophonPreviewLineUsesFallbacksAndUppercasesLanguage() {
        assertEquals(
            "© 2027 · FolioPress · EN",
            buildColophonPreviewLine(year = "2027", publisher = "FolioPress", language = "en")
        )
        assertEquals(
            "© 2026 · Independent Press · FR",
            buildColophonPreviewLine(year = "2026", publisher = "  ", language = "fr")
        )
    }
}
