package app.ticker.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.ticker.BuildConfig
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Downloads the published catalog.json and merges it if newer. Listened state is never touched. */
class CatalogUpdateWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val url = BuildConfig.CATALOG_URL
        if (url.isBlank()) return Result.success()
        val text = try { download(url) } catch (e: IOException) { return Result.retry() }
        val app = applicationContext as app.ticker.TickerApp
        return try {
            CatalogImporter(app.db).importIfNewer(text, app.prefs)
            Result.success()
        } catch (e: Exception) { // bad JSON or newer schema: retrying won't help
            Result.failure()
        }
    }

    private fun download(url: String): String {
        require(url.startsWith("https://")) { "catalog URL must be https" }
        val c = URL(url).openConnection() as HttpsURLConnection
        c.connectTimeout = 15_000; c.readTimeout = 30_000
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            val bytes = c.inputStream.use { it.readBounded(MAX_BYTES + 1) }
            if (bytes.size > MAX_BYTES) throw IllegalStateException("catalog too large")
            return bytes.toString(Charsets.UTF_8)
        } finally { c.disconnect() }
    }

    // InputStream.readNBytes needs API 33; this app supports 26+.
    private fun java.io.InputStream.readBounded(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (out.size() < limit) {
            val n = read(buf, 0, minOf(buf.size, limit - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private companion object { const val MAX_BYTES = 20 * 1024 * 1024 }
}
