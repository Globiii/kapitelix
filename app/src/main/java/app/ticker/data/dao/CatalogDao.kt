package app.ticker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import app.ticker.data.entity.Episode
import app.ticker.data.entity.EpisodeProgress
import app.ticker.data.entity.Part
import app.ticker.data.entity.Series
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    // @Upsert, not REPLACE: REPLACE deletes the row and cascades away all episodes and parts.
    @Upsert
    suspend fun upsertSeries(series: Series)

    @Insert
    suspend fun insertEpisode(episode: Episode): Long

    @Insert
    suspend fun insertParts(parts: List<Part>)

    @Query("SELECT * FROM Series")
    fun series(): Flow<List<Series>>

    @Query(
        """SELECT e.*, COUNT(p.id) AS totalParts, COALESCE(SUM(p.listened), 0) AS listenedParts
           FROM Episode e LEFT JOIN Part p ON p.episodeId = e.id
           WHERE e.seriesId = :seriesId GROUP BY e.id"""
    )
    fun episodeProgress(seriesId: String): Flow<List<EpisodeProgress>>

    @Query("SELECT * FROM Episode WHERE id = :id")
    fun episode(id: Long): Flow<Episode?>

    @Query("SELECT * FROM Part WHERE episodeId = :episodeId ORDER BY position")
    fun parts(episodeId: Long): Flow<List<Part>>

    @Query("SELECT COUNT(*) FROM Episode")
    suspend fun episodeCount(): Int

    @Query("SELECT * FROM Episode WHERE spotifyAlbumId = :albumId LIMIT 1")
    suspend fun episodeByAlbum(albumId: String): Episode?

    @Query("SELECT * FROM Episode WHERE seriesId = :seriesId AND number = :number LIMIT 1")
    suspend fun episodeByNumber(seriesId: String, number: Int): Episode?

    @Update
    suspend fun updateEpisode(episode: Episode)

    @Query("SELECT * FROM Part WHERE episodeId = :episodeId")
    suspend fun partsOnce(episodeId: Long): List<Part>

    /** Catalog-owned columns only; listened state is never touched. */
    @Query("UPDATE Part SET title = :title, durationMs = :durationMs, spotifyTrackId = :trackId WHERE id = :partId")
    suspend fun updatePartMeta(partId: Long, title: String, durationMs: Long, trackId: String?)

    @Query("SELECT * FROM Series")
    suspend fun seriesOnce(): List<Series>

    @Query("SELECT * FROM Episode WHERE seriesId = :seriesId")
    suspend fun episodesOnce(seriesId: String): List<Episode>

    @Query("SELECT * FROM Part WHERE spotifyTrackId = :trackId LIMIT 1")
    suspend fun partByTrackId(trackId: String): Part?
}
