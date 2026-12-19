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

package com.rerokutosei.chimera.ui.mosaic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
class MosaicNavigator(
    val openEmpty: () -> Unit = {},
    val openWithBitmap: (Bitmap) -> Unit = {},
    val openWithUri: (Uri) -> Unit = {}
)

@Immutable
data class IncomingMosaicRequest(
    val uri: Uri? = null,
    val consume: () -> Unit = {}
)

val LocalMosaicNavigator = staticCompositionLocalOf { MosaicNavigator() }

val LocalIncomingMosaicRequest = staticCompositionLocalOf { IncomingMosaicRequest() }
