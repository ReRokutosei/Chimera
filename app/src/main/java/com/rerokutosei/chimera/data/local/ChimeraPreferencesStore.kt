/*
 * Chimera is an image stitching tool
 * Copyright (c) 2025 ReRokutosei
 *
 * Licensed under the GNU General Public License v3.0 (the "License");
 * you may redistribute and/or modify this program under the terms of the GNU
 * General Public License as published by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.en.html>.
 */

package com.rerokutosei.chimera.data.local

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesFileSerializer
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.FileInputStream
import java.io.IOException

/**
 * 统一的 Preferences DataStore 与旧版 5 份 DataStore 无损合入迁移
 */
internal object ChimeraPreferencesStore {
    const val STORE_NAME = "chimera_preferences"

    val LEGACY_STORE_NAMES = listOf(
        "theme_settings",
        "user_preferences",
        "mosaic_settings",
        "image_settings",
        "stitch_settings"
    )

    val MIGRATION_COMPLETED_KEY = booleanPreferencesKey("_chimera_legacy_migrated_v1")

    class LegacyStoresMigration(
        private val legacyFilesProvider: () -> List<File>
    ) : DataMigration<Preferences> {

        constructor(context: Context) : this(
            legacyFilesProvider = {
                LEGACY_STORE_NAMES.map { name -> context.preferencesDataStoreFile(name) }
            }
        )

        private var migratedFiles: List<File> = emptyList()

        override suspend fun shouldMigrate(currentData: Preferences): Boolean {
            if (currentData[MIGRATION_COMPLETED_KEY] == true) return false
            return legacyFilesProvider().any { it.isFile }
        }

        override suspend fun migrate(currentData: Preferences): Preferences {
            val merged = emptyPreferences().toMutablePreferences()
            val filesToCleanUp = mutableListOf<File>()

            for (legacyFile in legacyFilesProvider()) {
                if (!legacyFile.isFile) continue
                val legacyPrefs = readLegacyPreferencesSafely(legacyFile)
                if (legacyPrefs != null) {
                    merged += legacyPrefs
                    filesToCleanUp += legacyFile
                }
            }

            // 保留新 store 已有值，绝不被旧文件内容覆盖
            merged += currentData
            merged[MIGRATION_COMPLETED_KEY] = true
            migratedFiles = filesToCleanUp
            return merged.toPreferences()
        }

        override suspend fun cleanUp() {
            val files = migratedFiles
            migratedFiles = emptyList()
            files.forEach { file ->
                try {
                    if (file.isFile) {
                        file.delete()
                    }
                } catch (_: SecurityException) {
                    // 旧文件删除失败不影响已落盘的新配置
                }
            }
        }

        private suspend fun readLegacyPreferencesSafely(file: File): Preferences? {
            return try {
                FileInputStream(file).use { input ->
                    PreferencesFileSerializer.readFrom(input)
                }
            } catch (_: IOException) {
                null
            } catch (_: CorruptionException) {
                null
            } catch (_: SecurityException) {
                null
            }
        }
    }
}

internal val Context.chimeraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = ChimeraPreferencesStore.STORE_NAME,
    produceMigrations = { context ->
        listOf(ChimeraPreferencesStore.LegacyStoresMigration(context))
    }
)

internal fun DataStore<Preferences>.safeData(): Flow<Preferences> =
    data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

internal fun <T> DataStore<Preferences>.getPref(
    key: Preferences.Key<T>,
    default: T
): Flow<T> = safeData().map { preferences ->
    preferences[key] ?: default
}

internal suspend fun <T> DataStore<Preferences>.setPref(
    key: Preferences.Key<T>,
    value: T
) {
    edit { preferences ->
        preferences[key] = value
    }
}
