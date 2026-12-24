package com.t8rin.embeddedpicker.domain.model

import java.io.Serializable

data class Album(
    val id: Long = 0,
    val label: String,
    val uri: String,
    val pathToThumbnail: String,
    val relativePath: String,
    val timestamp: Long,
    val count: Long = 0,
    val selected: Boolean = false,
    val isPinned: Boolean = false,
) : Serializable {

    val volume: String =
        pathToThumbnail.substringBeforeLast("/").removeSuffix(relativePath.removeSuffix("/"))

    val isOnSdcard: Boolean =
        volume.lowercase().matches(".*[0-9a-f]{4}-[0-9a-f]{4}".toRegex())

    companion object {
        const val ALL_ID = -1L

        val NewAlbum = Album(
            id = -200,
            label = "New Album",
            uri = "",
            pathToThumbnail = "",
            relativePath = "",
            timestamp = 0,
            count = 0,
        )
    }
}
