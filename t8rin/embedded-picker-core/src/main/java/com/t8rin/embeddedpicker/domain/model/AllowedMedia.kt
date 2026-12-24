package com.t8rin.embeddedpicker.domain.model

import java.io.Serializable

sealed class AllowedMedia : Serializable {
    data class Photos(val ext: String? = null) : AllowedMedia()
    data object Videos : AllowedMedia()
    data object Both : AllowedMedia()
}
