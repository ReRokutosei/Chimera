/*
 * Chimera is an image stitching tool
 * Copyright (c) 2025 ReRokutosei
 *
 * Licensed under the GNU General Public License v3.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.en.html>.
 */

package com.rerokutosei.chimera.ui.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.utils.common.ToastUtil
import com.t8rin.embeddedpicker.data.AndroidMediaRetriever
import com.t8rin.embeddedpicker.domain.model.AllowedMedia
import com.t8rin.embeddedpicker.permissions.MediaAccessPermissions
import com.t8rin.embeddedpicker.presentation.MediaPickerViewModel
import com.t8rin.embeddedpicker.presentation.components.GridColumnMenuButton
import com.t8rin.embeddedpicker.presentation.components.MediaPickerRootContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmbeddedPickerDialog(
    onImagesSelected: (List<android.net.Uri>) -> Unit,
    onDismiss: () -> Unit,
    allowMultiple: Boolean = true,
    maxSelection: Int? = null
) {
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var hasPermission by remember {
        mutableStateOf(MediaAccessPermissions.accessLevel(context).isGranted)
    }
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = MediaAccessPermissions.accessLevel(context).isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            requestPermissionLauncher.launch(MediaAccessPermissions.permissionsForRequest())
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null
    ) {
        if (hasPermission) {
            EmbeddedPickerContent(
                allowMultiple = allowMultiple,
                maxSelection = maxSelection,
                onImagesSelected = onImagesSelected,
                onDismiss = onDismiss
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.storage_permission_required))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmbeddedPickerContent(
    allowMultiple: Boolean,
    maxSelection: Int?,
    onImagesSelected: (List<android.net.Uri>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val viewModelStore = remember { ViewModelStore() }
    val viewModel = remember {
        val retriever = AndroidMediaRetriever(context.applicationContext)
        ViewModelProvider(
            viewModelStore,
            MediaPickerViewModel.Factory(retriever)
        )[MediaPickerViewModel::class.java].apply {
            init(
                allowedMedia = AllowedMedia.Photos(),
                allowMultiple = allowMultiple,
                maxSelection = maxSelection
            )
        }
    }

    DisposableEffect(viewModelStore) {
        onDispose {
            viewModelStore.clear()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.observeMediaChanges().collect {
            viewModel.refresh()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.maxSelectionEvents.collect { limit ->
            ToastUtil.showShort(
                context,
                resources.getString(com.t8rin.embeddedpicker.R.string.max_selection_reached, limit)
            )
        }
    }

    val albumsState by viewModel.albumsState.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val groupedMedia by viewModel.groupedMedia.collectAsStateWithLifecycle()
    val selectedAlbumId by viewModel.selectedAlbumId.collectAsStateWithLifecycle()
    val searchKeyword by viewModel.searchKeyword.collectAsStateWithLifecycle()
    val displayOptions by viewModel.displayOptions.collectAsStateWithLifecycle()
    val columnCount by viewModel.columnCount.collectAsStateWithLifecycle()

    val isLoading = albumsState.isLoading || mediaState.isLoading
    val hasContent = albumsState.albums.isNotEmpty() || mediaState.media.isNotEmpty()

    if (isLoading && !hasContent) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            ContainedLoadingIndicator()
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (allowMultiple) {
                                com.t8rin.embeddedpicker.R.string.pick_multiple_media
                            } else {
                                com.t8rin.embeddedpicker.R.string.pick_single_media
                            }
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_arrow_back),
                            contentDescription = stringResource(com.t8rin.embeddedpicker.R.string.close)
                        )
                    }
                },
                actions = {
                    GridColumnMenuButton(
                        currentColumns = columnCount,
                        onSelectColumns = viewModel::setColumnCount
                    )
                }
            )

            MediaPickerRootContent(
                albumsState = albumsState,
                mediaState = mediaState,
                groupedMedia = groupedMedia,
                selectedAlbumId = selectedAlbumId,
                searchKeyword = searchKeyword,
                displayOptions = displayOptions,
                columnCount = columnCount,
                allowMultiple = allowMultiple,
                onMediaSelected = { mediaList ->
                    val uris = mediaList.map { it.uri.toUri() }
                    onImagesSelected(uris)
                    onDismiss()
                },
                onAlbumSelected = viewModel::getAlbum,
                onMediaClick = viewModel::selectMedia,
                onToggleGroup = viewModel::toggleGroupSelection,
                onClearSelection = viewModel::clearSelection,
                onSearchKeywordChange = viewModel::setSearchKeyword,
                onOrderChange = viewModel::setOrder,
                onGroupingChange = viewModel::setGrouping,
                onColumnCountChange = viewModel::setColumnCount,
                onRetry = viewModel::refresh
            )
        }
    }
}
