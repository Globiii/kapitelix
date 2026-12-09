package app.ticker.tracking

import app.ticker.data.CatalogFile
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeNotNull
import org.junit.Test
import java.io.File

/**
 * What a player's own track list (a Spotify-based catalog, never committed) does against a MusicBrainz-built catalog.
 * Local only: CROSS_PLAYED=/path/spotify.json CROSS_CATALOG=/path/musicbrainz.json ./gradlew :app:testDebugUnitTest --tests '*CrossCatalogTest*'
 */
class CrossCatalogTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun load(env: String) = System.getenv(env)?.let { json.decodeFromString<CatalogFile>(File(it).readText()) }

    @Test fun playedTracksAgainstMusicBrainzCatalog() = runBlocking {
        val played = load("CROSS_PLAYED"); val catalog = load("CROSS_CATALOG")
        assumeNotNull(played, catalog)
        val lookup = FakeLookup(catalog!!); val matcher = PartMatcher(lookup)
        val mbByKey = catalog.episodes.associateBy { it.seriesId to it.number }
        val names = catalog.series.associate { it.id to it.name }
        val same = intArrayOf(0, 0, 0); val diff = intArrayOf(0, 0, 0) // auto, review, ignored
        val wrong = mutableListOf<String>()
        for (e in played!!.episodes) {
            val mb = mbByKey[e.seriesId to e.number] ?: continue
            val identical = mb.parts.size == e.parts.size
            for (p in e.parts) {
                val m = matcher.match(PlayingTrack(null, p.title, names[e.seriesId], "${e.number}/${e.title}", p.durationMs))
                val bucket = if (identical) same else diff
                when (m) {
                    is Match.Auto -> { bucket[0]++; if (identical && m.part.index != p.index && wrong.size < 15) wrong += "${e.seriesId} ${e.number} part ${p.index} -> ${m.part.title}" }
                    is Match.Review -> bucket[1]++
                    is Match.Ignored -> bucket[2]++
                }
            }
        }
        println("CROSS same-structure episodes: auto=${same[0]} review=${same[1]} ignored=${same[2]}")
        println("CROSS different-structure episodes: auto=${diff[0]} review=${diff[1]} ignored=${diff[2]}")
        assertEquals(emptyList<String>(), wrong)
    }
}
