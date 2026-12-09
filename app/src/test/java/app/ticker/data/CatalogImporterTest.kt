package app.ticker.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CatalogImporterTest : DbTest() {
    private val series = listOf(CatalogSeries("s", "S", listOf("S")))
    private fun part(i: Int, title: String = "p$i") = CatalogPart(i, title, 1000, "t$i")
    private fun ep(n: Int, parts: Int, album: String? = "a$n", title: String = "e$n") =
        CatalogEpisode("s", n, title, "2000-01-01", album, null, null, 0, (1..parts).map { part(it) })
    private fun file(vararg e: CatalogEpisode) = CatalogFile(1, "now", series, e.toList())

    private suspend fun merge(vararg e: CatalogEpisode) = CatalogImporter(db).merge(file(*e))
    private val dao get() = db.catalogDao()
    private suspend fun episodes() = dao.episodeProgress("s").first().sortedBy { it.episode.number }

    @Test fun firstImport() = runTest {
        merge(ep(1, 3), ep(2, 4))
        assertEquals(listOf("0/3", "0/4"), episodes().map { it.label })
    }

    @Test fun reimportIsIdempotent() = runTest {
        merge(ep(1, 3)); merge(ep(1, 3))
        assertEquals(1, dao.episodeCount())
        assertEquals(3, dao.parts(1).first().size)
    }

    @Test fun mergePreservesListenedState() = runTest {
        merge(ep(1, 3))
        val repo = Repository(dao, db.progressDao()) { 5 }
        repo.markUpTo(dao.parts(1).first()[1])
        merge(ep(1, 3, title = "renamed"))
        val e = episodes().single()
        assertEquals("renamed", e.episode.title)
        assertEquals("2/3", e.label)
        assertEquals(5L, dao.parts(1).first()[0].listenedAt)
    }

    @Test fun updateAddsNewEpisodesAndParts() = runTest {
        merge(ep(1, 3))
        db.progressDao().markAll(1, 5)
        merge(ep(1, 5), ep(2, 2))
        assertEquals(listOf("3/5", "0/2"), episodes().map { it.label })
    }

    @Test fun matchesByNumberWhenAlbumIdChanges() = runTest {
        merge(ep(1, 3, album = "old"))
        db.progressDao().markAll(1, 5)
        merge(ep(1, 3, album = "new"))
        assertEquals(1, dao.episodeCount())
        assertEquals("new", episodes().single().episode.spotifyAlbumId)
        assertEquals("3/3", episodes().single().label)
    }

    @Test fun partsMissingFromCatalogAreKept() = runTest {
        merge(ep(1, 3))
        merge(ep(1, 2))
        assertEquals(3, dao.parts(1).first().size)
    }

    @Test fun rejectsNewerSchema() {
        val text = """{"schemaVersion":99,"generatedAt":"x","series":[],"episodes":[]}"""
        assertThrows(IllegalArgumentException::class.java) { CatalogImporter(db).parse(text) }
    }

    @Test fun parsesGeneratedFormat() {
        val text = """{"schemaVersion":1,"generatedAt":"x","extra":1,"series":[{"id":"s","name":"S","artistNames":[]}],
            "episodes":[{"seriesId":"s","number":1,"title":"t","parts":[{"index":1,"title":"p","durationMs":5}]}]}"""
        assertEquals(1, CatalogImporter(db).parse(text).episodes.single().parts.size)
    }

    @Test fun importIfNewerOnlyAppliesNewerCatalogs() = runTest {
        val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("t", Context.MODE_PRIVATE)
        val imp = CatalogImporter(db)
        fun text(at: String, parts: Int) = """{"schemaVersion":1,"generatedAt":"$at","series":[{"id":"s","name":"S","artistNames":[]}],
            "episodes":[{"seriesId":"s","number":1,"title":"t","parts":[${(1..parts).joinToString(",") { """{"index":$it,"title":"p","durationMs":1}""" }}]}]}"""
        assertEquals(true, imp.importIfNewer(text("2026-01-02", 2), prefs))
        assertEquals(false, imp.importIfNewer(text("2026-01-02", 3), prefs)) // same timestamp
        assertEquals(false, imp.importIfNewer(text("2026-01-01", 3), prefs)) // older
        assertEquals(2, dao.parts(1).first().size)
        assertEquals(true, imp.importIfNewer(text("2026-02-01", 3), prefs))
        assertEquals(3, dao.parts(1).first().size)
    }
}
