package app.ticker.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionTrackerTest {
    private var now = 0L
    private val events = mutableListOf<Triple<Long, Long, Boolean>>()
    private val tracker = SessionTracker({ now }, { 0.7 }) { id, ms, done -> events += Triple(id, ms, done) }
    private val part = SessionTracker.Resolved(partId = 1, durationMs = 100_000, initialMs = 0)

    private fun advance(ms: Long) { now += ms }
    private val completions get() = events.filter { it.third }

    @Test fun completesAtThresholdOfRealPlayingTime() {
        tracker.playing("a", true); tracker.started("a", part)
        advance(69_000); tracker.flush()
        assertEquals(0, completions.size)
        advance(1_000); tracker.flush()
        assertEquals(listOf(Triple(1L, 70_000L, true)), completions)
    }

    @Test fun completionReportedOnlyOnce() {
        tracker.started("a", part); tracker.playing("a", true)
        advance(80_000); tracker.flush(); advance(10_000); tracker.flush(); tracker.playing("a", false)
        assertEquals(1, completions.size)
    }

    @Test fun pausedTimeDoesNotCount() {
        tracker.started("a", part); tracker.playing("a", true)
        advance(40_000); tracker.playing("a", false)
        advance(500_000)
        tracker.playing("a", true); advance(29_000); tracker.flush()
        assertEquals(0, completions.size)
        advance(1_000); tracker.flush()
        assertEquals(1, completions.size)
    }

    @Test fun skippingBeforeThresholdSavesPartialProgressOnly() {
        tracker.started("a", part); tracker.playing("a", true)
        advance(20_000); tracker.stopped("a")
        assertEquals(listOf(Triple(1L, 20_000L, false)), events)
    }

    @Test fun earlierListeningAddsUp() {
        tracker.playing("a", true)
        tracker.started("a", part.copy(initialMs = 50_000))
        advance(20_000); tracker.flush()
        assertEquals(1, completions.size)
    }

    @Test fun playStateArrivingBeforeTheMatchStillCounts() {
        tracker.playing("a", true)        // STATE event wins the race against the async match
        advance(5_000)
        tracker.started("a", part)        // counting starts when the part is known
        advance(70_000); tracker.flush()
        assertEquals(70_000L, completions.single().second)
    }

    @Test fun repeatedPlayingEventsDoNotDoubleCount() {
        tracker.started("a", part)
        tracker.playing("a", true); tracker.playing("a", true)
        advance(70_000); tracker.flush()
        assertEquals(70_000L, completions.single().second)
    }

    @Test fun sessionsAreIndependent() {
        val other = part.copy(partId = 2)
        tracker.started("a", part); tracker.started("b", other)
        tracker.playing("a", true); advance(70_000); tracker.playing("b", true); tracker.flush()
        assertEquals(listOf(1L), completions.map { it.first })
    }

    @Test fun nextCompletionTimeForScheduling() {
        tracker.started("a", part); tracker.playing("a", true)
        advance(10_000)
        assertEquals(60_000L, tracker.msUntilNextCompletion())
    }

    @Test fun restartingTheSamePartKeepsProgressEvenIfTheDatabaseIsStale() {
        tracker.playing("a", true); tracker.started("a", part)
        advance(40_000); tracker.ended("a")                     // session re-registered
        tracker.playing("a", true)                              // the new callback reports the state again
        tracker.started("a", part)                              // initialMs is still 0: the write has not landed
        advance(30_000); tracker.flush()
        assertEquals(1, completions.size)
    }

    @Test fun fasterPlaybackCountsMoreAudio() {
        tracker.started("a", part); tracker.playing("a", true, 2.0)
        advance(34_000); tracker.flush()
        assertEquals(0, completions.size)
        advance(1_000); tracker.flush()
        assertEquals(70_000L, completions.single().second) // 35 s of wall time at 2x
    }

    @Test fun speedChangeMidPartIsBankedAtTheOldSpeed() {
        tracker.started("a", part); tracker.playing("a", true, 1.0)
        advance(40_000)
        tracker.playing("a", true, 2.0)
        advance(15_000); tracker.flush()
        assertEquals(70_000L, completions.single().second) // 40 + 15*2
    }

    @Test fun pausedSpeedZeroIsIgnored() {
        tracker.started("a", part); tracker.playing("a", true, 1.0)
        advance(10_000); tracker.playing("a", false, 0.0)
        advance(100_000); tracker.playing("a", true, 1.0)
        advance(60_000); tracker.flush()
        assertEquals(70_000L, completions.single().second)
    }

    @Test fun schedulingAccountsForSpeed() {
        tracker.started("a", part); tracker.playing("a", true, 2.0)
        advance(10_000) // 20 s heard, 50 s still needed = 25 s of wall time
        assertEquals(25_000L, tracker.msUntilNextCompletion())
    }
}
