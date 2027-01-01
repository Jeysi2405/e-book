package com.foliopress.app.data

import android.content.Context
import androidx.core.content.edit
import com.foliopress.app.domain.AppSettingsSnapshot
import com.foliopress.app.domain.AppThemeMode
import com.foliopress.app.domain.KindlePaperTheme
import com.foliopress.app.domain.PublishingPreset

/**
 * Lightweight SharedPreferences store for user-level app preferences.
 */
class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettingsSnapshot {
        return AppSettingsSnapshot(
            themeMode = parseThemeMode(prefs.getString(KEY_THEME_MODE, null)),
            defaultImportPreset = parsePreset(prefs.getString(KEY_IMPORT_PRESET, null)),
            autoFixOnImport = prefs.getBoolean(KEY_AUTO_FIX_IMPORT, true),
            defaultShowMarginGuides = prefs.getBoolean(KEY_SHOW_MARGIN_GUIDES, true),
            defaultKindlePaper = parseKindlePaper(prefs.getString(KEY_KINDLE_PAPER, null)),
            defaultAuthorName = prefs.getString(KEY_DEFAULT_AUTHOR, "").orEmpty().trim(),
            defaultPublisher = prefs.getString(KEY_DEFAULT_PUBLISHER, "").orEmpty().trim()
        )
    }

    fun save(settings: AppSettingsSnapshot) {
        prefs.edit {
            putString(KEY_THEME_MODE, settings.themeMode.name)
            putString(KEY_IMPORT_PRESET, settings.defaultImportPreset.name)
            putBoolean(KEY_AUTO_FIX_IMPORT, settings.autoFixOnImport)
            putBoolean(KEY_SHOW_MARGIN_GUIDES, settings.defaultShowMarginGuides)
            putString(KEY_KINDLE_PAPER, settings.defaultKindlePaper.name)
            putString(KEY_DEFAULT_AUTHOR, settings.defaultAuthorName.trim())
            putString(KEY_DEFAULT_PUBLISHER, settings.defaultPublisher.trim())
        }
    }

    companion object {
        private const val PREFS_NAME = "foliopress_settings"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_IMPORT_PRESET = "default_import_preset"
        private const val KEY_AUTO_FIX_IMPORT = "auto_fix_on_import"
        private const val KEY_SHOW_MARGIN_GUIDES = "default_show_margin_guides"
        private const val KEY_KINDLE_PAPER = "default_kindle_paper"
        private const val KEY_DEFAULT_AUTHOR = "default_author_name"
        private const val KEY_DEFAULT_PUBLISHER = "default_publisher"

        internal fun parseThemeMode(raw: String?): AppThemeMode =
            AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.SYSTEM

        internal fun parsePreset(raw: String?): PublishingPreset =
            PublishingPreset.entries.firstOrNull { it.name == raw } ?: PublishingPreset.KDP_PRINT_6X9

        internal fun parseKindlePaper(raw: String?): KindlePaperTheme =
            KindlePaperTheme.entries.firstOrNull { it.name == raw } ?: KindlePaperTheme.PAPERWHITE
    }
}
