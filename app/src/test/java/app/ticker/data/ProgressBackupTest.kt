package app.ticker.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProgressBackupTest : DbTest() {
    private val dao get() = db.catalogDao()
    private fun ep(n: Int, album: String?, parts: Int) = CatalogEpisode(
        "s", n, "e$n", null, album, null, null, 0, (1..parts).map { CatalogPart(it, "p$it", 1000) })

    private suspend fun load(vararg e: CatalogEpisode) = CatalogImporter(db).merge(
        CatalogFile(1, "x", listOf(CatalogSeries("s", "S", listOf())), e.toList()))

    private suspend fun listened() = dao.episodeProgress("s").first().sortedBy { it.episode.number }.map { it.listenedParts }

    @Test fun roundTripAfterResetAll() = runTest {
        load(ep(1, "a1", 3), ep(2, "a2", 3))
        db.progressDao().markUpTo(1, 2, 5); db.progressDao().markAll(2, 7)
        val backup = ProgressBackup(db) { "now" }.export()
        db.progressDao().resetAll()
        assertEquals(listOf(0, 0), listened())
        assertEquals(RestoreResult(5, 0), ProgressBackup(db).import(backup))
        assertEquals(listOf(2, 3), listened())
        assertEquals(5L, dao.parts(1).first()[0].listenedAt)
    }

    @Test fun restoresByNumberWhenAlbumIdChanged() = runTest {
        load(ep(1, "old", 2)); db.progressDao().markAll(1, 5)
        val backup = ProgressBackup(db).export()
        db.progressDao().resetAll()
        load(ep(1, "new", 2))
        assertEquals(2, ProgressBackup(db).import(backup).restored)
    }

    @Test fun skipsPartsMissingFromCatalogAndIsAdditive() = runTest {
        load(ep(1, "a1", 3)); db.progressDao().markAll(1, 5)
        val backup = ProgressBackup(db).export()
        db.progressDao().resetAll()
        db.progressDao().markUpTo(1, 1, 9) // existing tick must survive, with its own timestamp
        db.catalogDao().let { _ -> db.openHelper.writableDatabase.execSQL("DELETE FROM Part WHERE position = 3") }
        assertEquals(RestoreResult(2, 1), ProgressBackup(db).import(backup))
        assertEquals(9L, dao.parts(1).first()[0].listenedAt)
    }

    @Test fun rejectsNewerSchema() = runTest {
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { ProgressBackup(db).import("""{"schemaVersion":9,"exportedAt":"x","parts":[]}""") }
        }
    }
}
