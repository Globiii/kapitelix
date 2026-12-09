package app.ticker.tracking

/**
 * Counts real listening time per player session (wall clock while PLAYING, scaled by playback speed, so seeking and
 * skipping add nothing) and reports a part as completed once the time reaches [threshold] of its duration. Main-thread only.
 */
class SessionTracker(
    private val clock: () -> Long,
    private val threshold: () -> Double,
    /** (partId, total listened ms, completed). Called on completion and whenever progress changed. */
    private val sink: (Long, Long, Boolean) -> Unit,
) {
    data class Resolved(val partId: Long, val durationMs: Long, val initialMs: Long)

    private class S {
        var part: Resolved? = null
        var base = 0L          // ms counted so far
        var since: Long? = null // wall-clock start of the current playing stretch
        var playing = false
        var speed = 1.0
        var done = false
        var reported = -1L
    }

    private val sessions = mutableMapOf<String, S>()

    // Highest progress seen per part in this process: a part re-started right after a re-registration must not lose
    // time just because the async database write has not landed yet.
    private val progress = mutableMapOf<Long, Long>()

    fun started(key: String, r: Resolved) {
        val s = sessions.getOrPut(key) { S() }
        settle(s)
        s.part = r; s.base = maxOf(r.initialMs, progress[r.partId] ?: 0); s.done = false; s.reported = -1
        s.since = if (s.playing) clock() else null
    }

    /** The session's track changed or ended: bank what was heard. */
    fun stopped(key: String) = sessions[key]?.let { settle(it); it.part = null; it.since = null }

    fun playing(key: String, isPlaying: Boolean, speed: Double = 1.0) {
        val s = sessions.getOrPut(key) { S() }
        val sp = if (speed > 0) speed else 1.0 // players report speed 0 while paused
        if (s.playing == isPlaying && s.speed == sp) return
        absorb(s) // bank time at the old speed first
        s.speed = sp
        if (s.playing != isPlaying) {
            if (isPlaying) { if (s.part != null) s.since = clock() } else { s.since = null; report(s) }
            s.playing = isPlaying
        }
    }

    fun ended(key: String) { sessions.remove(key)?.let { settle(it) } }

    /** Periodic save while playing. */
    fun flush() = sessions.values.forEach { absorb(it); report(it) }

    /** How long until the next playing part crosses the threshold, for scheduling a precise flush. */
    fun msUntilNextCompletion(): Long? = sessions.values.mapNotNull { s ->
        val p = s.part ?: return@mapNotNull null
        if (s.done || s.since == null) return@mapNotNull null
        ((p.durationMs * threshold()).toLong() - (s.base + ((clock() - s.since!!) * s.speed).toLong())).let { (it / s.speed).toLong() }
    }.minOrNull()?.coerceAtLeast(0)

    private fun settle(s: S) { absorb(s); report(s) }

    private fun absorb(s: S) {
        val since = s.since ?: return
        val now = clock()
        s.base += ((now - since) * s.speed).toLong()
        s.since = now
    }

    private fun report(s: S) {
        val p = s.part ?: return
        if (s.done) return
        val completed = s.base >= (p.durationMs * threshold()).toLong()
        if (completed) s.done = true
        if (completed || s.base != s.reported) { sink(p.partId, s.base, completed); s.reported = s.base; progress[p.partId] = s.base }
    }
}
