package com.foliopress.app.data

import com.foliopress.app.domain.AppThemeMode
import com.foliopress.app.domain.KindlePaperTheme
import com.foliopress.app.domain.PublishingPreset
import org.junit.Assert.assertEquals
import org.junit.Test

class AppPreferencesTest {

    @Test
    fun parseThemeMode_resolvesKnownValuesAndFallsBackToSystem() {
        assertEquals(AppThemeMode.LIGHT, AppPreferences.parseThemeMode("LIGHT"))
        assertEquals(AppThemeMode.DARK, AppPreferences.parseThemeMode("DARK"))
        assertEquals(AppThemeMode.SYSTEM, AppPreferences.parseThemeMode(null))
        assertEquals(AppThemeMode.SYSTEM, AppPreferences.parseThemeMode("UNKNOWN"))
    }

    @Test
    fun parsePreset_resolvesKnownValuesAndFallsBackToKdp6x9() {
        assertEquals(PublishingPreset.KINDLE_KDP_EBOOK, AppPreferences.parsePreset("KINDLE_KDP_EBOOK"))
        assertEquals(PublishingPreset.KDP_PRINT_5X8, AppPreferences.parsePreset("KDP_PRINT_5X8"))
        assertEquals(PublishingPreset.KDP_PRINT_6X9, AppPreferences.parsePreset(null))
        assertEquals(PublishingPreset.KDP_PRINT_6X9, AppPreferences.parsePreset("INVALID"))
    }

    @Test
    fun parseKindlePaper_resolvesKnownValuesAndFallsBackToPaperwhite() {
        assertEquals(KindlePaperTheme.SEPIA, AppPreferences.parseKindlePaper("SEPIA"))
        assertEquals(KindlePaperTheme.NIGHT, AppPreferences.parseKindlePaper("NIGHT"))
        assertEquals(KindlePaperTheme.PAPERWHITE, AppPreferences.parseKindlePaper(null))
        assertEquals(KindlePaperTheme.PAPERWHITE, AppPreferences.parseKindlePaper("OTHER"))
    }
}
