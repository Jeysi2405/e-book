package com.foliopress.app.data

import com.foliopress.app.domain.PublishingPreset
import com.foliopress.app.engine.SampleManuscriptFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ManuscriptRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun saveAndReadProjects_writesAtomicallyAndSkipsCorruptJson() {
        val dir = tempFolder.newFolder("manuscripts")
        val p1 = SampleManuscriptFactory.createSample(PublishingPreset.KDP_PRINT_6X9)
        val p2 = SampleManuscriptFactory.createSample(PublishingPreset.KINDLE_KDP_EBOOK)
            .copy(updatedAtEpochMs = p1.updatedAtEpochMs + 1000L)

        ManuscriptRepository.saveProjectToDirectory(dir, p1)
        ManuscriptRepository.saveProjectToDirectory(dir, p2)

        // Overwrite p1 atomically and verify no leftover .tmp files exist
        val updatedP1 = p1.copy(
            metadata = p1.metadata.copy(title = "Updated Atlas"),
            updatedAtEpochMs = p2.updatedAtEpochMs + 2000L
        )
        ManuscriptRepository.saveProjectToDirectory(dir, updatedP1)

        val tmpFiles = dir.listFiles { f -> f.name.endsWith(".tmp") }.orEmpty()
        assertTrue("Atomic save should leave no .tmp files", tmpFiles.isEmpty())

        // Write a corrupted JSON alongside valid files
        File(dir, "broken.json").writeText("{not valid json")

        val (loaded, corruptedCount) = ManuscriptRepository.readProjectsFromDirectory(dir)
        assertEquals(2, loaded.size)
        assertEquals(1, corruptedCount)
        assertEquals("Updated Atlas", loaded.first().metadata.title)
        assertFalse(loaded.any { it.id == "broken" })
    }

    @Test
    fun sanitizeFileName_cleansSpecialCharactersAndHandlesBlank() {
        assertEquals("The_Clockmaker_s_Atlas", ManuscriptRepository.sanitizeFileName("The Clockmaker's Atlas!"))
        assertEquals("FolioPress_Book", ManuscriptRepository.sanitizeFileName("   ///   "))
    }

    @Test
    fun storageStatsAndCacheClearing_countsSavedBooksAndClearsOnlyCache() {
        val manuscriptsDir = tempFolder.newFolder("saved_manuscripts")
        val exportsDir = tempFolder.newFolder("cached_exports")
        val updatesDir = tempFolder.newFolder("cached_updates")

        val sample = SampleManuscriptFactory.createSample(PublishingPreset.KDP_PRINT_6X9)
        ManuscriptRepository.saveProjectToDirectory(manuscriptsDir, sample)
        File(exportsDir, "book.pdf").writeBytes(ByteArray(2048))
        File(updatesDir, "FolioPress-v1.8.0.apk").writeBytes(ByteArray(4096))

        val before = ManuscriptRepository.computeStorageStats(manuscriptsDir, listOf(exportsDir, updatesDir))
        assertEquals(1, before.manuscriptCount)
        assertTrue(before.manuscriptBytes > 0L)
        assertEquals(2, before.cacheFileCount)
        assertEquals(6144L, before.cacheBytes)

        val freed = ManuscriptRepository.clearDirectories(listOf(exportsDir, updatesDir))
        assertEquals(6144L, freed)

        val after = ManuscriptRepository.computeStorageStats(manuscriptsDir, listOf(exportsDir, updatesDir))
        assertEquals(1, after.manuscriptCount)
        assertEquals(0, after.cacheFileCount)
        assertEquals(0L, after.cacheBytes)
    }
}
