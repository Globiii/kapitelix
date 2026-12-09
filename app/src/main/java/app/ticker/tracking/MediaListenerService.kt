package app.ticker.tracking

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import app.ticker.TickerApp
import app.ticker.data.entity.ReviewItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Notification-listener access is what lets us call getActiveSessions() for other apps' players.
 * Flow: metadata -> PartMatcher -> SessionTracker (counts playing time) -> Room tick at the threshold.
 */
class MediaListenerService : NotificationListenerService() {
    private val app get() = application as TickerApp
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var manager: MediaSessionManager
    private lateinit var matcher: PartMatcher
    private lateinit var tracker: SessionTracker
    private var flushJob: Job? = null
    private val ui by lazy { getSharedPreferences("ui", MODE_PRIVATE) }
    private val component by lazy { ComponentName(this, MediaListenerService::class.java) }
    // Keyed by package, not by session token: on the test phone token equality failed and every update re-registered
    // all callbacks (14 times in one session). shortcut: two sessions of one app are treated as one, the most recent wins.
    private val watched = mutableMapOf<String, Pair<MediaController, Callback>>()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { update(it.orEmpty()) }

    override fun onCreate() {
        super.onCreate()
        matcher = PartMatcher(RoomLookup(app.db.catalogDao()))
        tracker = SessionTracker(SystemClock::elapsedRealtime, // monotonic: immune to clock changes
             { ui.getFloat("threshold", 0.7f).toDouble() }) { partId, ms, done ->
            // MAX() in the query makes out-of-order writes harmless; app.ioScope outlives this service.
            app.ioScope.launch { app.db.progressDao().recordListening(partId, ms, done, System.currentTimeMillis()) }
            if (done) MediaLog.add("TICKED part id=$partId after ${ms / 1000}s")
        }
    }

    override fun onListenerConnected() {
        MediaLog.add("listener connected")
        manager = getSystemService(MediaSessionManager::class.java)
        manager.addOnActiveSessionsChangedListener(sessionsListener, component)
        update(manager.getActiveSessions(component))
        flushJob = scope.launch {
            var last = SystemClock.elapsedRealtime()
            while (isActive) {
                val now = SystemClock.elapsedRealtime()
                if (now - last > 20_000) MediaLog.add("app was suspended by the system for ${(now - last) / 1000}s") // proves background freezing
                last = now // save every 5 s, and exactly when a part crosses the threshold
                delay((tracker.msUntilNextCompletion()?.plus(300) ?: 5_000).coerceIn(1_000, 5_000))
                poll()
                tracker.flush()
            }
        }
    }

    override fun onListenerDisconnected() {
        MediaLog.add("listener disconnected")
        flushJob?.cancel()
        if (::manager.isInitialized) manager.removeOnActiveSessionsChangedListener(sessionsListener)
        update(emptyList())
        requestRebind(component) // no-op when the user revoked access
    }

    override fun onDestroy() {
        tracker.flush()
        scope.cancel()
        super.onDestroy()
    }

    /**
     * Callbacks alone are not enough: players restart their session (new token) and some phones drop or delay callbacks,
     * which left a part "paused" or the old track "playing". So re-read the live sessions and re-feed their current
     * metadata and state; the callbacks ignore repeats.
     */
    private fun poll() {
        update(manager.getActiveSessions(component))
        watched.values.forEach { (c, cb) -> c.metadata?.let(cb::onMetadataChanged); c.playbackState?.let(cb::onPlaybackStateChanged) }
    }

    private fun update(controllers: List<MediaController>) {
        // A player can expose several sessions (Android 16 phones do): follow the one that is playing, else the first.
        val current = controllers.groupBy { it.packageName }.mapValues { (_, l) -> l.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: l.first() }
        (watched.keys - current.keys).forEach { pkg ->
            watched.remove(pkg)?.let { (c, cb) -> c.unregisterCallback(cb); tracker.ended(pkg) }
        }
        for ((pkg, c) in current) {
            val old = watched[pkg]
            if (old != null && old.first.sessionToken == c.sessionToken) continue
            // Same callback object on a renewed session, so its repeat filter (lastTrack/lastState) survives.
            val cb = old?.second ?: Callback(pkg)
            old?.first?.unregisterCallback(cb)
            c.registerCallback(cb)
            watched[pkg] = c to cb
            if (old == null) MediaLog.add("session ${c.packageName}") // a renewal stays silent: the token check may be flaky on some phones
            ui.edit().putStringSet("seenPlayers", (ui.getStringSet("seenPlayers", emptySet())!! + pkg).toSet()).apply()
            c.metadata?.let(cb::onMetadataChanged)
            c.playbackState?.let(cb::onPlaybackStateChanged)
        }
    }

