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

package com.rerokutosei.chimera.demo

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object DemoModeLoader {
    private const val EXTRA_DEMO = "demo"
    private const val EXTRA_SCENE = "demo_scene"
    private const val EXTRA_COUNT = "demo_count"
    private const val EXTRA_AUTO_RUN = "demo_auto_run"
    private const val ASSET_DIR = "demo"

    fun parseConfig(intent: Intent?): DemoLaunchConfig? {
        if (intent == null || !intent.getBooleanExtra(EXTRA_DEMO, false)) return null
        val scene = when (intent.getStringExtra(EXTRA_SCENE)?.lowercase()) {
            "split", "cut" -> DemoScene.SPLIT
            "mosaic" -> DemoScene.MOSAIC
            "settings" -> DemoScene.SETTINGS
            else -> DemoScene.STITCH
        }
        val defaultCount = when (scene) {
            DemoScene.STITCH -> 4
            DemoScene.SPLIT, DemoScene.MOSAIC -> 1
            DemoScene.SETTINGS -> 0
        }
        val count = intent.getIntExtra(EXTRA_COUNT, defaultCount).coerceIn(0, 7)
        val autoRun = intent.getBooleanExtra(EXTRA_AUTO_RUN, false)
        return DemoLaunchConfig(
            scene = scene,
            imageCount = count,
            autoRun = autoRun
        )
    }

    suspend fun loadDemoUris(context: Context, count: Int): List<Uri> = withContext(Dispatchers.IO) {
        if (count <= 0) return@withContext emptyList()
        val assetNames = context.assets.list(ASSET_DIR)
            ?.filter { it.endsWith(".webp") }
            ?.sorted()
            ?.take(count)
            .orEmpty()
        if (assetNames.isEmpty()) return@withContext emptyList()

        val outDir = File(context.cacheDir, "demo_assets").apply { mkdirs() }
        assetNames.map { name ->
            val target = File(outDir, name)
            if (!target.exists() || target.length() == 0L) {
                context.assets.open("$ASSET_DIR/$name").use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            Uri.fromFile(target)
        }
    }
}
