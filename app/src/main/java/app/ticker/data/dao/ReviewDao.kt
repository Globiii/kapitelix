package app.ticker.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import app.ticker.data.entity.ReviewItem
import app.ticker.data.entity.ReviewRow
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {
    /** Same guess for the same played title is stored once, however often the track repeats. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: ReviewItem): Long

    @Query("""SELECT r.*, p.title AS partTitle, e.number AS episodeNumber, e.title AS episodeTitle
              FROM ReviewItem r JOIN Part p ON p.id = r.partId JOIN Episode e ON e.id = p.episodeId
              ORDER BY r.seenAt DESC""")
    fun rows(): Flow<List<ReviewRow>>

    @Query("SELECT COUNT(*) FROM ReviewItem")
    fun count(): Flow<Int>

    @Query("DELETE FROM ReviewItem WHERE id = :id")
    suspend fun delete(id: Long)
}