    private inner class Callback(private val pkg: String) : MediaController.Callback() {
        // Spotify repeats identical callbacks dozens of times (and jitters the duration by 1 ms): act on changes only.
        private var lastTrack: String? = null
        private var lastState = -1
        private var lastSpeed = 0f
        private var generation = 0

        override fun onMetadataChanged(m: MediaMetadata?) {
            m ?: return
            fun s(k: String) = m.getString(k)
            val track = PlayingTrack(
                s(MediaMetadata.METADATA_KEY_MEDIA_ID), s(MediaMetadata.METADATA_KEY_TITLE),
                s(MediaMetadata.METADATA_KEY_ARTIST), s(MediaMetadata.METADATA_KEY_ALBUM), m.getLong(MediaMetadata.METADATA_KEY_DURATION),
            )
            val key = track.mediaId + track.title
            if (key == lastTrack) return
            lastTrack = key
            // Changing the player list applies from the next track; a part already being counted finishes normally.
            if (!ui.getBoolean("autoTrack", true) || pkg in ui.getStringSet("blockedPlayers", emptySet())!!) {
                tracker.stopped(pkg); MediaLog.add("$pkg ignored: auto-tracking off for this player"); return
            }
            MediaLog.add("$pkg META ${track.title} | ${track.album} | ${track.durationMs / 1000}s | ${track.mediaId}")
            tracker.stopped(pkg)
            val mine = ++generation
            scope.launch {
                val match = withContext(Dispatchers.IO) { matcher.match(track) }
                if (mine != generation) return@launch // the track changed again while we were matching
                when (match) {
                    is Match.Auto -> {
                        val p = match.part
                        if (p.listened) MediaLog.add("MATCH '${p.title}' (${match.how}), already ticked")
                        else {
                            MediaLog.add("MATCH '${p.title}' (${match.how}, ${"%.2f".format(match.confidence)})")
                            tracker.started(pkg, SessionTracker.Resolved(p.id, p.durationMs.takeIf { it > 0 } ?: track.durationMs, p.listenedMs))
                        }
                    }
                    is Match.Review -> {
                        MediaLog.add("REVIEW '${match.part.title}' (${"%.2f".format(match.confidence)}), not ticked")
                        if (!match.part.listened) withContext(Dispatchers.IO) {
                            app.db.reviewDao().insert(ReviewItem(partId = match.part.id, playedTitle = track.title ?: "?", album = track.album,
                                durationMs = track.durationMs, confidence = match.confidence, seenAt = System.currentTimeMillis()))
                        }
                    }
                    is Match.Ignored -> MediaLog.add("ignored: ${match.reason}")
                }
            }
        }

        override fun onPlaybackStateChanged(st: PlaybackState?) {
            st ?: return
            if (st.state == lastState && st.playbackSpeed == lastSpeed) return
            lastState = st.state; lastSpeed = st.playbackSpeed
            tracker.playing(pkg, st.state == PlaybackState.STATE_PLAYING, st.playbackSpeed.toDouble())
            MediaLog.add("$pkg STATE ${stateName(st.state)}")
        }

        override fun onSessionDestroyed() {
            tracker.ended(pkg)
            MediaLog.add("$pkg session destroyed")
        }

        private fun stateName(s: Int) = when (s) {
            PlaybackState.STATE_PLAYING -> "PLAYING"; PlaybackState.STATE_PAUSED -> "PAUSED"
            PlaybackState.STATE_STOPPED -> "STOPPED"; PlaybackState.STATE_BUFFERING -> "BUFFERING"
            PlaybackState.STATE_NONE -> "NONE"; else -> "OTHER($s)"
        }
    }
}
