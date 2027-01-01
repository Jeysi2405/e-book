package com.foliopress.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun isNewerVersion_comparesSemverProperly() {
        assertTrue(AppUpdateManager.isNewerVersion("1.1.0", "1.0.0"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.0.2", "1.0.1"))
        assertTrue(AppUpdateManager.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(AppUpdateManager.isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("0.9.5", "1.0.0"))
    }

    @Test
    fun parseReleaseIfNewer_extractsApkAssetWhenNewer() {
        val json = """
            {
              "tag_name": "v1.1.2",
              "html_url": "https://github.com/Jeysi2405/e-book/releases/tag/v1.1.2",
              "body": "- Improved PDF formatting",
              "assets": [
                {
                  "name": "FolioPress-v1.1.2.apk",
                  "browser_download_url": "https://github.com/Jeysi2405/e-book/releases/download/v1.1.2/FolioPress-v1.1.2.apk"
                }
              ]
            }
        """.trimIndent()

        val newer = AppUpdateManager.parseReleaseIfNewer(json, "1.0.0")
        assertNotNull(newer)
        assertEquals("1.1.2", newer?.versionName)
        assertEquals("FolioPress-v1.1.2.apk", newer?.assetName)

        val same = AppUpdateManager.parseReleaseIfNewer(json, "1.1.2")
        assertNull(same)
    }
}
