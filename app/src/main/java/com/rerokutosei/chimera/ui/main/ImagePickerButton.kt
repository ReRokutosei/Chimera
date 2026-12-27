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

package com.rerokutosei.chimera.ui.main

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.utils.common.ToastUtil
import com.t8rin.embeddedpicker.permissions.MediaAccessPermissions

@Composable
fun rememberImagePickerLauncher(
    context: Context,
    isPageEntered: Boolean,
    isDataLoaded: Boolean,
    useSafPicker: Boolean,
    useEmbeddedPicker: Boolean,
    onImagesSelected: (List<android.net.Uri>) -> Unit,
    showEmbeddedPicker: () -> Unit,
): () -> Unit {
    val safPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            onImagesSelected(uris)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(999)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImagesSelected(uris)
        }
    }

    val embeddedPickerPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (MediaAccessPermissions.accessLevel(context).isGranted) {
            showEmbeddedPicker()
        } else {
            ToastUtil.showShort(context, context.getString(R.string.storage_permission_required))
        }
    }

    val hasEmbeddedPickerPermission = MediaAccessPermissions.accessLevel(context).isGranted

    return {
        if (isPageEntered && isDataLoaded) {
            when {
                useSafPicker -> {
                    safPickerLauncher.launch(arrayOf("image/*"))
                }

                useEmbeddedPicker -> {
                    if (hasEmbeddedPickerPermission) {
                        showEmbeddedPicker()
                    } else {
                        embeddedPickerPermissionLauncher.launch(
                            MediaAccessPermissions.permissionsForRequest()
                        )
                    }
                }

                !ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context) -> {
                    if (hasEmbeddedPickerPermission) {
                        showEmbeddedPicker()
                    } else {
                        embeddedPickerPermissionLauncher.launch(
                            MediaAccessPermissions.permissionsForRequest()
                        )
                    }
                }

                ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context) -> {
                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }

                else -> {
                    safPickerLauncher.launch(arrayOf("image/*"))
                }
            }
        }
    }
}
