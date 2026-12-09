package app.ticker.data

import app.ticker.data.entity.Episode
import app.ticker.data.entity.EpisodeProgress
import app.ticker.data.entity.EpisodeStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodeProgressTest {
    private val ep = Episode(seriesId = "s", number = 1, title = "t", releaseDate = null)
    private fun p(listened: Int, total: Int) = EpisodeProgress(ep, total, listened)

    @Test fun none() = assertEquals(EpisodeStatus.NONE, p(0, 40).status)
    @Test fun partial() = assertEquals(EpisodeStatus.PARTIAL, p(17, 40).status)
    @Test fun complete() = assertEquals(EpisodeStatus.COMPLETE, p(40, 40).status)
    @Test fun emptyEpisodeIsNotComplete() = assertEquals(EpisodeStatus.NONE, p(0, 0).status)
    @Test fun label() = assertEquals("17/40", p(17, 40).label)
}
