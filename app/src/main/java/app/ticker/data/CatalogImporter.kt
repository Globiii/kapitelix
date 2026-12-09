package app.ticker.data

import android.content.SharedPreferences
import androidx.room.withTransaction
import app.ticker.data.entity.Episode
import app.ticker.data.entity.Part
import app.ticker.data.entity.Series
import kotlinx.serialization.json.Json

/** Imports catalog.json into Room. Safe to run repeatedly: it merges and never touches listened state. */
class CatalogImporter(private val db: AppDatabase) {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): CatalogFile = json.decodeFromString<CatalogFile>(text).also {
        require(it.schemaVersion <= SUPPORTED_SCHEMA) { "catalog schema ${it.schemaVersion} is newer than this app supports" }
    }

    suspend fun merge(catalog: CatalogFile) = db.withTransaction {
        val dao = db.catalogDao()
        catalog.series.forEach { dao.upsertSeries(Series(it.id, it.name, it.artistNames, it.imageUrl)) }
        for (ce in catalog.episodes) {
            // Match on album id, else on episode number (album ids change on re-releases).
            val existing = ce.spotifyAlbumId?.let { dao.episodeByAlbum(it) }
                ?: ce.number?.let { dao.episodeByNumber(ce.seriesId, it) }
            val fresh = Episode(
                id = existing?.id ?: 0, seriesId = ce.seriesId, number = ce.number, title = ce.title,
                releaseDate = ce.releaseDate, spotifyAlbumId = ce.spotifyAlbumId, musicbrainzId = ce.musicbrainzId,
                coverUrl = ce.coverUrl, totalDurationMs = ce.totalDurationMs,
            )
            val episodeId = if (existing == null) dao.insertEpisode(fresh) else {
                if (existing != fresh) dao.updateEpisode(fresh) // skip no-op writes: a re-merge touches ~10k rows
                existing.id
            }
            // Parts match on (episode, index). Parts missing from the catalog are kept: they may hold ticks.
            val byIndex = dao.partsOnce(episodeId).associateBy { it.index }
            val toInsert = mutableListOf<Part>()
            for (cp in ce.parts) {
                val p = byIndex[cp.index]
                if (p == null) toInsert += Part(episodeId = episodeId, index = cp.index, title = cp.title,
                    durationMs = cp.durationMs, spotifyTrackId = cp.spotifyTrackId)
                else if (p.title != cp.title || p.durationMs != cp.durationMs || p.spotifyTrackId != cp.spotifyTrackId)
                    dao.updatePartMeta(p.id, cp.title, cp.durationMs, cp.spotifyTrackId)
            }
            dao.insertParts(toInsert)
        }
    }

    /**
     * Merges [text] only if its generatedAt is newer than the last catalog applied (bundled or downloaded).
     * ISO-8601 UTC timestamps compare correctly as text. Returns true if it merged.
     */
    suspend fun importIfNewer(text: String, prefs: SharedPreferences): Boolean {
        val catalog = parse(text)
        if (catalog.generatedAt <= prefs.getString(PREF_KEY, "")!!) return false
        merge(catalog)
        prefs.edit().putString(PREF_KEY, catalog.generatedAt).apply()
        return true
    }

    companion object
 { const val SUPPORTED_SCHEMA = 1
        const val PREF_KEY = "generatedAt" }
}
