package network.cardinal.client.look

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.core.content.pm.ShortcutManagerCompat
import java.util.TimeZone
import org.json.JSONArray
import org.json.JSONObject

/** The part of the screen a look has, in dp; how large the person has their words, and whether the phone is dark. */
data class Room(val width: Int, val height: Int, val bar: Int, val text: Float, val dark: Boolean)

/** Something to say to the person, and whether it can be undone. */
class Said(val words: String, val undo: Boolean)

/** A thing in the hand: where it stood, where it was taken hold of, and how far down the page was. */
class Held(val thing: String, val stood: Place, val grid: Boolean, val from: Offset, val page: Int)

/**
 * Apps, and the one that is open: what is shown, and everything a person can
 * do to it. What a thing does is the library's; this only hands it on.
 */
class Stage private constructor(private val context: Context) {
    val words = Words(context.assets)
    val look = Look(context, words, ::hear)
    private val main = Handler(Looper.getMainLooper())
    private val still = { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }

    /** The page before one is open: those there are; none while one is. */
    var start by mutableStateOf<JSONObject?>(JSONObject("""{"known": false, "places": [], "apps": []}"""))
        private set
    var screen by mutableStateOf<JSONObject?>(null)
    var tree by mutableStateOf<Node?>(null)
    var said by mutableStateOf<Said?>(null)
    var sheet by mutableStateOf<JSONObject?>(null)
    var finding by mutableStateOf<String?>(null)

    /** The tick just tapped: seen ticked before its line goes. */
    var ticked by mutableStateOf<String?>(null)
    var menu by mutableStateOf<String?>(null)
    var held by mutableStateOf<Held?>(null)
    var finger by mutableStateOf(Offset.Zero)

    /** Which line the finger that is down is on. */
    var hand: Any? = null
    var swiped: String? = null

    /** What changes in this drawing moves to its place. */
    var moving = false
    var room: Room? = null
        set(new) {
            if (field != new) {
                field = new
                draw(false)
            }
        }
    private val pages = HashMap<String, ScrollState>()
    private var near = 0 to 0
    private var linger = 0L
    private var dialled = false

    /** Counts what was heard, which may have changed who is in what. */
    private var places by mutableStateOf(0)
    private var tickets = HashMap<Long, (String) -> Unit>()

    val opened get() = screen?.words("opened")
    var change by mutableStateOf(false)
    val page get() = pages.getOrPut(opened.orEmpty()) { ScrollState(0) }

    /** Hears of the spaces from now on, if it does not yet. */
    fun wake() {
        if (!dialled) look.ask("Dial")
        dialled = true
    }

    /** The list is on the screen. */
    fun shown() {
        wake()
        look.ask("Spaces")
    }

    /** Goes to a space, by its whole id or the start of it: at once, or as it arrives, with [until] said for as long. */
    fun go(space: String, until: String) {
        if (screen?.getString("space") == space.take(32)) return
        wake()
        said = null
        now(look.ask("Go", JSONArray(listOf(space, until))) as? JSONObject ?: return)
    }

    /** The spaces somebody is in, by the start of their identity. */
    fun with(who: String): List<JSONObject> {
        places
        return (look.ask("With", who) as JSONArray).map { getJSONObject(it) }
    }

    /** Nothing of an application's is on the screen. */
    fun close() {
        if (start?.words("until") != null || start == null) leave(look.ask("Close") as JSONObject)
    }

    // ---- Drawing ----

    fun draw(moves: Boolean = true) {
        val r = room ?: return
        if (SystemClock.uptimeMillis() < linger) return
        ticked = null
        val zone = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000
        val s = look.ask("Draw", "width" to r.width, "height" to r.height, "bar" to r.bar, "text" to r.text, "zone" to zone, "dark" to r.dark) as? JSONObject ?: return
        s.words("said")?.let { say(it) }
        if (s.getInt("visit") != screen?.getInt("visit")) pages.clear()
        if (s.words("opened") != opened) pages.remove(s.words("opened"))
        screen = s
        change = s.getBoolean("change")
        start = null
        show(moves)
    }

