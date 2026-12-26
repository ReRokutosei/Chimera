package com.rerokutosei.chimera.domain.error

sealed interface StitchFailure {
    val cause: Throwable?
        get() = null

    data object NoImages : StitchFailure
    data object DecodeFailed : StitchFailure
    data class MetadataUnavailable(override val cause: Throwable) : StitchFailure

    data class ResultTooLarge(
        val width: Long,
        val height: Long,
        val estimatedBytes: Long,
        val maximumBytes: Long
    ) : StitchFailure

    data class AllocationFailed(override val cause: Throwable) : StitchFailure
    data class Unexpected(override val cause: Throwable) : StitchFailure
}

sealed interface SplitFailure {
    val cause: Throwable?
        get() = null

    data object NoImages : SplitFailure
    data object DecodeFailed : SplitFailure
    data object InvalidGrid : SplitFailure
    data class SplitFailed(override val cause: Throwable) : SplitFailure
    data class Unexpected(override val cause: Throwable) : SplitFailure
}

sealed interface SaveFailure {
    val cause: Throwable?
        get() = null

    data object StorageUnavailable : SaveFailure
    data object EncodingFailed : SaveFailure
    data class WriteFailed(override val cause: Throwable) : SaveFailure
    data class Unexpected(override val cause: Throwable) : SaveFailure
}
