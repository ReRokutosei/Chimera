package com.t8rin.embeddedpicker.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.t8rin.embeddedpicker.domain.MediaRetriever
import com.t8rin.embeddedpicker.domain.model.Album
import com.t8rin.embeddedpicker.domain.model.AlbumsState
import com.t8rin.embeddedpicker.domain.model.AllowedMedia
import com.t8rin.embeddedpicker.domain.model.Media
import com.t8rin.embeddedpicker.domain.model.MediaDisplayOptions
import com.t8rin.embeddedpicker.domain.model.MediaGroup
import com.t8rin.embeddedpicker.domain.model.MediaGrouping
import com.t8rin.embeddedpicker.domain.model.MediaGroupingUtils
import com.t8rin.embeddedpicker.domain.model.MediaOrder
import com.t8rin.embeddedpicker.domain.model.MediaState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MediaPickerViewModel(
    private val mediaRetriever: MediaRetriever
) : ViewModel() {

    private val _albumsState = MutableStateFlow(AlbumsState())
    val albumsState: StateFlow<AlbumsState> = _albumsState.asStateFlow()

    private val _mediaState = MutableStateFlow(MediaState())
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    private val _selectedAlbumId = MutableStateFlow(Album.ALL_ID)
    val selectedAlbumId: StateFlow<Long> = _selectedAlbumId.asStateFlow()

    private val _searchKeyword = MutableStateFlow("")
    val searchKeyword: StateFlow<String> = _searchKeyword.asStateFlow()

    private val _displayOptions = MutableStateFlow(MediaDisplayOptions())
    val displayOptions: StateFlow<MediaDisplayOptions> = _displayOptions.asStateFlow()

    private val _columnCount = MutableStateFlow(0) // 0 = adaptive (min 100.dp)
    val columnCount: StateFlow<Int> = _columnCount.asStateFlow()

    private val _maxSelectionEvents = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    val maxSelectionEvents: SharedFlow<Int> = _maxSelectionEvents.asSharedFlow()

    val groupedMedia: StateFlow<List<MediaGroup>> = combine(
        _mediaState,
        _searchKeyword,
        _displayOptions
    ) { state, keyword, options ->
        MediaGroupingUtils.filterSortAndGroup(
            media = state.media,
            searchKeyword = keyword,
            displayOptions = options
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var allowedMedia: AllowedMedia = AllowedMedia.Photos()
    private var allowMultiple: Boolean = true
    private var maxSelection: Int? = null
    private var initialized = false

    private var albumsJob: Job? = null
    private var mediaJob: Job? = null

    fun init(
        allowedMedia: AllowedMedia,
        allowMultiple: Boolean = true,
        maxSelection: Int? = null
    ) {
        val configChanged = this.allowedMedia != allowedMedia ||
            this.allowMultiple != allowMultiple ||
            this.maxSelection != maxSelection
        this.allowedMedia = allowedMedia
        this.allowMultiple = allowMultiple
        this.maxSelection = maxSelection
        if (!initialized || configChanged) {
            initialized = true
            loadAlbums(isRefresh = false)
            loadMedia(albumId = _selectedAlbumId.value, isRefresh = false)
        }
    }

    fun refresh() {
        val hasAlbums = _albumsState.value.albums.isNotEmpty()
        val hasMedia = _mediaState.value.media.isNotEmpty()
        loadAlbums(isRefresh = hasAlbums)
        loadMedia(albumId = _selectedAlbumId.value, isRefresh = hasMedia)
    }

    fun getAlbum(albumId: Long) {
        if (_selectedAlbumId.value == albumId && _mediaState.value.error.isEmpty()) return
        _selectedAlbumId.value = albumId
        val hasExisting = _mediaState.value.media.isNotEmpty()
        loadMedia(albumId = albumId, isRefresh = hasExisting)
    }

    fun setSearchKeyword(keyword: String) {
        _searchKeyword.value = keyword
    }

    fun setOrder(order: MediaOrder) {
        _displayOptions.update { it.copy(order = order) }
    }

    fun setGrouping(grouping: MediaGrouping) {
        _displayOptions.update { it.copy(grouping = grouping) }
    }

    fun setColumnCount(columns: Int) {
        _columnCount.value = if (columns == 0) 0 else columns.coerceIn(1, 6)
    }

    fun observeMediaChanges() = mediaRetriever.observeMediaChanges()

    private fun loadAlbums(isRefresh: Boolean) {
        albumsJob?.cancel()
        albumsJob = viewModelScope.launch {
            _albumsState.update {
                it.copy(
                    isLoading = !isRefresh && it.albums.isEmpty(),
                    error = ""
                )
            }
            try {
                mediaRetriever.getAlbums().collect { albums ->
                    _albumsState.update {
                        it.copy(
                            isLoading = false,
                            albums = albums,
                            error = ""
                        )
                    }
                    // If the previously selected album no longer exists, fall back to All.
                    val current = _selectedAlbumId.value
                    if (current != Album.ALL_ID && albums.none { it.id == current }) {
                        _selectedAlbumId.value = Album.ALL_ID
                        loadMedia(albumId = Album.ALL_ID, isRefresh = _mediaState.value.media.isNotEmpty())
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _albumsState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message.orEmpty().ifBlank { "Failed to load albums" }
                    )
                }
            }
        }
    }

    private fun loadMedia(albumId: Long, isRefresh: Boolean) {
        mediaJob?.cancel()
        mediaJob = viewModelScope.launch {
            _mediaState.update {
                val showFullLoading = !isRefresh && it.media.isEmpty()
                it.copy(
                    isLoading = showFullLoading,
                    isRefreshing = !showFullLoading,
                    error = ""
                )
            }
            try {
                mediaRetriever.getMedia(albumId, allowedMedia).collect { media ->
                    _mediaState.update { state ->
                        val availableIds = media.asSequence().map { it.id }.toHashSet()
                        val keptSelection = if (albumId == Album.ALL_ID) {
                            state.selectedMedia.filter { it.id in availableIds }
                        } else {
                            state.selectedMedia
                        }
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            media = media,
                            selectedMedia = keptSelection,
                            error = ""
                        )
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _mediaState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = e.message.orEmpty().ifBlank { "Failed to load media" }
                    )
                }
            }
        }
    }

    fun selectMedia(media: Media) {
        _mediaState.update { state ->
            val current = state.selectedMedia
            val exists = current.any { it.id == media.id }
            val updated = when {
                exists -> current.filterNot { it.id == media.id }
                !allowMultiple -> listOf(media)
                maxSelection != null && current.size >= maxSelection!! -> {
                    _maxSelectionEvents.tryEmit(maxSelection!!)
                    current
                }
                else -> current + media
            }
            state.copy(selectedMedia = updated)
        }
    }

    fun toggleGroupSelection(items: List<Media>) {
        if (!allowMultiple || items.isEmpty()) return
        _mediaState.update { state ->
            val current = state.selectedMedia
            val currentIds = current.asSequence().map { it.id }.toHashSet()
            val allSelected = items.all { it.id in currentIds }
            val updated = if (allSelected) {
                val removeIds = items.asSequence().map { it.id }.toHashSet()
                current.filterNot { it.id in removeIds }
            } else {
                val remaining = items.filter { it.id !in currentIds }
                val limit = maxSelection
                if (limit == null) {
                    current + remaining
                } else {
                    val slots = (limit - current.size).coerceAtLeast(0)
                    if (slots < remaining.size) {
                        _maxSelectionEvents.tryEmit(limit)
                    }
                    current + remaining.take(slots)
                }
            }
            state.copy(selectedMedia = updated)
        }
    }

    fun clearSelection() {
        _mediaState.update { it.copy(selectedMedia = emptyList()) }
    }

    fun clearSearchAndSelection() {
        _searchKeyword.value = ""
        _mediaState.update { it.copy(selectedMedia = emptyList()) }
    }

    class Factory(
        private val mediaRetriever: MediaRetriever
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MediaPickerViewModel(mediaRetriever) as T
        }
    }
}
