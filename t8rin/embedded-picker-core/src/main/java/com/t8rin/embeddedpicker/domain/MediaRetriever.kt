package com.t8rin.embeddedpicker.domain

import com.t8rin.embeddedpicker.domain.model.Album
import com.t8rin.embeddedpicker.domain.model.AllowedMedia
import com.t8rin.embeddedpicker.domain.model.Media
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface MediaRetriever {
    fun getAlbums(): Flow<List<Album>>
    fun getMedia(albumId: Long, allowedMedia: AllowedMedia): Flow<List<Media>>
    fun observeMediaChanges(): Flow<Unit> = emptyFlow()
}
