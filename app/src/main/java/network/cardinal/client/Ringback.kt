package network.cardinal.client

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import java.io.File

/**
 * What the person who calls hears until someone answers: the ringing tone of
 * the phone's own country, as in any phone call, and where a call is heard
 * (the ear, or the speaker while it is on).
 *
 * With a file `tone` beside the service's, as in [CallSound], it touches no
 * sound hardware and writes `on` and `off` to `ringback` instead.
 */
class Ringback(private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val begin = Runnable { play() }
    private var on = false
    private var tone: ToneGenerator? = null

    /** Whether it is to be heard: said again and again, it starts and stops once. */
    @Synchronized
    fun set(calling: Boolean) {
        if (calling == on) return
        on = calling
        if (calling) {
            // A call that goes through at once has nothing to wait for.
            main.postDelayed(begin, AFTER)
        } else {
            main.removeCallbacks(begin)
            if (testing()) note("off")
            tone?.runCatching {
                stopTone()
                release()
            }
            tone = null
        }
    }

    @Synchronized
    private fun play() {
        if (!on || tone != null) return
        if (testing()) {
            note("on")
            return
        }
        // A phone with no tone to give stays silent, and the call goes on.
        tone = runCatching {
            ToneGenerator(AudioManager.STREAM_VOICE_CALL, VOLUME).also { it.startTone(ToneGenerator.TONE_SUP_RINGTONE) }
        }.getOrNull()
    }

    private fun testing() = File(context.filesDir, "tone").exists()

    private fun note(what: String) {
        runCatching { File(context.filesDir, "ringback").appendText("$what\n") }
    }

    private companion object {
        const val AFTER = 500L

        /** As loud as Android's own phone plays it, of 100. */
        const val VOLUME = 80
    }
}
