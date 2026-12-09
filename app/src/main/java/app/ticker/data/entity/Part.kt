package app.ticker.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    foreignKeys = [ForeignKey(Episode::class, ["id"], ["episodeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("episodeId", "position", unique = true)],
)
data class Part(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val episodeId: Long,
    @ColumnInfo(name = "position") val index: Int,
    val title: String,
    val durationMs: Long,
    val spotifyTrackId: String? = null,
    val listened: Boolean = false,
    val listenedAt: Long? = null,
    val listenedMs: Long = 0, // Phase 2 progress
    @ColumnInfo(defaultValue = "0") val autoTicked: Boolean = false, // ticked by the listener, not by hand
)
