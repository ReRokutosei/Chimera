package com.t8rin.embeddedpicker.domain.model

import java.io.Serializable

enum class OrderType : Serializable {
    ASC,
    DESC
}

enum class MediaOrderField : Serializable {
    DATE_MODIFIED,
    DATE_TAKEN,
    SIZE,
    LABEL,
    EXTENSION
}

data class MediaOrder(
    val field: MediaOrderField = MediaOrderField.DATE_MODIFIED,
    val orderType: OrderType = OrderType.DESC
) : Serializable

enum class MediaGroupingField : Serializable {
    DAY,
    MONTH,
    YEAR,
    MIME_TYPE,
    EXTENSION,
    ALL
}

data class MediaGrouping(
    val field: MediaGroupingField = MediaGroupingField.DAY,
    val orderType: OrderType = OrderType.DESC
) : Serializable

data class MediaDisplayOptions(
    val order: MediaOrder = MediaOrder(),
    val grouping: MediaGrouping = MediaGrouping()
) : Serializable
