package app.ticker.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import app.ticker.data.dao.CatalogDao
import app.ticker.data.dao.ProgressDao
import app.ticker.data.dao.ReviewDao
import app.ticker.data.entity.Episode
import app.ticker.data.entity.Part
import app.ticker.data.entity.ReviewItem
import app.ticker.data.entity.Series

@Database(entities = [Series::class, Episode::class, Part::class, ReviewItem::class], version = 4, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun progressDao(): ProgressDao
    abstract fun reviewDao(): ReviewDao
}

val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE Part ADD COLUMN autoTicked INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `ReviewItem` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `partId` INTEGER NOT NULL, `playedTitle` TEXT NOT NULL, `album` TEXT, `durationMs` INTEGER NOT NULL, `confidence` REAL NOT NULL, `seenAt` INTEGER NOT NULL, FOREIGN KEY(`partId`) REFERENCES `Part`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_ReviewItem_partId_playedTitle` ON `ReviewItem` (`partId`, `playedTitle`)")
    }
}

val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE Series ADD COLUMN imageUrl TEXT")
    }
}

class Converters {
    @TypeConverter
    fun fromList(v: List<String>): String = v.joinToString("\u001F")

    @TypeConverter
    fun toList(v: String): List<String> = if (v.isEmpty()) emptyList() else v.split("\u001F")
}
