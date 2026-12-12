package io.github.matijasalej.wholeflat.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnheardWatchTest {
    private val silence = -200.0
    private val music = -14.0

    @Test
    fun aMutedPlayingAppTheCaptureDoesNotHearIsUnheardAfterTheWait() {
        val w = UnheardWatch(afterMs = 8_000L)
        assertFalse(w.update(0L, mutedAndPlaying = true, captureLevelDb = silence))
        assertFalse(w.update(7_999L, mutedAndPlaying = true, captureLevelDb = silence))
        assertTrue(w.update(8_000L, mutedAndPlaying = true, captureLevelDb = silence))
        assertTrue(w.unheard)
    }

    @Test
    fun soundEndsItAtOnceAndTheWaitStartsAgain() {
        val w = UnheardWatch(afterMs = 8_000L)
        w.update(0L, true, silence)
        assertTrue(w.update(9_000L, true, silence))
        // the app switched to its AudioTrack: the capture hears it again
        assertFalse(w.update(9_500L, true, music))
        assertFalse(w.update(10_000L, true, silence))
        assertFalse(w.update(17_999L, true, silence))
        assertTrue(w.update(18_000L, true, silence))
    }

    @Test
    fun aPauseAMuteTakenOffOrAStoppedCaptureIsNotUnheard() {
        val w = UnheardWatch(afterMs = 8_000L)
        w.update(0L, true, silence)
        assertTrue(w.update(8_000L, true, silence))
        assertFalse(w.update(8_100L, mutedAndPlaying = false, captureLevelDb = silence))
        // and the wait starts afresh after it
        assertFalse(w.update(8_200L, true, silence))
        assertFalse(w.update(16_000L, true, silence))
    }

    @Test
    fun quietMusicIsNotSilence() {
        val w = UnheardWatch(afterMs = 8_000L)
        w.update(0L, true, -70.0)
        assertFalse(w.update(60_000L, true, -70.0))
    }

    @Test
    fun resetForgetsTheWait() {
        val w = UnheardWatch(afterMs = 8_000L)
        w.update(0L, true, silence)
        w.reset()
        assertFalse(w.unheard)
        assertFalse(w.update(7_000L, true, silence))
    }
}
