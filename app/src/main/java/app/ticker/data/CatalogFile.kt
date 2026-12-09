package app.ticker.data

import kotlinx.serialization.Serializable

/** Mirrors tools/catalog/catalog.json. */
@Serializable
data class CatalogFile(
    val schemaVersion: Int,
    val generatedAt: String,
    val series: List<CatalogSeries>,
    val episodes: List<CatalogEpisode>,
)

@Serializable
data class CatalogSeries(val id: String, val name: String, val artistNames: List<String>, val imageUrl: String? = null)

@Serializable
data class CatalogEpisode(
    val seriesId: String,
    val number: Int? = null,
    val title: String,
    val releaseDate: String? = null,
    val spotifyAlbumId: String? = null,
    val musicbrainzId: String? = null,
    val coverUrl: String? = null,
    val totalDurationMs: Long = 0,
    val parts: List<CatalogPart>,
)

@Serializable
data class CatalogPart(
    val index: Int,
    val title: String,
    val durationMs: Long,
    val spotifyTrackId: String? = null,
)
