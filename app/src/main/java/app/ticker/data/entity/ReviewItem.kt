package app.ticker.data.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A playing track the matcher could not tick with confidence; the user confirms or rejects it. */
@Entity(
    foreignKeys = [ForeignKey(Part::class, ["id"], ["partId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("partId", "playedTitle", unique = true)],
)
data class ReviewItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val partId: Long,          // the matcher's best guess
    val playedTitle: String,   // what the player said, to show next to the guess
    val album: String?,
    val durationMs: Long,
    val confidence: Double,
    val seenAt: Long,
)

data class ReviewRow(
    @Embedded val item: ReviewItem,
    val partTitle: String,
    val episodeNumber: Int?,
    val episodeTitle: String,
)
