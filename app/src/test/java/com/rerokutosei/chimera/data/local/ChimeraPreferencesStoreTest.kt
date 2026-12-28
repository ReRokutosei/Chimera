package com.rerokutosei.chimera.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesFileSerializer
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import com.rerokutosei.chimera.data.repository.ThemeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream

class ChimeraPreferencesStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun allPreferenceKeysAcrossFiveManagersHaveNoNameCollisions() {
        val allKeys: List<Preferences.Key<*>> =
            ThemeRepository.PreferencesKeys.allKeys +
                UserPreferencesManager.PreferencesKeys.allKeys +
                MosaicSettingsManager.Keys.allKeys +
                ImageSettingsManager.PreferencesKeys.allKeys +
                StitchSettingsManager.PreferencesKeys.allKeys +
                listOf(ChimeraPreferencesStore.MIGRATION_COMPLETED_KEY)

        val names = allKeys.map { it.name }
        val duplicates = names.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue("Duplicate DataStore preference keys found: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun migrationMergesAllFiveLegacyStoresWithoutDataLoss() = runBlocking {
        val legacyDir = tempFolder.newFolder("legacy_merge")
        val themeFile = writeLegacyFile(
            File(legacyDir, "theme_settings.preferences_pb"),
            preferencesOf(
                ThemeRepository.PreferencesKeys.DYNAMIC_COLOR to false,
                ThemeRepository.PreferencesKeys.THEME_MODE to 2,
                ThemeRepository.PreferencesKeys.SELECTED_COLOR_SCHEME to "kita"
            )
        )
        val userFile = writeLegacyFile(
            File(legacyDir, "user_preferences.preferences_pb"),
            preferencesOf(UserPreferencesManager.PreferencesKeys.FIRST_LAUNCH to false)
        )
        val mosaicFile = writeLegacyFile(
            File(legacyDir, "mosaic_settings.preferences_pb"),
            preferencesOf(
                MosaicSettingsManager.Keys.TOOL to "BLUR",
                MosaicSettingsManager.Keys.BLUR_RADIUS to 32
            )
        )
        val imageFile = writeLegacyFile(
            File(legacyDir, "image_settings.preferences_pb"),
            preferencesOf(
                ImageSettingsManager.PreferencesKeys.OUTPUT_IMAGE_FORMAT to 2,
                ImageSettingsManager.PreferencesKeys.OUTPUT_IMAGE_QUALITY to 92
            )
        )
        val stitchFile = writeLegacyFile(
            File(legacyDir, "stitch_settings.preferences_pb"),
            preferencesOf(
                StitchSettingsManager.PreferencesKeys.STITCH_MODE to "DIRECT_HORIZONTAL",
                StitchSettingsManager.PreferencesKeys.CUT_ROWS to 3,
                StitchSettingsManager.PreferencesKeys.CUT_COLS to 4,
                StitchSettingsManager.PreferencesKeys.MULTI_THREAD_ENABLED to true
            )
        )

        val legacyFiles = listOf(themeFile, userFile, mosaicFile, imageFile, stitchFile)
        val unifiedFile = File(legacyDir, "chimera_preferences.preferences_pb")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                migrations = listOf(ChimeraPreferencesStore.LegacyStoresMigration { legacyFiles }),
                scope = scope,
                produceFile = { unifiedFile }
            )

