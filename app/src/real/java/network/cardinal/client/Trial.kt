package network.cardinal.client

import android.content.Context
import network.cardinal.client.look.Stage

/** This is the app itself, and no build for trying a thing out alone (`src/trial`). */
object Trial {
    const val ON = false
    const val NAME = "Cardinal Contact"
    const val WHO = ""
    const val DEVICE = ""
    val ready = true

    fun settings(@Suppress("UNUSED_PARAMETER") context: Context) {}

    fun fill(@Suppress("UNUSED_PARAMETER") s: Stage) {}
}
