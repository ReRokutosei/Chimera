package com.t8rin.embeddedpicker.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

sealed interface MediaGroupKey {
    data object Today : MediaGroupKey
    data object Yesterday : MediaGroupKey
    data class RecentWeekday(val dayOfWeek: DayOfWeek, val date: LocalDate) : MediaGroupKey
    data class Date(val date: LocalDate) : MediaGroupKey
    data class Month(val year: Int, val month: Int) : MediaGroupKey
    data class Year(val year: Int) : MediaGroupKey
    data class MimeType(val mimeType: String) : MediaGroupKey
    data class Extension(val extension: String) : MediaGroupKey
    data object All : MediaGroupKey
}

data class MediaGroup(
    val key: MediaGroupKey,
    val items: List<Media>
)

object MediaGroupingUtils {

    fun filterSortAndGroup(
        media: List<Media>,
        searchKeyword: String,
        displayOptions: MediaDisplayOptions,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MediaGroup> {
        val trimmed = searchKeyword.trim()
        val filtered = if (trimmed.isEmpty()) {
            media
        } else {
            val regex = if (trimmed.contains('*')) {
                val pattern = Regex.escape(trimmed).replace("\\*", ".*")
                Regex("^$pattern$", setOf(RegexOption.IGNORE_CASE))
            } else {
                null
            }
            media.filter { item ->
                if (regex != null) {
                    regex.containsMatchIn(item.displayName)
                } else {
                    item.displayName.contains(trimmed, ignoreCase = true) ||
                        item.fileExtension.equals(trimmed, ignoreCase = true)
                }
            }
        }
        if (filtered.isEmpty()) return emptyList()

        val sorted = sortMedia(filtered, displayOptions.order)
        return groupMedia(sorted, displayOptions.grouping, displayOptions.order.field, today, zoneId)
    }

    fun sortMedia(media: List<Media>, order: MediaOrder): List<Media> {
        val comparator = when (order.field) {
            MediaOrderField.DATE_MODIFIED -> compareBy<Media> { it.dateModified }.thenBy { it.id }
            MediaOrderField.DATE_TAKEN -> compareBy<Media> { it.effectiveDateTakenSeconds }.thenBy { it.id }
            MediaOrderField.SIZE -> compareBy<Media> { it.size }.thenBy { it.id }
            MediaOrderField.LABEL -> compareBy<Media> { it.displayName.lowercase(Locale.ROOT) }.thenBy { it.id }
            MediaOrderField.EXTENSION -> compareBy<Media> { it.fileExtension }.thenBy { it.dateModified }
        }
        return if (order.orderType == OrderType.ASC) {
            media.sortedWith(comparator)
        } else {
            media.sortedWith(comparator.reversed())
        }
    }

    fun groupMedia(
        sortedMedia: List<Media>,
        grouping: MediaGrouping,
        orderField: MediaOrderField,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MediaGroup> {
        if (grouping.field == MediaGroupingField.ALL) {
            return listOf(MediaGroup(MediaGroupKey.All, sortedMedia))
        }

        val useDateTaken = orderField == MediaOrderField.DATE_TAKEN
        val groupedMap = LinkedHashMap<MediaGroupKey, MutableList<Media>>()

        for (item in sortedMedia) {
            val timestampSeconds = if (useDateTaken) item.effectiveDateTakenSeconds else item.dateModified
            val key = when (grouping.field) {
                MediaGroupingField.DAY -> dayKey(timestampSeconds, today, zoneId)
                MediaGroupingField.MONTH -> {
                    val date = toLocalDate(timestampSeconds, zoneId)
                    MediaGroupKey.Month(date.year, date.monthValue)
                }
                MediaGroupingField.YEAR -> {
                    val date = toLocalDate(timestampSeconds, zoneId)
                    MediaGroupKey.Year(date.year)
                }
                MediaGroupingField.MIME_TYPE -> {
                    MediaGroupKey.MimeType(item.mimeType.ifBlank { "image/*" }.lowercase(Locale.ROOT))
                }
                MediaGroupingField.EXTENSION -> {
                    MediaGroupKey.Extension(item.fileExtension.ifBlank { "?" }.uppercase(Locale.ROOT))
                }
                MediaGroupingField.ALL -> MediaGroupKey.All
            }
            groupedMap.getOrPut(key) { mutableListOf() }.add(item)
        }

        val groupComparator = groupKeyComparator(grouping.field)
        val entries = groupedMap.entries.map { MediaGroup(it.key, it.value) }
        return if (grouping.orderType == OrderType.ASC) {
            entries.sortedWith(compareBy(groupComparator) { it.key })
        } else {
            entries.sortedWith(compareByDescending(groupComparator) { it.key })
        }
    }

    private fun dayKey(
        timestampSeconds: Long,
        today: LocalDate,
        zoneId: ZoneId
    ): MediaGroupKey {
        val date = toLocalDate(timestampSeconds, zoneId)
        val diffDays = ChronoUnit.DAYS.between(date, today)
        return when (diffDays) {
            0L -> MediaGroupKey.Today
            1L -> MediaGroupKey.Yesterday
            in 2L..5L -> MediaGroupKey.RecentWeekday(date.dayOfWeek, date)
            else -> MediaGroupKey.Date(date)
        }
    }

    private fun toLocalDate(timestampSeconds: Long, zoneId: ZoneId): LocalDate {
        if (timestampSeconds <= 0L) return LocalDate.of(1970, 1, 1)
        val millis = if (timestampSeconds > 1_000_000_000_000L) {
            timestampSeconds
        } else {
            timestampSeconds * 1000L
        }
        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
    }

    private fun groupKeyComparator(field: MediaGroupingField): Comparator<MediaGroupKey> {
        return when (field) {
            MediaGroupingField.DAY -> compareBy { key ->
                when (key) {
                    is MediaGroupKey.Today -> LocalDate.MAX
                    is MediaGroupKey.Yesterday -> LocalDate.MAX.minusDays(1)
                    is MediaGroupKey.RecentWeekday -> key.date
                    is MediaGroupKey.Date -> key.date
                    else -> LocalDate.MIN
                }
            }
            MediaGroupingField.MONTH -> compareBy { key ->
                if (key is MediaGroupKey.Month) key.year * 100 + key.month else 0
            }
            MediaGroupingField.YEAR -> compareBy { key ->
                if (key is MediaGroupKey.Year) key.year else 0
            }
            MediaGroupingField.MIME_TYPE -> compareBy { key ->
                if (key is MediaGroupKey.MimeType) key.mimeType else ""
            }
            MediaGroupingField.EXTENSION -> compareBy { key ->
                if (key is MediaGroupKey.Extension) key.extension else ""
            }
            MediaGroupingField.ALL -> compareBy { 0 }
        }
    }
}
