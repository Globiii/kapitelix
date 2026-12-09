package app.ticker.tracking

import app.ticker.data.entity.Episode
import app.ticker.data.entity.Part
import app.ticker.data.entity.Series
import java.text.Normalizer

/** What a media session says is playing. */
data class PlayingTrack(val mediaId: String?, val title: String?, val artist: String?, val album: String?, val durationMs: Long)

interface CatalogLookup {
    suspend fun series(): List<Series>
    suspend fun partByTrackId(trackId: String): Part?
    suspend fun episodeByNumber(seriesId: String, number: Int): Episode?
    suspend fun episodes(seriesId: String): List<Episode>
    suspend fun parts(episodeId: Long): List<Part>
}

sealed interface Match {
    /** Confident enough to track and tick. */
    data class Auto(val part: Part, val confidence: Double, val how: String) : Match
    /** Plausible but not certain: never ticked automatically. */
    data class Review(val part: Part, val confidence: Double) : Match
    data class Ignored(val reason: String) : Match
}

class PartMatcher(private val catalog: CatalogLookup) {

    suspend fun match(t: PlayingTrack): Match {
        // 1. Exact: players like Spotify put the track id in MEDIA_ID. An id in our catalog needs no further proof.
        t.mediaId?.takeIf { it.startsWith(SPOTIFY_TRACK) }?.removePrefix(SPOTIFY_TRACK)?.let { id ->
            catalog.partByTrackId(id)?.let { return Match.Auto(it, 1.0, "track id") }
        }
        val title = t.title ?: return Match.Ignored("no title")
        // 2. Gate on series, so normal music is ignored.
        val series = catalog.series().firstOrNull { s -> s.artistNames.any { alias -> mentions(t, norm(alias)) } }
            ?: return Match.Ignored("not a known series")
        // 3. Episode, by number or by album title.
        val episode = findEpisode(series, t) ?: return Match.Ignored("episode not found")
        // 4. Part within the episode.
        return pickPart(catalog.parts(episode.id), title, t.durationMs)
    }

    private fun mentions(t: PlayingTrack, alias: String) =
        listOfNotNull(t.artist, t.album, t.title).any { norm(it).contains(alias) }

    private suspend fun findEpisode(series: Series, t: PlayingTrack): Episode? {
        listOfNotNull(t.album, t.title).firstNotNullOfOrNull { leadingNumber(it) }?.let { n ->
            catalog.episodeByNumber(series.id, n)?.let { return it }
        }
        val album = t.album?.let { stripAlbum(it, series) } ?: return null
        return catalog.episodes(series.id).filter { norm(it.title) == album }.singleOrNull()
    }

    private fun stripAlbum(album: String, series: Series): String {
        var a = norm(album)
        series.artistNames.map(::norm).forEach { a = a.removePrefix("$it ").removePrefix("$it") }
        return a.trim()
    }

    private fun pickPart(parts: List<Part>, title: String, durationMs: Long): Match {
        val q = norm(title)
        val qNum = partNumber(q)
        val scored = parts.map { p ->
            val pn = norm(p.title)
            val pNum = partNumber(pn)
            val diff = kotlin.math.abs(p.durationMs - durationMs)
            // "Teil 04" vs "Teil 05" differ by one character, so a differing part number is a hard no.
            val score = if (qNum != null && pNum != null && qNum != pNum) 0.0
            else 0.5 * similarity(q, pn) + 0.5 * (if (diff <= DURATION_TOLERANCE_MS) 1.0 else maxOf(0.0, 1 - diff / 30_000.0))
            Triple(p, score, diff)
        }.sortedWith(compareByDescending<Triple<Part, Double, Long>> { it.second }.thenBy { it.third })
        val best = scored.firstOrNull() ?: return Match.Ignored("episode has no parts")
        val margin = best.second - (scored.getOrNull(1)?.second ?: 0.0)
        return when {
            best.second >= AUTO && best.third <= DURATION_TOLERANCE_MS && margin >= MARGIN -> Match.Auto(best.first, best.second, "title+duration")
            best.second >= REVIEW -> Match.Review(best.first, best.second)
            else -> Match.Ignored("no part is close enough")
        }
    }

    companion object {
        const val SPOTIFY_TRACK = "spotify:track:"
        const val DURATION_TOLERANCE_MS = 3_000L
        const val AUTO = 0.9
        const val REVIEW = 0.6
        const val MARGIN = 0.05

        private val NUMBER = Regex("^\\s*(\\d{1,3})\\s*[/:.\\-]")
        private val PART_NUMBER = Regex("(?:teil|kapitel|part)\\s+0*(\\d+)\\b")

        fun leadingNumber(s: String) = NUMBER.find(s)?.groupValues?.get(1)?.toInt()
        fun partNumber(normalized: String) = PART_NUMBER.find(normalized)?.groupValues?.get(1)?.toInt()

        /** Lowercase, no diacritics or punctuation; "???" is spoken "Fragezeichen". */
        fun norm(s: String): String = Normalizer.normalize(s.lowercase().replace("ß", "ss"), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace("???", " fragezeichen ").replace("!!!", " ausrufezeichen ").replace(Regex("[^a-z0-9]+"), " ").trim()

        fun similarity(a: String, b: String): Double {
            if (a.isEmpty() && b.isEmpty()) return 1.0
            return 1.0 - levenshtein(a, b).toDouble() / maxOf(a.length, b.length)
        }

        private fun levenshtein(a: String, b: String): Int {
            var prev = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val cur = IntArray(b.length + 1).also { it[0] = i }
                for (j in 1..b.length) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = cur
            }
            return prev[b.length]
        }
    }
}
