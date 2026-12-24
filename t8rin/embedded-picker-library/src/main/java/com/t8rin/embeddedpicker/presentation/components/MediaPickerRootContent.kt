package com.t8rin.embeddedpicker.presentation.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.t8rin.embeddedpicker.R
import com.t8rin.embeddedpicker.domain.model.AlbumsState
import com.t8rin.embeddedpicker.domain.model.Media
import com.t8rin.embeddedpicker.domain.model.MediaDisplayOptions
import com.t8rin.embeddedpicker.domain.model.MediaGroup
import com.t8rin.embeddedpicker.domain.model.MediaGrouping
import com.t8rin.embeddedpicker.domain.model.MediaOrder
import com.t8rin.embeddedpicker.domain.model.MediaState
import com.t8rin.embeddedpicker.icons.BrokenImageAlt
import com.t8rin.embeddedpicker.permissions.MediaAccessLevel
import com.t8rin.embeddedpicker.permissions.MediaAccessPermissions

@Composable
fun MediaPickerRootContent(
    albumsState: AlbumsState,
    mediaState: MediaState,
    groupedMedia: List<MediaGroup>,
    selectedAlbumId: Long,
    searchKeyword: String,
    displayOptions: MediaDisplayOptions,
    columnCount: Int,
    allowMultiple: Boolean,
    onMediaSelected: (List<Media>) -> Unit,
    onAlbumSelected: (Long) -> Unit,
    onMediaClick: (Media) -> Unit,
    onToggleGroup: (List<Media>) -> Unit,
    onClearSelection: () -> Unit,
    onSearchKeywordChange: (String) -> Unit,
    onOrderChange: (MediaOrder) -> Unit,
    onGroupingChange: (MediaGrouping) -> Unit,
    onColumnCountChange: (Int) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onPermissionLevelChanged: (MediaAccessLevel) -> Unit = {}
) {
    val context = LocalContext.current
    var accessLevel by remember {
        mutableStateOf(MediaAccessPermissions.accessLevel(context))
    }

    val refreshPermission: () -> Unit = {
        val next = MediaAccessPermissions.accessLevel(context)
        if (next != accessLevel) {
            accessLevel = next
            onPermissionLevelChanged(next)
            if (next.isGranted) {
                onRetry()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshPermission()
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val next = MediaAccessPermissions.accessLevel(context)
        accessLevel = next
        onPermissionLevelChanged(next)
        if (next.isGranted) {
            onRetry()
        }
    }

    AnimatedContent(
        targetState = accessLevel.isGranted,
        modifier = modifier.fillMaxSize(),
        label = "PermissionRootTransition"
    ) { havePermissions ->
        if (havePermissions) {
            MediaPickerHavePermissions(
                albumsState = albumsState,
                mediaState = mediaState,
                groupedMedia = groupedMedia,
                selectedAlbumId = selectedAlbumId,
                searchKeyword = searchKeyword,
                displayOptions = displayOptions,
                columnCount = columnCount,
                allowMultiple = allowMultiple,
                accessLevel = accessLevel,
                onRequestMoreAccess = {
                    requestPermissionLauncher.launch(MediaAccessPermissions.permissionsForRequest())
                },
                onAlbumSelected = onAlbumSelected,
                onMediaClick = onMediaClick,
                onToggleGroup = onToggleGroup,
                onClearSelection = onClearSelection,
                onMediaSelected = onMediaSelected,
                onSearchKeywordChange = onSearchKeywordChange,
                onOrderChange = onOrderChange,
                onGroupingChange = onGroupingChange,
                onColumnCountChange = onColumnCountChange,
                onRetry = onRetry
            )
        } else {
            PermissionDeniedScreen(
                onRequestPermission = {
                    requestPermissionLauncher.launch(MediaAccessPermissions.permissionsForRequest())
                }
            )
        }
    }
}

@Composable
internal fun PermissionDeniedScreen(
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = BrokenImageAlt,
            contentDescription = null,
            modifier = Modifier.size(108.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.no_permissions),
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRequestPermission
        ) {
            Text(stringResource(id = R.string.request))
        }
    }
}
