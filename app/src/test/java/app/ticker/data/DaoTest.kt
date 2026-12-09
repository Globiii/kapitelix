package app.ticker.data

import app.ticker.data.entity.Episode
import app.ticker.data.entity.EpisodeStatus
import app.ticker.data.entity.Part
import app.ticker.data.entity.ReviewItem
import app.ticker.data.entity.Series
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DaoTest : DbTest() {
    private var now = 1000L
    private val repo get() = Repository(db.catalogDao(), db.progressDao()) { now }

    private suspend fun seed(parts: Int = 5): Long {
        db.catalogDao().upsertSeries(Series("s", "S", listOf("S")))
        val ep = db.catalogDao().insertEpisode(Episode(seriesId = "s", number = 1, title = "t", releaseDate = null))
        db.catalogDao().insertParts((1..parts).map { Part(episodeId = ep, index = it, title = "p$it", durationMs = 1000) })
        return ep
    }

    private suspend fun listened(ep: Long) = repo.parts(ep).first().filter { it.listened }.map { it.index }

    @Test fun progressCountsAndStatus() = runTest {
        val ep = seed()
        assertEquals(EpisodeStatus.NONE, repo.episodes("s").first().single().status)
        repo.setListened(repo.parts(ep).first()[1], true)
        val p = repo.episodes("s").first().single()
        assertEquals("1/5", p.label)
        assertEquals(EpisodeStatus.PARTIAL, p.status)
    }

    @Test fun episodeWithoutPartsStillListed() = runTest {
        db.catalogDao().upsertSeries(Series("s", "S", listOf()))
        db.catalogDao().insertEpisode(Episode(seriesId = "s", number = 1, title = "t", releaseDate = null))
        assertEquals("0/0", repo.episodes("s").first().single().label)
    }

    @Test fun markUpToTicksOnlyEarlierParts() = runTest {
        val ep = seed()
        repo.markUpTo(repo.parts(ep).first()[2])
        assertEquals(listOf(1, 2, 3), listened(ep))
    }

    @Test fun markUpToKeepsExistingTimestamps() = runTest {
        val ep = seed()
        repo.setListened(repo.parts(ep).first()[0], true)
        now = 2000
        repo.markUpTo(repo.parts(ep).first()[1])
        assertEquals(listOf(1000L, 2000L), repo.parts(ep).first().take(2).map { it.listenedAt })
    }

    @Test fun markEpisodeAndReset() = runTest {
        val ep = seed()
        repo.markEpisode(ep)
        assertEquals(EpisodeStatus.COMPLETE, repo.episodes("s").first().single().status)
        repo.resetEpisode(ep)
        assertEquals(EpisodeStatus.NONE, repo.episodes("s").first().single().status)
        assertNull(repo.parts(ep).first()[0].listenedAt)
    }

    @Test fun untickClearsTimestamp() = runTest {
        val ep = seed()
        val p = repo.parts(ep).first()[0]
        repo.setListened(p, true); repo.setListened(p, false)
        assertNull(repo.parts(ep).first()[0].listenedAt)
    }

    @Test fun upsertSeriesDoesNotWipeEpisodes() = runTest {
        seed()
        db.catalogDao().upsertSeries(Series("s", "Renamed", listOf("S")))
        assertEquals(1, db.catalogDao().episodeCount())
        assertEquals(5, repo.parts(1).first().size)
    }

    @Test fun recordListeningTicksAtCompletionAndMarksAuto() = runTest {
        val ep = seed()
        val p = repo.parts(ep).first()[0]
        db.progressDao().recordListening(p.id, 40_000, false, 5)
        assertEquals(false, repo.parts(ep).first()[0].listened)
        assertEquals(40_000L, repo.parts(ep).first()[0].listenedMs)
        db.progressDao().recordListening(p.id, 70_000, true, 6)
        val done = repo.parts(ep).first()[0]
        assertEquals(listOf(true, true, 6L, 70_000L), listOf(done.listened, done.autoTicked, done.listenedAt, done.listenedMs))
    }

    @Test fun recordListeningNeverOverwritesManualTick() = runTest {
        val ep = seed()
        val p = repo.parts(ep).first()[0]
        repo.setListened(p, true)           // manual, at now=1000
        db.progressDao().recordListening(p.id, 70_000, true, 9)
        val d = repo.parts(ep).first()[0]
        assertEquals(listOf(false, 1000L), listOf(d.autoTicked, d.listenedAt))
    }

    @Test fun manualUntickClearsAutoFlag() = runTest {
        val ep = seed()
        val p = repo.parts(ep).first()[0]
        db.progressDao().recordListening(p.id, 70_000, true, 9)
        repo.setListened(repo.parts(ep).first()[0], false)
        val d = repo.parts(ep).first()[0]
        assertEquals(listOf(false, false), listOf(d.listened, d.autoTicked))
    }

    @Test fun reviewItemsAreStoredOncePerGuessAndTitle() = runTest {
        val ep = seed()
        val partId = repo.parts(ep).first()[0].id
        fun item(title: String) = ReviewItem(partId = partId, playedTitle = title, album = "a", durationMs = 1000, confidence = 0.7, seenAt = 1)
        db.reviewDao().insert(item("x")); db.reviewDao().insert(item("x")); db.reviewDao().insert(item("y"))
        assertEquals(2, db.reviewDao().count().first())
        val row = db.reviewDao().rows().first().first()
        assertEquals("p1", row.partTitle)
        db.reviewDao().delete(row.item.id)
        assertEquals(1, db.reviewDao().count().first())
    }

    @Test fun reviewItemsDisappearWithTheirPart() = runTest {
        val ep = seed(2)
        db.reviewDao().insert(ReviewItem(partId = repo.parts(ep).first()[0].id, playedTitle = "x", album = null, durationMs = 1, confidence = 0.7, seenAt = 1))
        db.openHelper.writableDatabase.execSQL("DELETE FROM Part")
        assertEquals(0, db.reviewDao().count().first())
    }
}
