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

import android.net.Uri
import androidx.compose.runtime.compositionLocalOf

enum class DemoScene {
    STITCH,
    SPLIT,
    MOSAIC,
    SETTINGS
}

data class DemoLaunchConfig(
    val scene: DemoScene = DemoScene.STITCH,
    val imageCount: Int = 4,
    val autoRun: Boolean = false
)

data class DemoLaunchRequest(
    val config: DemoLaunchConfig? = null,
    val imageUris: List<Uri> = emptyList(),
    val consume: () -> Unit = {}
)

val LocalDemoLaunchRequest = compositionLocalOf { DemoLaunchRequest() }
