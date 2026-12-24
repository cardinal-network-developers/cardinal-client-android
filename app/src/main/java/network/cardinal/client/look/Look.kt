package network.cardinal.client.look

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateMapOf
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
    private val main = Handler(Looper.getMainLooper())
    private val it = start(this, CardinalService.socketPath(context), context.cacheDir.path, context.filesDir.resolve("looks").path)

    /** Asks with nothing more to say: `Undo`. */
    fun ask(what: String): Any? = send(JSONObject.quote(what))

    /** Asks with what is asked about: `{"Tap": …}`. */
    fun ask(what: String, about: Any?): Any? = send(JSONObject().put(what, about ?: JSONObject.NULL).toString())

    fun ask(what: String, vararg about: Pair<String, Any?>): Any? =
        ask(what, JSONObject().apply { about.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } })

    private fun send(what: String): Any? = JSONTokener(ask(it, this, what)).nextValue().takeIf { it != JSONObject.NULL }

    // ---- Called by the library, on the thread that asked ----

    @Suppress("unused")
    fun measure(all: String): IntArray = words.sizes(JSONArray(all))

    // ---- Called by the library, on threads of the service's ----

    @Suppress("unused")
    fun heard() {
        main.post(told)
    }

    /** A picture, turned as its camera said, and no larger than a screen. */
    @Suppress("unused")
    fun picture(file: String, bytes: ByteArray) {
        val picture = runCatching {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { d, info, _ ->
                val part = MOST / maxOf(info.size.width, info.size.height).toFloat()
                if (part < 1) d.setTargetSize((info.size.width * part).toInt(), (info.size.height * part).toInt())
                d.allocator = ImageDecoder.ALLOCATOR_HARDWARE
            }
        }.getOrNull() ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        main.post { pictures[file] = picture.asImageBitmap() }
    }

    companion object {
        private const val MOST = 1600

        init {
            System.loadLibrary("cardinal_window")
        }

        @JvmStatic
        private external fun start(it: Look, socket: String, dir: String, kept: String): Long

        @JvmStatic
        private external fun ask(window: Long, it: Look, what: String): String
    }
}
