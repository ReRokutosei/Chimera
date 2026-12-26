package com.t8rin.embeddedpicker.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.t8rin.embeddedpicker.R
import com.t8rin.embeddedpicker.data.AndroidMediaRetriever
import com.t8rin.embeddedpicker.domain.model.AllowedMedia
import com.t8rin.embeddedpicker.presentation.components.GridColumnMenuButton
import com.t8rin.embeddedpicker.presentation.components.MediaPickerRootContent

class MediaPickerActivity : ComponentActivity() {

    private lateinit var viewModel: MediaPickerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val allowMultiple = intent.getBooleanExtra("allowMultiple", false)
        val maxSelection = intent.getIntExtra("maxSelection", -1).takeIf { it > 0 }

        val retriever = AndroidMediaRetriever(applicationContext)
        viewModel = ViewModelProvider(
            this,
            MediaPickerViewModel.Factory(retriever)
        )[MediaPickerViewModel::class.java]
        viewModel.init(
            allowedMedia = AllowedMedia.Photos(),
            allowMultiple = allowMultiple,
            maxSelection = maxSelection
        )

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MediaPickerApp(allowMultiple)
                }
            }
        }
    }

    @Composable
    private fun MediaPickerApp(allowMultiple: Boolean) {
        val albumsState by viewModel.albumsState.collectAsStateWithLifecycle()
        val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
        val groupedMedia by viewModel.groupedMedia.collectAsStateWithLifecycle()
        val selectedAlbumId by viewModel.selectedAlbumId.collectAsStateWithLifecycle()
        val searchKeyword by viewModel.searchKeyword.collectAsStateWithLifecycle()
        val displayOptions by viewModel.displayOptions.collectAsStateWithLifecycle()
        val columnCount by viewModel.columnCount.collectAsStateWithLifecycle()

        LaunchedEffect(viewModel) {
            viewModel.observeMediaChanges().collect {
                viewModel.refresh()
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (allowMultiple) R.string.pick_multiple_media else R.string.pick_single_media
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { finish() }) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_arrow_back),
                            contentDescription = stringResource(R.string.close)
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
                onMediaSelected = { media ->
                    sendMediaAsResult(media.map { it.uri.toUri() })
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
