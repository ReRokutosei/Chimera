package com.t8rin.embeddedpicker.domain.model

import java.io.Serializable
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

data class Media(
    val id: Long,
    val displayName: String,
    val size: Long,
    val mimeType: String,
    val dateAdded: Long,
    val dateModified: Long,
    val uri: String,
    val bucketId: Long,
    val dateTaken: Long = 0L,
    val width: Int = 0,
    val height: Int = 0
) : Serializable {

    val fileExtension: String
        get() {
            val fromName = displayName.substringAfterLast('.', missingDelimiterValue = "")
                .trim()
                .lowercase(Locale.ROOT)
            if (fromName.isNotEmpty() && fromName.length <= 8) return fromName
            val fromMime = mimeType.substringAfter('/', missingDelimiterValue = "")
                .trim()
                .lowercase(Locale.ROOT)
            return when (fromMime) {
                "jpeg" -> "jpg"
                "svg+xml" -> "svg"
                else -> fromMime
            }
        }

    val humanFileSize: String
        get() = formatFileSize(size)

    val effectiveDateTakenSeconds: Long
        get() = when {
            dateTaken > 1_000_000_000_000L -> dateTaken / 1000L
            dateTaken > 0L -> dateTaken
            dateModified > 0L -> dateModified
            else -> dateAdded
        }

    companion object {
        private val UNITS = arrayOf("B", "KB", "MB", "GB", "TB")

        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val digitGroups = (log10(bytes.toDouble()) / log10(1024.0))
                .toInt()
                .coerceIn(0, UNITS.lastIndex)
            if (digitGroups == 0) return "$bytes B"
            val value = bytes / 1024.0.pow(digitGroups.toDouble())
            return String.format(Locale.US, "%.1f %s", value, UNITS[digitGroups])
        }
    }
}
