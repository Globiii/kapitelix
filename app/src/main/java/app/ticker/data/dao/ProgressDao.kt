package app.ticker.data.dao

import androidx.room.Dao
import androidx.room.Query
import app.ticker.data.BackupPart

@Dao
interface ProgressDao {
    @Query("UPDATE Part SET listened = :listened, autoTicked = 0, listenedAt = CASE WHEN :listened THEN :now ELSE NULL END WHERE id = :partId")
    suspend fun setListened(partId: Long, listened: Boolean, now: Long)

    /** Ticks every untouched part of the episode up to and including [position]. */
    @Query("UPDATE Part SET listened = 1, listenedAt = :now WHERE episodeId = :episodeId AND position <= :position AND listened = 0")
    suspend fun markUpTo(episodeId: Long, position: Int, now: Long)

    @Query("UPDATE Part SET listened = 1, listenedAt = :now WHERE episodeId = :episodeId AND listened = 0")
    suspend fun markAll(episodeId: Long, now: Long)

    @Query("UPDATE Part SET listened = 0, autoTicked = 0, listenedAt = NULL, listenedMs = 0 WHERE episodeId = :episodeId")
    suspend fun reset(episodeId: Long)

    @Query("UPDATE Part SET listened = 0, autoTicked = 0, listenedAt = NULL, listenedMs = 0")
    suspend fun resetAll()

    @Query("""SELECT e.seriesId AS seriesId, e.number AS number, e.spotifyAlbumId AS spotifyAlbumId,
              p.position AS partIndex, p.listenedAt AS listenedAt, p.listenedMs AS listenedMs
              FROM Part p JOIN Episode e ON e.id = p.episodeId WHERE p.listened = 1""")
    suspend fun listenedParts(): List<BackupPart>

    /** Additive: keeps an existing timestamp and the larger listenedMs. Returns rows touched (0 = part not in catalog). */
    @Query("UPDATE Part SET listened = 1, listenedAt = COALESCE(listenedAt, :at), listenedMs = MAX(listenedMs, :ms) WHERE episodeId = :episodeId AND position = :index")
    suspend fun restorePart(episodeId: Long, index: Int, at: Long?, ms: Long): Int

    /** Phase 2 write path. SQLite reads the old row for every SET expression, so the CASEs see the pre-update `listened`. */
    @Query("""UPDATE Part SET listenedMs = MAX(listenedMs, :ms),
              autoTicked = CASE WHEN :completed AND listened = 0 THEN 1 ELSE autoTicked END,
              listenedAt = CASE WHEN :completed AND listened = 0 THEN :now ELSE listenedAt END,
              listened = CASE WHEN :completed THEN 1 ELSE listened END
              WHERE id = :partId""")
    suspend fun recordListening(partId: Long, ms: Long, completed: Boolean, now: Long)
}
