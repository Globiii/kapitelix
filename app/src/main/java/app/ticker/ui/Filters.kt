package app.ticker.ui

import app.ticker.data.entity.EpisodeProgress
import app.ticker.data.entity.EpisodeStatus

enum class StatusFilter(val label: String) { ALL("Alle"), NOT_STARTED("Nicht begonnen"), IN_PROGRESS("Angefangen"), COMPLETED("Abgeschlossen") }
enum class SortOrder(val label: String) { NUMBER("Nummer"), DATE("Neueste") }

fun filterEpisodes(all: List<EpisodeProgress>, query: String, filter: StatusFilter, sort: SortOrder): List<EpisodeProgress> {
    val q = query.trim()
    val matching = all.filter { p ->
        (q.isEmpty() || p.episode.number?.toString()?.contains(q) == true || p.episode.title.contains(q, ignoreCase = true)) &&
            when (filter) {
                StatusFilter.ALL -> true
                StatusFilter.NOT_STARTED -> p.status == EpisodeStatus.NONE
                StatusFilter.IN_PROGRESS -> p.status == EpisodeStatus.PARTIAL
                StatusFilter.COMPLETED -> p.status == EpisodeStatus.COMPLETE
            }
    }
    return when (sort) {
        SortOrder.NUMBER -> matching.sortedWith(compareBy(nullsLast()) { it.episode.number })
        // ISO dates sort as text; episodes without a date go last.
        SortOrder.DATE -> matching.sortedWith(compareByDescending<EpisodeProgress> { it.episode.releaseDate != null }
            .thenByDescending { it.episode.releaseDate ?: "" })
    }
}

fun formatDuration(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

private val PREFIX = Regex("^\\d{1,3}( [A-Z])?$")

/**
 * "122 - und der Geisterzug - Teil 04" -> "Teil 04". Anniversary releases keep their disc:
 * "100 A - Toteninsel: ... - Teil 01" -> "CD A · Teil 01". Anything else is shown unchanged.
 */
fun shortPartTitle(title: String): String {
    val segments = title.split(" - ")
    if (segments.size < 3 || !PREFIX.matches(segments[0])) return title
    val disc = segments[0].substringAfter(' ', "")
    return (if (disc.isEmpty()) "" else "CD $disc · ") + segments.drop(2).joinToString(" - ")
}
