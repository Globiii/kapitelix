package app.ticker.ui

import app.ticker.data.entity.Episode
import app.ticker.data.entity.EpisodeProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class FiltersTest {
    private fun p(n: Int?, title: String, date: String?, listened: Int, total: Int = 4) =
        EpisodeProgress(Episode(id = (n ?: 99).toLong(), seriesId = "s", number = n, title = title, releaseDate = date), total, listened)

    private val all = listOf(
        p(2, "Geisterinsel", "1980-01-01", 4),
        p(10, "Drache", "1985-01-01", 1),
        p(1, "Papagei", "1979-01-01", 0),
        p(null, "Special", null, 0),
    )
    private fun nums(l: List<EpisodeProgress>) = l.map { it.episode.number }

    @Test fun sortByNumberPutsNullLast() = assertEquals(listOf(1, 2, 10, null), nums(filterEpisodes(all, "", StatusFilter.ALL, SortOrder.NUMBER)))
    @Test fun sortByDateNewestFirstUndatedLast() = assertEquals(listOf(10, 2, 1, null), nums(filterEpisodes(all, "", StatusFilter.ALL, SortOrder.DATE)))
    @Test fun statusFilters() {
        assertEquals(listOf(1, null), nums(filterEpisodes(all, "", StatusFilter.NOT_STARTED, SortOrder.NUMBER)))
        assertEquals(listOf(10), nums(filterEpisodes(all, "", StatusFilter.IN_PROGRESS, SortOrder.NUMBER)))
        assertEquals(listOf(2), nums(filterEpisodes(all, "", StatusFilter.COMPLETED, SortOrder.NUMBER)))
    }
    @Test fun searchByNumberOrTitle() {
        assertEquals(listOf(10), nums(filterEpisodes(all, "10", StatusFilter.ALL, SortOrder.NUMBER)))
        assertEquals(listOf(2), nums(filterEpisodes(all, "geist", StatusFilter.ALL, SortOrder.NUMBER)))
    }
    @Test fun duration() {
        assertEquals("1:05", formatDuration(65_000))
        assertEquals("1:01:01", formatDuration(3_661_000))
    }

    @Test fun shortPartTitles() {
        assertEquals("Teil 04", shortPartTitle("122 - und der Geisterzug - Teil 04"))
        assertEquals("Inhaltsangabe", shortPartTitle("200 - Feuriges Auge - Inhaltsangabe"))
        assertEquals("CD A · Teil 01", shortPartTitle("100 A - Toteninsel: Das Rätsel der Sphinx - Teil 01"))
        assertEquals("Teil 02 - Fortsetzung", shortPartTitle("5 - Titel - Teil 02 - Fortsetzung"))
        assertEquals("Just a title", shortPartTitle("Just a title"))
        assertEquals("Foo - Bar", shortPartTitle("Foo - Bar"))
    }
}
