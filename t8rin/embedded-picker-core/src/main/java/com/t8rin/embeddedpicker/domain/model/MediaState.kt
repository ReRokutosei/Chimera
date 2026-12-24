package com.t8rin.embeddedpicker.domain.model

import java.io.Serializable

data class MediaState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val media: List<Media> = emptyList(),
    val selectedMedia: List<Media> = emptyList(),
    val error: String = ""
) : Serializable