            val migrated = dataStore.data.first()
            assertEquals(false, migrated[ThemeRepository.PreferencesKeys.DYNAMIC_COLOR])
            assertEquals(2, migrated[ThemeRepository.PreferencesKeys.THEME_MODE])
            assertEquals("kita", migrated[ThemeRepository.PreferencesKeys.SELECTED_COLOR_SCHEME])
            assertEquals(false, migrated[UserPreferencesManager.PreferencesKeys.FIRST_LAUNCH])
            assertEquals("BLUR", migrated[MosaicSettingsManager.Keys.TOOL])
            assertEquals(32, migrated[MosaicSettingsManager.Keys.BLUR_RADIUS])
            assertEquals(2, migrated[ImageSettingsManager.PreferencesKeys.OUTPUT_IMAGE_FORMAT])
            assertEquals(92, migrated[ImageSettingsManager.PreferencesKeys.OUTPUT_IMAGE_QUALITY])
            assertEquals("DIRECT_HORIZONTAL", migrated[StitchSettingsManager.PreferencesKeys.STITCH_MODE])
            assertEquals(3, migrated[StitchSettingsManager.PreferencesKeys.CUT_ROWS])
            assertEquals(4, migrated[StitchSettingsManager.PreferencesKeys.CUT_COLS])
            assertEquals(true, migrated[StitchSettingsManager.PreferencesKeys.MULTI_THREAD_ENABLED])
            assertEquals(true, migrated[ChimeraPreferencesStore.MIGRATION_COMPLETED_KEY])
            legacyFiles.forEach { file ->
                assertFalse("Legacy file should be cleaned up: ${file.name}", file.exists())
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun migrationNeverOverwritesExistingValuesInUnifiedStore() = runBlocking {
        val dir = tempFolder.newFolder("legacy_preserve")
        val stitchFile = writeLegacyFile(
            File(dir, "stitch_settings.preferences_pb"),
            preferencesOf(
                StitchSettingsManager.PreferencesKeys.IMAGE_SPACING to 12,
                StitchSettingsManager.PreferencesKeys.CUT_ROWS to 5
            )
        )
        val migration = ChimeraPreferencesStore.LegacyStoresMigration { listOf(stitchFile) }
        val existingData = preferencesOf(
            StitchSettingsManager.PreferencesKeys.IMAGE_SPACING to 48
        )

        assertTrue(migration.shouldMigrate(existingData))
        val result = migration.migrate(existingData)
        assertEquals(48, result[StitchSettingsManager.PreferencesKeys.IMAGE_SPACING])
        assertEquals(5, result[StitchSettingsManager.PreferencesKeys.CUT_ROWS])
        assertEquals(true, result[ChimeraPreferencesStore.MIGRATION_COMPLETED_KEY])
        assertFalse(migration.shouldMigrate(result))
    }

    @Test
    fun migrationSafelyIgnoresCorruptedAndMissingLegacyFiles() = runBlocking {
        val dir = tempFolder.newFolder("legacy_corrupt")
        val corruptedFile = File(dir, "theme_settings.preferences_pb").apply {
            writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x7F))
        }
        val missingFile = File(dir, "user_preferences.preferences_pb")
        val validFile = writeLegacyFile(
            File(dir, "image_settings.preferences_pb"),
            preferencesOf(ImageSettingsManager.PreferencesKeys.OUTPUT_IMAGE_QUALITY to 77)
        )

        val migration = ChimeraPreferencesStore.LegacyStoresMigration {
            listOf(corruptedFile, missingFile, validFile)
        }
        val result = migration.migrate(emptyPreferences())
        assertEquals(77, result[ImageSettingsManager.PreferencesKeys.OUTPUT_IMAGE_QUALITY])
        assertEquals(true, result[ChimeraPreferencesStore.MIGRATION_COMPLETED_KEY])
    }

    @Test
    fun shouldMigrateReturnsFalseWhenNoLegacyFilesExist() = runBlocking {
        val dir = tempFolder.newFolder("fresh_install")
        val migration = ChimeraPreferencesStore.LegacyStoresMigration {
            listOf(File(dir, "theme_settings.preferences_pb"))
        }
        assertFalse(migration.shouldMigrate(emptyPreferences()))
    }

    private suspend fun writeLegacyFile(file: File, preferences: Preferences): File {
        FileOutputStream(file).use { output ->
            PreferencesFileSerializer.writeTo(preferences, output)
        }
        return file
    }
}
