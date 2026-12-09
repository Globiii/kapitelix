package app.ticker.data

import androidx.room.withTransaction
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupFile(val schemaVersion: Int, val exportedAt: String, val parts: List<BackupPart>)

/** One listened part, identified by catalog keys (not row ids) so a backup survives a reinstall. */
@Serializable
data class BackupPart(
    val seriesId: String,
    val number: Int? = null,
    val spotifyAlbumId: String? = null,
    val partIndex: Int,
    val listenedAt: Long? = null,
    val listenedMs: Long = 0,
)

data class RestoreResult(val restored: Int, val skipped: Int)

class ProgressBackup(private val db: AppDatabase, private val now: () -> String = { java.time.Instant.now().toString() }) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    suspend fun export(): String =
        json.encodeToString(BackupFile(SCHEMA, now(), db.progressDao().listenedParts()))

    /** Adds the backup's ticks to the current state; parts the catalog doesn't have yet are skipped. */
    suspend fun import(text: String): RestoreResult {
        val file = json.decodeFromString<BackupFile>(text)
        require(file.schemaVersion <= SCHEMA) { "backup schema ${file.schemaVersion} is newer than this app supports" }
        return db.withTransaction {
            val catalog = db.catalogDao()
            var restored = 0
            for (b in file.parts) {
                val ep = b.spotifyAlbumId?.let { catalog.episodeByAlbum(it) }
                    ?: b.number?.let { catalog.episodeByNumber(b.seriesId, it) }
                if (ep != null && db.progressDao().restorePart(ep.id, b.partIndex, b.listenedAt, b.listenedMs) > 0) restored++
            }
            RestoreResult(restored, file.parts.size - restored)
        }
    }

    companion object { const val SCHEMA = 1 }
}
