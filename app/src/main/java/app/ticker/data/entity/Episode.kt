package app.ticker.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    foreignKeys = [ForeignKey(Series::class, ["id"], ["seriesId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("seriesId"), Index("spotifyAlbumId")],
)
data class Episode(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val seriesId: String,
    val number: Int?,
    val title: String,
    val releaseDate: String?, // ISO yyyy-MM-dd; sorts correctly as text
    val spotifyAlbumId: String? = null,
    val musicbrainzId: String? = null,
    val coverUrl: String? = null,
    val totalDurationMs: Long = 0,
)
