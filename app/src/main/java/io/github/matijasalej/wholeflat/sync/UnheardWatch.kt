package io.github.matijasalej.wholeflat.sync

/**
 * Whether the muted Spotify app plays something the capture is not given. The Spotify TV app has two players: an `AudioTrack` (48 kHz,
 * flags DEEP_BUFFER) and an `AAudio` stream (44.1 kHz). On the Chromecast with Google TV (Android 14) only the AudioTrack gets the copy
 * for the capture (a tee patch into the remote submix); the AAudio stream never does, while its PLAY_AUDIO mute still silences it on HDMI.
 * So while the app plays through AAudio, the capture hears digital silence, the replay plays that silence, and the living room is silent
 * although everything says "playing". Seen on 12.12.: sessions 161 and 169 (AAudio) got no tee, session 153 (AudioTrack) did.
 *
 * Unheard is: the app is muted, its session says it plays, and the capture has been silent (below [SILENT_DB]) for [afterMs] without a
 * break. Any sound, a pause, a mute taken off or a stopped capture ends it at once. Pure logic.
 */
class UnheardWatch(private val afterMs: Long = AFTER_MS) {
    /** Since when the app has been unheard without a break (elapsedRealtime), -1 while it is not. */
    private var sinceMs = -1L

    /** Whether the app has been unheard for [afterMs], as of the last [update] (read by the status page's thread too). */
    @Volatile
    var unheard = false
        private set

    /**
     * @param nowMs elapsedRealtime
     * @param mutedAndPlaying the Spotify app is muted, its session plays, and the capture runs
     * @param captureLevelDb the capture's level now (dBFS)
     * @return whether the app is unheard
     */
    fun update(nowMs: Long, mutedAndPlaying: Boolean, captureLevelDb: Double): Boolean {
        if (!mutedAndPlaying || captureLevelDb >= SILENT_DB) {
            sinceMs = -1L
            unheard = false
            return false
        }
        if (sinceMs < 0L) sinceMs = nowMs
        unheard = nowMs - sinceMs >= afterMs
        return unheard
    }

    fun reset() {
        sinceMs = -1L
        unheard = false
    }

    companion object {
        /** Below this the capture hears nothing (a muted player's copy is digital zero, -200 dBFS; the quietest music is far above it). */
        const val SILENT_DB = -90.0

        /** How long a playing session may be silent before it counts: a track's own silence at its start, a skip, a slow first buffer. */
        const val AFTER_MS = 8_000L
    }
}
