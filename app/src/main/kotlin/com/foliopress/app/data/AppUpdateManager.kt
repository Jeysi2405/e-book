package com.foliopress.app.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.foliopress.app.domain.AppUpdateInfo
import com.foliopress.app.domain.ReleaseLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks GitHub Releases for newer signed builds of FolioPress and downloads the APK in-app.
 */
class AppUpdateManager(private val context: Context) {

    suspend fun checkForUpdate(currentVersion: String): Result<AppUpdateInfo?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL(LATEST_RELEASE_API_URL)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "FolioPress-Android/$currentVersion")
                }

                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        error("Update check failed (HTTP $code)")
                    }
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseReleaseIfNewer(body, currentVersion)
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun downloadUpdateApk(
        update: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }

            val safeName = update.assetName.ifBlank { "FolioPress-${update.tagName}.apk" }
            val outFile = File(updatesDir, safeName)

            val conn = openRedirectedConnection(update.downloadUrl)
            try {
                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                onProgress(1f)
                outFile
            } finally {
                conn.disconnect()
            }
        }
    }

    fun createInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun openRedirectedConnection(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "FolioPress-Android")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) error("Redirect without location")
                currentUrl = loc
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                error("Download failed (HTTP $code)")
            }
        }
        error("Too many redirects while downloading update")
    }

    companion object {
        const val REPO_OWNER = "Jeysi2405"
        const val REPO_NAME = "e-book"
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        const val RELEASES_PAGE_URL =
            "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"

        val IN_APP_CHANGELOG: List<ReleaseLogEntry> = listOf(
            ReleaseLogEntry(
                version = "2.2.4",
                date = "2027-01-02",
                highlights = listOf(
                    "Upgraded the shared modal sheet shell with dark-mode top rim framing, scroll-reactive header hairlines, circular hairline close buttons, optional status badges, and anchored footers",
                    "Replaced all legacy alert dialogs and book option popups with modern full-height bottom sheets for Manuscript Options, Delete Manuscript, Delete Chapter, Delete Block, and Reset Preferences",
                    "Redesigned Import Manuscript and Book Info sheets with supported format pills, proportional trim silhouette glyphs, typography spec strips, completeness badges, and live colophon previews",
                    "Redesigned Chapters, Chapter Heading, and Edit Block sheets with manuscript telemetry bars, live typeset chapter masthead previews, icon-labeled block style pills, and circular structural controls",
                    "Redesigned the fullscreen Print Proof inspector sub-screen with page zoom toggle, live section jumping, print desk telemetry, and refined grouped Jump and Export sheets plus a cleaner studio busy overlay"
                )
            ),
            ReleaseLogEntry(
                version = "2.1.7",
                date = "2027-01-02",
                highlights = listOf(
                    "Redesigned the Settings screen with a FolioPress identity hero card, live update status pill, studio telemetry strip, and quick Check Updates and What's New actions",
                    "Replaced the plain theme tabs with visual System, Light, and Dark miniature window preview cards",
                    "Upgraded Kindle reading paper selection to tactile Paperwhite, Sepia, and Night specimen cards",
                    "Added a segmented local storage bar visualizing library versus temporary cache usage, circular hairline icon badges, and preset/version value pills",
                    "Upgraded Author and Publisher defaults and Reset Preferences confirmations from alert dialogs to full-height modal bottom sheets with live imprint preview and focus-aware inputs"
                )
            ),
            ReleaseLogEntry(
                version = "2.1.1",
                date = "2027-01-02",
                highlights = listOf(
                    "Redesigned the Export screen with an elevated print proof desk, page kind badges, subtle reading progress bar, and unified navigator dock",
                    "Upgraded the Kindle preview with a cleaner reader chrome bar, chapter masthead, hairline scene breaks, and tap-to-jump chapter sheet",
                    "Replaced the print section dropdown with a full-height Jump to Section bottom sheet",
                    "Added a Publish Edition hub with miniature book cover, readiness pill, inline EPUB, PDF, and DOCX quick format selector, and a dedicated Latest Export card with labeled Save, Share, and Open actions",
                    "Polished the fullscreen print page inspector with edge-to-edge safe insets, circular controls, and bottom progress dock"
                )
            ),
            ReleaseLogEntry(
                version = "2.0.4",
                date = "2027-01-02",
                highlights = listOf(
                    "Fixed all bottom sheets opening at half height by skipping partial expansion so full sheet content is always displayed",
                    "Fixed keyboard focus and scrolling on bottom sheet text inputs so the active field stays clearly highlighted and visible while typing",
                    "Redesigned the Edit Write tab with a unified chapter navigator bar, quick chapter steppers, tactile manuscript paper card, and quick-insert dock",
                    "Redesigned the Edit Layout tab with a live typography specimen preview card, badge-styled preset cards, and icon-headed collapsible control sections"
                )
            ),
            ReleaseLogEntry(
                version = "1.9.8",
                date = "2027-01-02",
                highlights = listOf(
                    "Made every screen top bar steady and pinned so Books, Proofread, Edit, Export, and Settings always display the screen name",
                    "Redesigned the Proofread screen with an animated readiness score ring, editorial review status badge, and collapsible readability insights",
                    "Upgraded proofread suggestion cards with severity badges, clear rule titles, tinted inline diff previews, and smooth list item animations",
                    "Improved category filter pills, clean manuscript completion state, and empty manuscript placeholders"
                )
            ),
            ReleaseLogEntry(
                version = "1.9.2",
                date = "2027-01-02",
                highlights = listOf(
                    "Made the Books screen top bar steady and pinned while displaying the Books screen title and manuscript count pill",
                    "Redesigned all seven bottom sheets with a unified 28dp sheet shell, circular icon headers, close buttons, hairline dividers, and grounded action footers",
                    "Upgraded Import Manuscript and Book Info sheets with a live format preset spec card and a live miniature book cover preview",
                    "Upgraded Chapters and Edit Block sheets with numbered chapter badges, word counts, live character counters, scene break preview, and grouped structural actions",
                    "Upgraded Export Manuscript, Default Preset Picker, and What's New sheets with emphasized recommended format cards, trim badges, and clean bullet lists"
                )
            ),
            ReleaseLogEntry(
                version = "1.8.6",
                date = "2027-01-02",
                highlights = listOf(
                    "Redesigned the Books screen with an editorial active manuscript showcase card, live readiness progress bar, three-column metrics strip, and quick Edit and Export actions",
                    "Upgraded typographic book covers with tactile binding spine grooves, fore-edge paper detailing, subtle shadows, and four archival monochrome cover tones",
                    "Added a two-column gallery Shelf Grid view alongside List view with an animated switcher and inline library search",
                    "Redesigned the empty library screen with a fanned archival book cover trio and supported format badges",
                    "Added manuscript count subtitle in the Books top bar and a quick import footer card"
                )
            ),
            ReleaseLogEntry(
                version = "1.8.0",
                date = "2027-01-02",
                highlights = listOf(
                    "Replaced the bare settings sheet with a dedicated full-screen Settings experience using grouped monochrome cards",
                    "Added live System, Light, and Dark appearance switching with automatic status bar contrast updates",
                    "Added persisted defaults for format preset, auto-proofread on import, author and publisher info, print margin guides, and Kindle paper theme",
                    "Added storage overview with one-tap temporary cache clearing and preference reset",
                    "Moved release history into a clean What's New sheet with expandable older releases and added update status indicators"
                )
            ),
            ReleaseLogEntry(
                version = "1.7.2",
                date = "2027-01-02",
                highlights = listOf(
                    "Redesigned the app icon to the pure monochrome obsidian Typeset Manuscript and Bookmark mark matching the Modern Crisp Reader UI",
                    "Updated adaptive foreground, background, Android 13+ themed monochrome vector, and legacy launcher density icons"
                )
            ),
            ReleaseLogEntry(
                version = "1.7.0",
                date = "2027-01-02",
                highlights = listOf(
                    "Redesigned the app into a Modern Crisp Reader with pure monochrome light and obsidian dark surfaces, 16dp tonal cards, pill buttons, and 24dp bottom sheets",
                    "Standardized all UI icons across every screen and sheet to Material Rounded for a uniform modern look",
                    "Added collapsing large headers, animated sliding pill switchers for Write/Layout and Print/Kindle, and smooth animated tab transitions",
                    "Added miniature typographic book covers to the active hero card and library list on Books",
                    "Upgraded Print preview with horizontal swipe paging and tap-to-inspect fullscreen page view"
                )
            ),
            ReleaseLogEntry(
                version = "1.5.0",
                date = "2027-01-02",
                highlights = listOf(
                    "Rebuilt app UI with a flat Editorial Print Craft design using hairline dividers, tight 6-8dp corners, and zero drop shadows",
                    "Unified light and dark palettes around warm paper, carbon ink, and terracotta accent with refined Google Sans hierarchy",
                    "Simplified navigation with editorial underline tabs, quiet bottom bar indicator, subtle proofread dot, and top-bar Import",
                    "Streamlined Books, Proofread, Edit, and bottom sheets to remove nested cards, duplicate titles, stat pills, and generic copy",
                    "Replaced the fake dark Kindle tablet bezel with a clean hairline reading sheet and put print preview on a crisp proof desk"
                )
            ),
            ReleaseLogEntry(
                version = "1.3.2",
                date = "2027-01-02",
                highlights = listOf(
                    "Changed app typography across all screens to Google Sans (Regular, Medium, SemiBold, Bold, Italic)",
                    "Updated UI icons to Material Filled style with Regular-to-Filled states on navigation tabs and toggles"
                )
            ),
            ReleaseLogEntry(
                version = "1.2.6",
                date = "2027-01-02",
                highlights = listOf(
                    "Updated app icon to the Terracotta Folio redesign with adaptive, monochrome, and legacy density assets"
                )
            ),
            ReleaseLogEntry(
                version = "1.2.4",
                date = "2027-01-02",
                highlights = listOf(
                    "Redesigned all four tabs for a clean, paper-first layout with less visual clutter",
                    "Moved import options into a dedicated Import sheet with a quick library FAB and delete confirmations",
                    "Simplified Proofread with a compact summary header and collapsible manuscript stats",
                    "Turned Edit into a calm document sheet with bottom-sheet block editing, chapter manager, and collapsible margin controls",
                    "Aligned live print preview 1:1 with PDF export typography, added full-chapter Kindle preview, and added atomic saves with smooth slider debouncing"
                )
            ),
            ReleaseLogEntry(
                version = "1.0.2",
                date = "2027-01-02",
                highlights = listOf(
                    "Updated Gradle, Android Gradle Plugin, Kotlin, Compose BOM, and AndroidX libraries",
                    "Migrated layout sliders to Material 3 SliderState and fixed all Kotlin compiler warnings",
                    "Fixed locale-dependent formatting in manuscript margin analysis notes",
                    "Removed unused BouncyCastle TLS module and cleaned up obsolete mipmap qualifier"
                )
            ),
            ReleaseLogEntry(
                version = "1.0.0",
                date = "2027-01-02",
                highlights = listOf(
                    "Import Word (.docx), PDF (.pdf), RTF, and text manuscripts with automatic chapter detection",
                    "Proofread and auto-fix typos, repeated words, spacing defects, capitalization, and book typography",
                    "Format automatically for Kindle/KDP e-books, KDP print trims (6x9, 5x8, 5.5x8.5), and standard print manuscripts",
                    "Edit chapters, paragraphs, metadata, alignment, margins, fonts, and indentation manually with live preview",
                    "Export valid EPUB 3.0 e-books, print-ready PDFs, and formatted Word (.docx) manuscripts"
                )
            )
        )

        private val parser = Json { ignoreUnknownKeys = true }

        fun parseReleaseIfNewer(releaseJson: String, currentVersion: String): AppUpdateInfo? {
            val root = parser.parseToJsonElement(releaseJson).jsonObject
            val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (tag.isBlank()) return null

            val remoteVersion = tag.removePrefix("v").removePrefix("V")
            if (!isNewerVersion(remoteVersion, currentVersion)) return null

            val assets = root["assets"] as? JsonArray ?: return null
            val apkAsset = assets
                .mapNotNull { it as? JsonObject }
                .firstOrNull { asset ->
                    val name = asset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    name.endsWith(".apk", ignoreCase = true)
                } ?: return null

            val downloadUrl = apkAsset["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val assetName = apkAsset["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (downloadUrl.isBlank()) return null

            val notes = root["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val releaseUrl = root["html_url"]?.jsonPrimitive?.contentOrNull?.trim()
                .orEmpty()
                .ifBlank { RELEASES_PAGE_URL }

            return AppUpdateInfo(
                versionName = remoteVersion,
                tagName = tag,
                releaseNotes = notes,
                downloadUrl = downloadUrl,
                assetName = assetName,
                releaseUrl = releaseUrl
            )
        }

        fun isNewerVersion(remote: String, current: String): Boolean {
            val rParts = remote.removePrefix("v").removePrefix("V")
                .split(".")
                .map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
            val cParts = current.removePrefix("v").removePrefix("V")
                .split(".")
                .map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }

            val maxLen = maxOf(rParts.size, cParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val c = cParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }
    }
}
