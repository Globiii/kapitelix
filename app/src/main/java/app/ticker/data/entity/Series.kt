package app.ticker.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Series(
    @PrimaryKey val id: String,
    val name: String,
    val artistNames: List<String>,
    val imageUrl: String? = null,
)
