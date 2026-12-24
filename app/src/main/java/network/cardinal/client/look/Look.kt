package network.cardinal.client.look

import android.content.Context
import android.graphics.ImageDecoder
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.nio.ByteBuffer
import network.cardinal.client.CardinalService
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * The library (the node's `look` and `opens`), through `native/`. It holds
 * the space that is open; this asks it one thing at a time, on the main
 * thread, and is called back by it for what only Android can do. Nothing that
 * was typed is written to the phone's log, nor is what the library refuses.
 */
class Look(context: Context, private val words: Words, private val told: () -> Unit) {
    val pictures = mutableStateMapOf<String, ImageBitmap>()

    /** Those that could not be had, with what is said in their place: nothing while they are looked for once more. */
    val away = mutableStateMapOf<String, String>()

    /** The one that is looked at by itself, as large as it is, and its name. */
    var large by mutableStateOf<Pair<String, ImageBitmap>?>(null)
        private set
    @Volatile private var wanted: String? = null
    private val main = Handler(Looper.getMainLooper())
    private val it = start(this, CardinalService.socketPath(context), context.cacheDir.path, context.filesDir.resolve("looks").path)

    /** Asks with nothing more to say: `Undo`. */
    fun ask(what: String): Any? = send(JSONObject.quote(what))

    /** Asks with what is asked about: `{"Tap": …}`. */
    fun ask(what: String, about: Any?): Any? = send(JSONObject().put(what, about ?: JSONObject.NULL).toString())

    fun ask(what: String, vararg about: Pair<String, Any?>): Any? =
        ask(what, JSONObject().apply { about.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } })

    private fun send(what: String): Any? = JSONTokener(ask(it, this, what)).nextValue().takeIf { it != JSONObject.NULL }

    /** Has a picture as large as it is, which only one is at a time. */
    fun large(file: String) {
        if (large?.first == file) return
        large = null
        wanted = file
        ask("Large", file)
    }

    /** Looks once more for a picture that could not be had. */
    fun again(file: String) {
        if (away[file].isNullOrEmpty()) return
        away[file] = ""
        ask("Large", file)
    }

    fun forget(file: String) {
        if (large?.first == file) large = null
    }

    // ---- Called by the library, on the thread that asked ----

    @Suppress("unused")
    fun measure(all: String): IntArray = words.sizes(JSONArray(all))

    // ---- Called by the library, on threads of the service's ----

    @Suppress("unused")
    fun heard() {
        main.post(told)
    }

    /** A picture, turned as its camera said, and no larger than a screen; or larger, to be read. */
    @Suppress("unused")
    fun picture(file: String, bytes: ByteArray) {
        val read = wanted == file
        val picture = runCatching {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { d, info, _ ->
                val part = (if (read) READ else MOST) / maxOf(info.size.width, info.size.height).toFloat()
                if (part < 1) d.setTargetSize((info.size.width * part).toInt(), (info.size.height * part).toInt())
                d.allocator = ImageDecoder.ALLOCATOR_HARDWARE
            }
        }.getOrNull()
        main.post {
            // where one can be had now, the others may be too
            if (away.remove(file) != null) away.filterValues { it.isNotEmpty() }.keys.forEach(::again)
            // then it is a file, to be opened by what knows it
            if (picture == null) {
                if (wanted == file) wanted = null
                if (ask("NotAPicture", file) == true) told()
                return@post
            }
            if (read && wanted == file) large = file to picture.asImageBitmap()
            if (!read || file !in pictures) pictures[file] = picture.asImageBitmap()
        }
    }

    companion object {
        private const val MOST = 1600
        private const val READ = 4000

        init {
            System.loadLibrary("cardinal_window")
        }

        @JvmStatic
        private external fun start(it: Look, socket: String, dir: String, kept: String): Long

        @JvmStatic
        private external fun ask(window: Long, it: Look, what: String): String
    }
}
