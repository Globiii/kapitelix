package app.ticker.tracking

import app.ticker.data.CatalogFile
import app.ticker.data.entity.Episode
import app.ticker.data.entity.Part
import app.ticker.data.entity.Series
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

/** Fake lookup built from the real bundled catalog, so these tests run against real titles and durations. */
class FakeLookup(private val file: CatalogFile) : CatalogLookup {
    val series = file.series.map { Series(it.id, it.name, it.artistNames) }
    val episodes = file.episodes.mapIndexed { i, e ->
        Episode((i + 1).toLong(), e.seriesId, e.number, e.title, e.releaseDate, e.spotifyAlbumId)
    }
    val parts = file.episodes.flatMapIndexed { i, e ->
        e.parts.map { Part(id = (i + 1) * 1000L + it.index, episodeId = (i + 1).toLong(), index = it.index, title = it.title, durationMs = it.durationMs, spotifyTrackId = it.spotifyTrackId) }
    }
    override suspend fun series() = series
    override suspend fun partByTrackId(trackId: String) = parts.firstOrNull { it.spotifyTrackId == trackId }
    override suspend fun episodeByNumber(seriesId: String, number: Int) = episodes.firstOrNull { it.seriesId == seriesId && it.number == number }
    override suspend fun episodes(seriesId: String) = episodes.filter { it.seriesId == seriesId }
    override suspend fun parts(episodeId: Long) = parts.filter { it.episodeId == episodeId }
}

class PartMatcherTest {
    companion object {
        lateinit var lookup: FakeLookup
        lateinit var matcher: PartMatcher

        @BeforeClass @JvmStatic fun load() {
            val text = File("src/main/assets/catalog.json").readText()
            lookup = FakeLookup(Json { ignoreUnknownKeys = true }.decodeFromString<CatalogFile>(text))
            matcher = PartMatcher(lookup)
        }
    }

    private fun track(id: String? = null, title: String?, artist: String? = "Die drei ???", album: String?, dur: Long) =
        PlayingTrack(id, title, artist, album, dur)

    private fun partOf(episode: Int, index: Int) =
        lookup.parts.first { it.episodeId == lookup.episodes.first { e -> e.number == episode }.id && it.index == index }

    @Test fun realLogLineMatchesByTrackId() = runBlocking {
        // Captured from Spotify on a phone.
        val m = matcher.match(track("spotify:track:0dLEXraEkwZFn1h3pE7q20", "122 - und der Geisterzug - Teil 04", album = "122/und der Geisterzug", dur = 87427))
        assertEquals(partOf(122, 4), (m as Match.Auto).part)
    }

    @Test fun sameTrackWithoutIdMatchesByTitleAndDuration() = runBlocking {
        val m = matcher.match(track(null, "122 - und der Geisterzug - Teil 04", album = "122/und der Geisterzug", dur = 87427))
        assertEquals(partOf(122, 4), (m as Match.Auto).part)
    }

    @Test fun otherMusicIsIgnored() = runBlocking {
        val m = matcher.match(track("spotify:track:1ff8lsrJ2kuZuofMw81EQo", "Save a Prayer - 2009 Remaster", "Duran Duran", "Rio (Collector's Edition)", 325000))
        assertTrue(m is Match.Ignored)
    }

    @Test fun wrongDurationIsNeverAuto() = runBlocking {
        val m = matcher.match(track(null, "122 - und der Geisterzug - Teil 04", album = "122/und der Geisterzug", dur = 87427 + 20_000))
        assertTrue(m !is Match.Auto)
    }

    @Test fun neighbouringPartWithNearIdenticalTitleIsNotConfused() = runBlocking {
        // Teil 05 title with Teil 04's duration: the part number wins over the duration.
        val m = matcher.match(track(null, "122 - und der Geisterzug - Teil 05", album = "122/und der Geisterzug", dur = partOf(122, 4).durationMs))
        assertTrue(m !is Match.Auto || (m as Match.Auto).part.index != 4)
    }

    @Test fun albumTitleWithoutNumberFindsEpisode() = runBlocking {
        val m = matcher.match(track(null, "122 - und der Geisterzug - Teil 04", album = "und der Geisterzug", dur = 87427))
        assertEquals(partOf(122, 4), (m as Match.Auto).part)
    }

    @Test fun everyPartMatchesItselfByTrackId() = runBlocking {
        org.junit.Assume.assumeTrue("catalog has no Spotify track ids", lookup.parts.any { it.spotifyTrackId != null })
        val bad = lookup.parts.filter { p ->
            val m = matcher.match(track("spotify:track:${p.spotifyTrackId}", p.title, album = null, dur = p.durationMs))
            !(m is Match.Auto && m.part == p)
        }
        assertEquals(emptyList<Part>(), bad)
    }

    @Test fun fallbackNeverPicksTheWrongPart() = runBlocking {
        var auto = 0; var review = 0; var ignored = 0
        val wrong = mutableListOf<String>()
        val reviewed = mutableListOf<String>()
        for (p in lookup.parts) {
            val ep = lookup.episodes.first { it.id == p.episodeId }
            val artist = lookup.series().first { it.id == ep.seriesId }.name
            val m = matcher.match(track(null, p.title, artist = artist, album = "${ep.number}/${ep.title}", dur = p.durationMs))
            when (m) {
                is Match.Auto -> { auto++; if (m.part != p) wrong += "${p.title} -> ${m.part.title}" }
                is Match.Review -> { review++; if (reviewed.size < 15) reviewed += "${p.title} (${p.durationMs}) conf=${m.confidence} -> ${m.part.title}" }
                is Match.Ignored -> ignored++
            }
        }
        println("fallback over ${lookup.parts.size} parts: auto=$auto review=$review ignored=$ignored wrong=${wrong.size}")
        assertEquals(emptyList<String>(), wrong.take(10))
        assertTrue("too many parts need review: $review, e.g. $reviewed", review + ignored < lookup.parts.size * 0.02)
    }
}
