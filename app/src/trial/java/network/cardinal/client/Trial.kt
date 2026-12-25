package network.cardinal.client

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import network.cardinal.client.look.Stage
import network.cardinal.client.look.map

/**
 * A build that stands beside the app itself, to try one thing in alone: with
 * an id, a name and an icon of its own, and a person of its own whom nobody
 * knows. It asks nothing, has something in it, and shows only Apps. It holds
 * none of the links and share targets of the app itself (its manifest), and
 * its service talks to nothing outside the device ([settings]).
 */
object Trial {
    const val ON = true
    const val NAME = "Patterns trial"

    /** Whom it belongs to: nobody meets them, and their recovery words are not kept. */
    const val WHO = "Only for trying"
    const val DEVICE = NAME

    /** What comes with it, each an answer as an AI gives it, with the pages it was given. All of it was made up for this. */
    private val PATTERNS = listOf("whale", "mittens", "throw")

    /** What comes with it is in it. */
    var ready by mutableStateOf(false)
        private set
    private var filling = false

    /**
     * Before the service first starts: it listens on this device only, at a
     * port of its own; looks for nobody, on the network or by Bluetooth; asks
     * the router for nothing; and looks for no newer one.
     */
    fun settings(context: Context) {
        val at = File(context.filesDir, "cardinal/config.toml")
        if (at.exists()) return
        at.parentFile?.mkdirs()
        at.writeText(
            """
            [daemon]
            name = "$DEVICE"
            listen = "127.0.0.1:47172"
            discovery = false
            port_mapping = false
            bluetooth = "off"

            [update]
            auto_check = false

            """.trimIndent(),
        )
    }

    /** Puts in what comes with it, the first time; and opens it. */
    fun fill(s: Stage) {
        if (filling) return
        filling = true
        MainScope().launch {
            s.shown()
            val context = s.context
            val kept = context.getSharedPreferences("trial", Context.MODE_PRIVATE)
            for (n in kept.getInt("in", 0) until PATTERNS.size) {
                val was = s.opened
                val answer = context.assets.open("trial/${PATTERNS[n]}.txt").use { it.readBytes().decodeToString() }
                val came = (1..5).any {
                    val taken = s.lay(answer, pages(context, PATTERNS[n])) && until { !s.laying } && s.desk == null
                    if (!taken) {
                        Log.w("trial", "${PATTERNS[n]} was not taken: ${s.said?.words}")
                        s.giveUp()
                        delay(1000)
                    }
                    taken
                }
                // the next goes into the same, which is there once this one is open
                if (!came || !until { s.opened != null && s.opened != was }) break
                kept.edit().putInt("in", n + 1).apply()
                if (n + 1 == PATTERNS.size) s.back {}
            }
            s.said = null
            // the only one there is opens
            if (until { s.screen != null || s.start?.optBoolean("known") == true } && s.screen == null) {
                s.begin(null)
                val places = s.kinds().getJSONArray("kinds").map { getJSONObject(it).getJSONArray("places") }.flatMap { all -> all.map { getJSONObject(it) } }
                places.singleOrNull()?.let { s.go(it.getString("id"), "Opening ${it.getString("name")}") }
            }
            ready = true
        }
    }

    private suspend fun until(so: () -> Boolean) = withTimeoutOrNull(60_000) {
        while (!so()) delay(40)
        true
    } == true

    private fun pages(context: Context, name: String): List<File> {
        val all = context.assets.list("trial").orEmpty().filter { it.startsWith("$name-") }.sorted()
        return all.map { f -> File(context.cacheDir, f).also { to -> context.assets.open("trial/$f").use { i -> to.outputStream().use { i.copyTo(it) } } } }
    }
}
