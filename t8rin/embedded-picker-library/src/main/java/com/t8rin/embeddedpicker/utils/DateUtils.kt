package com.t8rin.embeddedpicker.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.t8rin.embeddedpicker.R
import com.t8rin.embeddedpicker.domain.model.MediaGroupKey
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object DateUtils {

    @Composable
    fun formatGroupKey(key: MediaGroupKey): String {
        val locale = LocalLocale.current.platformLocale
        return when (key) {
            MediaGroupKey.Today -> stringResource(R.string.date_section_today)
            MediaGroupKey.Yesterday -> stringResource(R.string.date_section_yesterday)
            is MediaGroupKey.RecentWeekday -> key.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            is MediaGroupKey.Date -> {
                val pattern = if (key.date.year == LocalDate.now().year) {
                    if (locale.language == Locale.CHINESE.language) "M月d日 EEEE" else "EEE, d MMMM"
                } else {
                    if (locale.language == Locale.CHINESE.language) "yyyy年M月d日 EEEE" else "EEE, d MMMM yyyy"
                }
                key.date.format(DateTimeFormatter.ofPattern(pattern, locale))
            }
            is MediaGroupKey.Month -> {
                val ym = YearMonth.of(key.year, key.month)
                val pattern = if (locale.language == Locale.CHINESE.language) "yyyy年M月" else "MMMM yyyy"
                ym.format(DateTimeFormatter.ofPattern(pattern, locale))
            }
            is MediaGroupKey.Year -> key.year.toString()
            is MediaGroupKey.MimeType -> key.mimeType.uppercase(Locale.ROOT)
            is MediaGroupKey.Extension -> key.extension.uppercase(Locale.ROOT)
            MediaGroupKey.All -> stringResource(R.string.all)
        }
    }

    fun groupKeyId(key: MediaGroupKey): String {
        return when (key) {
            MediaGroupKey.Today -> "today"
            MediaGroupKey.Yesterday -> "yesterday"
            is MediaGroupKey.RecentWeekday -> "weekday_${key.date}"
            is MediaGroupKey.Date -> "date_${key.date}"
            is MediaGroupKey.Month -> "month_${key.year}_${key.month}"
            is MediaGroupKey.Year -> "year_${key.year}"
            is MediaGroupKey.MimeType -> "mime_${key.mimeType}"
            is MediaGroupKey.Extension -> "ext_${key.extension}"
            MediaGroupKey.All -> "all"
        }
    }
}