    /** Has boxes for what is near the part of the screen that is seen. */
    fun show(moves: Boolean = false) {
        val high = room?.height ?: return
        val at = (page.value / words.density).toInt()
        near = at - high to at + 2 * high
        moving = moves && !still()
        tree = (look.ask("Near", JSONArray(near.toList())) as? JSONObject)?.let { Node.of(it, tree) }
    }

    /** The page was turned: there may be other boxes near now. */
    fun turned() {
        val high = room?.height ?: return
        val at = (page.value / words.density).toInt()
        if (at - high / 2 < near.first || at + high + high / 2 > near.second) show()
    }

    // ---- What the service says ----

    private fun hear() {
        val h = look.ask("Hear", sheet != null || finding != null) as JSONObject
        h.getJSONArray("put").map { getJSONArray(it) }.forEach { tickets.remove(it.getLong(0))?.invoke(it.getString(1)) }
        h.getJSONArray("gone").map { getString(it) }.takeIf { it.isNotEmpty() }
            ?.let { ShortcutManagerCompat.disableShortcuts(context, it, "It is no longer among your apps") }
        // the window says so itself, and starts it again
        if (h.getBoolean("lost")) main.postDelayed({ look.ask("Dial") }, 3000)
        now(h)
        places++
    }

    /** One is open, or none is; and what is to be said. */
    private fun now(h: JSONObject) {
        h.getJSONArray("said").map { say(getString(it)) }
        h.optJSONObject("start")?.let { return leave(it) }
        if (!h.getBoolean("open")) return
        start = null
        draw()
    }

    private fun leave(to: JSONObject) {
        start = to
        screen = null
        tree = null
        sheet = null
        finding = null
        pages.clear()
    }

    fun say(words: String, undo: Boolean = false) {
        said = Said(words, undo)
    }

    // ---- What the person does ----

    /** Does something to the space: it shows now, and goes to the service. */
    fun act(answer: Any?, quiet: Boolean = false): String {
        val did = answer as? JSONObject
        val words = did?.words("said")
        draw()
        if (words != null && !quiet) say(words, did.optBoolean("undo"))
        return words.orEmpty()
    }

    fun tap(n: Node) {
        val answer = look.ask("Tap", n.tap) as? JSONObject
        answer?.words("sheet")?.let { return open(it) }
        if (n.taps == "Tick" && !still()) {
            ticked = n.tap.toString()
            linger = SystemClock.uptimeMillis() + LINGER
            main.postDelayed({ draw() }, LINGER + 5)
        }
        if (n.taps == "Open") finding = null
        act(answer)
    }

    fun delete(thing: String) {
        act(look.ask("Delete", thing))
    }

    /** One step back: from one thing to its list, and from the list to the page of them all. */
    fun back() {
        if (opened == null) {
            // what could be undone was said of the list that is left
            said = null
            finding = null
            return close()
        }
        look.ask("Back")
        draw(false)
    }

    fun find(text: String?) {
        finding = text
        look.ask("Find", text.orEmpty())
        draw()
    }

    /** The sheet of a thing, or of a new one. */
    fun open(thing: String?) {
        sheet = (look.ask("Sheet", thing) as JSONObject).takeIf { it.getJSONArray("kinds").length() > 0 }
    }

    fun put(path: String, then: (String) -> Unit) {
        val ticket = SystemClock.elapsedRealtimeNanos()
        tickets[ticket] = then
        look.ask("Put", "ticket" to ticket, "path" to path)
    }

    // ---- Moving ----

    /** How far the thing in the hand is from where it stood, in pixels. */
    fun drawn(h: Held) = Offset(if (h.grid) finger.x - h.from.x else 0f, finger.y - h.from.y + page.value - h.page)

    fun hold() {
        val h = held ?: return
        val by = drawn(h) / words.density
        val middle = listOf(h.stood.x + h.stood.w / 2 + by.x.toInt(), h.stood.y + h.stood.h / 2 + by.y.toInt())
        if (look.ask("Over", JSONArray(middle)) == true) draw()
    }

    fun drop() {
        held = null
        act(look.ask("Drop"))
    }

    companion object {
        /** How long a tick is seen before its line goes. */
        const val LINGER = 280L

        private var one: Stage? = null

        /** For as long as the program runs: the window may be made again, and the library is not. */
        fun of(context: Context) = one ?: Stage(context.applicationContext).also { one = it }
    }
}
