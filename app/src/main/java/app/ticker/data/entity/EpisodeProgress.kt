package app.ticker.data.entity

import androidx.room.Embedded

enum class EpisodeStatus { NONE, PARTIAL, COMPLETE }

/** An episode with its part counts; status is derived, never stored. */
data class EpisodeProgress(
    @Embedded val episode: Episode,
    val totalParts: Int,
    val listenedParts: Int,
) {
    val status: EpisodeStatus
        get() = when {
            listenedParts <= 0 -> EpisodeStatus.NONE
            listenedParts >= totalParts -> EpisodeStatus.COMPLETE
            else -> EpisodeStatus.PARTIAL
        }
    val label: String get() = "$listenedParts/$totalParts"
}
