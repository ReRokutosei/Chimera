package com.t8rin.embeddedpicker.domain.model

import java.io.Serializable

data class AlbumsState(
    val isLoading: Boolean = false,
    val albums: List<Album> = emptyList(),
    val error: String = ""
) : Serializable
